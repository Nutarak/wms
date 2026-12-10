package com.example.wms.warehouse;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** 3D 倉庫ビューの表示内容。 */
public final class WarehouseModels {

	private WarehouseModels() {
	}

	public record Scene(
			/** 在庫履歴の最新 ID。画面は次回この ID より新しい履歴だけを受け取る */
			long latestTxId,
			List<Location> locations,
			List<Stock> stock,
			/** 棚卸中（対象エリアは入出庫停止） */
			List<ActiveStocktake> stocktakes,
			/** 入荷待ち：予定日が今日以前の入荷予定 */
			List<DockOrder> inboundWaiting,
			int inboundWaitingCount,
			/** 出荷待ち：引当済み・未出荷の出荷指示 */
			List<DockOrder> outboundWaiting,
			int outboundWaitingCount,
			/** 指定した ID より新しい在庫履歴（古い順） */
			List<Event> events) {
	}

	public record Location(Long id, String code, String zone) {
	}

	public record Stock(
			Long locationId,
			Long itemId,
			String itemCode,
			String itemName,
			String unit,
			int quantity,
			int allocatedQty) {
	}

	public record ActiveStocktake(Long id, String stocktakeNo, String zone, int lineCount, int countedCount) {
	}

	public record DockOrder(Long id, String orderNo, String partnerName, LocalDate scheduledDate, int totalQty) {
	}

	public record Event(
			Long id,
			String txType,
			Long locationId,
			String locationCode,
			String itemCode,
			String itemName,
			int quantityChange,
			int quantityAfter,
			String refNo,
			String createdBy,
			OffsetDateTime createdAt) {
	}

	public record DockCounts(int inboundWaitingCount, int outboundWaitingCount) {
	}
}
