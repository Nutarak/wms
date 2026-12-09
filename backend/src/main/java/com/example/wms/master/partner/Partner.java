package com.example.wms.master.partner;

import java.time.OffsetDateTime;

/** 取引先マスタ（partners テーブル）。 */
public record Partner(
		Long id,
		String code,
		String name,
		PartnerType partnerType,
		String phone,
		String address,
		boolean active,
		int version,
		OffsetDateTime updatedAt) {
}
