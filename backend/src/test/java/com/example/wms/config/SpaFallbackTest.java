package com.example.wms.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.example.wms.TestcontainersConfig;

/** 画面の URL は認証なしで取得でき、API は引き続き認証が必要なこと */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class SpaFallbackTest {

	@Autowired
	MockMvc mvc;

	@Test
	void APIは認証なしでは401() throws Exception {
		mvc.perform(get("/api/items")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/no-such-api")).andExpect(status().isUnauthorized());
	}

	@Test
	void 画面のURLは認証なしでアクセスでき_ビルド成果物がなければ404() throws Exception {
		// テストでは static/index.html がないので 404（401 ではない＝認証で止まっていない）
		mvc.perform(get("/inbound/12")).andExpect(status().isNotFound());
	}
}
