# #211 최종 결과보고서 v1 — 기본 MVC 오류 응답 및 요청 컨텍스트 회귀

- [GitHub #211](https://github.com/NowOne/now-msa/issues/211) · `m2`(V1.0.0) · `HIGH` · `local/task211` · 기준 `c09d2ff0e`.
- **승인된 구현과 모듈 검증을 마쳤다.** 작업지시자가 최종 결과와 이 보고서의 로컬 커밋을 승인했다(2026-12-07 KST). 통합·push·Issue 종료는 별도 승인 전 수행하지 않는다.

## 1. 수락 조건과 결과

| 수락 조건 | 결과 |
|---|---|
| 기본 오류 경로의 상태·뷰 및 예외 비노출 | `/error`·`/error/state`의 상태 우선순위와 전용/일반 뷰를 명시하고, `/error/denied`·`/error/userlock`은 `403`과 기존 뷰를 반환한다. URL·GET/POST·기존 소비자 `302`를 유지했다. 격리 MVC에서 내부 예외가 공개 응답에 실리지 않고 커밋된 응답 상태가 보존됨을 확인했다. |
| 요청 컨텍스트 정리 | 정상·예외 종료에서 요청 스코프·MDC 정리, 같은 스레드 다음 요청 격리, 데코레이터의 제출 값 전파와 실행측 MDC 복원을 확인했다. 컨텍스트 운영 코드와 세션 획득 동작은 변경하지 않았다. |
| 대상 모듈 테스트 실제 실행 | `now-cm-webmvc:test`가 기존 34건과 신규 33건을 같은 실행에서 처리했다. 공유 DB·외부 서비스·GenTest 없이 8클래스 67건 통과. |

## 2. 단계별 커밋과 승인

| 단계 | 결과·근거 | 로컬 커밋 |
|---|---|---|
| 1 | [기본 오류 응답 및 격리 MVC 26건](../../working/2026_12/task_m2_211_stage1.md) | `abe0235ed` |
| 2 | [실제 MDC 회귀 7건 및 런타임 의존성 경계](../../working/2026_12/task_m2_211_stage2.md) | `ab1ece296` |
| 3 | [모듈 누적 검증 67건](../../working/2026_12/task_m2_211_stage3.md), 소스 변경 없음 | `511580aa7` |

Stage 1은 수행계획 v1의 사전 일괄 승인, Stage 2~3은 개정안 v2의 명시적 재승인으로 자동 승인됐다. 자동 승인되지 않은 구현 단계는 없다. Hyper-Waterfall·Skill Router·Java 코딩 표준·verification-planning을 적용했다.

## 3. 중단 및 재개 이력

Stage 1 JUnit XML에 `No SLF4J providers were found`와 NOP 전환이 기록되어, Stage 2가 요구하는 실제 MDC 검증을 수행할 수 없는 상태였다. Stage 2 수정·검증·커밋 없이 중단하고 `abe0235ed`를 보존했다. 이후 [수행계획 v2](../../plans/2026_12/task_m2_211_v2.md)·[구현계획 v2](../../plans/2026_12/task_m2_211_impl_v2.md) 승인으로 재개했다. BOM 관리 `logback-classic:1.5.38`은 테스트 런타임에서만 선택됐고 운영 `runtimeClasspath`에는 없었다. MDC 모킹, 전역 설정 변경, 온라인 다운로드는 하지 않았다.

## 4. 최종 검증과 한계

- `.\gradlew.bat :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain`: 종료 0. `task211-stage3-dry.log`, `task211-stage3-build.log`; 일반 JAR 및 소스 JAR 확인. 모듈 `build/test-results/test/TEST-*.xml`: 67건, 실패·오류·건너뜀 0, SLF4J NOP 경고 없음.
- `git diff --check c09d2ff0e..HEAD` 종료 0, 대상 모듈 변경 5파일·혼합 EOL 없음. 동일 소스의 Stage 2 Graphify 결과 종료 0, HTML 미생성. 파서·추출 경고는 `task211-stage2-graphify.log`에 기록했다.
- 배포 서버의 오류 재디스패치, 실제 보안 필터 체인, 브라우저·Thymeleaf 실렌더링, 운영 DB·외부 서비스는 검증하지 않았다. 필요 시 승인 후 Stage 커밋 단위로 역순 revert할 수 있으며 스키마·데이터 롤백은 필요 없다.
