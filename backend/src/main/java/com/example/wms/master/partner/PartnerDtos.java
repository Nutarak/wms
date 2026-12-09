package com.example.wms.master.partner;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class PartnerDtos {

	private PartnerDtos() {
	}

	private static final String PHONE = "^[0-9-]*$";

	public record CreateRequest(
			@NotBlank(message = "取引先コードは必須です")
			@Size(max = 30, message = "取引先コードは 30 文字以内です")
			@Pattern(regexp = "^[A-Za-z0-9-]+$", message = "取引先コードは英数字とハイフンのみ使えます")
			String code,
			@NotBlank(message = "取引先名は必須です") @Size(max = 200) String name,
			@NotNull(message = "区分は必須です") PartnerType partnerType,
			@Size(max = 30) @Pattern(regexp = PHONE, message = "電話番号は数字とハイフンのみです") String phone,
			@Size(max = 300) String address) {
	}

	/** 区分は変更不可（入荷・出荷データとの整合性のため）。 */
	public record UpdateRequest(
			@NotBlank(message = "取引先名は必須です") @Size(max = 200) String name,
			@Size(max = 30) @Pattern(regexp = PHONE, message = "電話番号は数字とハイフンのみです") String phone,
			@Size(max = 300) String address,
			@NotNull Boolean active,
			@NotNull Integer version) {
	}
}
