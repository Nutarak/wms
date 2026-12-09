package com.example.wms.master.location;

import java.time.OffsetDateTime;

/** ロケーションマスタ（locations テーブル）。 */
public record Location(
		Long id,
		String code,
		String zone,
		String description,
		boolean active,
		int version,
		OffsetDateTime updatedAt) {
}
