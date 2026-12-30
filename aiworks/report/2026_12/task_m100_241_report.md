# [#241](https://github.com/NowOne/now-msa/issues/241) HR-02 소속 데이터 제약과 동시 변경 무결성 결과보고서

같은 사용자의 소속 변경을 순서대로 처리해 대표가 두 곳으로 저장되는 문제와 일반 소속 기간 중복을 막았다. 인접 기간의 재가입은 허용한다. **대상 77건과 형식 검사 통과, 전체 179건 중 기존 실패 34건 유지**를 확인했다. 격리 H2에서 검증한 구현과 문서의 최종 승인을 요청한다. 운영 DB의 적용 DDL과 실제 데이터는 확인하지 않았다.

2026-12-14 · 담당 NowOne · V1.0.0 · Full / HIGH · `local/task241` · 기준 `a1671f41f` · 최종 승인 대기

## 1. 동작 변경

```text
[변경할 사용자 식별] → [사용자 OID 순서로 행 잠금] → [최신 소속과 자격·기간 검사]
  ├─ 충돌 또는 저장 실패 → [전체 롤백]
  └─ 유효 → [필요한 이전 대표만 해제] → [저장·커밋] → [부서가 바뀐 경우 이력 요청]
```

소속이 없는 최초 등록도 업무 사용자 행을 잠글 수 있다. [저장소](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java)와 [JPA 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)를 통해 비관적 쓰기 잠금을 적용했다. [쿼리](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)는 교차하는 일반 소속 행을 잠그고 어댑터가 건수를 반환한다. 그룹·사용자 테이블과 공통 엔티티, GraphQL 계약은 변경하지 않았다.

[소속 서비스의 수정 검증](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L335)에서 기간과 자격 검사를 먼저 실행한다. 기존 시작이 100이고 종료로 100 또는 99를 보내면 상태가 빠진 경우에도 기존 `period` 오류를 돌려준다. 상태 검사를 통과해야 중복 검사로 넘어간다.

```java
hrGroupUserValidator.validate(new ValidTarget<>(target), "edit");
validateItemStatus(target);
validateNoPeriodOverlap(target, true);
```

| 입력 또는 상황 | 변경 전 확인한 문제 | 변경 후 확인한 결과 |
| --- | --- | --- |
| 같은 사용자의 서로 다른 두 부서 동시 대표 등록 | 두 활성 대표가 커밋됨 | 두 요청이 차례로 성공하고 대표 1건, 일반 1건, 교체 이력 요청 1건 |
| 일반 소속 [100, 200)과 [199, 300) | 두 행이 모두 커밋됨 | 1건 성공, 1건 `periodOverlap` |
| 일반 소속 [100, 200)과 [200, 300) | 과거 복합 유일 키 설치 시 두 번째 저장 거절 | 새 제약에서 시간순·역순 모두 두 행 유지 |
| 이전 대표 해제 후 같은 그룹의 일반 소속과 충돌 | 대표 해제 후의 기간 충돌 누락 | 변경 거절, 이전 대표 유지, 이력 요청 없음 |

## 2. 수락 조건과 근거

[동시성 통합 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserConcurrencyIntegrationTest.java)는 서로 다른 트랜잭션의 커밋과 롤백을 구분하고 결과를 다시 조회한다. 실제 JPA와 서비스, 커밋 후 동기 호출하는 HR 리스너를 사용했다. 외부 이력 저장은 모의 객체의 호출 건수로 확인했다.

| 구분 | 검증 결과 |
| --- | --- |
| 대표 교체와 복원 | 같은 행의 부서 이동은 직접 갱신한다. 같은 부서의 다른 행 승격은 부서 변경 이력 0건이다. 저장 직전 실패 및 커밋 시 DB 제약 위반 모두 이전 대표 복원, 커밋 후 이력 요청 0건이다. |
| 기간과 상태 | 자기 행·비활성 행 제외, 재활성화 시 중복 재검사, 종료 null·0·무기한 경계, 기간 종료 변경 충돌과 인접 재가입을 확인했다. |
| 변경 경합 | 부분 수정의 최신 값 보존, 소유자 변경 시 신규 사용자 검사, 역순 일괄 등록과 충돌 시 전체 롤백, 다른 사용자 독립 커밋을 확인했다. |
| 관련 업무 | 시스템 계정 일반 소속, 입사 확정의 대표 지정, 퇴사 정리와 시작 경계의 원래 기간 보존을 확인했다. |
| 제약 및 복구 | [스키마 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserSchemaIntegrationTest.java)에서 활성 대표 직접 중복 거절, 정상 복구, 대표 누락·중복과 기간 교차 탐지, 재가입 후 과거 키 복구 중단을 확인했다. |

## 3. 단계와 승인 이력

[수행계획 v1 §6](../../plans/2026_12/task_m100_241.md)과 [구현계획 v1](../../plans/2026_12/task_m100_241_impl.md)을 기준으로 작업지시자가 1단계 착수를 직접 승인했다. 1~4단계 완료와 단계 전이는 사전 일괄 승인으로 진행했다. 2단계 어댑터 구현 누락과 3단계 검증 순서 오류에서 각각 중단하고, 작업지시자가 2~4단계 및 3~4단계 재개를 직접 승인한 후 같은 범위에서 수정했다.

| 단계 | 커밋 | 대상 통과 | 전체 통과 / 전체 | 근거 |
| --- | --- | ---: | ---: | --- |
| 착수 시점 | `a1671f41f` | 46 | 114 / 148 | [기존 실패 34건](../../working/2026_12/task_m100_241_stage1.md#기존-실패-목록) |
| 1 | `f05a98bdf` | 50 | 118 / 152 | [제약 대조와 실패 재현](../../working/2026_12/task_m100_241_stage1.md) |
| 2 | `d9eaa6c37` | 54 | 122 / 156 | [대표 교체와 실패 복원](../../working/2026_12/task_m100_241_stage2.md) |
| 3 | `b4832d1ea` | 73 | 141 / 175 | [기간 검사와 재가입](../../working/2026_12/task_m100_241_stage3.md) |
| 4 | 이 보고서를 포함한 커밋 | 77 | 145 / 179 | [이행과 복구](../../working/2026_12/task_m100_241_stage4.md) |

적극 실행 120분, 상태 포함 35파일, 6커밋 상한을 유지했다. 변경은 로컬 상태를 포함해 24파일, 단계별 4커밋이다. Hyper-Waterfall과 Skill Router로 단계 조건을 확인하고 도메인 모델링으로 자격·기간 정책을 검토했다. 테스트 우선 절차와 Java 코딩 기준을 적용하고 코드 리뷰에서 명세와 구현 기준을 따로 검토했다.

## 4. 실행 결과

```sh
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest \
  --tests com.nowone.hr.service.impl.HrGroupUserPeriodOverlapTest \
  --tests '*HrGroupUserConcurrencyIntegrationTest' \
  --tests '*HrGroupUserSchemaIntegrationTest' \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck
./gradlew --offline --console=plain --continue \
  :now-hr:now-hr-service-default:test --rerun \
  :now-hr:now-hr-persistence-jpa:test \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck
git diff --check
```

- 대상 실행은 종료 0이다. 서비스 단위 40건, 기간 6건, 동시성 및 업무 통합 24건, 스키마 7건 모두 통과했다. 서비스·영속성·JPA 모듈의 형식 검사도 통과했다.
- 전체 실행은 종료 1이다. 서비스 179건 중 34건 실패, 오류·건너뜀 각 0건이다. JPA 테스트 태스크는 NO-SOURCE다. 실패한 클래스별 건수는 HrGroupEventListenerTest 10, DefaultHrUserMetaServiceTest 9, DefaultHrUserServiceTest 8, DefaultHrUserStatusServiceTest 3, HrGroupMetaEventListenerTest 3, DefaultHrGroupMetaServiceTest 1이다.
- JUnit XML에서 클래스·테스트명, 예외 유형과 식별자 등을 정규화한 첫 메시지의 앞 170자를 비교했다. 같은 행 변경을 직접 갱신하도록 바꾸며 이름을 변경한 성공 테스트 한 건을 대응시켰다. 기준선과 다른 실패는 0건이다.
- `git diff --check` 통과. 프로덕션 변경 후 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 그래프를 갱신했다. 3단계 결과는 노드 47,799개, 간선 118,403개다. 4단계는 테스트와 문서만 변경했다.

## Standards

총 4건 · 가장 높은 분류는 명시 기준 미충족이다. 해당 3건을 반영하고 설계 의견 1건은 현행을 유지했다.

- 퇴사 처리에서 잠근 최신 행을 다시 읽고 시작과 퇴사 시각이 같으면 원래 기간을 보존하며 비활성화한다.
- 저장소 인터페이스에 쓰기 트랜잭션과 선행 사용자 잠금 조건을 명시했다.
- 스키마 검사에 세 테이블의 OID 기본 키와 기간 인덱스의 비유일성·열 순서 단언을 추가했다.
- 단위 테스트의 반복된 Mockito 설정은 소유자별 호출 조건을 각 사례에서 확인할 수 있도록 유지했다.

## Spec

총 3건 · 최고 P1 · P1 두 건과 P2 한 건을 모두 반영했다.

- P1 등록 시 상태 생략과 미지원 값으로 중복 검사를 우회할 수 있었다. 생략 시 ENABLED를 적용하고 미지원 상태를 거절한다. `statusOmittedDoesNotBypassOverlap`과 `statusInvalidDoesNotBypassOverlap`으로 검증했다.
- P1 퇴사와 시작이 모두 100일 때 생기던 빈 기간을 `exitAtStart`로 재현하고 수정했다.
- P2 기존 종료 null·0과 무기한 기준값의 경계, 인접 기간의 양방향 등록 순서를 보강했다.

## 5. 남은 위험과 승인 요청

[소속 규칙](../../../docs/reference/now-hr/membership.md)과 [이행·복구 절차](../../../docs/reference/now-hr/membership-migration.md)를 함께 확인한다. 기존 유일 키가 남아 있으면 재가입이 실패할 수 있다. 사용자별 활성 대표 전용 제약은 H2 테스트에만 설치했다. 운영 환경의 직접 쓰기 보호, 제품별 잠금·격리 동작과 데이터 충돌 여부는 미확인이다. 실제 운영 DDL 대조와 같은 제품의 격리 검증이 필요하다.

이번 승인 요청은 #241의 구현·검증 결과에 한정한다. 운영 변경·원격 반영을 수행하지 않았고 `local/devel` 병합과 이슈 종료는 최종 승인 전까지 보류한다.
