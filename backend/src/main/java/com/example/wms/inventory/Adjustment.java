package com.example.wms.inventory;

/** 棚卸調整：商品 × ロケーションの在庫数を countedQty にする。 */
public record Adjustment(long itemId, long locationId, String itemCode, String locationCode, int countedQty) {
}
