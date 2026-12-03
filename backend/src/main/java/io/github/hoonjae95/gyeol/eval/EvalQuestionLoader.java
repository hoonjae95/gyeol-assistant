package io.github.hoonjae95.gyeol.eval;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import io.github.hoonjae95.gyeol.eval.EvalQuestion.ExpectedSource;

/**
 * eval/questions.yaml 로더. 형식이 틀리면 평가 결과가 조용히 왜곡되므로, 누락·중복을 읽는 시점에 바로 실패시킨다.
 * <p>
 * 형식: {@code documents}(별칭 → 문서 제목), {@code questions}(id, question, expected[doc, section] 또는 out-of-scope).
 */
@Component
public class EvalQuestionLoader {

	private static final String KEY_DOCUMENTS = "documents";
	private static final String KEY_QUESTIONS = "questions";
	static final String DEFAULT_CATEGORY = "자연어 질문";

	public List<EvalQuestion> load(Path file) throws IOException {
		Map<String, Object> root;
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			// SafeConstructor: 평가셋은 단순 값만 쓰므로 임의 타입 생성(역직렬화 취약점 경로)을 막는다
			root = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
		}
		if (root == null) {
			throw new IllegalArgumentException("평가셋이 비어 있습니다: " + file);
		}
		Map<String, Object> documents = asMap(root.get(KEY_DOCUMENTS), KEY_DOCUMENTS);
		List<Object> items = asList(root.get(KEY_QUESTIONS), KEY_QUESTIONS);

		List<EvalQuestion> questions = new ArrayList<>(items.size());
		Set<String> ids = new HashSet<>();
		for (Object item : items) {
			EvalQuestion question = toQuestion(asMap(item, KEY_QUESTIONS), documents);
			if (!ids.add(question.id())) {
				throw new IllegalArgumentException("질문 id가 중복됩니다: " + question.id());
			}
			questions.add(question);
		}
		return List.copyOf(questions);
	}

	private static EvalQuestion toQuestion(Map<String, Object> item, Map<String, Object> documents) {
		String id = requireText(item.get("id"), "id");
		String question = requireText(item.get("question"), id + ".question");
		Object rawCategory = item.get("category");
		String category = rawCategory == null ? DEFAULT_CATEGORY : requireText(rawCategory, id + ".category");
		boolean outOfScope = Boolean.TRUE.equals(item.get("out-of-scope"));
		List<ExpectedSource> expected = new ArrayList<>();
		Object rawExpected = item.get("expected");
		if (rawExpected != null) {
			for (Object source : asList(rawExpected, id + ".expected")) {
				expected.add(toSource(asMap(source, id + ".expected"), documents, id));
			}
		}
		if (outOfScope == expected.isEmpty()) {
			return new EvalQuestion(id, question, category, expected, outOfScope);
		}
		throw new IllegalArgumentException(
			id + ": 범위 안 질문은 expected가 필요하고, 범위 밖(out-of-scope) 질문은 expected가 없어야 합니다.");
	}

	private static ExpectedSource toSource(Map<String, Object> source, Map<String, Object> documents, String id) {
		String alias = requireText(source.get("doc"), id + ".expected.doc");
		Object title = documents.get(alias);
		if (title == null) {
			throw new IllegalArgumentException(id + ": documents에 없는 문서 별칭입니다: " + alias);
		}
		return new ExpectedSource(title.toString(), requireText(source.get("section"), id + ".expected.section"));
	}

	private static String requireText(Object value, String field) {
		if (value == null || value.toString().isBlank()) {
			throw new IllegalArgumentException("값이 필요합니다: " + field);
		}
		return value.toString().strip();
	}

	@SuppressWarnings("unchecked") // YAML 매핑 노드는 항상 String 키 Map으로 읽힌다(SafeConstructor 기본 동작)
	private static Map<String, Object> asMap(Object value, String field) {
		if (value instanceof Map<?, ?> map) {
			return (Map<String, Object>) map;
		}
		throw new IllegalArgumentException("매핑 형식이어야 합니다: " + field);
	}

	@SuppressWarnings("unchecked") // YAML 시퀀스 노드는 List로 읽힌다
	private static List<Object> asList(Object value, String field) {
		if (value instanceof List<?> list) {
			return (List<Object>) list;
		}
		throw new IllegalArgumentException("목록 형식이어야 합니다: " + field);
	}
}
