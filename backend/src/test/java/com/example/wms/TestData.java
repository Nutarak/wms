package com.example.wms;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.jayway.jsonpath.JsonPath;

/** テスト用データを API 経由で作る。コードに連番を付けて、テスト同士でデータが混ざらないようにする。 */
public final class TestData {

	private static final AtomicInteger SEQ = new AtomicInteger();

	private final MockMvc mvc;
	private final String auth;

	public TestData(MockMvc mvc, String auth) {
		this.mvc = mvc;
		this.auth = auth;
	}

	public String post(String url, String json, int expectedStatus) throws Exception {
		return mvc.perform(MockMvcRequestBuilders.post(url)
				.header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().is(expectedStatus))
				.andReturn().getResponse().getContentAsString();
	}

	public String put(String url, String json, int expectedStatus) throws Exception {
		return mvc.perform(MockMvcRequestBuilders.put(url)
				.header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().is(expectedStatus))
				.andReturn().getResponse().getContentAsString();
	}

	public String get(String url) throws Exception {
		return mvc.perform(MockMvcRequestBuilders.get(url)
				.header("Authorization", auth))
				.andReturn().getResponse().getContentAsString();
	}

	public long item() throws Exception {
		return id(post("/api/items", """
				{"code":"T-DATA-ITEM-%d","name":"テスト商品","unit":"個","safetyStock":0}
				""".formatted(SEQ.incrementAndGet()), 201));
	}

	public long location(String codePrefix) throws Exception {
		return location(codePrefix, "T");
	}

	public long location(String codePrefix, String zone) throws Exception {
		return id(post("/api/locations", """
				{"code":"%s-%d","zone":"%s"}
				""".formatted(codePrefix, SEQ.incrementAndGet(), zone), 201));
	}

	/** テストごとに重ならないエリア名（棚卸中のエリアは入出庫停止になるため） */
	public static String uniqueZone() {
		return "TZ" + SEQ.incrementAndGet();
	}

	public long partner(String code) throws Exception {
		return ((Number) JsonPath.read(get("/api/partners?keyword=" + code), "$.content[0].id")).longValue();
	}

	/** 入荷予定を作って確定し、在庫を qty 個作る */
	public void stock(long itemId, long locationId, int qty) throws Exception {
		String order = post("/api/inbound-orders", """
				{"supplierId":%d,"scheduledDate":"2026-12-10","lines":[{"itemId":%d,"plannedQty":%d}]}
				""".formatted(partner("SUP-001"), itemId, qty), 201);
		int lineId = JsonPath.read(order, "$.lines[0].id");
		post("/api/inbound-orders/" + id(order) + "/receive", """
				{"lines":[{"lineId":%d,"receivedQty":%d,"locationId":%d}]}
				""".formatted(lineId, qty, locationId), 200);
	}

	/** 出荷指示を作る。itemIdAndQty は [商品ID, 数量, 商品ID, 数量, ...] */
	public String outboundOrder(long... itemIdAndQty) throws Exception {
		StringBuilder lines = new StringBuilder();
		for (int i = 0; i < itemIdAndQty.length; i += 2) {
			if (i > 0) lines.append(',');
			lines.append("{\"itemId\":%d,\"orderedQty\":%d}".formatted(itemIdAndQty[i], itemIdAndQty[i + 1]));
		}
		return post("/api/outbound-orders", """
				{"customerId":%d,"scheduledDate":"2026-12-11","lines":[%s]}
				""".formatted(partner("CUS-001"), lines), 201);
	}

	/** 商品の在庫行（ロケーションごと）の JSON 配列 */
	public List<Map<String, Object>> inventoryRows(long itemId) throws Exception {
		String code = JsonPath.read(get("/api/items/" + itemId), "$.code");
		return JsonPath.read(get("/api/inventory?keyword=" + code), "$.content");
	}

	public static long id(String json) {
		return ((Number) JsonPath.read(json, "$.id")).longValue();
	}
}
