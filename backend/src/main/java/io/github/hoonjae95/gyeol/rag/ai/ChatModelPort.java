package io.github.hoonjae95.gyeol.rag.ai;

/**
 * 프롬프트 → 생성 텍스트. 제공자 선택은 설정(gyeol.ai.chat.provider)으로 하며 호출 측 분기는 없다.
 */
public interface ChatModelPort {

	String generate(ChatPrompt prompt);

	String modelName();

	record ChatPrompt(String system, String user) {
	}
}
