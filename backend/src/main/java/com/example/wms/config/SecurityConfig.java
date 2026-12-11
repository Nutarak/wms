package com.example.wms.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * 認証の設定。
 * <ul>
 * <li>POST /api/auth/login でユーザー名とパスワードを検証し、JWT を発行する</li>
 * <li>それ以外の API は Authorization: Bearer &lt;JWT&gt; ヘッダーが必要</li>
 * <li>サーバー側でセッションを持たない（ステートレス）</li>
 * </ul>
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	static final String ROLES_CLAIM = "roles";

	/**
	 * 401 の応答。既定の処理（WWW-Authenticate: Bearer ヘッダーを付ける）の後に、本文を Problem Details で書く。
	 * 画面はこの detail を表示し、ログイン画面に戻す。
	 */
	private static final AuthenticationEntryPoint PROBLEM_ENTRY_POINT = (request, response, ex) -> {
		new BearerTokenAuthenticationEntryPoint().commence(request, response, ex);
		response.setContentType("application/problem+json");
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write("""
				{"title":"認証エラー","status":401,"detail":"認証が必要です。ログインしてください","instance":"%s"}"""
				.formatted(jsonEscape(request.getRequestURI())));
	};

	private static String jsonEscape(String s) {
		StringBuilder sb = new StringBuilder();
		for (char c : s.toCharArray()) {
			switch (c) {
				case '"' -> sb.append("\\\"");
				case '\\' -> sb.append("\\\\");
				default -> {
					if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
					else sb.append(c);
				}
			}
		}
		return sb.toString();
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
				.csrf(csrf -> csrf.disable()) // Cookie を使わず Bearer トークンなので CSRF 対策は不要
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/auth/demo-accounts").permitAll()
						.requestMatchers("/actuator/health").permitAll()
						.requestMatchers("/api/**", "/actuator/**").authenticated()
						// 画面（React のビルド成果物）は誰でも取得できる。単一イメージで配信するとき用
						.anyRequest().permitAll())
				// 未ログイン・トークン不正の 401 も、他のエラーと同じ Problem Details で返す
				.exceptionHandling(e -> e.authenticationEntryPoint(PROBLEM_ENTRY_POINT))
				.oauth2ResourceServer(rs -> rs.jwt(Customizer.withDefaults())
						.authenticationEntryPoint(PROBLEM_ENTRY_POINT));
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provider);
	}

	@Bean
	SecretKey jwtSecretKey(JwtProperties props) {
		byte[] bytes = props.secret().getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException("app.jwt.secret は 32 バイト以上にしてください");
		}
		return new SecretKeySpec(bytes, "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
		return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
	}

	/** JWT の roles クレームを Spring Security の権限 (ROLE_ADMIN など) に変換する。 */
	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName(ROLES_CLAIM);
		authorities.setAuthorityPrefix("ROLE_");
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}
}
