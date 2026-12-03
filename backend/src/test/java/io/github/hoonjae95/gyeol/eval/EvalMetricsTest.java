package io.github.hoonjae95.gyeol.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;
import io.github.hoonjae95.gyeol.eval.EvalMetrics.GuardSummary;
import io.github.hoonjae95.gyeol.eval.EvalMetrics.ModeSummary;
import io.github.hoonjae95.gyeol.eval.EvalQuestion.ExpectedSource;

class EvalMetricsTest {

	private static final String TERMS = "약관";

	@Test
	void 기대_출처가_처음_나온_순위를_1부터_센다() {
		List<ChunkHit> ranked = List.of(hit("제1조(목적)"), hit("제5조(보험금의 청구)"), hit("제5조(보험금의 청구)"));

		int rank = EvalMetrics.firstHitRank(ranked, List.of(new ExpectedSource(TERMS, "제5조(보험금의 청구)")));

		assertThat(rank).isEqualTo(2);
	}

	@Test
	void 기대_출처가_없으면_0() {
		int rank = EvalMetrics.firstHitRank(List.of(hit("제1조(목적)")),
			List.of(new ExpectedSource(TERMS, "제5조(보험금의 청구)")));

		assertThat(rank).isZero();
	}

	@Test
	void 문서가_다르면_조항_이름이_같아도_적중이_아니다() {
		ChunkHit other = new ChunkHit(1, 2, "다른 약관", "제1조(목적)", "내용", 0.9);

		assertThat(EvalMetrics.firstHitRank(List.of(other), List.of(new ExpectedSource(TERMS, "제1조(목적)"))))
			.isZero();
	}

	@Test
	void 순위_목록으로_Hit_at_k와_MRR을_계산한다() {
		// 1등 적중, 3등 적중, 미적중
		ModeSummary summary = EvalMetrics.summarize("hybrid", List.of(1, 3, 0), List.of(1, 3, 5));

		assertThat(summary.total()).isEqualTo(3);
		assertThat(summary.hitRates()).extracting(EvalMetrics.HitRate::rate)
			.containsExactly(1.0 / 3, 2.0 / 3, 2.0 / 3);
		assertThat(summary.mrr()).isCloseTo((1.0 + 1.0 / 3 + 0) / 3, within(1e-9));
	}

	@Test
	void 질문이_없으면_지표는_0() {
		ModeSummary summary = EvalMetrics.summarize("vector", List.of(), List.of(1));

		assertThat(summary.mrr()).isZero();
		assertThat(summary.hitRates()).extracting(EvalMetrics.HitRate::rate).containsExactly(0.0);
	}

	@Test
	void 가드는_범위_안이면_통과를_범위_밖이면_차단을_정답으로_센다() {
		List<EvalQuestion> questions = List.of(inScope("A"), inScope("B"), outOfScope("X"), outOfScope("Y"));
		List<Boolean> passed = List.of(true, false, false, true);

		GuardSummary summary = EvalMetrics.guard(questions, passed);

		assertThat(summary.inScopeTotal()).isEqualTo(2);
		assertThat(summary.inScopePassed()).isEqualTo(1);
		assertThat(summary.outOfScopeTotal()).isEqualTo(2);
		assertThat(summary.outOfScopeBlocked()).isEqualTo(1);
	}

	private static ChunkHit hit(String section) {
		return new ChunkHit(1, 1, TERMS, section, "내용", 0.5);
	}

	private static EvalQuestion inScope(String id) {
		return new EvalQuestion(id, "질문", "일반", List.of(new ExpectedSource(TERMS, "제1조(목적)")), false);
	}

	private static EvalQuestion outOfScope(String id) {
		return new EvalQuestion(id, "질문", "일반", List.of(), true);
	}
}
