package io.github.hoonjae95.gyeol.rag.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.hoonjae95.gyeol.rag.ai.AiException;

class RagEngineTest {

	private static final RagProperties.Messages MESSAGES = new RagProperties.Messages("근거없음", "차단", "AI오류");

	private final List<String> executed = new ArrayList<>();

	@Test
	void 결과가_확정되면_이후_단계는_건너뛰고_관측_단계만_실행한다() {
		RagEngine engine = new RagEngine(
			List.of(step("validate", ctx -> ctx.complete(RagResultCode.BLOCKED_INPUT, "차단")),
				step("generate", ctx -> ctx.complete(RagResultCode.ANSWERED, "답")), observe()),
			MESSAGES);

		RagContext result = engine.run(new RagContext("t1", "질문"));

		assertThat(executed).containsExactly("validate", "observe");
		assertThat(result.resultCode()).isEqualTo(RagResultCode.BLOCKED_INPUT);
		assertThat(result.stepLatencyMs()).containsOnlyKeys("validate", "observe");
	}

	@Test
	void AI_예외는_AI_ERROR와_안내문구로_바꾸고_관측은_실행한다() {
		RagEngine engine = new RagEngine(List.of(step("generate", ctx -> {
			throw new AiException("timeout");
		}), observe()), MESSAGES);

		RagContext result = engine.run(new RagContext("t1", "질문"));

		assertThat(result.resultCode()).isEqualTo(RagResultCode.AI_ERROR);
		assertThat(result.answer()).isEqualTo("AI오류");
		assertThat(executed).containsExactly("generate", "observe");
	}

	@Test
	void 예상치_못한_예외는_SYSTEM_ERROR() {
		RagEngine engine = new RagEngine(List.of(step("retrieve", ctx -> {
			throw new IllegalStateException("bug");
		}), observe()), MESSAGES);

		assertThat(engine.run(new RagContext("t1", "질문")).resultCode()).isEqualTo(RagResultCode.SYSTEM_ERROR);
	}

	private RagStep step(String name, java.util.function.Consumer<RagContext> action) {
		return new RagStep() {
			@Override
			public String name() {
				return name;
			}

			@Override
			public void apply(RagContext context) {
				executed.add(name);
				action.accept(context);
			}
		};
	}

	private RagStep observe() {
		return new RagStep() {
			@Override
			public String name() {
				return "observe";
			}

			@Override
			public void apply(RagContext context) {
				executed.add("observe");
			}

			@Override
			public boolean alwaysRun() {
				return true;
			}
		};
	}
}
