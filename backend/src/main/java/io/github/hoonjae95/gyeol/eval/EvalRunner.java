package io.github.hoonjae95.gyeol.eval;

import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.eval.EvalReport.CategorySummary;
import io.github.hoonjae95.gyeol.eval.EvalReport.QuestionResult;
import io.github.hoonjae95.gyeol.eval.EvalReport.Setting;
import io.github.hoonjae95.gyeol.rag.ai.EmbeddingPort;
import io.github.hoonjae95.gyeol.rag.engine.RagProperties;

/**
 * 검색 평가 실행기 ({@code eval} 프로파일). 운영과 같은 검색기·RRF·근거 가드로 검색만 수행하고 LLM은 호출하지 않는다.
 * <p>
 * 검색기별 단독 결과와 하이브리드(RRF) 결과를 나란히 측정해, 하이브리드를 택한 근거를 수치로 남긴다.
 */
@Component
@Profile("eval")
public class EvalRunner implements ApplicationRunner {

	static final String ALL_CATEGORY = "범위 안 전체";
	private static final Logger LOG = LoggerFactory.getLogger(EvalRunner.class);

	private final EmbeddingPort embeddingPort;
	private final EvalSearcher searcher;
	private final RagProperties ragProperties;
	private final EvalProperties properties;
	private final EvalQuestionLoader loader;
	private final EvalReportWriter writer;

	public EvalRunner(EmbeddingPort embeddingPort, EvalSearcher searcher, RagProperties ragProperties,
			EvalProperties properties, EvalQuestionLoader loader, EvalReportWriter writer) {
		this.embeddingPort = embeddingPort;
		this.searcher = searcher;
		this.ragProperties = ragProperties;
		this.properties = properties;
		this.loader = loader;
		this.writer = writer;
	}

	@Override
	public void run(ApplicationArguments args) throws IOException {
		List<EvalQuestion> questions = loader.load(properties.questionsPath().toAbsolutePath().normalize());
		List<float[]> embeddings = embeddingPort.embed(questions.stream().map(EvalQuestion::question).toList());
		List<QuestionResult> results = new ArrayList<>(questions.size());
		for (int i = 0; i < questions.size(); i++) {
			results.add(searcher.search(questions.get(i), embeddings.get(i)));
		}
		if (results.stream().allMatch(r -> r.topVector() == 0 && r.topKeyword() == 0)) {
			throw new IllegalStateException("검색 결과가 하나도 없습니다. 샘플 문서를 먼저 인덱싱하세요 (scripts/seed-sample-docs.sh).");
		}

		EvalReport report = new EvalReport(OffsetDateTime.now(), settings(), summarize(results),
			EvalMetrics.guard(questions, results.stream().map(QuestionResult::guardPassed).toList()), results);
		Path file = writer.write(report, properties.resultsDir().toAbsolutePath().normalize());
		if (LOG.isInfoEnabled()) {
			report.categories()
				.forEach(category -> category.modes()
					.forEach(mode -> LOG.info("eval category={} mode={} recall={} mrr={}", category.category(),
						mode.mode(), mode.hitRates(), mode.mrr())));
			LOG.info("eval guard={} report={}", report.guard(), file);
		}
	}

	/** 범위 안 질문 전체 + 묶음(category)별. 묶음이 하나뿐이면 전체만 낸다. */
	private List<CategorySummary> summarize(List<QuestionResult> results) {
		List<QuestionResult> inScope = results.stream().filter(r -> !r.question().outOfScope()).toList();
		List<String> categories = inScope.stream().map(r -> r.question().category()).distinct().toList();
		List<CategorySummary> summaries = new ArrayList<>();
		summaries.add(summarizeCategory(ALL_CATEGORY, inScope));
		if (categories.size() > 1) {
			categories.forEach(category -> summaries.add(summarizeCategory(category,
				inScope.stream().filter(r -> r.question().category().equals(category)).toList())));
		}
		return summaries;
	}

	private CategorySummary summarizeCategory(String category, List<QuestionResult> results) {
		return new CategorySummary(category, searcher.modes()
			.stream()
			.map(mode -> EvalMetrics.summarize(mode, results.stream().map(r -> r.rankByMode().get(mode)).toList(),
				properties.ks()))
			.toList());
	}

	private List<Setting> settings() {
		RagProperties.Retrieval retrieval = ragProperties.retrieval();
		RagProperties.Guard guard = ragProperties.guard();
		return List.of(new Setting("임베딩 모델", embeddingPort.modelName()),
			new Setting("검색기별 후보 수", String.valueOf(retrieval.candidatesPerRetriever())),
			new Setting("LLM에 넘기는 근거 수(top-k)", String.valueOf(retrieval.topK())),
			new Setting("RRF k", String.valueOf(retrieval.rrfK())),
			new Setting("키워드 최소 유사도", String.valueOf(retrieval.keywordMinScore())),
			new Setting("가드 기준(벡터/키워드)", guard.minVectorScore() + " / " + guard.minKeywordScore()));
	}
}
