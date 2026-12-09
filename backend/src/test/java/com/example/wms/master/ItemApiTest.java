package com.example.wms.master;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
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
class ItemApiTest {

	@Autowired
	MockMvc mvc;

	String admin;

	@BeforeEach
	void login() throws Exception {
		admin = TestAuth.admin(mvc);
	}

	private String create(String code) throws Exception {
		return mvc.perform(post("/api/items").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"%s","name":"テスト商品","janCode":"","unit":"個","safetyStock":5}
						""".formatted(code)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.code").value(code))
				.andExpect(jsonPath("$.janCode").doesNotExist())
				.andExpect(jsonPath("$.version").value(0))
				.andReturn().getResponse().getContentAsString();
	}

	@Test
	void デモデータを検索できる() throws Exception {
		mvc.perform(get("/api/items").param("keyword", "コピー用紙").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.total").value(1))
				.andExpect(jsonPath("$.content[0].code").value("ITM-0004"));

		mvc.perform(get("/api/items").param("size", "3").param("page", "1").header("Authorization", admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(3))
				.andExpect(jsonPath("$.total").value(greaterThanOrEqualTo(8)));
	}

	@Test
	void 登録と更新ができ_古いversionでの更新は409() throws Exception {
		String created = create("T-ITEM-1");
		int id = JsonPath.read(created, "$.id");

		String update = """
				{"name":"名前変更","janCode":"4901234567894","unit":"箱","safetyStock":10,"active":false,"version":0}
				""";
		mvc.perform(put("/api/items/" + id).header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON).content(update))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("名前変更"))
				.andExpect(jsonPath("$.active").value(false))
				.andExpect(jsonPath("$.version").value(1));

		// 同じ version=0 でもう一度更新 → 他の人が先に更新した状態
		mvc.perform(put("/api/items/" + id).header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON).content(update))
				.andExpect(status().isConflict());
	}

	@Test
	void 商品コードが重複すると409() throws Exception {
		create("T-ITEM-DUP");
		mvc.perform(post("/api/items").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"T-ITEM-DUP","name":"x","unit":"個","safetyStock":0}
						"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("商品コード T-ITEM-DUP は既に登録されています"));
	}

	@Test
	void 入力エラーは項目ごとのメッセージを返す() throws Exception {
		mvc.perform(post("/api/items").header("Authorization", admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"あ","name":"","janCode":"123","unit":"個","safetyStock":-1}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.code").value("商品コードは英数字とハイフンのみ使えます"))
				.andExpect(jsonPath("$.errors.janCode").exists())
				.andExpect(jsonPath("$.errors.safetyStock").value("安全在庫数は 0 以上です"));
	}

	@Test
	void 作業者は参照できるが登録はできない() throws Exception {
		String operator = TestAuth.operator(mvc);
		mvc.perform(get("/api/items").header("Authorization", operator)).andExpect(status().isOk());
		mvc.perform(post("/api/items").header("Authorization", operator)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"T-ITEM-OP","name":"x","unit":"個","safetyStock":0}
						"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void 存在しないIDは404() throws Exception {
		mvc.perform(get("/api/items/999999").header("Authorization", admin)).andExpect(status().isNotFound());
	}
}
