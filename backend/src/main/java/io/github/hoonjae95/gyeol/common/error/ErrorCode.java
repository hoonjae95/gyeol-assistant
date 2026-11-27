package io.github.hoonjae95.gyeol.common.error;

import org.springframework.http.HttpStatus;

/**
 * 에러 코드 계약. 도메인마다 이 인터페이스를 구현한 Enum을 둔다(예: C=공통, D=문서, R=RAG).
 */
public interface ErrorCode {

	HttpStatus status();

	String code();

	String defaultMessage();
}
