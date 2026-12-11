package com.example.wms.auth;

import com.example.wms.user.AppUser;
import com.example.wms.user.Role;

import jakarta.validation.constraints.NotBlank;

/** 認証 API のリクエスト／レスポンス。 */
public final class AuthDtos {

	private AuthDtos() {
	}

	public record LoginRequest(@NotBlank(message = "ユーザー名は必須です") String username,
			@NotBlank(message = "パスワードは必須です") String password) {
	}

	public record LoginResponse(String token, UserInfo user) {
	}

	public record UserInfo(String username, String displayName, Role role) {
		static UserInfo of(AppUser user) {
			return new UserInfo(user.username(), user.displayName(), user.role());
		}
	}
}
