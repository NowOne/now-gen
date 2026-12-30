# #192 최종 결과보고서 초안

## 1. 요약

- **Issue / 마일스톤:** [NowOne/now-msa #192](https://github.com/NowOne/now-msa/issues/192), V1.0.0 (`m100`).
- **브랜치 / 기준 커밋:** `local/task192` / `b62edd72c` (`local/devel`, #191 완료 후).
- **커밋 목록:** `651302967` 수행·구현계획서 v1, `a37f8ee3f` Stage 1~3 테스트·조사·단계 기록. Stage 4는 미커밋.
- **승인 범위:** [계획서 v1 §6](../../plans/2026_12/task_m100_192.md)의 사전 일괄 승인(Stage 1~4), §5 허용 파일과 D1~D5에 한정.
- **결과:** H2 충돌 재현, 27컬럼 민감도 조사, 로컬 비용 지표 확보, 운영 후속 검증 설계 문서화. 운영 검증은 미실행이며 최종 승인 대기 중이다.

## 2. A1 동시 충돌 재현

인메모리 H2에서 **3/3회** 재현했다. 매회 독립 트랜잭션 4개 모두 버전 `1`을 읽었고, **1건 커밋·3건 충돌**했다. 예외 체인은 `org.hibernate.exception.ConstraintViolationException` → `org.h2.jdbc.JdbcSQLIntegrityConstraintViolationException` (SQLState `23505`, 제약명 `UK_SHARE_HISTORY_TARGET_VERSION`)이다. 커밋된 행만 남았고 충돌한 삽입은 이력에 남지 않았다. **D1: 재시도·폴백 로직은 추가하지 않았다.** [Stage 2 기록](../../working/2026_12/task_m100_192_stage2.md)

## 3. A2 필드 민감도·마스킹 제안

[`ShareHistoryEntity` 민감도 표](../../tech/2026_12/task_m100_192_field_sensitivity.md)에 27컬럼의 카테고리·컬럼·nullable·민감도·근거 파일:라인을 정리했다. 기본 조회에서 `hist_before`/`hist_after` 원문을 제외하고 제한된 감사 조회를 분리하며, 행위자 식별자는 가명화하고 IP·User-Agent·비정형 값은 최소화하는 방향을 제안한다. 저장소 정적 검색에서 이력 원문을 직접 출력하는 로그는 발견되지 않았지만 관리자 GraphQL에 원문 조회 필드가 있다. 런타임 로그는 확인하지 않았다.

## 4. A3 비용 측정 원문과 해석

기존 클래스패스의 실제 이벤트 및 `JsonUtil`을 사용했다. [Stage 3 기록](../../working/2026_12/task_m100_192_stage3.md)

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

단일 예제 DTO의 로컬 상대 비교 지표다. 이 세 실행에서 JSON 직렬화 비용이 더 컸으나 이벤트 생성 방식의 시간 순위는 일관되지 않았다. 할당량은 객체의 보유 크기가 아니며, 수치를 절대 성능 기준이나 운영 부하 측정으로 해석하지 않는다.

## 5. D1~D5 결정과 채택하지 않은 대안

| 결정 | 채택 범위 | 채택하지 않은 대안 |
|---|---|---|
| D1 | H2 격리 트랜잭션으로 충돌 재현·기록 | 재시도·폴백·락 등 충돌 보정 구현: 격리 수준과 중복 이력 영향은 별도 검증 필요 |
| D2 | 민감도 분류 및 마스킹·최소화 제안 | 스키마 축소·컬럼 제거 및 엔티티·조회 규약·로그 변경: 호환성, 롤백, 체크섬 영향 미검증 |
| D3 | 기존 클래스패스에서 상대 비교 지표 확보 | JMH 도입 및 절대 성능 기준 설정: 의존성·범위를 늘리지 않음 |
| D4 | B 항목 5건 검증 설계 | 운영 검증 직접 실행 또는 결과 추정 |
| D5 | 인메모리 H2 및 정적 분석으로 제한 | 운영·공유 DB, 운영 DDL, 전체 스위트, 관리자 전체 테스트, GenTest, Graphify, DBML·엔티티 변경 |

## 6. 검증 결과

JUnit XML 집계 순서는 테스트/실패/오류/건너뜀이다.

| 단계 | 명령 | 종료 코드 | JUnit XML |
|---|---|---:|---|
| Stage 1 기준선 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain` | 0 | 21/0/0/0 |
| Stage 2~3 실행 1 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain` | 0 | 23/0/0/0 |
| Stage 2~3 실행 2 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain --rerun` | 0 | 23/0/0/0 |
| Stage 2~3 실행 3 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain --rerun` | 0 | 23/0/0/0 |
| Stage 2 포맷 최초 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessJavaCheck --console=plain` | 1 | 해당 없음 |
| Stage 2 모듈 포맷 적용 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessApply --console=plain` | 0 | 해당 없음 |
| Stage 2 포맷 재확인 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessJavaCheck --console=plain` | 0 | 해당 없음 |
| Stage 4 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain` | 0 | 23/0/0/0 |
| Stage 4 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessJavaCheck --console=plain` | 0 | 해당 없음 |

Stage 4 두 작업은 `UP-TO-DATE`였으며, 기존 `build/test-results/test/TEST-*.xml` 6개를 직접 집계했다. Stage 4에서 테스트가 다시 실행된 것은 아니며 포맷 적용도 하지 않았다.

## 7. 증명되는 것과 증명되지 않는 것

| 증거 | 한계 |
|---|---|
| H2 격리 트랜잭션에서 동일 버전 읽기 및 유니크 충돌 재현 | 실제 MariaDB·Oracle, 운영 동시성·이벤트 프록시 동작을 증명하지 않음 |
| 단일 DTO와 실제 코드 경로의 로컬 상대 비용 | 절대 성능, 운영 부하나 종단 간 처리량을 증명하지 않음 |
| 정적 검색에서 이력 원문 직접 출력 로그 미발견; 관리자 GraphQL 원문 필드 존재 | 런타임 로그 노출 여부나 원문 접근 정책의 적정성을 증명하지 않음 |
| B1~B5 검증 절차·환경·기대 증거 설계 | 다섯 항목 모두 미검증 |

## 8. B 항목 검증 설계

[후속 검증 설계](../../tech/2026_12/task_m100_192_followup_verification_plan.md): B1 MariaDB·Oracle 실행 계획·인덱스·NULL, B2 운영 유니크·파티션 제약, B3 관리자 전체 컨텍스트 부팅, B4 운영 프록시 순서·스레드풀·재시도 정책, B5 기존 중복 버전 보정. 유니크 제약 의존·애플리케이션 재시도·DB 락의 비교 검증 요건도 포함한다.

## 9. 남은 위험과 후속

운영에서 충돌 시 이력이 누락되는지, 원문 노출 및 최소화가 감사·롤백·체크섬·API 호환성에 어떤 영향을 미치는지 미검증이다. 재시도 도입, 스키마 축소, B1~B5 운영 검증은 별도 이슈 후보이며 이번에 등록하거나 구현하지 않았다.

## 10. 승인 상태

현재 `FINAL_REPORT_DRAFTED`이며 Stage 1~4 사전 일괄 승인은 최종 승인이 아니다. **최종 보고서 승인 → `local/devel` 병합 → `devel` push → Issue #192 종료**는 각각 별도 승인 대상이며 모두 대기 중이다. 이번 Batch에서는 수행하지 않았다.
