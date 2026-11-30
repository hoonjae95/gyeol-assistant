package io.github.hoonjae95.gyeol.rag.engine.step;

import java.util.List;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.rag.ai.EmbeddingPort;
import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagProperties;
import io.github.hoonjae95.gyeol.rag.engine.RagStep;
import io.github.hoonjae95.gyeol.rag.retrieve.Retriever;
import io.github.hoonjae95.gyeol.rag.retrieve.Retriever.RetrievalQuery;

/**
 * 질문 임베딩을 한 번 계산하고, 등록된 모든 {@link Retriever}로 후보를 모은다. 검색기 추가 시 이 클래스는 바뀌지 않는다.
 */
@Component
public class RetrieveStep implements RagStep {

	private final EmbeddingPort embeddingPort;
	private final List<Retriever> retrievers;
	private final int candidatesPerRetriever;

	public RetrieveStep(EmbeddingPort embeddingPort, List<Retriever> retrievers, RagProperties properties) {
		this.embeddingPort = embeddingPort;
		this.retrievers = List.copyOf(retrievers);
		this.candidatesPerRetriever = properties.retrieval().candidatesPerRetriever();
	}

	@Override
	public String name() {
		return "retrieve";
	}

	@Override
	public void apply(RagContext context) {
		float[] embedding = embeddingPort.embed(List.of(context.maskedQuestion())).get(0);
		context.setQueryEmbedding(embedding);
		RetrievalQuery query = new RetrievalQuery(context.maskedQuestion(), embedding, candidatesPerRetriever);
		for (Retriever retriever : retrievers) {
			context.putCandidates(retriever.name(), retriever.retrieve(query));
		}
	}
}
