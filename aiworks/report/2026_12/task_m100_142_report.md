# #142 최종 결과보고서 — 스코프 컨텍스트의 변경·전파 계약 검토 (F-06)

- Issue: [GitHub #142](https://github.com/NowOne/now-msa/issues/142) (상위 추적 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task142` · Worktree `../wt/task142/now-msa` · 기준 `1a5691d67`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 위험도 `HIGH`
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `graphify`

## 1. 목표와 결과 요약

평가(`docs/evaluation/reports/projects/now-cm-cmm/2026-12-02.md`)에서 F-06으로 확인된 요청 컨텍스트의 가변 상태·전파 경로를 조사해 변경 책임을 문서화하고, 확인된 격리 결함 한 곳만 수정했다.

| 목표                                   | 결과                                                                                             |
| ------------------------------------ | ---------------------------------------------------------------------------------------------- |
| 컨텍스트의 가변 상태와 공유·전파 경로 확인, 변경 책임 문서화  | 달성. `docs/architecture/multi-tenant.md` §9「요청 컨텍스트 계약」추가                                             |
| 문제가 확인되면 필요한 범위만 수정, 단일 스키마 기본 동작 검증 | 달성. 확인된 결함은 배치 로더의 컨텍스트 유실 1곳만 수정. `now-cm-cmm`·`now-cm-multi-tenant`·`ctx()` 무검사 지점은 코드 변경 없음 |
| 운영·다중 스키마 전환 실증 제외                   | 준수. 미검증으로 기록                                                                                   |

## 2. 조사 결과와 교정

### 2.1 확인된 사실

| 구분        | 사실                                                                                      |
| --------- | --------------------------------------------------------------------------------------- |
| 컨텍스트 이원화  | 프로덕션 요청 컨텍스트는 `CmScopedHelper.CTX` 하나. `CmScopeContext`는 프로덕션 호출자 0                     |
| 스키마 변경 권한 | 요청 스레드의 필터 생성·인증·로그인 3곳뿐. `@Async`·배치 워커에서는 변경하지 않음                                     |
| 전파        | `@Async`는 `CmRequestContextTaskDecorator`가 같은 인스턴스를 재바인딩. 배치 로더의 `boundedElastic` 홉만 유실 |
| 폴백        | 컨텍스트 유실 시 resolver는 서버 기본 스키마를 반환. 단일 스키마에서는 결과 동일, 멀티스키마에서만 교차 접근                      |

### 2.2 교정

`GqlBatchLoadHelper`가 자식 조회를 `Schedulers.boundedElastic()`로 넘기기 전에 호출 시점의 요청 컨텍스트를 캡처하고, 워커 스레드에서 `ScopedValue.where(CmScopedHelper.CTX, requestContext)`로 같은 인스턴스를 재바인딩해 조회한다. 컨텍스트가 없으면 기존과 동일하게 그냥 조회한다. 컨텍스트 복사·신규 스레드 모델·스케줄러 변경·공개 시그니처 변경은 없다.

### 2.3 문서화만 하고 코드로 고치지 않은 항목

- `ctx()`가 `null`을 반환하는데 무검사 역참조하는 지점 10곳 → 문서에 목록으로 기록. 6개 모듈에 걸친 가드는 범위 밖
- public `schemaRef`가 `setSchemaId()`의 blank 검증을 우회할 수 있음 → 공개 필드 유지. 프로덕션 사용처 0
- resolver의 `ctx.getSchemaId() == null` 분기가 도달 불가 → 조건 변경은 회귀 위험이 있어 유지
- `CmScopeContext`가 프로덕션 미사용 → 공개 API 호환 위험으로 유지

## 3. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `docs/architecture/multi-tenant.md` | §9 추가, §9~13 → §10~14 재번호화 | `3dedd07a9` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/context/CmRequestContextTest.java` | 신규 84줄 | `3dedd07a9` |
| `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java` | 컨텍스트 캡처·재바인딩 | `289288999` |
| `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelperTest.java` | 전파 회귀 2건 | `289288999` |
| `aiworks/working/2026_12/task_m100_142_stage{1,2,3}.md` | 신규 | 각 Stage 커밋 |
| `aiworks/plans/2026_12/task_m100_142{,_impl}.md`, `aiworks/todos/2026_12/todo_20261202.md` | 신규·갱신 | Stage 3 커밋 |

## 4. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 17s`. JUnit 74건·실패 0·오류 0·건너뜀 0 |
| `:now-cm:now-cm-graphql-controller:test --rerun-tasks` | FAIL(기준선 실패만) | 종료 코드 1. JUnit 21건·실패 7건, 실패는 `GqlSchemaMappingAspectTest` 7건뿐 |
| 기준선 대조 | PASS | GraphQL 모듈 기준선 `19건/7실패`를 Stage 1 변경 stash 후 기준 커밋 `1a5691d67`에서 재현. Stage 2 종료 `21건/7실패`. 신규 실패 0, 실패 ID 동일 |
| `GqlBatchLoadHelperTest` | PASS | 종료 코드 0, 11건·실패 0 |
| `:now-cm:now-cm-cmm:build --dry-run` | PASS | 종료 코드 0. GenTest·생성 태스크 없음 |
| 허용 파일 대조·`git diff --check` | PASS | 허용 목록 외 변경 없음, 공백 오류 없음 |
| Graphify 갱신 | PASS | 종료 코드 0, HTML 미생성 |
| `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, push·merge, Issue 조작, 운영 DDL | NOT_RUN | 금지 동작 |

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안과 §5 허용 파일 목록 | 작업지시자 "#142 수행계획서 v1을 Batch 모드로 승인합니다.", 2026-12-02 |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋 | 작업지시자 "#142 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다", 2026-12-02 |
| Stage 1 | 계약 문서화와 컨텍스트 단위 테스트 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 2 | 배치 로더 컨텍스트 전파 교정 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 3 | 통합 검증·Graphify·보고 | 사전 일괄 승인(수행계획서 v1 §3) |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

직접 승인은 수행계획서·구현계획서 2회이며, Stage 1~3은 사전 일괄 승인으로 처리했다.

## 6. 남은 위험·미검증

- **기존 테스트 실패 7건 잔존**: `now-cm-graphql-controller`의 `GqlSchemaMappingAspectTest` 7건은 Mockito `UnnecessaryStubbingException`이며 기준 커밋에서도 동일하게 실패한다. 이번 작업과 무관하며 모듈 빌드 종료 코드 1의 원인이다.
- **멀티스키마 격리 미검증**: 교정 효과는 단일 스키마에서 관측할 수 없다. 멀티스키마 DB와 `schemaMap` 구성 없이는 교차 테넌트 접근의 실제 발생 여부를 확인할 수 없다.
- **`ctx()` 무검사 10곳**: NPE 가능 지점을 문서화만 했다. 후속 이슈가 필요하다.
- **public `schemaRef`·도달 불가 resolver 분기·미사용 `CmScopeContext`**: 공개 API 호환과 회귀 위험 때문에 유지했다.
- **Caffeine 캐시 로딩 스레드**: `cacheExecutor` 주입 지점이 저장소에 없어 유실 여부를 코드만으로 단정하지 않았다.
- **미검증**: 외부 publish 소비자의 실제 동작, 저장소 전체 빌드, 운영 배포 환경의 동작.

## 7. 최종 판정

Stage 1~3의 수락 기준을 충족했고 신규 테스트 실패·회귀 초과 실패·범위 이탈·미결 설계 결정이 없었다. **PASS**로 기록한다. 멀티스키마 격리 효과와 기존 실패 7건은 미검증·잔여 항목으로 명시한다.

## 8. 다음 승인 요청

1. 최종 결과보고서 승인
2. `local/devel` 통합 및 `devel` push (별도 승인)
3. GitHub #142 종료 (별도 승인)
