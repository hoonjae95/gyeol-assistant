package io.github.hoonjae95.gyeol.rag.engine;

/**
 * RAG 파이프라인의 한 단계. 각 Step은 자기 책임만 수행하고, 결과가 확정되면 {@link RagContext#complete}로 조기 종료한다.
 */
public interface RagStep {

	/** 단계별 지연시간 기록 키 */
	String name();

	void apply(RagContext context);

	/** 결과가 이미 확정돼도 실행할지 (관측·로그 Step) */
	default boolean alwaysRun() {
		return false;
	}
}
