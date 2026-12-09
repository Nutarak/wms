package com.example.wms.demo;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.wms.inbound.InboundDtos;
import com.example.wms.inbound.InboundModels;
import com.example.wms.inbound.InboundService;
import com.example.wms.outbound.OutboundDtos;
import com.example.wms.outbound.OutboundModels;
import com.example.wms.outbound.OutboundService;
import com.example.wms.stocktake.StocktakeDtos;
import com.example.wms.stocktake.StocktakeModels;
import com.example.wms.stocktake.StocktakeService;

/**
 * デモ用の業務データ（入荷・出荷・棚卸）を作る。
 * <p>
 * 初回起動時（入荷データが 1 件もないとき）だけ実行する。データは画面から操作したときと同じ業務ロジック
 * （各サービス）を通して作るので、在庫数・在庫履歴・状態の整合性が取れている。そのうえで日時と伝票番号の日付を
 * 過去の日付に書き換え、「起動した日から見て直近 10 日間に業務があった倉庫」に見えるようにする。
 * </p>
 * 全体を 1 つのトランザクションで実行し、途中で失敗したら何も残さない。
 * <p>
 * 公開デモ環境では {@code app.demo-data.reset-on-startup=true} にして、起動のたびにマスタと業務データを
 * 作り直す（誰でも管理者でログインして操作できるため。ユーザーは消さない）。
 * </p>
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
	private static final ZoneId JST = ZoneId.of("Asia/Tokyo");
	private static final DateTimeFormatter YMD = DateTimeFormatter.BASIC_ISO_DATE;

	private final InboundService inboundService;
	private final OutboundService outboundService;
	private final StocktakeService stocktakeService;
	private final JdbcTemplate jdbc;
	private final TransactionTemplate tx;
	private final boolean resetOnStartup;

	private LocalDate today;

	public DemoDataSeeder(InboundService inboundService, OutboundService outboundService,
			StocktakeService stocktakeService, JdbcTemplate jdbc, TransactionTemplate tx,
			@Value("${app.demo-data.reset-on-startup:false}") boolean resetOnStartup) {
		this.inboundService = inboundService;
		this.outboundService = outboundService;
		this.stocktakeService = stocktakeService;
		this.jdbc = jdbc;
		this.tx = tx;
		this.resetOnStartup = resetOnStartup;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (resetOnStartup) {
			resetAndSeed();
			return;
		}
		if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM inbound_orders)", Boolean.class))) {
			return; // 既にデータがある
		}
		today = jdbc.queryForObject("SELECT current_date", LocalDate.class);
		tx.executeWithoutResult(status -> seed());
		log.info("デモ用の業務データを作成しました（基準日 {}）", today);
	}

	/** マスタ・業務データをすべて消して、デモ用のマスタと業務データを作り直す */
	public void resetAndSeed() {
		today = jdbc.queryForObject("SELECT current_date", LocalDate.class);
		tx.executeWithoutResult(status -> {
			jdbc.execute("""
					TRUNCATE inbound_orders, inbound_order_lines, outbound_orders, outbound_order_lines,
					  outbound_allocations, stocktakes, stocktake_lines, inventory, inventory_transactions,
					  items, locations, partners
					RESTART IDENTITY CASCADE""");
			for (String seq : List.of("inbound_order_no_seq", "outbound_order_no_seq", "stocktake_no_seq")) {
				jdbc.execute("ALTER SEQUENCE " + seq + " RESTART");
			}
			new ResourceDatabasePopulator(new ClassPathResource("db/demo/R__demo_master_data.sql"))
					.populate(DataSourceUtils.getConnection(jdbc.getDataSource()));
			seed();
		});
		log.info("デモデータをリセットしました（基準日 {}）", today);
	}

	/** シナリオ本体。日付は「今日から何日前か」で書く */
	private void seed() {
		// ---- 10〜9 日前：在庫の積み上げ（グラフの 7 日間より前） ----
		inbound(-10, "SUP-001", "09:30", "admin", "operator", Status.DONE,
				line("ITM-0001", 120, "A-01-01"), line("ITM-0002", 60, "A-01-02"), line("ITM-0007", 60, "A-01-02"));
		inbound(-10, "SUP-002", "14:00", "admin", "operator", Status.DONE,
				line("ITM-0003", 80, "A-02-01"), line("ITM-0004", 100, "B-01-01"), line("ITM-0006", 50, "A-02-01"));
		inbound(-9, "SUP-003", "10:15", "admin", "operator", Status.DONE,
				line("ITM-0005", 200, "B-01-02"), line("ITM-0008", 30, "A-02-01"));

		// ---- 直近 7 日間 ----
		inbound(-6, "SUP-001", "09:40", "admin", "operator", Status.DONE, line("ITM-0002", 30, "A-01-02"));
		outbound(-6, "CUS-001", "15:20", Status.DONE, out("ITM-0007", 10));

		inbound(-5, "SUP-003", "10:05", "admin", "operator", Status.DONE, line("ITM-0007", 20, "A-01-02"));
		outbound(-5, "CUS-001", "14:30", Status.DONE, out("ITM-0001", 30), out("ITM-0002", 20));

		outbound(-4, "CUS-002", "11:10", Status.DONE, out("ITM-0003", 25), out("ITM-0004", 40), out("ITM-0006", 15));
		outbound(-4, "CUS-001", "16:00", Status.DONE, out("ITM-0007", 20), out("ITM-0008", 10));

		// 予定 60 に対して 54 しか届かなかった（欠品 6）
		inbound(-3, "SUP-001", "09:20", "admin", "admin", Status.DONE, line("ITM-0001", 60, 54, "A-01-01"));
		// エリア B の棚卸：コピー用紙が 2 箱少なかった
		stocktake(-3, "B", "11:00", "17:30", "月末前の定期棚卸（エリア B）", Map.of("ITM-0004", -2));
		outbound(-3, "CUS-002", "18:00", Status.DONE, out("ITM-0005", 80));

		inbound(-2, "SUP-002", "10:30", "admin", "operator", Status.DONE, line("ITM-0003", 40, "A-02-01"));
		outbound(-2, "CUS-001", "15:45", Status.DONE, out("ITM-0001", 50), out("ITM-0002", 25));

		inbound(-1, "SUP-003", "09:50", "admin", "operator", Status.DONE, line("ITM-0005", 60, "B-01-02"));
		inbound(-1, "SUP-003", "11:00", "admin", null, Status.CANCELLED, line("ITM-0008", 20, null));
		outbound(-1, "CUS-002", "14:10", Status.DONE, out("ITM-0006", 20), out("ITM-0004", 30), out("ITM-0003", 30));
		outbound(-1, "CUS-001", "16:40", Status.DONE, out("ITM-0008", 15));

		// ---- 今日（時刻は書き換えない＝起動した時刻） ----
		inbound(0, "SUP-001", null, "admin", "operator", Status.DONE, line("ITM-0002", 40, "C-01-01"));
		outbound(0, "CUS-001", null, Status.DONE, out("ITM-0001", 40));
		outbound(0, "CUS-002", null, Status.ALLOCATED, out("ITM-0004", 10), out("ITM-0003", 20));
		outbound(0, "CUS-001", null, Status.OPEN, out("ITM-0007", 15), out("ITM-0001", 30));
		outbound(0, "CUS-002", null, Status.OPEN, out("ITM-0005", 50));

		// 予定日を過ぎている（ダッシュボードの「遅延」）
		inboundPlanned(-1, -2, "SUP-001", line("ITM-0007", 30, null));
		outboundOpen(-1, -2, "CUS-001", out("ITM-0002", 10));

		// 今日・明日の入荷予定
		inboundPlanned(0, -1, "SUP-002", line("ITM-0006", 60, null), line("ITM-0003", 50, null));
		inboundPlanned(0, -1, "SUP-003", line("ITM-0008", 40, null));
		inboundPlanned(1, -1, "SUP-002", line("ITM-0004", 100, null));
		outboundOpen(1, -1, "CUS-002", out("ITM-0006", 10));
	}

	// ======================================================================
	// シナリオ記述用の部品
	// ======================================================================

	private enum Status {
		/** 入荷予定 / 出荷指示のまま */
		OPEN,
		/** 引当済（出荷のみ） */
		ALLOCATED,
		/** 入荷済 / 出荷済 */
		DONE,
		CANCELLED
	}

	private record InLine(String itemCode, int plannedQty, int receivedQty, String locationCode) {
	}

	private record OutLine(String itemCode, int qty) {
	}

	private static InLine line(String itemCode, int qty, String locationCode) {
		return new InLine(itemCode, qty, qty, locationCode);
	}

	private static InLine line(String itemCode, int planned, int received, String locationCode) {
		return new InLine(itemCode, planned, received, locationCode);
	}

	private static OutLine out(String itemCode, int qty) {
		return new OutLine(itemCode, qty);
	}

	/** 入荷：day 日に登録して（状態によっては）その日のうちに入荷確定・取消する */
	private void inbound(int day, String supplier, String time, String createdBy, String receivedBy, Status status,
			InLine... lines) {
		InboundModels.Detail order = inboundService.create(new InboundDtos.CreateRequest(
				id("partners", supplier), today.plusDays(day), null,
				List.of(lines).stream().map(l -> new InboundDtos.LineRequest(id("items", l.itemCode()), l.plannedQty()))
						.toList()),
				createdBy);
		long id = order.header().id();
		if (status == Status.DONE) {
			List<InboundDtos.ReceiveLine> receive = new ArrayList<>();
			for (int i = 0; i < lines.length; i++) {
				receive.add(new InboundDtos.ReceiveLine(order.lines().get(i).id(), lines[i].receivedQty(),
						id("locations", lines[i].locationCode())));
			}
			inboundService.receive(id, new InboundDtos.ReceiveRequest(receive), receivedBy);
		} else if (status == Status.CANCELLED) {
			inboundService.cancel(id);
		}
		if (time != null) {
			OffsetDateTime created = at(day, time).minusHours(1);
			OffsetDateTime done = at(day, time);
			String newNo = redate(order.header().orderNo(), created);
			jdbc.update("""
					UPDATE inbound_orders SET order_no = ?, created_at = ?, updated_at = ?,
					  received_at = CASE WHEN received_at IS NULL THEN NULL ELSE ? END
					WHERE id = ?""", newNo, created, done, done, id);
			retagTransactions(order.header().orderNo(), newNo, done);
		}
	}

	/** まだ入荷していない入荷予定（scheduledDay が予定日、createdDay に登録） */
	private void inboundPlanned(int scheduledDay, int createdDay, String supplier, InLine... lines) {
		InboundModels.Detail order = inboundService.create(new InboundDtos.CreateRequest(
				id("partners", supplier), today.plusDays(scheduledDay), null,
				List.of(lines).stream().map(l -> new InboundDtos.LineRequest(id("items", l.itemCode()), l.plannedQty()))
						.toList()),
				"admin");
		OffsetDateTime created = at(createdDay, "16:30");
		jdbc.update("UPDATE inbound_orders SET order_no = ?, created_at = ?, updated_at = ? WHERE id = ?",
				redate(order.header().orderNo(), created), created, created, order.header().id());
	}

	/** 出荷：day 日に登録して、状態に応じて引当・出荷確定・取消まで進める */
	private void outbound(int day, String customer, String time, Status status, OutLine... lines) {
		OutboundModels.Detail order = createOutbound(day, customer, lines);
		long id = order.header().id();
		if (status == Status.ALLOCATED || status == Status.DONE) {
			outboundService.allocate(id, "operator");
		}
		if (status == Status.DONE) {
			outboundService.ship(id, "operator");
		}
		if (status == Status.CANCELLED) {
			outboundService.cancel(id, "admin");
		}
		if (time != null) {
			OffsetDateTime created = at(day, time).minusHours(3);
			OffsetDateTime allocated = at(day, time).minusHours(1);
			OffsetDateTime shipped = at(day, time);
			String newNo = redate(order.header().orderNo(), created);
			jdbc.update("""
					UPDATE outbound_orders SET order_no = ?, created_at = ?, updated_at = ?,
					  allocated_at = CASE WHEN allocated_at IS NULL THEN NULL ELSE ? END,
					  shipped_at   = CASE WHEN shipped_at   IS NULL THEN NULL ELSE ? END
					WHERE id = ?""", newNo, created, shipped, allocated, shipped, id);
			retagTransactions(order.header().orderNo(), newNo, shipped);
		}
	}

	/** まだ引当していない出荷指示（scheduledDay が予定日、createdDay に登録） */
	private void outboundOpen(int scheduledDay, int createdDay, String customer, OutLine... lines) {
		OutboundModels.Detail order = createOutbound(scheduledDay, customer, lines);
		OffsetDateTime created = at(createdDay, "17:00");
		jdbc.update("UPDATE outbound_orders SET order_no = ?, created_at = ?, updated_at = ? WHERE id = ?",
				redate(order.header().orderNo(), created), created, created, order.header().id());
	}

	private OutboundModels.Detail createOutbound(int scheduledDay, String customer, OutLine... lines) {
		return outboundService.create(new OutboundDtos.CreateRequest(
				id("partners", customer), today.plusDays(scheduledDay), null,
				List.of(lines).stream().map(l -> new OutboundDtos.LineRequest(id("items", l.itemCode()), l.qty()))
						.toList()),
				"admin");
	}

	/** 棚卸：zone の在庫を数え、diffs（商品コード → 差異）以外は帳簿どおりとして確定する */
	private void stocktake(int day, String zone, String startTime, String endTime, String note,
			Map<String, Integer> diffs) {
		StocktakeModels.Detail st = stocktakeService.create(new StocktakeDtos.CreateRequest(zone, note), "admin");
		List<StocktakeDtos.Count> counts = st.lines().stream()
				.map(l -> new StocktakeDtos.Count(l.id(), l.bookQty() + diffs.getOrDefault(l.itemCode(), 0)))
				.toList();
		stocktakeService.saveCounts(st.header().id(), new StocktakeDtos.CountsRequest(counts), "operator");
		stocktakeService.complete(st.header().id(), "admin");

		OffsetDateTime start = at(day, startTime);
		OffsetDateTime end = at(day, endTime);
		String newNo = redate(st.header().stocktakeNo(), start);
		jdbc.update("""
				UPDATE stocktakes SET stocktake_no = ?, created_at = ?, completed_at = ?, updated_at = ?
				WHERE id = ?""", newNo, start, end, end, st.header().id());
		jdbc.update("UPDATE stocktake_lines SET counted_at = ? WHERE stocktake_id = ?", end.minusHours(1),
				st.header().id());
		retagTransactions(st.header().stocktakeNo(), newNo, end);
	}

	// ======================================================================

	private long id(String table, String code) {
		return jdbc.queryForObject("SELECT id FROM " + table + " WHERE code = ?", Long.class, code);
	}

	/** 今日から day 日後（負なら前）の time（日本時間） */
	private OffsetDateTime at(int day, String time) {
		return today.plusDays(day).atTime(LocalTime.parse(time)).atZone(JST).toOffsetDateTime();
	}

	/** 伝票番号の日付部分（IN-20261209-00001 の 20261209）を when の日付に置き換える */
	private static String redate(String no, OffsetDateTime when) {
		String[] parts = no.split("-");
		return parts[0] + "-" + when.atZoneSameInstant(JST).toLocalDate().format(YMD) + "-" + parts[2];
	}

	/** 在庫履歴の伝票番号と日時を、書き換えた伝票に合わせる */
	private void retagTransactions(String oldNo, String newNo, OffsetDateTime when) {
		jdbc.update("UPDATE inventory_transactions SET ref_no = ?, created_at = ? WHERE ref_no = ?", newNo, when,
				oldNo);
	}
}
