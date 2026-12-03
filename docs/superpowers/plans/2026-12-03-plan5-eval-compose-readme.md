# Plan 5 — 검색 평가·전체 compose 실행·README (D9–10) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 리뷰어가 `docker compose up` 한 번으로 결이를 띄워 볼 수 있고, 검색 품질을 실제 측정값(Recall@k·MRR)으로 확인할 수 있으며, README만 읽어도 공고 항목 ↔ 구현·설계 결정·한계를 파악할 수 있게 한다.

**Architecture:** 평가는 `eval` 프로파일에서만 뜨는 `EvalRunner`(웹 서버 없이 실행 후 종료)가 `eval/questions.yaml`을 읽어, 운영 코드와 같은 `Retriever`·`RrfFusion`·가드 기준으로 검색만 수행한다(LLM 호출 없음). 지표 계산은 순수 함수 `EvalMetrics`로 분리해 단위 테스트한다. 실행 환경은 backend·frontend 이미지를 추가하고 frontend(nginx)가 `/api`를 backend로 넘긴다.

**Tech Stack:** Spring Boot 4.1(SnakeYAML), Docker multi-stage(Gradle → JRE 21, Node → nginx), Playwright(스크린샷)

---

## 결정 사항
- **평가 대상은 검색 단계까지**: 생성 답변 품질은 소형 모델(2.4b) 편차가 커서 수치로 내세우지 않는다. 검색 Recall@k·MRR과 근거 가드 판정만 측정한다.
- **비교 3종**: vector 단독 / keyword 단독 / hybrid(RRF). 하이브리드를 고른 근거를 수치로 남긴다.
- **정답 기준**: 질문마다 기대 출처(문서 제목 + 조항/질문 라벨) 1개 이상. 상위 k개 중 하나라도 맞으면 적중(Hit@k = 질문당 정답 1개 기준 Recall@k).
- **범위 밖 질문**: 약관에 없는 질문(4개)은 가드가 `NO_EVIDENCE`로 막아야 정답. 범위 안 질문은 가드를 통과해야 정답.
- **결과 파일**: `eval/results/`(git 제외)에 마크다운으로 저장. README에는 실제 측정값만 옮긴다.
- **compose**: `postgres`, `ollama`, `ollama-pull`(모델 1회 내려받기), `backend`, `frontend`. 프론트는 `http://localhost:8081`. 운영자 비밀번호는 `.env`로만 받는다.
- **샘플 문서 적재**: `scripts/seed-sample-docs.sh`(로그인 → 업로드). 한글 제목은 curl `-F "title=<파일"`로 넘겨 Windows 코드페이지 문제를 피한다.
- **범위 밖(이번 Plan)**: AI 리뷰 워크플로우·시연 PR(Plan 4), 프로파일 수정(hiring-panel 작업).

## 파일 구조
```
backend/src/main/java/io/github/hoonjae95/gyeol/eval/
  EvalProperties.java     평가셋 경로·결과 경로·k
  EvalQuestion.java       질문 record (id, question, expected, outOfScope)
  EvalQuestionLoader.java YAML → 질문 목록 (형식 검증)
  EvalMetrics.java        Hit@k, MRR, 가드 정확도 (순수 함수)
  EvalReportWriter.java   마크다운 결과 작성
  EvalRunner.java         @Profile("eval") ApplicationRunner
backend/src/main/resources/application-eval.yml
backend/src/test/java/.../eval/EvalMetricsTest.java, EvalQuestionLoaderTest.java
eval/questions.yaml, eval/README.md
backend/Dockerfile, frontend/Dockerfile, frontend/nginx.conf, .dockerignore
docker-compose.yml (수정), .env.example (수정)
scripts/seed-sample-docs.sh
docs/adr/0001-pgvector-hybrid-search.md, 0002-step-engine.md, 0003-ai-adapter.md
docs/images/*.png (스크린샷)
README.md (전면 갱신)
```

## Tasks
1. **지표 계산**: `EvalMetricsTest` — 순위 1/3/미적중에서 Hit@k·MRR, 범위 밖 질문 가드 판정 집계.
2. **평가셋 로더**: `EvalQuestionLoaderTest` — 정상 로드, 기대 출처 누락·id 중복 시 예외.
3. **EvalRunner**: 검색기별·하이브리드 순위 계산, 가드 판정, 결과 마크다운 작성, 실행 후 종료.
4. **평가셋 작성**: 범위 안 20문항(약관 12 + FAQ 8, 표현을 원문과 다르게) + 범위 밖 4문항.
5. **실측**: 실모델(bge-m3)로 실행, 결과를 README에 기록. 가드 임계값은 결과를 보고 필요할 때만 조정하고 조정 사유를 남긴다.
6. **컨테이너**: backend/frontend Dockerfile, compose 확장, 시드 스크립트. `docker compose up -d` → 시드 → 브라우저 질문까지 확인.
7. **ADR 3건**: pgvector 하이브리드, Step 엔진, AI 어댑터.
8. **README**: 공고 ↔ 구현 표 상태 갱신, 구조도, 실행 방법, 평가 결과, 스크린샷, 알려진 한계.
9. **검증**: `./gradlew check`, `npm run check && npm run build`, compose 기동 확인.

## Self-Review
- 설계서 §3(eval/, docs/adr/), §4(1커맨드 실행), §10(평가셋 20문항·Recall@k, 실제 측정값만 기재) 커버.
- §9(AI 리뷰 워크플로우)는 Plan 4로 남긴다.
