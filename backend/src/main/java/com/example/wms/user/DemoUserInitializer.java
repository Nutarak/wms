package com.example.wms.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * デモ用ユーザーを作成する（存在しない場合のみ）。
 * 本番では DEMO_USERS_ENABLED=false にする。
 */
@Component
@Order(1)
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
		for (DemoAccount a : DemoAccount.ALL) {
			if (userMapper.existsByUsername(a.username())) {
				continue;
			}
			userMapper.insert(a.username(), passwordEncoder.encode(a.password()), a.displayName(), a.role());
			log.info("デモユーザーを作成しました: {}", a.username());
		}
	}
}
