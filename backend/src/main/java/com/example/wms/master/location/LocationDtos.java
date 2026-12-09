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
			@Pattern(regexp = "^[A-Za-z0-9-]+$", message = "棚番は英数字とハイフンのみ使えます")
			String code,
			@NotBlank(message = "エリアは必須です") @Size(max = 30) String zone,
			@Size(max = 200) String description) {
	}

	public record UpdateRequest(
			@NotBlank(message = "エリアは必須です") @Size(max = 30) String zone,
			@Size(max = 200) String description,
			@NotNull Boolean active,
			@NotNull Integer version) {
	}
}
