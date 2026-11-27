package io.github.hoonjae95.gyeol.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import io.github.hoonjae95.gyeol.common.error.CommonErrorCode;
import io.github.hoonjae95.gyeol.common.logging.TraceContext;

class ApiResponseTest {

	@AfterEach
	void clearMdc() {
		MDC.clear();
	}

	@Test
	void ok_응답은_성공코드와_데이터와_traceId를_담는다() {
		MDC.put(TraceContext.MDC_KEY, "trace-0001");

		ApiResponse<String> response = ApiResponse.ok("hello");

		assertThat(response.success()).isTrue();
		assertThat(response.code()).isEqualTo("OK");
		assertThat(response.data()).isEqualTo("hello");
		assertThat(response.traceId()).isEqualTo("trace-0001");
	}

	@Test
	void error_응답은_에러코드와_메시지를_담고_데이터는_없다() {
		ApiResponse<Void> response = ApiResponse.error(CommonErrorCode.INVALID_INPUT, "질문을 입력해 주세요.");

		assertThat(response.success()).isFalse();
		assertThat(response.code()).isEqualTo("C001");
		assertThat(response.message()).isEqualTo("질문을 입력해 주세요.");
		assertThat(response.data()).isNull();
	}
}
