package com.example.wms.common;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.example.wms.TestAuth;
import com.example.wms.TestcontainersConfig;

/** API のエラーは、どの経路でも Problem Details（title・status・detail・instance）で返る。 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class ErrorResponseTest {

	@Autowired
	MockMvc mvc;

	String admin;

	@BeforeEach
	void setUp() throws Exception {
		admin = TestAuth.admin(mvc);
	}

	@Test
	void 未ログインとトークン不正は_401_の_Problem_Details() throws Exception {
		mvc.perform(get("/api/items"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("認証エラー"))
				.andExpect(jsonPath("$.detail").value("認証が必要です。ログインしてください"))
				.andExpect(jsonPath("$.instance").value("/api/items"));
		mvc.perform(get("/api/items").header("Authorization", "Bearer abc.def.ghi"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.instance").value("/api/items"));
	}

	@Test
	void URL_とクエリの型違いは_400_の_Problem_Details() throws Exception {
		for (String url : new String[] { "/api/items/abc", "/api/partners?partnerType=FOO",
				"/api/inbound-orders?dateFrom=2026-13-40" }) {
			mvc.perform(get(url).header("Authorization", admin))
					.andExpect(status().isBadRequest())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
					.andExpect(jsonPath("$.title").value("入力エラー"))
					.andExpect(jsonPath("$.detail").value("リクエストの形式が正しくありません"))
					.andExpect(jsonPath("$.instance").value(url.split("\\?")[0]));
		}
	}

	@Test
	void JSON_の構文エラーと存在しない_API() throws Exception {
		mvc.perform(post("/api/items").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"code\":"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("リクエストの形式が正しくありません"));
		mvc.perform(get("/api/no-such-endpoint").header("Authorization", admin))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("API が見つかりません"));
	}

	@Test
	void 必須項目のメッセージは日本語で_空のコードは必須エラーになる() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.username").value("ユーザー名は必須です"))
				.andExpect(jsonPath("$.errors.password").value("パスワードは必須です"));
		mvc.perform(post("/api/items").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"T-X\",\"name\":\"x\",\"unit\":\"個\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.safetyStock").value("安全在庫数は必須です"));
		mvc.perform(post("/api/locations").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"\",\"zone\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.code").value("棚番は必須です"));
	}
}
