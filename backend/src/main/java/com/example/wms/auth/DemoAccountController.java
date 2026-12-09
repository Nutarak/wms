package com.example.wms.auth;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.wms.user.DemoAccount;

/**
 * ログイン画面に出すデモアカウント一覧（ログイン不要）。
 * デモユーザーが無効（本番）のときは空の一覧を返し、画面にボタンも出ない。
 */
@RestController
public class DemoAccountController {

	private final boolean enabled;

	public DemoAccountController(@Value("${app.demo-users.enabled:false}") boolean enabled) {
		this.enabled = enabled;
	}

	@GetMapping("/api/auth/demo-accounts")
	public List<DemoAccount> demoAccounts() {
		return enabled ? DemoAccount.ALL : List.of();
	}
}
