# #138 Stage 1 완료보고서 — DTO 변환 params 처리 교정

- Issue: [GitHub #138](https://github.com/NowOne/now-msa/issues/138) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task138` · Worktree `../wt/task138/now-msa` · 기준 `c72136134250bc2e77af9400806aae6081295fb2`
- 상태: `STAGE_IMPLEMENTING` (Stage 1/3) · Batch 사전 일괄 승인(수행계획서 v1 §3)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

수행계획서 §5 허용 목록 안에서만 변경했다.

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmRequest.java` | +2/-1 | `Input.toDTO()`에서 `params`가 `null`이면 빈 맵으로 정규화 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmResponse.java` | +2/-1 | 동일 정규화. `success`·`errorId`·`errorMsg`·`msgId`·`msgArgs` 처리 불변 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/CmmRequestTest.java` | 신규 (52줄) | `toDTO()` params 처리 회귀 테스트 4건 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/CmmResponseTest.java` | 신규 (64줄) | `toDTO()` params 처리 회귀 테스트 4건 |

`DTO` 클래스의 `@Singular` 선언·필드·빌더 계약, 공개 시그니처, 접근 지정은 변경하지 않았다.

## 2. 구현 내용

- `CmmRequest.Input.toDTO()`: `Map<String, Object> safeParams = params == null ? Map.of() : params;` 후 빌더에 전달.
- `CmmResponse.Input.toDTO()`: `Map<String, String> safeParams = params == null ? Map.of() : params;` 후 빌더에 전달.
- Lombok `@Singular` 빌더는 빈 맵을 허용하므로 빈 맵 전달은 기존 정상 경로와 동일하게 동작한다. `params`에 값이 있는 경우 전달 결과가 바뀌지 않는다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| 결함 재현(수정 전 소스) | FAIL(재현 성공) | JUnit XML 48건 중 4건 실패. `NullPointerException: params cannot be null` |
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL`. `spotlessCheck` 통과 |
| `./gradlew :now-cm:now-cm-cmm:test --offline --rerun-tasks` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 9s`. JUnit XML 합계 **48건, 실패 0, 오류 0, 건너뜀 0** |
| 회귀 기준선 대조 | PASS | 착수 기준선 40건 통과·실패 0 → Stage 1 종료 시 48건 통과·실패 0. 기존 40건 결과 불변, 신규 8건 추가(`CmmRequestTest` 4, `CmmResponseTest` 4) |
| 테스트 XML | PASS | 12개 XML 파일에서 합계 48건 확인 |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 소스 변경 4개와 착수 전 문서 3개(계획서 2, 할 일 1)만 확인. `build/` 산출물 미표시 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 미실행 |

## 4. 테스트가 고정하는 계약

- `new CmmRequest.Input<>("x")` 후 `toDTO()`가 예외 없이 동작하고 `getParams()`는 빈 맵이다.
- `setParams(null)` 후에도 `toDTO()`가 예외 없이 동작하고 `getParams()`는 빈 맵이다.
- `new CmmResponse.Input<>(true, "x")`와 `new CmmResponse.Input<>(false, "e1", "msg")` 후 `toDTO()`가 예외 없이 동작하고 오류 정보가 보존된다.
- 빌더로 `params`에 값을 넣은 경우 `toDTO()` 결과에 같은 값이 전달된다.
- 빌더로 `params`를 생략한 경우 `toDTO()` 결과가 빈 맵이다.
- `toDTO().getDto()`는 원본 DTO 값을 보존한다.

위 null 관련 4건은 변경 전 구현에서 실패하고 변경 후 통과함을 확인했다.

## 5. 위험·미해결·다음 단계

- 위험: `toDTO()`가 예외 대신 빈 맵을 반환하므로, 이전에 실패하던 호출이 이제 성공해 "성공"으로 보이는 경로가 생긴다. 저장소 내 `CmmRequest`·`CmmResponse` `toDTO()` 실호출은 없고 `now-cm-cmm`은 외부 publish 대상이라 외부 소비자가 실패를 감지하던 로직이 있다면 결과가 달라진다. 이는 결함 수정이 지향하는 방향이다.
- 동작 변경 1건: `params`가 `null`이었던 경우에만 결과가 바뀐다. 값이 있는 경우와 빈 맵인 경우는 기존과 동일하다.
- 미실행: 외부 소비자 호출 검증, 실제 서버 기동 검증.
- 다음 단계: Stage 2 — `CmConst.allUserType()` 교정과 회귀 테스트, `:now-am:now-am-cmm:compileJava` 소비 모듈 컴파일 검증.

## 6. 승인 상태

Stage 1은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 오케스트레이터가 허용 파일 대조와 테스트 XML 합계를 직접 재검증했다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
