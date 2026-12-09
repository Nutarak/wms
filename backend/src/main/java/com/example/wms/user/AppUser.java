package com.example.wms.user;

/** users テーブルの 1 行。 */
public record AppUser(
		Long id,
		String username,
		String passwordHash,
		String displayName,
		Role role,
		boolean enabled) {
}
