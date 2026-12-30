# Batch 모드(사전 일괄 승인 무인 실행) 도입 최종 결과보고서

## 1. 작업 식별·승인 상태

| 항목 | 값 |
| --- | --- |
| Provider / 프로젝트 | `github` / `NowOne/now-msa` |
| Issue | **없음** — 저장소 운영 규칙 변경 작업 |
| 마일스톤 | `m100` (GitHub `V1.0.0` 대상 규칙) |
| 작업 브랜치 | `local/task-batch-mode` (기준 `f0699b948` = `devel` = `origin/devel`) — **push 하지 않음** |
| 작업 유형 / 위험도 | `DOCUMENTATION` + `ARCHITECTURE` / `MEDIUM` |
| Task Tiering | **Batch Task (MEDIUM)** — §3.1 Batch 모드, 사전 일괄 승인 1회 |
| 실행 모드 | `BATCH` — 본 작업이 자기 기능으로 실행됨 |
| 승인 이력 | 사용자 「batch 모드 적용해줘」(2026-11-08) → 수행계획 front matter `mode: BATCH`·`approved_stages: 1-2` → Stage 1~2 **자동 승인** → **최종 승인 대기** |
| 통합 상태 | **미merge · 미push** (Batch 금지 동작) |

## 2. 결과 요약

저장소 운영 규칙에 **Batch 모드**를 도입했다. 승인 횟수를 줄이는 방식이 아니라 **승인 시점을 실행 전으로 옮기는 방식**이다. 작업지시자가 계획서 front matter 에 Stage 범위·예산·금지 동작을 명시해 사전 승인하면, 그 범위 안에서 에이전트가 검증 통과를 전제로 다음 Stage 로 자동 진행한다.

**추정 승인은 여전히 인정되지 않으며**, 최종 승인·통합·Issue 종료는 Batch 모드로도 사용자 승인이 필요하다.

## 3. Batch 모드 설정 지점 (사용자 질문에 대한 답)

| 층 | 위치 | 작성 주체 | 판정 근거 |
| --- | --- | --- | --- |
| ① 정책 | `AGENTS.md` §3.1 · `.agents/skills/hyper-waterfall/references/batch-mode.md` | 저장소 | ✕ |
| ② **작업 계약** | `aiworks/plans/yyyy_mm/task_m{N}_{issue}.md` front matter 의 `mode: BATCH` + `batch:` 블록 | **작업지시자 — 유일하게 설정하는 지점** | **○** |
| ③ 실행 상태 | `.scratch/workflow/state/task_{provider}_{issue}.md` 의 `workflow.mode` + `approvals.batch_approval` | 실행 에이전트 | **○** |
| ④ 추적(선택) | Issue 라벨 `mode:batch` 또는 코멘트 | 작업지시자 | ✕ (검색성용) |

**모드 판정은 ②와 ③의 3자 일치 시에만 BATCH**다 (`mode: BATCH` + `workflow.mode: BATCH` + `approvals.batch_approval: APPROVED`). 하나라도 없거나 front matter 가 없으면 **INTERACTIVE**(기본값)로 실행한다.

사용 절차는 3단계다.
1. 계획서 front matter 에 `mode: BATCH` 와 `batch:` 블록(승인 Stage 범위·scope·예산·금지 동작)을 적는다.
2. 그 계획서를 **"batch 모드로 승인한다"** 고 명시해 승인한다 — 이 승인 문장이 곧 사전 일괄 승인의 근거다.
3. 실행 에이전트가 상태 파일을 `BATCH` 로 세팅하고 자동 진행한다. 다음 세션이 재개해도 상태 파일에서 동일하게 판정된다.

예시 front matter:
```yaml
---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_11/task_m100_101.md §5 허용 파일 목록'
  budget: { max_minutes: 120, max_files: 30, max_commits: 6 }
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---
```

## 4. Batch 모드 규칙 요약

**자동 진행 조건(5개, 모두 만족 시)** — ① 승인 범위가 현재 Stage 를 포함 ② Stage 커밋 생성 ③ 검증 종료 코드 0 · 신규 실패 0 · 회귀 기준선 초과 실패 0 ④ 변경 파일이 허용 목록 이내 ⑤ 강제 중단 조건 미해당

**강제 중단 조건(7개)** — ① 검증 실패 ② 허용 범위 밖 변경 필요 ③ **미결 설계 결정 발생(추정 금지)** ④ 예산 초과 ⑤ 파괴적 조작 필요 ⑥ 외부 시스템 연동 필요 ⑦ 사용자 미커밋 변경 충돌. 중단 시 대안 조안을 적용하지 않고 `BLOCKED` hold 로 기록한다.

**금지 동작** — push·merge·브랜치 삭제·파괴 git·Issue 조작·운영 DDL·파일 삭제·의존성 변경

**미自动化으로 남긴 것** — 최종 승인·통합(merge·push)·Issue 종료. `approvals.final_report`·`approvals.issue_close` 은 Batch 모드에서도 `PENDING` 을 유지한다.

**검증 정책** — 자동 진행의 전제는 결정적·검증 가능해야 한다. 부작용이 있는 명령(예: `now-cm-webui` `dist/` 를 재생성하는 관리자 서버 테스트)은 Batch 검증에서 제외하고 "미실행"으로 명시한다.

## 5. 수락 조건 충족 현황 (수행계획 §6 의 9개)

| # | 수락 조건 | 충족 | 근거 |
| --- | --- | --- | --- |
| 1 | Tier 행 + §3.1 6개 절 | ✅ | `AGENTS.md` 68행(Tier 행) · 70~123행(§3.1 및 하위 6절) |
| 2 | `batch-mode.md` 존재 + 4개 파일이 참조 | ✅ | 신규 파일 6,101 bytes, 참조 grep 4건 유효 |
| 3 | 템플릿에 `workflow.mode`·`approvals.batch_approval` + Batch 갱신 규칙 | ✅ | `task-state-template.md` YAML + `workflow-state-manager.md` §2·§4.1·§6 |
| 4 | **기본값이 INTERACTIVE** | ✅ | front matter `mode: BATCH` 를 가진 계획서는 본 작업 문서 1건뿐. 기존 계획서는 전부 INTERACTIVE |
| 5 | 자동 진행은 검증 통과가 전제 · 자동 중단 | ✅ | `batch-mode.md` §4·§5, `state-machine.md` Batch 전이 행 |
| 6 | 최종 승인·통합·Issue 종료는 자동화 금지 | ✅ | `workflow-state-manager.md` §4.1 마지막 항목, `state-machine.md` Batch 주의사항 |
| 7 | 상호 참조 유효 | ✅ | 절 번호 실존 확인(3.1.1~3.1.6) |
| 8 | **소스 코드 무변경** | ✅ | `git status` 에 소스 확장자 0건 |
| 9 | 기존 승인 원칙과 모순 없음 | ✅ | "추정 승인 불인정"(§3-7)·"승인 게이트 우회 불가"(§3-8)를 Batch 규칙이 그대로 유지. Batch 는 게이트를 우회하지 않고 **앞당기는** 방식 |

## 6. 변경 파일·커밋

| 파일 | 상태 |
| --- | --- |
| `AGENTS.md` | 수정 — Tier 행 + §3.1 |
| `.agents/skills/hyper-waterfall/references/batch-mode.md` | **신규** |
| `.agents/skills/hyper-waterfall/SKILL.md` | 수정 — §2.1 · §6 |
| `.agents/skills/hyper-waterfall/references/state-machine.md` | 수정 — Batch 전이 경로 |
| `.agents/skills/hyper-waterfall/references/workflow-state-manager.md` | 수정 — 필드·§4.1·§6 |
| `.agents/skills/hyper-waterfall/references/task-state-template.md` | 수정 — 필드·체크리스트 |
| `aiworks/plans/2026_11/task_m100_batch_mode.md` | **신규** — 수행계획서(front matter 가 Batch 계약 예시) |
| `aiworks/working/2026_11/task_m100_batch_mode_stage1.md` | **신규** — 단계 보고서 |
| `aiworks/report/2026_11/task_m100_batch_mode_report.md` | **신규** — 본 보고서 |
| `aiworks/todos/2026_11/todo_20261108.md` | 수정 — 항목 기록 |

- 커밋 1건 (브랜치 `local/task-batch-mode`). **push·merge 없음.**

## 7. 검증 결과

- 정적 검증 6개 항목 **전부 PASS**(참조 무결성 · 필드 일관성 · 절 상호 참조 · 기본값 안전 · 소스 무변경 · front matter 형식)
- **빌드·테스트 미실행** — 소스 코드 변경이 없는 규칙 문서 변경. "미실행"으로 기록한다.
- **Graphify 미실행** — 문서·규칙 변경이고 그래프 대상 소스가 없다.

## 8. 잔여 위험·미해결

1. **Markdown 지침은 강제 장치가 아니다.** Batch 자동 진행도 실행 에이전트가 지침을 지킬 때만 성립한다. 하드 강제가 필요하면 CI·훅이 필요하다.
2. **승인 메시지와 front matter 불일치 시 BATCH 로 판정하지 않는다.** 모호하면 INTERACTIVE 다.
3. **기존 상태 파일에 `mode` 필드가 없다.** 기본값 `INTERACTIVE` 로 해석되므로 마이그레이션은 불필요하다.
4. **`skill-router` 는 모드를 모른다.** 위험도 축과 승인 방식 축은 별개라 변경하지 않았다.
5. **Batch 는 "무검증"이 아니다.** 자동 진행은 검증 통과가 전제이며, 검증이 비결정적인 명령은 대상에서 제외한다. 제외된 항목은 반드시 "미실행"으로 남긴다.

## 9. 인수인계 — 다음 작업에서 Batch 모드 쓰기

1. Issue 를 정하고 브랜치를 만든다.
2. 수행계획서 front matter 에 `mode: BATCH` + `batch:` 블록을 넣는다(`approved_stages` 는 승인할 Stage 구간, `scope` 는 허용 파일 목록이 있는 절, `budget` 은 상한).
3. **"이 계획서를 batch 모드로 승인한다"** 고 명시해 승인한다.
4. 실행 에이전트가 상태 파일을 `workflow.mode: BATCH`·`approvals.batch_approval: APPROVED` 로 세팅하고 자동 진행한다.
5. 자동 승인으로 처리된 Stage 는 최종 보고서에서 **자동 승인 목록과 직접 승인 목록을 구분**해 확인한다.

## 10. 통합 결과

- **최종 승인 완료**(2026-11-08, 사용자 「승인」) — 본 보고서와 Stage 1·2 보고서를 승인받았다.
- **통합 완료** — `local/task-batch-mode` → `local/devel` 병합(`61102a1c4`) → `devel` 병합·`origin/devel` push. 통합은 Batch 금지 동작이므로 **사용자 승인 후에만** 수행했다.
- **Issue 조작 없음** — 대응 Issue 가 없고 Batch 금지 동작이므로 Issue 생성·코멘트·종료를 하지 않았다. 필요하면 별도 승인으로 진행한다.
- **Batch 모드 최종 승인 기록** — `approvals.final_report` 은 사용자 명시 승인(`승인`), `approvals.issue_close` 는 해당 없음으로 `PENDING` 유지. 자동 승인으로 처리된 Stage 는 Stage 1·2 이며 근거는 계획서 front matter `batch.approved_stages: 1-2` + 사용자 「batch 모드 적용해줘」 승인이다.
