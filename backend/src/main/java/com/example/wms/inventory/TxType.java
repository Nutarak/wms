package com.example.wms.inventory;

/** 在庫の増減の種類。 */
public enum TxType {
	/** 入庫 */
	INBOUND,
	/** 出庫 */
	OUTBOUND,
	/** 棚卸調整 */
	ADJUST
}
