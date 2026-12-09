package com.example.wms.outbound;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** 出荷の照会用モデル。 */
public final class OutboundModels {

	private OutboundModels() {
	}

	public record Summary(
			Long id,
			String orderNo,
			LocalDate scheduledDate,
			OutboundStatus status,
			String customerCode,
			String customerName,
			int lineCount,
			long totalOrderedQty,
			OffsetDateTime shippedAt) {
	}

	public record Header(
			Long id,
			String orderNo,
			LocalDate scheduledDate,
			OutboundStatus status,
			Long customerId,
			String customerCode,
			String customerName,
			String note,
			String createdBy,
			OffsetDateTime createdAt,
			String allocatedBy,
			OffsetDateTime allocatedAt,
			String shippedBy,
			OffsetDateTime shippedAt) {
	}

	public record Line(
			Long id,
			int lineNo,
			Long itemId,
			String itemCode,
			String itemName,
			String unit,
			int orderedQty) {
	}

	/** ピッキングリストの 1 行（どの棚から何を何個） */
	public record Pick(
			Long lineId,
			Long itemId,
			String itemCode,
			String itemName,
			String unit,
			Long locationId,
			String locationCode,
			String zone,
			int qty) {
	}

	public record Detail(@JsonUnwrapped Header header, List<Line> lines, List<Pick> picks) {
	}
}
