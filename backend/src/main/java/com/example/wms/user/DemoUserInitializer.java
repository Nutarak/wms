package com.example.wms.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * デモ用ユーザーを作成する（存在しない場合のみ）。
 * 本番では DEMO_USERS_ENABLED=false にする。
 */
@Component
@ConditionalOnProperty(name = "app.demo-users.enabled", havingValue = "true")
public class DemoUserInitializer implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DemoUserInitializer.class);

	private final UserMapper userMapper;
	private final PasswordEncoder passwordEncoder;

	public DemoUserInitializer(UserMapper userMapper, PasswordEncoder passwordEncoder) {
		this.userMapper = userMapper;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(ApplicationArguments args) {
		create("admin", "admin123", "管理者 太郎", Role.ADMIN);
		create("operator", "operator123", "作業者 花子", Role.OPERATOR);
	}

	private void create(String username, String rawPassword, String displayName, Role role) {
		if (userMapper.existsByUsername(username)) {
			return;
		}
		userMapper.insert(username, passwordEncoder.encode(rawPassword), displayName, role);
		log.info("デモユーザーを作成しました: {}", username);
	}
}
