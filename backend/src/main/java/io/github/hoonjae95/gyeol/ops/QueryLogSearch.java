package io.github.hoonjae95.gyeol.ops;

import java.time.Instant;

import io.github.hoonjae95.gyeol.rag.ChatService.FeedbackRating;
import io.github.hoonjae95.gyeol.rag.engine.RagResultCode;

/**
 * 질의 로그 검색 조건. null인 조건은 적용하지 않는다.
 *
 * @param from       포함(이상)
 * @param to         제외(미만)
 * @param resultCode 결과 코드
 * @param rating     피드백 평가
 * @param page       0부터
 * @param size       페이지 크기
 */
public record QueryLogSearch(Instant from, Instant to, RagResultCode resultCode, FeedbackRating rating, int page,
		int size) {

	public long offset() {
		return (long) page * size;
	}
}
