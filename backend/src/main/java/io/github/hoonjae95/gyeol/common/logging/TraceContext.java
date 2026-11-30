package io.github.hoonjae95.gyeol.common.logging;

import java.util.UUID;

import org.slf4j.MDC;

/**
 * 현재 요청의 traceId 조회 지점. traceId는 {@link TraceIdFilter}가 요청 시작 시 MDC에 넣는다.
 */
public final class TraceContext {

	public static final String MDC_KEY = "traceId";

	private TraceContext() {}

	public static String currentTraceId() {
		return MDC.get(MDC_KEY);
	}

	/** 32자 16진수. HTTP 요청 밖(배치·평가 스크립트)에서 시작한 처리도 이 값으로 추적한다. */
	public static String newTraceId() {
		return UUID.randomUUID().toString().replace("-", "");
	}
}
