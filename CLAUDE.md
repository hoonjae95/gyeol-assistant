# CLAUDE.md — 결이(gyeol-assistant) 저장소 작업 규칙

AI 코딩 어시스턴트(Claude Code)가 이 저장소에서 작업할 때 따르는 규칙이다. 사람 개발자에게도 같은 규칙이 적용된다.

## 프로젝트
- 가상 보험사 "한결생명"의 대고객 AI 약관 도우미 "결이". 약관·FAQ를 검색(벡터+키워드)해 근거와 함께 답한다.
- 실존 회사·서비스의 이름·로고·디자인을 쓰지 않는다.
- 설계서: `docs/superpowers/specs/2026-11-27-gyeol-assistant-design.md`

## 명령
```bash
docker compose up -d postgres ollama     # 로컬 의존 서비스
cd backend && ./gradlew check            # 포맷 검사 + PMD + 테스트 (커밋 전 필수)
cd backend && ./gradlew spotlessApply    # 포맷 자동 적용
cd backend && ./gradlew bootRun          # 백엔드 실행 (:8080)
cd frontend && npm ci && npm run dev    # 프론트 개발 서버 (:5173, /api는 :8080으로 프록시)
cd frontend && npm run check            # Biome 포맷·린트 (커밋 전 필수)
```

## 반드시 지킬 표준 (`docs/standards/`)
- 응답: `ApiResponse<T>` — [api-response.md](docs/standards/api-response.md)
- 예외: `BusinessException` + 도메인 `ErrorCode` Enum, 변환은 `GlobalExceptionHandler`만 — [error-handling.md](docs/standards/error-handling.md)
- 로깅: traceId MDC, 고객 질문 원문 로그 금지 — [logging.md](docs/standards/logging.md)
- 구조·네이밍·설계 규칙 — [code-convention.md](docs/standards/code-convention.md)
- 커밋·PR — [git-convention.md](docs/standards/git-convention.md)

## 작업 방식
- 기능 추가는 테스트 먼저(실패 확인 → 구현 → 통과).
- 테스트는 실제 LLM을 호출하지 않는다. AI 포트(`ChatModelPort`, `EmbeddingPort`)의 Fake 구현체를 쓴다.
- 케이스가 늘어나는 곳(검색기, AI 제공자, 파이프라인 Step)은 구현체를 추가해 등록한다. 기존 분기에 조건을 덧붙이지 않는다.
- README의 수치(Recall@k 등)는 `eval/` 실행으로 실제 측정한 값만 적는다.
