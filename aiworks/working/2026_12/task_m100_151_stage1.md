# #151 Stage 1 완료보고서 — registry 단일 계약과 원자적 중복 거부

## 1. 단계 개요

- Issue: [GitHub #151](https://github.com/NowOne/now-msa/issues/151), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 브랜치·Worktree: `local/task151`, `../wt/task151/now-msa`, 기준 커밋 `23932351f`.
- 단계: **Stage 1 / 3**, 상태 `STAGE_REVIEW_PENDING`.
- 승인 근거(2026-12-03 KST, verbatim): `#151 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`
- 승인 범위: 구현계획서 v1 §5 Stage 1, 수행계획서 v1 §5 허용 파일 목록, `batch.approved_stages: 1-3`.
- Stage 1 커밋은 아직 생성하지 않았다. 상위 세션의 검증·승인 후 단계 커밋 대상이다.

## 2. 변경 파일

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmActionRegistry.java` | +14/−6 | `register`/`getAction` 계약 Javadoc, `@throws`·`@param`·`@return` 실제 동작 일치 |
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionRegistry.java` | +20/−3 | `ConcurrentMap` 타입, null/공백 입력 거부, `putIfAbsent`+`ALREADY_NAME_EXIST`, `getAction` null/공백 `NULL_ERROR` |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java` | +43/−16 | registry 계약 9건: 정상·미등록·null/빈/공백·중복·기존 보존 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` | +6/−20 | 중복 테스트 1건을 `ALREADY_NAME_EXIST`+first 보존으로 갱신 |

`git diff --stat 23932351f -- now-cm/now-cm-action/src/main`은 `CmActionRegistry.java`·`AbstractActionRegistry.java` 2개만 가리킨다. `AbstractActionExecutor.java` 운영 코드는 Stage 1에서 변경하지 않았다.

## 3. 구현 내용

- `CmActionRegistry` 인터페이스 Javadoc에 단일 계약을 명시했다.
  - `getAction`: 등록된 이름은 동일 인스턴스, 미등록 비공백 이름은 `NOT_FOUND`, null/공백은 `NULL_ERROR`, **null 반환 없음**.
  - `register`: null/공백 이름·null 액션은 `NULL_ERROR`, 이미 등록된 이름은 `ALREADY_NAME_EXIST`이며 기존 액션 보존.
- `AbstractActionRegistry`:
  - `register`는 맵 연산 전에 `name == null || name.isBlank()`와 `action == null`을 `CmException(NULL_ERROR)`로 거부한다.
  - `actions.putIfAbsent(name, action)` 결과가 기존 값이면 `CmException(ALREADY_NAME_EXIST, {name})`을 던져 **원자적으로 중복을 거부**하고 기존 액션을 교체하지 않는다.
  - `getAction`은 null/공백을 `NULL_ERROR`, 미등록을 `NOT_FOUND`로 처리하며 null을 반환하지 않는다.
- `AbstractActionExecutorTest`의 기존 #149 중복 테스트는 새 registry 정책 때문에 실패하므로, Stage 1에서 같은 승인 경로 안에서 `register_duplicateKey_throwsAlreadyNameExistAndKeepsFirstAction`으로 갱신했다. 이는 정책 변경의 직접 결과이며 executor 운영 코드 변경은 아니다.
- Stage 1 scoped gate는 registry와 executor 테스트 클래스를 함께 실행해, 변경된 중복 정책 때문에 기존 executor 테스트가 남아 실패하는 상태를 만들지 않았다.

## 4. 테스트·검증 결과

실행 명령(상위 세션이 실행·검증, 로그 보관):

```bash
./gradlew :now-cm:now-cm-action:test \
  --tests 'com.nowone.cm.action.abst.AbstractActionRegistryTest' \
  --tests 'com.nowone.cm.action.abst.AbstractActionExecutorTest' \
  --offline --console=plain --no-daemon

./gradlew :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon

git diff --check
```

| 검증 | 결과 | 근거 |
|---|---|---|
| `test` scoped | PASS, exit 0 | 로그 `task151-stage1-test.5esv7f` |
| `AbstractActionRegistryTest` | tests 9, failures 0, errors 0, skipped 0 | `TEST-com.nowone.cm.action.abst.AbstractActionRegistryTest.xml` |
| `AbstractActionExecutorTest` | tests 8, failures 0, errors 0, skipped 0 | `TEST-com.nowone.cm.action.abst.AbstractActionExecutorTest.xml` |
| 합계 | **17건, 실패·오류·스킵 0** | 상위 세션 XML 검사 |
| `spotlessCheck` | PASS, exit 0 | 로그 `task151-stage1-spotless.ryIo4t` |
| `git diff --check` | PASS, exit 0 | 상위 세션 확인 |
| 허용 범위 | PASS | `src/main` 2개, 테스트 2개, 문서·상태 파일만 변경 |

## 5. 남은 정리 사항

- `AbstractActionExecutorTest.java:47`의 주석 "빈 이름은 레지스트리 직접 조회와 달리 실행기에서 입력 오류로 처리된다."는 Stage 1 이후 registry도 빈 이름을 `NULL_ERROR`로 처리하므로 **문구가 낡았다**. 동작 차이는 없으며 Stage 2에서 executor 테스트를 정리할 때 주석을 실제 계약에 맞게 갱신한다. Stage 1에서 동작 변경이나 추가 테스트 실패는 없다.
- Stage 2 범위: `AbstractActionExecutor`의 비준수 null 반환 `NOT_FOUND` 정규화, conforming registry와 null-return stub 테스트, 위 주석 정리.

## 6. 승인 요청

- Stage 1 결과와 위 XML·spotless·범위 검증을 승인해 주십시오.
- 승인 후 Stage 1 커밋 1개를 생성하고 Stage 2로 진행한다. Stage 2~3은 Batch 사전 일괄 승인 범위이나, Stage별 검증 통과 전 다음 Stage로 진입하지 않는다.
- 소스·테스트·문서·상태 파일 외 변경, 스테이징, 커밋은 이번 단계에서 수행하지 않았다.
