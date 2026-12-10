# 결이 — 한결생명 AI 약관 도우미

> 고객이 보험 약관·FAQ에 대해 물으면, 관련 조항을 **벡터 + 키워드 하이브리드 검색**으로 찾아 **근거(출처)와 함께** 답하는 대고객 디지털채널 서비스입니다.
> 근거가 부족하면 지어내지 않고 상담원 연결을 안내합니다.
>
> ※ "한결생명"과 "결이"는 포트폴리오용 **가상** 브랜드입니다. 실존 기업·서비스와 관계없습니다.

![고객 채팅 화면](docs/images/chat.png)

## 한눈에 보기

| 항목 | 내용 |
|---|---|
| 핵심 흐름 | 질문 → 검증(PII 마스킹·인젝션 차단) → 하이브리드 검색 → RRF 병합 → 근거 가드 → 답변 생성 → 관측 로그 |
| 검색 품질 (실측) | 범위 안 26문항 **Recall@3 100%, MRR 0.827** (하이브리드), 범위 밖 질문 **4/4 차단** — [평가 상세](eval/README.md) |
| 스택 | Java 21, Spring Boot 4.1, PostgreSQL 16 + pgvector + pg_trgm, Vue 3 + PrimeVue 4, Ollama / Claude |
| 품질 | 백엔드 테스트 83건(Testcontainers 포함), Spotless·PMD(사내 표준 규칙)·Biome를 CI에서 강제 |
| 실행 | `docker compose up -d --build` 한 번으로 DB·모델·백엔드·프론트 기동 |

## 공고 요구사항 ↔ 구현

| 공고 항목 | 이 프로젝트에서 구현한 부분 | 상태 |
|---|---|---|
| 대고객 디지털채널 서비스 운영 | 고객 채팅 화면 + 운영자 화면(문서 인덱싱 상태, 질의 로그·근거·단계별 지연, 피드백, 보강 대상 질문) | ✅ |
| AI 기술 활용 서비스 개발·고도화 | Step 기반 RAG 엔진, 근거 가드, 출처 표시, 검색 평가(Recall@k·MRR) | ✅ |
| Vector DB, 검색 시스템, AI 연계 | pgvector(HNSW) + pg_trgm 하이브리드 검색(RRF), LLM/임베딩 어댑터(Ollama·Claude 교체), Timeout·Retry | ✅ |
| Java, Spring Boot, Vue.js | Spring Boot 4.1(Java 21) 백엔드, Vue 3 프론트엔드 | ✅ |
| 프로젝트 분석·설계 | [설계서](docs/superpowers/specs/2026-11-27-gyeol-assistant-design.md), [구현 계획](docs/superpowers/plans/), [ADR](docs/adr/) | ✅ |
| 기술 표준화 | [표준 문서 5종](docs/standards/) + 코드 적용 + CI 강제(Spotless·PMD·테스트·Biome) | ✅ |
| AI 코딩 어시스턴트·개발 Agent 도입 | [CLAUDE.md](CLAUDE.md)(저장소 작업 규칙: 표준 준수·테스트 먼저·실제 LLM 대신 Fake 포트) + [설계서](docs/superpowers/specs/2026-11-27-gyeol-assistant-design.md)→[구현 계획](docs/superpowers/plans/)→구현 순서로 AI 어시스턴트와 개발 | ✅ (PR 자동 리뷰 워크플로우는 미구현) |

## 구조

```mermaid
flowchart LR
  U[고객 브라우저] -->|/api/v1/chat| N[nginx<br/>Vue 정적 파일 + /api 프록시]
  A[운영자 브라우저] -->|JWT| N
  N --> V
  subgraph ENGINE[Spring Boot — RagEngine]
    direction LR
    V[Validate<br/>PII 마스킹·인젝션 차단] --> R[Retrieve<br/>Vector + Keyword] --> RR[Rerank<br/>RRF] --> G[Guard<br/>근거 부족 → 상담원 안내] --> GEN[Generate] --> O[Observe<br/>query_log]
  end
  R --> P[(PostgreSQL<br/>pgvector · pg_trgm)]
  O --> P
  GEN --> L[ChatModelPort<br/>Ollama / Claude]
  R --> E[EmbeddingPort<br/>bge-m3]
  W[IndexingWorker<br/>SKIP LOCKED] --> P
```

- **Step 엔진**: 단계 순서는 [`RagEngineConfig`](backend/src/main/java/io/github/hoonjae95/gyeol/rag/engine/RagEngineConfig.java) 한 곳에서 조립합니다. 검색기 추가는 `Retriever` 구현체 등록만으로 끝납니다. → [ADR 0002](docs/adr/0002-step-engine.md)
- **하이브리드 검색**: 점수 척도가 다른 두 검색기를 순위 기반 RRF로 합칩니다. → [ADR 0001](docs/adr/0001-pgvector-hybrid-search.md)
- **AI 어댑터**: 엔진은 포트만 의존합니다. 외부 호출은 `AiInvoker`에서 Timeout·재시도·호출 로그를 한 번에 처리합니다. → [ADR 0003](docs/adr/0003-ai-adapter.md)
- **문서 인덱싱**: 상태 머신(`PENDING → PROCESSING → INDEXED | FAILED`). 워커는 `SELECT ... FOR UPDATE SKIP LOCKED`로 중복 처리 없이 문서를 가져갑니다.
- **보안**: 운영자 API는 JWT(ADMIN). 고객·로그인 API는 IP 기준 요청 제한. 답변은 `v-html` 없이 토큰 단위로 렌더링(XSS 차단). nginx가 `X-Forwarded-For`를 실제 접속 IP로 덮어써 위조를 막습니다.

## 검색 평가

| 방식 | 자연어 Recall@1 | 용어·조항 Recall@1 | 전체 Recall@3 | 전체 MRR |
|---|---|---|---|---|
| keyword | 0% | 100% | 23% | 0.231 |
| vector | 70% | 67% | 96% | 0.815 |
| **hybrid** | 65% | **100%** | **100%** | **0.827** |

- 벡터는 다른 표현의 같은 의미에, 키워드는 약관 용어 일치에 강합니다. 하이브리드를 택한 근거입니다.
- 근거 가드: 범위 밖 질문 4/4 차단, 범위 안 질문 24/26 통과. 2건은 보수적으로 상담원 안내로 빠졌습니다. 오답보다 안내가 낫다고 판단했습니다.
- 실행 방법과 해석은 [eval/README.md](eval/README.md)에 있습니다. 위 수치는 모두 실제 측정값입니다(2026-12-03, bge-m3).

## 운영자 화면

| 질의 로그 상세 (근거·점수·단계별 지연·traceId) | 통계·보강 대상 |
|---|---|
| ![질의 로그 상세](docs/images/admin-query-log.png) | ![통계](docs/images/admin-stats.png) |

문서 관리 화면(업로드·인덱싱 상태·재처리): [스크린샷](docs/images/admin-documents.png)

## 실행

요구 사항: Docker (전체 실행), JDK 21·Node 20 (개발)

```bash
cp .env.example .env            # ADMIN_PASSWORD, JWT_SECRET 설정
docker compose up -d --build    # 처음에는 모델(약 3GB) 내려받기로 수 분 걸림
ADMIN_PASSWORD=<설정한 값> API_BASE=http://localhost:8081 ./scripts/seed-sample-docs.sh   # 샘플 약관·FAQ 적재
```

- 고객 화면: http://localhost:8081
- 운영자 화면: http://localhost:8081/admin (`ADMIN_USERNAME` / `ADMIN_PASSWORD`)
- 답변 모델을 Claude로: `.env`에 `AI_CHAT_PROVIDER=claude`, `ANTHROPIC_API_KEY=...` (임베딩은 계속 로컬 bge-m3)

개발 모드:
```bash
docker compose up -d postgres ollama
cd backend && ./gradlew bootRun                  # :8080
cd frontend && npm ci && npm run dev             # :5173, /api는 8080으로 프록시
cd backend && ./gradlew check                    # 포맷·PMD·테스트
```

## 기술 표준 (문서 → 코드 → CI)

| 표준 | 문서 | 코드 |
|---|---|---|
| 공통 응답 `ApiResponse<T>` | [api-response.md](docs/standards/api-response.md) | [`ApiResponse`](backend/src/main/java/io/github/hoonjae95/gyeol/common/api/ApiResponse.java) |
| 에러 코드·전역 예외 처리 | [error-handling.md](docs/standards/error-handling.md) | [`GlobalExceptionHandler`](backend/src/main/java/io/github/hoonjae95/gyeol/common/error/GlobalExceptionHandler.java) |
| traceId·로깅 | [logging.md](docs/standards/logging.md) | [`TraceIdFilter`](backend/src/main/java/io/github/hoonjae95/gyeol/common/logging/TraceIdFilter.java) |
| 코드 컨벤션 | [code-convention.md](docs/standards/code-convention.md) | Spotless·PMD → [CI](.github/workflows/ci.yml) |
| Git·PR | [git-convention.md](docs/standards/git-convention.md) | [PR 템플릿](.github/pull_request_template.md) |

## 알려진 한계

- **응답 속도**: 기본 답변 모델(exaone3.5 2.4b)은 CPU에서 돕니다. 답변 1건에 30초~2분 이상 걸립니다(이 저장소 개발 PC 실측 18~150초, 부하에 따라 다름). 출력 상한(`OLLAMA_MAX_TOKENS`)으로 최악의 경우만 묶었습니다. 빠른 시연에는 Claude 어댑터를 권장합니다.
- **소형 모델의 문장 품질**: 근거는 맞게 찾아도 인용 번호를 다른 출처에 붙이거나 문구를 사소하게 틀릴 때가 있습니다. 예: FAQ 내용을 약관 번호 [1]로 인용. 그래서 출처 카드(원문 발췌)를 답변과 함께 보여 줍니다.
- **스트리밍 미지원**: 답변을 한 번에 받습니다. 긴 대기 시간을 줄이려면 SSE 스트리밍이 다음 과제입니다.
- **평가셋 규모**: 가상 문서 2건, 30문항입니다. 문서가 늘면 평가셋도 함께 늘려야 수치가 의미 있습니다.
- **단일 인스턴스 가정**: 요청 제한 카운터는 메모리에 있습니다. 여러 대로 늘리면 Redis 등 공유 저장소가 필요합니다.

## 만든 사람
이재훈 — 백엔드 개발자(Java/Spring Boot), 5년 8개월.
은행 고객센터 AI 음성봇 백엔드(PL)와 통신사 실시간 STT 관리 시스템(Vue/Spring)을 개발·운영했습니다.
이 프로젝트는 그 경험을 **디지털채널 + RAG**로 옮겨, LLM 연동 설계를 처음부터 직접 해 본 결과물입니다.
