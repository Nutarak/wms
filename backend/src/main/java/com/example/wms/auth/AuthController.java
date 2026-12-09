package com.example.wms.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.wms.auth.AuthDtos.LoginRequest;
import com.example.wms.auth.AuthDtos.LoginResponse;
import com.example.wms.auth.AuthDtos.UserInfo;
import com.example.wms.user.AppUser;
import com.example.wms.user.UserMapper;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final UserMapper userMapper;
	private final TokenService tokenService;

	public AuthController(AuthenticationManager authenticationManager, UserMapper userMapper,
			TokenService tokenService) {
		this.authenticationManager = authenticationManager;
		this.userMapper = userMapper;
		this.tokenService = tokenService;
	}

	/** ログイン。失敗時は 401（GlobalExceptionHandler で処理）。 */
	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest req) {
		authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(req.username(), req.password()));
		AppUser user = userMapper.findByUsername(req.username()).orElseThrow();
		return new LoginResponse(tokenService.issue(user), UserInfo.of(user));
	}

	/** ログイン中のユーザー情報。 */
	@GetMapping("/me")
	public UserInfo me(@AuthenticationPrincipal Jwt jwt) {
		AppUser user = userMapper.findByUsername(jwt.getSubject()).orElseThrow();
		return UserInfo.of(user);
	}
}
