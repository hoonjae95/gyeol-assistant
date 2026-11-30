package io.github.hoonjae95.gyeol.common.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import io.github.hoonjae95.gyeol.common.api.ApiResponse;

/**
 * 예외 → {@link ApiResponse} 변환 단일 지점. 규칙은 docs/standards/error-handling.md 참고.
 * 예상치 못한 예외의 내부 메시지는 로그에만 남기고 응답에는 노출하지 않는다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e) {
		ErrorCode errorCode = e.getErrorCode();
		String code = errorCode.code();
		String message = e.getMessage();
		LOG.warn("business error code={} message={}", code, message);
		return toResponse(errorCode, message);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
		FieldError fieldError = e.getBindingResult().getFieldError();
		String message = fieldError == null
			? CommonErrorCode.INVALID_INPUT.defaultMessage()
			: fieldError.getField() + ": " + fieldError.getDefaultMessage();
		LOG.warn("validation error {}", message);
		return toResponse(CommonErrorCode.INVALID_INPUT, message);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException e) {
		String causeType = e.getMostSpecificCause().getClass().getSimpleName();
		LOG.warn("unreadable request body: {}", causeType);
		return toResponse(CommonErrorCode.INVALID_INPUT, CommonErrorCode.INVALID_INPUT.defaultMessage());
	}

	/** 쿼리 파라미터 형식 오류(예: 없는 결과 코드, 잘못된 시각 형식)는 500이 아니라 입력 오류로 응답한다. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
		String name = e.getName();
		LOG.warn("parameter type mismatch name={}", name);
		return toResponse(CommonErrorCode.INVALID_INPUT, name + ": 형식이 올바르지 않습니다.");
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiResponse<Void>> handleUploadSize(MaxUploadSizeExceededException e) {
		return toResponse(CommonErrorCode.INVALID_INPUT, "업로드 가능한 파일 크기를 초과했습니다.");
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException e) {
		return toResponse(CommonErrorCode.NOT_FOUND, CommonErrorCode.NOT_FOUND.defaultMessage());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
		return toResponse(CommonErrorCode.METHOD_NOT_ALLOWED, CommonErrorCode.METHOD_NOT_ALLOWED.defaultMessage());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
		LOG.error("unexpected error", e);
		return toResponse(CommonErrorCode.INTERNAL_ERROR, CommonErrorCode.INTERNAL_ERROR.defaultMessage());
	}

	private static ResponseEntity<ApiResponse<Void>> toResponse(ErrorCode errorCode, String message) {
		return ResponseEntity.status(errorCode.status()).body(ApiResponse.error(errorCode, message));
	}
}
