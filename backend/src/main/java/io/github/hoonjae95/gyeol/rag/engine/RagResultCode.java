package io.github.hoonjae95.gyeol.rag.engine;

public enum RagResultCode {
	/** 근거 기반 답변 생성 */
	ANSWERED,
	/** 근거 부족 → LLM 호출 없이 상담원 안내 */
	NO_EVIDENCE,
	/** 인젝션 의심 등 입력 차단 */
	BLOCKED_INPUT,
	/** 외부 AI 호출 실패 */
	AI_ERROR,
	/** 그 외 내부 오류 */
	SYSTEM_ERROR
}
