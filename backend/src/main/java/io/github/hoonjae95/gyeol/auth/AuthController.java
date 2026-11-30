package io.github.hoonjae95.gyeol.auth;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.github.hoonjae95.gyeol.common.api.ApiResponse;
import io.github.hoonjae95.gyeol.common.error.BusinessException;

/**
 * 운영자 로그인. 무차별 대입은 RateLimitFilter의 login 규칙이 막는다.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);
	private static final String ROLE_PREFIX = "ROLE_";

	private final AuthenticationManager authenticationManager;
	private final TokenService tokenService;

	public AuthController(AuthenticationManager authenticationManager, TokenService tokenService) {
		this.authenticationManager = authenticationManager;
		this.tokenService = tokenService;
	}

	@PostMapping("/login")
	public ApiResponse<TokenService.IssuedToken> login(@Valid @RequestBody
	LoginRequest request) {
		Authentication authentication;
		try {
			authentication = authenticationManager
				.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
		} catch (AuthenticationException e) {
			LOG.warn("admin login failed");
			throw new BusinessException(AuthErrorCode.LOGIN_FAILED, AuthErrorCode.LOGIN_FAILED.defaultMessage(), e);
		}
		List<String> roles = authentication.getAuthorities()
			.stream()
			.map(GrantedAuthority::getAuthority)
			.map(authority -> authority.replaceFirst("^" + ROLE_PREFIX, ""))
			.toList();
		LOG.info("admin login succeeded");
		return ApiResponse.ok(tokenService.issue(authentication.getName(), roles));
	}

	public record LoginRequest(@NotBlank(message = "아이디를 입력해 주세요.") @Size(max = 50)
	String username,
			@NotBlank(message = "비밀번호를 입력해 주세요.") @Size(max = 100)
			String password) {
	}
}
