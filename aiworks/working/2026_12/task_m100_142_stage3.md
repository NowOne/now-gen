# #142 Stage 3 완료보고서 — 통합 검증·Graphify·최종 결과

- Issue: [GitHub #142](https://github.com/NowOne/now-msa/issues/142) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task142` · Worktree `../wt/task142/now-msa` · 기준 `1a5691d67`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 사전 일괄 승인(수행계획서 v1 §3, 구현계획서 v1)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `graphify`

## 1. 변경 범위 전체

| 종류 | 파일 | 커밋 |
|---|---|---|
| 문서 | `docs/architecture/multi-tenant.md` | `3dedd07a9` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/context/CmRequestContextTest.java` (신규) | `3dedd07a9` |
| 소스 | `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java` | `289288999` |
| 테스트 | `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelperTest.java` | `289288999` |
| 보고 | `aiworks/working/2026_12/task_m100_142_stage{1,2,3}.md` | 각 Stage 커밋 |

`now-cm-cmm` 운영 소스, `now-cm-multi-tenant`, `now-inter`·`now-am`·`now-hr`·`now-share`의 `ctx()` 무검사 지점, 공개 필드·시그니처는 변경하지 않았다.

## 2. 통합 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 17s`. JUnit 74건·실패 0·오류 0·건너뜀 0 |
| `:now-cm:now-cm-graphql-controller:test --rerun-tasks` | FAIL(기준선 실패만) | 종료 코드 1. JUnit 21건·실패 7건. 실패 7건 전부 `GqlSchemaMappingAspectTest`의 Mockito `UnnecessaryStubbingException` |
| 회귀 기준선 대조 | PASS | GraphQL 모듈 기준선 `19건/7실패`(기준 커밋 `1a5691d67`에서 Stage 1 변경을 모두 stash해 재현) → Stage 2 종료 `21건/7실패`. 신규 실패 0건, 실패 테스트 ID 동일 |
| `now-cm-cmm` 기준선 대조 | PASS | 착수 `68건/0실패` → Stage 1 `74건/0실패` → Stage 3 `74건/0실패`. 신규 6건은 `CmRequestContextTest` |
| `GqlBatchLoadHelperTest` | PASS | 종료 코드 0, 11건·실패 0 (기존 9건 + 전파 회귀 2건) |
| `:now-cm:now-cm-cmm:build --dry-run` | PASS | 종료 코드 0. GenTest·생성 태스크 없음 |
| 허용 파일 대조 | PASS | `git status --porcelain`에서 Stage 3에서 커밋할 계획서 2개만 남음. `build/` 산출물 미표시 |
| `git diff --check` | PASS | 공백 오류 없음 |
| Graphify 갱신 | PASS | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 0. `graphify-out/graph.json`·`GRAPH_REPORT.md` 갱신, HTML 미생성 |
| 금지 동작 | NOT_RUN | `:now-cm:now-cm-gen:test`, `spotlessApply`, 저장소 전체 `build`, `git push`·`merge`, Issue 조작, 운영 DDL·운영 DB 접근 |

`graphify-out/`은 `.gitignore` 대상이므로 커밋 대상이 아니다. 구현계획서 §3의 승인 항목에 따라 해당 디렉터리에 자동 생성된 로컬 메타데이터·캐시 파일을 허용했고 커밋하지 않았다.

## 3. 해결된 문제

- **배치 로더의 컨텍스트 유실 교정**: `GqlBatchLoadHelper`가 자식 조회를 `Schedulers.boundedElastic()`로 넘기면서 `ScopedValue`가 유실되던 경로를 막았다. 호출 시점의 요청 컨텍스트를 캡처해 워커 스레드에서 같은 인스턴스로 재바인딩한다. 컨텍스트가 없으면 기존과 동일하게 그냥 조회한다. 컨텍스트 복사·신규 스레드 모델·스케줄러 변경·시그니처 변경은 없다.
- **계약 문서화**: `docs/architecture/multi-tenant.md`에 §9「요청 컨텍스트 계약」을 추가하고 이후 절을 재번호화했다. 프로덕션에서 쓰이는 컨텍스트 표면, 스키마를 바꿀 수 있는 세 지점, `@Async` 재바인딩의 인스턴스 공유와 그에 따른 금지 사항, 컨텍스트 유실 시 기본 스키마 폴백의 의미, `ctx()`의 null 계약과 무검사 역참조 지점 10곳, public `schemaRef`와 도달 불가 resolver 분기의 취급을 명시했다.
- **회귀 테스트**: `CmRequestContextTest` 6건으로 컨텍스트 단위 계약을, `GqlBatchLoadHelperTest` 2건으로 컨텍스트 전파와 미바인딩 동작을 고정했다.

## 4. 남은 위험과 미검증 항목

- **기존 테스트 실패 7건 잔존**: `now-cm-graphql-controller`의 `GqlSchemaMappingAspectTest` 7건은 Mockito `UnnecessaryStubbingException`이며 기준 커밋 `1a5691d67`에서도 동일하게 실패한다. 이번 작업과 무관한 기존 실패이며 원인과 수정은 별도 작업 대상이다. 모듈 빌드 명령은 이 때문에 종료 코드 1을 반환한다.
- **무검사 `ctx()` 10곳 그대로**: `NullPointerException` 가능 지점을 문서에 기록했을 뿐 코드는 고치지 않았다. 6개 모듈에 걸친 가드는 이번 범위 밖이며 후속 이슈가 필요하다.
- **public `schemaRef` 그대로**: `setSchemaId()`의 blank 검증을 우회할 수 있으나 현재 프로덕션 사용처가 없다. 공개 필드를 유지했다.
- **도달 불가 resolver 분기 그대로**: 조건을 바꾸면 `NO_SCHEMA` 바인딩에서 반환값이 달라져 회귀 위험이 있어 코드 변경을 하지 않았다.
- **멀티스키마 격리 미검증**: 교정 효과는 단일 스키마에서 관측할 수 없다. 멀티스키마 데이터베이스와 `schemaMap` 구성 없이는 교차 테넌트 접근의 실제 발생 여부를 확인할 수 없다.
- **Caffeine 캐시 로딩 스레드 미확인**: `cacheExecutor` 주입 지점이 저장소에 없어 해당 경로의 유실 여부는 코드만으로 단정하지 않았다.
- **미사용 `CmScopeContext` 표면**: 프로덕션 호출자가 없으나 공개 API이므로 삭제하지 않았다.

## 5. 승인 상태와 다음 단계

- Stage 1~3은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`)으로 처리했다.
- 최종 결과보고서 승인을 요청한다. 승인 후 `local/devel` 통합, `devel` push, GitHub #142 종료는 각각 별도 승인 대상이다.
