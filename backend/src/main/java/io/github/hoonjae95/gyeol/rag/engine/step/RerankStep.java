package io.github.hoonjae95.gyeol.rag.engine.step;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagProperties;
import io.github.hoonjae95.gyeol.rag.engine.RagStep;
import io.github.hoonjae95.gyeol.rag.retrieve.RrfFusion;

@Component
public class RerankStep implements RagStep {

	private final RagProperties.Retrieval retrieval;

	public RerankStep(RagProperties properties) {
		this.retrieval = properties.retrieval();
	}

	@Override
	public String name() {
		return "rerank";
	}

	@Override
	public void apply(RagContext context) {
		context.setEvidence(RrfFusion.fuse(context.candidates(), retrieval.rrfK(), retrieval.topK()));
	}
}
