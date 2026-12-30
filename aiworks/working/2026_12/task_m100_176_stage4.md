# Stage 4 검증 보고서 — EVT-03 공개 API Javadoc 복구

- GitHub: NowOne/now-msa #176 / #180 · 마일스톤: V1.0.0 (`m100`) · 브랜치: `local/task176`
- Batch 사전 승인 범위의 Stage 4. 구현·검증을 마쳤으며 단계 커밋은 오케스트레이터 담당이다.
- `java-coding-standards`의 공통 Java 규칙을 적용했다.

## 변경 및 D4 구현 지점

소스 경로는 `now-cm/now-cm-event/src/main/java/com/nowone/cm/event/` 기준이다.

- `EventPublisher.java:9`: 리스너 링크를 현 패키지로 연결했다.
- `EventHistoryService.java:20–26`, `EventListener.java:21–26`: 안내 단락을 목록 전에 닫도록 수정했다.
- `abst/AbstractEventHistoryService.java:17–18`, `abst/AbstractEventListener.java:28–29`: 암묵적 기본 생성자를 같은 접근 수준(`public`)과 빈 동작으로 명시하고 Javadoc을 붙였다. 라우팅·이력 처리 로직은 변경하지 않았다.
- `abst/AbstractEvent.java`는 수정하지 않았다.

## 검증

아래 각 명령의 `--dry-run`은 종료 코드 0이었다. 작업 그래프에 GenTest나 타 모듈 검증은 없었다. 실제 실행은 순차 수행했다.

| 명령 | 종료 코드 | JUnit 또는 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | 실행 15, 성공 15, 실패 0, 오류 0, 건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 1 | JUnit 해당 없음. 변경한 다섯 파일의 줄바꿈 형식 불일치 |
| `.\gradlew.bat :now-cm:now-cm-event:javadoc --console=plain` | 0 | JUnit 해당 없음. Javadoc 오류 0, 경고 0 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessApply --console=plain` | 0 | JUnit 해당 없음. 해당 모듈에만 적용 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` (재검사) | 0 | JUnit 해당 없음 |
| `.\gradlew.bat :now-cm:now-cm-event:build --console=plain` | 0 | `test UP-TO-DATE`, 추가 실행 없음 |

`now-cm/now-cm-event/build/test-results/test/`의 JUnit XML: 생성 계약 6건, 라우팅 계약 9건. Javadoc 기준선 오류 6건·경고 2건은 재현되지 않았다. Gradle의 JDK 네이티브 접근 경고 및 Gradle 10 호환성 안내는 Javadoc 진단과 별개다.

`now-cm/now-cm-event/build/docs/javadoc/com/nowone/cm/event/` 아래 다음 HTML 6개의 존재를 확인했다.

- `EventPublisher.html`, `EventHistoryService.html`, `EventListener.html`
- `abst/AbstractEvent.html`, `abst/AbstractEventHistoryService.html`, `abst/AbstractEventListener.html`

`EventPublisher.html:76`의 `href="abst/AbstractEventListener.html"`이 확인된 대상 파일을 가리킨다.

## 한계 및 다음 단계

- 전체 스위트, GenTest, 관리자 서버 테스트, DB 검증은 범위 밖이다. 문서 생성은 Spring 빈 등록이나 이력 소비 경로의 동작을 보장하지 않는다.
- Graphify 갱신은 허용 목록 밖 파일 쓰기를 피하기 위해 생략했다.
- 오케스트레이터가 Stage 4 검증과 문서 복구를 확인하고 단계 커밋을 남기는 것이 Stage 5 진입 조건이다. 최종 승인·통합은 별도다.
