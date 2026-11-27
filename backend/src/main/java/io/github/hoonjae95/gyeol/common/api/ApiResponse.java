package io.github.hoonjae95.gyeol.common.api;

import io.github.hoonjae95.gyeol.common.error.ErrorCode;
import io.github.hoonjae95.gyeol.common.logging.TraceContext;

/**
 * 모든 API의 공통 응답 포맷. 규칙은 docs/standards/api-response.md 참고.
 *
 * @param success 처리 성공 여부
 * @param code    성공 시 "OK", 실패 시 {@link ErrorCode#code()}
 * @param message 실패 시 사용자에게 보여줄 메시지 (내부 오류 상세는 넣지 않는다)
 * @param data    성공 시 응답 본문
 * @param traceId 장애 문의 시 로그를 찾기 위한 추적 ID
 */
public record ApiResponse<T>(boolean success, String code, String message, T data, String traceId) {

	private static final String OK_CODE = "OK";

	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(true, OK_CODE, null, data, TraceContext.currentTraceId());
	}

	public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
		return new ApiResponse<>(false, errorCode.code(), message, null, TraceContext.currentTraceId());
	}
}
