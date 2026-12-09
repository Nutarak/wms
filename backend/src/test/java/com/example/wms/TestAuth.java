package com.example.wms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/** テスト用：デモユーザーでログインして Authorization ヘッダーの値を返す。 */
public final class TestAuth {

	private TestAuth() {
	}

	public static String admin(MockMvc mvc) throws Exception {
		return bearer(mvc, "admin", "admin123");
	}

	public static String operator(MockMvc mvc) throws Exception {
		return bearer(mvc, "operator", "operator123");
	}

	private static String bearer(MockMvc mvc, String username, String password) throws Exception {
		String body = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
				.andReturn().getResponse().getContentAsString();
		return "Bearer " + JsonPath.read(body, "$.token");
	}
}
