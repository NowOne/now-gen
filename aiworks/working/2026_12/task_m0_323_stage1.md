# #323 M0-03 · 1단계 빌드 식별

`local/task323`에서 승인된 읽기 복원 범위에 사용할 기본 JAR 두 개를 분리했다. 이전 버전은 #318 통합 직전의 Git 보관본을 임시 디렉터리에 풀어 빌드했다. 현재 버전은 #322 통합 및 #320 문서 커밋을 포함한다. 두 버전 모두 선택 Vite 설정을 사용하지 않았다.

| 항목 | 이전 | 현재 |
|---|---|---|
| Git | 5c15d47e22efedb2e1d1ffbacbc8d03bdae017e3 | 833c7e2805e8b76c3fc76e5e5938b2f682d25927 |
| JAR SHA256 | 5acd0a90b56d0be4c2e2603dbf7597b8a435f5daf538260dc2e4059fc57db32d | 380b398033c0b918ec06296e7b5499d07260fa95ba942a85d1865522716cde33 |
| HR 화면 템플릿 | nowJsSample 분기 없음 | 분기 있음, 표본 리소스 미포함 |

[준비 도구](task_m0_323/prepare.py)의 `--build`가 두 버전에서 관리자 bootJar를 오프라인으로 만들었다. `--check`로 버전 구분과 패키지 내부를 재검사했다. 실행 서버는 공통 NowAdminMvcServerApplication, Spring Boot 4.1.2다. application.yml 및 기존 JS 4개 해시가 서로 일치한다. 저장 문서는 파일 저장소의 게시본과 보관 이력을 대상으로 한다. 공통 Page 모델에서 상태값이 없는 과거 원본을 게시본으로 취급한다. 2단계에서 두 버전의 실제 조회를 확인한다.

선행 통합의 기준은 HR 1/1, HrBaselineTest 1/1, 두 매핑을 포함한 A2uiBrowserTest 1/1 및 재기동 통과다. 전체 회귀 원래 명령의 40/61 집계 실패는 [#322 기록](task_m0_322_verify.md)에 있다. Skill Router로 Standard MEDIUM을 적용했다. 도메인 baseline·stage는 NOT_APPLICABLE이며 제품 변경이 없어 Graphify 갱신은 생략했다. 두 JAR의 구분과 자산 검사에 통과한 트리만 커밋하고 상태 기록에 해시를 대조한다. 기동·조회·복귀는 2단계와 독립 FINAL에서 확인한다.
