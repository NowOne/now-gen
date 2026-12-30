# M4 구현계획

- 1단계: 관리자 graphqlall SDL에 실제 쿼리를 검증하고 선택 필드의 변수/결과 타입을 재현 생성한다. 서비스는 기존 CSRF/Fetch 전송을 사용하며 DEPT/ENABLED와 소속 조건/정렬/페이지를 검증한다. 단위와 실제 JAR query probe RED/GREEN.
- 2단계: Wunderbaum 어댑터에 지연 자식 요청·활성화·해제·취소·정리 및 부서 보조 선택을 연결한다. Tree용 상태/회귀 검사.
- 3단계: DataTables 서버 모드 draw/page/정렬/선택을 소속 서비스와 연결한다. 늦은 응답과 페이지 경계 RED/GREEN. Select는 기존과 같은 4.1.1 확장, UI별 범위 한정.
- 4단계: 기존 표본의 공통 입력·언어·Dialog·수명 동작을 보존하며 신규 app의 Tree+Grid를 연결한다. 선택 앱 POST 브리지와 idempotent mount/unmount, 독립 검증에서 기존 M2/M3 동작 및 M4 실제 세 화면/보조 선택·Tree·Grid·요청 수·권한·복원 대조.

매 Stage `waterfall.py stage --base 3ff6a3640428112121d9b14e25cf7c5194951f58 --domain all --offline`, 누적 final/report, 별도 독립 검증과 사용자의 최종 승인.
