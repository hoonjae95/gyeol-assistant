package io.github.hoonjae95.gyeol.rag.engine.step;

import java.util.List;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagProperties;
import io.github.hoonjae95.gyeol.rag.engine.RagResultCode;
import io.github.hoonjae95.gyeol.rag.engine.RagStep;
import io.github.hoonjae95.gyeol.rag.retrieve.FusedChunk;
import io.github.hoonjae95.gyeol.rag.retrieve.KeywordRetriever;
import io.github.hoonjae95.gyeol.rag.retrieve.VectorRetriever;

/**
 * 근거가 부족하면 LLM을 부르지 않고 상담원 안내로 끝낸다. 대고객 금융 서비스에서 "그럴듯한 오답"은
 * "모른다"보다 위험하므로, 답변 품질의 하한을 검색 점수로 먼저 거른다. (LLM 비용·지연도 절약)
 */
@Component
public class GuardStep implements RagStep {

	private final RagProperties.Guard guard;
	private final String noEvidenceMessage;

	public GuardStep(RagProperties properties) {
		this.guard = properties.guard();
		this.noEvidenceMessage = properties.messages().noEvidence();
	}

	@Override
	public String name() {
		return "guard";
	}

	@Override
	public void apply(RagContext context) {
		if (!hasEnoughEvidence(context.evidence())) {
			context.complete(RagResultCode.NO_EVIDENCE, noEvidenceMessage);
		}
	}

	/** 근거 충분성 판정. 검색 평가(eval)도 같은 기준을 쓰도록 공개한다. */
	public boolean hasEnoughEvidence(List<FusedChunk> evidence) {
		return topScore(evidence, VectorRetriever.RETRIEVER_NAME) >= guard.minVectorScore()
			|| topScore(evidence, KeywordRetriever.RETRIEVER_NAME) >= guard.minKeywordScore();
	}

	public static double topScore(List<FusedChunk> evidence, String retriever) {
		return evidence.stream().mapToDouble(c -> c.scoreOf(retriever)).max().orElse(0);
	}
}
