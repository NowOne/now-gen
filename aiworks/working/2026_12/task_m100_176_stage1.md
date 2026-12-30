# #176 Stage 1 — 이벤트 메타데이터 스냅샷 격리

- **Issue:** NowOne/now-msa #176 · EVT-01 (#177)
- **마일스톤 / 브랜치:** `m100` / `local/task176`
- **현재 상태:** Stage 1 구현 및 위임된 모듈 검증 완료. Stage 1·2 사전 일괄 승인 범위에서 작업했다. 단계 커밋과 검토는 오케스트레이터에게 남겨 두었다.
- **적용 규칙:** Hyper-Waterfall 및 Skill Router의 승인·범위 규칙과 저장소의 `java-coding-standards`를 참조했다. 공통 모듈 계약 변경에 대해 명시적 타입과 순수 단위 테스트를 적용했다.

## 변경 및 D1 결정

| 변경 파일 | 내용 및 구현 지점 |
| --- | --- |
| `now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEvent.java` | **D1:** `:57–75`에서 두 생성 경로의 `params` 초기값과 스냅샷 범위를 문서화했다. `:179–184`에서 수동 생성자의 null을 유지하고, null이 아닌 맵은 `LinkedHashMap`으로 얕게 복사해 `Collections.unmodifiableMap`으로 감쌌다. `dto`와 `beforeDTO`는 기존 참조를 유지한다. |
| `now-cm/now-cm-event/src/test/java/com/nowone/cm/event/abst/AbstractEventContractTest.java` | `:24–116`에서 빌더·수동 생성의 메타데이터 격리와 변경 거부, 빈 맵·null 정책, DTO 참조 보존, 이벤트 유형의 최종 필드 계약을 검증했다. |
| `now-cm/now-cm-event/build.gradle` | **허용 목록 예외:** `:25–27`에 테스트 전용 Lombok 설정을 추가했다. 테스트 소스 세트가 main 설정을 상속하지 않으므로 명시적 승인을 받아 테스트 픽스처 `@SuperBuilder`를 위한 `testCompileOnly`와 `testAnnotationProcessor`만 추가했다. 기존 `lombokVersion`을 재사용했으며 운영 의존성과 버전은 바꾸지 않았다. |
| `aiworks/working/2026_12/task_m100_176_stage1.md` | 단계 결정과 검증 결과를 기록했다. |

빌더 동작은 변경하지 않았다. 설치된 Lombok `1.18.48`의 `delombok -p` 출력에서 항목 수에 따라 `Collections.emptyMap()`, `Collections.singletonMap(...)`, 또는 빌더 항목을 새 `LinkedHashMap`으로 조립한 `Collections.unmodifiableMap(...)`을 생성하는 것을 확인했다. 따라서 두 경로 모두 맵 항목은 격리하지만 값 객체와 DTO는 깊게 복사하지 않는다.

## 검증

아래는 Stage 1·2를 함께 적용한 뒤 실행한 결과다.

| 실행 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | JUnit XML 기준 14건 실행, 14건 성공, 0건 실패, 0건 건너뜀. Stage 1 계약 6건과 Stage 2 계약 8건을 포함한다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 1 | 첫 검사에서 허용 범위의 Java 파일 3개에 포맷 위반이 있었다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessApply --console=plain` | 0 | 대상 모듈의 포맷 위반만 수정했다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 0 | 포맷 재검사 통과. |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | 빌더 단일 항목 단언을 보강한 뒤 다시 14건 실행, 14건 성공, 실패·건너뜀 0건. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 1 | 단언 보강 후 테스트 파일의 줄바꿈 포맷 위반 1곳을 확인했다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessApply --console=plain` | 0 | 대상 모듈의 해당 포맷 위반만 수정했다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 0 | 최종 소스 포맷 확인. |

## 남은 위험 및 다음 단계 진입 조건

- `params` 맵 구조는 변경할 수 없지만 값 객체와 DTO는 변경 가능하다. 발행자가 불변 DTO를 전달하거나 소비자가 처리 경계에서 별도 스냅샷을 취해야 한다.
- 소비 모듈 컴파일, 모듈 Javadoc 태스크, 전체 스위트, GenTest, 관리자 서버 테스트는 이번 위임의 검증 범위가 아니어서 실행하지 않았다. Graphify 갱신은 허용 파일 밖의 산출물을 변경할 수 있어 실행하지 않았다. 공통 기반 `now-cm/GLOSSARY.md`는 워크트리에 없었고 DBML 관련 변경은 없다.
- Stage 2 구현은 사전 일괄 승인된 범위에서 수행했다. 워크플로상 단계 전환을 확정하려면 오케스트레이터가 허용 범위와 검증 결과를 검토하고 Stage 1 커밋을 생성해야 한다.
