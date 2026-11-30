package io.github.hoonjae95.gyeol.rag.retrieve;

import java.util.List;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.document.index.ChunkHit;
import io.github.hoonjae95.gyeol.document.index.ChunkRepository;

@Component
public class VectorRetriever implements Retriever {

	public static final String RETRIEVER_NAME = "vector";

	private final ChunkRepository chunkRepository;

	public VectorRetriever(ChunkRepository chunkRepository) {
		this.chunkRepository = chunkRepository;
	}

	@Override
	public String name() {
		return RETRIEVER_NAME;
	}

	@Override
	public List<ChunkHit> retrieve(RetrievalQuery query) {
		return chunkRepository.searchByVector(query.embedding(), query.limit());
	}
}
