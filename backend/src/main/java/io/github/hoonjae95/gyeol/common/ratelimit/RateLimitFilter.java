package io.github.hoonjae95.gyeol.common.ratelimit;

import java.io.IOException;
import java.time.Clock;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import io.github.hoonjae95.gyeol.common.api.ApiErrorWriter;
import io.github.hoonjae95.gyeol.common.error.CommonErrorCode;

/**
 * IP 기준 요청 제한. traceId 필터 다음, Spring Security보다 먼저 실행해 로그인 무차별 대입도 막는다.
 * IP는 remoteAddr만 쓴다 — X-Forwarded-For는 클라이언트가 위조할 수 있으므로 믿지 않는다.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

	private static final Logger LOG = LoggerFactory.getLogger(RateLimitFilter.class);

	private final boolean enabled;
	private final List<CompiledRule> rules;
	private final FixedWindowRateLimiter limiter;
	private final ApiErrorWriter errorWriter;

	public RateLimitFilter(RateLimitProperties properties, ApiErrorWriter errorWriter) {
		this.enabled = properties.enabled();
		this.rules = properties.rules()
			.stream()
			.map(rule -> new CompiledRule(rule, PathPatternParser.defaultInstance.parse(rule.pathPattern())))
			.toList();
		this.limiter = new FixedWindowRateLimiter(Clock.systemUTC(), properties.maxTrackedKeys());
		this.errorWriter = errorWriter;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !enabled || rules.isEmpty();
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		PathContainer path = PathContainer.parsePath(request.getRequestURI());
		String method = request.getMethod();
		String ip = request.getRemoteAddr();
		for (CompiledRule compiled : rules) {
			if (compiled.matches(method, path) && !compiled.tryAcquire(limiter, ip)) {
				String ruleName = compiled.rule().name();
				LOG.warn("rate limited rule={} ip={}", ruleName, ip);
				errorWriter.write(response, CommonErrorCode.TOO_MANY_REQUESTS);
				return;
			}
		}
		chain.doFilter(request, response);
	}

	private record CompiledRule(RateLimitProperties.Rule rule, PathPattern pattern) {

		boolean matches(String method, PathContainer path) {
			boolean anyMethod = rule.method() == null || rule.method().isBlank();
			return (anyMethod || rule.method().equalsIgnoreCase(method)) && pattern.matches(path);
		}

		boolean tryAcquire(FixedWindowRateLimiter limiter, String ip) {
			return limiter.tryAcquire(rule.name() + ':' + ip, rule.limit(), rule.window());
		}
	}
}
