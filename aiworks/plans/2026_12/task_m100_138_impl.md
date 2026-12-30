# #138 구현계획서 v1 — DTO 변환 params 처리 및 사용자 유형 목록 교정

- 기준: [수행계획서 v1](task_m100_138.md) 및 Batch 블록(`approved_stages: 1-3`). 소스 수정·로컬 검증·단계 커밋은 승인 대기.
- 허용 파일과 예산은 수행계획서 §5 그대로 적용한다. `now-cm-cmm` 외 모듈의 소스는 변경하지 않는다.

## 1. Stage 1 — DTO 변환 params 처리

- `CmmRequest.Input.toDTO()`와 `CmmResponse.Input.toDTO()`에서 `params`가 `null`이면 빈 맵으로 대체해 전달한다. 값이 있으면 그대로 전달한다.
- 구현 방식: 변환 지점에서 `params == null ? Map.of() : params` 형태로 정규화한다. Lombok `@Singular` 빌더의 `params(Map)` 호출은 빈 맵을 허용하므로 빈 맵 전달은 기존 정상 경로와 동일하게 동작한다.
- `DTO` 클래스의 `@Singular` 선언, 필드, 빌더 계약은 바꾸지 않는다. `success`·`errorId`·`errorMsg`·`msgId`·`msgArgs` 처리도 그대로 둔다.
- **증거** (`CmmRequestTest`, `CmmResponseTest`, JUnit 5, `org.junit.jupiter.api.Assertions`):
  - `new Input<>("x")` 후 `toDTO()`가 예외 없이 동작하고 `getParams()`가 빈 맵이다.
  - `new Input<>(true, "x")` 후 `toDTO()`가 예외 없이 동작하고 `getParams()`가 빈 맵이다.
  - `setParams(null)` 후 `toDTO()`가 예외 없이 동작하고 `getParams()`가 빈 맵이다.
  - 빌더로 `params`에 값을 넣어 만든 `Input`은 `toDTO()` 결과에 같은 값이 전달된다.
  - 빌더로 `params`를 생략한 `Input`은 `toDTO()` 결과가 빈 맵이다.
  - `CmmResponse`는 `success`·`errorId`·`errorMsg`·`msgId`·`msgArgs`가 변환 후에도 그대로 유지됨을 함께 단언한다.

## 2. Stage 2 — 사용자 유형 목록 교정

- `CmConst.allUserType()`가 `List.of(UserType.USER, UserType.ADMIN)`을 반환하도록 고친다.
- 메서드는 인스턴스 메서드로 유지하고 접근 지정과 시그니처를 바꾸지 않는다.
- **증거** (`CmConstTest`): 반환 목록 크기가 2이고, `USER`와 `ADMIN`이 각각 정확히 한 번씩 포함되며, 중복이 없음을 단언한다. 반환 순서가 `USER`, `ADMIN`임을 단언한다.
- 함께 `:now-cm:now-cm-cmm:build --offline`를 실행해 기준선과 신규 테스트가 함께 통과하는지 확인하고, `:now-am:now-am-cmm:compileJava --offline`로 `CmConst` 소비 모듈 컴파일을 확인한다.

## 3. Stage 3 — 통합 검증·Graphify·보고

- `:now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` 최종 실행, 종료 코드 0과 테스트 XML 합계를 기록한다.
- 변경 파일이 수행계획서 §5 목록 이내인지 `git status`로 대조하고, 빌드 산출물(`build/`)이 추적 대상이 아님을 확인한다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행하고 `graphify-out/graph.json`·`GRAPH_REPORT.md`만 갱신됐는지 확인한다. HTML은 생성하지 않는다.
- `aiworks/working/2026_12/task_m100_138_stage{N}.md`와 `aiworks/report/2026_12/task_m100_138_report.md`를 작성한다. 최종 보고서에는 사전 일괄 승인된 Stage와 직접 승인 항목을 구분해 기록한다.
- 통합(merge·push)과 Issue 종료는 최종 승인 이후에만 수행한다.

## 검증 명령과 기준선

| 대상 | 명령 | 기준선 |
|---|---|---|
| `now-cm-cmm` | `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | `:now-cm:now-cm-cmm:test` 40건 통과·실패 0 (2026-12-02 #140 통합 결과) |
| `now-cm-cmm` 테스트 | `./gradlew :now-cm:now-cm-cmm:test --offline --rerun-tasks` | 종료 코드 0, XML 합계 확인 |
| `now-am-cmm` 컴파일 | `./gradlew :now-am:now-am-cmm:compileJava --offline` | 종료 코드 0 |
| 금지 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 | 실행하지 않음 |

생성 테스트는 `now-cm-cmm`에 존재하지 않으며 모듈 `build.gradle`에 생성 훅이 없다. 실행 전 `now-cm-cmm`의 `*GenTest` 부재와 `build.gradle` 의존 구성을 재확인한다.

## 중단 기준

- 검증 명령 종료 코드 1, 신규 테스트 실패, 기준선 회귀 초과 실패
- 허용 파일 목록 밖 파일·모듈·공개 API 변경 필요
- `params` 처리 방식이나 사용자 유형 목록에 대한 미결 설계 결정
- 실행 예산(120분·30파일·6커밋) 초과
- 사용자 미커밋 변경과의 충돌

발생 시 판단 없이 중단하고 사유를 기록한다. 대안 조안을 직접 적용하지 않는다.

## 승인 요청

이 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋 승인을 요청한다. 최종 보고, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
