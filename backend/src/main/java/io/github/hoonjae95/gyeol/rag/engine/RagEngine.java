package io.github.hoonjae95.gyeol.rag.engine;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.hoonjae95.gyeol.rag.ai.AiException;

/**
 * Step 목록을 순서대로 실행하는 얇은 실행기(Template Method). 실행 구조는 고정, 기능은 Step 교체로 바꾼다.
 * <ul>
 * <li>결과가 확정되면 이후 Step은 건너뛰고 alwaysRun Step(관측)만 실행한다.</li>
 * <li>Step 예외는 여기서 한 번에 결과 코드로 바꾼다 → 관측 Step이 실패 요청도 반드시 기록한다.</li>
 * </ul>
 */
public final class RagEngine {

	private static final Logger LOG = LoggerFactory.getLogger(RagEngine.class);

	private final List<RagStep> steps;
	private final RagProperties.Messages messages;

	public RagEngine(List<RagStep> steps, RagProperties.Messages messages) {
		this.steps = List.copyOf(steps);
		this.messages = messages;
	}

	/** 어떤 Step 예외든 결과 코드로 바꿔야 관측 Step이 실패 요청까지 기록하므로 RuntimeException을 잡는다. */
	@SuppressWarnings("PMD.AvoidCatchingGenericException")
	public RagContext run(RagContext context) {
		for (RagStep step : steps) {
			if (context.isCompleted() && !step.alwaysRun()) {
				continue;
			}
			long start = System.nanoTime();
			try {
				step.apply(context);
			} catch (AiException e) {
				String stepName = step.name();
				LOG.warn("rag step failed step={} cause=ai", stepName);
				context.complete(RagResultCode.AI_ERROR, messages.aiError());
			} catch (RuntimeException e) {
				String stepName = step.name();
				LOG.error("rag step failed step={}", stepName, e);
				context.complete(RagResultCode.SYSTEM_ERROR, messages.aiError());
			} finally {
				context.recordLatency(step.name(), (System.nanoTime() - start) / 1_000_000);
			}
		}
		if (!context.isCompleted()) {
			context.complete(RagResultCode.SYSTEM_ERROR, messages.aiError());
		}
		return context;
	}
}
