# Plan 1 — 골격·표준·CI (D1–2) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 이후 모든 기능이 올라갈 백엔드 골격, 공통 응답·예외·로깅 표준(코드+문서), 로컬 실행 환경(docker compose), CI를 만든다.

**Architecture:** Spring Boot 4.1 단일 백엔드. `common/` 패키지에 표준(응답·예외·로깅)을 두고 도메인 패키지(`document`, `rag`, `ops`)는 이후 Plan에서 추가한다. 표준은 `docs/standards/`에 문서화하고 Spotless·PMD로 CI에서 강제한다.

**Tech Stack:** Java 21, Spring Boot 4.1.3, Gradle 9.9 wrapper, Spotless, PMD 7, JUnit 5, PostgreSQL 16 + pgvector, Ollama, GitHub Actions

후속 Plan (각 단계 시작 시 작성): Plan 2 인덱싱·검색·RAG 엔진(D3–5), Plan 3 Vue 화면(D6–7), Plan 4 AI 리뷰 Agent(D8), Plan 5 평가·README·프로파일(D9–10).

---

## 파일 구조

```
backend/
├── build.gradle                     Spotless·PMD·의존성
├── config/eclipse-formatter.xml     사내 포맷 표준 (복사본)
├── config/pmd-ruleset.xml           사내 PMD 표준 (복사본)
├── src/main/java/io/github/hoonjae95/gyeol/
│   ├── GyeolApplication.java
│   ├── common/api/ApiResponse.java               공통 응답 record
│   ├── common/error/ErrorCode.java               에러 코드 인터페이스
│   ├── common/error/CommonErrorCode.java         공통 에러 코드 Enum
│   ├── common/error/BusinessException.java       업무 예외
│   ├── common/error/GlobalExceptionHandler.java  전역 예외 → ApiResponse
│   ├── common/logging/TraceIdFilter.java         MDC traceId 부여
│   ├── common/logging/TraceContext.java          현재 traceId 조회
│   └── common/config/SecurityConfig.java         임시 permitAll (JWT는 Plan 3)
├── src/main/resources/application.yml
├── src/main/resources/logback-spring.xml
├── src/main/resources/db/migration/V1__extensions.sql
└── src/test/java/.../common/...                  단위·WebMvc 테스트
docs/standards/*.md                  표준 문서 5종
docker-compose.yml, .env.example, .gitignore, README.md, CLAUDE.md
.github/workflows/ci.yml
```

## Task 1: 백엔드 골격 + 품질 도구

**Files:** Create `backend/**` (Initializr 결과), `backend/config/*.xml`; Modify `backend/build.gradle`

- [ ] Initializr 결과(`web, validation, data-jpa, postgresql, flyway, actuator, security`)를 `backend/`에 두고 Boot 버전을 `4.1.3`으로 고정
- [ ] `~/.claude/standards/java/eclipse-formatter.xml`, `pmd-ruleset.xml`을 `backend/config/`로 복사
- [ ] `build.gradle`에 Spotless(eclipse formatter, importOrder `java, javax, org, net, com, '', io.github.hoonjae95`)와 `pmd` 플러그인(`ruleSetFiles = files('config/pmd-ruleset.xml')`, `ruleSets = []`) 추가, `check.dependsOn spotlessCheck`
- [ ] 기본 `GyeolApplicationTests`(DB 필요) 삭제 — DB 통합 테스트는 Plan 2에서 Testcontainers로 추가
- [ ] Run: `./gradlew spotlessApply check` → BUILD SUCCESSFUL
- [ ] Commit: `chore: Spring Boot 4.1 백엔드 골격, Spotless·PMD 적용`

## Task 2: 공통 응답 `ApiResponse<T>`

**Files:** Create `common/api/ApiResponse.java`, Test `common/api/ApiResponseTest.java`

- [ ] 실패 테스트 작성: `ApiResponse.ok("x")`는 `success=true, code="OK", data="x"`, traceId는 MDC 값
- [ ] `./gradlew test --tests '*ApiResponseTest'` → FAIL(클래스 없음)
- [ ] 구현:
```java
public record ApiResponse<T>(boolean success, String code, String message, T data, String traceId) {
	private static final String OK_CODE = "OK";
	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(true, OK_CODE, null, data, TraceContext.currentTraceId());
	}
	public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
		return new ApiResponse<>(false, errorCode.code(), message, null, TraceContext.currentTraceId());
	}
}
```
- [ ] 테스트 PASS 확인 → Commit `feat: 공통 응답 ApiResponse 추가`

## Task 3: traceId 필터

**Files:** Create `common/logging/TraceIdFilter.java`, `common/logging/TraceContext.java`, Test `TraceIdFilterTest.java`

규칙: 요청 헤더 `X-Trace-Id`가 `^[A-Za-z0-9-]{8,64}$`이면 그대로 쓰고(채널 간 추적), 아니면 UUID(하이픈 제거 32자) 생성. MDC 키 `traceId`, 응답 헤더 `X-Trace-Id`로 반환, `finally`에서 MDC 제거.

- [ ] 실패 테스트 3건: 유효 헤더 전달 → 그대로 반환 / 헤더 없음 → 32자 생성 / 악성 헤더(`"abc\r\nInjected"`) → 무시하고 생성. 필터 체인 안에서 MDC 값이 같고 종료 후 MDC가 비었는지 확인
- [ ] 구현 (`OncePerRequestFilter`, `@Order(Ordered.HIGHEST_PRECEDENCE)`), `TraceContext.currentTraceId()`는 `MDC.get("traceId")`
- [ ] PASS → Commit `feat: MDC traceId 필터 추가`

## Task 4: 에러 코드·전역 예외 처리

**Files:** Create `ErrorCode.java`, `CommonErrorCode.java`, `BusinessException.java`, `GlobalExceptionHandler.java`, `SecurityConfig.java`; Test `GlobalExceptionHandlerTest.java`(@WebMvcTest + 테스트 전용 컨트롤러)

```java
public interface ErrorCode { HttpStatus status(); String code(); String defaultMessage(); }
public enum CommonErrorCode implements ErrorCode {
	INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
	NOT_FOUND(HttpStatus.NOT_FOUND, "C002", "대상을 찾을 수 없습니다."),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "C003", "지원하지 않는 메서드입니다."),
	TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "C004", "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C999", "일시적인 오류가 발생했습니다.");
}
```
처리 규칙: `BusinessException` → 코드의 status·code, WARN 로그 / `MethodArgumentNotValidException` → C001 + 첫 필드 오류 메시지 / `NoResourceFoundException` → C002 / `HttpRequestMethodNotSupportedException` → C003 / 그 외 `Exception` → C999, ERROR 로그(스택), **내부 메시지는 응답에 노출하지 않음**.

- [ ] 실패 테스트 4건(업무 예외, 검증 실패, 미지원 메서드, 예상치 못한 예외 → 500 + 내부 메시지 미노출, 응답 헤더/바디 traceId 일치)
- [ ] 구현 → PASS → Commit `feat: 에러 코드 체계와 전역 예외 처리`

## Task 5: 설정·로깅·DB 마이그레이션·docker compose

**Files:** Create `application.yml`, `logback-spring.xml`, `V1__extensions.sql`, `docker-compose.yml`, `.env.example`, `.gitignore`

- [ ] `application.yml`: datasource는 `${DB_URL:jdbc:postgresql://localhost:5432/gyeol}` 등 환경변수, `spring.jpa.hibernate.ddl-auto=validate`, `open-in-view=false`, actuator는 health만 노출
- [ ] `logback-spring.xml`: 패턴 `%d %-5level [%X{traceId:-}] %logger{36} - %msg%n`
- [ ] `V1__extensions.sql`: `CREATE EXTENSION IF NOT EXISTS vector; CREATE EXTENSION IF NOT EXISTS pg_trgm;`
- [ ] `docker-compose.yml`: `pgvector/pgvector:pg16`(healthcheck), `ollama/ollama`(볼륨), backend는 Plan 2 이후 추가
- [ ] Run: `docker compose up -d postgres` 후 `./gradlew bootRun` → Flyway V1 적용 로그, `/actuator/health` UP (Docker 미기동 시 이 단계는 보류하고 기록)
- [ ] Commit `chore: 설정 외부화, 로깅 패턴, docker compose, 확장 마이그레이션`

## Task 6: 표준 문서

**Files:** Create `docs/standards/api-response.md`, `error-handling.md`, `logging.md`, `code-convention.md`, `git-convention.md`

- [ ] 각 문서는 "규칙 → 이유 → 코드 위치(링크) → 예시"로 작성. 실제 코드와 다른 내용 금지
- [ ] Commit `docs: 기술 표준 문서 5종`

## Task 7: CI·저장소 문서

**Files:** Create `.github/workflows/ci.yml`, `.github/pull_request_template.md`, `README.md`(초안), `CLAUDE.md`

- [ ] `ci.yml`: push/PR → `actions/setup-java@v4`(temurin 21, gradle 캐시) → `./gradlew check` (working-directory backend)
- [ ] README 초안: 한 줄 소개(가상 브랜드 고지), 공고 매핑 표(진행 상태 열 포함), 실행 방법
- [ ] Commit `ci: 백엔드 check 워크플로우, README·CLAUDE.md 초안`
- [ ] (사용자 확인 후) `gh repo create hoonjae95/gyeol-assistant --public --source . --push`

## Self-Review
- 설계서 §3(구조), §4(스택), §8(표준), §9 중 CI 부분이 Task 1–7로 커버됨. §5–7, §9 AI 리뷰, §10–11은 후속 Plan 범위.
- 타입 이름 일관성: `ErrorCode.code()/status()/defaultMessage()`, `TraceContext.currentTraceId()`를 Task 2·3·4에서 동일하게 사용.
