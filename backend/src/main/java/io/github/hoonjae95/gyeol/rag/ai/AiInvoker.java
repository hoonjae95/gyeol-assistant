package io.github.hoonjae95.gyeol.rag.ai;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * 외부 AI 호출 공통 지점: 재시도(지수 백오프) + 호출 로그 한 줄(대상/소요시간/결과/시도 횟수).
 * 재시도 대상은 일시 오류(연결·타임아웃, 5xx, 429)뿐이다. 4xx(요청 오류)는 재시도해도 같으므로 바로 실패시킨다.
 */
@Component
public class AiInvoker {

	private static final Logger LOG = LoggerFactory.getLogger(AiInvoker.class);
	private static final int TOO_MANY_REQUESTS = 429;

	private final RetryTemplate retryTemplate;

	public AiInvoker(AiProperties properties) {
		AiProperties.Retry retry = properties.retry();
		this.retryTemplate = new RetryTemplate(RetryPolicy.builder()
			.maxRetries(retry.maxRetries())
			.delay(retry.delay())
			.multiplier(retry.multiplier())
			.maxDelay(retry.maxDelay())
			.predicate(AiInvoker::isTransient)
			.build());
	}

	public <R> R call(String target, Supplier<R> action) {
		AtomicInteger attempts = new AtomicInteger();
		long start = System.nanoTime();
		try {
			R result = retryTemplate.execute(() -> {
				attempts.incrementAndGet();
				return action.get();
			});
			long elapsedMs = elapsedMs(start);
			int tried = attempts.get();
			LOG.info("ai call target={} elapsedMs={} result=OK attempts={}", target, elapsedMs, tried);
			return result;
		} catch (RetryException e) {
			long elapsedMs = elapsedMs(start);
			int tried = attempts.get();
			Throwable cause = e.getCause();
			LOG.error("ai call target={} elapsedMs={} result=FAIL attempts={}", target, elapsedMs, tried, cause);
			throw new AiException("AI 호출 실패: " + target, e);
		}
	}

	static boolean isTransient(Throwable t) {
		if (t instanceof ResourceAccessException || t instanceof HttpServerErrorException) {
			return true;
		}
		return t instanceof HttpClientErrorException e && e.getStatusCode().value() == TOO_MANY_REQUESTS;
	}

	private static long elapsedMs(long startNanos) {
		return (System.nanoTime() - startNanos) / 1_000_000;
	}
}
