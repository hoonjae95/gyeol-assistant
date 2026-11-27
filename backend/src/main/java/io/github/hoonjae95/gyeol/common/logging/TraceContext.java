package io.github.hoonjae95.gyeol.common.logging;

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
}
