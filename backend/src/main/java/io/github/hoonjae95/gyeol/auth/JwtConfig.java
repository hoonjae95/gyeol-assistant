package io.github.hoonjae95.gyeol.auth;

import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * 운영자 인증 구성: 시드 계정 1개(메모리) + HS256 JWT.
 */
@Configuration
public class JwtConfig {

	static final String ROLE_ADMIN = "ADMIN";

	private static final Logger LOG = LoggerFactory.getLogger(JwtConfig.class);
	private static final String HMAC_ALGORITHM = "HmacSHA256";
	private static final int MIN_SECRET_BYTES = 32;

	@Bean
	public SecretKey jwtSigningKey(AuthProperties properties) throws NoSuchAlgorithmException {
		String secret = properties.jwt().secret();
		if (secret == null || secret.isBlank()) {
			LOG.warn("JWT_SECRET 미설정: 기동마다 무작위 키를 사용합니다(재기동 시 기존 토큰 무효).");
			return KeyGenerator.getInstance(HMAC_ALGORITHM).generateKey();
		}
		byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < MIN_SECRET_BYTES) {
			throw new IllegalStateException("JWT_SECRET은 32바이트 이상이어야 합니다.");
		}
		return new SecretKeySpec(bytes, HMAC_ALGORITHM);
	}

	@Bean
	public JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
	}

	@Bean
	public JwtDecoder jwtDecoder(SecretKey jwtSigningKey) {
		return NimbusJwtDecoder.withSecretKey(jwtSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public UserDetailsService adminUserDetailsService(AuthProperties properties, PasswordEncoder passwordEncoder) {
		AuthProperties.Admin admin = properties.admin();
		if (!admin.enabled()) {
			LOG.warn("ADMIN_PASSWORD 미설정: 운영자 로그인이 비활성화됩니다.");
			return new InMemoryUserDetailsManager();
		}
		return new InMemoryUserDetailsManager(User.withUsername(admin.username())
			.password(passwordEncoder.encode(admin.password()))
			.roles(ROLE_ADMIN)
			.build());
	}

	@Bean
	public AuthenticationManager authenticationManager(UserDetailsService adminUserDetailsService,
			PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(adminUserDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provider);
	}
}
