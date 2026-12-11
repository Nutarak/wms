package com.example.wms.outbound;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class OutboundDtos {

	private OutboundDtos() {
	}

	/** 出荷指示の登録 */
	public record CreateRequest(
			@NotNull(message = "出荷先は必須です") Long customerId,
			@NotNull(message = "出荷予定日は必須です") LocalDate scheduledDate,
			@Size(max = 500, message = "備考は 500 文字以内です") String note,
			@NotEmpty(message = "明細を 1 行以上入力してください") @Size(max = 100, message = "明細は 100 行までです") List<@Valid LineRequest> lines) {
	}

	public record LineRequest(
			@NotNull(message = "商品は必須です") Long itemId,
			@NotNull(message = "数量は必須です") @Min(value = 1, message = "数量は 1 以上です") Integer orderedQty) {
	}
}
