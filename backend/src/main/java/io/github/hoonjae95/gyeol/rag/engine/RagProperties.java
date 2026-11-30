package io.github.hoonjae95.gyeol.rag.engine;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RAG 정책 값. 검색 개수·임계값·안내 문구는 모두 설정으로 바꾼다(코드 수정 없이 튜닝).
 */
@ConfigurationProperties("gyeol.rag")
public record RagProperties(Retrieval retrieval, Guard guard, Messages messages, List<String> injectionPatterns) {

	/**
	 * @param candidatesPerRetriever 검색기별 후보 수
	 * @param topK                   병합 후 LLM에 넘길 근거 수
	 * @param rrfK                   RRF 상수 (클수록 하위 순위 영향 증가, 관례값 60)
	 * @param keywordMinScore        키워드 검색 최소 word_similarity
	 */
	public record Retrieval(int candidatesPerRetriever, int topK, int rrfK, double keywordMinScore) {
	}

	/** 근거 충분성: 벡터 최고점 또는 키워드 최고점 중 하나라도 기준 이상이어야 LLM을 호출한다. */
	public record Guard(double minVectorScore, double minKeywordScore) {
	}

	public record Messages(String noEvidence, String blockedInput, String aiError) {
	}
}
