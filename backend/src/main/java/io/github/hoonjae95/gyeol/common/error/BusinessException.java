package io.github.hoonjae95.gyeol.common.error;

/**
 * 예상 가능한 업무 오류. 메시지는 사용자에게 그대로 노출되므로 내부 정보를 넣지 않는다.
 */
public class BusinessException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final transient ErrorCode errorCode;

	public BusinessException(ErrorCode errorCode) {
		this(errorCode, errorCode.defaultMessage());
	}

	public BusinessException(ErrorCode errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	public BusinessException(ErrorCode errorCode, String message, Throwable cause) {
		super(message, cause);
		this.errorCode = errorCode;
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}
}
