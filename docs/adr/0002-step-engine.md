# ADR 0002 — Step 기반 RAG 엔진 (Template Method + Registry)

- 상태: 채택 (2026-11-27)

## 배경
질의 처리는 검증 → 검색 → 병합 → 근거 확인 → 생성 → 기록 순서다. 한 서비스 메서드에 if/else로 넣으면 정책이 바뀔 때마다 그 메서드가 길어진다. 예: 마스킹 규칙 추가, 검색기 추가, 근거 기준 변경.

## 결정
- `RagEngine`은 `RagStep` 목록을 순서대로 실행하는 얇은 실행기다. 어떤 Step이 응답을 확정하면(`context.complete`) 남은 Step을 건너뛴다. 단, `ObserveStep`은 항상 실행되어 로그를 남긴다.
- 순서는 `RagEngineConfig` 한 곳에서만 조립한다.
- Step: `ValidateStep`(길이·PII 마스킹·프롬프트 인젝션 차단) → `RetrieveStep`(등록된 모든 `Retriever`) → `RerankStep`(RRF) → `GuardStep`(근거 부족 시 LLM 없이 상담원 안내) → `GenerateStep` → `ObserveStep`(traceId, 단계별 지연, 점수, 결과 코드).
- 정책 값(top-k, 임계값, 안내 문구, 인젝션 패턴)은 `application.yml`로 뺀다.

## 결과
- 검색 평가(`eval` 프로파일)가 운영과 **같은** `Retriever`·`RrfFusion`·`GuardStep` 판정을 재사용한다. 평가 수치가 운영 동작과 어긋나지 않는다.
- 근거 가드가 LLM 앞에 있어 "그럴듯한 오답"보다 "상담원 안내"를 택한다. 범위 밖 질문 4/4를 차단했다. 대신 범위 안 질문 2/26(자연어 2건)이 보수적으로 막혔다.
- 단점: 단계 간 데이터가 `RagContext` 하나에 모여 있어, Step 수가 많아지면 컨텍스트 필드가 늘어난다.
