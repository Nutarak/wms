package com.example.wms.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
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
class DashboardApiTest {

	@Autowired
	MockMvc mvc;

	TestData data;

	@BeforeEach
	void setUp() throws Exception {
		data = new TestData(mvc, TestAuth.admin(mvc));
	}


	@Test
	void 今日の日付は日本時間で_直近7日の入出庫が集計される() throws Exception {
		String before = data.get("/api/dashboard");
		LocalDate todayJst = LocalDate.now(ZoneId.of("Asia/Tokyo"));
		assertThat((String) JsonPath.read(before, "$.today")).isEqualTo(todayJst.toString());
		assertThat((List<?>) JsonPath.read(before, "$.movements")).hasSize(7);
		assertThat((String) JsonPath.read(before, "$.movements[6].date")).isEqualTo(todayJst.toString());
		int inBefore = JsonPath.read(before, "$.movements[6].inboundQty");
		int outBefore = JsonPath.read(before, "$.movements[6].outboundQty");

		long item = data.item();
		data.stock(item, data.location("T-DB"), 12);
		long order = TestData.id(data.outboundOrder(item, 5));
		data.post("/api/outbound-orders/" + order + "/allocate", "", 200);
		data.post("/api/outbound-orders/" + order + "/ship", "", 200);

		String after = data.get("/api/dashboard");
		assertThat((Integer) JsonPath.read(after, "$.movements[6].inboundQty")).isEqualTo(inBefore + 12);
		assertThat((Integer) JsonPath.read(after, "$.movements[6].outboundQty")).isEqualTo(outBefore + 5);
	}

	@Test
	void 引当可能数が安全在庫数を下回る商品が在庫アラートに出る() throws Exception {
		String code = "T-LOW-" + System.nanoTime();
		long item = TestData.id(data.post("/api/items", """
				{"code":"%s","name":"安全在庫テスト","unit":"個","safetyStock":10}
				""".formatted(code), 201));
		data.stock(item, data.location("T-DB"), 3);

		String res = data.get("/api/dashboard");
		List<String> codes = JsonPath.read(res, "$.lowStock[*].itemCode");
		assertThat(codes).contains(code);
		List<Integer> available = JsonPath.read(res, "$.lowStock[?(@.itemCode == '" + code + "')].availableQty");
		assertThat(available).containsExactly(3);
		assertThat((Integer) JsonPath.read(res, "$.lowStockCount")).isGreaterThanOrEqualTo(1);
	}
}
