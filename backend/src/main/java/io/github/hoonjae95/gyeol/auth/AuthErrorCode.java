package io.github.hoonjae95.gyeol.auth;

import org.springframework.http.HttpStatus;

import io.github.hoonjae95.gyeol.common.error.ErrorCode;

public enum AuthErrorCode implements ErrorCode {

	/** 아이디·비밀번호 중 무엇이 틀렸는지 알리지 않는다(계정 존재 여부 노출 방지). */
	LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "A001", "아이디 또는 비밀번호가 올바르지 않습니다."),
	UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "A002", "로그인이 필요합니다."),
	FORBIDDEN(HttpStatus.FORBIDDEN, "A003", "접근 권한이 없습니다.");

	private final HttpStatus httpStatus;
	private final String errorCode;
	private final String message;

	AuthErrorCode(HttpStatus status, String code, String defaultMessage) {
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
