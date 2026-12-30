# #271 독립 검증 보고서

## 검증 1회차 · FINAL

- 기준 0140a8585922e23aaaef28ac3b974f8b32f50ad3 · [승인 계획](../../plans/2026_12/task_m5_271.md)
- 독립 검증자 verify271 · 구현 미참여 · 2026-12-16 22:28 KST · Windows Gradle/JDK 25
- 검증 HEAD 8527338f397ee4d0d5562e50951461f77ca3c52a · 트리 2dc1c5d81c58bde3f1de0031b326778084e6b5a7
- 판정 PASS

[로컬 수락 조건](../../../docs/prd/now-msa/ISSUE-MAP.md#v110)에 따라 관리자 기본 컨텍스트와 이벤트 리스너를 같은 Gradle 시험 호출에서 컴파일·실행했다. `test --rerun --tests '*BdsHrWebServerApplicationTests' --tests '*RegisteredEventListener*Test'`의 실제 실행은 기본 1건과 이벤트 48건이며 49건 모두 통과했다. `spotlessJavaCheck --rerun-tasks`도 실행되어 종료 코드 0이다. 관리자 모듈의 실제 명령은 생성 작업을 막도록 minifyJS를 제외했다.

전체 XML의 동일 시험 ID 201개를 대조했다. 기준의 기본 컨텍스트만 빈 amRoleSubjectJPAdapterRepository 중복으로 실패했고 후보에서 통과했다. A2UI_E2E 브라우저 1건은 같은 실행 조건에서 동일하게 생략됐다. Node 26.15의 MODULE_TYPELESS_PACKAGE_JSON 경고 한 종류를 전후 같은 옵션으로 끄고 CMS 시험의 탭 구분 출력 계약을 유지했다.

단계 도메인 검사와 두 차례 57건의 전체 도메인 검사, 경계와 표본 검사, Python 85건이 통과했다. 고정 후보의 diff --check 및 실행 전후 작업 트리 변경 없음도 확인했다. 이 판정은 #271의 로컬 범위다. REQ-179의 원격 CI 비교는 이후 같은 후보의 CI 결과가 필요하다.
