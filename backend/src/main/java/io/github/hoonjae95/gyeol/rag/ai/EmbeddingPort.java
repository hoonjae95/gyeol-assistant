package io.github.hoonjae95.gyeol.rag.ai;

import java.util.List;

/**
 * 텍스트 → 벡터. 구현체(Ollama 등)는 어댑터로 두고 엔진·인덱싱은 이 인터페이스만 의존한다.
 */
public interface EmbeddingPort {

	/** 입력 순서와 같은 순서의 벡터 목록. 각 벡터 길이는 {@link #dimensions()} */
	List<float[]> embed(List<String> texts);

	int dimensions();

	String modelName();
}
