# #150 최종 결과보고서 (초안) — CmDataMap 조회 계약과 값 노출 경계 정리

> **초안 상태.** 이 보고서의 확정·통합(merge·push)·Issue 종료는 작업지시자의 별도 승인 대상이다. 승인 전에는 후속 Git 작업을 진행하지 않는다.

## 1. 작업 개요

- Issue: [GitHub #150](https://github.com/NowOne/now-msa/issues/150), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 제목: `[now-cm-action][P2] CmDataMap 조회 계약과 값 노출 경계 정리 (F-02·F-08)`.
- 브랜치·Worktree: `local/task150`, `../wt/task150/now-msa`, base `8c634ad63`.
- Stage 커밋: `f0e59e51d`(Stage 1), `215f82257`(Stage 2). Stage 3 문서 커밋은 상위 세션이 생성한다.
- 상태: `STAGE_REVIEW_PENDING`(Stage 3), 최종 보고·통합·Issue 종료는 미승인.

## 2. 수행 결과

| Stage | 내용 | 검증 | 커밋 |
|---|---|---|---|
| 1 | 조회 계약 통일 — `getString`, `get(name, Class)`, 제네릭 `get`의 null/불일치를 `CmException`으로 통일, CCE/NPE 제거, Javadoc | XML 34/0/0/0, spotless, 소비자 3개, diffCheck | `f0e59e51d` |
| 2 | `of()`를 `new CmDataMap(EMPTY)`로 변경, 값 노출 경계 Javadoc·테스트 | XML 37/0/0/0, spotless, 소비자 3개, diffCheck·grep | `215f82257` |
| 3 | 모듈 `build`, 소비자 컴파일, Graphify, base diff·범위 대조 | 아래 §4 | 커밋 대기 |

### 변경 파일 (base `8c634ad63` 대비, 검증 시점 7개)

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmDataMap.java` | +83/−10 (Stage 1+2 누적) |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java` | 테스트 23건으로 확장 |
| `aiworks/plans/2026_12/task_m100_150.md` | 수행계획서 v1 |
| `aiworks/plans/2026_12/task_m100_150_impl.md` | 구현계획서 v1 |
| `aiworks/todos/2026_12/todo_20261203.md` | #150 진행 기록 |
| `aiworks/working/2026_12/task_m100_150_stage1.md` | Stage 1 보고 |
| `aiworks/working/2026_12/task_m100_150_stage2.md` | Stage 2 보고 |

Stage 3 보고서와 이 최종 보고서 초안이 추가되어 최종 커밋 대상은 승인된 문서 2개를 포함한 9개 경로가 된다. 모두 수행계획서 §5 허용 목록 이내다.

## 3. 동작·호환성

### 3.1 확정된 계약

| 호출/상태 | 결과 |
|---|---|
| `getString(name)` 부재/저장 값 null | null |
| `getString(name)` 오타입 | `CmException(TYPE_MISMATCH)` (기존 IAE) |
| `getString(name, null)` 오타입 | `CmException(TYPE_MISMATCH)` (기존 CCE) |
| `getString(name, d)` 오타입 + `d != null` | `d` |
| `get(name, Class)` null `Class` | `CmException(NULL_ERROR)` (기존 NPE) |
| `get(name, Class)` 오타입 | `CmException(TYPE_MISMATCH)` (기존 IAE) |
| 제네릭 `get(name, (T) null)` 값 존재 | `CmException(NULL_ERROR)` (기존 값 반환 후 호출부 CCE 가능) |
| 무캐스트 `get(name, null)` 값 존재 | Class 오버로드 선택 → `CmException(NULL_ERROR)` (기존 NPE) |
| `of()` | `new CmDataMap(EMPTY)`, 경고·모호성 없음 |
| `getDataMap()` | 구조만 불변, 값은 복사·소거하지 않음(Javadoc) |

### 3.2 호환성 구분

- **소스 호환:** 유지. 기존 호출 형태(`getString`, `get(name, Class)`, 제네릭 `get`, `of()`, `getDataMap()`)가 그대로 컴파일된다.
- **바이너리 호환:** 유지. 공개 메서드 시그니처의 추가·삭제·변경이 없고 private 헬퍼만 추가됐다.
- **행동 호환:** 변경됨. `IllegalArgumentException` catch, null 기본값 사용, 오타입 시 CCE/NPE 기대 코드는 새 `CmException` 동작으로 바뀐다.
- **외부 소비자:** `now-cm-action`은 Nexus(`bandi-maven-release/snapshot`)로 배포된다. 저장소 밖 소비자의 실제 호출·catch 사용은 **미검증**이며, 배포 노트에 예외 타입·null 기본값 변경을 명시해야 한다.
- 저장소 내부 운영 소비자는 `DefaultPasswordGenCmAction`의 비-null String 기본값/타입 조회 3건뿐이며, 모두 새 계약에서 정상 동작한다. `now-cm-webmvc`, `now-login-graphql-service-default`, `now-inter-common-impl` 컴파일을 확인했다.

## 4. 최종 검증 증거

로그: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task150-stage3.z2E3pM/`

| 명령 | 결과 |
|---|---|
| `./gradlew :now-cm:now-cm-action:build --offline --console=plain --no-daemon` | exit 0, `BUILD SUCCESSFUL in 6s`(real 6.75s), test/spotless `UP-TO-DATE` |
| `./gradlew :now-cm:now-cm-webmvc:compileJava :now-login:now-login-graphql-service-default:compileJava :now-inter:common-impl:compileJava --offline --console=plain --no-daemon` | exit 0, 32 tasks all up-to-date(real 8.58s), 3개 소비자 `UP-TO-DATE` |
| `git diff --check` | exit 0, 0바이트 |
| `git status --porcelain --untracked-files=all` | Graphify 전후 0줄 |
| `git diff --stat 8c634ad63` | 7 paths, +759/−30 |
| `git diff --stat 8c634ad63 -- now-cm/now-cm-action/src/main` | `CmDataMap.java` 1개(+83/−10) |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | exit 0(40.31s), 39,471 nodes / 93,523 edges / 2,122 communities |
| Graphify 산출물 | `graph.html` 없음, `graph.json` 63,586,356 bytes, `GRAPH_REPORT.md` 503,321 bytes |

- 테스트: `CmDataMapTest` 23 + `AbstractActionExecutorTest` 8 + `AbstractActionRegistryTest` 6 = **37 / 0 / 0 / 0**.
- Graphify 경고(게이트 실패 아님): 17 SQL 파일 파서 부재, 180 파일 부분 구문 경고, 234 파일 심볼 없음. 기존 추출기·환경 한계다.
- `spotlessApply`, 전체 저장소 `build`/`test`, `:now-cm:now-cm-gen:test`, 소비 모듈 테스트 실행, 운영 DB·DDL, Nexus publish는 미실행이다.

## 5. 범위 준수

- 운영 소스 변경은 `CmDataMap.java` 1개, 테스트는 `CmDataMapTest.java` 1개다.
- 변경 금지 대상 미수정: 소비 모듈, `CmException`·`CmErrorCode`, `build.gradle`·`settings.gradle`, `AbstractAction*Test`, `CmExceptionAssert`, DBML·마이그레이션.
- Stage별 커밋은 `f0e59e51d`, `215f82257`이며, Stage 3 문서는 커밋 대기다.
- 승인 대상 수행계획서·구현계획서는 수정하지 않았다(해시 WSM 기록).

## 6. 위험·잔여 항목

1. **외부 Nexus 소비자:** 행동 변경(IAE/CCE/NPE → CmException)의 실제 영향 미검증. 배포 노트 필수.
2. **`get(name, null)` 오버로드:** 무캐스트 null은 `get(String, Class)`로 컴파일된다. Javadoc·테스트로 고정했지만 호출자는 캐스트 없이 null을 넘기면 안 된다.
3. **값 생명주기:** `getDataMap()`은 값(`char[]` 등)을 복사·소거하지 않는다. 민감 값 자동 소거·깊은 복사는 범위 밖이다.
4. **Graphify 경고:** SQL 파서·구문·심볼 추출 한계는 이번 변경과 무관하며 별도 이슈 후보다.
5. **통합:** `local/devel` 병합, `devel` push, Issue 종료는 아직 수행하지 않았다.

## 7. 승인 요청

이 최종 결과보고서 초안의 확정을 승인해 주십시오. 승인 후에만 Stage 3 커밋 확인, `local/devel` 통합, `devel` push, Issue #150 종료를 별도 절차로 진행한다. 통합·push·Issue 종료는 각각 작업지시자의 명시적 승인이 필요하다.
