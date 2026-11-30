package io.github.hoonjae95.gyeol.common.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 고정 창(fixed window) 카운터. 키별로 창 종료 시각과 횟수를 들고, 창이 지나면 새로 센다.
 * 단일 인스턴스 데모용 메모리 구현이다. 여러 대로 늘리면 Redis 등 공유 저장소 구현으로 바꾼다.
 */
public class FixedWindowRateLimiter {

	private final Map<String, Window> windows = new ConcurrentHashMap<>();
	private final Clock clock;
	private final int maxTrackedKeys;

	public FixedWindowRateLimiter(Clock clock, int maxTrackedKeys) {
		this.clock = clock;
		this.maxTrackedKeys = maxTrackedKeys;
	}

	/** @return 허용되면 true. compute로 키 단위 원자적으로 갱신한다(동시 요청에도 한도를 넘겨 허용하지 않음). */
	public boolean tryAcquire(String key, int limit, Duration window) {
		long now = clock.millis();
		if (windows.size() >= maxTrackedKeys) {
			windows.values().removeIf(w -> w.isExpired(now));
		}
		Window updated = windows.compute(key, (k, current) -> current == null || current.isExpired(now)
			? new Window(now + window.toMillis(), 1)
			: new Window(current.endsAt(), current.count() + 1));
		return updated.count() <= limit;
	}

	int trackedKeys() {
		return windows.size();
	}

	private record Window(long endsAt, int count) {

		boolean isExpired(long now) {
			return now >= endsAt;
		}
	}
}
