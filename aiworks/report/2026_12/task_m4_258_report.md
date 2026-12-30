# [#258](https://github.com/NowOne/now-msa/issues/258) Gradle Quality Gate와 모듈별 검증 범위 구현

[검증 묶음](../../../gradle/quality.gradle)을 추가하고 [실행기](../../../scripts/quality/gate.py)로 실패·실행 오류·누락을 구별한다. 최초 태스크 부재와 Windows 수집기 3개 오류를 재현한 뒤 해결했다. 한 작업 공간 내 동시 빌드 충돌은 관리자 테스트 재컴파일과 순차 실행으로 복구했다.

## 검증과 승인

[계획](../../plans/2026_12/task_m4_258.md) → [독립 검증 FINAL 1차 PASS](../../working/2026_12/task_m4_258_verify.md) → 결과 기록

- local/task258 · 마일스톤 4 · 구현 579ab722c4a12159708af859e14362329b00b1b8
- python -B -m unittest discover -s scripts/quality 및 qualityQuick, qualityGate -Pdomain=now-am, qualityFull --dry-run, 대상 거절 확인. Python 39건, Quick 57건 통과. Gate는 기본 test에서도 재현한 AmResourceGqlControllerTest 120행 요청 컨텍스트 NPE 한 건을 74건 중 검출해 종료 1이었다. 도메인 거절·관리자 MISSING·Full 태스크 목록 및 소스 해시 불변을 확인했다. 실패 검출 기능은 통과했고 해당 업무 테스트는 실패 상태다.
- 업무 코드 구조 변경이 없어 Graphify 갱신은 생략했다.
- 작업지시자가 2026-12-15 대화에서 #258~267 전체 진행과 최종 결과를 승인했다. 검증과 승인은 별도로 기록한다.
