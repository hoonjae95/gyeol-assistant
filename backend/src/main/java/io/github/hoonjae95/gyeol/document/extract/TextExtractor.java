package io.github.hoonjae95.gyeol.document.extract;

import java.util.Set;

/**
 * 파일 형식별 텍스트 추출기. 새 형식 지원 = 구현체를 빈으로 등록 ({@link TextExtractorRegistry}).
 */
public interface TextExtractor {

	/** 처리할 수 있는 확장자(소문자, 점 없이) */
	Set<String> extensions();

	String extract(byte[] content);
}
