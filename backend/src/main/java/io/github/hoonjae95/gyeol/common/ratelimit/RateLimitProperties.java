package io.github.hoonjae95.gyeol.common.ratelimit;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 경로별 요청 제한 정책. 정책 추가는 설정 목록에 규칙을 더하는 것으로 끝난다(코드 분기 없음).
 *
 * @param enabled        전체 on/off
 * @param maxTrackedKeys 메모리에 들고 있는 (규칙, IP) 키 상한. 넘으면 만료된 창부터 정리한다.
 * @param rules          요청 경로에 맞는 규칙은 모두 적용한다.
 */
@ConfigurationProperties(prefix = "gyeol.rate-limit")
public record RateLimitProperties(boolean enabled, int maxTrackedKeys, List<Rule> rules) {

	public RateLimitProperties {
		rules = rules == null ? List.of() : List.copyOf(rules);
	}

	/**
	 * @param name        규칙 이름(키 구분용)
	 * @param pathPattern Spring PathPattern 문법 (예: /api/v1/chat/**)
	 * @param method      HTTP 메서드. 비우면 전체
	 * @param limit       창 안에서 허용하는 요청 수
	 * @param window      창 길이
	 */
	public record Rule(String name, String pathPattern, String method, int limit, Duration window) {
	}
}
