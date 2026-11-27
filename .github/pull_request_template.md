## 변경 이유
<!-- 무엇을 해결하려는지 -->

## 변경 내용
-

## 테스트 방법
- [ ] `./gradlew check` 통과
- [ ] 추가·수정한 동작에 테스트가 있다

## 표준 체크리스트 (docs/standards)
- [ ] 응답은 `ApiResponse`, 실패는 `BusinessException` + 도메인 `ErrorCode`
- [ ] 정책 값은 설정 파일로 (매직 넘버 없음)
- [ ] 고객 입력 원문을 로그에 남기지 않음
- [ ] 새 케이스는 if/else 추가가 아니라 구현체 등록으로
