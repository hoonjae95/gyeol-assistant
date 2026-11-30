package io.github.hoonjae95.gyeol.common.error;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import io.github.hoonjae95.gyeol.auth.ApiAuthErrorHandler;
import io.github.hoonjae95.gyeol.common.api.ApiErrorWriter;
import io.github.hoonjae95.gyeol.common.config.SecurityConfig;
import io.github.hoonjae95.gyeol.common.logging.TraceIdFilter;
import io.github.hoonjae95.gyeol.common.ratelimit.RateLimitProperties;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, TraceIdFilter.class, ApiAuthErrorHandler.class,
	ApiErrorWriter.class, GlobalExceptionHandlerTest.TestController.class})
// 슬라이스에도 서블릿 필터(RateLimitFilter)가 올라오므로 설정만 바인딩한다(기본값: 비활성).
@EnableConfigurationProperties(RateLimitProperties.class)
class GlobalExceptionHandlerTest {

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void 업무_예외는_에러코드의_상태와_코드로_응답한다() throws Exception {
		mockMvc.perform(get("/test/business"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.success").value(false))
			.andExpect(jsonPath("$.code").value("C002"))
			.andExpect(jsonPath("$.message").value("문서를 찾을 수 없습니다."));
	}

	@Test
	void 입력_검증_실패는_C001과_필드_메시지로_응답한다() throws Exception {
		mockMvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("C001"))
			.andExpect(jsonPath("$.message").value("question: 질문을 입력해 주세요."));
	}

	@Test
	void 지원하지_않는_메서드는_C003으로_응답한다() throws Exception {
		mockMvc.perform(delete("/test/business"))
			.andExpect(status().isMethodNotAllowed())
			.andExpect(jsonPath("$.code").value("C003"));
	}

	@Test
	void 예상치_못한_예외는_내부_메시지를_숨기고_traceId를_응답한다() throws Exception {
		MvcResult result = mockMvc.perform(get("/test/unexpected"))
			.andExpect(status().isInternalServerError())
			.andExpect(jsonPath("$.code").value("C999"))
			.andExpect(jsonPath("$.message", not(containsString("db-password"))))
			.andExpect(header().exists(TraceIdFilter.HEADER))
			.andReturn();

		String traceId = result.getResponse().getHeader(TraceIdFilter.HEADER);
		mockMvc.perform(get("/test/unexpected").header(TraceIdFilter.HEADER, traceId))
			.andExpect(jsonPath("$.traceId").value(traceId));
	}

	@RestController
	static class TestController {

		@GetMapping("/test/business")
		String business() {
			throw new BusinessException(CommonErrorCode.NOT_FOUND, "문서를 찾을 수 없습니다.");
		}

		@PostMapping("/test/validate")
		String validate(@Valid @RequestBody
		QuestionRequest request) {
			return request.question();
		}

		@GetMapping("/test/unexpected")
		String unexpected() {
			throw new IllegalStateException("connection failed: db-password=secret");
		}
	}

	record QuestionRequest(@NotBlank(message = "질문을 입력해 주세요.")
	String question) {
	}
}
