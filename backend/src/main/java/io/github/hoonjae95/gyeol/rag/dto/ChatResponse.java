package io.github.hoonjae95.gyeol.rag.dto;

import java.util.ArrayList;
import java.util.List;

import io.github.hoonjae95.gyeol.rag.engine.RagContext;
import io.github.hoonjae95.gyeol.rag.engine.RagResultCode;
import io.github.hoonjae95.gyeol.rag.retrieve.FusedChunk;

/**
 * 고객 화면 응답. sources의 no는 답변 안의 [n] 표시와 같다. 답변을 생성하지 않은 경우 sources는 비운다.
 */
public record ChatResponse(Long queryId, RagResultCode resultCode, String answer, List<Source> sources) {

	private static final int EXCERPT_LENGTH = 160;

	public static ChatResponse from(RagContext context) {
		List<Source> sources = new ArrayList<>();
		if (context.resultCode() == RagResultCode.ANSWERED) {
			List<FusedChunk> evidence = context.evidence();
			for (int i = 0; i < evidence.size(); i++) {
				var hit = evidence.get(i).hit();
				sources.add(new Source(i + 1, hit.documentTitle(), hit.sectionLabel(), excerpt(hit.content())));
			}
		}
		return new ChatResponse(context.queryId(), context.resultCode(), context.answer(), sources);
	}

	private static String excerpt(String content) {
		String oneLine = content.replaceAll("\\s+", " ").strip();
		return oneLine.length() <= EXCERPT_LENGTH ? oneLine : oneLine.substring(0, EXCERPT_LENGTH) + "…";
	}

	public record Source(int no, String documentTitle, String sectionLabel, String excerpt) {
	}
}
