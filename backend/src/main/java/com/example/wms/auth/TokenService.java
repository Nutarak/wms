package com.example.wms.auth;

import java.time.Instant;
import java.util.List;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.example.wms.config.JwtProperties;
import com.example.wms.user.AppUser;

/** ログイン成功時に JWT を発行する。 */
@Service
public class TokenService {

	private final JwtEncoder encoder;
	private final JwtProperties props;

	public TokenService(JwtEncoder encoder, JwtProperties props) {
		this.encoder = encoder;
		this.props = props;
	}

	public String issue(AppUser user) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("wms")
				.issuedAt(now)
				.expiresAt(now.plus(props.ttl()))
				.subject(user.username())
				.claim("roles", List.of(user.role().name()))
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}
}
