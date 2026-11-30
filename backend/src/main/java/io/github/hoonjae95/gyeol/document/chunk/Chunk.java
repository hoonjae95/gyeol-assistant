package io.github.hoonjae95.gyeol.document.chunk;

/**
 * @param seq          문서 내 순번 (0부터)
 * @param sectionLabel 출처 표시용 조항·헤딩 (예: "제5조(보험금의 청구)"), 없으면 null
 * @param content      임베딩·검색 대상 본문
 */
public record Chunk(int seq, String sectionLabel, String content) {
}
