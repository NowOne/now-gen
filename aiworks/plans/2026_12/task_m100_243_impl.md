---
provider: github
project: NowOne/now-msa
issue: 243
milestone: m100
release_milestone: V1.0.0
branch: local/task243
base_commit: d5853a927b045641659868890b73479ee6981974
version: 1
mode: BATCH
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
approved_on: 2026-12-14
---

# [#243](https://github.com/NowOne/now-msa/issues/243) HR-04 업무 사용자 상태 전환과 삭제·감사 정책 정비 · 구현계획 v1

업무 사용자 삭제 요청은 저장 전에 거부한다. 퇴사·탈퇴는 명시적인 OUT 전환에서만 처리한다. 입사 확정과 퇴사는 사용자, 소속, 예정 부서 메타 중 하나라도 변경에 실패하면 모두 롤백한다. **이 문서의 승인 대상은 1~4단계 소스·테스트 수정과 단계별 검증·커밋이다.**

2026-12-14 · NowOne · V1.0.0 · Full / HIGH · `local/task243`. [수행계획 v1 §2와 §5](task_m100_243.md)에서 승인한 업무 기준, 파일 목록, 120분·35파일·6커밋 상한을 그대로 적용한다. 1~4단계에는 사전 일괄 승인을 적용하고 최종 결과는 별도 승인을 받는다.

## 1. 호출 경로와 책임

```text
관리자 GraphQL → HrUserMutationGqlController → DefaultHrUserGqlService → HrUserService
입사 확정 → HrUserStatusService.confirmAdmission → 사용자 잠금 → 상태 저장 → 대표 지정 → 예정 메타 정리
퇴사 요청 → HrUserStatusService.resign → HrUserService.edit(OUT) ← 관리자 상태 수정
소속 등록·수정 → 동일 사용자 잠금 → 최신 상태·기간 확인 → 저장
```

- [사용자 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)는 등록·일반 정보 변경과 상태 변경을 구별한다. [상태 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java)를 Spring 빈으로 등록한다. 전용 퇴사는 일반 수정과 같은 OUT 처리로 위임한다. 반대 방향의 서비스 의존성을 만들지 않는다. [관리 서버 가입 테스트](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java)가 직접 호출하는 기존 사용자 서비스 생성자를 유지한다.
- 새 `HrUserTransitionPolicy`는 서비스 구현 패키지에서 처리 종류, 저장된 사용자 구분·상태와 요청값으로 허용 여부, 반복 여부, 사용 가능 상태를 결정한다. DB 조회와 이벤트 발행은 서비스가 맡는다. [기존 검증기](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrUserValidator.java)의 미지원 값 오류와 [ADR 0004](../../../docs/adr/0004-now-hr-user-status-transition-policy.md)의 사용자 구분을 유지한다.
- [사용자 저장소 계약](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrUserRepository.java)에 쓰기 트랜잭션에서 최신 행을 얻는 동작을 명시한다. [어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)는 [기존 사용자 잠금](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrUserJPARepository.java)을 재사용한다. 먼저 읽어 둔 행도 잠금 획득 후 최신 상태로 검증한다. 저장 전의 검증용 DTO를 그대로 재저장하면 마스킹된 연락처가 재암호화될 수 있다. 상태만 변경할 때는 상태·사용 여부·필요한 부서·수정자만 저장한다.
- 전환은 서비스의 공개 진입점에 선언한 `@Transactional`로 묶는다. 포함된 저장소와 소속·메타 변경은 같은 트랜잭션에 참여한다. 처리 예외를 삼키지 않는다. JPQL이 필요하면 해당 JPA 저장소에만 둔다. 공통 모듈, DB 구조, 로그인·권한 정책은 유지한다.

## 2. 단계별 구현과 수락 테스트

### 1단계 · 업무 사용자 삭제 차단

1. [서비스 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java)와 신규 `HrUserLifecycleIntegrationTest`에서 실제로 존재하는 사용자를 준비한다. 기존 삭제 테스트는 사용자를 조회할 수 없어 먼저 null을 반환하므로 이 실패를 삭제 차단의 증거로 사용하지 않는다. 현재 구현이 삭제를 진행하는 것을 확인한다.
2. [사용자 서비스 계약](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrUserService.java)에 삭제 거부를 명시한다. 서비스의 `remove(dto)`, 어댑터의 `remove(dto)`와 상속한 `remove(String)`을 동일한 업무 오류로 차단한다. 거부 시 사용자 존재·참조 여부를 노출하지 않고 OUT 전환, 연쇄 삭제와 삭제 성공 이벤트를 모두 금지한다. 공통 삭제 기능 또는 다른 도메인의 메타 정리는 그대로 둔다.
3. [관리자 변경 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserMutationGqlController.java)의 식별자 변환에서 서버가 확인한 처리자를 전달한다. 식별 불가도 거부한다. 감사 로그에는 처리자 확인 결과, 대상 OID, 서버 시각과 거부 사유만 남기고 입력 DTO, 연락처, 인증 정보는 기록하지 않는다. 롤백되는 변경 이벤트를 감사 근거로 삼지 않는다.
4. 무참조·참조 사용자를 각각 검사한다. 격리 DB의 사용자·소속·메타와 합성 로그인 참조를 호출 전후 비교하고, 저장소로 삭제를 위임하지 않았는지 확인한다. 저장소 직접 호출도 별도로 검증한다. 로그인 운영 DB를 조회하거나 변경하지 않는다.

### 2단계 · 전환 정책과 감사 주체

1. 신규 `HrUserTransitionPolicyTest`에서 [구분별 전환표](task_m100_243.md#2-업무-기준-제안)를 입력과 기대 결과로 고정한다. 기존 서비스에서 직원의 ACTIVE 직접 등록, 상태가 누락된 SYSTEM의 INIT 기본값, 일반 수정의 구분 변경 우회 중 하나를 먼저 재현한다. 새 타입이 없어 컴파일에 실패하는 상황은 재현으로 인정하지 않는다.
2. 직원과 협력자는 INIT으로 시작한다. SYSTEM과 EXTERNAL은 INIT을 거부하며 기존 ACTIVE 소셜 가입과 시스템 일반 소속을 보존한다. 새 직원 등록으로 예정 절차를 건너뛸 수 없다. 기존 OID 재사용과 OUT 재활성화는 금지한다. 새 사용자로 등록한 뒤에도 이전 사용자와 이력은 유지한다.
3. 상태와 구분을 생략한 정보 수정은 저장된 값을 사용한다. 입력만으로 구분을 변경하거나 `itemStatus`만 조작할 수 없다. 상태 전환에 따라 ENABLED 또는 DISABLED를 명시하고 [DTO의 사용 여부](../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java)도 함께 검증한다. 같은 상태와 동일 정보의 재요청은 쓰기와 이벤트를 생략한다. 실제 일반 정보가 바뀐 경우까지 생략하지 않는다.
4. 관리자 입력은 [LoggedInfoService](../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/LoggedInfoService.java)의 로그인 사용자 OID를 사용한다. 등록자·수정자·시각 위조를 차단하고 생성 정보는 수정 시 유지한다. 신뢰된 내부 상태 호출은 명시한 처리자를 요구한다. 익명 소셜 가입에 임의의 관리자 ID를 넣지 않는다. 성공한 사용자 변경은 저장 전후 DTO와 실제 처리자, 서버 시각을 한 번만 전달한다. [엔티티 갱신 시각](../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)은 flush에서 갱신되므로 실제 저장값과 업무 기준 시각을 구분해 검사한다.
5. 신규 `HrUserMutationGqlControllerTest`에서 기존 스프링 GraphQL 실행 환경을 사용해 삭제 거부와 처리자 검증을 확인한다. 각 단계에서 적용된 전환만 서비스에 연결하고 미완성된 경로로 상태만 먼저 저장하지 않는다.

### 3단계 · 입사 확정·휴직·복직

1. [입사 확정](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrUserStatusService.java)은 잠근 사용자가 직원 또는 협력자이고 INIT일 때 진행한다. 같은 확정의 재시도는 대표를 다시 만들지 않는다. 부서가 달라진 재확정과 허용되지 않은 구분·상태를 거부한다. 일반 수정으로는 INIT에서 ACTIVE로 전환할 수 없다.
2. 요청과 [활성 예정 부서](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java)를 대조한다. 직원은 누락·불일치를 거부하며 협력자는 부서 없이도 확정하고, 명시한 부서가 있으면 우선한다. 후보가 있으면 활성 DEPT인지 확인한다. ACTIVE 저장, 대표 지정, 활성 PLANNED_DEPT 정리를 한 번에 실행한다. 다른 키와 비활성 메타는 보존한다.
3. 휴직은 사용자만 LEAVE·DISABLED로 바꾸며 대표·일반 소속·예약을 유지한다. 복직은 직원의 활성 대표 및 부서 유효성을 확인한 뒤 ACTIVE·ENABLED로 바꾼다. 협력자는 대표가 없어도 허용한다. SYSTEM과 EXTERNAL의 휴직·복직은 금지한다.
4. [관리자 SDL](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.user.graphqls)의 기존 열거형에 LEAVE만 추가한다. 실제 SDL의 열거형과 입력·응답 필드를 읽어 GraphQL 변경 요청과 반환값을 검증한다. 테스트 전용 열거형만으로 통과시키지 않는다. 기존 필수 인수와 CHANGE_PW를 유지한다.
5. 대표 저장 실패와 예정 메타 정리 실패를 독립적으로 주입한다. 새 트랜잭션에서 사용자 상태, 사용 여부, 부서, 대표 수, 메타 및 커밋 이벤트가 원래대로인지 검증한다. 동일 사용자 동시 확정에서도 대표는 한 건이어야 한다.

### 4단계 · 퇴사와 동시 요청

1. `resign`과 일반 수정의 OUT을 동일하게 처리한다. 잠금 후 OUT이면 재정리하지 않는다. 전환이 허용되면 기준 시각 T를 한 번 정하고 [소속 정리](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java) 및 사용자 OUT·DISABLED 저장과 부서 해제를 같은 트랜잭션에 둔다. [부분 수정](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)은 null을 건너뛰므로 OUT일 때만 부서 값을 명시적으로 비운다.
2. [대표 교체 쿼리](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)는 기존 대표를 활성 일반 소속으로 바꾼다. 퇴사 시에는 잠근 대표 행을 DISABLED 처리해 새 일반 소속이 생기지 않게 한다. 기존 일반 소속의 기간과 비활성 이력은 아래 표대로 처리한다.

| 기존 일반 소속 | T에서 기대하는 값 |
| --- | --- |
| 종료 ≤ T 또는 이미 비활성 | 저장하지 않고 이력 유지 |
| 시작 < T < 종료 | 종료만 T로 단축하고 ENABLED 유지 |
| 시작 = T 또는 시작 > T | 원래 기간을 보존하고 DISABLED로 변경 |
| 종료 null 또는 0 | 기존 END_TIME으로 유효 구간을 판정 |

3. [소속 저장소](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)의 사용자 선잠금과 소유자 변경 시 OID 정렬을 보존한다. 소속 추가·수정·재활성화·소유자 변경과 일괄 등록은 잠금 후 최종 대상 사용자가 OUT이면 활성 소속을 만들 수 없다. 퇴사 정리 자체나 과거 이력 조회를 막지 않는다. 가입이 먼저 커밋되면 퇴사 정리 대상에 포함되고 퇴사가 먼저 커밋되면 이후 가입이 거부되는지 확인한다.
4. 앞선 변경이 실제 DB에 반영된 뒤 다른 소속 저장 또는 사용자 저장을 실패시킨다. 사용자·대표·일반·예약 중 일부만 반영되지 않는지 확인한다. [소속 문서](../../../docs/reference/now-hr/membership.md)에 실제 처리 기준과 예외를 반영한다. [#244](https://github.com/NowOne/now-msa/issues/244)의 전달 실패 복구와 실제 로그인 차단은 범위에서 제외한다.

## 3. 테스트 구성과 실행 순서

[H2 테스트 준비 코드](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java)에 필요한 사용자 메타 매핑과 트랜잭션 도구만 보완한다. 기존 소속 경합 테스트는 유지한다. 새 통합 테스트는 기존 생성자 직접 호출과 달리 Spring 트랜잭션 관리와 실제 서비스 빈을 사용한다. 테스트 외부 트랜잭션 없이 프록시로 업무를 호출하고, 준비와 사후 검증만 별도 트랜잭션에서 실행한다. 경합은 동기화 지점으로 순서를 정하고 대기 상한을 둔다. 임의 지연으로 성공 여부를 결정하지 않는다.

### 단계별 대상 검사

1. 각 변경 전에 현재 public 동작을 호출하는 테스트 하나를 먼저 실행한다. 입력·기대값·실패 원인을 확인한 다음 최소 구현 후 같은 명령으로 통과를 확인한다. 기존 실패가 다른 이유로 발생했거나 컴파일이 깨지면 의도한 실패로 기록하지 않는다.
2. 단계마다 아래 대상 검사를 실행한다. 새 수락 테스트는 해당 단계의 대상 클래스에 포함한다. 단계별로 필요한 테스트를 먼저 실행하고 전체 회귀는 별도로 실행한다. 테스트 코드는 입력을 고른 이유와 기대 결과를 한국어 Javadoc으로 설명한다.
3. 아래 명령은 승인 후 실행한다. 4단계 명령은 계획 작성 시 `--dry-run`으로 태스크 구성을 확인했다. 소스 생성 태스크가 없고 테스트 태스크 2개와 형식 검사 5개가 포함됐다. 실제 테스트 통과 판정은 구현 단계에서 한다.

```sh
# 1단계
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests '*HrUserLifecycleIntegrationTest' \
  --tests '*DefaultHrUserServiceTest.remove*' \
  :now-hr:now-hr-service:spotlessCheck \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck \
  :now-hr:now-hr-graphql-service-default-controller:spotlessCheck

# 2단계
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests '*HrUserLifecycleIntegrationTest' \
  --tests '*DefaultHrUserServiceTest.remove*' \
  --tests '*HrUserTransitionPolicyTest' \
  --tests '*HrUserValidatorTest' \
  --tests '*DefaultHrUserServiceTest.add*' \
  :now-hr:now-hr-graphql-service-default-controller:test --rerun \
  --tests '*HrUserMutationGqlControllerTest' \
  :now-hr:now-hr-service:spotlessCheck \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck \
  :now-hr:now-hr-graphql-service-default-controller:spotlessCheck

# 3단계
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests '*HrUserLifecycleIntegrationTest' \
  --tests '*DefaultHrUserServiceTest.remove*' \
  --tests '*HrUserTransitionPolicyTest' \
  --tests '*HrUserValidatorTest' \
  --tests '*DefaultHrUserServiceTest.add*' \
  --tests '*DefaultHrUserStatusServiceTest' \
  --tests '*HrGroupUserConcurrencyIntegrationTest' \
  --tests '*DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave' \
  --tests '*DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation' \
  :now-hr:now-hr-graphql-service-default-controller:test --rerun \
  --tests '*HrUserMutationGqlControllerTest' \
  :now-hr:now-hr-service:spotlessCheck \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck \
  :now-hr:now-hr-graphql-service-default-controller:spotlessCheck

# 4단계
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests '*HrUserLifecycleIntegrationTest' \
  --tests '*HrUserTransitionPolicyTest' \
  --tests '*HrUserValidatorTest' \
  --tests '*DefaultHrUserStatusServiceTest' \
  --tests '*DefaultHrUserServiceTest' \
  --tests '*HrGroupUserConcurrencyIntegrationTest' \
  --tests '*DefaultHrGroupUserServiceTest' \
  --tests '*HrGroupUserPeriodOverlapTest' \
  --tests '*HrGroupUserQueryIntegrationTest' \
  --tests '*HrGroupUserSchemaIntegrationTest' \
  :now-hr:now-hr-graphql-service-default-controller:test --rerun \
  --tests '*HrUserMutationGqlControllerTest' \
  :now-hr:now-hr-service:spotlessCheck \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck \
  :now-hr:now-hr-graphql-service-default-controller:spotlessCheck
```

### 전체 회귀와 판정

- 각 실행 직후 다음 실행으로 덮어쓰기 전에 JUnit XML에서 클래스·메서드명, 예외·메시지와 건너뜀을 수집한다. [수행계획 §4의 두 명령](task_m100_243.md#4-변경-전-검증과-완료-판정)을 별도로 실행한다. 첫 명령의 기준은 235건 중 210건 통과와 기존 실패 25건이다. 두 번째는 격리된 소셜 가입 5건 모두 통과해야 한다. 관리자 서버의 기존 리소스 중복 문제는 빌드 설정을 바꾸지 않고 승인된 두 번째 명령으로 분리한다.
- [사용자 서비스 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java) 8건과 [상태 서비스 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserStatusServiceTest.java) 3건의 기존 실패는 최종적으로 모두 해소한다. 기존 이름을 보존하며 변경된 업무 계약에 맞춰 삭제 성공 기대는 거부·원본 보존으로, 잘못된 Y/N 기대는 저장 상태와 사용 가능 여부로 바꾼다. 후보 오류 검증은 유효한 INIT 사용자로 해당 검증까지 도달시킨다. 직원 ACTIVE·LEAVE 직접 등록은 거부를 검증하고 정상 확정·휴직 경로에서 상태 파생을 별도로 증명한다.
- 사용자 메타 서비스 9건, 그룹 리스너 4건, 그룹 메타 서비스 1건은 동일한 기존 실패일 때만 허용한다. 단계별 대상 검사와 형식 검사는 종료 0이어야 한다. 전체 회귀는 실패 합계만으로 판단하지 않는다. 신규 실패, 실패 원인 변경, 누락, 단언 약화 또는 승인 범위 초과 시 해당 단계 커밋 전에 중단한다.
- 프로덕션 소스 변경 후 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`와 `git diff --check`를 실행한다. 단계별 보고서에 변경 파일, 테스트 결과, 잔여 실패 목록과 승인 근거를 기록하고 코드와 함께 커밋한다. 브랜치 기준은 [수행계획](task_m100_243.md)의 `d5853a927`이다.

## 4. 완료와 복구

- 최종 검토는 프로젝트 기준과 업무 명세를 각각 확인한다. [오늘 할 일](../../todos/2026_12/todo_20261214.md)과 최종 보고서를 갱신하고 최종 승인을 요청한다. 작업 트리 밖의 기존 평가 문서는 수정하지 않는다.
- 복구가 필요하면 별도 승인 후 4단계부터 역순으로 커밋을 되돌리고 각 단계 대상과 전체 회귀를 다시 비교한다. 사용자 삭제 차단을 되돌릴 때는 물리 삭제 경로가 다시 열리는 영향을 먼저 확인한다. 데이터 변경·DB 마이그레이션·원격 반영·통합·이슈 종료는 실행하지 않는다.

**승인 기록** · 2026-12-14T15:34:12+09:00 · 작업지시자 대화 “승인. 마지막 구현까지 진행”.
