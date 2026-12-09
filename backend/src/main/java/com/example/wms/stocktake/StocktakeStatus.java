package com.example.wms.stocktake;

/** 棚卸の状態。IN_PROGRESS の間、対象エリアのロケーションは入出庫停止。 */
public enum StocktakeStatus {
	/** 棚卸中 */
	IN_PROGRESS,
	/** 確定（在庫を実数に調整済み） */
	COMPLETED,
	/** 取消 */
	CANCELLED
}
