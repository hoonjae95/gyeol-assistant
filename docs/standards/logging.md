# 로깅 규칙

## 규칙
1. **모든 로그에 traceId**가 붙는다. `TraceIdFilter`가 요청 시작 시 MDC(`traceId`)에 넣고 종료 시 지운다.
   - 채널이 `X-Trace-Id` 헤더를 보내면 형식(`[A-Za-z0-9-]{8,64}`)이 맞을 때만 이어받는다. 개행 등이 섞인 값은 버리고 새로 만든다(로그 위조 방지).
2. **형식**: `시각 레벨 [traceId] [스레드] 로거 - 메시지`. 패턴은 `logback-spring.xml` 한 곳에서 관리한다.
3. **레벨 기준**

   | 레벨 | 쓰는 경우 |
   |---|---|
   | ERROR | 사람이 봐야 하는 결함(예상치 못한 예외, 외부 시스템 재시도 소진) |
   | WARN | 업무 오류, 입력 오류, 재시도 발생 |
   | INFO | 요청 단위 요약(질의 결과 코드·지연시간), 상태 전이(문서 인덱싱 완료/실패) |
   | DEBUG | 개발용 상세. 운영 기본값은 INFO(`APP_LOG_LEVEL`로 조정) |

4. **개인정보**: 고객 질문 원문은 로그에 남기지 않는다. 마스킹된 질문만 남긴다(주민번호·전화번호·카드번호 패턴).
5. **파라미터 바인딩**: 문자열 연결 대신 `{}` 플레이스홀더를 쓴다. 인자에 메서드 호출이 필요하면 지역 변수로 먼저 꺼낸다(PMD `GuardLogStatement`).
6. **외부 호출**: `대상 / 소요시간 ms / 결과 / 재시도 횟수`를 한 줄로 남긴다.

## 이유
- 대고객 채널 장애 대응의 첫 단계는 "이 고객의 이 요청"을 찾는 것이다. traceId가 응답 본문·헤더·로그·질의 로그 테이블에 모두 같은 값으로 남는다.
- 금융권 개인정보 처리 기준상 질문 원문이 로그 파일로 퍼지면 파기·접근 통제가 어렵다.

## 코드 위치
- [`TraceIdFilter`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/logging/TraceIdFilter.java), [`TraceContext`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/logging/TraceContext.java)
- [`logback-spring.xml`](../../backend/src/main/resources/logback-spring.xml)
- 테스트: [`TraceIdFilterTest`](../../backend/src/test/java/io/github/hoonjae95/gyeol/common/logging/TraceIdFilterTest.java)

## 예시
```
2026-11-27 14:03:11.204 WARN  [3f2a9c0e8b7d4e51a6c2b0f9d8e7a6b5] [http-nio-8080-exec-3] i.g.h.g.c.e.GlobalExceptionHandler - business error code=D001 message=문서를 찾을 수 없습니다.
```
