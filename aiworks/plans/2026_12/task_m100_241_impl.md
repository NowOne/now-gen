---
provider: github
project: NowOne/now-msa
issue: 241
milestone: m100
release_milestone: V1.0.0
branch: local/task241
base_commit: a1671f41fdfb802f57358ccdd1e09545dda01788
version: 1
task_plan_version: 1
mode: BATCH
task_types: [DATABASE, BUG_FIX, TEST, DOCUMENTATION]
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
approved_on: 2026-12-14
---

# [#241](https://github.com/NowOne/now-msa/issues/241) HR-02 소속 데이터 제약과 동시 변경 무결성 구현계획서 v1

**같은 사용자의 소속 변경은 업무 사용자 행을 잠근 뒤 최신 소속을 확인하고 한 트랜잭션에서 저장한다.** 소속이 없는 첫 등록에도 같은 기준을 적용한다. 대표는 사용자별로 한 곳만 유지하고, 일반 소속은 같은 그룹에 다시 가입하더라도 기간이 겹치지 않으면 새 행을 허용한다.

2026-12-14 · NowOne · V1.0.0 · Full / HIGH · `local/task241` · 기준 `a1671f41f`

[수행계획서 v1](task_m100_241.md)과 업무 기준, 이 구현계획 v1은 2026-12-14 작업지시자가 승인했다. 신규 메서드와 테스트 이름은 제안이며 명령과 검증 결과는 실행 후 단계별 보고서에 기록한다.

## 1. 변경 범위와 책임

| 대상 | 변경 계획 |
| --- | --- |
| [소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java) | 단건·일괄 쓰기 잠금, 부분 수정 재조회, 대표 해제 뒤 남을 일반 소속의 충돌 검사, 기존 이벤트 발행 조건 유지 |
| [소속 저장소](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java) | 사용자 잠금, 현재 소유자 식별과 잠금 후 관계 재조회에 필요한 최소 메서드만 추가한다. JPA 타입은 노출하지 않는다. |
| [JPA 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java) · [소속 쿼리](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java) | 기존 EntityManager로 사용자 잠금과 최신 행 재조회를 구현한다. 대상 OID로 대표 해제 범위를 한정하고 기존 중복 집계 쿼리를 재사용한다. |
| [DBML](../../../docs/db/dbml/hr.dbml) · [소속 엔티티](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupUserEntity.java) | 비교 결과를 반영해 사용자·그룹 복합 유일 키를 재가입과 양립하는 조회 인덱스로 바꾼다. 활성 대표 전용 제약은 적용 DB별 DDL로 검증한다. |
| [그룹](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupEntity.java) · [사용자](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrUserEntity.java) · [공통 상속 필드](../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) | 제약 차이와 처리 근거를 기록한다. 그룹 정렬과 사용자 ID·이메일 유일 키는 소속 변경과 분리하며 이 단계에서 일괄 적용하지 않는다. |
| [서비스 모듈 빌드](../../../now-hr/now-hr-service-default/build.gradle) · [서비스 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java) · [기간 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java) | 필요한 JPA 구현·Spring 테스트·ModelMapper·H2 의존성은 테스트 범위에만 추가한다. 기존 사용자·부서 검증과 부분 수정 단언을 유지한다. |
| 신규 테스트와 문서 | 같은 테스트 패키지에 `HrGroupUserConcurrencyIntegrationTest`, `HrGroupUserSchemaIntegrationTest`와 공용 격리 DB 준비 코드를 둔다. 격리용 DDL은 모듈의 `src/test/resources/hr/group-user/`에 둔다. [소속 규칙](../../../docs/reference/now-hr/membership.md)과 신규 `docs/reference/now-hr/membership-migration.md`에 적용·복구 절차를 기록한다. |

기존 엔티티 재생성, 공통 모듈 변경, GraphQL 계약 변경, 운영 DB 접속·수정, 배포는 제외한다. [소스 생성 규칙](../../../docs/manual/source-generation-workflow.md)에 따라 생성 테스트를 호출하지 않는다. 새 테스트에는 업무 조건·입력 이유·기대 결과를 Javadoc으로 적고 잠금 순서와 예외적인 분기에 한국어 주석을 남긴다.

## 2. 요청별 트랜잭션과 잠금 순서

```text
[등록은 입력 사용자, 수정은 기존 사용자와 입력 사용자를 식별]
  └─ OID 중복 제거·오름차순 → [업무 사용자 행 잠금]
       └─ 최신 상태 재조회 → [소유자·대표 자격·기간 검사]
            ├─ 충돌 또는 저장 실패 → [전체 롤백]
            └─ 유효 → [필요한 기존 대표만 해제] → [저장] → [커밋 후 이력 확인]
```

1. **잠금 경계** — 기존 서비스의 쓰기 트랜잭션에서 `lockUserForMembershipChange(userOid)`를 호출한다. [그룹 저장소의 비관적 잠금](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupJPARepository.java)을 참고해 같은 영속성 컨텍스트에서 `HrUserEntity`에 `PESSIMISTIC_WRITE`를 적용한다. 사용자 행이 없으면 기존 사용자 검증 오류로 거부한다. 잠금 전용 독립 트랜잭션을 열지 않는다.
2. **미리 읽은 값의 한계** — `edit`·`remove`·`terminateAdditionalGroupRelation`은 소속 OID로 사용자 OID만 먼저 읽는다. 잠금 후 소속을 DB에서 재조회하며, 캐시된 엔티티는 해당 행만 갱신한다. 소유자가 잠그지 않은 사용자로 바뀌면 추가 잠금을 뒤늦게 얻지 않고 요청 전체를 중단한다. 누락 행과 변경 충돌을 구분하고 기존 오류 계약을 확인한다.
3. **동시 요청의 가시성** — 격리 DB에서 실제 격리 수준과 잠금 대기 후 선행 커밋의 가시성을 기록한다. 이전 조회 스냅샷이 유지되는 환경에서는 대표 조회와 기간 판정에 최신 행을 읽는 잠금 조회를 사용해 재검증한다. 집계 쿼리에 무조건 잠금을 붙이지 않는다. 대상 DB에서 최신 상태 확인이 불가능하면 해당 환경의 적용을 보류한다.
4. **여러 사용자** — 사용자 변경 수정은 원본과 목적지 OID를 정렬해 잠근다. 원래 사용자에게 필수 대표가 사라지는 이전은 허용하지 않는다. [공통 addAll](../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java)은 입력 순서로 단건 등록을 반복한다. HR에서만 대상 사용자들을 먼저 정렬해 잠그고 원래 입력 순서대로 검증·저장한다. 서로 반대 순서의 일괄 요청도 검증한다.
5. **간접 호출** — [시스템 사용자 등록](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)은 같은 트랜잭션에서 새 사용자를 저장한 직후 소속을 추가하므로 잠금 조회 전에 새 사용자 행이 보이는지 확인한다. [입사 확정](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java)은 바깥 트랜잭션을 유지한다. `cleanupForOut`은 사용자 잠금 후 목록을 읽는다. `resign`의 사용자 상태 변경 전체를 묶는 작업은 별도 범위다.

### 대표 변경 시 남는 행

- 활성 대표가 없으면 최초 지정한다. 같은 소속의 부서만 바뀌면 그 행을 직접 갱신하고 기존 값으로 이벤트를 구성한다. 다른 행으로 교체할 때만 이전 대표가 `N/ENABLED`로 남는다.
- 남을 행의 기존 기간으로 같은 사용자·그룹의 활성 일반 소속을 검사한다. 승격될 행은 일반 소속에서 빠지므로 해당 OID를 제외한다. 제3의 일반 소속과 겹치면 `periodOverlap`으로 거부한다. 이미 대표가 여러 건이면 임의로 한 건을 선택하거나 일괄 해제하지 않고 데이터 정합성 오류로 중단한다.
- 해제는 이전 OID·사용자·대표 표시·상태가 예상과 일치하는 한 행에만 적용하고 변경 건수를 확인한다. 기존 벌크 갱신의 flush와 clear 뒤에는 과거 관리 객체를 다시 저장하지 않는다. 변경 전 DTO를 보존하고 새 대표 저장 뒤 부서가 바뀐 경우에만 이벤트를 한 건 발행한다.
- [이력 리스너](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java)는 커밋 후 비동기로 실행된다. 발행 요청과 커밋 후 이력 생성을 따로 관찰한다. 트랜잭션 롤백 시 새 이력이 남지 않아야 한다.

### 일반 소속의 기간 검사

등록은 시작을 필수로 하고 종료 생략·0은 `END_TIME`으로 보정한다. 수정은 잠금 이후 읽은 값과 입력을 합쳐 검사하고 생략한 필드는 유지한다. 같은 사용자·그룹, `orgYn=N`, `itemStatus=ENABLED`인 다른 행에 대해 **기존 시작 < 요청 종료이고 기존 종료 > 요청 시작**이면 충돌이다. 자기 OID는 수정에서만 제외한다. 종료 변경·재활성화도 최종 구간을 검사한다. 기존 null 종료, 0, `END_TIME`과 현재 JPQL의 대체값에 대한 경계 테스트를 먼저 둔다. 저장 데이터의 의미가 불분명하면 일괄 변환을 중단한다.

## 3. 단계별 구현과 완료 조건

### 1단계 · 격리 DB 구성과 현행 제약 대조

[기존 동시성 테스트](../../../now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/CmsRouteConcurrencyIntegrationTest.java)를 참고한다. 테스트별로 고유한 H2 메모리 DB와 단일 스키마를 만들고 실제 HR 엔티티 3개, JPA 저장소·어댑터, 검증기, 트랜잭션이 적용된 소속 서비스를 연결한다. 업무 데이터는 합성값만 쓴다. 서버 프로필과 기존 파일 DB는 사용하지 않는다.

- 비교 자료를 DBML, 엔티티 선언, 격리 DB 실제 메타데이터, 운영 적용 DDL로 구분한다. JDBC의 `getColumns`, `getPrimaryKeys`, `getIndexInfo`와 제약 정의를 이용해 열 순서·유일 여부·null 허용·기본값을 대조한다. 자동 생성한 PK·FK 인덱스는 별도 표시한다.
- 운영 자료는 DB 담당자가 제공한 제품·버전, 격리 수준, 세 테이블의 비식별 DDL과 제약·인덱스 정의를 사용한다. 행 데이터나 접속 정보는 받지 않는다. 미제공 항목은 미확인으로 남기고 운영 일치 판정은 보류한다.
- 현재 모델에서 사용자·그룹 유일 키를 적용한 경우와 생략한 경우를 따로 재현한다. 첫 경우에는 인접 재가입 차단, 두 번째 경우에는 서로 다른 두 대표를 직접 삽입할 수 있는지를 기록한다. 재현용 기존 모델과 변경 후 검증용 스키마를 섞지 않는다.
- 두 작업 스레드에 각각 별도 연결과 트랜잭션을 할당한다. 시작 장벽에서 두 요청을 출발시키고, 수정 전에는 테스트 전용 관찰 지점에서 양쪽 조회가 쓰기보다 앞서도록 순서를 제어한다. 잠금 적용 후에는 두 번째 요청이 도달할 수 없는 잠금 내부 장벽을 제거하고, 첫 요청의 커밋 전후에 두 번째 요청이 읽은 값을 확인한다.
- **완료 조건**은 세 테이블 대조표, 두 경합의 변경 전 관찰 결과, 롤백 실험 준비와 기존 테스트 기준선이다. 예상한 실패의 요청별 결과와 SQL 실행 순서를 남긴다. 실패 재현이 안 되면 원인을 확인하며, 다음 단계로 넘기기 위해 단언을 완화하거나 테스트를 비활성화하지 않는다.

### 2단계 · 대표 단일성과 실패 복구

대표 동시 등록 테스트부터 실행해 실패를 확인한 뒤 사용자 잠금, 대표 재조회, 해제 대상 한정, 변경 이벤트 조건을 차례로 적용한다. 같은 행의 부서 변경과 다른 행 승격을 나눠 검사한다. 기존 소속이 없는 첫 등록에도 행 잠금이 실제로 걸리는지 확인한다.

해제 직후 저장소 호출에서 실패를 주입하는 경우와 실제 DB 제약 위반으로 flush 또는 커밋이 실패하는 경우를 분리한다. 별도 트랜잭션에서 이전 대표의 OID·부서·상태 복원, 새 대표 부재, 커밋 후 이력 0건을 확인한다. 성공 사례는 커밋 후 검증용 이력 수신기가 완료될 때까지 기다리며, 비동기 미실행을 성공으로 세지 않는다.

### 3단계 · 일반 소속 중복 방지와 재가입

같은 사용자 잠금 안에서 검사와 쓰기를 마친다. 기존 저장소의 중복 건수 조회와 자기 행 제외 조건을 유지한다. 수정, 종료, 비활성화, 재활성화, 퇴사 정리와 일괄 입력을 같은 규칙으로 검증한다. 이전 대표가 일반 소속이 되는 경우에는 승격 대상과 제3의 행을 구별한다.

- DBML의 `uk_now_hr_group_user_comp_user_group`을 대체할 비유일 인덱스 후보는 `(user_oid, group_oid, org_yn, item_status, start_time, end_time)`이다. 기존 인덱스와 실행 계획을 비교해 중복 생성을 피한다. 승인된 정의에 맞춰 엔티티와 테스트 DDL을 직접 정리한다.
- 격리 H2에서 활성 대표일 때만 사용자 OID를 갖고 나머지는 null인 계산 열과 유일 인덱스를 시험한다. 일반 행이 여러 건 들어가고 활성 대표 중복만 거절되는지를 직접 쓰기로 검증한다. 실제 대상 DB에서는 제품·버전에 따라 조건부 유일 인덱스 또는 계산 열 방식 중 지원되고 검증된 안을 채택한다. 단순 `(user_oid, org_yn, item_status)` 유일 키는 여러 일반 소속을 차단하므로 제외한다.
- 직접 SQL이나 다른 애플리케이션이 사용자 잠금을 거치지 않으면 일반 기간 중복을 우회할 수 있다. 외부 쓰기 경로 유무와 같은 규칙 적용 여부를 확인한다. 추가 DB 전용 제약이나 외부 서비스 변경이 필요하면 범위를 보고한다.

### 4단계 · 이행·복구 리허설과 회귀

같은 합성 데이터에서 적용 전·후와 복구 후의 행 수, 키, 대표 수, 기간 충돌 수를 비교한다. 정상·기존 충돌·재가입 이후 복구 불가 사례를 모두 실행한다. [ADR 0002](../../../docs/adr/0002-now-hr-representative-department-policy.md)와 [ADR 0003](../../../docs/adr/0003-now-hr-groupuser-period-model.md)의 과거 설명과 최종 구현의 차이를 기록한다. 신규 실패가 없고 승인한 수락 조건별 근거가 있어야 최종 승인을 요청한다. 운영 DDL이 없으면 미확인 범위를 명시하고 해당 대조를 완료 처리하지 않는다.

## 4. 검증 시나리오와 판정

각 요청의 결과는 서비스 반환 후 실제 커밋까지 마친 성공, 업무 충돌, 기술 실패로 구분한다. 마지막 요청 종료 후 새 트랜잭션에서 최종 상태를 검증한다. 교착·잠금 시간 초과·스레드 예외는 업무 충돌로 집계하지 않는다.

| 시나리오 | 요청 결과 | 최종 상태와 판정 |
| --- | --- | --- |
| 대표가 없는 사용자에게 A·B 부서를 동시에 지정 | 유효한 두 요청 모두 순차 성공 | 잠금을 나중에 얻어 교체한 부서만 대표, 이전 대표는 N/ENABLED, 교체 이력 1건 |
| 같은 부서의 다른 행 승격 | 성공 | 대표 1건, 부서 변경 이력 0건 |
| 기존 대표 해제 뒤 저장 실패 | 실패한 요청 롤백 | 원래 대표와 상태 복원, 신규 행·교체 이력 0건 |
| 같은 그룹 [100, 200)과 [199, 300) | 성공 1건, `periodOverlap` 1건 | 활성 일반 소속 1건 |
| 같은 그룹 [100, 200)과 [200, 300) | 둘 다 성공 | 두 행의 입력 경계 유지, 시간순·역순 등록 모두 확인 |
| 비활성 행, 자기 행 수정, 재활성화 | 비활성·자기 행은 제외, 재활성화 시 겹치면 거절 | 실패한 행의 원래 상태 보존 |
| 기존 대표를 일반 소속으로 바꿀 때 제3의 행과 충돌 | 교체 전체 거절 | 이전 대표 유지, 자동 기간 조정과 이력 없음 |
| 다른 사용자의 같은 그룹·기간 | 두 요청 모두 성공 | 한쪽 사용자 잠금을 유지해도 다른 쪽은 먼저 커밋 가능 |
| 부분 수정 경합·사용자 변경·역순 일괄 등록 | 최신 행으로 재검사, 충돌 시 원자적 거절 | 기존 필드 유실·잠금 순서 역전·부분 커밋 없음 |
| 시스템 계정 등록·입사 확정·퇴사 정리 | 기존 업무 규칙 유지 | 시스템 계정은 일반 소속만, 입사 시 대표 단일성, 퇴사 시 과거 기간 보존 |
| DB 직접 쓰기 | 사용자별 두 번째 활성 대표 거부 | 비활성 대표와 여러 일반 소속은 전용 유일 키에 걸리지 않음 |

## 5. 적용 전 점검과 롤백

1. **원본 보존** — DDL 원본과 제약 이름, 데이터 건수, 백업 복원 지점을 확보한다. 점검 결과에는 개인정보 대신 충돌 유형·건수만 남긴다.
2. **충돌 탐지** — 활성 대표를 사용자별로 집계해 2건 이상을 찾고, 대표 필수 사용자와 대조해 누락도 찾는다. 일반 소속은 같은 사용자·그룹의 서로 다른 활성 행 쌍을 OID 순서로 한 번씩 비교한다. null 시작, 역전·빈 기간, 비정상 대표 표시와 상태는 별도 집계한다. 그룹 키·사용자 ID·이메일 해시 중복과 필수 열 null도 확인한다.
3. **적용 순서** — 미해결 충돌이 있으면 중단한다. 격리 DB에서 쓰기를 통제하고 기존 제약을 유지한 채 새 조회 인덱스와 대표 보호 제약을 준비한다. 모든 쓰기 경로의 잠금 적용을 확인한 뒤 기존 복합 유일 키를 전환한다. 재가입·중복 대표·중복 기간·롤백 검증 후 쓰기 재개 여부를 결정한다.
4. **복구 분기** — 쓰기를 다시 멈추고 전체 행을 `(user_oid, group_oid)`로 집계한다. 모든 조합이 한 건 이하면 원래 유일 키를 복원·확인한 후 순서대로 코드와 추가 제약을 되돌린다. 재가입 등으로 두 건 이상이면 기존 키 복원을 중단한다. 데이터를 삭제하지 않고 신규 쓰기 보존과 복원 지점을 별도 승인받는다.
5. **실행 경계** — 아래 스키마 테스트는 테스트 전용 DB에서 적용·복구를 수행하는 실행 경로다. 운영용 정·역방향 SQL은 제품·버전과 실제 제약 이름을 확인한 뒤 이행 문서에 작성하고 같은 제품의 격리 환경에서 검증한다. 운영 실행은 이번 승인에 포함되지 않는다.

## 6. 승인 후 실행할 검증 명령

작업 위치는 `/Users/nowone/.codex/worktrees/task241/now-msa`다. [Gradle 매뉴얼](../../../docs/manual/gradle.md)에 따라 각 명령의 태스크를 먼저 `--dry-run`으로 확인한다. 새 테스트는 해당 단계에서 작성한 뒤 실행한다.

```sh
# 1단계 변경 전 기준선과 이후 단위 회귀
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun \
  --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest'

# 1~3단계 동시 요청 재현과 수정 후 재검증
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun \
  --tests '*HrGroupUserConcurrencyIntegrationTest'

# 1·3·4단계 제약 대조, 이행과 복구 리허설
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun \
  --tests '*HrGroupUserSchemaIntegrationTest'

# 4단계 전체 회귀와 형식 검사
./gradlew --offline --console=plain --continue \
  :now-hr:now-hr-service-default:test --rerun \
  :now-hr:now-hr-persistence-jpa:test \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck
git diff --check
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

- 실행별로 종료 코드와 JUnit XML의 클래스·메서드·실패 유형·건너뛴 건수를 다음 실행 전에 보존한다. [#240 결과](../../report/2026_12/task_m100_240_report.md)의 대상 46건 통과와 서비스 모듈 기존 실패 34건을 참고하고, #241 변경 전 기준선을 별도로 남긴다. 모듈 전체 실행도 변경 전후 같은 명령으로 비교한다.
- 각 단계의 수정 전에 먼저 실패를 재현하고, 동일 조건에서 통과를 확인한 뒤 관련 회귀를 실행한다. 자료가 없거나 결과가 예상과 다르면 확인되지 않은 항목과 수정 계획을 보고한다. 격리 DB에서 임의로 성공할 때까지 재시도하지 않는다.
- 단계별 변경과 검증 결과를 `aiworks/working/2026_12/task_m100_241_stage{1..4}.md`에 남긴다. 단계별 코드·보고서를 함께 커밋하고 승인받은 뒤 다음 단계에 진입한다. 최종 결과는 `aiworks/report/2026_12/task_m100_241_report.md`에 작성한다.

## 7. 승인 기록

2026-12-14 작업지시자는 “#241 구현계획서 v1 승인. 1단계 작업 시작해줘. batch 모드로 끝까지 작업.”이라고 지시했다. 1단계에서는 테스트 설정과 격리 DB 검증만 진행한다. 자동 전이 기준과 예산은 수행계획 §6에 기록한다.
