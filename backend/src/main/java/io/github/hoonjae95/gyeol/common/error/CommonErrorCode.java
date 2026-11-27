package io.github.hoonjae95.gyeol.common.error;

import org.springframework.http.HttpStatus;

public enum CommonErrorCode implements ErrorCode {

	INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
	NOT_FOUND(HttpStatus.NOT_FOUND, "C002", "대상을 찾을 수 없습니다."),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "C003", "지원하지 않는 메서드입니다."),
	TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "C004", "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C999", "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");

	private final HttpStatus httpStatus;
	private final String errorCode;
	private final String message;

	CommonErrorCode(HttpStatus status, String code, String defaultMessage) {
		this.httpStatus = status;
		this.errorCode = code;
		this.message = defaultMessage;
	}

	@Override
	public HttpStatus status() {
		return httpStatus;
	}

	@Override
	public String code() {
		return errorCode;
	}

	@Override
	public String defaultMessage() {
		return message;
	}
}
