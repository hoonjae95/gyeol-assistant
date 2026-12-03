package io.github.hoonjae95.gyeol.rag.ai.ollama;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import io.github.hoonjae95.gyeol.rag.ai.AiException;
import io.github.hoonjae95.gyeol.rag.ai.AiHttpClientFactory;
import io.github.hoonjae95.gyeol.rag.ai.AiInvoker;
import io.github.hoonjae95.gyeol.rag.ai.AiProperties;
import io.github.hoonjae95.gyeol.rag.ai.ChatModelPort.ChatPrompt;

/**
 * 실제 HTTP 서버(JDK 내장)로 요청 형식·재시도·실패 변환을 검증한다.
 */
class OllamaAdapterTest {

	private HttpServer server;
	private final Deque<Reply> replies = new ArrayDeque<>();
	private final AtomicInteger requestCount = new AtomicInteger();
	private final AtomicReference<String> lastBody = new AtomicReference<>();

	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		server.createContext("/", exchange -> {
			requestCount.incrementAndGet();
			lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			Reply reply = replies.isEmpty() ? new Reply(500, "{}") : replies.poll();
			byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(reply.status(), body.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(body);
			}
		});
		server.start();
	}

	@AfterEach
	void stopServer() {
		server.stop(0);
	}

	@Test
	void 채팅은_system_user_메시지와_stream_false로_요청하고_응답_본문을_돌려준다() {
		replies.add(new Reply(200, "{\"message\":{\"role\":\"assistant\",\"content\":\"  답변입니다 \"}}"));

		String answer = chatAdapter().generate(new ChatPrompt("규칙", "질문"));

		assertThat(answer).isEqualTo("답변입니다");
		assertThat(lastBody.get()).contains("\"model\":\"test-chat\"", "\"stream\":false", "\"role\":\"system\"",
			"\"content\":\"질문\"", "\"num_predict\":256");
	}

	@Test
	void 서버_5xx는_재시도하고_성공하면_결과를_돌려준다() {
		replies.add(new Reply(503, "{}"));
		replies.add(new Reply(200, "{\"message\":{\"role\":\"assistant\",\"content\":\"ok\"}}"));

		assertThat(chatAdapter().generate(new ChatPrompt("s", "u"))).isEqualTo("ok");
		assertThat(requestCount.get()).isEqualTo(2);
	}

	@Test
	void 요청_오류_4xx는_재시도하지_않고_AiException() {
		replies.add(new Reply(400, "{\"error\":\"bad\"}"));

		assertThatThrownBy(() -> chatAdapter().generate(new ChatPrompt("s", "u"))).isInstanceOf(AiException.class);
		assertThat(requestCount.get()).isEqualTo(1);
	}

	@Test
	void 재시도를_모두_소진하면_AiException() {
		assertThatThrownBy(() -> chatAdapter().generate(new ChatPrompt("s", "u"))).isInstanceOf(AiException.class);
		assertThat(requestCount.get()).isEqualTo(3); // 최초 1 + 재시도 2
	}

	@Test
	void 임베딩_차원이_설정과_다르면_AiException() {
		replies.add(new Reply(200, "{\"embeddings\":[[0.1,0.2]]}"));

		assertThatThrownBy(() -> embeddingAdapter(3).embed(List.of("약관")))
			.isInstanceOf(AiException.class)
			.hasMessageContaining("차원 불일치");
	}

	@Test
	void 임베딩은_입력_순서대로_벡터를_돌려준다() {
		replies.add(new Reply(200, "{\"embeddings\":[[1,0,0],[0,1,0]]}"));

		List<float[]> vectors = embeddingAdapter(3).embed(List.of("가", "나"));

		assertThat(vectors).hasSize(2);
		assertThat(vectors.get(1)[1]).isEqualTo(1f);
		assertThat(lastBody.get()).contains("\"input\":[\"가\",\"나\"]");
	}

	private OllamaChatAdapter chatAdapter() {
		AiProperties properties = properties(1024);
		return new OllamaChatAdapter(properties, new AiHttpClientFactory(properties), new AiInvoker(properties));
	}

	private OllamaEmbeddingAdapter embeddingAdapter(int dimensions) {
		AiProperties properties = properties(dimensions);
		return new OllamaEmbeddingAdapter(properties, new AiHttpClientFactory(properties), new AiInvoker(properties));
	}

	private AiProperties properties(int dimensions) {
		String baseUrl = "http://localhost:" + server.getAddress().getPort();
		return new AiProperties(new AiProperties.Chat("ollama", 0.1), new AiProperties.Embedding(dimensions, 16),
			new AiProperties.Ollama(baseUrl, "test-chat", "test-embed", 256), null,
			new AiProperties.Http(Duration.ofSeconds(1), Duration.ofSeconds(2)),
			new AiProperties.Retry(2, Duration.ofMillis(10), 2.0, Duration.ofMillis(50)));
	}

	private record Reply(int status, String body) {
	}
}
