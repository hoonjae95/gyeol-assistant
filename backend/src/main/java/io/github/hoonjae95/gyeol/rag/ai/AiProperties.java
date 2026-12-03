package io.github.hoonjae95.gyeol.rag.ai;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 연동 설정. 모델명·주소·타임아웃·재시도 정책은 코드에 두지 않는다.
 */
@ConfigurationProperties("gyeol.ai")
public record AiProperties(Chat chat, Embedding embedding, Ollama ollama, Claude claude, Http http, Retry retry) {

	/** @param provider ollama | claude */
	public record Chat(String provider, double temperature) {
	}

	/** @param dimensions DB vector 컬럼 차원과 같아야 한다 */
	public record Embedding(int dimensions, int batchSize) {
	}

	/** @param maxTokens 답변 최대 토큰(num_predict). CPU 추론은 토큰 수에 비례해 느려지므로 상한으로 지연 시간을 묶는다 */
	public record Ollama(String baseUrl, String chatModel, String embeddingModel, int maxTokens) {
	}

	/** @param apiKey 환경변수 ANTHROPIC_API_KEY로만 주입 */
	public record Claude(String baseUrl, String apiKey, String model, int maxTokens, String apiVersion) {
	}

	public record Http(Duration connectTimeout, Duration readTimeout) {
	}

	public record Retry(long maxRetries, Duration delay, double multiplier, Duration maxDelay) {
	}
}
