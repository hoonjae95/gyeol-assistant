# 코드 컨벤션

## 포맷과 정적분석 (CI에서 강제)

| 대상 | 도구 | 설정 | 명령 |
|---|---|---|---|
| Java 포맷 | Spotless (Eclipse JDT) | [`backend/config/eclipse-formatter.xml`](../../backend/config/eclipse-formatter.xml) — tab 4, K&R, 120자 | `./gradlew spotlessApply` |
| Java 정적분석 | PMD 7 | [`backend/config/pmd-ruleset.xml`](../../backend/config/pmd-ruleset.xml) | `./gradlew pmdMain` |
| Vue/JS 포맷·린트 (프론트엔드 추가 시 적용) | Biome | `frontend/biome.json` — 2 space, 120자, 쌍따옴표 | `npm run check` |

- import 순서: `java → javax → org → net → com → (빈 줄) → io.github.hoonjae95`
- `./gradlew check`가 Spotless 검사 + PMD + 테스트를 모두 돌린다. CI도 같은 명령을 쓴다.
- PMD 규칙을 예외로 둘 때는 `@SuppressWarnings("PMD.규칙명")`과 **이유 주석**을 함께 단다(예: `SecurityConfig`).

## 패키지 구조 — 기능(도메인)별

```
io.github.hoonjae95.gyeol
├── common/      api(응답), error(예외), logging(traceId), config
├── document/    문서 업로드·인덱싱(상태 전이, 청크, 임베딩)
├── rag/         질의 엔진(Step 파이프라인), 검색기, AI 어댑터
└── ops/         운영 조회(질의 로그, 피드백, 통계)
```
- 계층(controller/service/repository) 폴더를 최상위에 두지 않는다. 함께 바뀌는 코드를 함께 둔다.

## 설계 규칙
1. **생성자 주입만** 쓴다. 필드 주입·전역 static 상태 금지.
2. **DTO는 record**(불변). 엔티티를 API 응답으로 직접 내보내지 않는다.
3. **분기 대신 등록**: 케이스가 늘어나는 곳(검색기, AI 제공자, 파이프라인 단계)은 인터페이스 + 구현체 등록으로 만든다. `if (type == ...)` 사슬을 늘리지 않는다.
4. **상태 전이는 명시적으로**: 상태 Enum이 허용 전이를 가진다. 서비스에서 상태 문자열을 직접 비교·대입하지 않는다.
5. **매직 값 금지**: top-k, 임계값, timeout, 재시도 횟수 같은 정책 값은 `application.yml` + `@ConfigurationProperties`로 받는다.
6. **외부 호출**은 어댑터 뒤에 두고 timeout·재시도를 반드시 설정한다.

## 네이밍
| 대상 | 규칙 | 예 |
|---|---|---|
| 클래스 | PascalCase, 역할 접미사 | `DocumentService`, `VectorRetriever`, `RetrieveStep` |
| 상수 | UPPER_SNAKE | `MDC_KEY` |
| 테스트 메서드 | 한글 문장 허용(`행동_조건_결과`) | `헤더가_없으면_32자_traceId를_생성한다` |
| REST 경로 | `/api/v1/{복수 명사}` | `/api/v1/documents` |
