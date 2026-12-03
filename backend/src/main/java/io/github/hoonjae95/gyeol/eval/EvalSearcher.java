package io.github.hoonjae95.gyeol.eval;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;
import io.github.hoonjae95.gyeol.eval.EvalReport.QuestionResult;
import io.github.hoonjae95.gyeol.rag.engine.RagProperties;
import io.github.hoonjae95.gyeol.rag.engine.step.GuardStep;
import io.github.hoonjae95.gyeol.rag.retrieve.FusedChunk;
import io.github.hoonjae95.gyeol.rag.retrieve.KeywordRetriever;
import io.github.hoonjae95.gyeol.rag.retrieve.Retriever;
import io.github.hoonjae95.gyeol.rag.retrieve.Retriever.RetrievalQuery;
import io.github.hoonjae95.gyeol.rag.retrieve.RrfFusion;
import io.github.hoonjae95.gyeol.rag.retrieve.VectorRetriever;

/**
 * 질문 1건을 운영과 같은 검색기·RRF·근거 가드로 검색하고 방식별 첫 적중 순위를 낸다.
 * <p>
 * 질문 1건 안에서만 쓰는 지역 맵이라 동시성 컬렉션이 필요 없다.
 */
@Component
@Profile("eval")
@SuppressWarnings("PMD.UseConcurrentHashMap")
public class EvalSearcher {

	static final String HYBRID = "hybrid";

	private final List<Retriever> retrievers;
	private final GuardStep guardStep;
	private final RagProperties.Retrieval retrieval;

	public EvalSearcher(List<Retriever> retrievers, GuardStep guardStep, RagProperties ragProperties) {
		// 결과 표의 열 순서를 실행마다 같게 하려고 이름순으로 고정한다
		this.retrievers = retrievers.stream().sorted(Comparator.comparing(Retriever::name)).toList();
		this.guardStep = guardStep;
		this.retrieval = ragProperties.retrieval();
	}

	/** 결과 표에 나오는 검색 방식 이름 (검색기 단독 + hybrid) */
	public List<String> modes() {
		return Stream.concat(retrievers.stream().map(Retriever::name),
			Stream.of(HYBRID)).toList();
	}

	public QuestionResult search(EvalQuestion question, float[] embedding) {
		RetrievalQuery query = new RetrievalQuery(question.question(), embedding, retrieval.candidatesPerRetriever());
		Map<String, List<ChunkHit>> byRetriever = new LinkedHashMap<>();
		for (Retriever retriever : retrievers) {
			byRetriever.put(retriever.name(), retriever.retrieve(query));
		}
		// 순위 측정용으로는 후보 전체를 병합하고, 가드 판정은 운영과 같이 상위 top-k만 본다
		int allCandidates = byRetriever.values().stream().mapToInt(List::size).sum();
		List<FusedChunk> fused = RrfFusion.fuse(byRetriever, retrieval.rrfK(), allCandidates);
		List<FusedChunk> evidence = fused.subList(0, Math.min(retrieval.topK(), fused.size()));

		Map<String, Integer> rankByMode = new LinkedHashMap<>();
		byRetriever.forEach((name, hits) -> rankByMode.put(name, EvalMetrics.firstHitRank(hits, question.expected())));
		rankByMode.put(HYBRID,
			EvalMetrics.firstHitRank(fused.stream().map(FusedChunk::hit).toList(), question.expected()));
		return new QuestionResult(question, rankByMode, guardStep.hasEnoughEvidence(evidence),
			GuardStep.topScore(evidence, VectorRetriever.RETRIEVER_NAME),
			GuardStep.topScore(evidence, KeywordRetriever.RETRIEVER_NAME));
	}
}
