# [#260](https://github.com/NowOne/now-msa/issues/260) JaCoCo와 PIT로 테스트 범위와 결함 검출력 측정

[AM 접근 판정 측정](task_m4_260/README.md) 두 회차에서 실행 행 27/27, 분기 20/22, 변이 검출 18/18이었다. 신규 태스크 부재를 확인하고 측정 전용 태스크를 추가했다. 전체 도메인에 대한 합격선은 정하지 않았다.

## 검증과 승인

[계획](../../plans/2026_12/task_m4_260.md) → [독립 검증 FINAL 1차 PASS](../../working/2026_12/task_m4_260_verify.md) → 결과 기록

- local/task260 · 마일스톤 4 · 구현 c0986062145208d26b4e720ae4515d6ba431fac0
- :now-am:now-am-inter-default:sampleCoverage :now-am:now-am-inter-default:sampleMutation 2회 및 모듈 spotlessCheck, 표본 XML 대조. JDK 25.0.1·Gradle 9.1.0·JUnit 6.0.3에서 컴파일, Spotless와 테스트 10건 통과. 자체 18.955초와 16.692초, 독립 14초와 25초에 XML과 기록을 대조했다. 생존·미실행·시간 초과는 0건이다.
- 업무 코드 구조 변경이 없어 Graphify 갱신은 생략했다.
- 작업지시자가 2026-12-15 대화에서 #258~267 전체 진행과 최종 결과를 승인했다. 검증과 승인은 별도로 기록한다.
