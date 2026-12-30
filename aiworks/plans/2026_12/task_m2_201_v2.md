---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_201_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #201 수행계획서 v2 — 1차 모듈 복구 분리

> `m2` · `local/task201` · 담당자 `NowOne` · `HIGH` · Batch 실행 승인 대기

## 1. 승인 범위

[v1](task_m2_201.md)의 Stage 1~2만 1차 작업으로 분리하도록 승인을 받았다. `HIGH`의 최소 3단계에 맞춰 기존 Stage 1을 런타임 복구와 계약 기준선 확보로 나눈다. **이 문서의 Stage 3은 인코더 보정이며, v1의 Stage 3(신규 KDF 저장)과 다르다.** 이번 분리 승인은 실행 승인이 아니다.

## 2. 제외 및 후속

PW-01, 신규 해시 저장 형식, 로그인 성공 후 이관, 인증·영속성·DBML·운영 설정 변경은 모두 제외한다. 이 범위를 넘어야 하면 Batch를 중단한다. 1차 작업이 끝나도 이슈 전체 완료·종료로 처리하지 않는다. [전체 이관 설계 초안](task_m2_201_impl.md)은 후속 계획의 입력으로 남긴다.

## 3. 수락 기준

- `now-cm-passwd`의 정상 빌드 및 기존 테스트가 통과한다. 별도 SLF4J 구현체를 추가하지 않고 최소 소비 런타임의 초기화를 검증한다.
- 기존 정상 SHA-512 결과와 PBKDF2 계산 결과를 유지하면서 논리 버퍼·비교·설정·오류 계약을 회귀 테스트로 고정한다.
- PW-01을 개선한 것으로 보고하지 않는다. 저장 정책의 배포·변경·이관은 하지 않는다.

## 4. 1차 Batch 단계

| 새 Stage | v1 대응 | 결과 |
|---|---|---|
| 1 | Stage 1 중 PW-03 | 모듈 런타임 선언 복구, 기존 Gradle 테스트 성공 |
| 2 | Stage 1 중 PW-07 | 기존 정상값, 오답 및 팩토리 계약을 실행 가능한 회귀로 고정 |
| 3 | Stage 2 | PW-02·PW-04~PW-06·PW-08 수정 및 해당 회귀·인터페이스 문서 |

## 5. 허용 파일 목록

| 분류 | 정확한 범위 |
|---|---|
| Gradle | `now-cm/now-cm-passwd/build.gradle` |
| 운영 Java | `now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/` 아래 `IPasswordEncoder.java`, `PasswordEncoderFactory.java`, `abst/AbstractPasswordEncoder.java`, `impl/PBKDF2PasswordEncoder.java` |
| 테스트 Java | `now-cm/now-cm-passwd/src/test/java/com/nowone/cm/passwd/PasswordEncoderTest.java` |
| 문서 | `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/` 아래 `task_m2_201.md`, `task_m2_201_v2.md`, `task_m2_201_impl.md`, `task_m2_201_impl_v2.md`, `aiworks/working/2026_12/` 아래 `task_m2_201_stage1.md`, `task_m2_201_stage2.md`, `task_m2_201_stage3.md`, `aiworks/report/2026_12/task_m2_201_report.md`(1차 결과, PW-01 미완료 표시) |
| 로컬 증거(커밋 금지) | `.scratch/workflow/state/task_github_201.md`, Gradle 빌드 산출물 및 Worktree에서 생성한 Graphify 산출물 |

## 6. 실행 조건

[1차 구현계획 v2](task_m2_201_impl_v2.md)의 검증·중단 조건을 따른다. 최초 기준선 기록, 단계별 빌드 성공, 허용 파일 목록 준수, 단계 보고 및 커밋이 다음 단계 진입의 전제다. 소스·단계 커밋은 두 계획의 승인이 명시되기 전에는 금지한다. 최종 결과, 통합, Issue 종료는 별도 승인 대상이다.
