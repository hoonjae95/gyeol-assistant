# Git·PR 규칙

## 브랜치
- `main`: 항상 빌드·테스트가 통과하는 상태. 초기 골격 커밋 이후에는 직접 push하지 않고 PR로만 병합한다(1인 개발이라도 동일).
- 작업 브랜치: `feat/…`, `fix/…`, `docs/…`, `chore/…`, `ci/…`

## 커밋 메시지
```
<type>: <한국어 요약, 50자 이내>

<필요하면 본문: 무엇을 왜 바꿨는지>
```
- type: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `ci`
- 화살표는 특수문자 대신 `->`를 쓴다.

## PR
- 템플릿: [`.github/pull_request_template.md`](../../.github/pull_request_template.md) — 변경 이유, 변경 내용, 테스트 방법, 표준 체크리스트
- 병합 조건: CI(`./gradlew check`, 프론트 `npm run check`·빌드) 통과
- AI 리뷰(워크플로우 추가 후 적용): PR이 열리면 AI 리뷰 워크플로우가 이 표준 문서들을 기준으로 리뷰 코멘트와 테스트 보강 제안을 남긴다. **최종 판단과 병합은 사람이 한다.**
