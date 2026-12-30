# Stage 5 검증 보고서 — EVT-05 대상 유효성 검사

- GitHub: NowOne/now-msa #176 / #181 · 마일스톤: V1.0.0 (`m100`) · 브랜치: `local/task176`
- Batch 사전 승인 범위의 Stage 5. 구현·검증을 마쳤으며 단계 커밋은 오케스트레이터 담당이다.
- `java-coding-standards`의 공통 Java·JUnit 규칙을 적용했다.

## 변경 및 D5 구현 지점

- `now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEvent.java:20–23,208–222`: 생성자 로직을 유지하고, 이력 저장 등 소비 경계에서 쓸 `hasValidTarget()`을 추가했다. 이벤트 유형, 대상 유형, 대상 식별자가 모두 null이 아니고 `String.isBlank()`가 거짓일 때만 통과한다.
- `now-cm/now-cm-event/src/test/java/com/nowone/cm/event/abst/AbstractEventTargetValidationTest.java:13–54`: 각 필드의 null, 빈 문자열, 공백·탭·줄바꿈 및 유니코드 공백과 정상 조합을 검증한다. 대상 미확정 이벤트는 생성할 수 있으며, 정상값 검사는 라우팅 유형 목록에 의존하지 않는다.

## 검증

아래 각 명령의 `--dry-run`은 종료 코드 0이었다. 작업 그래프에 GenTest나 타 모듈 검증은 없었다. 실제 실행은 순차 수행했다.

| 명령 | 종료 코드 | JUnit 또는 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | 실행 29, 성공 29, 실패 0, 오류 0, 건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 1 | JUnit 해당 없음. 변경한 두 Java 파일의 줄바꿈 형식 불일치 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessApply --console=plain` | 0 | JUnit 해당 없음. 해당 모듈에만 적용 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` (재검사) | 0 | JUnit 해당 없음 |
| `.\gradlew.bat :now-cm:now-cm-event:javadoc --console=plain` | 0 | JUnit 해당 없음. Javadoc 오류 0, 경고 0 |
| `.\gradlew.bat :now-cm:now-cm-event:build --console=plain` | 0 | `test UP-TO-DATE`, 추가 실행 없음 |

`now-cm/now-cm-event/build/test-results/test/`의 JUnit XML: 생성 계약 6건, 라우팅 계약 9건, 대상 검증 14건. Stage 4에서 확인한 Javadoc 대상 6개가 모두 존재하며, `now-cm/now-cm-event/build/docs/javadoc/com/nowone/cm/event/abst/AbstractEvent.html:479–484`에서 `hasValidTarget()`과 생성 호환 정책을 확인했다.

## 한계 및 다음 단계

- 소비 경계 적용은 #183에 남긴다. 이번 단위 테스트는 실제 빈 등록·이력 저장·비동기 컨텍스트 전파를 검증하지 않는다. 전체 스위트, GenTest, 관리자 서버 및 DB 검증은 범위 밖이다.
- Graphify 갱신은 허용 목록 밖 파일 쓰기를 피하기 위해 생략했다. 착수 전부터 있던 소비 감사 초안은 수정하지 않았다.
- 오케스트레이터가 Stage 5 검증 및 범위를 확인하고 단계 커밋을 남긴 후 Stage 6의 소비 모듈 정적 감사, 최종 결과보고서 및 todo 갱신을 진행한다. 최종 승인·통합은 별도다.
