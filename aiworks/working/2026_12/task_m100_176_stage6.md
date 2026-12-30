# #176 Stage 6 — 소비 모듈 정적 감사 · 최종 결과보고서 · todo 갱신

- **Issue:** NowOne/now-msa #176 (상위 추적 이슈, 하위 #177~#183) · EVT-04 후속 정리
- **마일스톤 / 브랜치:** `m100` / `local/task176` (기준 커밋 `733f09e46`)
- **현재 상태:** Stage 6 완료. **최종 승인 대기** — `local/devel` 병합, `devel` push, Issue #176 종료는 각각 작업지시자의 명시적 승인이 필요하다.

## 변경 및 D6 결정

| 변경 파일 | 내용 |
| --- | --- |
| `aiworks/working/2026_12/task_m100_176_consumer_audit.md` | **D6:** #182(리스너 빈 등록)와 #183(이력 기록의 요청 컨텍스트 의존)을 **정적 감사**만으로 정리했다. 소비 모듈 소스는 변경하지 않았다. |
| `aiworks/report/2026_12/task_m100_176_report.md` | 최종 결과보고서: Issue 대비 달성 현황, Stage별 결과, D1~D6 결정 기록, 최종 검증, 감사 요약, 남은 위험, 명시적 한계, 승인 절차. |
| `aiworks/todos/2026_12/todo_20261204.md` | `## GitHub #176` 절 추가(기존 절은 유지). |
| `.scratch/workflow/state/task_github_176.md` | `FINAL_REPORT_DRAFTED` / Stage 6 / `mode: BATCH` 로 갱신. 최종 보고·Issue 종료 승인은 `PENDING`. |

- **#182 감사 결과:** concrete 리스너 33개(AM 10·HR 5·SHARE 2·CMS 13·CT 3)가 모두 `on` 을 직접 재정의한다. 등록 누락 후보는 **P0** `AmEntityHashEventListener`(발행 3곳 `DefaultAmEntityHashService.java:78,94,113`), `HrGroupUserEventListener`(발행 2곳 `DefaultHrGroupUserService.java:192,248`), **P1** CMS 13개 전부 미등록(`CmsBeanConfig.java:12-20` 이 통째로 주석), **P2** CT 3개 미등록(`now-ct` 에 `*BeanConfig` 부재). 역방향 불일치로 `ShareConfigEventListener` 는 등록되어 있으나 `ShareConfig.Event` 발행 지점이 0건이다.
- **#183 감사 결과:** `DefaultEventHistoryService.java:32` 의 `CmScopedHelper.ctx()` 조회를 null 검사 없이 `:58-60` 에서 역참조하고 `:52` 의 `requestSeq` 는 1 로 고정된다. 동일 패턴이 `AmEntityHashEventListener:64/90-91`, `HrGroupEventListener:73/99-100`, `HrGroupMetaEventListener:100/135-136`, `HrUserMetaEventListener:60/95-96` 에也存在해 이력 경로 기준 5곳이다. 컨텍스트 소실 경로(요청 필터 밖 실행, `@Async` + `CmRequestContextTaskDecorator` 미적용, 스케줄러·배치 실행)를 기록했다. **정책은 추정하지 않고 선택지만 정리**했다.
- 후속: #182·#183 은 격리 Spring 컨텍스트·단일 스키마 DB 검증이 필요하므로 **별도 태스크로 분리**한다.

## 검증

| 실행 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-cm:now-cm-event:build :now-cm:now-cm-event:javadoc :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 0 | 최종 상태에서 BUILD SUCCESSFUL (8 tasks, up-to-date). Javadoc 오류 0건·경고 0건 유지. |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain --rerun-tasks` | 0 | JUnit XML 집계 **실행 29 / 성공 29 / 실패 0 / 오류 0 / 건너뜀 0** (직접 재실행으로 확인). |
| `git status --porcelain` (Stage 6 착수 전) | 0 | 변경 범위가 허용 목록(보고서·todo·상태 파일)과 선행 감사 문서로 한정됨을 확인. |

- Stage 6 은 **소스 코드를 변경하지 않았다** 따라서 Gradle 결과는 Stage 5 종료 시점의 최종 소스 상태에 대해 재확인한 것이다.
- 소비 모듈 호환성 컴파일(5개 모듈 BUILD SUCCESSFUL)은 Stage 2 검증으로 이미 확보했으며 Stage 6 에서는 재실행하지 않았다.

## 남은 위험 및 다음 단계

- **미실행/미검증:** 실제 발행·커밋·롤백 런타임 동작, 격리 Spring 컨텍스트의 빈 등록·커밋 연동, 비동기 컨텍스트 전파와 이력 저장, 전체 스위트, GenTest, 관리자 서버 테스트, 운영 DB·DDL, Graphify 갱신(허용 파일 밖 산출물 쓰기 회피).
- **후속 태스크 분리:** #182(리스너 등록 대조·커밋 연동 검증), #183(컨텍스트 부재 정책·시퀀스 대체·비동기 전파) 를 각각 별도 수행계획서로 분리한다.
- **다음 단계(승인 대기):** 최종 승인 → `local/devel` 병합 → `devel` push → Issue #176 종료. 각 단계는 별도 명시적 승인 대상이며 이번 Batch 에서 수행하지 않았다.
