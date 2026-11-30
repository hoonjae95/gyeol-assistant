package io.github.hoonjae95.gyeol.document.chunk;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class ChunkerTest {

	private final Chunker chunker = new Chunker(new ChunkingProperties(100, 20));

	@Test
	void 조항_단위로_섹션을_나누고_조항명을_라벨로_단다() {
		String text = """
				한결 상해보험 약관
				제1조(목적) 이 약관은 보험계약의 내용을 정합니다.
				제2조(보험금의 지급사유) 회사는 상해로 입원한 경우 입원급여금을 지급합니다.
				""";

		List<Chunk> chunks = chunker.split(text);

		assertThat(chunks).extracting(Chunk::sectionLabel)
			.containsExactly(null, "제1조(목적)", "제2조(보험금의 지급사유)");
		assertThat(chunks.get(0).content()).isEqualTo("한결 상해보험 약관");
		assertThat(chunks).extracting(Chunk::seq).containsExactly(0, 1, 2);
	}

	@Test
	void 마크다운_헤딩도_섹션_경계로_쓴다() {
		String text = """
				## 보험금 청구
				청구서와 진단서를 제출합니다.
				## 해지
				언제든지 해지할 수 있습니다.
				""";

		List<Chunk> chunks = chunker.split(text);

		assertThat(chunks).extracting(Chunk::sectionLabel).containsExactly("보험금 청구", "해지");
		assertThat(chunks.get(0).content()).contains("청구서와 진단서");
	}

	@Test
	void 긴_섹션은_겹침_윈도우로_나누고_같은_라벨을_유지한다() {
		String body = "가".repeat(250);
		List<Chunk> chunks = chunker.split("제3조(긴 조항)\n" + body);

		assertThat(chunks).hasSizeGreaterThan(2);
		assertThat(chunks).allSatisfy(chunk -> {
			assertThat(chunk.content().length()).isLessThanOrEqualTo(100);
			assertThat(chunk.sectionLabel()).isEqualTo("제3조(긴 조항)");
		});
		String first = chunks.get(0).content();
		String second = chunks.get(1).content();
		assertThat(second).startsWith(first.substring(first.length() - 20));
	}
}
