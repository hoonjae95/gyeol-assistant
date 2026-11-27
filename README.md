# 결이 — 한결생명 AI 약관 도우미

> 고객이 보험 약관·FAQ에 대해 물으면, 관련 조항을 **벡터 + 키워드 하이브리드 검색**으로 찾아 **근거(출처)와 함께** 답하는 대고객 디지털채널 서비스입니다.
> 근거가 부족하면 지어내지 않고 상담원 연결을 안내합니다.
>
> ※ "한결생명"과 "결이"는 포트폴리오용 **가상** 브랜드입니다. 실존 기업·서비스와 관계없습니다.

🚧 개발 중 (2026-11-27 시작). 아래 표의 "상태" 열은 실제 진행 상황입니다.

## 공고 요구사항 ↔ 구현

| 공고 항목 | 이 프로젝트에서 구현한 부분 | 상태 |
|---|---|---|
| 대고객 디지털채널 서비스 운영 | 고객 채팅 화면 + 운영자 화면(인덱싱 상태, 질의 로그, 피드백) | 예정 |
| AI 기술 활용 서비스 개발·고도화 | Step 기반 RAG 엔진: 검증 → 검색 → 재순위 → 근거 가드 → 생성 → 관측 | 예정 |
| 프로젝트 분석·설계 | [설계서](docs/superpowers/specs/2026-11-27-gyeol-assistant-design.md), [구현 계획](docs/superpowers/plans/) | ✅ |
| AI 코딩 어시스턴트·개발 Agent 도입 | [CLAUDE.md](CLAUDE.md), PR 자동 리뷰·테스트 보강 제안 워크플로우 | 일부 ✅ |
| Java, Spring Boot, Vue.js | Spring Boot 4.1(Java 21) 백엔드, Vue 3 프론트엔드 | 백엔드 골격 ✅ |
| Vector DB, 검색 시스템, AI 연계 | PostgreSQL pgvector + pg_trgm 하이브리드 검색(RRF), LLM/임베딩 어댑터(Ollama·Claude·OpenAI) | 예정 |
| 기술 표준화 | [표준 문서 5종](docs/standards/) + 코드 적용 + CI 강제(Spotless·PMD·테스트) | ✅ |

## 기술 표준 (문서 → 코드 → CI)

| 표준 | 문서 | 코드 |
|---|---|---|
| 공통 응답 `ApiResponse<T>` | [api-response.md](docs/standards/api-response.md) | [`ApiResponse`](backend/src/main/java/io/github/hoonjae95/gyeol/common/api/ApiResponse.java) |
| 에러 코드·전역 예외 처리 | [error-handling.md](docs/standards/error-handling.md) | [`GlobalExceptionHandler`](backend/src/main/java/io/github/hoonjae95/gyeol/common/error/GlobalExceptionHandler.java) |
| traceId·로깅 | [logging.md](docs/standards/logging.md) | [`TraceIdFilter`](backend/src/main/java/io/github/hoonjae95/gyeol/common/logging/TraceIdFilter.java) |
| 코드 컨벤션 | [code-convention.md](docs/standards/code-convention.md) | Spotless·PMD → [CI](.github/workflows/ci.yml) |
| Git·PR | [git-convention.md](docs/standards/git-convention.md) | [PR 템플릿](.github/pull_request_template.md) |

## 실행

```bash
cp .env.example .env
docker compose up -d postgres ollama
cd backend && ./gradlew bootRun
curl localhost:8080/actuator/health
```

요구 사항: JDK 21, Docker

## 만든 사람
이재훈 — 백엔드 개발자(Java/Spring Boot), 5년 8개월.
은행 고객센터 AI 음성봇 백엔드(PL)와 통신사 실시간 STT 관리 시스템(Vue/Spring)을 개발·운영했습니다.
이 프로젝트는 그 경험을 **디지털채널 + RAG**로 옮겨, LLM 연동 설계를 처음부터 직접 해 본 결과물입니다.
