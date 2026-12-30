# 관리자 메뉴 경로와 조회 영역 정리 · Standard MEDIUM

기준 `213f4f6d7`. `admin.html` 공통 템플릿과 now-js 관리자 렌더링, 관련 테스트에 한정한다.

- AC-01: 기존 제품 표기를 오른쪽 정렬한 두 단계 메뉴 경로로 교체한다. 메뉴 화면은 `menu.am`과 `domain.title.amMenu`를 사용하고 다른 화면은 등록된 경로로 결정한다.
- AC-02: 조회 건수·새로고침·필터 숨기기·트리 펼치기 버튼 영역을 화면에서 제거한다. Express 선언과 레이아웃 검증은 유지한다.
- AC-03: 조회 실패 시 공통 바인딩은 로딩 상태만 정리한다. 오류 알림은 각 컨트롤러의 기본 알림 모달이나 어댑터가 처리한다.
- `python -B scripts/worktree.py ui`, `scripts/test-a2ui.ps1 -Full -Offline`으로 페이지 전환·재조회·권한·실제 DOM과 카탈로그를 대조하고 독립 검증을 받는다.
