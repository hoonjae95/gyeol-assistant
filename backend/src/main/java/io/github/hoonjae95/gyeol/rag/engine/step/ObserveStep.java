package io.github.hoonjae95.gyeol.rag.engine.step;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagStep;
import io.github.hoonjae95.gyeol.rag.log.QueryLogRepository;
import io.github.hoonjae95.gyeol.rag.log.QueryLogRepository.NewQueryLog;
import io.github.hoonjae95.gyeol.rag.log.QueryLogRepository.NewSource;
import io.github.hoonjae95.gyeol.rag.retrieve.FusedChunk;
import io.github.hoonjae95.gyeol.rag.retrieve.VectorRetriever;

/**
 * 모든 질의(차단·근거 부족·오류 포함)를 질의 로그에 남기는 관측 단계. 운영자 화면의 데이터 원천이다.
 * 질문은 마스킹본만 저장한다.
 */
@Component
public class ObserveStep implements RagStep {

	private static final Logger LOG = LoggerFactory.getLogger(ObserveStep.class);

	private final QueryLogRepository queryLogRepository;

	public ObserveStep(QueryLogRepository queryLogRepository) {
		this.queryLogRepository = queryLogRepository;
	}

	@Override
	public String name() {
		return "observe";
	}

	@Override
	public boolean alwaysRun() {
		return true;
	}

	@Override
	public void apply(RagContext context) {
		OptionalDouble topVector = context.evidence()
			.stream()
			.mapToDouble(c -> c.scoreOf(VectorRetriever.RETRIEVER_NAME))
			.max();
		Double topScore = topVector.isPresent() ? topVector.getAsDouble() : null;
		long totalMs = context.elapsedMs();
		String question = context.maskedQuestion() == null ? "" : context.maskedQuestion();
		long queryId = queryLogRepository.insert(new NewQueryLog(context.traceId(), question, context.answer(),
			context.resultCode(), topScore, context.model(), totalMs, context.stepLatencyMs()));
		queryLogRepository.insertSources(queryId, toSources(context.evidence()));
		context.setQueryId(queryId);
		var resultCode = context.resultCode();
		LOG.info("rag query id={} result={} totalMs={} topScore={}", queryId, resultCode, totalMs, topScore);
	}

	private static List<NewSource> toSources(List<FusedChunk> evidence) {
		List<NewSource> sources = new ArrayList<>(evidence.size());
		for (int i = 0; i < evidence.size(); i++) {
			FusedChunk chunk = evidence.get(i);
			String retrievers = String.join(",", chunk.scoresByRetriever().keySet());
			sources.add(new NewSource(chunk.hit().chunkId(), i + 1, chunk.rrfScore(), retrievers));
		}
		return sources;
	}
}
