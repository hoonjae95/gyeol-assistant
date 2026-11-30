package io.github.hoonjae95.gyeol.ops.dto;

import java.time.Instant;

/**
 * 질의 로그 목록 한 줄. 질문은 마스킹된 값이다.
 */
public record QueryLogItem(long id, Instant createdAt, String question, String resultCode, Double topScore,
		String model, long totalLatencyMs, String rating) {
}
