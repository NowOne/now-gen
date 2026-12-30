# #322 1단계 · 기준 환경과 기존 회귀

선택 빌드와 기본 빌드를 분리하고 기존 회귀를 확인했다. 새 작업 트리는 먼저 WebUI 번들을 생성해야 한다. 두 회귀가 검증하는 범위와 실제 배포 JAR의 기준 측정을 구분한다.

- 기준은 #321 통합 커밋 `512b8f4fb1c60c458a1f4558d36254aac7f1531e`이다. #318의 3061483d3부터 now-cm·now-ui·now-hr·now-mvc-server의 Git 차이가 없다. 기존 통합 결과에서 두 JAR을 build/322에 복사한 뒤 SHA256을 확인했다. 별도 빌드 ID가 없는 1.0.0-SNAPSHOT이므로 SHA256으로 식별한다.
- 선택 JAR `19e40e1cc8c14018ff046bd60f1e683186bb4335fcb2605a6c0eecfba91bfd6f`에는 index-DYw4E_9q.js, index-DdjVhoQ4.css와 표본 조각이 있다. 기본 JAR `da3a0cd918fe0ffe251ff0533b1289602eb205ef3ff0ec712ee34aa5204e637b`에는 셋 모두 없다.
- 변경 전 첫 `python -B project-test e2e hr --offline`은 20261218-023715-caf7bd07에서 0/1이었다. hr-menu에서 12초 후 시간 초과, 스크립트 404 네 건, 생성 번들 부재를 확인했다. scripts/quality/observe.py의 실행 옵션은 minifyJS를 제외한다.
- `.\gradlew.bat :now-cm:now-cm-webui:minifyJS :now-cm:now-cm-webui:jar --offline`로 누락된 네 개를 생성했다. #318 배포 자산과 SHA256이 일치한다. 제품 소스와 테스트는 그대로 두었다. HR 재검사 20261218-024221-23ca15ba는 1/1 통과했다.
- `python -B project-test e2e a2ui --offline`의 20261218-024304-4f1c2231 결과는 0/1 실패, 화면 목록 1개 누락이다. HR의 연구소·검색·빈 목록·전환은 통과한 후 a2ui-e2e.cjs의 allPages에서 중단됐다. 서버 CommonSettingConfig는 기본 40개와 선택 21개를 함께 등록하지만 검사는 기본 파일만 열어 61개 이상을 요구한다. 원래 명령의 실패 상태를 보존한다. 이 회귀 자체의 임시 데이터는 기준 JAR에 재사용하지 않는다.
- 실제 검사는 build/test-evidence 각 실행의 summary.json에 남겼다. 품질 도메인은 문서·조사 범위라 baseline과 stage가 NOT_APPLICABLE이다. 제품 코드 변경이 없어 Graphify 갱신은 생략했다. 다음 단계에서 실제 JAR의 초기 표시·조회·거부·재진입·복귀를 측정한다.
- 보완 실행은 작업 기록 아래 `task_m0_322/routes.gradle`로 격리한 별도 작업 디렉터리에서 두 XML의 실제 화면 등록 61건을 입력으로 사용한다. Git 추적 매핑·서버·기존 검사 코드는 그대로다. 합친 입력에서 동일한 A2uiBrowserTest의 61개 화면 및 재기동 검사를 대조한다. 의도한 검증 범위는 HR 조회이며 기본 실행기와 선택 매핑의 불일치는 별도 유지보수 대상이다.
- 두 JAR의 base 535개를 압축 해제해 바이트로 대조한 결과 각각 차이 0개다. 실행 JAR의 기존 JS 4개도 새로 생성한 파일과 일치한다.
- 별도 시험 루트에서 동일한 단언으로 61화면·재시작을 모두 통과했다. 원래 전체 회귀 명령의 실패 1건은 위와 같이 분리했다.
