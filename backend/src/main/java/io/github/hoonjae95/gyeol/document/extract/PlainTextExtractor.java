package io.github.hoonjae95.gyeol.document.extract;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class PlainTextExtractor implements TextExtractor {

	@Override
	public Set<String> extensions() {
		return Set.of("txt", "md");
	}

	@Override
	public String extract(byte[] content) {
		String text = new String(content, StandardCharsets.UTF_8);
		// UTF-8 BOM 제거 (메모장 저장 파일)
		return text.startsWith("﻿") ? text.substring(1) : text;
	}
}
