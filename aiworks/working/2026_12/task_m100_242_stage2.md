# [#242](https://github.com/NowOne/now-msa/issues/242) · 2단계 · 사용자별 GraphQL 별칭과 상태 분리

[사용자 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java)에서 두 로더의 키에 상태를 포함했다. [실행 테스트](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrUserQueryGqlControllerTest.java)에서 같은 요청의 활성·비활성·무필터 별칭을 정순과 역순으로 검사했다.

```diff
- return loader.load(dto);
+ return loader.load(new UserListKey(dto, itemStatus));
```

```sh
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrUserQueryGqlControllerTest.separatesAliasesInBothOrders'
```

변경 전에는 메타 세 목록에 m1만, 소속 세 목록에 d2만 나와 기대 결과와 달랐다(종료 1). 수정 후 같은 명령으로 통과했다(종료 0). 두 부모의 동일 조건은 목록별 IN 조회 한 번으로 처리하고, 빈 목록과 같은 부모의 중복 별칭도 확인했다. 다음 요청에서 새 요청 ID로 다시 조회했다. 요청 컨텍스트에 상태를 덮어쓰지 않고 기존 공통 로더가 요청 스코프를 캡처한다. 테스트는 실제 GraphQL 실행기와 모의 하위 서비스를 사용하며 HTTP·인가·운영 DB는 제외했다.

## 검증과 승인

- V1.0.0 · local/task242 · 2026-12-14 · Full / HIGH. [수행계획 v1 §5](../../plans/2026_12/task_m100_242.md)와 [구현계획 v1](../../plans/2026_12/task_m100_242_impl.md)을 직접 승인받았다. 1~4단계 사전 일괄 승인 범위에서 처리한다.
- Hyper-Waterfall·Skill Router로 범위를 확인하고 Java 코딩 규칙과 TDD로 동작을 검증했다. 변경 경로와 수락 조건을 대조했다. 아래 대상 및 형식 검사는 종료 0으로 85건 모두 통과했다. git diff --check 및 Graphify 갱신 종료 0.
- [수행계획 §4 회귀 명령](../../plans/2026_12/task_m100_242.md#4-변경-전-기준선과-검증) 종료 1. 220건 중 통과 180, 기존 실패 39, 기존 건너뜀 1건이다. 클래스·테스트명, 예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패와 누락은 없다.
- 착수 시 통과/전체는 HR 서비스 145/179, 연동 6/11, GraphQL 4/4, AM 선별 21/22(기존 건너뜀 1)였다. JPA 단독은 NO-SOURCE다. [착수 시점의 실패와 건너뜀](task_m100_242_stage1.md#착수-기준선)을 참고한다. 검증 후 단계 커밋과 자동 전이를 진행한다. 별도 승인은 요청하지 않는다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest' --tests '*HrGroupUserConcurrencyIntegrationTest' --tests '*HrGroupUserSchemaIntegrationTest' --tests '*HrGroupUserQueryIntegrationTest' :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrGroupQueryGqlControllerTest' --tests '*HrUserQueryGqlControllerTest' :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck
```
