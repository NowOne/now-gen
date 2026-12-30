# Batch 모드 도입 Stage 1·2 완료보고서

## 1. 작업 식별·승인 상태

- Issue: **없음**(저장소 운영 규칙 변경 작업) · 마일스톤 `m100` · 브랜치 `local/task-batch-mode` (기준 `f0699b948` = `devel` = `origin/devel`)
- Stage: **1~2 / 2** (Stage 1 = 규칙 문서 반영, Stage 2 = 정적 검증·커밋)
- 실행 모드: **BATCH**
  - 계약: `aiworks/plans/2026_11/task_m100_batch_mode.md` front matter (`mode: BATCH`, `batch.approved_stages: 1-2`)
  - 근거 승인: 사용자 「batch 모드 적용해줘」(2026-11-08)
  - **본 작업이 새로 만든 Batch 모드로 자기 자신을 실행한 사례**다.
- 금지 동작 준수: **push·merge·Issue 조작·운영 DDL 없음**. 태스크 브랜치에 커밋만 한다.

## 2. Stage 목표

1. `AGENTS.md` Task Tiering 에 Batch Task 행과 Batch 모드 규칙을 추가한다.
2. Hyper-Waterfall 스킬에 Batch 모드 실행 경로(판정·자동 진행·중단·기록·검증)를 반영한다.
3. Workflow State Manager 에 모드 필드와 Batch 갱신 규칙을 반영한다.
4. 정적 검증으로 참조 무결성·필드 일관성·기본값 안전·소스 무변경을 확인한다.

## 3. 변경 내용 (8개 파일)

| 파일 | 변경 |
| --- | --- |
| `AGENTS.md` | §3 승인 원칙 2·9항, Tier 표에 **Batch Task** 행, **§3.1 Batch 모드(무인 실행 규칙)** 6개 절 신설(3.1.1 설정 지점 4개 층 · 3.1.2 자동 진행 조건 5개 · 3.1.3 금지 동작 · 3.1.4 강제 중단 조건 7개 · 3.1.5 중단 정리·보고 · 3.1.6 안전장치) |
| `.agents/skills/hyper-waterfall/references/batch-mode.md` | **신규** — Batch 모드 상세: 정의·모드 판정·계획서 front matter 규약(`mode`/`batch` 블록)·자동 진행 조건·강제 중단 조건·금지 동작·자동 승인 기록 방법·검증 정책·관련 문서 |
| `.agents/skills/hyper-waterfall/SKILL.md` | §2.1 Batch 모드 요약(모드 판정 3자 일치·자동 진행·강제 중단·금지 동작·검증), §6 참고 링크 |
| `references/state-machine.md` | `STAGE_REVIEW_PENDING → STAGE_APPROVED` 에 Batch 자동 전이 경로 추가 + Batch 주의사항(최종 승인·통합·Issue 종료는 자동 전이 불가) |
| `references/workflow-state-manager.md` | 필드에 `workflow.mode`(기본 `INTERACTIVE`)·`approvals.batch_approval` 추가, **§4.1 Batch 모드 갱신 규칙**, §6 일관성 점검에 모드 확인 추가 |
| `references/task-state-template.md` | 템플릿에 `mode`·`batch_approval` 필드, 재개 체크리스트에 **실행 모드 확인** 추가 |
| `aiworks/plans/2026_11/task_m100_batch_mode.md` | **신규** — 수행계획서(front matter 가 Batch 승인 계약 예시) |
| `aiworks/todos/2026_11/todo_20261108.md` | 본 작업 항목 기록 |

## 4. 설계 요약 (상세는 수행계획서 §3.3 D1~D10)

- **Batch 모드 = 승인 시점을 실행 전으로 옮기는 방식**. 승인 횟수 축소가 아니다. 추정 승인은 여전히 불인정.
- **설정 지점은 4개 층**: ① 정책(AGENTS.md·skill) ② **작업 계약(계획서 front matter — 사용자가 유일하게 설정)** ③ 실행 상태(상태 파일 `workflow.mode`·`approvals.batch_approval`) ④ 추적(Issue 라벨, 선택·판정 근거 아님).
- **판정은 3자 일치 시에만 BATCH**, 기본값은 `INTERACTIVE` → 새 규칙이 기존 작업을 자동 변경하지 않는다.
- 자동 진행의 전제는 **검증 통과**다. 허용 범위 초과·미결 결정·예산 초과 시 자동 중단하며, 대안 조안을 직접 적용하지 않는다.
- **최종 승인·통합·Issue 종료는 Batch 모드로도 자동화하지 않는다**(`final_report`·`issue_close` 는 `PENDING` 유지).

## 5. 검증 결과 (정적 검증, Orchestrator 직접 실행)

| # | 검증 | 결과 | 근거 |
| --- | --- | --- | --- |
| 1 | 참조 무결성 | PASS | `references/batch-mode.md` 존재(6,101 bytes), SKILL.md·state-machine.md·workflow-state-manager.md·AGENTS.md 의 참조 4건 모두 실제 경로를 가리킴 |
| 2 | 필드 일관성 | PASS | `workflow.mode`·`approvals.batch_approval` 가 템플릿·Workflow State Manager·state-machine·수행계획서·상태 파일에서 동일 이름으로 등장 |
| 3 | 절 상호 참조 | PASS | `AGENTS.md` §3.1 과 하위 절 3.1.1~3.1.6 실존 확인(70·74·86·94·101·111·117행) |
| 4 | 기본값 안전 | PASS | `mode: BATCH` front matter 를 가진 계획서는 본 작업 문서(`task_m100_batch_mode.md`) **단 하나**. 기존 계획서는 모두 INTERACTIVE 로 남는다 |
| 5 | 소스 무변경 | PASS | `git status --porcelain` 에 `.java`·`.js`·`.gradle`·`.dbml`·`.graphqls`·`.yml` 없음 |
| 6 | front matter 형식 | PASS | `---` 구분자 + `mode`/`batch` 블록 정상 파싱 가능 |

- **빌드·테스트는 미실행**(소스 코드 변경이 없는 규칙 문서 변경). "미실행"으로 기록한다.
- Graphify 미실행 — 문서·규칙 변경이고 그래프 대상 소스가 없다.

## 6. 변경 파일·커밋

- 커밋: `docs(cms): Batch 모드(사전 일괄 승인 무인 실행) 도입` (8개 파일)
- **push·merge 하지 않음.** Batch 금지 동작이며 통합은 별도 승인 대상이다.

## 7. 위험·미해결

1. **Markdown 지침은 강제 장치가 아니다**(Workflow State Manager §7). Batch 모드의 자동 진행도 실행 에이전트가 지침을 지킬 때만 성립한다. 실행을 강제하려면 CI·훅이 필요하다.
2. **사용자 승인 메시지와 계획서 front matter가 어긋나면** Batch 로 판정하지 않는다. 모호하면 INTERACTIVE 다.
3. **기존 Issue #90·#94·#100 의 상태 파일에는 `mode` 필드가 없다.** 기본값 `INTERACTIVE` 로 해석된다(마이그레이션 불필요).
4. **`skill-router` 는 모드를 모른다.** 위험도 분류와 승인 방식은 별개 축이므로 변경하지 않았다. Router 출력이 Batch 여부를 오인하지 않도록 `references/batch-mode.md` 에 "Router 는 상태 전이 및 승인 부여 권한이 없다" 와 함께 위치감을 명시했다.
5. **`integration-contract.md` 는 무변경.** 금지 동작 규칙으로 충분하다고 판단했다.

## 8. 다음 단계 진입 조건

- 최종 승인 후 **통합**(merge·push)과 Issue 조작은 **별도 사용자 승인**이 필요하다(Batch 금지 동작).
- 다음 작업에서 Batch 모드를 쓰려면: 계획서 front matter 에 `mode: BATCH` + `batch:` 블록을 넣고, 그 계획서를 "batch 모드로 승인"한다고 명시해 승인한다.
