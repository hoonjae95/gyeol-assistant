package io.github.hoonjae95.gyeol.document.chunk;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param maxChars     청크 최대 길이(문자). 넘는 섹션은 겹침 윈도우로 나눈다.
 * @param overlapChars 윈도우 간 겹치는 길이. 문장이 경계에서 잘려 검색이 누락되는 것을 줄인다.
 */
@ConfigurationProperties("gyeol.chunking")
public record ChunkingProperties(int maxChars, int overlapChars) {

	public ChunkingProperties {
		if (maxChars <= 0 || overlapChars < 0 || overlapChars >= maxChars) {
			throw new IllegalArgumentException("chunking 설정 오류: 0 <= overlapChars < maxChars");
		}
	}
}
