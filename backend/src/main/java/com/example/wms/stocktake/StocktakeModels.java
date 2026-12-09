package com.example.wms.stocktake;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** 棚卸の照会用モデル。 */
public final class StocktakeModels {

	private StocktakeModels() {
	}

	public record Summary(
			Long id,
			String stocktakeNo,
			String zone,
			StocktakeStatus status,
			int lineCount,
			/** 実数を入力済みの明細数 */
			int countedCount,
			/** 差異がある明細数 */
			int diffCount,
			String createdBy,
			OffsetDateTime createdAt,
			OffsetDateTime completedAt) {
	}

	public record Header(
			Long id,
			String stocktakeNo,
			String zone,
			StocktakeStatus status,
			String note,
			String createdBy,
			OffsetDateTime createdAt,
			String completedBy,
			OffsetDateTime completedAt) {
	}

	public record Line(
			Long id,
			Long itemId,
			String itemCode,
			String itemName,
			String unit,
			Long locationId,
			String locationCode,
			String zone,
			int bookQty,
			Integer countedQty,
			String countedBy,
			OffsetDateTime countedAt) {
	}

	public record Detail(@JsonUnwrapped Header header, List<Line> lines) {
	}
}
