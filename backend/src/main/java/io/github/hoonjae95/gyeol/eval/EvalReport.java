package io.github.hoonjae95.gyeol.eval;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import io.github.hoonjae95.gyeol.eval.EvalMetrics.GuardSummary;
import io.github.hoonjae95.gyeol.eval.EvalMetrics.ModeSummary;

/**
 * 평가 실행 1회의 결과.
 *
 * @param settings  재현에 필요한 설정값 (모델, top-k, 임계값 등)
 * @param categories 질문 묶음별 검색 방식 요약 (전체 + 묶음별)
 * @param questions 질문별 상세
 */
public record EvalReport(OffsetDateTime executedAt, List<Setting> settings, List<CategorySummary> categories,
		GuardSummary guard, List<QuestionResult> questions) {

	public EvalReport {
		settings = List.copyOf(settings);
		categories = List.copyOf(categories);
		questions = List.copyOf(questions);
	}

	public record Setting(String name, String value) {
	}

	/** 질문 묶음 하나의 검색 방식별 요약 */
	public record CategorySummary(String category, List<ModeSummary> modes) {

		public CategorySummary {
			modes = List.copyOf(modes);
		}
	}

	/**
	 * @param rankByMode  검색 방식별 첫 적중 순위 ({@link EvalMetrics#MISS} = 못 찾음)
	 * @param guardPassed 근거 가드 통과 여부
	 * @param topVector   하이브리드 상위 k개 중 벡터 최고점
	 * @param topKeyword  하이브리드 상위 k개 중 키워드 최고점
	 */
	public record QuestionResult(EvalQuestion question, Map<String, Integer> rankByMode, boolean guardPassed,
			double topVector, double topKeyword) {

		public QuestionResult {
			rankByMode = Map.copyOf(rankByMode);
		}
	}
}
