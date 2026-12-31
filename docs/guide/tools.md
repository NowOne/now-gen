---
type: Guide
title: "작업별 도구와 검증 선택"
description: "요구 번호와 업무명 등 알고 있는 정보에 맞춰 탐색 도구와 검증 범위를 선택하도록 안내한다."
tags: [도구, 탐색, 검증]
---
# 작업별 도구와 검증 선택

[시작](README.md) · [요구사항](../requirements/README.md) · [측정 설계](../review/analysis.md)

<a id="lookup"></a>
## 코드 탐색

| 아는 정보 | 먼저 실행할 명령 | 다음에 읽을 대상 |
|---|---|---|
| 요구 번호 | `python -B docs/tools/req.py REQ-037.1` | 기대 결과와 연결된 테스트 |
| 업무명·화면·테이블 | `python -B docs/tools/atlas.py hr-dept-user` | 등록부, 어댑터, 쿼리, 동일 업무의 테스트 |
| 메서드명·문자열 | `git grep -n -F "inputToDTO" -- now-hr` | 호출자와 변환 양방향 |
| 새 파일·구조 변경 | `python -B docs/tools/atlas.py` | 차이가 있는 색인만 [갱신](maintenance.md) |

기존 Graphify 그래프가 최신이면 변경 대상의 호출자와 소비자 경계만 조회한다. 결과를 소스와 대조한다. 그래프가 없는 경우 코드 색인과 검색으로 같은 범위를 확인한다.

<a id="workspace"></a>
## 실행 환경

[실행 준비](run.md)에서 JDK와 Wrapper 버전을 맞춘다. [작업 트리 검사](../../tools/verification/worktree.py)에서 `python -B tools/verification/worktree.py ui --plan`으로 UI 도구 의존성을 확인한다. 캐시를 공유해도 별도 작업 트리의 빌드 결과를 섞지 않는다. 같은 프로젝트의 테스트 XML을 갱신하는 명령은 순차 실행한다. 독립적인 경로 조사와 읽기 검사는 병행할 수 있다.

<a id="quality"></a>
## 범위와 결과 확인

- 변경한 동작과 직접 소비자에 필요한 [검증](../review/checks.md)을 고른다. 같은 입력·환경에서 변경 전후를 비교하고 최초 실패와 새 회귀를 구분한다.
- 성능은 쿼리 수와 반환 행 수, p95 응답 시간으로 비교한다. 화면은 [브라우저와 실행 JAR](../design/transition.md)에서 실제 사용 흐름을 확인한다.
- [영향 분석기](../../tools/verification/quality/impact.py)는 의존성이 복잡할 때 활용한다. 공통 설정이나 동적 등록처럼 자동 추적이 어려운 경로도 확인한다. 동일한 검사를 반복하지 않는다.
- 실행 결과와 최종 변경을 [완료 기준](../requirements/done.md)에 맞춰 대조한다. 개발 속도는 [300배 목표의 측정 기준](../review/analysis.md#efficiency)을 따른다.

<a id="skills"></a>
## 스킬과 검사 등록

[저장소 스킬 등록표](../../tools/verification/contracts/skills.jsonl)의 한 행은 파일 경로, 이름, 용도, 호출 예시, 결과 순이다. `rg -F '"project-test"' tools/verification/contracts/skills.jsonl`로 한 건만 확인한다. 새 스킬을 추가하면 원본과 해당 행을 함께 변경한다. 설치되지 않은 외부 도구는 사용 가능 여부부터 확인한다.

`python -B tools/verification/check-docs.py`는 등록표와 코드 계약을 대조한다. `python -B tools/verification/check_workflow.py --all`은 작업 지침의 상대 링크, 실행기, 품질 판정, 보고서 회귀까지 확인한다.
