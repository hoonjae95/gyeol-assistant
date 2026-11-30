package io.github.hoonjae95.gyeol.rag;

import org.springframework.http.HttpStatus;

import io.github.hoonjae95.gyeol.common.error.ErrorCode;

public enum RagErrorCode implements ErrorCode {

	QUERY_NOT_FOUND(HttpStatus.NOT_FOUND, "R001", "질문 기록을 찾을 수 없습니다."),
	FEEDBACK_ALREADY_EXISTS(HttpStatus.CONFLICT, "R002", "이미 평가한 답변입니다.");

	private final HttpStatus httpStatus;
	private final String errorCode;
	private final String message;

	RagErrorCode(HttpStatus status, String code, String defaultMessage) {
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
