# 예외 처리와 에러 코드

## 규칙
1. **예상 가능한 업무 오류**는 `BusinessException(ErrorCode, message)`을 던진다. `message`는 사용자에게 노출된다.
2. **에러 코드**는 도메인별 Enum이 `ErrorCode` 인터페이스(`status()`, `code()`, `defaultMessage()`)를 구현한다.
   - 접두사: `C` 공통, `D` 문서(인덱싱), `R` RAG(질의), `A` 인증. 숫자 3자리. 한 번 배포한 코드는 의미를 바꾸지 않는다.
3. **예외 → 응답 변환은 `GlobalExceptionHandler` 한 곳**에서만 한다. 컨트롤러·서비스에 `try/catch`로 응답을 만들지 않는다.
4. **예상치 못한 예외**는 `C999`로 응답하고 내부 메시지는 숨긴다. 원인은 ERROR 로그(스택 포함)에만 남긴다.
5. 외부 시스템(LLM 등) 오류는 어댑터에서 도메인 에러 코드로 바꿔 던진다. 외부 응답 원문을 사용자에게 전달하지 않는다.

## 공통 에러 코드

| 코드 | HTTP | 언제 |
|---|---|---|
| C001 | 400 | 입력 검증 실패(`@Valid`), 본문 파싱 실패 |
| C002 | 404 | 대상 없음, 존재하지 않는 경로 |
| C003 | 405 | 지원하지 않는 HTTP 메서드 |
| C004 | 429 | 요청 속도 제한 초과 |
| C999 | 500 | 예상치 못한 오류 |

| 예외 | 로그 레벨 | 이유 |
|---|---|---|
| `BusinessException`, 검증 실패 | WARN | 사용자 입력·업무 상태에서 생기는 정상 범위 오류 |
| 그 외 `Exception` | ERROR + 스택 | 코드·인프라 결함. 알람 대상 |

## 코드 위치
- [`ErrorCode`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/error/ErrorCode.java), [`CommonErrorCode`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/error/CommonErrorCode.java)
- [`BusinessException`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/error/BusinessException.java)
- [`GlobalExceptionHandler`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/error/GlobalExceptionHandler.java)
- 테스트: [`GlobalExceptionHandlerTest`](../../backend/src/test/java/io/github/hoonjae95/gyeol/common/error/GlobalExceptionHandlerTest.java) — 내부 메시지 미노출까지 검증

## 예시
```java
public enum DocumentErrorCode implements ErrorCode {
	DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "D001", "문서를 찾을 수 없습니다."),
	INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "D002", "현재 상태에서는 처리할 수 없습니다.");
	// 생성자·접근자 생략
}

throw new BusinessException(DocumentErrorCode.DOCUMENT_NOT_FOUND);
```
