# [#242](https://github.com/NowOne/now-msa/issues/242) · 4단계 · 회사별 그룹 목록 캐시와 변경 이벤트

[회사별 목록 키](../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/constant/HrConst.java)를 조회와 이벤트 처리에 함께 적용했다. 회사 미확정 시 캐시를 우회한다. Spring 커밋과 롤백, 회사별 재조회와 만료를 검증했다. 4단계는 일괄 승인 범위이며 [최종 보고서](../../report/2026_12/task_m100_242_report.md)의 검토를 요청한다.

```text
[등록·수정·삭제 시 요청 회사 기록] → [커밋] → [해당 회사·유형 키 삭제] → [다음 조회에서 목록 갱신]
                               ↳ [롤백] → [캐시 유지]
```

- [그룹 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java)와 [메타 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java)가 입력 DTO 대신 요청 스코프의 회사를 이벤트에 보존한다. [그룹](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java)과 [메타](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java) 리스너는 변경 전후 키를 중복 없이 지우고 이력을 유지한다. 등록은 저장한 그룹 기준이다. 경로와 사용 상태 변경도 같은 원칙을 따른다.
- [조회 서비스](../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java)와 [테스트](../../../now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java)에서 299초 적중, 300초 만료, 회사 A의 삭제 후 재조회와 B의 기존 값 보존을 확인했다. 설정 이름과 TTL 기본값은 유지했다. 목록은 그룹과 메타만 캐시한다.
- [커밋 검증](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupCacheInvalidationTest.java)은 H2 트랜잭션에서 등록 서비스를 호출했다. 롤백과 커밋 전에는 캐시 호출이 없었다. 요청 종료 후 커밋에서 A 키만 지워졌다. 같은 테스트 캐시의 기본 `getOrLoad`로 A의 새 값과 B의 기존 값을 확인했다. 운영 비동기 실행기와 외부 캐시는 사용하지 않았다. 별도 모듈에서 실제 목록 조회의 재로딩을 검사했다.

## 실패 재현과 수정 확인

```sh
./gradlew --offline --console=plain :now-hr:now-hr-inter-default:test --rerun --tests '*DefaultHrGroupInterServiceTest.bypassesCacheWithoutCompany'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupCacheInvalidationTest.invalidatesAddedGroupForPublishingCompany'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupMetaEventListenerTest.onEdited_shouldRemoveBeforeAndAfterCachesAndAddHistory'
```

각각 회사 미확정 시 NPE, 등록 후 `HR_DEPT_LIST:A` 삭제 누락, 메타 변경 전 부서 키 삭제 누락으로 실패했다. 수정 후 세 조건 모두 통과했다. [기존 그룹 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupEventListenerTest.java)와 [메타 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupMetaEventListenerTest.java)에서 회사별 키를 검증하고 경로·이력 단언을 보존했다. 연동 5건, 그룹 6건, 메타 3건이 통과로 전환됐다. 그룹 6건에는 Mockito 인자 매칭 오류 정정도 포함된다.

## 계약과 잔여 위험

[#239](https://github.com/NowOne/now-msa/issues/239)의 활성 부서 선택과 직속 `groupOid` 일치 조건은 유지한다. [화면 카탈로그](../../../docs/manual/a2ui/catalog/a2ui-admin.catalog.json), [작업명](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/hr/hr.groupuser.gql.query.js), [서버 스키마](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.groupuser.graphqls)를 대조했다. `listWithPageHrGroupUser`는 `hrGroupUser.listWithPage(searchParam: SearchParam)`, `getHrGroupUser`는 `hrGroupUser.get(oid: String!)`이다. 화면·브라우저 검증은 #239 범위다.

비동기 처리 전 또는 회사 미확정 시 만료 전까지 이전 값이 남을 수 있다. 회귀에서 그룹 리스너의 전역 키와 경로 갱신 복합 테스트 3건 및 경로 재계산 1건은 기존 실패다. 기존 경로 검증을 삭제하거나 실패 원인을 바꾸지 않고 회사별 계약을 별도로 검증했다. 나머지는 그룹 메타 서비스 1건과 사용자 관련 서비스 20건이다. 코드 리뷰의 기준·명세별 결과와 복구 절차는 최종 보고서에 기록했다.

## 검증과 승인

- V1.0.0 · local/task242 · 2026-12-14 · Full / HIGH. [수행계획 v1 §5](../../plans/2026_12/task_m100_242.md)와 [구현계획 v1](../../plans/2026_12/task_m100_242_impl.md)을 직접 승인받았다. 1~4단계 사전 일괄 승인 범위에서 처리한다.
- Hyper-Waterfall·Skill Router로 범위를 확인하고 Java 코딩 규칙과 TDD로 동작을 검증했다. 변경 경로와 수락 조건을 대조했다. 아래 대상 및 형식 검사는 종료 0으로 113건 모두 통과했다. git diff --check 및 Graphify 갱신 종료 0.
- [수행계획 §4 회귀 명령](../../plans/2026_12/task_m100_242.md#4-변경-전-기준선과-검증) 종료 1. 230건 중 통과 204, 기존 실패 25, 기존 건너뜀 1건이다. 클래스·테스트명, 예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패와 누락은 없다.
- 착수 시 통과/전체는 HR 서비스 145/179, 연동 6/11, GraphQL 4/4, AM 선별 21/22(기존 건너뜀 1)였다. JPA 단독은 NO-SOURCE다. [착수 시점의 실패와 건너뜀](task_m100_242_stage1.md#착수-기준선)을 참고한다. 최종 보고서에 대한 승인을 요청한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest' --tests '*HrGroupUserConcurrencyIntegrationTest' --tests '*HrGroupUserSchemaIntegrationTest' --tests '*HrGroupUserQueryIntegrationTest' --tests '*HrGroupCacheInvalidationTest' --tests '*HrGroupMetaEventListenerTest' --tests '*HrGroupEventListenerTest.removeCache*' --tests '*HrGroupEventListenerTest.onUseChanged*' --tests '*HrGroupEventListenerTest.onRemoved*' --tests '*HrGroupEventListenerTest.onPathChanged_shouldRemoveBeforeAndAfter*' --tests '*HrGroupEventListenerTest.onPathChanged_shouldIgnoreVirtual*' :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrGroupQueryGqlControllerTest' --tests '*HrUserQueryGqlControllerTest' :now-hr:now-hr-inter-default:test --rerun --tests '*DefaultHrGroupInterServiceTest' :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck :now-hr:now-hr-inter:spotlessCheck :now-hr:now-hr-inter-default:spotlessCheck :now-hr:now-hr-cmm:spotlessCheck
```
