package io.github.hoonjae95.gyeol.rag.engine;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.github.hoonjae95.gyeol.rag.engine.step.GenerateStep;
import io.github.hoonjae95.gyeol.rag.engine.step.GuardStep;
import io.github.hoonjae95.gyeol.rag.engine.step.ObserveStep;
import io.github.hoonjae95.gyeol.rag.engine.step.RerankStep;
import io.github.hoonjae95.gyeol.rag.engine.step.RetrieveStep;
import io.github.hoonjae95.gyeol.rag.engine.step.ValidateStep;

/**
 * 파이프라인 조립 지점. 단계 순서는 여기 한 곳에서만 정한다.
 */
@Configuration
public class RagEngineConfig {

	@Bean
	public RagEngine ragEngine(ValidateStep validate, RetrieveStep retrieve, RerankStep rerank, GuardStep guard,
			GenerateStep generate, ObserveStep observe, RagProperties properties) {
		return new RagEngine(List.of(validate, retrieve, rerank, guard, generate, observe), properties.messages());
	}
}
