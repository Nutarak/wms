package com.example.wms.config;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * フロントエンドを同じアプリから配信するときの設定（公開デモ用の単一イメージ）。
 * <p>
 * React Router の画面 URL（/inbound/12 など）はファイルとして存在しないので、index.html を返して
 * ブラウザ側のルーティングに任せる。/api/ 配下は対象外（存在しない API は 404 のまま）。
 * ローカル開発や docker compose では static/ が空なので何もしない。
 * </p>
 */
@Configuration
public class SpaConfig implements WebMvcConfigurer {

	private static final Resource INDEX = new ClassPathResource("static/index.html");

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/**")
				.addResourceLocations("classpath:/static/")
				.resourceChain(true)
				.addResolver(new PathResourceResolver() {
					@Override
					protected Resource getResource(String path, Resource location) throws IOException {
						Resource file = location.createRelative(path);
						if (file.exists() && file.isReadable()) {
							return file;
						}
						if (path.startsWith("api/") || path.startsWith("actuator/") || path.contains(".")) {
							return null;
						}
						return INDEX.exists() ? INDEX : null;
					}
				});
	}
}
