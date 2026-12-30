---
mode: BATCH
batch:
  approved_stages: 1-2
  scope: 'aiworks/plans/2026_11/task_m100_batch_mode.md §5 허용 파일 목록'
  budget:
    max_minutes: 60
    max_files: 10
    max_commits: 2
  forbidden: 'push · merge · Issue 조작 · 운영 DDL'
---

# Batch 모드(사전 일괄 승인 무인 실행) 도입 수행계획서

## 1. 작업 식별 및 승인 범위

- 버전: v1 / 작성일: 2026-11-08
- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / **Issue 없음**(저장소 운영 규칙 변경 작업)
- 작업 브랜치: `local/task-batch-mode` (**신규 생성함**, 기준 `f0699b948` = `devel` = `origin/devel`)
  - 브랜치 명명은 `local/task{issue}` 규칙에서 벗어난다. 대응 Issue 가 없어 작업 식별자로 `batch-mode` 를 사용했다.
  - 로컬 전용. 원격 push 하지 않는다.
- 시스템 날짜: `2026-11-08` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261108`
- 작업 유형 / 위험도: `DOCUMENTATION` + `ARCHITECTURE` / `MEDIUM`
  - 근거: 소스 코드는 건드리지 않고 저장소 운영 규칙·워크플로 상태 관리 규칙만 변경한다. 다만 **승인 게이트 의미가 달라지는** 규칙 변경이므로 `MEDIUM` 이상으로 본다.
- Task Tiering: **Batch Task (MEDIUM)** — §3.1 Batch 모드에 따라 **사전 일괄 승인 1회**로 진행한다.
- 현재 모드: `BATCH`. 이 문서의 front matter(`mode: BATCH` + `batch:` 블록) 가 사전 일괄 승인 계약이며, 작업지시자의 「batch 모드 적용해줘」 승인(2026-11-08) 을 근거로 한다.
  - 자동 승인 범위: Stage 1~2 (문서·규칙 작성 + 일관성 검증·커밋)
  - **제외**: push · merge · Issue 조작 · 운영 DDL — `AGENTS.md` §3.1.3 금지 동작
  - **최종 승인·통합·Issue 종료는 Batch 모드로도 별도 사용자 승인이 필요하다.**
- 이번 사용자 지시의 허용 범위: Batch 모드 규칙을 저장소에 반영하고 커밋까지. **소스 코드 변경·push·merge·Issue 조작은 허용되지 않았다.**

## 2. 재개 여부 및 기존 작업 보호

- 신규 작업이다. 기존 상태 파일은 `task_github_90.md` · `task_github_94.md` · `task_github_100.md` 이며 **건드리지 않는다**. 본 작업의 상태는 `task_github_batch_mode.md` 로 신규 작성한다.
- `devel` 브랜치의 작업 트리는 깨끗했다. 사용자 미커밋 변경은 없다.

## 3. 목표와 변경안

### 3.1 목표

저장소 운영 규칙에 **Batch 모드**를 도입한다. 승인 횟수를 줄이는 것이 아니라 **승인 시점을 실행 전으로 옮기는 방식**으로, 작업지시자가 Stage 범위를 명시해 사전 승인하면 그 범위에서만 에이전트가 자동 진행한다. **추정 승인은 여전히 인정되지 않는다.**

### 3.2 확인한 현재 상태

| 대상 | 현재 상태 |
| --- | --- |
| `AGENTS.md` §3 | Task Tiering 3행(Light·Standard·Full) + 승인 원칙 8항. 승인 게이트는 Stage별 사용자 승인이 전제 |
| `.agents/skills/hyper-waterfall/SKILL.md` | §2 게이트 — "사용자 승인 없이 다음 단계로 이동하지 않는다". Batch 경로 없음 |
| `references/state-machine.md` | `STAGE_REVIEW_PENDING → STAGE_APPROVED` 전이의 전제 조건이 "작업지시자의 해당 단계 명시적 승인" 으로 단일 |
| `references/workflow-state-manager.md` | `workflow`·`approvals` 필드에 모드·일괄 승인 개념 없음. `current_stage` 는 현재 단계에만 적용 |
| `references/task-state-template.md` | 상태 파일 템플릿에 모드 필드 없음 |
| `references/integration-contract.md` | 통합(merge·push) 계약 — Batch 금지 동작과 정합 확인 대상 |

### 3.3 설계 결정

| # | 설계 지점 | 결정 | 근거 |
| --- | --- | --- | --- |
| D1 | Batch 모드 도입 위치 | Task Tiering 표에 **4번째 행(Batch Task)** 을 추가하고, §3.1 에 상세 규칙을 둔다 | 위험도 축(표)과 승인 방식 축(§3.1)을 분리하면 기존 3행이 훼손되지 않는다 |
| D2 | 모드 설정 지점 | **4개 층**: ① 정책(AGENTS.md·skill) ② 작업 계약(계획서 front matter) ③ 실행 상태(상태 파일) ④ 추적(Issue 라벨, 선택) | 사용자가 유일하게 설정하는 지점은 ②여야 한다. ③은 에이전트가 기록하는 런타임 스위치, ④는 검색성용이며 판정 근거가 아니다 |
| D3 | 판정 규칙 | `mode: BATCH` + `workflow.mode: BATCH` + `approvals.batch_approval: APPROVED` **3자 일치 시에만** BATCH. 하나라도 없으면 INTERACTIVE(기본값) | 기본값을 INTERACTIVE 로 두어 새 규칙이 기존 작업을 자동 변경하지 않게 한다 |
| D4 | 자동 승인 전이 | `state-machine.md` 에 `STAGE_REVIEW_PENDING → STAGE_APPROVED` 의 Batch 경로를 추가한다. 전제 조건 5개(범위 포함·커밋 생성·검증 통과·허용 파일 이내·중단 조건 미해당) | 검증 통과를 자동 진행의 전제로 삼아야 "무인"이 "무검증"이 되지 않는다 |
| D5 | 강제 중단 | 7개 조건. 판단 없이 중단하고 `BLOCKED` hold 로 기록한다. **대안 조안을 직접 적용하지 않는다** | 자동 진행 중의 미결 판단은 오염이 크다. 중단은 안전한 종료다 |
| D6 | 금지 동작 | push·merge·브랜치 삭제·파괴 git·Issue 조작·운영 DDL·파일 삭제·의존성 변경 | 통합과 Issue 종료는 되돌리기 어렵고 외부 영향이 크다 |
| D7 | 자동 승인 기록 | 승인 증거 표에 출처를 `사전 일괄 승인(계획서 vN §M 승인)` 으로 기록하고, 자동 승인 Stage 목록과 직접 승인 Stage 목록을 분리한다 | 추적 가능성. 상태 문서 자체가 승인 증거가 아니라는 기존 원칙과 양립 |
| D8 | 최종 승인은 자동화 금지 | `approvals.final_report` · `approvals.issue_close` 은 Batch 모드에서도 `PENDING` 을 유지한다 | 승인 게이트를 "우회"하는 것이 아니라 "앞당기는" 것만 허용한다 |
| D9 | 검증 정책 | Batch 자동 진행은 결정적·검증 가능해야 한다. 부작용이 있는 명령(예: `dist/` 재생성하는 관리자 서버 테스트)은 제외하고 "미실행"으로 명시 | 검증 없는 자동 진행은 회귀를 놓친다 |
| D10 | 검증 수단 | 일관성 검증은 **정적 검사**(링크 대상 존재·필드명 일치·조항 상호참조) 로 수행한다. 본 변경은 문서·규칙 파일이라 빌드·테스트 대상이 아니다 | 소스 변경이 없으므로 컴파일·테스트는 무의미하다 |

## 4. 확인한 기준 문서

- `AGENTS.md` §3 승인 원칙 · Task Tiering · §8 Git·Issue 워크플로우
- `.agents/skills/hyper-waterfall/SKILL.md` + `references/state-machine.md` · `workflow-state-manager.md` · `task-state-template.md` · `issue-provider.md`
- `.agents/skills/skill-router/SKILL.md` (승인 게이트는 skill 이 우회할 수 없음)

## 5. 예상 영향 범위와 제외 범위

### 5.1 영향 범위 (8개 파일)

| 파일 | 변경 내용 |
| --- | --- |
| `AGENTS.md` | §3 Tier 표에 Batch Task 행 추가, §3.1 Batch 모드 규칙 6개 절 신설, 승인 원칙 2·9항 |
| `.agents/skills/hyper-waterfall/SKILL.md` | §2.1 Batch 모드 요약 추가, §6 참고 링크 |
| `.agents/skills/hyper-waterfall/references/batch-mode.md` | **신규** — Batch 모드 상세 규칙(모드 판정·front matter 규약·자동 진행·중단·금지·기록·검증) |
| `.agents/skills/hyper-waterfall/references/state-machine.md` | Batch 자동 승인 전이 경로 + Batch 관련 주의사항 |
| `.agents/skills/hyper-waterfall/references/workflow-state-manager.md` | `workflow.mode`·`approvals.batch_approval` 필드, §4.1 Batch 갱신 규칙, §6 일관성 점검 |
| `.agents/skills/hyper-waterfall/references/task-state-template.md` | 템플릿에 `mode`·`batch_approval` 필드, 재개 체크리스트에 모드 확인 |
| `aiworks/plans/2026_11/task_m100_batch_mode.md` | **신규** — 본 수행계획서(front matter 가 Batch 계약 예시) |
| `aiworks/todos/2026_11/todo_20261108.md` | 본 작업 항목 기록 |

### 5.2 제외 범위

- **소스 코드 변경** — Java·JS·Gradle·DBML 전부
- **기존 Issue #90·#94·#100 의 상태 파일과 산출물**
- `skill-router` 의 위험도 정책 변경 — Batch 는 승인 방식 축이므로 위험도 분류와 무관하다
- `integration-contract.md` 변경 — 금지 동작으로 충분히 규율된다
- push · merge · Issue 생성·코멘트·종료 · 태그 · 브랜치 삭제

## 6. 수락 조건

1. `AGENTS.md` 의 Task Tiering 에 Batch Task 행이 있고, §3.1 에 설정 지점·자동 진행 조건·금지 동작·강제 중단 조건·중단 정리·안전장치가 모두 기술되어 있다.
2. `references/batch-mode.md` 가 존재하고, SKILL.md·state-machine.md·workflow-state-manager.md·task-state-template.md 가 이를 참조한다.
3. 상태 파일 템플릿에 `workflow.mode` 와 `approvals.batch_approval` 이 있고, Workflow State Manager 규칙에 Batch 갱신 규칙과 모드 판정이 반영되어 있다.
4. **기본값이 INTERACTIVE** 다. front matter 가 없거나 `mode` 가 `BATCH` 가 아닌 계획서는 Stage마다 사용자 승인을 받는다.
5. **자동 진행은 검증 통과가 전제**다. 허용 범위 초과·미결 결정·예산 초과 시 자동으로 중단한다.
6. **최종 승인·통합·Issue 종료는 Batch 모드에서도 사용자 명시 승인**이 필요하다.
7. 조항 상호 참조가 유효하다(참조 파일·절 번호가 실제 존재).
8. **소스 코드는 변경되지 않았다.**
9. `AGENTS.md` 의 승인 원칙 "추정 승인은 인정하지 않는다" 와 "승인 게이트를 우회할 수 없다" 가 Batch 규칙과 모순되지 않는다.

## 7. 검증 경로 (현재 미실행)

| 주장 | 검증 방법 | 판정 |
| --- | --- | --- |
| 참조 무결성 | `references/batch-mode.md` 존재, SKILL.md 의 링크가 실제 파일을 가리킴 | grep |
| 필드 일관성 | `workflow.mode`·`approvals.batch_approval` 가 템플릿·규칙·state-machine 에 동일 이름으로 등장 | grep |
| 절 상호 참조 | `AGENTS.md` §3.1 과 skill 참조가 실제 존재하는 절을 가리킴 | grep |
| 기본값 안전 | front matter 없는 기존 계획서에 `mode: BATCH` 가 없음을 확인 | grep |
| 소스 무변경 | `git diff --name-only` 에 `.java`·`.js`·`.gradle`·`.dbml` 이 없음 | git |
| 문서 형식 | YAML front matter 구분자(`---`) 와 섹션 구조 | 수동 확인 |

- 소스 변경이 없으므로 **빌드·테스트는 실행하지 않는다.** "미실행"으로 기록한다.

## 8. 위험 및 복구 원칙

- **규칙 변경 자체가 승인 게이트를 바꾸는 변경**이다. 최종 승인·통합은 사용자에게 남긴다.
- 변경 범위는 문서·규칙 파일로 제한되며 **소스·DB·설정에는 손대지 않는다.**
- 롤백 단위: 커밋 1개. 브랜치 삭제 또는 revert 로 되돌린다.
- Batch 모드에서 push·merge 를 수행하지 않으므로 **원격에는 영향이 없다.**

## 9. Skill Router 결과

```yaml
phase: TASK_PLAN
classification:
  taskTypes: [DOCUMENTATION, ARCHITECTURE]
  risk: MEDIUM
  rationale: '소스 코드 변경 없는 운영 규칙·워크플로 규칙 문서 변경. 다만 승인 게이트 의미 변경이므로 MEDIUM'
approvedScope: '규칙 문서 8개 파일 작성·검증·커밋. push·merge·Issue 조작 미승인'
availableSkills: [hyper-waterfall, skill-router, git, verification-planning, writing-for-agents]
selectedSkills:
  - name: hyper-waterfall
    phase: INTAKE/TASK_PLAN
    reason: '승인 게이트·상태 전이·산출물 경로 관리 및 본 작업의 Batch Mode 자기 적용'
    verifiedInstalled: true
  - name: skill-router
    phase: TASK_PLAN
    reason: '작업 유형·위험도 분류와 검증 항목 결정'
    verifiedInstalled: true
  - name: git
    phase: INTAKE/TASK_PLAN
    reason: '브랜치 상태·커밋 이력 확인 (읽기 전용)'
    verifiedInstalled: true
  - name: writing-for-agents
    phase: STAGE_1
    reason: '에이전트용 규칙 문서(AGENTS.md·SKILL.md) 작성 규칙 준수'
    verifiedInstalled: true
requiredChecks:
  - '참조 파일 존재·링크 무결성 grep 검증'
  - 'workflow.mode·approvals.batch_approval 필드명 일관성 검증'
  - '소스 파일 무변경 확인(git diff --name-only)'
approvalGate: BATCH_AUTO_ADVANCE
missingSkills: []
notes:
  - '이 작업 자체가 Batch 모드로 진행된다. front matter 가 사전 일괄 승인 계약이다.'
  - 'push·merge·Issue 조작은 Batch 금지 동작이므로 수행하지 않는다.'
```

## 10. 이번 수행 결과 및 승인 요청

- **수행**: `AGENTS.md` §3.1 Batch 모드 규칙, `references/batch-mode.md` 신규, SKILL.md·state-machine.md·workflow-state-manager.md·task-state-template.md 반영, 본 수행계획서·todo 작성.
- **검증**: §7 의 정적 검증 6개 항목. **빌드·테스트는 미실행**(소스 변경 없음).
- **현재 상태**: Stage 1·2 자동 진행 대상. 자동 승인 근거는 본 front matter(`batch.approved_stages: 1-2`) + 사용자 「batch 모드 적용해줘」 승인(2026-11-08).
- **요청**: 최종 승인 후 **통합**(merge·push)과 Issue 조작은 별도 승인 대상이며 이번 범위에 포함되지 않는다.
