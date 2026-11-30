package io.github.hoonjae95.gyeol.support;

import java.util.concurrent.atomic.AtomicReference;

import io.github.hoonjae95.gyeol.rag.ai.AiException;
import io.github.hoonjae95.gyeol.rag.ai.ChatModelPort;

/**
 * 마지막 프롬프트를 기록하고 고정 답변을 돌려주는 Fake. 실패 모드로 AI 장애를 흉내 낸다.
 */
public class FakeChatModelPort implements ChatModelPort {

	public static final String ANSWER = "보험금은 청구서와 진단서를 제출하면 3영업일 이내에 지급됩니다. [1]";

	private final AtomicReference<ChatPrompt> lastPrompt = new AtomicReference<>();
	private volatile boolean failing;

	public void setFailing(boolean failing) {
		this.failing = failing;
	}

	public ChatPrompt lastPrompt() {
		return lastPrompt.get();
	}

	@Override
	public String generate(ChatPrompt prompt) {
		lastPrompt.set(prompt);
		if (failing) {
			throw new AiException("fake chat failure");
		}
		return ANSWER;
	}

	@Override
	public String modelName() {
		return "fake-chat";
	}
}
