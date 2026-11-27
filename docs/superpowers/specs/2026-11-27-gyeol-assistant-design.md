# 결이(Gyeol) — 한결생명 AI 약관 도우미 설계서

- 작성일: 2026-11-27
- 목적: 삼성생명 경력사원 「디지털플랫폼 개발 및 운영」 지원용 포트폴리오
- 마감: 약 10일 (2026-12-07 전후)
- 원칙: 기능을 넓히지 않고 **핵심 흐름 하나(약관·FAQ RAG 상담)** 를 완성도 높게 끝낸다.
- 브랜드: "한결생명", 서비스명 "결이"는 **가상**이다. 실존 보험사·모니모의 이름·로고·디자인은 쓰지 않는다.

---

## 1. 타겟 공고 ↔ 설계 대응

| 공고 항목 | 이 프로젝트에서 대응하는 부분 |
|---|---|
| 대고객 디지털채널 서비스 운영 | 고객 채팅 화면 + 운영자 화면(인덱싱 상태, 질의 로그, 피드백, 저평가 질의) |
| AI 기술 활용 서비스 개발·고도화 | RAG 엔진(검색 → 근거 기반 생성 → 출처 표시 → 근거 부족 시 상담원 연결 안내) |
| 프로젝트 분석·설계 및 개발 PL | 이 설계서, ADR, 표준 문서, 일정 계획 |
| AI 코딩 어시스턴트·개발 Agent 도입 | PR 자동 리뷰·테스트 보강 제안 GitHub Actions, 저장소 `CLAUDE.md`·`.claude/commands` |
| Java, Spring Boot, Vue.js | Spring Boot 4.1(Java 21) + Vue 3 |
| 서비스 분석·설계, 시스템 연계 | LLM/임베딩 Adapter(Ollama·Claude·OpenAI 교체), Retry·Timeout |
| Vector DB, 검색 시스템, AI 연계 | PostgreSQL pgvector + pg_trgm 하이브리드 검색(RRF), Recall@k 평가 |
| 아키텍처 설계·기술 표준화·리딩 | Step 기반 엔진 구조, `docs/standards/` 표준 문서와 CI 강제 |

## 2. 결과물

1. 공개 저장소 `github.com/hoonjae95/gyeol-assistant` (로컬: `D:\IdeaProjects\ETC\gyeol-assistant`)
2. 삼성생명용 프로파일 PPT/PDF (hiring-panel 워크스페이스에서 별도 작업, §11)

## 3. 저장소 구조

```
gyeol-assistant/
├── backend/            Spring Boot 4.1, Java 21, Gradle
├── frontend/           Vue 3, Vite, PrimeVue 4, Tailwind
├── docs/
│   ├── standards/      공통 응답, 예외, 로깅, 컨벤션, 커밋·PR 규칙
│   ├── adr/            주요 결정 기록 (pgvector 선택, Step 엔진, AI Adapter)
│   └── superpowers/    설계서·구현 계획
├── eval/               평가셋(질문 → 기대 출처) + 결과
├── sample-docs/        가상 한결생명 약관·FAQ (직접 작성한 가상 문서)
├── .github/workflows/  ci.yml, ai-review.yml
├── .claude/commands/   저장소 전용 Claude Code 명령 예시
├── CLAUDE.md
├── docker-compose.yml
└── README.md
```

## 4. 기술 스택

| 영역 | 선택 | 이유 |
|---|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Web, Spring Data JPA, Flyway, Gradle | 지원자 주력 스택, 공고 지원자격 |
| DB / Vector | PostgreSQL 16 + pgvector + pg_trgm | DB 하나로 벡터·키워드·업무 데이터 처리, docker 한 대로 재현 |
| AI | `ChatModelPort`, `EmbeddingPort` 인터페이스 + 구현체 Ollama(기본) / Claude / OpenAI / Fake | 리뷰어가 API 키 없이 실행 가능, 설정만으로 상용 API 전환 |
| Frontend | Vue 3 (Composition API), Vite, PrimeVue 4, Tailwind, Vue Router | 공고 지원자격, 지원자 실무(SKT STTAdmin) 스택 |
| 품질 | Spotless(Eclipse formatter), PMD, JUnit 5, Testcontainers, Biome | 사내 표준과 동일 규칙 |
| 실행 | `docker compose up` (postgres, ollama, backend, frontend) | 1커맨드 재현 |

## 5. 핵심 흐름

### 5.1 문서 인덱싱 (운영자)
1. 운영자가 문서(md / txt / pdf)를 업로드한다.
2. 문서 상태는 State Machine으로 관리한다: `PENDING → PROCESSING → INDEXED | FAILED`, `FAILED → PENDING`(재처리).
   허용되지 않은 전이는 예외로 막는다.
3. 처리: 텍스트 추출 → 조항/문단 단위 청크 분할(길이·겹침은 설정값) → 임베딩 → `document_chunk` 저장.
4. 중복 처리 방지: 처리 대상 선점은 `SELECT ... FOR UPDATE SKIP LOCKED`.
5. 처리는 비동기 워커(스케줄러 폴링)로 하고, 업로드 API는 즉시 `PENDING`으로 반환한다.

### 5.2 고객 질의 (RAG 엔진)
`RagEngine`이 Step 목록을 순서대로 실행한다. 이전 Step에서 응답이 확정되면 조기 종료한다.

| Step | 책임 |
|---|---|
| `ValidateStep` | 길이 제한, 빈 질문 차단, 주민번호·전화번호·카드번호 패턴 마스킹, 프롬프트 인젝션 의심 패턴 차단 |
| `RetrieveStep` | `RetrieverRegistry`에 등록된 `VectorRetriever`, `KeywordRetriever`(pg_trgm) 실행 |
| `RerankStep` | RRF(Reciprocal Rank Fusion)로 결과 병합, 상위 k개 선택 |
| `GuardStep` | 최고 점수가 임계값 미만이면 "근거 부족 → 상담원 연결 안내" 응답으로 조기 종료 (LLM 호출 안 함) |
| `GenerateStep` | 근거 청크로 프롬프트 구성 → `ChatModelPort` 호출 (Timeout, 지수 백오프 Retry) |
| `ObserveStep` | `query_log` 적재: traceId, 지연시간(단계별), 검색 점수, 사용 모델, 결과 코드 |

- 응답: 답변 텍스트 + 출처 목록(문서명, 조항/청크 위치, 발췌문) + `queryId`(피드백용).
- 정책 값(top-k, 임계값, RRF k, 모델명, timeout, retry 횟수)은 모두 `application.yml`.
- 신규 검색기 추가 = `Retriever` 구현체 등록만으로 가능해야 한다(if/else 수정 없음).

### 5.3 운영 (운영자)
- 문서 목록·상태·청크 수, 실패 사유, 재처리 버튼
- 질의 로그 목록(필터: 기간, 결과 코드, 피드백), 상세(검색된 청크·점수·단계별 지연)
- 피드백 집계와 👎 받은 질의 목록 → 문서 보강 대상 파악

## 6. 데이터 모델 (Flyway)

| 테이블 | 주요 컬럼 |
|---|---|
| `document` | id, title, doc_type(TERMS/FAQ), status, failure_reason, chunk_count, version, created_at, updated_at |
| `document_chunk` | id, document_id, seq, section_label, content, embedding `vector(n)`, created_at |
| `query_log` | id, trace_id, question_masked, answer, result_code, top_score, model, latency_ms(총/단계 JSON), created_at |
| `query_source` | query_log_id, chunk_id, rank, score, retriever |
| `feedback` | id, query_log_id, rating(UP/DOWN), comment, created_at |

- 임베딩 차원은 설정값과 맞춘다(모델 교체 시 재인덱싱 필요함을 ADR에 기록).
- 인덱스: `embedding` HNSW, `content` gin_trgm_ops.

## 7. 인증

- 고객 화면: 비로그인(데모). 요청 속도 제한(IP 기준, 설정값)만 둔다.
- 운영자 화면: Spring Security + JWT 로그인. 계정은 시드 데이터 1개(비밀번호는 환경변수).

## 8. 기술 표준 (`docs/standards/`, 코드에 실제 적용)

| 문서 | 내용 | 적용 위치 |
|---|---|---|
| `api-response.md` | `ApiResponse<T>{success, code, message, data, traceId}` | 모든 컨트롤러 |
| `error-handling.md` | `ErrorCode` Enum(도메인별 접두사), `BusinessException`, `@RestControllerAdvice` | `common/error` |
| `logging.md` | MDC traceId 필터, 로그 레벨 기준, 개인정보 마스킹, 외부 호출 로그 형식 | `common/logging` |
| `code-convention.md` | 패키지 구조(도메인별), 네이밍, Spotless·PMD·Biome 규칙 | CI |
| `git-convention.md` | 브랜치, 커밋 메시지, PR 템플릿 | `.github/` |

## 9. 개발 Agent 자동화

- `.github/workflows/ci.yml`: spotlessCheck, PMD, 백엔드 테스트(Fake AI + Testcontainers), Biome, 프론트 빌드
- `.github/workflows/ai-review.yml`: PR opened/synchronize 시 Claude Code Action 실행
  1. `docs/standards/` 기준 리뷰 코멘트
  2. 변경된 프로덕션 클래스 중 테스트가 없는 것에 대해 테스트 보강 코드 제안(코멘트)
  - `ANTHROPIC_API_KEY`는 GitHub Secret. 키가 없으면 job이 건너뛰도록 처리.
- 시연용 PR 1~2건을 실제로 만들고 결과 화면을 README에 첨부한다.
- `CLAUDE.md`(저장소 작업 규칙), `.claude/commands/`(예: 새 Retriever 추가, 표준 점검) 예시 포함.

## 10. 테스트·평가

- 단위: 각 Step(Fake AI), 상태 전이, RRF, 마스킹
- 통합: Testcontainers pgvector로 인덱싱 → 검색
- 웹: 주요 API MockMvc
- 평가: `eval/questions.yaml`(질문 20개 → 기대 출처 문서/조항) → Recall@k 계산 명령 제공. README에는 **실제 측정값만** 기재.

## 11. 삼성생명용 프로파일 (결과물 ②)

- 작업 위치: `D:\IdeaProjects\ETC\hiring-panel`
- 공고 저장: `jd/samsunglife_digital-platform.md`
- `final/`은 수정하지 않는다. 사본 `inputs/2026_이재훈_프로파일_삼성생명.pptx`(+pdf) 생성.
- 원본 디자인 유지 + 최소 보완. **전→후 수정 목록을 먼저 제시**하고 승인 후 적용.
- 예상 수정: 5장에 "결이" 블록(완성 후 실제 구현 내용만), 1장 SKILLS에 pgvector·RAG·Claude Code, 금융권 대고객 채널 경험 표현 정리.
- 프로젝트 완성 후 반영(구현 안 된 기능을 적지 않기 위함). 필요 시 `/hiring-panel`로 판정 확인.

## 12. 범위 밖 (YAGNI)

- 고객 로그인·개인화, 실제 보험 상품 데이터, 다국어, 스트리밍 응답, 멀티턴 대화 메모리, 클라우드 라이브 배포

## 13. 일정

| 일차 | 작업 |
|---|---|
| D1–2 | 저장소 골격, docker-compose, 표준 문서, 공통 응답/예외/로깅, CI |
| D3–5 | 문서 인덱싱(State Machine, 워커), 하이브리드 검색, RAG 엔진 |
| D6–7 | Vue 고객 채팅 화면, 운영자 화면 |
| D8 | AI 리뷰 워크플로우, 시연 PR |
| D9 | 평가셋·Recall@k, README(매핑 표, 스크린샷) |
| D10 | 정리, 프로파일 수정 목록 → 반영 |
