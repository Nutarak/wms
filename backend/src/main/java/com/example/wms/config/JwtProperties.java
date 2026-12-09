package com.example.wms.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** JWT の設定（application.yml の app.jwt.*）。 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration ttl) {
}
