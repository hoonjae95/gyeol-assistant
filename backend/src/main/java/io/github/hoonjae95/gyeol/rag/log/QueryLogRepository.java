package io.github.hoonjae95.gyeol.rag.log;

import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import io.github.hoonjae95.gyeol.rag.engine.RagResultCode;

/**
 * 질의 로그·근거·피드백 저장. step_latency_ms가 jsonb라 JdbcClient로 다룬다.
 */
@Repository
public class QueryLogRepository {

	private final JdbcClient jdbc;

	public QueryLogRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public long insert(NewQueryLog log) {
		return jdbc.sql("""
				INSERT INTO query_log (trace_id, question_masked, answer, result_code, top_score, model,
				                       total_latency_ms, step_latency_ms)
				VALUES (:traceId, :question, :answer, :resultCode, :topScore, :model, :totalMs, CAST(:steps AS jsonb))
				RETURNING id""")
			.param("traceId", log.traceId())
			.param("question", log.questionMasked())
			.param("answer", log.answer())
			.param("resultCode", log.resultCode().name())
			.param("topScore", log.topScore())
			.param("model", log.model())
			.param("totalMs", log.totalLatencyMs())
			.param("steps", toJson(log.stepLatencyMs()))
			.query(Long.class)
			.single();
	}

	public void insertSources(long queryLogId, List<NewSource> sources) {
		for (NewSource source : sources) {
			jdbc.sql("""
					INSERT INTO query_source (query_log_id, chunk_id, rank_no, score, retrievers)
					VALUES (:queryLogId, :chunkId, :rankNo, :score, :retrievers)""")
				.param("queryLogId", queryLogId)
				.param("chunkId", source.chunkId())
				.param("rankNo", source.rank())
				.param("score", source.score())
				.param("retrievers", source.retrievers())
				.update();
		}
	}

	public boolean exists(long queryLogId) {
		return jdbc.sql("SELECT count(*) FROM query_log WHERE id = :id")
			.param("id", queryLogId)
			.query(Integer.class)
			.single() > 0;
	}

	/** @return 저장되면 true, 이미 피드백이 있으면 false (UNIQUE 제약 + ON CONFLICT로 동시 요청에도 1건 보장) */
	public boolean insertFeedback(long queryLogId, String rating, String comment) {
		return jdbc.sql("""
				INSERT INTO feedback (query_log_id, rating, comment) VALUES (:queryLogId, :rating, :comment)
				ON CONFLICT (query_log_id) DO NOTHING""")
			.param("queryLogId", queryLogId)
			.param("rating", rating)
			.param("comment", comment)
			.update() == 1;
	}

	/** 단계명(고정 키)과 숫자만 담기므로 직접 직렬화한다. */
	static String toJson(Map<String, Long> stepLatencyMs) {
		StringJoiner joiner = new StringJoiner(",", "{", "}");
		stepLatencyMs.forEach((step, ms) -> joiner.add("\"" + step + "\":" + ms));
		return joiner.toString();
	}

	public record NewQueryLog(String traceId, String questionMasked, String answer, RagResultCode resultCode,
			Double topScore, String model, long totalLatencyMs, Map<String, Long> stepLatencyMs) {
	}

	public record NewSource(long chunkId, int rank, double score, String retrievers) {
	}
}
