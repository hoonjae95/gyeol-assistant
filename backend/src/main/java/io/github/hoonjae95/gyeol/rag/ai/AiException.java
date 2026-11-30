package io.github.hoonjae95.gyeol.rag.ai;

/**
 * 외부 AI 호출 실패(재시도 소진, 응답 형식 오류). 사용자에게는 원문을 노출하지 않는다.
 */
public class AiException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public AiException(String message) {
		super(message);
	}

	public AiException(String message, Throwable cause) {
		super(message, cause);
	}
}
