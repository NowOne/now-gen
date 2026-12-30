# #128 최종 결과보고서 — UI25D Stage 2

[Issue #128](https://github.com/NowOne/now-msa/issues/128), `m100`, `local/task128`. Batch 작업 1~4단계를 완료했다. 기존 관리자 서버의 `/page/ui25d-test?runtime=stage2`에서 검증된 정적 사물과 sprite를 배치하고 직선·waypoint 이동 및 객체 선택을 사용할 수 있다. [수행계획 v1](../../plans/2026_11/task_m100_128.md), [구현계획 v1](../../plans/2026_11/task_m100_128_impl.md).

## 수락 기준 결과

| 기준 | 확인 결과 |
| --- | --- |
| 정의·정적/sprite 배치 | 기존 관리자 로그인 경로로 Scene·PNG HTTP 200, 익명 302, Stage 2의 사물과 sprite 색상 픽셀 및 시작 프레임 0 확인. 서버·Node에서 잘못된 종류·프레임·버전·참조 거부. Stage 1 JSON 형태 보존. |
| 논리 이동 및 애니메이션 | 고정 Node 테스트에서 같은 시간의 다른 delta 분할, waypoint 도달 후 거리 전달, 4방향·동률, invalid 입력을 확인. 실제 브라우저에서 동쪽 walk 프레임 4, 직선 목표 `(1.5,2)`에서 idle, waypoint 후 `(1,2,0)`의 북쪽 idle 프레임 9 확인. |
| 깊이 및 피킹 | Chrome·Edge의 실제 픽셀·포인터에서 동률 `walker`, 앞 `walker`, 뒤 `stage-marker`, 동률 복귀 `walker`, 높이만 변경 `walker`를 확인. 높이가 변하면 픽셀은 달라져도 depth 순위는 그대로였다. |
| 취소·제거·종료 | 이전·취소한 명령이 새 Transform을 변경하지 않았다. 실제 객체 제거 후 뒤쪽 사물에 포인터가 전달되고, 제거/Scene 종료 후 지연 이동·애니메이션 호출에도 위치·상태가 유지됐다. 마지막 종료에서 Canvas 해제 확인. |
| 배포·회귀 | 관리자 오프라인 `bootJar`, JUnit 7건, Node 19건, Stage 2 Chrome·Edge 및 기존 Stage 0·1 Chrome smoke 통과. `script-src 'self'`인 Stage 2 문서에서 CSP 위반·미처리 예외 0. |

추가 정의는 기존 읽기 전용 샘플 경로에 한정한다. 경로 탐색·충돌·키보드 제어·업무 Action은 이번 범위가 아니다. 기존 관리자 홈 `/adm?continue`에서 간헐적으로 발생하는 인라인 차단은 문서 계측으로 출처를 확인했다. 공통 CSP·권한 설정, 의존성 버전 및 DBML은 변경하지 않았다.

## 단계별 증거

| 작업 | 근거 |
| --- | --- |
| [1. 정의·Sprite 배치](../../working/2026_11/task_m100_128_stage1.md) | `ee3c0dab5`. 오프라인 Gradle 사전 검증은 승인 후 시간 제한을 늘려 통과했다. Chrome 로그인 핸들러 준비와 실제 제출, 문서 URL·CSP를 계측한 뒤 Stage 2 및 Stage 1을 통과했다. |
| [2. 이동·애니메이션](../../working/2026_11/task_m100_128_stage2.md) | `842cdfbd1`. Node 16건, Chrome 논리 위치·방향 프레임 확인. |
| [3. 깊이·제거](../../working/2026_11/task_m100_128_stage3.md) | `ca4888aa6`. Node 19건, Chrome 실제 픽셀·포인터·제거 및 Scene 종료. |
| [4. 통합 회귀](../../working/2026_11/task_m100_128_stage4.md) | 최종 JUnit/Node, 동일 코드 Chrome/Edge 및 Stage 0·1 회귀. |

로그는 `.scratch/ui25d/128/`에 보관했다. JDK 25·캐시 확보 환경에서 `.\gradlew.bat --offline :now-mvc-server:now-admin-mvc-server:bootJar :now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dApiControllerTest' -x :now-cm:now-cm-webui:minifyJS`로 빌드·서버 테스트를 재현한다. `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage1.test.cjs now-cm/now-cm-webui/src/test/js/ui25d-stage2.test.cjs`로 Node 검증을 재현한다. Chrome·Edge의 격리된 loopback CDP 및 관리자 H2 테스트 서버에서 `UI25D_CDP_PORT`, `UI25D_TEST_ID`, `UI25D_TEST_PASSWORD`를 프로세스 환경에 설정하고 동명 Stage 0·1·2 smoke를 새 브라우저 프로필에서 실행한다.

## 제한 및 승인

Windows 11, Chrome·Edge Headless 158에서 Stage 2를 검증했다. Safari, 실제 iOS·Android, 다른 Chrome/Edge 지원 버전 및 운영 환경은 미검증이다. 기존 공식 지원 정책은 유지한다.

작업 1~4단계는 수행계획 v1의 Batch 사전 일괄 승인 범위로 처리했다. **최종 결과보고서 승인, 통합·push 및 Issue 종료는 별도 승인 대상이다.**
