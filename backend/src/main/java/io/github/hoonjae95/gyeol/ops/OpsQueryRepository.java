package io.github.hoonjae95.gyeol.ops;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import io.github.hoonjae95.gyeol.ops.dto.OpsSummary;
import io.github.hoonjae95.gyeol.ops.dto.QueryLogDetail;
import io.github.hoonjae95.gyeol.ops.dto.QueryLogItem;

/**
 * 운영 화면 조회 전용(읽기만). 저장은 rag.log.QueryLogRepository가 맡는다.
 * 검색 조건은 값이 있는 것만 WHERE에 넣고 항상 바인딩 파라미터로 넘긴다(SQL 문자열에 값을 이어 붙이지 않음).
 * <p>
 * 맵은 모두 메서드 안에서 만들고 버리는 지역 객체라 동시성 컬렉션이 필요 없다.
 */
@SuppressWarnings("PMD.UseConcurrentHashMap")
@Repository
public class OpsQueryRepository {

	private static final String RESULT_ANSWERED = "ANSWERED";
	private static final String RATING_UP = "UP";
	private static final String RATING_DOWN = "DOWN";
	private static final TypeReference<Map<String, Long>> STEP_MAP = new TypeReference<>() {};

	private final JdbcClient jdbc;
	private final JsonMapper jsonMapper;

	public OpsQueryRepository(JdbcClient jdbc, JsonMapper jsonMapper) {
		this.jdbc = jdbc;
		this.jsonMapper = jsonMapper;
	}

	public List<QueryLogItem> search(QueryLogSearch search) {
		Filter filter = Filter.of(search);
		JdbcClient.StatementSpec spec = jdbc.sql("""
				SELECT q.id, q.created_at, q.question_masked, q.result_code, q.top_score, q.model,
				       q.total_latency_ms, f.rating
				FROM query_log q LEFT JOIN feedback f ON f.query_log_id = q.id
				""" + filter.where() + " ORDER BY q.id DESC LIMIT :limit OFFSET :offset")
			.param("limit", search.size())
			.param("offset", search.offset());
		return filter.bind(spec).query((rs, rowNum) -> toItem(rs)).list();
	}

	public long count(QueryLogSearch search) {
		Filter filter = Filter.of(search);
		JdbcClient.StatementSpec spec = jdbc
			.sql("SELECT count(*) FROM query_log q LEFT JOIN feedback f ON f.query_log_id = q.id " + filter.where());
		return filter.bind(spec).query(Long.class).single();
	}

	public Optional<QueryLogDetail> findDetail(long id) {
		Optional<QueryLogDetail> header = jdbc.sql("""
				SELECT q.id, q.trace_id, q.created_at, q.question_masked, q.answer, q.result_code, q.top_score,
				       q.model, q.total_latency_ms, q.step_latency_ms::text AS steps,
				       f.rating, f.comment, f.created_at AS feedback_at
				FROM query_log q LEFT JOIN feedback f ON f.query_log_id = q.id
				WHERE q.id = :id""").param("id", id).query((rs, rowNum) -> toDetail(rs, List.of())).optional();
		return header.map(detail -> withSources(detail, findSources(id)));
	}

	public OpsSummary summarize(Instant from, Instant to) {
		Filter filter = Filter.of(new QueryLogSearch(from, to, null, null, 0, 0));
		Map<String, Long> byResultCode = new LinkedHashMap<>();
		filter.bind(jdbc.sql("SELECT q.result_code, count(*) AS cnt FROM query_log q LEFT JOIN feedback f"
			+ " ON f.query_log_id = q.id " + filter.where() + " GROUP BY q.result_code ORDER BY cnt DESC"))
			.query((rs, rowNum) -> Map.entry(rs.getString("result_code"), rs.getLong("cnt")))
			.list()
			.forEach(entry -> byResultCode.put(entry.getKey(), entry.getValue()));
		long total = byResultCode.values().stream().mapToLong(Long::longValue).sum();
		long up = countRating(filter, RATING_UP);
		long down = countRating(filter, RATING_DOWN);
		Double avg = filter.bind(jdbc.sql("SELECT avg(q.total_latency_ms) FROM query_log q LEFT JOIN feedback f"
			+ " ON f.query_log_id = q.id " + filter.whereWith("q.result_code = :answered")))
			.param("answered", RESULT_ANSWERED)
			.query(Double.class)
			.optional()
			.orElse(null);
		return new OpsSummary(total, byResultCode, up, down, avg == null ? null : Math.round(avg));
	}

	private long countRating(Filter filter, String rating) {
		return filter
			.bind(jdbc.sql("SELECT count(*) FROM query_log q JOIN feedback f ON f.query_log_id = q.id "
				+ filter.whereWith("f.rating = :countRating")))
			.param("countRating", rating)
			.query(Long.class)
			.single();
	}

	private List<QueryLogDetail.Source> findSources(long queryLogId) {
		return jdbc.sql("""
				SELECT s.rank_no, s.score, s.retrievers, c.id AS chunk_id, d.title, c.section_label, c.content
				FROM query_source s
				LEFT JOIN document_chunk c ON c.id = s.chunk_id
				LEFT JOIN document d ON d.id = c.document_id
				WHERE s.query_log_id = :id
				ORDER BY s.rank_no""")
			.param("id", queryLogId)
			.query((rs, rowNum) -> new QueryLogDetail.Source(rs.getInt("rank_no"), rs.getDouble("score"),
				rs.getString("retrievers"), rs.getObject("chunk_id", Long.class), rs.getString("title"),
				rs.getString("section_label"), rs.getString("content")))
			.list();
	}

	private static QueryLogItem toItem(ResultSet rs) throws SQLException {
		return new QueryLogItem(rs.getLong("id"), instant(rs, "created_at"), rs.getString("question_masked"),
			rs.getString("result_code"), rs.getObject("top_score", Double.class), rs.getString("model"),
			rs.getLong("total_latency_ms"), rs.getString("rating"));
	}

	private QueryLogDetail toDetail(ResultSet rs, List<QueryLogDetail.Source> sources) throws SQLException {
		String rating = rs.getString("rating");
		QueryLogDetail.Feedback feedback = rating == null
			? null
			: new QueryLogDetail.Feedback(rating, rs.getString("comment"), instant(rs, "feedback_at"));
		return new QueryLogDetail(rs.getLong("id"), rs.getString("trace_id"), instant(rs, "created_at"),
			rs.getString("question_masked"), rs.getString("answer"), rs.getString("result_code"),
			rs.getObject("top_score", Double.class), rs.getString("model"), rs.getLong("total_latency_ms"),
			jsonMapper.readValue(rs.getString("steps"), STEP_MAP), sources, feedback);
	}

	private static QueryLogDetail withSources(QueryLogDetail d, List<QueryLogDetail.Source> sources) {
		return new QueryLogDetail(d.id(), d.traceId(), d.createdAt(), d.question(), d.answer(), d.resultCode(),
			d.topScore(), d.model(), d.totalLatencyMs(), d.stepLatencyMs(), sources, d.feedback());
	}

	private static Instant instant(ResultSet rs, String column) throws SQLException {
		OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
		return value == null ? null : value.toInstant();
	}

	/** 값이 있는 조건만 모은 WHERE 절과 그 바인딩 값. 컬럼명·연산자는 고정 문자열만 쓴다. */
	private record Filter(List<String> conditions, Map<String, Object> params) {

		static Filter of(QueryLogSearch search) {
			List<String> conditions = new ArrayList<>();
			Map<String, Object> params = new LinkedHashMap<>();
			if (search.from() != null) {
				conditions.add("q.created_at >= :from");
				params.put("from", search.from().atOffset(ZoneOffset.UTC));
			}
			if (search.to() != null) {
				conditions.add("q.created_at < :to");
				params.put("to", search.to().atOffset(ZoneOffset.UTC));
			}
			if (search.resultCode() != null) {
				conditions.add("q.result_code = :resultCode");
				params.put("resultCode", search.resultCode().name());
			}
			if (search.rating() != null) {
				conditions.add("f.rating = :rating");
				params.put("rating", search.rating().name());
			}
			return new Filter(List.copyOf(conditions), Map.copyOf(params));
		}

		String where() {
			return conditions.isEmpty() ? "" : "WHERE " + String.join(" AND ", conditions);
		}

		String whereWith(String extraCondition) {
			List<String> all = new ArrayList<>(conditions);
			all.add(extraCondition);
			return "WHERE " + String.join(" AND ", all);
		}

		JdbcClient.StatementSpec bind(JdbcClient.StatementSpec spec) {
			JdbcClient.StatementSpec bound = spec;
			for (Map.Entry<String, Object> param : params.entrySet()) {
				bound = bound.param(param.getKey(), param.getValue());
			}
			return bound;
		}
	}
}
