# Stage 3 검증 보고서 — EVT-04 모듈 자동 회귀 테스트

- GitHub: NowOne/now-msa #176 / #179 · 마일스톤: V1.0.0 (`m100`) · 브랜치: `local/task176`
- Batch 사전 승인 범위의 Stage 3. 구현·검증을 마쳤으며 단계 커밋은 오케스트레이터 담당이다.
- `java-coding-standards`의 공통 Java·JUnit 규칙을 적용했다. 관련 공통 용어집(`now-cm/GLOSSARY.md`)은 없었다.

## 변경 및 D3 구현 지점

소스 경로는 `now-cm/now-cm-event/src/test/java/com/nowone/cm/event/abst/` 기준이다.

- `AbstractEventContractTest.java:15–113`: 라우팅 중복을 제거하고 생성 경로별 `params` 격리·null/빈 맵 정책, DTO 참조 보존, 빌더 재사용 시 유형 보존 테스트를 유지했다.
- `AbstractEventListenerRoutingTest.java:16–53`: `ADD`·`EDIT`·`REMOVE`의 대응 콜백 1회 및 동일 참조 전달, 그 외 유형·null 유형·null 이벤트의 무동작을 검증한다.
- `AbstractEventListenerRoutingTest.java:54–66`: 기본 구현이라면 등록 콜백이 호출되는 이벤트로 `on` 직접 재정의가 기본 라우팅을 대체하는지 검증한다.

## 검증

아래 명령 각각의 `--dry-run`은 종료 코드 0이었다. 작업 그래프에 GenTest나 타 모듈 검증은 없었다. 실제 실행은 순차 수행했다.

| 명령 | 종료 코드 | JUnit |
| --- | ---: | --- |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | 실행 15, 성공 15, 실패 0, 오류 0, 건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 1 | 해당 없음. 변경한 테스트 두 파일의 줄바꿈 형식 불일치 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessApply --console=plain` | 0 | 해당 없음. 해당 모듈에만 적용 |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` (재검사) | 0 | 해당 없음 |
| `.\gradlew.bat :now-cm:now-cm-event:build --console=plain` | 0 | `test UP-TO-DATE`, 추가 실행 없음 |

JUnit XML(`now-cm/now-cm-event/build/test-results/test/`): 생성 계약 6건, 라우팅 계약 9건.

## 한계 및 다음 단계

- Stage 3에는 Javadoc을 실행하지 않았다(기준선 오류 복구는 Stage 4). 전체 스위트, GenTest, 관리자 서버 테스트 및 DB 검증은 범위 밖이다. 이 테스트는 Spring 빈 등록, 트랜잭션 이벤트 수신, 이력 저장을 검증하지 않는다.
- Graphify 갱신은 허용 목록 밖 파일 쓰기가 제한되어 생략했다. 착수 전에 있던 `task_m100_176_consumer_audit.md`는 변경하지 않았다.
- 오케스트레이터가 Stage 3 변경과 검증 기록을 확인해 단계 커밋을 남기는 것이 Stage 4 진입 조건이다. 최종 승인·통합은 별도다.
