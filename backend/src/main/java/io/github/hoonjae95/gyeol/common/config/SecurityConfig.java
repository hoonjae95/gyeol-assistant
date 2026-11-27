package io.github.hoonjae95.gyeol.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 1단계 보안 설정: 무상태(stateless) API. 운영자 API의 JWT 인증은 운영자 화면 작업 때 추가한다.
 */
@Configuration
public class SecurityConfig {

	// HttpSecurity.build()가 Exception을 선언하는 프레임워크 API라 예외 선언을 허용한다.
	@Bean
	@SuppressWarnings("PMD.SignatureDeclareThrowsException")
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
			.csrf(csrf -> csrf.disable())
			.httpBasic(basic -> basic.disable())
			.formLogin(form -> form.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
			.build();
	}
}
