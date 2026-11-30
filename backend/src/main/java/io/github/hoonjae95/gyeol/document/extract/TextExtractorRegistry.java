package io.github.hoonjae95.gyeol.document.extract;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import io.github.hoonjae95.gyeol.common.error.BusinessException;
import io.github.hoonjae95.gyeol.document.DocumentErrorCode;

/**
 * 확장자 → 추출기 매핑. 등록된 {@link TextExtractor} 빈을 모아 만든다(분기 코드 없음).
 */
@Component
public class TextExtractorRegistry {

	private final Map<String, TextExtractor> byExtension;

	public TextExtractorRegistry(List<TextExtractor> extractors) {
		this.byExtension = extractors.stream()
			.flatMap(extractor -> extractor.extensions().stream().map(extension -> Map.entry(extension, extractor)))
			.collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue, (first, second) -> {
				throw new IllegalStateException("확장자 중복 등록: " + first.extensions());
			}));
	}

	/** @return 앞뒤 공백을 제거한 텍스트. 비어 있으면 D004 */
	public String extract(String fileName, byte[] content) {
		TextExtractor extractor = byExtension.get(extensionOf(fileName));
		if (extractor == null) {
			throw new BusinessException(DocumentErrorCode.UNSUPPORTED_FILE_TYPE);
		}
		String text = extractor.extract(content).strip();
		if (text.isEmpty()) {
			throw new BusinessException(DocumentErrorCode.EMPTY_DOCUMENT);
		}
		return text;
	}

	private static String extensionOf(String fileName) {
		if (fileName == null) {
			return "";
		}
		int dot = fileName.lastIndexOf('.');
		return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
	}
}
