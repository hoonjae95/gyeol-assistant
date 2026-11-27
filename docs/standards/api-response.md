# 공통 응답 포맷

## 규칙
모든 REST API는 HTTP 상태 코드와 함께 아래 본문을 반환한다.

```json
{
  "success": true,
  "code": "OK",
  "message": null,
  "data": { "...": "..." },
  "traceId": "3f2a9c0e8b7d4e51a6c2b0f9d8e7a6b5"
}
```

| 필드 | 규칙 |
|---|---|
| `success` | 처리 성공 여부. 클라이언트 분기는 이 값과 HTTP 상태로 한다. |
| `code` | 성공 시 `OK`, 실패 시 에러 코드(`C001` 등, [error-handling.md](error-handling.md)) |
| `message` | 실패 시 **사용자에게 그대로 보여줄 수 있는** 문장. 내부 예외 메시지·SQL·스택은 넣지 않는다. |
| `data` | 성공 시 본문. 실패 시 `null` |
| `traceId` | 요청 추적 ID. 고객 문의 → 운영자가 이 값으로 로그를 찾는다. 응답 헤더 `X-Trace-Id`와 같다. |

## 이유
- 채널(웹·앱)이 여러 개여도 오류 처리 코드를 하나로 유지할 수 있다.
- 대고객 서비스에서 "오류가 났다"는 문의를 받으면 traceId 하나로 서버 로그·질의 로그를 바로 찾는다.

## 코드 위치
- [`ApiResponse`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/api/ApiResponse.java) — `ApiResponse.ok(data)`, `ApiResponse.error(errorCode, message)`
- 실패 응답은 컨트롤러에서 직접 만들지 않고 예외를 던진다 → [`GlobalExceptionHandler`](../../backend/src/main/java/io/github/hoonjae95/gyeol/common/error/GlobalExceptionHandler.java)가 변환

## 예시
```java
@GetMapping("/api/v1/documents/{id}")
public ApiResponse<DocumentResponse> get(@PathVariable long id) {
	return ApiResponse.ok(documentService.get(id)); // 없으면 서비스가 BusinessException을 던진다
}
```
