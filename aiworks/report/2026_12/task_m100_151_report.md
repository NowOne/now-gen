# #151 최종 결과보고서 — registry/executor 예외 코드와 중복 등록 정책 통일

## 1. 현재 상태

- Issue: [GitHub #151](https://github.com/NowOne/now-msa/issues/151), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 브랜치·Worktree: `local/task151`, `../wt/task151/now-msa`.
- 상태: **Stage 3 재검증 PASS**, Stage 3 결과 승인·커밋 대기 (`STAGE_REVIEW_PENDING`, `hold: NONE`).
- 완료 커밋: Stage 1 `5cefb8d4d`, Stage 2 `1d8b6e255`.
- Stage 3 커밋: **미생성**(상위 검증 후 커밋 예정). 최종 승인·통합·Issue 종료: **PENDING**.

## 2. 결과 요약

- `CmActionRegistry`/`AbstractActionRegistry`에 단일 계약을 적용했다.
  - `getAction`: 등록된 이름은 동일 인스턴스, 미등록 비공백 이름은 `NOT_FOUND`, null/공백은 `NULL_ERROR`, null 반환 금지.
  - `register`: null/공백 이름·null 액션은 `NULL_ERROR`, 중복 이름은 `ALREADY_NAME_EXIST`로 원자적 거부(`putIfAbsent`)하고 기존 액션 보존.
- `AbstractActionExecutor`: null/공백 입력은 `NULL_ERROR`, 비준수 registry의 null 반환은 방어적으로 `NOT_FOUND`로 정규화하며 계약 위반임을 Javadoc·주석에 명시. registry 예외는 래핑하지 않고 전파.
- 교체 API는 실제 수요 근거가 없어 추가하지 않았다. `CmErrorCode`·`CmException`은 변경하지 않았다.
- 공개 시그니처는 유지했으나 NPE→`CmException`, 무음 덮어쓰기→`ALREADY_NAME_EXIST`, `getAction(blank)` NOT_FOUND→`NULL_ERROR`, 비준수 null 반환→`NOT_FOUND`는 행동 변경이다.

## 3. 변경 파일

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmActionRegistry.java` | +14/−6 | registry 계약 Javadoc |
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionRegistry.java` | +20/−3 | 입력 검증, `putIfAbsent`+`ALREADY_NAME_EXIST`, `getAction` 계약 |
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionExecutor.java` | +11/−8 | Javadoc·`@Override`, null 반환 방어 정규화 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java` | +43/−16 | registry 계약 9건 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` | +59/−21 | 중복 정책 갱신, null-return/throwing stub 테스트 2건, 낡은 주석 정리 |

`CmDataMap`·`CmDataMapTest`·`CmException`·`CmErrorCode`·소비 모듈·빌드 설정은 변경하지 않았다. `git diff 23932351f`의 `src/main`은 위 3개 파일만 가리킨다.

## 4. 검증 결과

| 검증 | 결과 |
|---|---|
| Stage 1 scoped test | 17건(9+8), 실패·오류·스킵 0, spotless exit 0 |
| Stage 2 scoped test | 10건, 실패·오류·스킵 0, spotless exit 0 |
| Stage 3 `:now-cm:now-cm-action:build` | exit 0, 7s, `test`·`spotlessCheck` UP-TO-DATE |
| Stage 3 XML | **42건 = 23+10+9**, 실패·오류·스킵 0 |
| Stage 3 XML 고정 게이트 | exit 0 (42 = 42) |
| 대표 소비자 4개 `compileJava` | exit 0, 17s |
| `git diff --check` | exit 0 |
| `now-cm-gen`·`docs/db` diff | 0건 |
| Graphify | exit 0, 15:20:14–15:20:53 KST, 39,574 nodes / 93,717 edges / 2,108 communities |
| `graph.json` / `GRAPH_REPORT.md` | 63,664,106 / 485,118 bytes, 비어 있지 않음 |
| `graph.html` | 부재 |

증거 로그: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task151-stage3-rerun.kY6yBa/`의 `build.log`·`xml.log`·`consumers.log`·`scope.log`·`graphify.log`·`artifacts.log`.

## 5. 중단·재개 이력

1. 최초 Stage 3 `build`는 exit 0이었으나 XML 실제 42건이 계획 기대 39건과 달라 고정 게이트가 exit 1이었다.
2. 원인은 #150 커밋 `215f82257`이 기준선 `CmDataMapTest`에 3건을 추가해 23건이 된 것을 #151 계획이 20건으로 계산한 것이다. #151의 `CmDataMapTest` diff는 0건이며 테스트 결함이나 신규 실패는 없었다.
3. `hold: BLOCKED`로 중단하고 HOLD 최종 보고서 초안을 작성했다.
4. 작업지시자가 구현계획의 Stage 3 기대값만 `39→42`, `CmDataMapTest` `20→23`, 기준선 `34→37`로 수정하는 것을 승인했다(구현계획 rev1 SHA-256 `7b7e43e546a2b927c5aa87cfd6665d62f55123c71faeffe3afedb4a86bf47fe1`). 테스트·소스는 수정하지 않았다.
5. 승인된 기대값으로 Stage 3을 재실행해 build·XML·소비자 컴파일·범위 대조·Graphify 전 항목이 PASS했다.

## 6. 경고와 미확인 사항

- Gradle: incubating Problems report 안내와 Gradle 10 비호환 deprecated feature 경고가 있었다. 빌드·컴파일은 성공했으며 이번 변경이 유발한 새 경고인지 분리하지 못했다.
- Graphify: `tree_sitter_sql` 미설치로 `.sql` 17개가 그래프에 기여하지 못했고, 180개 파일의 syntax error 부분 추출 경고, 234개 파일의 symbol 미추출 경고가 있었다. 기존 저장소 전체 스캔 범위의 도구 한계이며 Stage 3 exit code는 0이다.
- 외부 Nexus 소비자·`CmActionRegistry` 외부 구현체는 저장소에서 검증할 수 없다. 배포 노트에 행동 변경을 명시해야 한다.
- 동시 등록 스트레스 테스트는 비결정적이므로 추가하지 않았다. 원자성은 `putIfAbsent` API 의미에 의존한다.

## 7. 남은 절차

- Stage 3 결과 승인 후 Stage 3 커밋 1개 생성.
- 최종 결과보고서 승인 → 승인된 통합(merge·push) → Issue 종료. 각각 별도 승인 대상이다.
- 이번 Stage 3 재검증에서는 소스·테스트·설정·인덱스·커밋을 변경하지 않았다.
