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

## 업무명으로 구현과 시험 찾기

저장소 루트에서 `python -B docs/tools/atlas.py --list`로 등록된 업무를 본다. [인사 HR](../tools/tasks/hr.json), [권한 AM](../tools/tasks/am.json), [파일 FLM](../tools/tasks/flm.json), [회사 CORP](../tools/tasks/corp.json), [클라이언트 CT](../tools/tasks/ct.json), [로그인 LOGIN](../tools/tasks/login.json), [공통 업무 SHARE](../tools/tasks/share.json), [콘텐츠 CMS](../tools/tasks/cms.json), [알림](../tools/tasks/notice.json)를 지원한다. 명령에 업무명이나 화면 경로를 넣으면 판단 메서드와 현재 행 번호, 관련 화면 파일, 빠른 검사와 회귀 검사 명령이 나온다.

| 목적 | 명령 |
|---|---|
| 부서 이동의 구현과 검사 찾기 | `python -B docs/tools/atlas.py "부서 이동"` |
| 권한 업무에서 메뉴 권한만 빠르게 검사 | `python -B docs/tools/atlas.py --domain am "메뉴 권한" --quick` |
| 파일 업로드와 관련 소비자 회귀 검사 | `python -B docs/tools/atlas.py --domain flm "파일 업로드" --verify` |
| 전체 업무 등록 및 화면 연결 확인 | `python -B docs/tools/atlas.py --all` |
| 전체 업무 빠른 검사 또는 회귀 검사 | `python -B docs/tools/atlas.py --all --quick` 또는 `python -B docs/tools/atlas.py --all --verify` |
| 예약 관련 업무와 별칭 찾기 | `python -B docs/tools/atlas.py --domain cms --list 예약` |
| 이름으로 구현 위치 확인 | `python -B docs/tools/atlas.py "직원 댓글"` |
| 화면 경로로 업무와 기존 화면 색인 조회 | `python -B docs/tools/atlas.py cms-content` |
| 수정 중 정책과 H2 후보 조회 검사 | `python -B docs/tools/atlas.py "예약 발행" --quick` |
| 변경한 업무의 관련 회귀 검사 | `python -B docs/tools/atlas.py --domain cms "예약 발행" --verify` |
| 도메인 전체의 등록 상태 확인 | `python -B docs/tools/atlas.py --domain cms` |
| 도메인 전체의 빠른 검사 또는 회귀 검사 | `python -B docs/tools/atlas.py --domain cms --quick` 또는 `python -B docs/tools/atlas.py --domain cms --verify` |

업무명은 띄어쓰기를 달리하거나 `CMS 예약발행`처럼 도메인을 붙일 수 있다. 여러 도메인의 업무명이 같으면 `--domain`으로 지정한다. 등록하지 않은 도메인과 업무에는 기존 색인 조회를 사용한다. 잘못된 검사 요청은 실행하지 않는다.

**검증 범위**는 업무별로 선택한다. 빠른 검사는 수정 중에 쓴다. 회귀 검사는 관련 시험 그룹의 Java 시험과 지정된 Node 검사를 실행한다. 같은 시험은 한 번만 선택하고 Gradle은 모듈 간 의존 순서를 지키며 최대 세 작업자를 사용한다. `--offline`은 로컬 Gradle 의존성이 준비된 경우에 붙인다. 이번 실행의 JUnit XML에서 누락·실패·건너뜀을 확인한다. CMS 전체 회귀에는 CMS 모듈의 Java 시험과 등록한 관리자·자료실 소비자, 화면 계약 및 직원 화면 동작 검사가 포함된다. 실제 브라우저, 배포·복구 훈련, 성능·사용성 인수는 [해당 요구의 판정 조건](../requirements/cms-v110.md)에 따라 별도로 검증한다.

**모듈 경계**는 [품질 도메인의 소유 경로](../../gradle/quality-domains.json)와 [빌드 모듈](../../gradle/modules.json)을 기준으로 확인한다. 다른 업무 컴포넌트는 소유 모듈이나 소비자로 등록할 수 없다. 연동 양쪽이 바뀌면 각 도메인에서 따로 조회하고 공개 인터페이스를 확인한다. 실행 앱처럼 업무를 호출하는 쪽의 위치는 `[소비자 …]`로 표시한다. 등록은 빌드 의존성을 추가하지 않는다.

`--all`은 업무 컴포넌트의 시험과 등록한 소비자 시험을 중복 없이 모은다. Windows 명령 길이에 맞춰 모듈 단위로 나눠 실행한다. 플랫폼 전체 시험 및 아키텍처 검사는 별도다. 업무별 빠른 검사는 관련 기존 시험을 선택하므로 특정 동작을 직접 단언하는 사례가 있는지는 변경 전에 확인한다.

### 다른 도메인에 적용하기

[공통 실행기](../tools/business_tasks.py)가 `docs/tools/tasks/<도메인>.json`을 자동으로 읽는다. 작은 영문자로 쓴 파일명과 `domain`을 맞춘다. 아래 항목은 [CMS 선언](../tools/tasks/cms.json)을 참고한다.

| 항목 | 등록 기준 |
|---|---|
| `modules`와 `consumers` | [Gradle 모듈 이름](../../gradle/modules.json)을 사용한다. 소유 모듈의 모든 `*Test.java`는 회귀 검사에 등록한다. 소비자는 영향받는 시험만 선택한다. |
| `tasks` | 업무마다 `name`, `aliases`, 요구 ID `req`, `locations`, `group`, `quick`을 둔다. 주 판단 지점을 먼저 쓴다. `files`에 화면·설정 파일의 저장소 상대 경로를 추가할 수 있다. |
| `locations` | Java 선언을 `클래스.메서드`로 적는다. 다른 모듈에 동명 클래스가 있으면 `모듈명:클래스.메서드`로 지정한다. |
| `groups` | 이름별 `tests`에 JUnit 클래스 또는 소비자의 `클래스.메서드`를 적는다. `quick`은 이 목록에서 선택한다. `node`에는 선택적으로 Node 시험 파일 경로를 둔다. |
| `screenPrefix` | 관리자 화면이 있으면 [화면 등록부](../../ui/runtime/src/data/screens.json)의 경로 접두어를 지정하고 경로와 화면 제목을 같은 업무에 등록한다. 접두어 없는 공통 경로도 담당 업무 한 곳에 연결한다. |

`python -B docs/tools/atlas.py` 및 문서 검사에서 선언의 구현 위치, 시험 누락, 별칭 충돌과 화면 등록을 대조한다. 도구 자체는 `python -B -m unittest discover -s docs/tools -p "test_*tasks.py"`로 검사한다. 새 도메인은 등록 상태와 실제 회귀 검사 결과를 모두 확인한다.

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
