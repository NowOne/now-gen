# #192 Stage 3 — 이벤트 비용 지표와 이력 최소화 제안

M100 / `local/task192` / 승인된 Stage 1~3 범위. `EventSerializationCostMeasurementTest.java`에서 `ShareConfig.Event` 빌더와 수동 생성자, 미리 생성한 `ShareConfig.DTO`의 `JsonUtil.objectToString`만 측정했다. 두 공통 모듈은 기존 `api` 전이 클래스패스에 있었고 의존성·JMH 추가는 없다. 로컬 Windows Temurin 25.0.3, 경로별 워밍업 10,000회 후 측정 10,000회. `System.nanoTime`과 `ThreadMXBean.getThreadAllocatedBytes`를 사용했으며 volatile 결과 저장 오버헤드도 포함된다.

| 실행 | 명령 | 종료 | JUnit XML 테스트/실패/오류/건너뜀 |
|---|---|---:|---|
| 1 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain` | 0 | 23/0/0/0 |
| 2·3 (각각) | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain --rerun` | 0 | 23/0/0/0 |
| 최종 포맷 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessJavaCheck --console=plain` | 0 | 해당 없음 |

측정 테스트의 XML은 매회 `1/0/0/0`이었다. `system-out` 원문(3줄씩 1·2·3회):

```text
cost event-builder warmup=10000 iterations=10000 ns/op=57.52 bytes/op=43.95
cost event-constructor warmup=10000 iterations=10000 ns/op=76.13 bytes/op=32.00
cost dto-json warmup=10000 iterations=10000 ns/op=8555.18 bytes/op=2176.26

cost event-builder warmup=10000 iterations=10000 ns/op=95.09 bytes/op=42.92
cost event-constructor warmup=10000 iterations=10000 ns/op=65.84 bytes/op=32.00
cost dto-json warmup=10000 iterations=10000 ns/op=18736.96 bytes/op=2176.26

cost event-builder warmup=10000 iterations=10000 ns/op=94.72 bytes/op=62.94
cost event-constructor warmup=10000 iterations=10000 ns/op=83.96 bytes/op=32.00
cost dto-json warmup=10000 iterations=10000 ns/op=18066.84 bytes/op=2176.02
```

**절대 성능 기준이 아닌 지표성 측정**이다. 이 입력에서는 JSON 직렬화 시간·할당이 이벤트 생성보다 높았고, 두 생성 경로의 시간 순위는 실행마다 같지 않았다. 단일 DTO·빈 이벤트 메타데이터·고정 순서만 사용했고, JIT·GC·스케줄링을 통제하지 않았다. 할당은 단일 스레드 누적 할당량의 차이로 상주 힙 크기와 다르다. 발행·리스너·DB·실제 업무 경로는 측정하지 않았다.

[필드 민감도 제안](../../tech/2026_12/task_m100_192_field_sensitivity.md)에 27개 컬럼을 분류했다. 원문 스냅샷·행위자/접속 정보·비정형 문자열을 우선 보호하고, 기본 조회에서 원문 제외 및 제한된 감사용 상세 조회를 제안한다. 저장 최소화는 체크섬·롤백·관리 API 호환성을 확인한 뒤 검토한다. 정적 탐색으로 원문의 직접 로깅은 발견하지 못했지만, 관리자 GraphQL 조회 계약에 원문 필드가 있다.

**남은 위험·Stage 4 진입 조건:** 운영 프로파일의 로그·예외 경로, 실데이터 분포·부하, 운영 제약과 호출 트랜잭션, 권한·보존·롤백 계약은 미검증이다. 승인된 운영 검증 범위·데이터 접근 및 호환성 기준을 별도 확정한 후 진행한다. 운영/공유 DB·운영 DDL·GenTest·전체 스위트·관리자 서버 전체 테스트·Graphify 갱신은 미실행이다. 코드·스키마·로그는 변경하지 않았다(신규 테스트·문서만 추가).
