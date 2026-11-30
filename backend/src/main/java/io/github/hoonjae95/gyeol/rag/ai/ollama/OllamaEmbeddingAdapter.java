package io.github.hoonjae95.gyeol.rag.ai.ollama;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import io.github.hoonjae95.gyeol.rag.ai.AiException;
import io.github.hoonjae95.gyeol.rag.ai.AiHttpClientFactory;
import io.github.hoonjae95.gyeol.rag.ai.AiInvoker;
import io.github.hoonjae95.gyeol.rag.ai.AiProperties;
import io.github.hoonjae95.gyeol.rag.ai.EmbeddingPort;

/**
 * Ollama /api/embed 어댑터. 배치 크기로 나눠 호출하고 응답 차원을 검증한다(모델·DB 차원 불일치 조기 발견).
 */
@Component
public class OllamaEmbeddingAdapter implements EmbeddingPort {

	private final RestClient restClient;
	private final AiInvoker invoker;
	private final String model;
	private final int expectedDimensions;
	private final int batchSize;

	public OllamaEmbeddingAdapter(AiProperties properties, AiHttpClientFactory clientFactory, AiInvoker invoker) {
		this.restClient = clientFactory.create(properties.ollama().baseUrl());
		this.invoker = invoker;
		this.model = properties.ollama().embeddingModel();
		this.expectedDimensions = properties.embedding().dimensions();
		this.batchSize = properties.embedding().batchSize();
	}

	@Override
	public List<float[]> embed(List<String> texts) {
		List<float[]> vectors = new ArrayList<>(texts.size());
		for (int from = 0; from < texts.size(); from += batchSize) {
			List<String> batch = texts.subList(from, Math.min(from + batchSize, texts.size()));
			vectors.addAll(embedBatch(batch));
		}
		return vectors;
	}

	private List<float[]> embedBatch(List<String> batch) {
		EmbedResponse response = invoker.call("ollama.embed", () -> restClient.post()
			.uri("/api/embed")
			.contentType(MediaType.APPLICATION_JSON)
			.body(new EmbedRequest(model, batch))
			.retrieve()
			.body(EmbedResponse.class));
		if (response == null || response.embeddings() == null || response.embeddings().size() != batch.size()) {
			throw new AiException("임베딩 응답 개수가 요청과 다릅니다.");
		}
		for (float[] vector : response.embeddings()) {
			if (vector.length != expectedDimensions) {
				throw new AiException("임베딩 차원 불일치: 기대 " + expectedDimensions + ", 실제 " + vector.length);
			}
		}
		return response.embeddings();
	}

	@Override
	public int dimensions() {
		return expectedDimensions;
	}

	@Override
	public String modelName() {
		return model;
	}

	record EmbedRequest(String model, List<String> input) {
	}

	record EmbedResponse(List<float[]> embeddings) {
	}
}
