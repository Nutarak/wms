package com.example.wms.stocktake;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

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
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class StocktakeApiTest {

	@Autowired
	MockMvc mvc;

	TestData data;

	@BeforeEach
	void setUp() throws Exception {
		data = new TestData(mvc, TestAuth.admin(mvc));
	}

	private String start(String zone, int expectedStatus) throws Exception {
		return data.post("/api/stocktakes", zone == null ? "{}" : "{\"zone\":\"%s\"}".formatted(zone), expectedStatus);
	}

	private int quantity(long itemId) throws Exception {
		return data.inventoryRows(itemId).stream().mapToInt(r -> ((Number) r.get("quantity")).intValue()).sum();
	}

	private long lineIdOf(String stocktake, long itemId) {
		List<Integer> ids = JsonPath.read(stocktake, "$.lines[?(@.itemId == " + itemId + ")].id");
		return ids.get(0);
	}

	private String saveCount(long stocktakeId, long lineId, Integer qty, TestData as, int expectedStatus)
			throws Exception {
		String body = "{\"lines\":[{\"lineId\":%d,\"countedQty\":%s}]}".formatted(lineId, qty);
		return as.put("/api/stocktakes/" + stocktakeId + "/counts", body, expectedStatus);
	}

	@Test
	void 開始して実数を入力し確定すると在庫が実数になり_差異が履歴に残る() throws Exception {
		String zone = TestData.uniqueZone();
		long a = data.item();
		long b = data.item();
		data.stock(a, data.location("T-ST", zone), 10);
		data.stock(b, data.location("T-ST", zone), 5);

		String st = start(zone, 201);
		long id = TestData.id(st);
		assertThat((String) JsonPath.read(st, "$.status")).isEqualTo("IN_PROGRESS");
		assertThat((String) JsonPath.read(st, "$.stocktakeNo")).matches("ST-\\d{8}-\\d{5}");
		assertThat((List<?>) JsonPath.read(st, "$.lines")).hasSize(2);
		List<Integer> bookQty = JsonPath.read(st, "$.lines[?(@.itemId == " + a + ")].bookQty");
		assertThat(bookQty).containsExactly(10);

		// A だけ入力して確定 → 未入力があるので 400
		saveCount(id, lineIdOf(st, a), 8, data, 200);
		String res = data.post("/api/stocktakes/" + id + "/complete", "", 400);
		assertThat((String) JsonPath.read(res, "$.detail")).contains("未入力の明細が 1 件");

		saveCount(id, lineIdOf(st, b), 5, data, 200);
		String done = data.post("/api/stocktakes/" + id + "/complete", "", 200);
		assertThat((String) JsonPath.read(done, "$.status")).isEqualTo("COMPLETED");

		assertThat(quantity(a)).isEqualTo(8);
		assertThat(quantity(b)).isEqualTo(5);

		String no = JsonPath.read(st, "$.stocktakeNo");
		String history = data.get("/api/inventory/transactions?keyword=" + no);
		assertThat((Integer) JsonPath.read(history, "$.total")).isEqualTo(1); // 差異のない B は履歴なし
		assertThat((String) JsonPath.read(history, "$.content[0].txType")).isEqualTo("ADJUST");
		assertThat((Integer) JsonPath.read(history, "$.content[0].quantityChange")).isEqualTo(-2);

		String list = data.get("/api/stocktakes?status=COMPLETED");
		List<Integer> diffCount = JsonPath.read(list, "$.content[?(@.id == " + id + ")].diffCount");
		assertThat(diffCount).containsExactly(1);
	}

	@Test
	void 棚卸中のエリアは入庫も引当も出荷もできず_取消すると戻る() throws Exception {
		String zone = TestData.uniqueZone();
		long item = data.item();
		long loc = data.location("T-ST", zone);
		data.stock(item, loc, 10);

		// 棚卸の前に引当しておいた出荷指示
		long allocatedOrder = TestData.id(data.outboundOrder(item, 3));
		data.post("/api/outbound-orders/" + allocatedOrder + "/allocate", "", 200);

		long id = TestData.id(start(zone, 201));

		// 出荷できない
		String ship = data.post("/api/outbound-orders/" + allocatedOrder + "/ship", "", 409);
		assertThat((String) JsonPath.read(ship, "$.detail")).contains("棚卸中");
		// 新しい引当もできない（棚卸中の在庫は引当可能数に入らない）
		long newOrder = TestData.id(data.outboundOrder(item, 1));
		String alloc = data.post("/api/outbound-orders/" + newOrder + "/allocate", "", 409);
		assertThat((String) JsonPath.read(alloc, "$.detail")).contains("引当可能 0");
		// 入庫もできない
		String inbound = data.post("/api/inbound-orders", """
				{"supplierId":%d,"scheduledDate":"2026-12-10","lines":[{"itemId":%d,"plannedQty":1}]}
				""".formatted(data.partner("SUP-001"), item), 201);
		int lineId = JsonPath.read(inbound, "$.lines[0].id");
		String recv = data.post("/api/inbound-orders/" + TestData.id(inbound) + "/receive", """
				{"lines":[{"lineId":%d,"receivedQty":1,"locationId":%d}]}
				""".formatted(lineId, loc), 400);
		assertThat((String) JsonPath.read(recv, "$.detail")).contains("棚卸中のため入庫できません");

		// 取消すると出荷できる
		data.post("/api/stocktakes/" + id + "/cancel", "", 200);
		data.post("/api/outbound-orders/" + allocatedOrder + "/ship", "", 200);
		assertThat(quantity(item)).isEqualTo(7);
	}

	@Test
	void 実数が引当済数より少ないと確定できず_在庫は変わらない() throws Exception {
		String zone = TestData.uniqueZone();
		long item = data.item();
		data.stock(item, data.location("T-ST", zone), 10);
		data.post("/api/outbound-orders/" + TestData.id(data.outboundOrder(item, 6)) + "/allocate", "", 200);

		String st = start(zone, 201);
		long id = TestData.id(st);
		saveCount(id, lineIdOf(st, item), 4, data, 200);
		String res = data.post("/api/stocktakes/" + id + "/complete", "", 409);
		assertThat((String) JsonPath.read(res, "$.detail")).contains("実数 4、引当済 6");
		assertThat(quantity(item)).isEqualTo(10);
		data.post("/api/stocktakes/" + id + "/cancel", "", 200);
	}

	@Test
	void 同じエリアや全エリアと重なる棚卸は開始できない() throws Exception {
		String zone = TestData.uniqueZone();
		data.stock(data.item(), data.location("T-ST", zone), 1);
		long id = TestData.id(start(zone, 201));
		try {
			String res = start(zone, 409);
			assertThat((String) JsonPath.read(res, "$.detail")).contains("棚卸中のものがあります");
			start(null, 409); // 全エリアも重なる
		} finally {
			data.post("/api/stocktakes/" + id + "/cancel", "", 200);
		}
	}

	@Test
	void 在庫のないエリアや存在しないエリアは開始できない() throws Exception {
		String empty = TestData.uniqueZone();
		data.location("T-ST", empty);
		assertThat((String) JsonPath.read(start(empty, 400), "$.detail")).contains("在庫がありません");
		start("NO-SUCH-ZONE", 400);
	}

	@Test
	void 作業者は実数を入力できるが_開始と確定はできない() throws Exception {
		String zone = TestData.uniqueZone();
		long item = data.item();
		data.stock(item, data.location("T-ST", zone), 3);
		TestData operator = new TestData(mvc, TestAuth.operator(mvc));
		operator.post("/api/stocktakes", "{\"zone\":\"%s\"}".formatted(zone), 403);

		String st = start(zone, 201);
		long id = TestData.id(st);
		String saved = saveCount(id, lineIdOf(st, item), 3, operator, 200);
		List<Map<String, Object>> lines = JsonPath.read(saved, "$.lines");
		assertThat(lines.get(0).get("countedBy")).isEqualTo("operator");
		operator.post("/api/stocktakes/" + id + "/complete", "", 403);
		data.post("/api/stocktakes/" + id + "/complete", "", 200);
	}
}
