# [#254](https://github.com/NowOne/now-msa/issues/254) 그룹 이동 시 순번 충돌 방지와 유일 제약 확인 · 구현계획 v1

[수행계획 v1](task_m100_254.md)의 1안을 적용한다. 예를 들어 A 아래 3번인 B를 D로 옮길 때 D의 3번에 E가 있으면 이름 변경까지 함께 거부한다. 사용자가 위치를 지정하려면 전용 이동 명령을 사용한다.

이 작업은 Batch 모드로 진행됩니다 — Stage 1~4 자동 승인. [허용 파일과 예산](task_m100_254.md#4-허용-파일과-예산)은 적극 실행 120분·21파일·6커밋이다. 구현계획과 소스·테스트·문서 변경 및 실행 승인 전까지 운영 코드와 테스트는 수정하지 않는다.

## 1. 입력과 결과

| 요청 | 처리 기준 | 커밋 시 확인 |
|---|---|---|
| 일반 수정, 부모 생략 또는 동일 부모 | 기존 순번 유지. 자기 자신의 순번과 충돌하지 않는다. | 이름 등 허용 필드만 변경, EDIT 한 건, 하위 갱신 없음 |
| 일반 이동, 새 부모에 기존 순번이 비어 있음 | 요청 순번을 무시하고 저장 순번 유지 | 본인과 하위 경로·깊이 갱신, EDIT 한 건 |
| 일반 이동, 새 부모에 같은 순번이 존재 | `sortOrder`의 `ALREADY_REGISTERED_VALUE`로 전체 거부 | 이름·부모·경로·깊이·순번 불변, 저장·하위 갱신·발행 없음 |
| 전용 이동 또는 정렬 | 처음 또는 지정한 형제 다음에 배치하고 기존 형제들의 상대 순서 유지 | 부모 변경 시 하위 갱신과 PATH_CHANGE 각 한 번. 같은 부모의 재정렬은 둘 다 없음 |
| 실패 또는 트랜잭션 롤백 | 형제 순번까지 같은 트랜잭션에서 복원 | 별도 트랜잭션으로 재조회하고 커밋 후 처리 0건 확인 |

루트 이동은 전용 명령만 허용한다. 일반 이동에서 숫자 순번의 동등성을 확인하며 저장값이 NULL인 경우를 0으로 변환하지 않는다. 부모가 NULL인 루트 및 순번이 NULL인 기존 행은 별도로 집계하고 실제 DB의 유일 키 동작을 기록한다. 임의로 기존 자료의 순번을 재배정하지 않는다.

## 2. 구현 경계와 저장 순서

```text
일반 수정 → 기존 상태·유형 검증 → 실제 부모 변경 여부
  ├─ 위치 유지 → 저장된 구조 유지
  └─ 이동 → 목적지 부모 잠금 → 부모·순환·유형 검사 → 저장 순번 점유 확인
              ├─ 충돌 → 업무 오류로 전체 거부
              └─ 비어 있음 → 저장 → 하위 경로 갱신 → EDIT

전용 이동 → 기존 공통 검증과 잠금 → 형제 순번 조정 → 대상 저장 → 부모 변경 시 하위 갱신과 PATH_CHANGE
```

- [일반 수정](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L89)에서 실제 부모가 달라진 경우에만 [기존 잠금](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L209)으로 읽은 부모를 사용한다. 부모 미존재·자기 자신·자손·타 유형 및 상태 변경 거부를 유지한다. 잠금 전의 중복 조회에 의존하지 않는다.
- [HR 저장소 계약](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupRepository.java)에 목적지의 순번 점유 여부를 확인하는 메서드를 둔다. [JPA 저장소](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupJPARepository.java)에 부모·순번 조건의 JPQL을 선언한다. 상태·그룹 유형으로 걸러내지 않는다. 잠금 대기 전에 생성된 조회 시점에 의존하지 않도록 대상 행 확인에는 잠금 조회를 사용한다. 조회를 위해 엔티티 전체 목록을 순회하지 않는다. 경합 시 최종 방어는 실제 DB 제약이며 모든 DB 오류를 순번 충돌로 변환하지 않는다.
- [전용 이동](../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L326)의 호출 순서를 유지한다. 현재 HR 형제 일괄 증가가 연속 순번을 옮길 때 일시적으로 중복될 수 있다. 대상 순번이 3·4라면 4 → 5를 먼저, 3 → 4를 다음에 처리한다. HR 어댑터에서 대상 OID를 순번 순서로 구하고 증가 시 큰 쪽부터, 감소 시 작은 쪽부터 JPQL 변경을 실행한다. SQL의 암묵적 행 처리 순서나 JPA 변경 감지 순서에 기대지 않는다. 부모 범위와 기준 순번 초과 조건, 루트 분기, 변경 건수 및 영속성 컨텍스트의 최신 상태를 보존한다. 갱신 대상에 비례해 쿼리가 늘어나는 비용을 기록한다.
- [그룹 서비스 계약](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java#L16)과 [소속 규칙](../../../docs/reference/now-hr/membership.md#L45)에 충돌과 전용 이동 사용 기준을 명시한다. 공통 트리, GraphQL, UI, 운영 DDL과 엔티티 선언은 변경하지 않는다. #241·#251~253의 검증을 유지한다.

## 3. 단계별 구현과 수락 검사

### 1단계 · 일반 이동 충돌

[서비스 단위 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)에서 부모만 바뀌고 기존 순번 3과 이름 변경, 요청 순번 0이 함께 들어오는 경우를 검사한다. 먼저 공개 `edit` 경계에서 기존 저장소 동작을 재현한다. 신규 저장소 메서드가 없어 컴파일에 실패하는 형태로 시작하지 않는다. 오류 미발생을 확인한 뒤 최소 수정하고 같은 검사를 통과시킨다. 새 부모가 기존 순번을 점유한 경우에만 거부한다. 부모 생략·동일 부모·빈 목적지·상태 및 유형 오류도 회귀 검사한다.

### 2단계 · 실제 제약과 전용 정렬

- [기존 격리 DB 지원](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java#L59)에서 테스트별 독립 H2와 실제 JPA 어댑터를 사용한다. [기존 이동 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L298)의 [H2 하위 경로 SQL](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.h2.xml)을 재사용한다. 테스트 전용 `hr/group-order/unique-keys-h2.sql`은 새 검사에서만 적용한다. 다른 테스트의 초기 스키마를 변경하지 않는다.
- 새 `HrGroupOrderIntegrationTest`에서 실제 부모·순번 유일 키가 직접 중복 쓰기를 거절하는지 먼저 확인한다. 같은 순번의 비활성 형제, 빈 순번으로 이동, 같은 부모 수정, 연속된 형제 앞·사이 삽입, 전용 루트 이동을 커밋 후 재조회한다.
- 전용 정렬은 현재 동작의 통과 기준선을 먼저 확인한다. H2가 한 문장 내 중복을 허용해도 DB별로 같다고 판단하지 않는다. 순서 보장 변경은 기존 결과를 유지하는 리팩토링으로 검증한다. 실제 업무 실패가 있다면 해당 사례를 별도 RED로 먼저 확인한다.

### 3단계 · 경합과 복원

독립 트랜잭션 두 개에서 서로 다른 출발지의 같은 순번을 같은 비루트 부모로 이동한다. 동기화 장치로 첫 트랜잭션의 잠금 유지와 두 번째 요청 진입을 맞추고 대기 시간을 제한한다. 임의 지연이나 임의 예외 허용으로 통과시키지 않는다. 커밋 후 성공 1건·지정 업무 오류 1건, 목적지 해당 순번 1건, 실패한 쪽 원위치 보존과 성공 이벤트 1건을 대조한다.

일반 이동과 전용 이동은 저장·하위 갱신 후 flush 및 재조회로 변경을 확인한 다음 실패를 유도한다. 별도 트랜잭션에서 본인·자손·형제 전후를 대조한다. 트랜잭션 중 발행과 커밋 후 처리를 구분해 롤백된 변경의 커밋 후 이벤트가 없음을 단언한다.

### 4단계 · DB별 근거와 최종 검증

[DBML](../../../docs/db/dbml/hr.dbml#L69)의 그룹 부모·순번, 그룹 유형·ID와 [사용자 ID·이메일 해시](../../../docs/db/dbml/hr.dbml#L208)를 엔티티 초기 H2 및 제약 적용 H2에서 대조한다. 중복 탐지용 합성 자료와 제약 적용 성공 사례를 분리한다. 메타데이터, 실제 중복 쓰기 거부, NULL 허용 결과를 기록한다. [이행 안내](../../../docs/reference/now-hr/membership-migration.md#L18)에 기존 중복 확인, 적용·복원 순서, 지원 DB별 실측 여부와 미검증 항목을 갱신한다. 운영 데이터는 읽거나 변경하지 않는다.

## 4. 명령과 판정

아래 선별 명령과 [수행계획 §5의 A·I·B·J](task_m100_254.md#5-검사와-중단-기준)에 각각 --dry-run을 먼저 적용한다. 소스 생성·자동 포맷 태스크를 실행하지 않는다.

```sh
# R1 · 일반 수정 충돌 한 건의 RED와 GREEN
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupServiceTest.rejectsOccupiedOrderOnMove'
# R2 · 제약과 정렬
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupOrderIntegrationTest'
# R3 · 경합과 롤백
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupOrderIntegrationTest.concurrentMoves' --tests '*HrGroupOrderIntegrationTest.rollsBack*'
```

| 단계 | 필수 명령 | 비교 검사 |
|---|---|---|
| 1 | R1 → A → B | J |
| 2 | R2 → A → I → B | J |
| 3 | R3 반복 → A → I → B | J |
| 4 및 독립 검증 | A → I → B | J |

B의 344건과 추가 사례는 이전 XML을 다음 실행 전에 분리해 이름·횟수로 대조한다. 각 단계에서 누락·건너뜀·오류·실패가 없어야 한다. J의 기존 HrUserMetaJPAdapterRepository.java 175행 공백 8자 외의 위반, 컴파일·환경 실패, 예상과 다른 RED는 중단한다. 필수 검사는 종료 0이어야 한다. 변경 후 `git diff --check`, 변경 목록과 승인 범위를 확인하고 운영 코드 변경 시 Graphify를 갱신한다.

각 단계 결과와 변경을 함께 커밋한다. 단계별로 이전 상태를 복구할 수 있게 하고 운영 이행은 실행하지 않는다. 구현에 참여하지 않은 검증자가 `6c62b28eddfd9b247e44dfc8d73ae2f961535fd7`부터 전체 변경과 공식 수락 기준을 확인해 단일 검증 보고서에 기록한다. FINAL PASS 후 최종 보고와 승인 요청을 진행한다. 병합·이슈 종료는 별도 승인 대상이다.
