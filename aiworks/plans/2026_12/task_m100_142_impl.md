# #142 구현계획서 v1 — 스코프 컨텍스트의 변경·전파 계약 검토 (F-06)

- 기준: [수행계획서 v1](task_m100_142.md), `local/task142`, `1a5691d67`. Stage 1~3 Batch 범위는 승인 대상이며, 이 구현계획서의 승인 전에는 소스 수정·단계 커밋을 하지 않는다.
- 허용 파일과 예산은 수행계획서 §5 그대로 적용한다.

## 1. Stage 1 — 계약 문서화와 컨텍스트 단위 테스트

- `docs/architecture/multi-tenant.md`에 요청 컨텍스트의 계약 절을 추가한다. 기존 §8(비동기 및 배치 처리)을 근거 절로 삼아 다음을 명시한다.
  - 요청 컨텍스트는 `CmScopedHelper.CTX` 하나가 prod에서 쓰인다. `CmScopeContext`는 현재 prod 호출자가 없는 별도 표면이며 두 표면을 섞지 않는다.
  - 스키마 식별자를 바꿀 수 있는 지점은 요청 스레드의 필터 생성, 인증, 로그인 3곳뿐이다. `@Async` 작업과 배치 워커에서는 스키마를 바꾸지 않는다.
  - `@Async`는 `CmRequestContextTaskDecorator`가 컨텍스트를 재바인딩한다. 재바인딩은 같은 인스턴스를 공유하므로 워커에서의 스키마 변경은 요청 스레드에 보인다. 그래서 워커에서 변경하지 않는다.
  - 컨텍스트가 스레드 경계에서 유실되면 테넌트 resolver는 서버 기본 스키마로 폴백한다. 단일 스키마에서는 결과가 같고 멀티스키마에서는 다른 회사 데이터로 조회가 된다. 그래서 컨텍스트를 넘기는 홉은 명시적으로 다시 바인딩해야 한다.
  - `CmScopedHelper.ctx()`는 바인딩이 없으면 `null`을 반환한다. `null`을 그대로 역참조하면 `NullPointerException`이 난다. `ctx()`를 쓰는 곳은 `null`을 확인하거나 컨텍스트가 반드시 존재하는 호출부만 두어야 한다. 현재 무검사 지점 목록을 문서에 기록한다.
  - `CmRequestContext`의 `schemaRef`는 public이라 `setSchemaId()`의 blank 검증을 우회할 수 있다. 현재 prod 사용처가 없으므로 공개 필드는 유지하되 직접 변경하지 않는다.
  - resolver의 `getSchemaId() == null` 분기는 도달 불가다. 스키마 식별자는 `""`로 초기화되고 blank 는 설정되지 않는다. 이 분기를 조건으로 바꾸지 않는다.
- `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/context/CmRequestContextTest.java`를 추가해 계약을 고정한다.
  - `getSchemaId()`의 초기값이 빈 문자열이고 `null`이 아니다.
  - `setSchemaId(null)`과 blank 문자열은 값을 바꾸지 않는다. 유효 값은 반영된다.
  - `getSchemaId()`는 생성 후 바꿀 수 없는 값(`requestId`·`sessionId`·`compOid`·`startedTime`)을 그대로 돌려준다.
  - `addEvent()`로 넣은 이벤트가 `events`에 순서대로 남는다.
  - `CmScopedHelper.ctx()`는 바인딩이 없으면 `null`이고, 바인딩하면 그 인스턴스를 돌려준다.
  - `CmScopedHelper.setSchemaId()`는 바인딩이 없으면 아무 일도 하지 않고, 바인딩이 있으면 컨텍스트의 스키마를 바꾼다.

## 2. Stage 2 — 배치 로더 컨텍스트 전파 교정

- `GqlBatchLoadHelper`에서 자식 조회를 `boundedElastic`으로 넘기기 **전에** 현재 요청 컨텍스트를 캡처하고, 워커 스레드에서 그 컨텍스트를 다시 바인딩해 조회한다.
  - 컨텍스트가 없으면(바인딩되지 않은 호출) 기존과 동일하게 그냥 조회한다. 없는 컨텍스트를 새로 만들지 않는다.
  - 재바인딩은 `CmScopedHelper.CTX`의 `ScopedValue.where(...)`를 사용한다. 새 스레드 모델이나 스케줄러를 도입하지 않고 `subscribeOn(Schedulers.boundedElastic())`도 그대로 둔다.
  - 컨텍스트 인스턴스를 새로 복사하지 않는다. 복사는 `@Async` 데코레이터의 계약과 어긋나고 스키마 변경 전파를 끊는다.
- 회귀 테스트: `GqlBatchLoadHelperTest`에 컨텍스트 전파 사례를 추가한다.
  - 컨텍스트를 바인딩한 상태에서 배치 로더를 호출하면, 실제 자식 조회(목 서비스)가 워커 스레드에서 **바인딩된 컨텍스트를 그대로 관측**한다.
  - 컨텍스트를 바인딩하지 않으면 조회 자체는 기존과 동일하게 동작한다.
  - 기존 배치 분할·H-5 IN절·M-11 소비 표식 계약은 그대로 통과한다.

## 3. Stage 3 — 통합 검증과 기록

- `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon`과 `./gradlew :now-cm:now-cm-graphql-controller:build --offline --console=plain --no-daemon`을 실행하고 종료 코드와 JUnit XML 합계를 기록한다. 착수 시 두 모듈의 기준선을 먼저 측정해 이후와 비교한다.
- 변경 파일이 수행계획서 §5 목록 이내인지 `git status`로 대조하고, `git diff --check`를 실행한다.
- 소스 변경이 있으면 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 Worktree 안에서 실행하고 HTML이 없음을 확인한다. `graphify-out/`에 자동 생성되는 로컬 메타데이터·캐시·잠금 파일은 커밋하지 않는다.
- `aiworks/working/2026_12/task_m100_142_stage{N}.md`와 `aiworks/report/2026_12/task_m100_142_report.md`를 작성한다. 최종 보고서에는 사전 일괄 승인된 Stage와 직접 승인 항목을 구분해 기록하고, 문서화만 하고 코드로 고치지 않은 항목도 남긴다.
- 통합(merge·push)과 Issue 종료는 최종 승인 이후에만 수행한다.

## 검증 명령과 기준선

| 대상 | 명령 | 기준선 |
|---|---|---|
| `now-cm-cmm` | `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | 착수 시 측정 |
| `now-cm-graphql-controller` | `./gradlew :now-cm:now-cm-graphql-controller:build --offline --console=plain --no-daemon` | 착수 시 측정 |
| 금지 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 | 실행하지 않음 |

## 중단 기준

- 검증 명령 종료 코드 1, 신규 테스트 실패, 기준선 회귀 초과 실패
- 허용 파일 목록 밖 파일·모듈·공개 API 변경 필요
- 컨텍스트 전파 방식이나 null 계약에 대한 미결 설계 결정
- 실행 예산(120분·30파일·6커밋) 초과
- 사용자 미커밋 변경과의 충돌

발생 시 판단 없이 중단하고 사유를 기록한다. 대안 조안을 직접 적용하지 않는다.

## 승인 요청

이 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋 승인을 요청한다. 최종 보고, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
