package com.example.wms.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.example.wms.TestAuth;
import com.example.wms.TestData;
import com.example.wms.TestcontainersConfig;
import com.example.wms.common.ConflictException;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class OutboundApiTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	OutboundService outboundService;

	TestData data;

	@BeforeEach
	void setUp() throws Exception {
		data = new TestData(mvc, TestAuth.admin(mvc));
	}

	private int total(List<Map<String, Object>> rows, String field) {
		return rows.stream().mapToInt(r -> ((Number) r.get(field)).intValue()).sum();
	}

	@Test
	void 引当して出荷確定すると在庫が減り_履歴が残る() throws Exception {
		long item = data.item();
		long loc = data.location("T-OUT-A");
		data.stock(item, loc, 10);

		String order = data.outboundOrder(item, 4);
		long id = TestData.id(order);
		assertThat((String) JsonPath.read(order, "$.status")).isEqualTo("ORDERED");
		assertThat((String) JsonPath.read(order, "$.orderNo")).matches("OUT-\\d{8}-\\d{5}");

		String allocated = data.post("/api/outbound-orders/" + id + "/allocate", "", 200);
		assertThat((String) JsonPath.read(allocated, "$.status")).isEqualTo("ALLOCATED");
		assertThat((Integer) JsonPath.read(allocated, "$.picks[0].qty")).isEqualTo(4);

		// 引当後：在庫数は 10 のまま、引当済 4、引当可能 6
		var rows = data.inventoryRows(item);
		assertThat(total(rows, "quantity")).isEqualTo(10);
		assertThat(total(rows, "allocatedQty")).isEqualTo(4);
		assertThat(total(rows, "availableQty")).isEqualTo(6);

		String shipped = data.post("/api/outbound-orders/" + id + "/ship", "", 200);
		assertThat((String) JsonPath.read(shipped, "$.status")).isEqualTo("SHIPPED");
		assertThat((String) JsonPath.read(shipped, "$.shippedBy")).isEqualTo("admin");

		rows = data.inventoryRows(item);
		assertThat(total(rows, "quantity")).isEqualTo(6);
		assertThat(total(rows, "allocatedQty")).isZero();

		String orderNo = JsonPath.read(order, "$.orderNo");
		String history = data.get("/api/inventory/transactions?keyword=" + orderNo);
		assertThat((String) JsonPath.read(history, "$.content[0].txType")).isEqualTo("OUTBOUND");
		assertThat((Integer) JsonPath.read(history, "$.content[0].quantityChange")).isEqualTo(-4);
		assertThat((Integer) JsonPath.read(history, "$.content[0].quantityAfter")).isEqualTo(6);
	}

	@Test
	void 一つの棚で足りなければ複数の棚から棚番順に引当する() throws Exception {
		long item = data.item();
		long locB = data.location("T-OUT-B");
		long locA = data.location("T-OUT-A"); // 後で作るが棚番は A の方が若い
		data.stock(item, locB, 5);
		data.stock(item, locA, 3);

		String allocated = data.post("/api/outbound-orders/" + TestData.id(data.outboundOrder(item, 6)) + "/allocate",
				"", 200);
		List<String> locations = JsonPath.read(allocated, "$.picks[*].locationCode");
		List<Integer> qtys = JsonPath.read(allocated, "$.picks[*].qty");
		assertThat(locations.get(0)).startsWith("T-OUT-A");
		assertThat(qtys).containsExactly(3, 3);
	}

	@Test
	void 在庫が足りないと何も引当されず_不足している商品がわかる() throws Exception {
		long enough = data.item();
		long short1 = data.item();
		long loc = data.location("T-OUT-C");
		data.stock(enough, loc, 10);
		data.stock(short1, loc, 2);

		long id = TestData.id(data.outboundOrder(enough, 5, short1, 3));
		String res = data.post("/api/outbound-orders/" + id + "/allocate", "", 409);
		assertThat((String) JsonPath.read(res, "$.detail")).contains("必要 3／引当可能 2");

		// 足りていた商品も引当されていない（全部か、何もしないか）
		assertThat(total(data.inventoryRows(enough), "allocatedQty")).isZero();
		assertThat((String) JsonPath.read(data.get("/api/outbound-orders/" + id), "$.status")).isEqualTo("ORDERED");
	}

	@Test
	void 他の出荷指示が引当済みの在庫は使えない() throws Exception {
		long item = data.item();
		data.stock(item, data.location("T-OUT-D"), 10);
		data.post("/api/outbound-orders/" + TestData.id(data.outboundOrder(item, 6)) + "/allocate", "", 200);
		String res = data.post("/api/outbound-orders/" + TestData.id(data.outboundOrder(item, 5)) + "/allocate", "",
				409);
		assertThat((String) JsonPath.read(res, "$.detail")).contains("必要 5／引当可能 4");
	}

	@Test
	void 引当済みを取消すると引当が解除される() throws Exception {
		long item = data.item();
		data.stock(item, data.location("T-OUT-E"), 10);
		long id = TestData.id(data.outboundOrder(item, 7));
		data.post("/api/outbound-orders/" + id + "/allocate", "", 200);

		String cancelled = data.post("/api/outbound-orders/" + id + "/cancel", "", 200);
		assertThat((String) JsonPath.read(cancelled, "$.status")).isEqualTo("CANCELLED");
		assertThat(total(data.inventoryRows(item), "allocatedQty")).isZero();
		data.post("/api/outbound-orders/" + id + "/ship", "", 409);
	}

	@Test
	void 同時に引当しても在庫以上には引当されない() throws Exception {
		long item = data.item();
		data.stock(item, data.location("T-OUT-F"), 10);
		// 7 個ずつの出荷指示を 2 つ → 合計 14 > 在庫 10 なので片方だけ成功するはず
		long a = TestData.id(data.outboundOrder(item, 7));
		long b = TestData.id(data.outboundOrder(item, 7));

		assertThat(runConcurrently(List.of(a, b))).containsExactlyInAnyOrder("ok", "conflict");
		var rows = data.inventoryRows(item);
		assertThat(total(rows, "allocatedQty")).isEqualTo(7);
		assertThat(total(rows, "availableQty")).isEqualTo(3);
	}

	@Test
	void 多数同時に引当しても在庫数を超えない() throws Exception {
		long item = data.item();
		data.stock(item, data.location("T-OUT-G"), 10);
		// 3 個ずつの出荷指示を 5 つ（合計 15）→ 成功は 3 つ（9 個）まで
		List<Long> ids = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			ids.add(TestData.id(data.outboundOrder(item, 3)));
		}
		List<String> results = runConcurrently(ids);
		assertThat(results.stream().filter("ok"::equals).count()).isEqualTo(3);
		assertThat(total(data.inventoryRows(item), "allocatedQty")).isEqualTo(9);
	}

	/** 複数の出荷指示を同時に引当し、それぞれの結果（ok / conflict）を返す */
	private List<String> runConcurrently(List<Long> orderIds) throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		try (ExecutorService pool = Executors.newFixedThreadPool(orderIds.size())) {
			List<Future<String>> futures = new ArrayList<>();
			for (long id : orderIds) {
				Callable<String> task = () -> {
					start.await();
					try {
						outboundService.allocate(id, "admin");
						return "ok";
					} catch (ConflictException e) {
						return "conflict";
					}
				};
				futures.add(pool.submit(task));
			}
			start.countDown();
			List<String> results = new ArrayList<>();
			for (Future<String> f : futures) {
				results.add(f.get());
			}
			return results;
		}
	}

	@Test
	void 出荷先に仕入先を指定すると400() throws Exception {
		long item = data.item();
		data.post("/api/outbound-orders", """
				{"customerId":%d,"scheduledDate":"2026-12-11","lines":[{"itemId":%d,"orderedQty":1}]}
				""".formatted(data.partner("SUP-001"), item), 400);
	}

	@Test
	void 作業者は指示を登録できないが_引当と出荷確定はできる() throws Exception {
		long item = data.item();
		data.stock(item, data.location("T-OUT-H"), 5);
		long id = TestData.id(data.outboundOrder(item, 2));

		TestData operator = new TestData(mvc, TestAuth.operator(mvc));
		operator.post("/api/outbound-orders", """
				{"customerId":%d,"scheduledDate":"2026-12-11","lines":[{"itemId":%d,"orderedQty":1}]}
				""".formatted(data.partner("CUS-001"), item), 403);
		operator.post("/api/outbound-orders/" + id + "/allocate", "", 200);
		String shipped = operator.post("/api/outbound-orders/" + id + "/ship", "", 200);
		assertThat((String) JsonPath.read(shipped, "$.shippedBy")).isEqualTo("operator");
	}

	@Test
	void 引当可能数を商品ごとに取得できる() throws Exception {
		long item = data.item();
		long none = data.item();
		data.stock(item, data.location("T-OUT-I"), 8);
		String res = data.get("/api/inventory/available?itemIds=" + item + "," + none);
		assertThat((Integer) JsonPath.read(res, "$['" + item + "']")).isEqualTo(8);
		assertThat((Integer) JsonPath.read(res, "$['" + none + "']")).isZero();
	}
}
