package io.github.hoonjae95.gyeol.rag.retrieve;

import java.util.Map;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;

/**
 * RRF 병합 결과.
 *
 * @param hit               청크 정보
 * @param rrfScore          Σ 1/(k + rank) — 순위 정렬용 (절대 기준값으로 쓰지 않는다)
 * @param scoresByRetriever 검색기별 원점수 — 근거 충분성 판단(GuardStep)에 쓴다
 */
public record FusedChunk(ChunkHit hit, double rrfScore, Map<String, Double> scoresByRetriever) {

	public double scoreOf(String retriever) {
		return scoresByRetriever.getOrDefault(retriever, 0.0);
	}
}
