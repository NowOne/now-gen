# 중단 결과보고서 v1 — GraphQL 예외 공개 범위 제한 (#186)

> **BLOCKED: Stage 1 사전 검증에서 관리자 테스트가 UI JS·소스맵 생성 task를 포함하는 것을 확인했다. 소스 수정·실제 테스트·컴파일·커밋은 수행하지 않았다.**
>
> 재개에 필요한 결정: 관리자 검증 명령에 `-x :now-cm:now-cm-webui:minifyJS`를 추가하고 dry-run으로 하위 생성 task까지 제외되는지 다시 확인하는 계획 변경을 승인할지 결정해야 한다. 이 대안은 제안만 했으며 아직 적용·실행하지 않았다.

**후속 상태(2026-12-05):** 위 제안에 사용자 “승인”을 받아 [구현계획 v2](../../plans/2026_12/task_m100_186_impl_v2.md)에 기록했다. 같은 Stage 1에서 제외 인자를 적용한 사전 dry-run부터 재개한다. 아래 본문은 최초 중단 시점의 증거이며 완료 보고가 아니다. 최신 진행 상태는 Workflow State와 todo를 기준으로 확인한다.

**Stage 1 재개 결과:** v2 dry-run의 생성 task 제외 확인 후 공통 Resolver·단위 계약 테스트를 구현했다. 공통 테스트 11/11 및 compileJava가 종료 0이다. [Stage 1 보고서](../../working/2026_12/task_m100_186_stage1.md)에 실제 증거·한계를 기록했다. 아직 전체 작업 완료나 최종 승인 상태는 아니다.

## 1. 식별·승인 상태

- Issue: [github:NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186), OPEN.
- 마일스톤: GitHub `V1.0.0`(번호 2), 문서 식별자 `m100`.
- 브랜치 / Worktree: `local/task186` / `D:/now_works/wt/task186/now-msa`.
- 기준 / 마지막 커밋: `5c8460e9b`. 이번 작업 커밋 없음.
- 현재 상태: `STAGE_IMPLEMENTING`, Stage 1, `workflow.hold: BLOCKED`.
- 승인된 범위: [수행계획 v1](../../plans/2026_12/task_m100_186.md)의 D1~D4 및 Batch Stage 1~4, [구현계획 v1](../../plans/2026_12/task_m100_186_impl.md)의 소스·테스트 수정·단계별 커밋.
- 실행 시작: 2026-12-05 13:48:28(+09:00).
- 성공 완료 Stage / 자동 승인 Stage: 없음.
- 최종 결과 승인·통합·push·Issue 종료: 별도 승인 대기.

이 문서는 작업 완료 보고가 아닌 **중단 시점의 결과·근거 기록**이다. 테스트 통과나 수락 조건 충족을 주장하지 않는다.

## 2. 중단 근거

관리자 정확 필터 테스트를 실제 실행하기 전에 task 그래프를 dry-run으로 확인했다. 다음 task가 포함되어 있었다.

```text
:now-cm:now-cm-webui:minifyJsBase
:now-cm:now-cm-webui:minifyJsInfos
:now-cm:now-cm-webui:minifyJsLocales
:now-cm:now-cm-webui:minifyJsUI
:now-cm:now-cm-webui:minifyJS
```

- 실제 증거: `.scratch/verification/task186-stage1-admin-dry-run.log:148-156`.
- `now-cm/now-cm-webui/build.gradle:70`은 출력 기반 경로를 `src/main/resources/META-INF/resources/webjars/nowjs/2.0.0`으로 설정한다.
- 같은 파일 `:84-87,129-139`는 그 하위 dist에 JS·소스맵을 생성하는 실행 코드를 정의한다.
- 같은 파일 `:251-262`는 minifyJS의 하위 네 task 의존성과 processResources의 minifyJS 의존성을 정의한다.
- dist가 Git ignore 대상이라는 사실은 “검증 명령은 소스를 변경하지 않아야 한다”는 실행 조건을 대신하지 않는다.

dry-run 명령 자체는 종료 코드 0이다. **테스트 실패가 아니라 사전 실행 그래프에서 발견한 안전 조건 위반 가능성**으로 중단했다. 구현계획 §5는 이런 task가 있으면 실제 실행 전에 중단하도록 규정한다.

## 3. 실행한 명령·증거

| 실제 명령 | 종료 코드 | 증거 |
| --- | --- | --- |
| `./gradlew.bat :now-cm:now-cm-graphql:tasks --all` | 0 | `.scratch/verification/task186-stage1-tasks.log` |
| `./gradlew.bat :now-cm:now-cm-graphql:test --tests "com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest" --dry-run` | 0 | `.scratch/verification/task186-stage1-common-dry-run.log` |
| `./gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" --dry-run` | 0 | `.scratch/verification/task186-stage1-admin-dry-run.log` |

실행 담당 fixer는 승인된 두 Java 파일을 **수정하기 전에 중단**했다. orchestrator가 dry-run 로그와 실제 Gradle task 정의를 직접 대조했다.

실제 테스트·compileJava·포맷 검사·Graphify 갱신은 미실행이다. 새 JUnit XML은 없으며 tests/failures/errors/skipped 집계는 해당 없음이다. dry-run의 SKIPPED는 JUnit skipped 테스트 개수가 아니다.

## 4. 변경·검증 한계

- 작성·갱신한 것은 수행계획·구현계획·todo·로컬 Workflow State와 이 중단 보고서다.
- Java·테스트·Gradle·메시지 번들·DBML·UI 소스는 변경하지 않았다.
- Stage 1 미완료이므로 단계 커밋·Stage 2 진입을 하지 않는다. 마지막 성공 Stage 커밋은 없다.
- 내부 예외 비공개·다국어·상관 ID·허용 목록·관리자 실행 계약은 아직 새로 구현하거나 실행 검증하지 못했다.
- 사용 Skill: Hyper-Waterfall(승인·중단), Skill Router(HIGH 분류), Java Coding Standards(설계 규칙), Git·Worktrees(격리), Graphify(탐색 규칙), Verification Planning(사전 안전성·증거 경로).

## 5. 재개 제안 — 승인 전 실행 금지

관리자 테스트 및 그 사전 dry-run에 다음 제외 인자를 추가하는 안을 제안한다.

```text
-x :now-cm:now-cm-webui:minifyJS
```

이는 GraphQL 오류 처리 테스트에 불필요한 UI 압축을 실행하지 않는 안이다. Gradle 파일이나 UI 산출물은 수정하지 않는다. 승인 후 변경 명령의 dry-run을 먼저 확인하고, 하위 minify task가 남거나 다른 소스 생성이 발견되면 실제 테스트 없이 다시 중단한다.

다만 이 경로로는 UI 압축 결과·배포 UI 패키징은 검증하지 않는다. 이번 GraphQL 격리 테스트 범위와 분리한다.

승인받은 뒤 구현계획에 변경 근거를 반영하고 `hold`를 해제한다. 기존 D1~D4·허용 세 Java 파일·Stage 1~4 범위·최종 승인 게이트는 그대로 유지한다. 중단 상태에서 임의로 대안을 적용하지 않는다.
