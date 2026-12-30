# [#242](https://github.com/NowOne/now-msa/issues/242) · 3단계 · 현재 인원 집계와 이력·무효화 범위

[집계 JPQL](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)에서 활성 그룹의 대표와 조회 시각에 유효한 일반 소속의 사용자만 중복 없이 센다. [어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)가 기준 시각을 한 번 전달한다.

```text
[활성 그룹과 소속] → [대표 또는 시작 ≤ 조회 시각 < 종료] → [그룹별 사용자 중복 제거]
```

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupUserQueryIntegrationTest.countsCurrentUsersWithoutFilteringHistory'
```

[격리 DB 검증](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java)에서 기대 A 1명에 실제 A 4명, 폐지된 B 1명으로 실패했다(종료 1). 변경 후 같은 명령은 A 1명만 반환했다(종료 0). 고정 시각에서 시작 포함·종료 제외, 비활성 행, 기존 종료 null·0, 시작 누락을 확인했다. 이력에는 종료·예약과 비활성 행이 남는다.

[AM 호출](../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java)은 캐시를 지울 사용자 후보 조회이므로 기존 ENABLED 범위를 유지했다. [계약](../../../now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrGroupInterService.java)에 차이를 명시하고 [단일·복수·빈 목록](../../../now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java)을 확인했다. AM 권한 부여 SQL은 별도 경로로 이번 변경에 포함하지 않았다.

## 검증과 승인

- V1.0.0 · local/task242 · 2026-12-14 · Full / HIGH. [수행계획 v1 §5](../../plans/2026_12/task_m100_242.md)와 [구현계획 v1](../../plans/2026_12/task_m100_242_impl.md)을 직접 승인받았다. 1~4단계 사전 일괄 승인 범위에서 처리한다.
- Hyper-Waterfall·Skill Router로 범위를 확인하고 Java 코딩 규칙과 TDD로 동작을 검증했다. 변경 경로와 수락 조건을 대조했다. 아래 대상 및 형식 검사는 종료 0으로 89건 모두 통과했다. git diff --check 및 Graphify 갱신 종료 0.
- [수행계획 §4 회귀 명령](../../plans/2026_12/task_m100_242.md#4-변경-전-기준선과-검증) 종료 1. 224건 중 통과 184, 기존 실패 39, 기존 건너뜀 1건이다. 클래스·테스트명, 예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패와 누락은 없다.
- 착수 시 통과/전체는 HR 서비스 145/179, 연동 6/11, GraphQL 4/4, AM 선별 21/22(기존 건너뜀 1)였다. JPA 단독은 NO-SOURCE다. [착수 시점의 실패와 건너뜀](task_m100_242_stage1.md#착수-기준선)을 참고한다. 검증 후 단계 커밋과 자동 전이를 진행한다. 별도 승인은 요청하지 않는다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest' --tests '*HrGroupUserConcurrencyIntegrationTest' --tests '*HrGroupUserSchemaIntegrationTest' --tests '*HrGroupUserQueryIntegrationTest' :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrGroupQueryGqlControllerTest' --tests '*HrUserQueryGqlControllerTest' :now-hr:now-hr-inter-default:test --rerun --tests '*DefaultHrGroupInterServiceTest.invalidationIncludesPastAndReservedMemberships' :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck :now-hr:now-hr-inter:spotlessCheck :now-hr:now-hr-inter-default:spotlessCheck
```
