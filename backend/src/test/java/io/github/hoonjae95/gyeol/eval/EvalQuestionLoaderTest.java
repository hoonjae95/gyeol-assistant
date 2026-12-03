package io.github.hoonjae95.gyeol.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.github.hoonjae95.gyeol.eval.EvalQuestion.ExpectedSource;

class EvalQuestionLoaderTest {

	private static final String HEADER = """
			documents:
			  terms: 한결 든든건강보험 약관
			questions:
			""";

	@TempDir
	Path dir;

	@Test
	void 문서_별칭을_제목으로_풀어_질문을_읽는다() throws IOException {
		Path file = write(HEADER + """
				  - id: T01
				    question: 보험금은 어떻게 청구하나요?
				    expected:
				      - { doc: terms, section: "제5조(보험금의 청구)" }
				  - id: X01
				    question: 자동차 보험료는 얼마인가요?
				    category: 범위 밖
				    out-of-scope: true
				""");

		List<EvalQuestion> questions = new EvalQuestionLoader().load(file);

		assertThat(questions).hasSize(2);
		assertThat(questions.get(0).expected())
			.containsExactly(new ExpectedSource("한결 든든건강보험 약관", "제5조(보험금의 청구)"));
		assertThat(questions.get(0).outOfScope()).isFalse();
		assertThat(questions.get(0).category()).isEqualTo(EvalQuestionLoader.DEFAULT_CATEGORY);
		assertThat(questions.get(1).category()).isEqualTo("범위 밖");
		assertThat(questions.get(1).outOfScope()).isTrue();
		assertThat(questions.get(1).expected()).isEmpty();
	}

	@Test
	void 범위_안_질문에_기대_출처가_없으면_실패() throws IOException {
		Path file = write(HEADER + """
				  - id: T01
				    question: 보험금은 어떻게 청구하나요?
				""");

		assertThatThrownBy(() -> new EvalQuestionLoader().load(file)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("T01");
	}

	@Test
	void id가_중복되면_실패() throws IOException {
		Path file = write(HEADER + """
				  - id: X01
				    question: 하나
				    out-of-scope: true
				  - id: X01
				    question: 둘
				    out-of-scope: true
				""");

		assertThatThrownBy(() -> new EvalQuestionLoader().load(file)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("X01");
	}

	@Test
	void 모르는_문서_별칭이면_실패() throws IOException {
		Path file = write(HEADER + """
				  - id: T01
				    question: 질문
				    expected:
				      - { doc: faq, section: "아무거나" }
				""");

		assertThatThrownBy(() -> new EvalQuestionLoader().load(file)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("faq");
	}

	private Path write(String yaml) throws IOException {
		Path file = dir.resolve("questions.yaml");
		Files.writeString(file, yaml, StandardCharsets.UTF_8);
		return file;
	}
}
