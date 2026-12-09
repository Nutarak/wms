package com.example.wms.inbound;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** 入荷の照会用モデル。 */
public final class InboundModels {

	private InboundModels() {
	}

	/** 一覧の 1 行 */
	public record Summary(
			Long id,
			String orderNo,
			LocalDate scheduledDate,
			InboundStatus status,
			String supplierCode,
			String supplierName,
			int lineCount,
			long totalPlannedQty,
			Long totalReceivedQty,
			OffsetDateTime receivedAt) {
	}

	public record Header(
			Long id,
			String orderNo,
			LocalDate scheduledDate,
			InboundStatus status,
			Long supplierId,
			String supplierCode,
			String supplierName,
			String note,
			String createdBy,
			OffsetDateTime createdAt,
			String receivedBy,
			OffsetDateTime receivedAt) {
	}

	public record Line(
			Long id,
			int lineNo,
			Long itemId,
			String itemCode,
			String itemName,
			String unit,
			int plannedQty,
			Integer receivedQty,
			Long locationId,
			String locationCode) {
	}

	/** 詳細：ヘッダーの項目をそのまま並べ、明細を lines に入れる */
	public record Detail(@JsonUnwrapped Header header, List<Line> lines) {
	}
}
