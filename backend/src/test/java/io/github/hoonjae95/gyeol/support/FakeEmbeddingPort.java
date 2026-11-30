package io.github.hoonjae95.gyeol.support;

import java.util.List;

import io.github.hoonjae95.gyeol.rag.ai.AiException;
import io.github.hoonjae95.gyeol.rag.ai.EmbeddingPort;

/**
 * 글자 2-gram을 해시해 만든 결정적 벡터. 같은 단어를 많이 공유할수록 코사인 유사도가 높아져
 * 실제 모델 없이도 "관련 문서가 위로 온다"를 검증할 수 있다.
 */
public class FakeEmbeddingPort implements EmbeddingPort {

	private final int dimensions;
	private volatile boolean failing;

	public FakeEmbeddingPort(int dimensions) {
		this.dimensions = dimensions;
	}

	public void setFailing(boolean failing) {
		this.failing = failing;
	}

	@Override
	public List<float[]> embed(List<String> texts) {
		if (failing) {
			throw new AiException("fake embedding failure");
		}
		return texts.stream().map(this::vectorOf).toList();
	}

	private float[] vectorOf(String text) {
		float[] vector = new float[dimensions];
		String compact = text.replaceAll("\\s+", "");
		for (int i = 0; i + 1 < compact.length(); i++) {
			int bucket = Math.floorMod(compact.substring(i, i + 2).hashCode(), dimensions);
			vector[bucket] += 1f;
		}
		double norm = 0;
		for (float v : vector) {
			norm += v * v;
		}
		if (norm == 0) {
			vector[0] = 1f;
			return vector;
		}
		float scale = (float) (1 / Math.sqrt(norm));
		for (int i = 0; i < vector.length; i++) {
			vector[i] *= scale;
		}
		return vector;
	}

	@Override
	public int dimensions() {
		return dimensions;
	}

	@Override
	public String modelName() {
		return "fake-embedding";
	}
}
