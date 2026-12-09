package com.example.wms.inventory;

import java.time.OffsetDateTime;

/** 在庫履歴の 1 行。 */
public record InventoryTransaction(
		Long id,
		String itemCode,
		String itemName,
		String locationCode,
		TxType txType,
		int quantityChange,
		int quantityAfter,
		String refNo,
		String createdBy,
		OffsetDateTime createdAt) {
}
