---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_393.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영·원격·통합·서버·라우팅·권한·스키마 변경'
---

# [#393](https://github.com/NowOne/now-msa/issues/393) 업무 화면의 고정 HTML과 스타일 분리 확대

작업지시자가 #392 통합과 검증 후 Batch를 승인했다. 최초 기준 9a950463d754de020ac880077a8c2f9d92257e8a. 다중 화면의 쓰기 폼과 공개 소비자에 영향을 줄 수 있어 Full HIGH로 판정한다. 자바 도메인 품질 검사 범위 밖이다. 한 단계로 변경한 뒤 누적 독립 검증을 받는다.

## 1. 허용 파일

now-ui/now-js의 src 안에서 HR 관리, AM 관리, 공통 관리와 CMS 본문, 파일·첨부, Studio 패널·시각 편집기·AI, 공통 레코드 보기, 메모·장면·관리자 호스트의 TS와 로컬 HTML 및 A2UI 렌더러와 style.css를 수정한다. test/helpers, test/fixtures의 구조 검사와 examples/verify-* 화면 검사, 이 계획과 aiworks/report/2026_12/task_m6_393_report.md를 포함한다. 화면별 원래 모듈과 자산을 함께 되돌리면 복원된다.

## 2. 수락 조건과 비교

- AC-01 · 기준 13곳 중 #391 이후 고정 대입 8곳, DOM 생성 156곳 중 133곳이다. 구조 검사에서 고정 대입과 업무 화면의 직접 생성을 먼저 금지해 실패를 재현한다. 기존 데이터 바인딩과 이벤트 소유자는 유지하고 로컬 HTML을 복제한다. 잔여 어댑터와 동적 렌더러의 위치·수량·사유·근거는 보고서에 기록한다.
- AC-02 · HR → AM → 관리 URI → 파일·첨부 → CMS → Studio 순으로 분리한다. 필드 키, 목록, 포커스, 읽기 전용, 직렬화, 재진입, 한국어·영어를 전후 대조한다. 조건·주체·권한 ID와 URI 유형을 구분한다. 기존 격리 H2 검사와 테스트 계정을 사용한다.
- AC-03 · 작은 화면, 테마 전환, 공급사 스타일 격리와 실측값 예외를 검사한다. 최소 및 관리자 번들, 표본, 독립 소비자와 Studio·게시본을 확인한다.

Node 24.24.0 및 pnpm 10.34.10에서 python -B scripts/worktree.py ui와 격리 NowJsViteJarTest를 실행한다. 변경 전 JAR은 #392 통합 검증본의 해시와 대조했다. 변경 전후 같은 플래그로 검사하고 비교 실패 원인과 미검증 범위를 남긴다. 문서 검사 및 후보 트리 일치를 확인한다.
