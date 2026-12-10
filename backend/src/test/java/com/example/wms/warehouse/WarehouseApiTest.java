package com.example.wms.warehouse;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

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
class WarehouseApiTest {

	@Autowired
	MockMvc mvc;

	TestData data;

	@BeforeEach
	void setUp() throws Exception {
		data = new TestData(mvc, TestAuth.admin(mvc));
	}

	private static long latest(String scene) {
		return ((Number) JsonPath.read(scene, "$.latestTxId")).longValue();
	}

	@Test
	void sinceId_より後の入庫と出庫だけが_古い順に返る() throws Exception {
		String zone = TestData.uniqueZone();
		long loc = data.location("T-WH", zone);
		long item = data.item();
		String before = data.get("/api/warehouse/scene");
		long since = latest(before);
		int waitingBefore = JsonPath.read(before, "$.outboundWaitingCount");

		data.stock(item, loc, 20);
		long order = TestData.id(data.outboundOrder(item, 7));
		data.post("/api/outbound-orders/" + order + "/allocate", "", 200);

		String scene = data.get("/api/warehouse/scene?sinceId=" + since);
		assertThat(latest(scene)).isGreaterThan(since);
		List<Integer> stockQty = JsonPath.read(scene, "$.stock[?(@.locationId == " + loc + ")].quantity");
		List<Integer> allocated = JsonPath.read(scene, "$.stock[?(@.locationId == " + loc + ")].allocatedQty");
		assertThat(stockQty).containsExactly(20);
		assertThat(allocated).containsExactly(7);
		// 引当済みの出荷指示は「出荷待ち」として数えられる
		assertThat((Integer) JsonPath.read(scene, "$.outboundWaitingCount")).isEqualTo(waitingBefore + 1);

		data.post("/api/outbound-orders/" + order + "/ship", "", 200);
		String afterShip = data.get("/api/warehouse/scene?sinceId=" + since);
		List<String> types = JsonPath.read(afterShip, "$.events[?(@.locationId == " + loc + ")].txType");
		List<Integer> changes = JsonPath.read(afterShip, "$.events[?(@.locationId == " + loc + ")].quantityChange");
		assertThat(types).containsExactly("INBOUND", "OUTBOUND");
		assertThat(changes).containsExactly(20, -7);

		// 最新 ID を渡すと、新しい履歴はない
		String none = data.get("/api/warehouse/scene?sinceId=" + latest(afterShip));
		assertThat((List<?>) JsonPath.read(none, "$.events")).isEmpty();
	}

	@Test
	void sinceId_を省略すると履歴は返さず_棚卸中のエリアと進捗が返る() throws Exception {
		String zone = TestData.uniqueZone();
		data.stock(data.item(), data.location("T-WH", zone), 5);
		data.post("/api/stocktakes", "{\"zone\":\"%s\"}".formatted(zone), 201);

		String scene = data.get("/api/warehouse/scene");
		assertThat((List<?>) JsonPath.read(scene, "$.events")).isEmpty();
		List<Integer> lineCount = JsonPath.read(scene, "$.stocktakes[?(@.zone == '" + zone + "')].lineCount");
		List<Integer> counted = JsonPath.read(scene, "$.stocktakes[?(@.zone == '" + zone + "')].countedCount");
		assertThat(lineCount).containsExactly(1);
		assertThat(counted).containsExactly(0);
		List<String> zones = JsonPath.read(scene, "$.locations[*].zone");
		assertThat(zones).contains(zone);
	}

	@Test
	void recent_で直近の履歴を指定件数だけ返す() throws Exception {
		long item = data.item();
		long loc = data.location("T-WH");
		data.stock(item, loc, 3);
		data.stock(item, loc, 4);

		String scene = data.get("/api/warehouse/scene?recent=2");
		List<Integer> changes = JsonPath.read(scene, "$.events[*].quantityChange");
		assertThat(changes).hasSize(2);
		assertThat((Integer) JsonPath.read(scene, "$.events[1].id")).isEqualTo((int) latest(scene));
	}
}
