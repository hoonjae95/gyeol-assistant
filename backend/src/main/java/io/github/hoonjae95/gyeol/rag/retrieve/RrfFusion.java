package io.github.hoonjae95.gyeol.rag.retrieve;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;

/**
 * Reciprocal Rank Fusion. 검색기마다 점수 척도가 달라(코사인 vs trigram) 점수를 직접 더할 수 없으므로
 * 순위만으로 합친다: score(d) = Σ 1 / (k + rank). 여러 검색기에 함께 잡힌 청크가 위로 올라온다.
 * <p>
 * 호출 1건 안에서만 쓰는 지역 누적 맵이라 동시성 컬렉션이 필요 없고, 청크마다 누적 객체를 만드는 것이 알고리즘 자체다.
 */
@SuppressWarnings({"PMD.UseConcurrentHashMap", "PMD.AvoidInstantiatingObjectsInLoops"})
public final class RrfFusion {

	private RrfFusion() {}

	public static List<FusedChunk> fuse(Map<String, List<ChunkHit>> resultsByRetriever, int k, int topN) {
		Map<Long, Accumulator> byChunk = new LinkedHashMap<>();
		resultsByRetriever.forEach((retriever, hits) -> {
			for (int rank = 0; rank < hits.size(); rank++) {
				ChunkHit hit = hits.get(rank);
				Accumulator acc = byChunk.computeIfAbsent(hit.chunkId(), id -> new Accumulator(hit));
				acc.rrf += 1.0 / (k + rank + 1);
				acc.scores.merge(retriever, hit.score(), Math::max);
			}
		});
		return byChunk.values()
			.stream()
			.map(acc -> new FusedChunk(acc.hit, acc.rrf, Map.copyOf(acc.scores)))
			.sorted(Comparator.comparingDouble(FusedChunk::rrfScore).reversed())
			.limit(topN)
			.toList();
	}

	private static final class Accumulator {

		private final ChunkHit hit;
		private final Map<String, Double> scores = new LinkedHashMap<>();
		private double rrf;

		Accumulator(ChunkHit hit) {
			this.hit = hit;
		}
	}
}
