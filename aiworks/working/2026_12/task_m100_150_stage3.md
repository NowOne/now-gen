# #150 Stage 3 완료보고서 — 최종 build·소비자 컴파일·Graphify

## 1. 단계 개요

- Issue: [GitHub #150](https://github.com/NowOne/now-msa/issues/150), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 브랜치·Worktree: `local/task150`, `../wt/task150/now-msa`, 기준 커밋 `8c634ad63`(base), 선행 Stage 커밋 `f0e59e51d`·`215f82257`.
- 단계: Stage 3 / 3, `STAGE_REVIEW_PENDING`. 상위 세션이 worktree clean·base diff·XML·Gradle 로그·Graphify 산출물을 검사했고, 커밋은 상위 세션이 수행한다.
- 승인 근거(2026-12-03 14:32 KST, verbatim): `#150 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`

## 2. 최종 검증 결과

명령은 구현계획서 §5.1의 승인된 명령이며 모두 exit 0이다. 로그는 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task150-stage3.z2E3pM/`에 있다.

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-action:build --offline --console=plain --no-daemon` | exit 0 | `build.log`: `BUILD SUCCESSFUL in 6s`, 9 tasks(2 executed, 7 up-to-date), `build.stderr.log` real 6.75s |
| `:now-cm:now-cm-webmvc:compileJava :now-login:now-login-graphql-service-default:compileJava :now-inter:common-impl:compileJava` | exit 0 | `consumerCompile.log`: 세 소비자 포함 32 tasks all up-to-date, `BUILD SUCCESSFUL in 8s`, real 8.58s |
| `git diff --check` | exit 0 | `diffCheck.log` 0바이트 |
| `git status --porcelain --untracked-files=all` | clean | `status.log`·`statusAfterGraphify.log` 0바이트 |
| base diff `git diff --stat 8c634ad63` | 7 paths | `fullScope.log`: 계획 2, TODO, Stage 1·2 보고, `CmDataMap.java`, `CmDataMapTest.java` |
| `src/main` 범위 | `CmDataMap.java` 1개 | `mainScope.log`: +83/−10 (base `8c634ad63` 대비) |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | exit 0 | `graphify.log`: 39,471 nodes / 93,523 edges / 2,122 communities, real 40.31s |
| Graphify 산출물 | PASS | `graphifyOutputs.log`: `graph.html` 없음(exit 0), `graph.json` 63,586,356 bytes, `GRAPH_REPORT.md` 503,321 bytes |

- XML: `CmDataMapTest` 23, `AbstractActionExecutorTest` 8, `AbstractActionRegistryTest` 6 → **37 / failures 0 / errors 0 / skipped 0**.
- `build`에서 `test`·`spotlessCheck`는 `UP-TO-DATE`였고, 이전 Stage의 마지막 실행 이후 소스·테스트 변경이 없어 재실행되지 않았다. Up-to-date는 실패가 아니며, XML은 최신 산출물 그대로 37건이다.
- 소비자 컴파일 3개 태스크는 모두 `UP-TO-DATE`였다. 공개 시그니처가 바뀌지 않았기 때문이며, 이는 변경 없음의 증거다.
- `git status`는 Graphify 실행 전후 모두 0줄이다. `graphify-out/`과 `.scratch/`는 Git 미추적·무시 대상이다.

### Graphify 경고 (게이트 실패 아님)

`graphify.stderr.log`에 다음 경고가 있었다. 모두 그래프 추출기·환경 한계이며 명령 종료 코드는 0이다.

- SQL 파서 부재: 17개 `.sql` 파일이 그래프에 기여하지 못함(`tree_sitter_sql` 미설치).
- 구문 오류 경고: 180개 파일이 부분 추출됨(대부분 `build.gradle` 등).
- 심볼 없음: 234개 코드 파일이 심볼을 만들지 못함(0.81 MB).

`graph.html`은 생성되지 않았고 `graph.json`·`GRAPH_REPORT.md`는 비어 있지 않다.

## 3. 최종 코드·계약 상태

- Stage 1: `getString`·`get(name, Class)`·제네릭 `get`의 null/불일치 계약을 `CmException`(`TYPE_MISMATCH`/`NULL_ERROR`)으로 통일. CCE/NPE 제거.
- Stage 2: `of()`를 `new CmDataMap(EMPTY)`로 변경하고 `getDataMap()`·생성자·클래스 Javadoc에 "구조만 불변, 값 비복사·비소거" 경계를 명시.
- base `8c634ad63` 대비 `src/main` 변경은 `CmDataMap.java` 1개(+83/−10)다.
- 공개 시그니처는 추가·삭제·변경되지 않았다. **소스/바이너리 호환성은 유지**된다.
- 행동은 의도적으로 바뀌었다: IAE→`CmException`, null 기본값 CCE/NPE→`CmException`, null `Class` NPE→`CmException`. 외부 Nexus 소비자의 catch·null 기본값 사용 여부는 저장소 밖이라 검증할 수 없다.

## 4. 범위·상태 확인

- 검증 시점 base diff는 승인된 7개 경로다. 이 보고서와 최종 결과보고서 초안이 추가되면 커밋 대상은 승인된 문서 2개를 포함해 9개 경로가 된다(수행계획서 §5 허용 목록 이내).
- 금지 파일·모듈 변경 없음: 소비 모듈, `CmException`·`CmErrorCode`, `build.gradle`·`settings.gradle`, `AbstractAction*Test`, `CmExceptionAssert`, DBML.
- Stage 3 커밋은 아직 생성되지 않았다. 상위 세션이 보고서·TODO·WSM을 확인한 뒤 커밋한다.
- 승인 대상 수행계획서·구현계획서는 수정하지 않았다.

## 5. 위험·후속

- 외부 Nexus 소비자 행동 호환성은 미검증이다. 배포 노트에 예외 타입·null 기본값 변경을 명시해야 한다.
- Graphify 경고(17 SQL·180 syntax·234 no symbols)는 이번 변경과 무관한 기존 추출 한계다. 필요 시 별도 이슈로 분리한다.
- Stage 3 승인 후 최종 결과보고서 확정, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
