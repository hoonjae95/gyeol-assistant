package io.github.hoonjae95.gyeol.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 통합 테스트에서 실제 LLM 대신 결정적인 Fake 포트를 쓴다.
 */
@TestConfiguration
public class FakeAiConfig {

	@Bean
	@Primary
	public FakeEmbeddingPort fakeEmbeddingPort() {
		return new FakeEmbeddingPort(1024);
	}

	@Bean
	@Primary
	public FakeChatModelPort fakeChatModelPort() {
		return new FakeChatModelPort();
	}
}
