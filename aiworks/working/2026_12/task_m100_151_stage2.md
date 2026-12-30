# #151 Stage 2 완료보고서 — executor의 비준수 null 방어와 계약 테스트

## 1. 단계 개요

- Issue: [GitHub #151](https://github.com/NowOne/now-msa/issues/151), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 브랜치·Worktree: `local/task151`, `../wt/task151/now-msa`, 기준 커밋 `5cefb8d4d`(Stage 1).
- 단계: **Stage 2 / 3**, 상태 `STAGE_REVIEW_PENDING`.
- 승인 근거(2026-12-03 KST, verbatim): `#151 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`
- 승인 범위: 구현계획서 v1 §6 Stage 2, 수행계획서 v1 §5 허용 파일 목록, `batch.approved_stages: 1-3`.
- Stage 2 커밋은 아직 생성하지 않았다. 상위 세션의 검증·승인 후 단계 커밋 대상이다.

## 2. 변경 파일

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionExecutor.java` | +11/−8 | `execute` Javadoc·`@Override`, 비준수 null 반환을 `NOT_FOUND`로 정규화, 계약 위반 방어 주석 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` | +53/−1 | 낡은 빈 이름 주석 정리, null-return stub·NOT_FOUND-throwing stub 테스트 2건 추가 |

`git diff --stat 5cefb8d4d -- now-cm/now-cm-action/src/main`은 `AbstractActionExecutor.java` 1개만 가리킨다. registry 운영 코드·테스트는 Stage 2에서 변경하지 않았다.

## 3. 구현 내용

- `AbstractActionExecutor.execute`:
  - null/공백 `actionName`은 기존대로 registry 조회 전에 `CmException(NULL_ERROR)`로 거부한다. 이는 실행 입력 경계의 검증이며 registry 계약과 별개다.
  - `registry.getAction(actionName)`이 null을 반환하면 `CmException(NOT_FOUND, {actionName})`을 던진다. 기존 `NULL_ERROR` 분기를 대체했다.
  - 주석에 "CmActionRegistry 계약은 null 반환을 금지한다. 비준수 구현의 null 반환은 입력 오류가 아니라 유효한 이름을 액션으로 찾지 못한 경우이므로 방어적으로 NOT_FOUND로 처리한다"고 명시했다. 이는 두 번째 유효 계약이 아니다.
  - registry가 던진 예외는 래핑하지 않고 그대로 전파한다.
- `AbstractActionExecutorTest`:
  - `execute_emptyName_throws_null_error`의 낡은 주석을 "빈 이름은 실행기의 입력 경계에서 조회 전에 거부된다"로 정리했다. Stage 1 보고서에서 남긴 정리 항목을 해소했다.
  - `execute_nonconformingRegistryReturnsNull_throwsNotFound`: `getAction`이 항상 null을 반환하는 비준수 stub에서 `NOT_FOUND`와 `msgArgs[0]="missing"`을 단언한다.
  - `execute_registryThrowsNotFound_propagates`: registry가 던진 `CmException` 인스턴스가 executor에서 동일 인스턴스로 전파되는지 단언한다.
  - conforming 경로는 기존 실제 `AbstractActionRegistry` 테스트로 유지한다. Mockito는 사용하지 않는다.

## 4. 테스트·검증 결과

실행 명령(상위 세션이 실행·검증, 로그 보관):

```bash
./gradlew :now-cm:now-cm-action:test \
  --tests 'com.nowone.cm.action.abst.AbstractActionExecutorTest' \
  --offline --console=plain --no-daemon

./gradlew :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon

git diff --check
```

| 검증 | 결과 | 근거 |
|---|---|---|
| `test` scoped | PASS, exit 0 | 로그 `task151-stage2-test.dmowSL` |
| `AbstractActionExecutorTest` | tests 10, failures 0, errors 0, skipped 0 | XML `TEST-com.nowone.cm.action.abst.AbstractActionExecutorTest.xml` |
| `spotlessCheck` | PASS, exit 0 | 로그 `task151-stage2-spotless.xDhnpi` |
| `git diff --check` | PASS, exit 0 | 상위 세션 확인 |
| 허용 범위 | PASS | `src/main` 1개, 테스트 1개, 문서·상태 파일만 변경 |

## 5. 범위·Rollback

- Stage 2 변경은 수행계획서 §5 허용 파일 중 `AbstractActionExecutor.java`와 `AbstractActionExecutorTest.java`에 한정된다.
- `CmDataMap`, `CmException`, `CmErrorCode`, 소비 모듈, 빌드 설정, DBML·생성 경로는 변경하지 않았다.
- 실패 시 Stage 2 커밋을 만들지 않고 `hold: BLOCKED`로 중단한다. 커밋 후 롤백이 필요하면 `git revert --no-edit <sha>`를 사용하며 `reset --hard`·`clean`·`force-push`는 금지한다.

## 6. 승인 요청

- Stage 2 결과와 XML 10건·spotless·범위 검증을 승인해 주십시오.
- 승인 후 Stage 2 커밋 1개를 생성하고 Stage 3으로 진행한다. Stage 3은 Batch 사전 일괄 승인 범위이나, 전체 build·대표 소비자 컴파일·Graphify 검증 전 다음 단계로 진입하지 않는다.
- 소스·테스트·문서·상태 파일 외 변경, 스테이징, 커밋은 이번 단계에서 수행하지 않았다.
