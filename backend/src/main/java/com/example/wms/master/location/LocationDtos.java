package com.example.wms.master.location;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class LocationDtos {

	private LocationDtos() {
	}

	public record CreateRequest(
			@NotBlank(message = "棚番は必須です")
			@Size(max = 30, message = "棚番は 30 文字以内です")
			@Pattern(regexp = "^[A-Za-z0-9-]*$", message = "棚番は英数字とハイフンのみ使えます")
			String code,
			@NotBlank(message = "エリアは必須です") @Size(max = 30, message = "エリアは 30 文字以内です") String zone,
			@Size(max = 200, message = "説明は 200 文字以内です") String description) {
	}

	public record UpdateRequest(
			@NotBlank(message = "エリアは必須です") @Size(max = 30, message = "エリアは 30 文字以内です") String zone,
			@Size(max = 200, message = "説明は 200 文字以内です") String description,
			@NotNull(message = "有効／無効は必須です") Boolean active,
			@NotNull(message = "バージョンは必須です") Integer version) {
	}
}
