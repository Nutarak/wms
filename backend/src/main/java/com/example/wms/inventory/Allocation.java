package com.example.wms.inventory;

/** 引当の入力と結果。 */
public final class Allocation {

	private Allocation() {
	}

	/** 引当の依頼：明細 lineId の商品 itemId を qty 個 */
	public record Request(long lineId, long itemId, String itemCode, int qty) {
	}

	/** 引当の結果：明細 lineId の商品を locationId から qty 個 */
	public record Result(long lineId, long itemId, long locationId, int qty) {
	}

	/** 商品ごとの引当可能数（画面表示用） */
	public record Available(long itemId, int availableQty) {
	}
}
