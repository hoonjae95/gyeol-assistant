package io.github.hoonjae95.gyeol.document.index;

import java.util.List;
import java.util.StringJoiner;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import io.github.hoonjae95.gyeol.document.chunk.Chunk;

/**
 * 청크 저장·검색. pgvector·pg_trgm 연산자를 쓰므로 JPA 대신 네이티브 SQL(JdbcClient)로 둔다.
 * 검색은 INDEXED 상태 문서의 청크만 대상으로 한다.
 */
@Repository
public class ChunkRepository {

	private static final String HIT_COLUMNS = """
			c.id AS chunk_id, c.document_id, d.title AS document_title, c.section_label, c.content""";

	private final JdbcClient jdbc;

	public ChunkRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public void replaceAll(long documentId, List<Chunk> chunks, List<float[]> embeddings) {
		if (chunks.size() != embeddings.size()) {
			throw new IllegalArgumentException("청크와 임베딩 개수가 다릅니다.");
		}
		jdbc.sql("DELETE FROM document_chunk WHERE document_id = :documentId")
			.param("documentId", documentId)
			.update();
		for (int i = 0; i < chunks.size(); i++) {
			Chunk chunk = chunks.get(i);
			jdbc.sql("""
					INSERT INTO document_chunk (document_id, seq, section_label, content, embedding)
					VALUES (:documentId, :seq, :sectionLabel, :content, CAST(:embedding AS vector))""")
				.param("documentId", documentId)
				.param("seq", chunk.seq())
				.param("sectionLabel", chunk.sectionLabel())
				.param("content", chunk.content())
				.param("embedding", toVectorLiteral(embeddings.get(i)))
				.update();
		}
	}

	/** 코사인 거리(<=>) 오름차순 = 유사도 내림차순. HNSW 인덱스(idx_chunk_embedding)를 탄다. */
	public List<ChunkHit> searchByVector(float[] queryEmbedding, int limit) {
		return jdbc.sql("SELECT " + HIT_COLUMNS + """
				, 1 - (c.embedding <=> CAST(:embedding AS vector)) AS score
				FROM document_chunk c JOIN document d ON d.id = c.document_id
				WHERE d.status = 'INDEXED'
				ORDER BY c.embedding <=> CAST(:embedding AS vector)
				LIMIT :limit""")
			.param("embedding", toVectorLiteral(queryEmbedding))
			.param("limit", limit)
			.query(ChunkHit.class)
			.list();
	}

	/**
	 * 질문이 청크 안의 일부 구간과 얼마나 겹치는지(word_similarity). 조항 번호·상품명·고유 용어처럼
	 * 임베딩이 놓치기 쉬운 정확한 단어 일치를 보완한다.
	 */
	public List<ChunkHit> searchByKeyword(String query, double minScore, int limit) {
		return jdbc.sql("SELECT " + HIT_COLUMNS + """
				, word_similarity(:query, c.content) AS score
				FROM document_chunk c JOIN document d ON d.id = c.document_id
				WHERE d.status = 'INDEXED' AND word_similarity(:query, c.content) >= :minScore
				ORDER BY score DESC
				LIMIT :limit""")
			.param("query", query)
			.param("minScore", minScore)
			.param("limit", limit)
			.query(ChunkHit.class)
			.list();
	}

	public int countByDocumentId(long documentId) {
		return jdbc.sql("SELECT count(*) FROM document_chunk WHERE document_id = :documentId")
			.param("documentId", documentId)
			.query(Integer.class)
			.single();
	}

	static String toVectorLiteral(float[] vector) {
		StringJoiner joiner = new StringJoiner(",", "[", "]");
		for (float value : vector) {
			joiner.add(Float.toString(value));
		}
		return joiner.toString();
	}
}
