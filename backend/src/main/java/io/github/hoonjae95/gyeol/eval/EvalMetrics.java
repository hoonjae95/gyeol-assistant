package io.github.hoonjae95.gyeol.eval;

import java.util.List;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;
import io.github.hoonjae95.gyeol.eval.EvalQuestion.ExpectedSource;

/**
 * 검색 평가 지표. 질문마다 정답 출처가 1개(또는 동등한 후보 여러 개)라서 Hit@k를 Recall@k로 본다.
 * <ul>
 * <li>Hit@k: 상위 k개 안에 정답 출처가 있는 질문 비율</li>
 * <li>MRR: 정답이 처음 나온 순위의 역수 평균 (못 찾으면 0) — 정답이 얼마나 위에 오는지</li>
 * </ul>
 */
public final class EvalMetrics {

	/** 순위 목록에서 "못 찾음"을 나타내는 값 */
	public static final int MISS = 0;

	private EvalMetrics() {}

	/** 기대 출처가 처음 나온 순위(1부터). 없으면 {@link #MISS} */
	public static int firstHitRank(List<ChunkHit> ranked, List<ExpectedSource> expected) {
		for (int i = 0; i < ranked.size(); i++) {
			ChunkHit hit = ranked.get(i);
			if (expected.stream().anyMatch(source -> source.matches(hit))) {
				return i + 1;
			}
		}
		return MISS;
	}

	/**
	 * @param ranks 질문별 첫 적중 순위 ({@link #MISS} = 못 찾음)
	 * @param ks    Hit@k를 낼 k 목록
	 */
	public static ModeSummary summarize(String mode, List<Integer> ranks, List<Integer> ks) {
		int total = ranks.size();
		List<HitRate> hitRates = ks.stream().map(k -> new HitRate(k, ratio(countWithin(ranks, k), total))).toList();
		double reciprocalSum = ranks.stream().filter(rank -> rank != MISS).mapToDouble(rank -> 1.0 / rank).sum();
		return new ModeSummary(mode, total, hitRates, total == 0 ? 0 : reciprocalSum / total);
	}

	/**
	 * @param passed 질문과 같은 순서로, 근거 가드를 통과했는지(= LLM을 호출했을지)
	 */
	public static GuardSummary guard(List<EvalQuestion> questions, List<Boolean> passed) {
		int inScopeTotal = 0;
		int inScopePassed = 0;
		int outOfScopeTotal = 0;
		int outOfScopeBlocked = 0;
		for (int i = 0; i < questions.size(); i++) {
			boolean pass = passed.get(i);
			if (questions.get(i).outOfScope()) {
				outOfScopeTotal++;
				outOfScopeBlocked += pass ? 0 : 1;
			} else {
				inScopeTotal++;
				inScopePassed += pass ? 1 : 0;
			}
		}
		return new GuardSummary(inScopeTotal, inScopePassed, outOfScopeTotal, outOfScopeBlocked);
	}

	private static long countWithin(List<Integer> ranks, int k) {
		return ranks.stream().filter(rank -> rank != MISS && rank <= k).count();
	}

	private static double ratio(long count, int total) {
		return total == 0 ? 0 : (double) count / total;
	}

	public record HitRate(int k, double rate) {
	}

	public record ModeSummary(String mode, int total, List<HitRate> hitRates, double mrr) {
	}

	/**
	 * @param inScopePassed     범위 안 질문 중 가드를 통과한 수 (높을수록 좋음 — 막히면 답할 수 있는데 상담원으로 보냄)
	 * @param outOfScopeBlocked 범위 밖 질문 중 가드가 막은 수 (높을수록 좋음 — 통과하면 LLM이 지어낼 위험)
	 */
	public record GuardSummary(int inScopeTotal, int inScopePassed, int outOfScopeTotal, int outOfScopeBlocked) {
	}
}
