# #192 Stage 1 — 기준선과 테스트 골격

- M100 / `local/task192` / 승인된 Stage 1~3 범위. 분류: 테스트·문서·성능(MEDIUM). 아키텍처·소스 생성 매뉴얼, DBML과 용어집을 직접 참조했다. `java-coding-standards` 스킬 파일은 확인한 저장소 및 사용자 Claude 스킬 경로에서 찾지 못했으며 명시 타입·한국어 주석·Palantir 포맷 규칙을 직접 적용했다.
- `ShareHistoryTargetVersionTest`를 기존 단일 트랜잭션 기준선으로 삼았다. `ShareHistoryJPAdapterRepository.java:317`부터 대상 버전 조회를 확인했다. `ShareHistoryEntity.java:38`의 매핑에는 복합 유니크 키가 없으므로, 신규 동시성 테스트 골격에서만 DBML `share.dbml:416`의 키를 H2에 설치한다.
- 신규 `ShareHistoryConcurrentVersionTest.java`: 독립 H2, worker별 EntityManager/트랜잭션, 시작 및 조회 완료 래치, 지정 제약 위반 분류와 커밋 수 확인. 재시도·폴백은 작성하지 않았다.
- 신규 `EventSerializationCostMeasurementTest.java`: `persistence-jpa → persistence → share-cmm → now-cm-cmm/now-cm-event`의 `api project` 의존성을 확인했다. 기준선 Gradle 로그에도 두 공통 모듈의 태스크가 나타났다. 기존 클래스패스로 실제 이벤트와 JSON 유틸리티를 사용할 수 있어 의존성을 추가하지 않았다.

## 기준선 실행

신규 테스트가 포함되기 전 `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain` 종료 코드 `0`. 모듈 `build/test-results/test/TEST-*.xml`의 `tests/failures/errors/skipped` 집계 `21/0/0/0` (키 7, TTL 8, 그룹 쿼리 3, 버전 3).

```text
> Task :now-share:now-share-persistence-jpa:test
BUILD SUCCESSFUL in 59s
17 actionable tasks: 17 executed
```

기준선에는 동시 충돌 출력·성능 수치가 없다. 신규 산출물의 실행·포맷은 Stage 2~3에 기록한다. GenTest, 전체 스위트, 운영/공유 DB, Graphify 갱신은 제외했다.

## 남은 위험과 다음 단계 진입 조건

엔티티 생성 DDL만으로는 DBML 복합 유니크 동작을 확인할 수 없고, H2는 운영 DB와 동일하지 않다. 기준선 실패가 없고 테스트 전용 제약·격리 범위를 고정했으므로 Stage 2에서 신규 테스트의 실제 실행과 예외 분류를 확인할 수 있다. 커밋·승인 기록은 오케스트레이터 담당이다.
