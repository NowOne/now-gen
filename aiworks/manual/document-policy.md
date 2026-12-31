# 개발자 문서 작성·보관 기준

[작업 공간](../README.md) · [작업 번호·날짜로 찾기](../records/README.md) · [이전 경로](../archive/README.md) · [제품 문서 작성법](../../docs/guide/maintenance.md)

## 새 자료를 어디에 둘까?

일반 작업과 결과 전달은 [요청과 결과 중심의 개발 방식](../../docs/guide/workflow.md#entry)을 따른다. 별도 문서가 요청됐거나 장기 보관할 근거가 있을 때 아래 경로를 사용한다.

| 자료 | 보관 위치와 참조 기준 |
|---|---|
| 여러 작업에서 쓰는 절차와 양식 | [운영 규칙](../../AGENTS.md)을 따른다. 실행 명령과 인자는 [등록된 스킬](../../docs/guide/tools.md#skills)을 기준으로 확인한다. |
| 특정 작업의 제안과 실험 | [기능별 PRD·이슈 초안](../scratch/README.md), [실험과 시안](../draft/README.md), [요청 예시](../prompt/README.md)를 구분한다. |
| 조사·평가 근거 | [도메인 분석](../analysis/README.md), [기술 조사](../tech/README.md), [회차별 평가](../agents/evaluation/reports/README.md)에 기준 커밋이나 실험 조건을 함께 적는다. |
| 승인과 검증 이력 | 검증 근거를 [결과보고서](../report/README.md)에 보관한다. [작업 색인](../records/README.md)은 기준 시점의 링크 모음이다. 새 작업은 파일명으로 검색할 수 있으며, 색인을 확장할 때에는 기준 시점과 링크를 함께 갱신한다. |
| 개발자가 반복해서 참조할 확정 사항 | [프로젝트 위키](../../docs/guide/README.md)에 반영하고 작업 기록에서 해당 문단을 연결한다. |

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
| `aiworks/report/yyyy-mm/` | 완료월별 [이슈 결과보고서](../report/README.md#issue-report) |
| `aiworks/feedback/` | 작업지시자 피드백·코드 리뷰 의견 |
| `aiworks/tech/` | 기술 조사·분석 |
| `docs/` | [작업별 개발 매뉴얼](../../docs/guide/contents.md) |
| `docs/guide/operations.md` | 장애 분석 및 재발 방지 기록 |
| `aiworks/pr/` | 외부 기여자 PR 검토 기록 |
| `aiworks/pr/archives/` | 완료된 외부 PR 검토 기록 |

`yyyy_mm`은 작성 시점의 연월(예: `2026_10`)이다.
