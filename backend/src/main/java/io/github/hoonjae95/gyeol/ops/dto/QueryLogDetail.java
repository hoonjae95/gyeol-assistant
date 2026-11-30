package io.github.hoonjae95.gyeol.ops.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 질의 로그 상세: 답변, 근거 청크(순위·점수·검색기), 단계별 지연, 피드백.
 */
public record QueryLogDetail(long id, String traceId, Instant createdAt, String question, String answer,
		String resultCode, Double topScore, String model, long totalLatencyMs, Map<String, Long> stepLatencyMs,
		List<Source> sources, Feedback feedback) {

	public QueryLogDetail {
		stepLatencyMs = Map.copyOf(stepLatencyMs);
		sources = List.copyOf(sources);
	}

	/** 청크가 재인덱싱으로 지워졌으면 chunkId·문서 정보가 null이다(ON DELETE SET NULL). */
	public record Source(int rank, double score, String retrievers, Long chunkId, String documentTitle,
			String sectionLabel, String content) {
	}

	public record Feedback(String rating, String comment, Instant createdAt) {
	}
}
