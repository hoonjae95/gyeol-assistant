package io.github.hoonjae95.gyeol.rag.ai.claude;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import io.github.hoonjae95.gyeol.rag.ai.AiException;
import io.github.hoonjae95.gyeol.rag.ai.AiHttpClientFactory;
import io.github.hoonjae95.gyeol.rag.ai.AiInvoker;
import io.github.hoonjae95.gyeol.rag.ai.AiProperties;
import io.github.hoonjae95.gyeol.rag.ai.ChatModelPort;

/**
 * Anthropic Messages API 어댑터. gyeol.ai.chat.provider=claude 일 때만 등록된다.
 */
@Component
@ConditionalOnProperty(name = "gyeol.ai.chat.provider", havingValue = "claude")
public class ClaudeChatAdapter implements ChatModelPort {

	private final RestClient restClient;
	private final AiInvoker invoker;
	private final AiProperties.Claude claude;
	private final double temperature;

	public ClaudeChatAdapter(AiProperties properties, AiHttpClientFactory clientFactory, AiInvoker invoker) {
		this.claude = properties.claude();
		if (claude.apiKey() == null || claude.apiKey().isBlank()) {
			throw new IllegalStateException("provider=claude 이면 ANTHROPIC_API_KEY 환경변수가 필요합니다.");
		}
		this.restClient = clientFactory.create(claude.baseUrl());
		this.invoker = invoker;
		this.temperature = properties.chat().temperature();
	}

	@Override
	public String generate(ChatPrompt prompt) {
		MessagesRequest request = new MessagesRequest(claude.model(), claude.maxTokens(), temperature,
			prompt.system(), List.of(new Message("user", prompt.user())));
		MessagesResponse response = invoker.call("claude.messages", () -> restClient.post()
			.uri("/v1/messages")
			.header("x-api-key", claude.apiKey())
			.header("anthropic-version", claude.apiVersion())
			.contentType(MediaType.APPLICATION_JSON)
			.body(request)
			.retrieve()
			.body(MessagesResponse.class));
		if (response == null || response.content() == null) {
			throw new AiException("생성 응답이 비어 있습니다.");
		}
		return response.content().stream()
			.filter(block -> "text".equals(block.type()))
			.map(ContentBlock::text)
			.reduce("", String::concat)
			.strip();
	}

	@Override
	public String modelName() {
		return "claude:" + claude.model();
	}

	record MessagesRequest(String model, int max_tokens, double temperature, String system, List<Message> messages) {
	}

	record Message(String role, String content) {
	}

	record MessagesResponse(List<ContentBlock> content) {
	}

	record ContentBlock(String type, String text) {
	}
}
