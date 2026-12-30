---
mode: INTERACTIVE
---

# 공통 ArchUnit 검사의 now-quality 분리

2026-12-25 사용자 요청으로 now-misc 아래에 검사 프로젝트를 추가하고 now-cm의 Spotless 오류를 해결한다. 번호 없는 내부 작업으로 local/devel be672bfaa2e672d3106cbc8068ccb67a6acb30ce에서 local/task-now-quality를 분리했다. 공통 빌드와 검사 결과 수집에 영향을 주므로 Standard · MEDIUM, 범위 all로 한 단계에서 검증한다.

| 조건 | 설계와 검증 |
|---|---|
| AC1 | now-cm 외부 소스셋으로 발생하는 spotlessJava 실패를 재현한다. 검사 파일을 now-quality 표준 테스트 경로로 옮기고 두 프로젝트에서 Spotless를 확인한다. |
| AC2 | 기존 도메인별 경계 규칙과 qualityArchitecture 호출을 유지한다. 단일·복수·전체 선택과 새 프로젝트의 test 실행을 확인한다. |
| AC3 | 결과 수집과 판정이 새 모듈을 사용하고 이전 모듈 또는 누락된 결과를 거부한다. 공통 검사 변경은 전체 도메인을 선택한다. Python 회귀 검사와 단계·최종 검사를 실행한다. |

최초 기준선에서 관리자 서버의 A2uiPageController.java 서식 오류도 발견했다. Spotless로 공백만 바꾼 9542707c0888235a28c5a780881ce4eb7655ad0c에서 공통 검사 이동의 기준선을 다시 수집하고, 최종 독립 검증은 최초 분기점부터 수행한다.

AC1의 저장소 전체 Spotless 검사에서 FlmFileItemEventListener.java 한 건의 기존 위반을 확인했다. import 순서와 공백만 정리하고 전체 Spotless와 단계·최종 검사를 다시 실행한다.

소스 생성과 배포를 실행하지 않는다. 도메인 전용 검사는 유지한다. 최종 독립 검증 후 사용자 승인 전에는 통합하지 않는다. 복구 시 모듈 이동과 결과 수집 변경을 함께 되돌린다.
