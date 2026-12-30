# #133 Stage 3 완료 보고서 — 발행·버전 고정·Route 실행

- Issue: [GitHub #133](https://github.com/NowOne/now-msa/issues/133) — `[UI25D] Stage 7 — now-cms 저장·리비전·미리보기·발행`
- Milestone: `m100`(V1.0.0) · 작업 브랜치: `local/task133`(Worktree `../wt/task133/now-msa`)
- Hyper-Waterfall 상태: `STAGE_IMPLEMENTING`(Stage 3 완료) · Batch 모드(Stage 1~4 사전 일괄 승인)
- 구현 근거: [구현계획서 v1 §2 Stage 3](../../plans/2026_12/task_m100_133_impl.md) · 설계서 v0.5 §18·§22.1·§22.2
- 기준선: Stage 2 최종(5개 모듈 종료 코드 0, 506건 통과)

## 1. 변경 파일 — 주요 소스(main) 변경 0건

| 파일 | 구분 | 내용 |
|---|---|---|
| `now-cms-service-default/.../CmsContentTransactionIntegrationTest.java` | 수정 | 실DB 통합 2건 추가(+라우트 엔티티 등록·라우트 서비스 조립 헬퍼·SCENE 명령 헬퍼) |
| `now-cms-service-default/.../DefaultCmsContentPubEventServiceTest.java` | 수정 | 발행 이벤트 종료 상태 2건 추가, `event()` 헬퍼가 준비한 행을 반환하도록 수정 |

### 주요 소스 변경이 0건인 근거(구현계획서 §2 Stage 3 항목별 확인)

1. **발행 재검증**: 라이브 전환의 유일한 지점은 `DefaultCmsContentService.publishRevision()` 이며, Stage 1 에서 이미 `assertSceneRevisionRunnable()`(SCENE 실행용 완전 검증)이 통합되어 있다. 어워커 경로(`processDue → claimDue → publishClaimed → publishRevision`)에서 검증 실패 예외(`DATA_VALIDATE_ERROR`)는 기존 `catch` 가 `failDue(PUBLISH_FAILED, …)` 로 기록해 `pub_status='FAILED'` 로 종료하고, `publishClaimed` 의 `REQUIRES_NEW` 트랜잭션이 롤백되므로 기존 `live_rev_oid`·서비스중 리비전은 불변이다. `publishNow` 경로도 동일 위임점에서 실패하며 `@Transactional` 롤백으로 이벤트가 PUBLISHED 로 전환되지 않는다.
2. **버전 고정**: 발행은 저장된 리비전 행(`cnt_body`, `body_format='JSON'`)을 재유도 없이 그대로 서비스하며, `live_rev_oid` 가 해당 리비전을 정확히 가리킨다(`repository.publishLiveRevision`). 리비전 직접 add/edit 은 `UNSUPPORTED_OPERATION` 로 차단되어 있어 발행본은 바이트 안정이다.
3. **Route 실행**: 기존 `DefaultCmsRouteService.resolve()` → `cmsContentService.getLiveContent(cntOid)` 가 서비스중 리비전 본문을 반환한다. SCENE 도 동일 경로를 타므로 코드 변경이 필요 없고, 이번 Stage 의 실DB 통합 테스트로 증명했다.
4. **GraphQL 스키마**: 수정 불필요 — 검증 오류는 기존 오류 응답 규약(`DATA_VALIDATE_ERROR`)으로 전달되고, 발행 이벤트 실패 사유는 기존 `error_code`(`PUBLISH_FAILED`) 컬럼에 남는다.

## 2. 추가 테스트가 증명하는 사항

| 테스트 | 증명 |
|---|---|
| `SCENE_발행은_통과본을_고정하고_라우트가_서비스한다`(실DB) | 실행용 검증 통과 SCENE 발행 → `live_rev_oid` 갱신·PUBLISHED 전환 → 라우트 `resolve` 가 **고정 본문을 바이트 그대로** 서비스(버전 고정·바이트 안정) |
| `SCENE_실행_불가_정의는_발행에서_거부되고_기존_서비스본을_유지한다`(실DB) | 1차 발행본 서비스 중 → 실행 불가 초안(작성용만 통과) 2차 리비전 발행 시도 → `DATA_VALIDATE_ERROR` 거부, 기존 `live_rev_oid`·본문·라우트 서빙 유지 |
| `SCENE_실행_불가는_발행_실패로_FAILED를_기록한다`(어워커 경로) | `processDue` 에서 발행(재검증) 실패 → `failDue(PUBLISH_FAILED, …)` 호출 확인 → 이벤트 FAILED 종료 |
| `SCENE_실행_불가는_즉시_발행에서_그대로_실패한다` | `publishNow` 위임에서 검증 오류 전파, PUBLISHED 전환 미발생 |

## 3. 검증 명령과 결과

```bash
./gradlew :now-cms:now-cms-service-default:spotlessApply -q
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test
```

| 시점 | 종료 코드 | 결과 |
|---|---|---|
| 기준선(Stage 2 최종) | 0 | 506건 통과 |
| Stage 3 최종 | 0 | cmm 52 · service-default **318**(+4) · persistence-jpa 36 · graphql-controller 89 · webmvc-server 15 = **510건, 실패 0, 스킵 0** |

- 신규 실패 0 · 기준선 초과 실패 0. `spotlessApply` 는 변경 모듈(service-default) 한정.
- WebUI `dist/*.min.js.map` 재생성 없음(복원 불필요).

## 4. 미실행 항목(NOT_RUN)

| 항목 | 사유 |
|---|---|
| WebUI `dist/` 재생성·관리자 서버 부작용 테스트 | §8 검증 정책상 Batch 검증 제외 |
| GraphQL 스키마(`cms.*.graphqls`) 수정 | 불필요 — 기존 오류 규약·`error_code` 컬럼으로 계약 충족 |
| 발행 Scene 실행 화면 샘플 | Stage 4 범위(`now-admin-mvc-server` `ui25d/**`) |
| `graphify update .` | Stage 4 통합 시점 일괄 실행 예정 |

## 5. 상태 갱신

- `.scratch/workflow/state/task_github_133.md`: `workflow.stage: 3`, Stage 3 검증 결과 행·자동 승인 증거(출처: 사전 일괄 승인(계획서 v1 §6 승인)) 추가. `.scratch` 는 `.gitignore` 대상이라 커밋하지 않는다.
- `aiworks/todos/2026_12/todo_20261201.md`: #133 섹션에 Stage 3 완료 항목 추가.

## 6. 위험·미해결 사항

1. 어워커 `FAILED` 기록의 통합(실DB) 검증은 기존 `CmsPubEventWorkerIntegrationTest` 의 구성을 따르는 mock 프록시 검증으로 대체했다(이벤트 상태 머신은 기존 테스트가 이미 실DB 로 커버). 최종 통합 확인은 Stage 4 회귓값으로 수행한다.
2. `schedule()` 예약 시점에는 실행용 검증을 수행하지 않는다(기존 동작 유지, 예약→발행 시점 재검증이 규격 §22.2의 순서). 실행 불가 정의 예약건은 발행 시점에 FAILED 로 종료됨을 이번 테스트로 고정했다.
3. 다음 단계: Stage 4(통합 회귀·보안 검증·샘플 실행) — 본 보고서의 검증 통과로 Batch 자동 진행 조건(§3.1.2) 충족.
