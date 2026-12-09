package com.example.wms.user;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** ログイン時に DB からユーザーを読み込む。 */
@Service
public class DbUserDetailsService implements UserDetailsService {

	private final UserMapper userMapper;

	public DbUserDetailsService(UserMapper userMapper) {
		this.userMapper = userMapper;
	}

	@Override
	public UserDetails loadUserByUsername(String username) {
		AppUser user = userMapper.findByUsername(username)
				.orElseThrow(() -> new UsernameNotFoundException(username));
		return User.withUsername(user.username())
				.password(user.passwordHash())
				.roles(user.role().name())
				.disabled(!user.enabled())
				.build();
	}
}
