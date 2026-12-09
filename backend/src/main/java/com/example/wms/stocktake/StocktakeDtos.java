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
			@Size(max = 30) String zone,
			@Size(max = 500, message = "備考は 500 文字以内です") String note) {
	}

	/** 実数の入力（一部だけでもよい）。countedQty を null にすると未入力に戻す */
	public record CountsRequest(@NotEmpty @Size(max = 1000) List<@Valid Count> lines) {
	}

	public record Count(
			@NotNull Long lineId,
			@Min(value = 0, message = "実数は 0 以上です") Integer countedQty) {
	}
}
