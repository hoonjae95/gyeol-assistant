package io.github.hoonjae95.gyeol.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class FixedWindowRateLimiterTest {

	private static final Duration MINUTE = Duration.ofMinutes(1);

	private final MutableClock clock = new MutableClock();
	private final FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(clock, 100);

	@Test
	void 창_안에서_한도를_넘으면_거절한다() {
		assertThat(limiter.tryAcquire("chat:1.1.1.1", 2, MINUTE)).isTrue();
		assertThat(limiter.tryAcquire("chat:1.1.1.1", 2, MINUTE)).isTrue();
		assertThat(limiter.tryAcquire("chat:1.1.1.1", 2, MINUTE)).isFalse();
	}

	@Test
	void 창이_지나면_다시_허용한다() {
		limiter.tryAcquire("k", 1, MINUTE);
		assertThat(limiter.tryAcquire("k", 1, MINUTE)).isFalse();

		clock.advance(MINUTE);

		assertThat(limiter.tryAcquire("k", 1, MINUTE)).isTrue();
	}

	@Test
	void 키가_다르면_따로_센다() {
		limiter.tryAcquire("chat:1.1.1.1", 1, MINUTE);

		assertThat(limiter.tryAcquire("chat:2.2.2.2", 1, MINUTE)).isTrue();
	}

	@Test
	void 키_상한에_닿으면_만료된_창을_정리한다() {
		FixedWindowRateLimiter small = new FixedWindowRateLimiter(clock, 2);
		small.tryAcquire("a", 1, MINUTE);
		small.tryAcquire("b", 1, MINUTE);
		clock.advance(MINUTE);

		small.tryAcquire("c", 1, MINUTE);

		assertThat(small.trackedKeys()).isEqualTo(1);
	}

	private static final class MutableClock extends Clock {

		private Instant now = Instant.parse("2026-11-30T00:00:00Z");

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}
	}
}
