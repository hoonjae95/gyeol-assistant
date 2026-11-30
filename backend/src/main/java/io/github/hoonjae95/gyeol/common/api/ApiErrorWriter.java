package io.github.hoonjae95.gyeol.common.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import io.github.hoonjae95.gyeol.common.error.ErrorCode;

/**
 * 컨트롤러 밖(서블릿 필터, Spring Security)에서 난 오류도 {@link ApiResponse} 형식으로 쓴다.
 * 컨트롤러 안의 오류는 GlobalExceptionHandler가 처리한다.
 */
@Component
public class ApiErrorWriter {

	private final JsonMapper jsonMapper;

	public ApiErrorWriter(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	public void write(HttpServletResponse response, ErrorCode errorCode) throws IOException {
		response.setStatus(errorCode.status().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		jsonMapper.writeValue(response.getOutputStream(), ApiResponse.error(errorCode, errorCode.defaultMessage()));
	}
}
