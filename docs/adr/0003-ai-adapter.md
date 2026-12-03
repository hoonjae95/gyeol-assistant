# ADR 0003 — AI 연동은 포트·어댑터로, 기본은 로컬 Ollama

- 상태: 채택 (2026-11-27), 출력 상한 추가 (2026-12-03)

## 배경
- 리뷰어가 API 키 없이도 저장소를 실행해 볼 수 있어야 한다.
- 실제 서비스에서는 상용 모델로 바꿀 수 있어야 한다.
- 외부 호출은 실패·지연이 일상이다.

## 결정
- 엔진·인덱싱은 `ChatModelPort`, `EmbeddingPort` 인터페이스만 의존한다.
- 구현체는 Ollama(기본), Claude가 있다. 테스트에서는 Fake를 쓴다. 답변 모델 교체는 `AI_CHAT_PROVIDER` 설정만 바꾸면 된다.
- 모든 외부 호출은 `AiInvoker`를 거친다. Timeout, 지수 백오프 Retry(연결·타임아웃·5xx·429만, 그 외 4xx는 재시도 안 함), 호출 로그(대상·소요·결과·시도 횟수)가 한 곳에 모인다.
- 임베딩 응답 차원을 설정값과 비교해, 모델·DB 불일치를 인덱싱 시점에 바로 발견한다.

## 2026-12-03 보강: 출력 길이 상한
- 증상: compose로 띄운 CPU 전용 Ollama가 답변 1건에 2분을 넘겼다. 120초 timeout에 걸려 재시도하면 생성을 처음부터 다시 해 5분까지 늘었다. 프롬프트가 느슨하면 모델이 900토큰 넘게 이어 쓰는 것도 확인했다(약 3.5토큰/초).
- 조치: Ollama 요청에 `num_predict`(`OLLAMA_MAX_TOKENS`, 기본 512)를 넣었다. Claude의 `max-tokens`와 같은 역할이다. compose 환경은 `AI_READ_TIMEOUT=240s`로 두고, nginx `proxy_read_timeout`(300s)을 그보다 길게 맞췄다.
- 남은 한계: CPU 추론 속도는 하드웨어에 달려 있다. 빠른 시연이 필요하면 `AI_CHAT_PROVIDER=claude`를 권장한다.
