package com.example.wms.inventory;

import java.time.OffsetDateTime;

/** 在庫照会の 1 行（商品 × ロケーション）。 */
public record InventoryRow(
		Long itemId,
		String itemCode,
		String itemName,
		String unit,
		Long locationId,
		String locationCode,
		String zone,
		int quantity,
		OffsetDateTime updatedAt) {
}
