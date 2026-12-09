package com.example.wms.inbound;

/** 入荷予定の状態。PLANNED → COMPLETED または PLANNED → CANCELLED のみ。 */
public enum InboundStatus {
	/** 入荷予定 */
	PLANNED,
	/** 入荷済 */
	COMPLETED,
	/** 取消 */
	CANCELLED
}
