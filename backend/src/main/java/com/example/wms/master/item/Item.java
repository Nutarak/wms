package com.example.wms.master.item;

import java.time.OffsetDateTime;

/** 商品マスタ（items テーブル）。 */
public record Item(
		Long id,
		String code,
		String name,
		String janCode,
		String unit,
		int safetyStock,
		boolean active,
		int version,
		OffsetDateTime updatedAt) {
}
