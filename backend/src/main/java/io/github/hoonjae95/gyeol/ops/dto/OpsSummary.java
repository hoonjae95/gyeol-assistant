package io.github.hoonjae95.gyeol.ops.dto;

import java.util.Map;

/**
 * 기간 집계.
 *
 * @param totalQueries          전체 질의 수
 * @param byResultCode          결과 코드별 건수
 * @param feedbackUp            👍 수
 * @param feedbackDown          👎 수
 * @param answeredAvgLatencyMs  ANSWERED 평균 응답 시간(없으면 null)
 */
public record OpsSummary(long totalQueries, Map<String, Long> byResultCode, long feedbackUp, long feedbackDown,
		Long answeredAvgLatencyMs) {

	public OpsSummary {
		byResultCode = Map.copyOf(byResultCode);
	}
}
