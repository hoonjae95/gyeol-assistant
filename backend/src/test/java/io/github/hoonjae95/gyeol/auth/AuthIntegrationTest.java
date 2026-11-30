package io.github.hoonjae95.gyeol.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import io.github.hoonjae95.gyeol.support.AbstractIntegrationTest;

@AutoConfigureMockMvc
class AuthIntegrationTest extends AbstractIntegrationTest {

	private static final String ADMIN_DOCUMENTS = "/api/v1/admin/documents";

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private TokenService tokenService;

	@Test
	void 올바른_계정으로_로그인하면_토큰으로_운영자_API를_쓸_수_있다() throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content("{\"username\":\"admin\",\"password\":\"test-admin-password\"}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.accessToken").isString())
			.andExpect(jsonPath("$.data.expiresAt").isString())
			.andReturn()
			.getResponse()
			.getContentAsString(StandardCharsets.UTF_8);
		String token = body.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");

		mockMvc.perform(get(ADMIN_DOCUMENTS).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isOk());
	}

	@Test
	void 비밀번호가_틀리면_A001() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("A001"));
	}

	@Test
	void 토큰_없이_운영자_API를_부르면_A002() throws Exception {
		mockMvc.perform(get(ADMIN_DOCUMENTS))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.code").value("A002"))
			.andExpect(jsonPath("$.traceId").isString());
	}

	@Test
	void 위조된_토큰은_A002() throws Exception {
		mockMvc.perform(get(ADMIN_DOCUMENTS).header(HttpHeaders.AUTHORIZATION, "Bearer forged.token.value"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("A002"));
	}

	@Test
	void ADMIN_권한이_없는_토큰은_A003() throws Exception {
		String token = tokenService.issue("viewer", List.of("VIEWER")).accessToken();

		mockMvc.perform(get(ADMIN_DOCUMENTS).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("A003"));
	}

	@Test
	void 고객_질문_API는_로그인_없이_쓸_수_있다() throws Exception {
		// 빈 질문이라 검증에서 400이 나면 인증 단계는 통과했다는 뜻이다.
		mockMvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\" \"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("C001"));
	}
}
