package com.example.wms.master;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class LocationAndPartnerApiTest {

	@Autowired
	MockMvc mvc;

	String admin;

	@BeforeEach
	void login() throws Exception {
		admin = TestAuth.admin(mvc);
	}

	@Test
	void ロケーションをエリアで絞り込める() throws Exception {
		mvc.perform(get("/api/locations/zones").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasItems("A", "B", "冷蔵")));

		mvc.perform(get("/api/locations").param("zone", "B").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(2));
	}

	@Test
	void ロケーションを登録して無効化できる() throws Exception {
		String body = mvc.perform(post("/api/locations").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"T-LOC-1","zone":"Z","description":""}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.description").doesNotExist())
				.andReturn().getResponse().getContentAsString();
		int id = JsonPath.read(body, "$.id");

		mvc.perform(put("/api/locations/" + id).header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"zone":"Z","description":"使用停止","active":false,"version":0}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));
	}

	@Test
	void 取引先を区分で絞り込める() throws Exception {
		mvc.perform(get("/api/partners").param("partnerType", "CUSTOMER").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(2))
				.andExpect(jsonPath("$.content[0].partnerType").value("CUSTOMER"));
	}

	@Test
	void 取引先を登録できる_区分なしは400() throws Exception {
		mvc.perform(post("/api/partners").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"T-SUP-1","name":"テスト商事","partnerType":"SUPPLIER","phone":"03-0000-0000"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.partnerType").value("SUPPLIER"));

		mvc.perform(post("/api/partners").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"T-SUP-2","name":"テスト商事"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.partnerType").value("区分は必須です"));
	}
}
