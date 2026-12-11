package com.example.wms.inbound;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class InboundDtos {

	private InboundDtos() {
	}

	/** 入荷予定の登録 */
	public record CreateRequest(
			@NotNull(message = "仕入先は必須です") Long supplierId,
			@NotNull(message = "入荷予定日は必須です") LocalDate scheduledDate,
			@Size(max = 500, message = "備考は 500 文字以内です") String note,
			@NotEmpty(message = "明細を 1 行以上入力してください") @Size(max = 100, message = "明細は 100 行までです") List<@Valid LineRequest> lines) {
	}

	public record LineRequest(
			@NotNull(message = "商品は必須です") Long itemId,
			@NotNull(message = "予定数量は必須です") @Min(value = 1, message = "予定数量は 1 以上です") Integer plannedQty) {
	}

	/** 入荷実績の登録（検品・入庫） */
	public record ReceiveRequest(@NotEmpty(message = "明細を入力してください") List<@Valid ReceiveLine> lines) {
	}

	/** receivedQty が 1 以上なら locationId は必須（サービスでチェック） */
	public record ReceiveLine(
			@NotNull(message = "明細は必須です") Long lineId,
			@NotNull(message = "入荷数量は必須です") @Min(value = 0, message = "入荷数量は 0 以上です") Integer receivedQty,
			Long locationId) {
	}
}
