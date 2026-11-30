package io.github.hoonjae95.gyeol.rag.engine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;
import io.github.hoonjae95.gyeol.rag.retrieve.FusedChunk;

/**
 * 요청 1건의 실행 컨텍스트. Step 사이에서 데이터를 전달하며 요청 간에 공유하지 않는다.
 * 질문 원문(question)은 마스킹 전 값이므로 로그·DB·외부 호출에 쓰지 않는다.
 * <p>
 * 접근자는 record 스타일(필드명과 같은 메서드명)로 통일한다. 요청 스레드 하나에서만 쓰므로 동시성 컬렉션이 필요 없다.
 */
@SuppressWarnings({"PMD.AvoidFieldNameMatchingMethodName", "PMD.UseConcurrentHashMap"})
public final class RagContext {

	private final String traceId;
	private final String question;
	private final long startNanos = System.nanoTime();
	private final Map<String, List<ChunkHit>> candidates = new LinkedHashMap<>();
	private final Map<String, Long> stepLatencyMs = new LinkedHashMap<>();

	private String maskedQuestion;
	private float[] queryEmbedding = new float[0];
	private List<FusedChunk> evidence = List.of();
	private RagResultCode resultCode;
	private String answer;
	private String model;
	private Long queryId;

	public RagContext(String traceId, String question) {
		this.traceId = traceId;
		this.question = question;
	}

	/** 결과를 확정한다. 이후 alwaysRun이 아닌 Step은 실행되지 않는다. */
	public void complete(RagResultCode code, String finalAnswer) {
		this.resultCode = code;
		this.answer = finalAnswer;
	}

	public boolean isCompleted() {
		return resultCode != null;
	}

	public long elapsedMs() {
		return (System.nanoTime() - startNanos) / 1_000_000;
	}

	void recordLatency(String step, long millis) {
		stepLatencyMs.put(step, millis);
	}

	public void putCandidates(String retriever, List<ChunkHit> hits) {
		candidates.put(retriever, List.copyOf(hits));
	}

	public String traceId() {
		return traceId;
	}

	public String question() {
		return question;
	}

	public String maskedQuestion() {
		return maskedQuestion;
	}

	public void setMaskedQuestion(String maskedQuestion) {
		this.maskedQuestion = maskedQuestion;
	}

	public float[] queryEmbedding() {
		return queryEmbedding.clone();
	}

	public void setQueryEmbedding(float[] queryEmbedding) {
		this.queryEmbedding = queryEmbedding == null ? new float[0] : queryEmbedding.clone();
	}

	public Map<String, List<ChunkHit>> candidates() {
		return Collections.unmodifiableMap(candidates);
	}

	public List<FusedChunk> evidence() {
		return evidence;
	}

	public void setEvidence(List<FusedChunk> evidence) {
		this.evidence = List.copyOf(evidence);
	}

	public RagResultCode resultCode() {
		return resultCode;
	}

	public String answer() {
		return answer;
	}

	public String model() {
		return model;
	}

	public void setModel(String model) {
		this.model = model;
	}

	public Long queryId() {
		return queryId;
	}

	public void setQueryId(Long queryId) {
		this.queryId = queryId;
	}

	public Map<String, Long> stepLatencyMs() {
		return Collections.unmodifiableMap(stepLatencyMs);
	}
}
