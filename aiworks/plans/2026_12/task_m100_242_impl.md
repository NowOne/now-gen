---
provider: github
project: NowOne/now-msa
issue: 242
milestone: m100
release_milestone: V1.0.0
branch: local/task242
base_commit: ccfbd96867d3aba9321dff6e15b66feb223e31f0
version: 1
task_plan_version: 1
mode: BATCH
task_types: [BUG_FIX, DATABASE, TEST, DOCUMENTATION]
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
approved_on: 2026-12-14
---

# [#242](https://github.com/NowOne/now-msa/issues/242) HR-03 소속 검색·상태별 조회·캐시 구현계획 v1

[수행계획 v1](task_m100_242.md)의 기준으로 검색 경로와 로더 키를 바로잡고, 현재 인원 집계와 캐시를 검증한다. 작업지시자가 1~4단계 구현과 테스트 착수를 승인했다. 수행계획 §5의 파일, 120분·35파일·6커밋과 제외 범위를 유지한다.

2026-12-14 · NowOne · V1.0.0 · Full / HIGH · `local/task242` · 기준 `ccfbd9686`

## 1단계. 그룹 연관 경로

1. [격리 H2 준비 코드](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java)를 상속한 `HrGroupUserQueryIntegrationTest`에 사용자 2명, DEPT와 VG, 교차 소속을 넣는다. 같은 사용자의 한 유형을 조회하면 기존 루트 경로 오류 또는 잘못 섞인 결과가 나오는지 먼저 확인한다.
2. [서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)의 `groupList`에 `userOid`와 `hrGroup.groupType`을 함께 전달한다. [공통 어댑터](../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java)의 점 경로 조인을 사용한다. 기존 사용자명 매핑과 DTO 변환을 유지한다.
3. [모의 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java)의 검색 키 단언을 고치고 두 유형·다른 사용자·빈 결과를 실제 조회로 재검증한다. 상태나 기간을 암묵적으로 더하지 않는다.

## 2단계. GraphQL 사용자별 상태 키

- [그룹 메타 테스트](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupQueryGqlControllerTest.java)와 같은 요청 단위 실행 환경에서 사용자 두 명의 `metaList`와 `deptList`에 각기 활성·비활성·인수 생략 별칭을 함께 보낸다. 기존 컨텍스트 첫 값과 부모 단독 캐시 키로 결과가 섞이는 것을 재현한다.
- [사용자 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java) 내부의 두 로더를 유지하고 각 키를 부모와 nullable 상태의 조합으로 바꾼다. 요청 공유 컨텍스트에 필터를 쓰지 않는다. 상태별로 부모를 모아 별도 컨텍스트로 기존 `GqlBatchLoadHelper`를 호출한다. 구독 전에 요청 정보를 캡처하고 결과를 원래 키에 매핑한다.
- 별칭 정순·역순과 null, 동일 키 재사용, 여러 부모 IN 조회, 빈 목록, 새 요청에서 재조회, 기존 그룹 메타 테스트를 검사한다. SDL과 공통 로더는 수정하지 않는다.

## 3단계. 현재 인원과 이력 및 AM 영향

```text
[관리 화면·사용자별 목록] → [요청 필터에 맞는 소속 행과 이력]
[그룹 유형별 인원] → [그룹·소속 활성] → [대표 또는 유효한 일반 기간] → [그룹별 사용자 중복 제거]
[AM 변경 이벤트] → [기존 ENABLED 소속 후보] → [기존 권한 캐시 무효화]
```

- 같은 사용자에게 대표·겸직·재가입 행을 넣고 집계가 과거와 예약 행을 더하는 실패를 재현한다. [소속 JPA 저장소](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)의 전용 JPQL에 그룹과 소속의 ENABLED, 대표 Y 또는 일반 N의 `startTime <= now < effectiveEnd` 조건과 `count(distinct userOid)`를 적용한다. 종료 null·0은 `CmConst.Date.END_TIME`으로 비교한다. 일반 소속의 시작 null은 현재 인원에서 제외한다.
- 어댑터가 한 번 구한 기준 시각과 종료 기준값을 저장소에 전달한다. JPA 내부 메서드만 조정하고 도메인·GraphQL 서비스의 공개 호출 방식은 그대로 둔다. 고정 시각을 주입한 저장소 검사와 서비스 경유 검사를 함께 사용한다. 현재 행이 없는 그룹은 기존 집계처럼 행을 내지 않는다.
- 동일 자료에서 이력과 현재 집계를 비교한다. [AM 소비자](../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java)의 단일·복수 후보를 유지하고 기존 회귀 3개 클래스와 HR 연동 테스트로 확인한다. 연동 테스트의 기존 회사 컨텍스트 실패 5건은 4단계에서 다룬다. 모든 권한 결정이나 시간 경계의 자동 캐시 만료까지 보장하는 변경은 제외한다.

## 4단계. 목록 캐시와 최종 검증

1. [연동 테스트](../../../now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java)에서 요청 스코프와 실제 회사별 키를 사용한다. 예전 전역 키의 단언을 실제 계약에 맞추되 메타 일괄 조회와 적중 횟수 단언을 보존한다. 시간 제어가 가능한 테스트 캐시로 TTL 경과 후 재조회, 두 회사와 DEPT·VG 분리, 회사 미확정 시 캐시 미사용을 확인한다.
2. [그룹 등록](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java) 직후에도 목록이 남는 실패를 재현한다. 신뢰한 요청의 회사 식별자를 이벤트 발행 시점에 부가 정보로 보존한다. 비동기 리스너는 커밋 후 영향받는 회사와 유형의 키만 지운다. 그룹·메타 추가, 수정 전후, 삭제, 경로·상태 변경을 대조한다. 중복 키는 한 번만 처리한다. 소속 변경은 소속 행을 저장하지 않는 그룹 목록 캐시와 구분한다.
3. `HrGroupCacheInvalidationTest`에서 변경 후 재조회와 롤백 시 삭제 없음, 다른 회사 보존을 검증한다. 기존 경로 갱신·이력 단언은 약화하지 않는다. [#239 작업명](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/hr/hr.groupuser.gql.query.js)과 [SDL](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.groupuser.graphqls)을 대조해 직속 그룹 필터와 페이지·상세 계약 유지 여부를 기록한다.
4. [소속 문서](../../../docs/reference/now-hr/membership.md)를 갱신하고 구현 기준·명세 리뷰와 전체 회귀를 확인한다. 단계별 커밋을 역순으로 복구할 수 있도록 변경을 분리한다.

## 5. 실행과 완료 판정

변경 전에 해당 메서드만 `--tests`로 지정해 실패 원인을 확인한다. 동일 테스트의 통과 후 아래 대상에 누적해 검사한다. 첫 단계부터 서비스 테스트와 서비스·JPA 형식을 포함한다. 2단계부터 GraphQL, 3단계부터 inter 형식, 4단계에서 캐시와 inter-default 테스트 및 나머지 변경 모듈 형식을 포함한다.

```sh
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests '*DefaultHrGroupUserServiceTest' \
  --tests '*HrGroupUserPeriodOverlapTest' \
  --tests '*HrGroupUserConcurrencyIntegrationTest' \
  --tests '*HrGroupUserSchemaIntegrationTest' \
  --tests '*HrGroupUserQueryIntegrationTest' \
  --tests '*HrGroupCacheInvalidationTest' \
  :now-hr:now-hr-graphql-service-default-controller:test --rerun \
  --tests '*HrGroupQueryGqlControllerTest' \
  --tests '*HrUserQueryGqlControllerTest' \
  :now-hr:now-hr-inter-default:test --rerun \
  --tests '*DefaultHrGroupInterServiceTest' \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck \
  :now-hr:now-hr-graphql-service-default-controller:spotlessCheck \
  :now-hr:now-hr-inter:spotlessCheck \
  :now-hr:now-hr-inter-default:spotlessCheck \
  :now-hr:now-hr-cmm:spotlessCheck
git diff --check
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

- [수행계획 §4](task_m100_242.md#4-변경-전-기준선과-검증)의 회귀 명령은 매 단계 별도 실행한다. JUnit XML을 다음 실행 전에 수집해 기존 실패 39건과 건너뜀 1건의 이름·원인·개선 여부를 비교한다. 기존 실패 수 자체를 통과 기준으로 쓰지 않는다.
- 신규 테스트마다 입력과 기대값을 한국어 주석으로 설명한다. 코드와 단계보고서를 함께 커밋하고 검증 결과·시간·파일·커밋 수를 상태 파일에 남긴다. 승인된 범위 안에서만 자동 전이하고 실제 검증 실패나 범위 변경 시 Batch를 중단한다.
- 외부 연동, 별도 승인 없는 병합·이슈 종료는 수행하지 않는다. 4단계 완료 후 최종 승인을 요청한다.

**승인 기록** · 2026-12-14T14:35:46+09:00 · 작업지시자 대화 “#242 구현계획서 v1 승인. 1단계부터 기존 예산과 범위 내에서 batch 모드로 끝까지 작업해줘.”
