package com.example.wms.master.item;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ItemDtos {

	private ItemDtos() {
	}

	public record CreateRequest(
			@NotBlank(message = "商品コードは必須です")
			@Size(max = 30, message = "商品コードは 30 文字以内です")
			@Pattern(regexp = "^[A-Za-z0-9-]*$", message = "商品コードは英数字とハイフンのみ使えます")
			String code,
			@NotBlank(message = "商品名は必須です") @Size(max = 200, message = "商品名は 200 文字以内です") String name,
			@Pattern(regexp = "^(\\d{8}|\\d{13})?$", message = "JAN コードは 8 桁または 13 桁の数字です") String janCode,
			@NotBlank(message = "単位は必須です") @Size(max = 20, message = "単位は 20 文字以内です") String unit,
			@NotNull(message = "安全在庫数は必須です") @Min(value = 0, message = "安全在庫数は 0 以上です") Integer safetyStock) {
	}

	/** 商品コードは変更不可（他のデータから参照されるため）。version は楽観的ロック用。 */
	public record UpdateRequest(
			@NotBlank(message = "商品名は必須です") @Size(max = 200, message = "商品名は 200 文字以内です") String name,
			@Pattern(regexp = "^(\\d{8}|\\d{13})?$", message = "JAN コードは 8 桁または 13 桁の数字です") String janCode,
			@NotBlank(message = "単位は必須です") @Size(max = 20, message = "単位は 20 文字以内です") String unit,
			@NotNull(message = "安全在庫数は必須です") @Min(value = 0, message = "安全在庫数は 0 以上です") Integer safetyStock,
			@NotNull(message = "有効／無効は必須です") Boolean active,
			@NotNull(message = "バージョンは必須です") Integer version) {
	}
}
