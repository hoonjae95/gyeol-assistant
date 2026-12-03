package io.github.hoonjae95.gyeol.common.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import io.github.hoonjae95.gyeol.auth.ApiAuthErrorHandler;

/**
 * 무상태(stateless) API 보안. 고객 API는 비로그인, 운영자 API(/api/v1/admin/**)는 ADMIN 권한 JWT가 필요하다.
 * <p>
 * 웹 서버 없이 뜨는 실행(검색 평가 eval 프로파일)에는 HTTP 보안이 필요 없으므로 웹 애플리케이션일 때만 등록한다.
 */
@Configuration
@ConditionalOnWebApplication
public class SecurityConfig {

	private static final String ADMIN_API = "/api/v1/admin/**";
	private static final String ROLES_CLAIM = "roles";
	private static final String ROLE_PREFIX = "ROLE_";
	private static final String ROLE_ADMIN = "ADMIN";

	// HttpSecurity.build()가 Exception을 선언하는 프레임워크 API라 예외 선언을 허용한다.
	@Bean
	@SuppressWarnings("PMD.SignatureDeclareThrowsException")
	public SecurityFilterChain securityFilterChain(HttpSecurity http, ApiAuthErrorHandler authErrorHandler)
			throws Exception {
		return http
			.csrf(csrf -> csrf.disable())
			.httpBasic(basic -> basic.disable())
			.formLogin(form -> form.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth.requestMatchers(ADMIN_API).hasRole(ROLE_ADMIN).anyRequest().permitAll())
			.oauth2ResourceServer(resource -> resource.jwt(jwt -> jwt.jwtAuthenticationConverter(rolesConverter()))
				.authenticationEntryPoint(authErrorHandler)
				.accessDeniedHandler(authErrorHandler))
			.exceptionHandling(
				handling -> handling.authenticationEntryPoint(authErrorHandler).accessDeniedHandler(authErrorHandler))
			.build();
	}

	private static JwtAuthenticationConverter rolesConverter() {
		JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName(ROLES_CLAIM);
		authorities.setAuthorityPrefix(ROLE_PREFIX);
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}
}
