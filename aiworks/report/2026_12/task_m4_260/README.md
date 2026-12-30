# AM 접근 판정 검출력 시범 결과

[실행 정의](../../../../now-am/now-am-inter-default/measurement.gradle)에서 직접 작성한 DefaultAmAccessChecker와 대응 테스트 10건만 선택했다. 생성 DTO·빌더와 다른 클래스는 업무 분기와 무관하므로 분모에서 제외했다. Windows 11, Temurin 25.0.1, Wrapper 9.1.0, JaCoCo 0.8.16, PIT 1.31.0, JUnit5 플러그인 1.2.3을 사용했다. testRuntimeClasspath에서 JUnit Jupiter 엔진 6.0.3을 확인했다.

`./gradlew --offline --console=plain --max-workers=4 :now-am:now-am-inter-default:sampleCoverage :now-am:now-am-inter-default:sampleMutation :now-am:now-am-inter-default:spotlessCheck`

| 실행 | 전체 경과 | PIT 자체 시간 | 행 | 분기 | 검출 / 전체 |
| --- | ---: | ---: | ---: | ---: | ---: |
| [1차](run1.json) | 18.955초 | 7초 | 27/27 | 20/22 | 18/18 |
| [2차](run2.json) | 16.692초 | 7초 | 27/27 | 20/22 | 18/18 |

JaCoCo의 실행 행은 명령이 하나 이상 실행된 소스 행, 실행 분기는 방문한 분기 방향이다. 각각 covered / (covered + missed)로 계산한다. 63·68행의 null 목록 경로는 비어 있는 목록과 별도로 보완할 후보이다.

변이 분모는 생성한 전체다. 테스트가 변이를 검출한 KILLED 18건, 실행 후 놓친 SURVIVED 0건, 테스트가 도달하지 않은 NO_COVERAGE 0건, 제한을 넘긴 TIMED_OUT 0건이다. 시간 초과를 검출로 세지 않는다. 생존 변이 검토 대상은 두 회차 모두 없었다. 다음 실행에서 생존한 변이는 행과 연산별로 동치 여부를 검토한 뒤 누락된 사례를 추가한다.

원문은 모듈 build/reports의 jacoco/sampleCoverage/sampleCoverage.xml과 pit/mutations.xml이다. JSON은 각 실행의 해시와 행별 변이를 보존한다. 테스트 미실행, 도구 오류, 미지원 JVM 또는 결과 누락은 보류한다. 같은 도구와 표본에서 분기나 검출 수가 감소하면 원인을 검토하되 초기 병합 조건에는 넣지 않는다. 전체 AM으로 일반화할 수 없다.
