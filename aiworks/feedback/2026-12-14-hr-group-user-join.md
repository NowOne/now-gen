# [#242](https://github.com/NowOne/now-msa/issues/242) 소속 검색과 정렬의 그룹 유형·이름 매핑

2026-12-14 · V1.0.0 · `local/task242` · [구현계획 v1](../plans/2026_12/task_m100_242_impl.md) 1단계 보완

작업지시자가 `getJoinName`을 활용하자고 제안하고 “groupName 같이 넣어줘. 작업 승인”으로 두 속성의 적용을 승인했다. [소속 서비스](../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)는 `groupType`을 검색 키로 전달한다. [소속 JPA 어댑터](../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)는 `groupType`과 `groupName`을 `hrGroup`으로 연결한다. 기존 사용자명과 점 경로는 유지한다. 이력·기간 조건과 공통 어댑터는 변경하지 않았다.

## 검증

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupUserQueryIntegrationTest.searchesAndSortsByGroup*' --tests '*DefaultHrGroupUserServiceTest.groupList_shouldDelegateToRepositoryWithoutJobNameEnrichment'
```

수정 전 [서비스 단위 테스트](../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java)에서 `groupType` 키에 기대한 DEPT가 없었고, [H2 통합 테스트](../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java)에서 두 속성 모두 소속 엔티티의 경로를 찾지 못했다. 수정 후 같은 명령에서 3건 모두 통과했다. 그룹 OID와 이름의 순서를 반대로 두고 이름 오름차순을 검증했다. 그룹 유형 내림차순과 명시적 연관 경로의 결과도 일치했다. 사용자명 조건과 그룹 유형을 동시에 적용하면 해당 사용자의 부서만 조회됐다.

[4단계 대상 검증](../working/2026_12/task_m100_242_stage4.md)과 6개 모듈의 형식 검사, Graphify 갱신이 통과했다. [최종 보고서](../report/2026_12/task_m100_242_report.md)에 보완 후 회귀 결과를 반영했다.
