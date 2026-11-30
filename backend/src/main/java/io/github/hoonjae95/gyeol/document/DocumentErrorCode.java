package io.github.hoonjae95.gyeol.document;

import org.springframework.http.HttpStatus;

import io.github.hoonjae95.gyeol.common.error.ErrorCode;

public enum DocumentErrorCode implements ErrorCode {

	DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "D001", "문서를 찾을 수 없습니다."),
	INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "D002", "현재 문서 상태에서는 요청한 처리를 할 수 없습니다."),
	UNSUPPORTED_FILE_TYPE(HttpStatus.BAD_REQUEST, "D003", "지원하지 않는 파일 형식입니다. (txt, md, pdf)"),
	EMPTY_DOCUMENT(HttpStatus.BAD_REQUEST, "D004", "문서에서 텍스트를 찾을 수 없습니다."),
	FILE_READ_FAILED(HttpStatus.BAD_REQUEST, "D005", "파일을 읽을 수 없습니다.");

	private final HttpStatus httpStatus;
	private final String errorCode;
	private final String message;

	DocumentErrorCode(HttpStatus status, String code, String defaultMessage) {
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
