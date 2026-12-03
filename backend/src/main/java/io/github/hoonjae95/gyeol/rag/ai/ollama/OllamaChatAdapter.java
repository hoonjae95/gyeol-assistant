package io.github.hoonjae95.gyeol.rag.ai.ollama;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.github.hoonjae95.gyeol.rag.ai.AiException;
import io.github.hoonjae95.gyeol.rag.ai.AiHttpClientFactory;
import io.github.hoonjae95.gyeol.rag.ai.AiInvoker;
import io.github.hoonjae95.gyeol.rag.ai.AiProperties;
import io.github.hoonjae95.gyeol.rag.ai.ChatModelPort;

/**
 * Ollama /api/chat 어댑터 (기본 제공자). API 키 없이 로컬에서 재현 가능.
 */
@Component
@ConditionalOnProperty(name = "gyeol.ai.chat.provider", havingValue = "ollama", matchIfMissing = true)
public class OllamaChatAdapter implements ChatModelPort {

	private final RestClient restClient;
	private final AiInvoker invoker;
	private final String model;
	private final double temperature;
	private final int maxTokens;

	public OllamaChatAdapter(AiProperties properties, AiHttpClientFactory clientFactory, AiInvoker invoker) {
		this.restClient = clientFactory.create(properties.ollama().baseUrl());
		this.invoker = invoker;
		this.model = properties.ollama().chatModel();
		this.temperature = properties.chat().temperature();
		this.maxTokens = properties.ollama().maxTokens();
	}

	@Override
	public String generate(ChatPrompt prompt) {
		ChatRequest request = new ChatRequest(model,
			List.of(new Message("system", prompt.system()), new Message("user", prompt.user())), false,
			new Options(temperature, maxTokens));
		ChatResponse response = invoker.call("ollama.chat", () -> restClient.post()
			.uri("/api/chat")
			.contentType(MediaType.APPLICATION_JSON)
			.body(request)
			.retrieve()
			.body(ChatResponse.class));
		if (response == null || response.message() == null || response.message().content() == null) {
			throw new AiException("생성 응답이 비어 있습니다.");
		}
		return response.message().content().strip();
	}

	@Override
	public String modelName() {
		return "ollama:" + model;
	}

	record ChatRequest(String model, List<Message> messages, boolean stream, Options options) {
	}

	record Message(String role, String content) {
	}

	record Options(double temperature, @JsonProperty("num_predict")
	int numPredict) {
	}

	record ChatResponse(Message message) {
	}
}
