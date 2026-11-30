# Plan 2 — 문서 인덱싱·하이브리드 검색·RAG 엔진 (D3–5) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 운영자가 올린 약관·FAQ를 청크·임베딩해 저장하고, 고객 질문에 하이브리드 검색 + 근거 기반 답변(출처 포함)을 돌려주는 API를 완성한다.

**Architecture:** `document` 패키지는 업로드(텍스트 추출 즉시) → `PENDING` 저장 → 스케줄 워커가 `SKIP LOCKED`로 선점해 청크·임베딩 → `INDEXED/FAILED`. `rag` 패키지는 `RagEngine`이 `RagStep` 목록을 순서대로 실행(Template Method + 조기 종료). 검색기·AI 제공자·텍스트 추출기는 인터페이스 구현체 등록으로 확장한다.

**Tech Stack:** Spring Boot 4.1(JPA, JdbcClient, RestClient, Spring Framework 7 `RetryTemplate`), PostgreSQL 16 pgvector(HNSW)·pg_trgm, Apache PDFBox 3, Ollama(`bge-m3` 1024차원 임베딩, `exaone3.5:2.4b` 생성), Testcontainers 2

---

## 결정 사항
- 임베딩 모델 `bge-m3`(다국어·한국어 성능, 1024차원), 생성 모델 `exaone3.5:2.4b`(한국어 특화 소형). 둘 다 설정값.
- 청크 저장·검색은 `JdbcClient` 네이티브 SQL(pgvector 연산자 `<=>`, pg_trgm `word_similarity`). 업무 엔티티(문서·질의 로그·피드백)는 JPA.
- 생성 제공자 선택은 `gyeol.ai.chat.provider`(ollama|claude)와 `@ConditionalOnProperty` — 분기 코드 없음. 임베딩은 Ollama 고정(차원 일관성).
- 테스트는 실제 LLM을 부르지 않는다: `FakeEmbeddingPort`(문자 해시 기반 결정적 벡터), `FakeChatModelPort`.

## 파일 구조
```
db/migration/V2__document_and_query.sql      document, document_chunk, query_log, query_source, feedback
document/
  DocumentStatus.java          상태 + 허용 전이 (State Machine)
  Document.java                JPA 엔티티 (raw_text 보관, 전이 메서드)
  DocumentRepository.java
  DocumentErrorCode.java       D001~D004
  DocumentService.java         업로드·목록·재처리
  DocumentController.java      /api/v1/admin/documents
  dto/DocumentResponse.java
  extract/TextExtractor.java, TextExtractorRegistry.java, PlainTextExtractor.java, PdfTextExtractor.java
  chunk/Chunker.java, ChunkingProperties.java, Chunk.java
  index/ChunkRepository.java   JdbcClient: 저장·벡터검색·키워드검색
  index/IndexingWorker.java    @Scheduled 폴링 + SKIP LOCKED 선점
  index/IndexingService.java   한 문서 처리(청크→임베딩→저장→전이)
rag/
  ai/EmbeddingPort.java, ChatModelPort.java, AiProperties.java, AiException.java
  ai/ollama/OllamaEmbeddingAdapter.java, OllamaChatAdapter.java
  ai/claude/ClaudeChatAdapter.java
  ai/AiRetry.java              RetryTemplate 공통 정책
  retrieve/Retriever.java, RetrievedChunk.java, VectorRetriever.java, KeywordRetriever.java, RrfFusion.java
  engine/RagStep.java, RagContext.java, RagEngine.java, RagProperties.java, RagResultCode.java, RagAnswer.java
  engine/step/ValidateStep, RetrieveStep, RerankStep, GuardStep, GenerateStep, ObserveStep
  guard/PiiMasker.java, InjectionDetector.java
  prompt/PromptBuilder.java
  log/QueryLog.java, QuerySource.java, QueryLogRepository.java, Feedback.java, FeedbackRepository.java
  ChatController.java          POST /api/v1/chat, POST /api/v1/chat/{queryId}/feedback
  RagErrorCode.java            R001~R003
sample-docs/                   가상 한결생명 약관·FAQ (직접 작성)
```

## Tasks (각 Task: 실패 테스트 → 구현 → 통과 → check)
1. **의존성·마이그레이션**: PDFBox, Testcontainers(postgresql), `V2` 스키마(HNSW·gin_trgm 인덱스). `AbstractIntegrationTest`(pgvector 컨테이너 공유). 테스트: Flyway 적용 후 테이블 존재.
2. **DocumentStatus 상태 전이**: PENDING→PROCESSING, PROCESSING→INDEXED|FAILED, FAILED→PENDING, INDEXED→PENDING(재인덱싱). 그 외 `BusinessException(D002)`. 단위 테스트 전 전이 표.
3. **텍스트 추출 Registry**: 확장자별 등록, 미지원 확장자 D003, 빈 텍스트 D004. 단위 테스트(txt/md, pdf는 테스트 리소스로 생성).
4. **Chunker**: 조항(`제N조`)·마크다운 헤딩 경계로 섹션 분할 → 섹션이 `maxChars` 초과 시 `overlapChars` 겹침 윈도우. 각 청크에 `sectionLabel`. 단위 테스트(조항 분할, 긴 섹션 분할·겹침, 라벨).
5. **AI 포트·어댑터**: `EmbeddingPort.embed(List<String>)`, `ChatModelPort.generate(system, user)`. Ollama 어댑터(`/api/embed`, `/api/chat`), Claude 어댑터(Messages API). RetryTemplate(지수 백오프) + RestClient timeout. MockRestServiceServer로 요청 형식·재시도·실패→`AiException` 테스트.
6. **ChunkRepository + IndexingService/Worker**: 통합 테스트(Testcontainers + FakeEmbedding): 업로드 → 워커 1회 실행 → INDEXED, 청크 수 일치. 임베딩 실패 → FAILED + 사유. 동시 선점 2개 워커가 같은 문서를 잡지 않음.
7. **DocumentController**: multipart 업로드(크기·확장자 검증), 목록, 재처리. WebMvc 테스트.
8. **검색기 + RRF**: Vector(`<=>` 코사인), Keyword(`word_similarity` ≥ 임계값). RRF 단위 테스트(순위 합산, 중복 병합). 통합 테스트: "보험금 청구" 질문이 청구 조항을 상위로.
9. **가드**: `PiiMasker`(주민번호·휴대폰·카드번호), `InjectionDetector`(설정 패턴 목록). 단위 테스트.
10. **RagEngine + Steps**: 조기 종료, 결과 코드(ANSWERED, NO_EVIDENCE, BLOCKED_INPUT, AI_ERROR), 단계별 지연시간 기록. 단위 테스트(Fake 포트·Fake 검색기).
11. **질의 로그·피드백·ChatController**: ObserveStep이 query_log/query_source 저장. 피드백 API. 통합 테스트(질문 → 응답 → 로그 1건 → 피드백).
12. **샘플 문서 + 실 모델 스모크**: `sample-docs/` 가상 약관·FAQ, docker compose 기동 상태에서 업로드→질문 수동 확인. CI `setup-java@v5`.

## Self-Review
- 설계서 §5.1(상태·SKIP LOCKED·비동기), §5.2(Step 6종·정책 외부화·Registry), §6(테이블 5종), §10(단위·통합) 커버. §5.3 운영 조회·§7 인증은 Plan 3.
