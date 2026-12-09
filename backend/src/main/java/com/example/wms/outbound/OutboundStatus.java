package com.example.wms.outbound;

/**
 * 出荷指示の状態。
 * ORDERED → ALLOCATED → SHIPPED。ORDERED と ALLOCATED からは CANCELLED にできる。
 */
public enum OutboundStatus {
	/** 出荷指示（未引当） */
	ORDERED,
	/** 引当済（ピッキング待ち） */
	ALLOCATED,
	/** 出荷済 */
	SHIPPED,
	/** 取消 */
	CANCELLED
}
