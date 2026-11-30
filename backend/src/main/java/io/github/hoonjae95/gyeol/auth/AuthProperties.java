package io.github.hoonjae95.gyeol.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 운영자 계정과 토큰 설정. 비밀번호·서명 키는 환경변수로만 받는다(설정 파일·코드에 두지 않음).
 */
@ConfigurationProperties(prefix = "gyeol.auth")
public record AuthProperties(Admin admin, Jwt jwt) {

	/**
	 * @param username 운영자 아이디
	 * @param password 운영자 비밀번호(평문, 기동 시 BCrypt로 인코딩해 메모리에만 둔다). 비어 있으면 운영자 로그인 비활성
	 */
	public record Admin(String username, String password) {

		public boolean enabled() {
			return password != null && !password.isBlank();
		}
	}

	/**
	 * @param secret HS256 서명 키(32바이트 이상). 비어 있으면 기동마다 무작위 키를 만든다
	 * @param issuer 토큰 발급자
	 * @param ttl    토큰 유효 시간
	 */
	public record Jwt(String secret, String issuer, Duration ttl) {
	}
}
