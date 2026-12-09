package com.example.wms.dashboard;

import java.time.LocalDate;
import java.util.List;

/** ダッシュボードの表示内容。 */
public final class DashboardModels {

	private DashboardModels() {
	}

	public record Summary(
			LocalDate today,
			/** 本日入荷予定（未入荷） */
			int inboundDueToday,
			/** 予定日を過ぎても未入荷 */
			int inboundOverdue,
			int inboundReceivedToday,
			/** 本日出荷予定（未出荷） */
			int outboundDueToday,
			/** 予定日を過ぎても未出荷 */
			int outboundOverdue,
			/** 未引当の出荷指示 */
			int outboundUnallocated,
			/** 引当済み・ピッキング待ち */
			int outboundAllocated,
			int outboundShippedToday,
			List<ActiveStocktake> activeStocktakes,
			int lowStockCount,
			List<LowStock> lowStock,
			List<DailyMovement> movements) {
	}

	public record ActiveStocktake(Long id, String stocktakeNo, String zone) {
	}

	/** 引当可能数が安全在庫数を下回っている商品 */
	public record LowStock(
			Long itemId,
			String itemCode,
			String itemName,
			String unit,
			int safetyStock,
			int quantity,
			int availableQty) {
	}

	/** 日ごとの入庫数・出庫数（在庫履歴から集計） */
	public record DailyMovement(LocalDate date, int inboundQty, int outboundQty) {
	}

	/** 件数をまとめて取るための入れ物 */
	public record Counts(
			int inboundDueToday,
			int inboundOverdue,
			int inboundReceivedToday,
			int outboundDueToday,
			int outboundOverdue,
			int outboundUnallocated,
			int outboundAllocated,
			int outboundShippedToday,
			int lowStockCount,
			LocalDate today) {
	}
}
