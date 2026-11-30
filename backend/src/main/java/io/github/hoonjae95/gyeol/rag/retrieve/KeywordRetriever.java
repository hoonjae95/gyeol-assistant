package io.github.hoonjae95.gyeol.rag.retrieve;

import java.util.List;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;
import io.github.hoonjae95.gyeol.document.index.ChunkRepository;
import io.github.hoonjae95.gyeol.rag.engine.RagProperties;

@Component
public class KeywordRetriever implements Retriever {

	public static final String RETRIEVER_NAME = "keyword";

	private final ChunkRepository chunkRepository;
	private final double minScore;

	public KeywordRetriever(ChunkRepository chunkRepository, RagProperties properties) {
		this.chunkRepository = chunkRepository;
		this.minScore = properties.retrieval().keywordMinScore();
	}

	@Override
	public String name() {
		return RETRIEVER_NAME;
	}

	@Override
	public List<ChunkHit> retrieve(RetrievalQuery query) {
		return chunkRepository.searchByKeyword(query.text(), minScore, query.limit());
	}
}
