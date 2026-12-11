package com.example.wms.stocktake;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class StocktakeDtos {

	private StocktakeDtos() {
	}

	/** 棚卸の開始。zone が空なら全エリア */
	public record CreateRequest(
			@Size(max = 30, message = "エリアは 30 文字以内です") String zone,
			@Size(max = 500, message = "備考は 500 文字以内です") String note) {
	}

	/** 実数の入力（一部だけでもよい）。countedQty を null にすると未入力に戻す */
	public record CountsRequest(
			@NotEmpty(message = "明細を入力してください") @Size(max = 1000, message = "明細は 1000 行までです") List<@Valid Count> lines) {
	}

	public record Count(
			@NotNull(message = "明細は必須です") Long lineId,
			@Min(value = 0, message = "実数は 0 以上です") Integer countedQty) {
	}
}
