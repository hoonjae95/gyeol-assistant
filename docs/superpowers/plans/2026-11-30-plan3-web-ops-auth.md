# Plan 3 — 운영 조회 API·운영자 인증·Vue 화면 (D6–7) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 고객이 브라우저에서 결이에게 질문하고 출처를 확인하며, 운영자가 로그인해 문서 상태·질의 로그·피드백을 보고 문서 보강 대상을 찾을 수 있게 한다.

**Architecture:** 백엔드는 `auth`(JWT 로그인·인가), `common/ratelimit`(경로별 요청 제한 정책 등록형), `ops`(질의 로그 조회·통계) 패키지를 추가한다. 프론트엔드는 `frontend/`에 Vue 3 SPA 하나로 고객 화면(`/`)과 운영자 화면(`/admin/**`)을 둔다. 개발 시 Vite 프록시로 `/api`를 백엔드에 넘겨 CORS를 열지 않는다.

**Tech Stack:** Spring Security 7 OAuth2 Resource Server(Nimbus JWT, HS256), Vue 3.5, Vite, PrimeVue 4, Tailwind 4, Vue Router 4, Biome 2

---

## 결정 사항
- **운영자 계정**: 시드 계정 1개. `ADMIN_USERNAME`(기본 `admin`)·`ADMIN_PASSWORD`(필수, 미설정 시 운영자 로그인 비활성 + WARN). 기동 시 BCrypt로 인코딩해 메모리에 둔다.
- **JWT 서명 키**: `JWT_SECRET`(32바이트 이상). 미설정이면 기동마다 무작위 키를 만들고 WARN(재기동 시 토큰 무효). 코드·설정 파일에 키를 두지 않는다(PMD `HardCodedCryptoKey`).
- **토큰 보관**: 프론트는 `sessionStorage`(탭 닫으면 로그아웃). 데모 범위이므로 refresh token은 두지 않는다.
- **인가 실패 응답**: 401 `A002`, 403 `A003`도 `ApiResponse` 형식. 로그인 실패는 `A001`(아이디/비밀번호 중 무엇이 틀렸는지 알리지 않음).
- **요청 제한**: `gyeol.rate-limit.rules` 목록(경로 패턴, 허용 횟수, 시간 창). 고객 질문과 로그인에 각각 적용. IP는 `remoteAddr` 기준(프록시 헤더를 믿지 않음). 초과 시 429 `C004`.
- **답변 렌더링**: `v-html`을 쓰지 않는다. 답변 문자열을 토큰(`[n]` 출처, `**굵게**`, 줄바꿈)으로 나눠 템플릿으로 그린다 → XSS 차단.
- **브랜드**: 가상 "한결생명" 색(청록 계열)과 텍스트 로고만 쓴다. 실존 보험사·앱의 디자인을 따라 하지 않는다.
- **범위 밖(이번 Plan)**: 컨테이너 이미지·compose에 backend/frontend 추가는 Plan 5(README와 함께).

## 파일 구조
```
backend/src/main/java/io/github/hoonjae95/gyeol/
  auth/AuthProperties.java          운영자 계정·JWT 설정
  auth/AuthErrorCode.java           A001~A003
  auth/JwtConfig.java               JwtEncoder/Decoder, 키 준비
  auth/TokenService.java            토큰 발급
  auth/AuthController.java          POST /api/v1/auth/login
  auth/ApiAuthErrorHandler.java     401/403 → ApiResponse
  common/config/SecurityConfig.java (수정) /api/v1/admin/** ADMIN
  common/ratelimit/RateLimitProperties.java, FixedWindowRateLimiter.java, RateLimitFilter.java
  common/api/PageResponse.java
  ops/QueryLogSearch.java           필터 record (기간·결과 코드·평가·페이지)
  ops/OpsQueryRepository.java       JdbcClient 조회 (목록·상세·통계)
  ops/OpsService.java, OpsController.java
  ops/dto/QueryLogItem, QueryLogDetail, OpsSummary
frontend/
  package.json, vite.config.js, biome.json(사내 표준 복사), index.html
  src/main.js, App.vue, router.js, style.css
  src/api/client.js                 ApiResponse 해석, 토큰, 401 처리
  src/auth/session.js               토큰 보관
  src/components/AnswerText.vue     답변 토큰 렌더링
  src/views/ChatView.vue            고객 채팅
  src/views/admin/LoginView.vue, AdminLayout.vue, DocumentsView.vue, QueryLogsView.vue, StatsView.vue
```

## Tasks
1. **요청 제한**: `FixedWindowRateLimiter` 단위 테스트(창 내 초과 차단, 창 경과 후 재허용, 키 분리). 필터 통합 테스트(한도 초과 시 429 C004).
2. **운영자 인증**: 통합 테스트 — 로그인 성공 시 토큰, 실패 A001, 토큰 없이 `/api/v1/admin/documents` 401 A002, 토큰으로 200, 고객 `/api/v1/chat`은 토큰 없이 허용.
3. **운영 조회 API**: 통합 테스트 — 기간·결과 코드·평가 필터, 페이지, 상세(근거 청크·점수·검색기·단계별 지연·피드백), 통계(결과 코드별 건수, 👍/👎, 저평가 목록).
4. **프론트 골격**: Vite·PrimeVue·Tailwind·Router·Biome, API 클라이언트, 세션.
5. **고객 채팅 화면**: 질문 입력, 답변·출처 카드, 결과 코드별 안내(근거 없음 → 상담원 안내), 👍/👎.
6. **운영자 화면**: 로그인, 문서 목록·업로드·재처리(처리 중이면 자동 새로고침), 질의 로그 목록·필터·상세, 통계·저평가 질의.
7. **CI**: frontend job(`npm ci`, `npm run check`, `npm run build`).
8. **수동 확인**: 실제 모델로 브라우저에서 질문 → 운영자 화면에서 로그·피드백 확인, 스크린샷은 Plan 5 README용으로 보관.

## Self-Review
- 설계서 §5.3(운영 화면 3종), §7(고객 비로그인 + 속도 제한, 운영자 JWT·시드 계정·환경변수 비밀번호) 커버.
- 설계서 §3의 compose 1커맨드 실행은 Plan 5로 넘김(위 결정 사항에 기록).
