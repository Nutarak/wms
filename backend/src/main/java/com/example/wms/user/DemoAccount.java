package com.example.wms.user;

import java.util.List;

/** デモ用アカウント。ログイン画面のワンクリックログインにも使う。 */
public record DemoAccount(String username, String password, String displayName, Role role) {

	public static final List<DemoAccount> ALL = List.of(
			new DemoAccount("admin", "admin123", "管理者 太郎", Role.ADMIN),
			new DemoAccount("operator", "operator123", "作業者 花子", Role.OPERATOR));
}
