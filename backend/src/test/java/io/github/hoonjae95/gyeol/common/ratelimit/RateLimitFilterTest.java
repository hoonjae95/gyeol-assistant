package io.github.hoonjae95.gyeol.common.ratelimit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import io.github.hoonjae95.gyeol.support.AbstractIntegrationTest;

@AutoConfigureMockMvc
// 목록 설정은 소스끼리 합쳐지지 않으므로 규칙 목록 전체를 지정한다.
@TestPropertySource(properties = {"gyeol.rate-limit.enabled=true", "gyeol.rate-limit.rules[0].name=login",
	"gyeol.rate-limit.rules[0].path-pattern=/api/v1/auth/login", "gyeol.rate-limit.rules[0].method=POST",
	"gyeol.rate-limit.rules[0].limit=2", "gyeol.rate-limit.rules[0].window=1m"})
class RateLimitFilterTest extends AbstractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void 로그인_시도가_한도를_넘으면_429_C004() throws Exception {
		mockMvc.perform(wrongLogin("10.0.0.1")).andExpect(status().isUnauthorized());
		mockMvc.perform(wrongLogin("10.0.0.1")).andExpect(status().isUnauthorized());

		mockMvc.perform(wrongLogin("10.0.0.1"))
			.andExpect(status().isTooManyRequests())
			.andExpect(jsonPath("$.code").value("C004"));
	}

	@Test
	void 다른_IP는_따로_센다() throws Exception {
		mockMvc.perform(wrongLogin("10.0.0.2"));
		mockMvc.perform(wrongLogin("10.0.0.2"));

		mockMvc.perform(wrongLogin("10.0.0.3")).andExpect(status().isUnauthorized());
	}

	private static MockHttpServletRequestBuilder wrongLogin(String ip) {
		return post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content("{\"username\":\"admin\",\"password\":\"wrong\"}")
			.with(request -> {
				request.setRemoteAddr(ip);
				return request;
			});
	}
}
