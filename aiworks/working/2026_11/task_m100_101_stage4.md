# #101 Stage 4 완료보고서 — 회귀 검증 · 문서 현행화 · 최종 결과보고서

## 1. 작업 식별

- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / [#101](https://github.com/NowOne/now-msa/issues/101)
- 마일스톤: `m100` / 작업 브랜치: `local/task101`
- Workflow 상태: `STAGE_IMPLEMENTING` (stage 4) → 완료 후 최종 승인 대기
- 실행 모드: **BATCH** — Stage 4 승인 출처: **사전 일괄 승인(계획서 v1 §5)**

## 2. 실행한 검증 (회귀)

환경 접두사: `JAVA_HOME=C:\dev\jdk\jdk25` · `GRADLE_USER_HOME=C:\gh2` · `-I fix-agent.init.gradle` · `--offline --no-daemon` · `jvmargs -Xmx640m`

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | 0 | **205 tests / failures 0 / errors 0** |

| 모듈 | 착수 기준선 | Stage 1 | Stage 2 | Stage 3 | Stage 4 |
| --- | ---: | ---: | ---: | ---: | ---: |
| cmm | 16 | 18 | 18 | 18 | 18 |
| persistence-jpa | 23 | 27 | 27 | 27 | 27 |
| service-default | 98 | 106 | 114 | 114 | 114 |
| graphql-controller | 26 | 26 | 26 | 36 | 36 |
| inter-default | 10 | 10 | 10 | 10 | 10 |
| **합계** | **173** | **187** | **195** | **205** | **205** |

- 기준선 초과 실패 **0건**, 신규 테스트 실패 **0건** → AC20 충족.

### 미실행 검증

| 항목 | 사유 |
| --- | --- |
| `spotlessCheck` / `spotlessApply` | palantir formatter jar 부재 + 내부 Nexus 도달 불가. **CI 형식 게이트 미검증** |
| `:now-mvc-server:now-admin-mvc-server:test` | `now-cm-webui` `dist/js/nowjs.*.min.js` 8개 재생성(허용 범위 밖 파일 변경, Batch 금지 동작). `CmsGraphqlSchemaTest` 는 #102~#106 operation 부재로 잔존 실패 |
| `:now-cm:now-cm-gen:test`, 루트 `build`/`test` | 소스 덮어씀 금지 |
| `graphify update .` | **Graphify 미설치**(`graphify` 명령 없음, `graphify-out/` 없음). AGENTS.md §9 에 따라 설치/실행 불가 보고 |

## 3. 문서 현행화

- `now-cms/GLOSSARY.md` §5.3.6 **신규** — "#101 구현 기준" 추가: 규칙·전이 맵 SSOT, 수동 operation 5종의 실제 구현 위치, 스케줄 키 이중 차단, 워커 트랜잭션 경계(`claimDue`/`publishClaimed`/`failDue` 독립 트랜잭션), `retry_count` 증가 조건, `published_user`(워커 경로 null), 워커 활성화 방식(프로퍼티 런타임 게이트), stale `RUNNING` 정책, 멀티테넌트 조립의 미검증 범위.
- §5.3·§5.3.1~§5.3.5 의 **규칙 본문은 변경하지 않았다**(규칙을 구현에 뒤집어쓰지 않음).
- `aiworks/plans/2026_11/task_m100_101_impl.md` — §4 검증 실행 환경 확정 기록, §3 잔여 위험 R7 추가.
- `aiworks/report/2026_11/task_m100_101_report.md` — 최종 결과보고서 작성.
- `aiworks/todos/2026_11/todo_20261108.md` — #101 행 갱신.

## 4. 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/GLOSSARY.md` | §5.3.6 추가 |
| `aiworks/working/2026_11/task_m100_101_stage4.md` | 본 문서 |
| `aiworks/report/2026_11/task_m100_101_report.md` | 최종 결과보고서 |
| `aiworks/todos/2026_11/todo_20261108.md` | #101 행 갱신 |

소스 변경 없음(Stage 1~3 산출물 유지).

## 5. 승인 기록 (Batch 자동 승인 + 직접 승인 구분 — `references/batch-mode.md` §7)

| Stage | 승인 종류 | 승인 출처 |
| --- | --- | --- |
| 수행계획서 v1 | 직접 승인 | 사용자 메시지 `승인` (2026-11-08) |
| Batch 사전 일괄 승인(Stage 1~4) | 직접 승인 | 사용자 확인 응답 `batch 모드로 승인 (권장)` (2026-11-08) |
| Stage 1 | **자동 승인** | 사전 일괄 승인(계획서 v1 §5) |
| Stage 2 | **자동 승인** | 사전 일괄 승인(계획서 v1 §5) |
| Stage 3 | **자동 승인** | 사전 일괄 승인(계획서 v1 §5) |
| Stage 4 | **자동 승인** | 사전 일괄 승인(계획서 v1 §5) |
| 최종 승인 · 통합(merge/push) · Issue 종료 | **미승인 — 사용자 승인 대기** | - |

## 6. 다음 단계

최종 결과보고서 승인 → 작업지시자 승인 범위 내 로컬 통합(`local/task101` → `local/devel`) → `devel` push → Issue 종료는 각각 별도 승인 대상.
