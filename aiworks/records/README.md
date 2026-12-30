# 작업 기록 찾기

**[001~099](001-099.md) · [100~199](100-199.md) · [200~276](200-276.md) · [날짜별](dates.md) · [이름·작성 시각별](topics.md) · [구조 점검](../report/README.md)**

이 색인은 2026-12-17 `1f49c528e` 기준의 파일 색인이다. 이후 기록과 다른 Worktree의 진행 상황은 아래 검색으로 확인한다. 과거 파일명에 있는 번호는 공식 이슈와 일치하는지 원문에서 확인한다. 이슈 등록 순서와 현재 완료 여부는 [요구사항 연결표](../../docs/now-gen/requirements/README.md)와 [판정표](../../docs/now-gen/requirements/README.md)를 참고한다.

<a id="search"></a>

## 번호는 알지만 월이나 마일스톤을 모를 때

저장소 루트에서 `276`을 바꿔 실행한다. 첫 명령은 추적 중인 파일과 새 파일에서 정확한 번호, 버전, 이전 보관 경로를 함께 찾는다. 두 번째는 해당 번호를 언급한 일지와 피드백을 찾는다.

```sh
issue=276
git ls-files --cached --others --exclude-standard -- aiworks/plans aiworks/working aiworks/report | grep -E "/task_(m[0-9]+_|none_)?0*${issue}(_[^/]*)?[.]md$"
rg -n "(#|/issues/|task_m[0-9]+_)0*${issue}([^0-9]|$)" aiworks/todos aiworks/feedback
```

결과가 없으면 [이름으로 남긴 작업](topics.md), [로컬 초안](../scratch/README.md), 대상 Worktree 순으로 대조한다. `_v2` 등 버전은 해당 문서의 개정 순서를 뜻한다. 승인된 범위는 [재개 절차](../agents/hyper-waterfall/workflow-state-manager.md#resume)에 따라 확인한다.

<a id="example"></a>

## #276 퇴직·휴직 계정 작업을 읽는 예

| 질문 | 확인할 기록 |
|---|---|
| 무엇을 요청하고 어디까지 허용했나? | [작업일](../todos/2026_12/todo_20261217.md) · [수행계획](../plans/2026_12/task_m5_276.md) · [구현계획](../plans/2026_12/task_m5_276_impl.md) |
| 어떤 순서로 바뀌었나? | [1단계](../working/2026_12/task_m5_276_stage1.md) → [2단계](../working/2026_12/task_m5_276_stage2.md) → [3단계](../working/2026_12/task_m5_276_stage3.md) |
| 검증에서 지적한 사항은 해결됐나? | [검증 보고서](../working/2026_12/task_m5_276_verify.md)에서 최초 차단 사유와 재검증 대상을 비교한다. |
| 어떤 범위가 승인·통합됐나? | [결과와 생략한 시험](../report/2026_12/task_m5_276_report.md) · [통합 확인](../report/2026_12/task_m5_276_report.md#local-devel-integration) |

작업 규모에 따라 필요한 문서가 다르다. [위키 정리 기록](../report/2026_12/task_m0_202612171137_report.md) · [AI 작업 공간 정리 기록](../report/2026_12/task_m0_202612171206_report.md) · [표준 경로와 버전](../manual/document-policy.md) · [AI 작업 공간](../README.md)
