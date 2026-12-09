package com.example.wms.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.example.wms.TestAuth;
import com.example.wms.TestData;
import com.example.wms.TestcontainersConfig;
import com.jayway.jsonpath.JsonPath;

/**
 * デモデータを有効にして空の DB で起動し、ダッシュボードに見せたい状態になっていること、
 * 在庫・在庫履歴・引当の整合性が取れていることを確認する。
 * （プロパティが違うので他のテストとは別のアプリ・別の DB コンテナで動く）
 */
@SpringBootTest(properties = "app.demo-data.enabled=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class DemoDataSeederTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	DemoDataSeeder seeder;

	@Test
	void ダッシュボードの各項目にデータがある() throws Exception {
		String d = new TestData(mvc, TestAuth.admin(mvc)).get("/api/dashboard");

		assertThat((Integer) JsonPath.read(d, "$.inboundDueToday")).isEqualTo(2);
		assertThat((Integer) JsonPath.read(d, "$.inboundOverdue")).isEqualTo(1);
		assertThat((Integer) JsonPath.read(d, "$.inboundReceivedToday")).isEqualTo(1);
		assertThat((Integer) JsonPath.read(d, "$.outboundDueToday")).isEqualTo(3);
		assertThat((Integer) JsonPath.read(d, "$.outboundOverdue")).isEqualTo(1);
		assertThat((Integer) JsonPath.read(d, "$.outboundUnallocated")).isEqualTo(4);
		assertThat((Integer) JsonPath.read(d, "$.outboundAllocated")).isEqualTo(1);
		assertThat((Integer) JsonPath.read(d, "$.outboundShippedToday")).isEqualTo(1);
		assertThat((List<?>) JsonPath.read(d, "$.activeStocktakes")).isEmpty();

		// 直近 7 日間、毎日出庫がある
		List<Integer> outbound = JsonPath.read(d, "$.movements[*].outboundQty");
		assertThat(outbound).hasSize(7).allMatch(q -> q > 0);

		List<String> low = JsonPath.read(d, "$.lowStock[*].itemCode");
		assertThat(low).containsExactlyInAnyOrder("ITM-0004", "ITM-0006", "ITM-0008");
	}

	@Test
	void 在庫数は在庫履歴の合計と一致し_引当済数は引当済み出荷指示の合計と一致する() {
		List<Map<String, Object>> mismatch = jdbc.queryForList("""
				SELECT inv.item_id, inv.location_id, inv.quantity, COALESCE(SUM(t.quantity_change), 0) AS tx_sum
				FROM inventory inv
				LEFT JOIN inventory_transactions t ON t.item_id = inv.item_id AND t.location_id = inv.location_id
				GROUP BY inv.id
				HAVING inv.quantity <> COALESCE(SUM(t.quantity_change), 0)
				""");
		assertThat(mismatch).isEmpty();

		Integer allocated = jdbc.queryForObject("SELECT SUM(allocated_qty) FROM inventory", Integer.class);
		Integer fromOrders = jdbc.queryForObject("""
				SELECT COALESCE(SUM(a.qty), 0) FROM outbound_allocations a
				JOIN outbound_order_lines l ON l.id = a.line_id
				JOIN outbound_orders o ON o.id = l.outbound_order_id
				WHERE o.status = 'ALLOCATED'
				""", Integer.class);
		assertThat(allocated).isEqualTo(fromOrders).isEqualTo(30);
	}

	@Test
	void 伝票番号の日付は登録日と一致し_未来の日時はない() {
		Integer wrongNo = jdbc.queryForObject("""
				SELECT COUNT(*) FROM (
				  SELECT order_no AS no, created_at FROM inbound_orders
				  UNION ALL SELECT order_no, created_at FROM outbound_orders
				  UNION ALL SELECT stocktake_no, created_at FROM stocktakes) x
				WHERE split_part(no, '-', 2) <> to_char(created_at, 'YYYYMMDD')
				""", Integer.class);
		assertThat(wrongNo).isZero();

		Integer future = jdbc.queryForObject("""
				SELECT COUNT(*) FROM (
				  SELECT created_at FROM inbound_orders UNION ALL SELECT received_at FROM inbound_orders
				  UNION ALL SELECT created_at FROM outbound_orders UNION ALL SELECT shipped_at FROM outbound_orders
				  UNION ALL SELECT created_at FROM inventory_transactions) x
				WHERE created_at > now() + interval '1 minute'
				""", Integer.class);
		assertThat(future).isZero();
	}

	@Test
	void もう一度起動しても重複して作られない() {
		Integer before = jdbc.queryForObject("SELECT COUNT(*) FROM inbound_orders", Integer.class);
		seeder.run(null);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM inbound_orders", Integer.class)).isEqualTo(before);
	}

	@Test
	void リセットすると画面から変更したマスタと業務データが元に戻る() throws Exception {
		jdbc.update("UPDATE items SET name = '書き換えられた商品', active = false WHERE code = 'ITM-0001'");
		jdbc.update("DELETE FROM outbound_allocations");
		jdbc.update("UPDATE outbound_orders SET status = 'CANCELLED'");
		String before = jdbc.queryForObject("SELECT string_agg(order_no, ',' ORDER BY id) FROM inbound_orders",
				String.class);

		seeder.resetAndSeed();

		assertThat(jdbc.queryForObject("SELECT name FROM items WHERE code = 'ITM-0001'", String.class))
				.isEqualTo("ミネラルウォーター 500ml");
		assertThat(jdbc.queryForObject("SELECT string_agg(order_no, ',' ORDER BY id) FROM inbound_orders",
				String.class)).isEqualTo(before);
		assertThat(jdbc.queryForObject("SELECT SUM(allocated_qty) FROM inventory", Integer.class)).isEqualTo(30);
		ダッシュボードの各項目にデータがある();
	}
}
