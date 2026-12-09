package com.example.wms.inventory;

/** 引当のためにロックした在庫行。 */
public record StockRow(
		Long id,
		Long itemId,
		Long locationId,
		String locationCode,
		int quantity,
		int allocatedQty) {
}
