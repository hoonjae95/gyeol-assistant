package io.github.hoonjae95.gyeol.document.index;

/**
 * 검색 결과 청크.
 *
 * @param score 검색기별 원점수 (벡터: 코사인 유사도 0~1, 키워드: word_similarity 0~1)
 */
public record ChunkHit(long chunkId, long documentId, String documentTitle, String sectionLabel, String content,
		double score) {
}
