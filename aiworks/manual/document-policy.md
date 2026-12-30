# 개발자 문서 작성·보관 기준

[작업 공간](../README.md) · [작업 번호·날짜로 찾기](../records/README.md) · [이전 경로](../archive/README.md) · [제품 문서 작성법](../../docs/now-gen/maintenance.md)

## 새 자료를 어디에 둘까?

일반 작업은 [요청과 결과 중심의 개발 방식](../../docs/now-gen/workflow.md#entry)을 따른다. 결과는 대화에서 한 번 전달한다. 사용법·설계·계약이 달라지면 해당 원본만 갱신한다. 별도 문서가 요청됐거나 장기 보관할 근거가 있을 때 아래 경로를 사용한다.

| 자료 | 보관 위치와 참조 기준 |
|---|---|
| 여러 작업에서 쓰는 절차와 양식 | [운영 규칙](../../AGENTS.md)을 따른다. 실행 명령과 인자는 [등록된 스킬](../../docs/now-gen/tools.md#skills)을 기준으로 확인한다. |
| 특정 작업의 제안과 실험 | [기능별 PRD·이슈 초안](../scratch/README.md), [실험과 시안](../draft/README.md), [요청 예시](../prompt/README.md)를 구분한다. |
| 조사·평가 근거 | [도메인 분석](../analysis/README.md), [기술 조사](../tech/README.md), [회차별 평가](../agents/evaluation/reports/README.md)에 기준 커밋이나 실험 조건을 함께 적는다. |
| 승인과 검증 이력 | 아래 표의 원본을 갱신한다. [작업 색인](../records/README.md)은 기준 시점의 링크 모음이다. 새 작업은 파일명으로 검색할 수 있으며, 색인을 확장할 때에는 기준 시점과 링크를 함께 갱신한다. |
| 개발자가 반복해서 참조할 확정 사항 | [프로젝트 위키](../../docs/now-gen/README.md)에 반영하고 작업 기록에서 해당 문단을 연결한다. |

문서를 옮길 때는 [이동표](../archive/README.md), 관련 목차와 본문 링크를 함께 확인한다. 스킬·검사 도구가 읽는 경로와 검증 증거의 상대 위치를 먼저 확인한다. 과거 소스가 사라졌다면 [당시 커밋에서 찾는 예시](../archive/sources.md)처럼 검토 시점과 현재 구현을 구분한다.

## 개발자가 읽기 쉽게 쓰기

- 첫 문단에 개발자가 알아야 할 변경 내용이나 결정을 쓴다. 동작 변경은 “언제, 무엇이, 어떻게 달라지는지”를 실제 입력이나 화면 동작으로 설명한다.
- 저장소의 화면명·설정 키·메서드명을 그대로 쓰고, 확인에 필요한 파일이나 테스트를 바로 찾을 수 있게 연결한다. “검증 완료”라고만 쓰면 어느 동작을 확인했는지 알기 어렵다. 예를 들어 “검색 결과가 0건일 때 빈 목록을 반환하는 테스트가 통과했다”처럼 쓴다.
- 남은 제약이나 미검증 사항이 있으면 영향을 받는 조건과 함께 적는다. 명령과 로그는 결과를 확인하는 데 필요한 부분만 발췌한다.

## 문서 경로

| 폴더 | 용도 |
| --- | --- |
| `aiworks/todos/yyyy_mm/` | 오늘 할 일: `todo_{yyyymmdd}.md`만 허용 |
| `aiworks/plans/yyyy_mm/` | 통합계획과 과거 분리 계획 |
| `aiworks/plans/archives/` | merge 후 완료 계획서 보관 |
| `aiworks/working/yyyy_mm/` | 기존 단계·독립 검증 기록 보관 |
| `aiworks/report/yyyy_mm/` | Light 작업 기록, 최종 결과보고서 및 장기 보관 보고서 |
| `aiworks/feedback/` | 작업지시자 피드백·코드 리뷰 의견 |
| `aiworks/tech/` | 기술 조사·분석 |
| `docs/now-gen/` | [작업별 개발 매뉴얼](../../docs/now-gen/contents.md) |
| `docs/now-gen/operations.md` | 장애 분석 및 재발 방지 기록 |
| `aiworks/pr/` | 외부 기여자 PR 검토 기록 |
| `aiworks/pr/archives/` | 완료된 외부 PR 검토 기록 |

`yyyy_mm`은 작성 시점의 연월(예: `2026_10`)이다.

## 기존 절차의 표준 파일명

이 아래의 파일명과 검증 보고서 규칙은 기존 기록을 읽거나 사용자가 Hyper-Waterfall을 명시적으로 요청한 경우에만 적용한다.

- 통합계획은 `task_{milestone}_{issue}.md`를 사용한다.
- Light 작업 기록 및 최종 보고서: `task_{milestone}_{issue}_report.md`. [Light 위험도별 기록](../agents/hyper-waterfall/workflow.md#light-result)은 승인과 피드백까지 같은 파일에서 갱신한다.
- 후속 문서에서 기존 사실을 인용할 때는 원본 문서를 링크한다.
- 범위 변경은 승인 근거와 함께 같은 문서에 누적한다. 과거 분리 문서는 기존 경로에서 참조한다.

`milestone`은 반드시 `m{숫자}` 형식(예: `m100`)을 사용한다. `task_` 접두어는 필수이며 `task_bug_`, `task_feat_`, `_fix`, `_hotfix`는 사용하지 않는다. 최종 보고서는 `report/`에만 저장한다. [번호 없는 내부 작업](../agents/hyper-waterfall/workflow-state-manager.md#internal)은 `m0`와 착수 시각 ID를 사용한다.

<a id="verification-report"></a>

## 독립 검증 보고서

신규 Standard·Full은 착수 월과 식별자를 고정한다. `aiworks/plans/yyyy_mm/task_m{N}_{issue}.md`의 YAML 헤더에는 대화형 `mode: INTERACTIVE` 또는 [Batch](../agents/hyper-waterfall/batch-mode.md#batch-documents)의 `mode: BATCH`를 순서와 관계없이 한 번만 선언한다. 계획에는 구현 방법까지 포함한다.

`aiworks/report/yyyy_mm/task_m{N}_{issue}_report.md`에 [해당하는 독립 판정](../agents/hyper-waterfall/templates/verification-report.md)을 합친다. 진행·재개·피드백은 내부 상태에 남긴다. 별도 TODO·검증서·단계보고서·피드백 파일은 생략한다. Light는 기존 한 건만 쓴다.

[수락 ID별 기록](../agents/hyper-waterfall/workflow.md#acceptance-id)에서 기대값은 계획, 실제 동작과 남은 제약은 결과보고서에서 관리한다. 자동 갱신은 새 합본 보고서의 검사 요약에만 허용한다. 수락 판단, 검증자 회차와 승인·통합 기록은 직접 작성한다. 과거 문서와 표식 없는 보고서는 일괄 변환하지 않는다.
