package io.github.hoonjae95.gyeol.rag.retrieve;

import java.util.List;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;

/**
 * 검색기. 새 검색 방식(예: BM25 전용 엔진, 재순위 모델) 추가 = 구현체를 빈으로 등록. RetrieveStep은 등록된 전부를 실행한다.
 */
public interface Retriever {

	/** RRF 병합·로그에 쓰는 이름 (vector, keyword ...) */
	String name();

	List<ChunkHit> retrieve(RetrievalQuery query);

	/**
	 * @param text      마스킹된 질문
	 * @param embedding 질문 임베딩 (RetrieveStep이 한 번만 계산해 공유)
	 * @param limit     검색기별 최대 후보 수
	 */
	record RetrievalQuery(String text, float[] embedding, int limit) {
	}
}
