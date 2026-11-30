package io.github.hoonjae95.gyeol.document.chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * 약관 구조를 살려 청크를 만든다.
 * <ol>
 * <li>조항(제N조) 또는 마크다운 헤딩(#, ##, ###) 줄을 섹션 경계로 나눈다 — 출처를 "제N조"로 보여주기 위함.</li>
 * <li>섹션이 maxChars를 넘으면 overlapChars만큼 겹치는 윈도우로 다시 나눈다.</li>
 * </ol>
 */
@Component
public class Chunker {

	private static final Pattern SECTION_HEADING = Pattern.compile("^\\s*(제\\s*\\d+\\s*조.*|#{1,3}\\s+.+)$");
	private static final Pattern ARTICLE_TITLE = Pattern.compile("^(제\\s*\\d+\\s*조(?:\\s*\\([^)]*\\))?)");
	private static final int MAX_LABEL_LENGTH = 200;

	private final ChunkingProperties properties;

	public Chunker(ChunkingProperties properties) {
		this.properties = properties;
	}

	public List<Chunk> split(String text) {
		List<Chunk> chunks = new ArrayList<>();
		for (Section section : sections(text)) {
			for (String window : windows(section.body())) {
				chunks.add(new Chunk(chunks.size(), section.label(), window));
			}
		}
		return chunks;
	}

	private static List<Section> sections(String text) {
		List<Section> sections = new ArrayList<>();
		String label = null;
		StringBuilder body = new StringBuilder();
		for (String line : text.split("\\R")) {
			if (SECTION_HEADING.matcher(line).matches()) {
				addIfNotBlank(sections, label, body);
				label = toLabel(line);
				body.setLength(0);
			}
			body.append(line).append('\n');
		}
		addIfNotBlank(sections, label, body);
		return sections;
	}

	private static void addIfNotBlank(List<Section> sections, String label, StringBuilder body) {
		String content = body.toString().strip();
		if (!content.isEmpty()) {
			sections.add(new Section(label, content));
		}
	}

	private static String toLabel(String headingLine) {
		String label = headingLine.strip().replaceFirst("^#+\\s*", "");
		Matcher article = ARTICLE_TITLE.matcher(label);
		if (article.find()) {
			label = article.group(1); // "제5조(보험금의 청구) 본문..." -> "제5조(보험금의 청구)"
		}
		return label.length() > MAX_LABEL_LENGTH ? label.substring(0, MAX_LABEL_LENGTH) : label;
	}

	private List<String> windows(String body) {
		int max = properties.maxChars();
		if (body.length() <= max) {
			return List.of(body);
		}
		int step = max - properties.overlapChars();
		List<String> windows = new ArrayList<>();
		for (int start = 0; start < body.length(); start += step) {
			int end = Math.min(start + max, body.length());
			windows.add(body.substring(start, end).strip());
			if (end == body.length()) {
				break;
			}
		}
		return windows;
	}

	private record Section(String label, String body) {
	}
}
