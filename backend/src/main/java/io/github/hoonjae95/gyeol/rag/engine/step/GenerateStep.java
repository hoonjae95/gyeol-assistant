package io.github.hoonjae95.gyeol.rag.engine.step;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.rag.ai.ChatModelPort;
import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagResultCode;
import io.github.hoonjae95.gyeol.rag.engine.RagStep;
import io.github.hoonjae95.gyeol.rag.prompt.PromptBuilder;

/**
 * 근거 + 마스킹된 질문으로 답변을 생성한다. 재시도·타임아웃은 어댑터(AiInvoker)가 담당한다.
 */
@Component
public class GenerateStep implements RagStep {

	private final ChatModelPort chatModel;
	private final PromptBuilder promptBuilder;

	public GenerateStep(ChatModelPort chatModel, PromptBuilder promptBuilder) {
		this.chatModel = chatModel;
		this.promptBuilder = promptBuilder;
	}

	@Override
	public String name() {
		return "generate";
	}

	@Override
	public void apply(RagContext context) {
		context.setModel(chatModel.modelName());
		String answer = chatModel.generate(promptBuilder.build(context.maskedQuestion(), context.evidence()));
		context.complete(RagResultCode.ANSWERED, answer);
	}
}
