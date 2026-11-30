package io.github.hoonjae95.gyeol.rag.prompt;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.rag.ai.ChatModelPort.ChatPrompt;
import io.github.hoonjae95.gyeol.rag.retrieve.FusedChunk;

/**
 * 근거 번호([1], [2]…)를 붙인 프롬프트를 만든다. 응답의 출처 목록도 같은 번호를 쓴다.
 * 시스템 프롬프트는 코드가 아닌 리소스 파일(prompts/answer-system.txt)로 관리한다.
 */
@Component
public class PromptBuilder {

	private static final String SYSTEM_PROMPT_PATH = "prompts/answer-system.txt";

	private final String systemPrompt;

	public PromptBuilder() {
		try {
			this.systemPrompt = new ClassPathResource(SYSTEM_PROMPT_PATH).getContentAsString(StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException("시스템 프롬프트를 읽을 수 없습니다: " + SYSTEM_PROMPT_PATH, e);
		}
	}

	public ChatPrompt build(String maskedQuestion, List<FusedChunk> evidence) {
		StringBuilder user = new StringBuilder("[근거]\n");
		for (int i = 0; i < evidence.size(); i++) {
			var hit = evidence.get(i).hit();
			user.append('[').append(i + 1).append("] ").append(hit.documentTitle());
			if (hit.sectionLabel() != null) {
				user.append(" - ").append(hit.sectionLabel());
			}
			user.append('\n').append(hit.content()).append("\n\n");
		}
		user.append("[질문]\n").append(maskedQuestion);
		return new ChatPrompt(systemPrompt, user.toString());
	}
}
