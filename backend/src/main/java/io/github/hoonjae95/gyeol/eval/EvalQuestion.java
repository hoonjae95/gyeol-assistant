package io.github.hoonjae95.gyeol.eval;

import java.util.List;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;

/**
 * 평가 질문 1건.
 *
 * @param category   결과를 나눠 볼 묶음 (예: 자연어 질문, 용어·조항)
 * @param expected   정답으로 인정하는 출처(하나라도 상위 k개에 있으면 적중). 범위 밖 질문은 빈 목록
 * @param outOfScope 약관·FAQ에 근거가 없는 질문 — 근거 가드가 막아야 정답
 */
public record EvalQuestion(String id, String question, String category, List<ExpectedSource> expected,
		boolean outOfScope) {

	public EvalQuestion {
		expected = List.copyOf(expected);
	}

	/**
	 * @param document 문서 제목(업로드 시 입력한 제목)
	 * @param section  청크의 섹션 라벨 — 약관은 "제N조(제목)", FAQ는 질문 헤딩
	 */
	public record ExpectedSource(String document, String section) {

		boolean matches(ChunkHit hit) {
			return document.equals(hit.documentTitle()) && section.equals(hit.sectionLabel());
		}
	}
}
