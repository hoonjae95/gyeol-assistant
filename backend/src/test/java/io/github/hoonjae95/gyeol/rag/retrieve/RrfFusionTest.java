package io.github.hoonjae95.gyeol.rag.retrieve;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;

class RrfFusionTest {

	@Test
	void 두_검색기에_함께_잡힌_청크가_한쪽_1등보다_위로_온다() {
		Map<String, List<ChunkHit>> results = new LinkedHashMap<>();
		results.put("vector", List.of(hit(1, 0.9), hit(2, 0.8)));
		results.put("keyword", List.of(hit(3, 0.7), hit(2, 0.6)));

		List<FusedChunk> fused = RrfFusion.fuse(results, 60, 10);

		assertThat(fused).extracting(f -> f.hit().chunkId()).containsExactly(2L, 1L, 3L);
		assertThat(fused.get(0).rrfScore()).isCloseTo(1.0 / 62 + 1.0 / 62, within(1e-9));
		assertThat(fused.get(0).scoresByRetriever()).containsEntry("vector", 0.8).containsEntry("keyword", 0.6);
	}

	@Test
	void topN개까지만_돌려준다() {
		Map<String, List<ChunkHit>> results = Map.of("vector", List.of(hit(1, 0.9), hit(2, 0.8), hit(3, 0.7)));

		assertThat(RrfFusion.fuse(results, 60, 2)).hasSize(2);
	}

	@Test
	void 결과가_없으면_빈_목록() {
		assertThat(RrfFusion.fuse(Map.of("vector", List.of()), 60, 4)).isEmpty();
	}

	private static ChunkHit hit(long id, double score) {
		return new ChunkHit(id, 1, "약관", "제" + id + "조", "내용" + id, score);
	}
}
