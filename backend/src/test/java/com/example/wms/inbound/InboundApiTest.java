package com.example.wms.inbound;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.example.wms.TestAuth;
import com.example.wms.TestcontainersConfig;
import com.example.wms.common.ConflictException;
import com.example.wms.inbound.InboundDtos.ReceiveLine;
import com.example.wms.inbound.InboundDtos.ReceiveRequest;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class InboundApiTest {

	private static final AtomicInteger SEQ = new AtomicInteger();

	@Autowired
	MockMvc mvc;

	@Autowired
	InboundService inboundService;

	String admin;

	@BeforeEach
	void login() throws Exception {
		admin = TestAuth.admin(mvc);
	}

	// ---------- ヘルパー ----------

	private String postJson(String url, String json, String auth, int expectedStatus) throws Exception {
		return mvc.perform(post(url).header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().is(expectedStatus))
				.andReturn().getResponse().getContentAsString();
	}

	private int idOf(String body) {
		return JsonPath.read(body, "$.id");
	}

	/** テストごとに新しい商品を作る（他のテストの在庫と混ざらないように） */
	private int newItem() throws Exception {
		String code = "T-IN-ITEM-" + SEQ.incrementAndGet();
		return idOf(postJson("/api/items", """
				{"code":"%s","name":"入荷テスト商品","unit":"個","safetyStock":0}
				""".formatted(code), admin, 201));
	}

	private int newLocation() throws Exception {
		String code = "T-IN-LOC-" + SEQ.incrementAndGet();
		return idOf(postJson("/api/locations", """
				{"code":"%s","zone":"T"}
				""".formatted(code), admin, 201));
	}

	private int supplierId(String code) throws Exception {
		String body = mvc.perform(get("/api/partners").param("keyword", code).header("Authorization", admin))
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.content[0].id");
	}

	private String createOrder(int... itemIdAndQty) throws Exception {
		StringBuilder lines = new StringBuilder();
		for (int i = 0; i < itemIdAndQty.length; i += 2) {
			if (i > 0) lines.append(',');
			lines.append("{\"itemId\":%d,\"plannedQty\":%d}".formatted(itemIdAndQty[i], itemIdAndQty[i + 1]));
		}
		return postJson("/api/inbound-orders", """
				{"supplierId":%d,"scheduledDate":"2026-12-10","note":"テスト","lines":[%s]}
				""".formatted(supplierId("SUP-001"), lines), admin, 201);
	}

	private ResultActions inventoryOf(int itemId) throws Exception {
		String code = JsonPath.read(mvc.perform(get("/api/items/" + itemId).header("Authorization", admin))
				.andReturn().getResponse().getContentAsString(), "$.code");
		return mvc.perform(get("/api/inventory").param("keyword", code).header("Authorization", admin));
	}

	// ---------- テスト ----------

	@Test
	void 入荷予定を登録し_実績を確定すると在庫と履歴が増える() throws Exception {
		int item1 = newItem();
		int item2 = newItem();
		int loc = newLocation();

		String order = createOrder(item1, 10, item2, 5);
		assertThat((String) JsonPath.read(order, "$.orderNo")).matches("IN-\\d{8}-\\d{5}");
		assertThat((String) JsonPath.read(order, "$.status")).isEqualTo("PLANNED");
		int orderId = idOf(order);
		List<Integer> lineIds = JsonPath.read(order, "$.lines[*].id");

		// 商品1 は予定どおり 10、商品2 は欠品で 0
		String received = postJson("/api/inbound-orders/" + orderId + "/receive", """
				{"lines":[{"lineId":%d,"receivedQty":10,"locationId":%d},{"lineId":%d,"receivedQty":0}]}
				""".formatted(lineIds.get(0), loc, lineIds.get(1)), admin, 200);
		assertThat((String) JsonPath.read(received, "$.status")).isEqualTo("COMPLETED");
		assertThat((String) JsonPath.read(received, "$.receivedBy")).isEqualTo("admin");

		inventoryOf(item1)
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.content[0].quantity").value(10));
		inventoryOf(item2).andExpect(jsonPath("$.total").value(0));

		String orderNo = JsonPath.read(order, "$.orderNo");
		mvc.perform(get("/api/inventory/transactions").param("keyword", orderNo).header("Authorization", admin))
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.content[0].txType").value("INBOUND"))
				.andExpect(jsonPath("$.content[0].quantityChange").value(10))
				.andExpect(jsonPath("$.content[0].quantityAfter").value(10));
	}

	@Test
	void 同じ商品とロケーションに2回入荷すると在庫が合算される() throws Exception {
		int item = newItem();
		int loc = newLocation();
		for (int qty : new int[] { 3, 4 }) {
			String order = createOrder(item, qty);
			int lineId = JsonPath.read(order, "$.lines[0].id");
			postJson("/api/inbound-orders/" + idOf(order) + "/receive", """
					{"lines":[{"lineId":%d,"receivedQty":%d,"locationId":%d}]}
					""".formatted(lineId, qty, loc), admin, 200);
		}
		inventoryOf(item).andExpect(jsonPath("$.content[0].quantity").value(7));
	}

	@Test
	void 確定済みの入荷はもう一度確定できない() throws Exception {
		int item = newItem();
		int loc = newLocation();
		String order = createOrder(item, 1);
		int lineId = JsonPath.read(order, "$.lines[0].id");
		String body = """
				{"lines":[{"lineId":%d,"receivedQty":1,"locationId":%d}]}
				""".formatted(lineId, loc);
		postJson("/api/inbound-orders/" + idOf(order) + "/receive", body, admin, 200);
		postJson("/api/inbound-orders/" + idOf(order) + "/receive", body, admin, 409);
		inventoryOf(item).andExpect(jsonPath("$.content[0].quantity").value(1));
	}

	@Test
	void 同時に2人が確定しても在庫は1回分しか増えない() throws Exception {
		int item = newItem();
		int loc = newLocation();
		String order = createOrder(item, 8);
		long orderId = idOf(order);
		long lineId = ((Number) JsonPath.read(order, "$.lines[0].id")).longValue();
		ReceiveRequest req = new ReceiveRequest(List.of(new ReceiveLine(lineId, 8, (long) loc)));

		CountDownLatch start = new CountDownLatch(1);
		Callable<String> task = () -> {
			start.await();
			try {
				inboundService.receive(orderId, req, "admin");
				return "ok";
			} catch (ConflictException e) {
				return "conflict";
			}
		};
		try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
			Future<String> a = pool.submit(task);
			Future<String> b = pool.submit(task);
			start.countDown(); // 2 つのスレッドを同時に開始
			assertThat(List.of(a.get(), b.get())).containsExactlyInAnyOrder("ok", "conflict");
		}
		inventoryOf(item).andExpect(jsonPath("$.content[0].quantity").value(8));
	}

	@Test
	void 入荷数量が1以上なのにロケーションがないと400() throws Exception {
		String order = createOrder(newItem(), 2);
		int lineId = JsonPath.read(order, "$.lines[0].id");
		String res = postJson("/api/inbound-orders/" + idOf(order) + "/receive", """
				{"lines":[{"lineId":%d,"receivedQty":2}]}
				""".formatted(lineId), admin, 400);
		assertThat((String) JsonPath.read(res, "$.detail")).contains("ロケーション");
	}

	@Test
	void 出荷先を仕入先に指定すると400_同じ商品の重複も400() throws Exception {
		int item = newItem();
		postJson("/api/inbound-orders", """
				{"supplierId":%d,"scheduledDate":"2026-12-10","lines":[{"itemId":%d,"plannedQty":1}]}
				""".formatted(supplierId("CUS-001"), item), admin, 400);
		postJson("/api/inbound-orders", """
				{"supplierId":%d,"scheduledDate":"2026-12-10",
				 "lines":[{"itemId":%d,"plannedQty":1},{"itemId":%d,"plannedQty":2}]}
				""".formatted(supplierId("SUP-001"), item, item), admin, 400);
	}

	@Test
	void 作業者は予定を登録できないが_実績は登録できる() throws Exception {
		String operator = TestAuth.operator(mvc);
		int item = newItem();
		int loc = newLocation();
		postJson("/api/inbound-orders", """
				{"supplierId":%d,"scheduledDate":"2026-12-10","lines":[{"itemId":%d,"plannedQty":1}]}
				""".formatted(supplierId("SUP-001"), item), operator, 403);

		String order = createOrder(item, 1);
		int lineId = JsonPath.read(order, "$.lines[0].id");
		String res = postJson("/api/inbound-orders/" + idOf(order) + "/receive", """
				{"lines":[{"lineId":%d,"receivedQty":1,"locationId":%d}]}
				""".formatted(lineId, loc), operator, 200);
		assertThat((String) JsonPath.read(res, "$.receivedBy")).isEqualTo("operator");
	}

	@Test
	void 取消した入荷は確定できない() throws Exception {
		int item = newItem();
		int loc = newLocation();
		String order = createOrder(item, 1);
		int lineId = JsonPath.read(order, "$.lines[0].id");
		String cancelled = postJson("/api/inbound-orders/" + idOf(order) + "/cancel", "", admin, 200);
		assertThat((String) JsonPath.read(cancelled, "$.status")).isEqualTo("CANCELLED");
		postJson("/api/inbound-orders/" + idOf(order) + "/receive", """
				{"lines":[{"lineId":%d,"receivedQty":1,"locationId":%d}]}
				""".formatted(lineId, loc), admin, 409);
	}

	@Test
	void 状態で絞り込める() throws Exception {
		createOrder(newItem(), 1);
		mvc.perform(get("/api/inbound-orders").param("status", "PLANNED").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].status").value("PLANNED"))
				.andExpect(jsonPath("$.content[0].supplierName").value("株式会社さくら飲料"));
	}
}
