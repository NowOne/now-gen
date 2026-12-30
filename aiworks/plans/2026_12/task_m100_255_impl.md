# [#255](https://github.com/NowOne/now-msa/issues/255) 그룹 등록자와 수정자 기록 · 구현계획 v1

관리자 A가 그룹을 만들고 B가 이름을 바꾸면 최초 등록자는 A, 수정자는 B로 남긴다. 요청에 다른 사용자 C가 들어오거나 두 감사 필드가 빠져도 같은 결과여야 한다. 로그인 사용자 OID를 확인할 수 없으면 등록과 수정을 거부한다.

[수행계획 v1](task_m100_255.md)에서 승인한 Full HIGH 작업이다. 이 작업은 Batch 모드로 진행됩니다 — Stage 1~3 자동 승인. [허용 파일과 예산](task_m100_255.md#4-허용-파일과-예산)은 적극 실행 90분·12파일·5커밋이다. 구현계획과 소스·테스트·문서 수정 및 실행을 승인받은 뒤 1단계를 시작한다.

## 1. 변경 경계

운영 소스는 [HrGroupMutationGqlController](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupMutationGqlController.java#L25) 한 곳만 변경한다. [소속 변경의 처리자 결정](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java#L42)과 같은 규칙을 적용한다.

```text
hrGroup.add / edit
  → 기존 processInput으로 요청 컨텍스트의 회사 선택
  → 서버 로그인 사용자 OID 확인
      ├─ 사용자 없음, OID 누락·빈 값·공백 → ACCESS_DENIED
      └─ 유효 → 요청 DTO에서 감사 필드 정리
                  ├─ add  → 등록자와 수정자에 로그인 OID → 서비스 등록
                  └─ edit → 수정자에만 로그인 OID → 서비스 수정
```

- [공통 수정 경로](../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java#L76)의 회사 선택과 서비스 위임을 유지한다. `inputToDTO`에서 `LoggedInfoService.loginUser()`의 OID를 요청당 한 번 읽는다. 유효하지 않으면 `actorUserOid`의 `CmErrorCode.ACCESS_DENIED`로 거부한다. 클라이언트가 전달한 회사나 처리자를 대체값으로 사용하지 않는다.
- 원래 DTO의 그룹 OID, 소유자, 유형, 이름, 부모 등 업무 필드를 보존한다. 등록자와 요청의 등록·수정 시각은 전달하지 않고 수정자에 로그인 OID를 넣는다. 등록에만 `add`를 재정의해 기존 `@SchemaMapping(field = "add")`와 입력 바인딩을 유지하고, `processInput`과 동일한 변환을 거친 뒤 등록자도 같은 OID로 설정한다. 등록 여부를 그룹 OID 유무로 추정하지 않는다.
- [등록 매핑](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L90)은 두 사용자 값을 사용한다. [수정 매핑](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L178)은 수정자를 바꾸고 기존 등록자·등록 시각을 보존한다. 서버가 시각을 기록하는 기존 경로를 사용하며 과거의 빈 등록자도 임의로 채우지 않는다.
- [공개 입력과 명령](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.group.graphqls#L30), 공통 컨트롤러, 서비스, JPA, 엔티티, 생성기, 빌드 설정은 유지한다. `remove`, `changeUseYn`, `changeParentOrder`와 메타 명령의 처리자 정책은 건드리지 않는다.

## 2. 1단계 · 컨트롤러와 GraphQL 계약

[컨트롤러 검사](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupMutationGqlControllerTest.java)에 아래 R 한 건만 먼저 추가한다. 회사 컨텍스트를 설정하고 로그인 사용자를 A로 정한다. 그룹 등록 입력에는 등록자·수정자 C를 넣고 서비스에 전달된 DTO를 포착한다. 수정 전 기대 실패는 **등록자가 A여야 하나 C가 전달됨**이다. 같은 이름과 단언의 검사로 수정 후 등록자·수정자 모두 A인지 확인한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrGroupMutationGqlControllerTest.usesLoginActorOnAdd'
```

이후 DEPT와 VG 각각에서 다음 조건을 검사한다. 등록과 수정에 서로 다른 로그인 사용자를 사용해 요청 간 값이 섞이는 경우를 검출한다.

| 입력 및 조건 | 확인할 결과 |
| --- | --- |
| A가 등록, C 지정 또는 감사 필드 생략 | 등록자 A, 수정자 A, 회사 컨텍스트 우선, 그룹 정보 유지 |
| B가 수정, C 지정 또는 감사 필드 생략 | 등록자·등록 시각 미전달, 수정자 B, 대상 OID와 변경 이름 유지 |
| 사용자 없음, OID가 null·빈 문자열·공백 | 등록·수정 모두 지정된 접근 오류, 서비스 호출 없음 |
| 회사 선택 누락 | 기존 회사 확인 실패 유지, 변경 호출 없음 |
| Spring GraphQL 매핑 | 격리된 최소 스키마에서 실제 컨트롤러의 `hrGroup.add`와 `edit`를 실행해 바인딩·서비스 전달값 확인 |

검사 메서드마다 첫 애너테이션 위에 입력과 기대 결과를 설명한다. 컨트롤러에는 등록과 수정을 구분하는 이유를 주석으로 남긴다.

## 3. 2단계 · 실제 저장과 거부 경계

[관리자 모듈의 격리 통합 검사](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/HrGroupAuditIntegrationTest.java)에서 기존 모듈 의존성으로 실제 그룹 컨트롤러 → DefaultHrGroupGqlService → DefaultHrGroupService → HrGroupJPAdapterRepository → H2를 연결한다. 서버를 기동하거나 운영 설정을 읽지 않는다. 로그인 사용자와 그룹 이벤트 발행은 검사에서 제어하고 실제 그룹 저장은 대역으로 바꾸지 않는다.

1. 사례마다 독립된 메모리 H2와 실제 JPA 저장소를 구성한다. [기존 HR 통합 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java#L60)의 트랜잭션 방식과 같은 원리로 쓰기와 재조회를 분리한다.
2. 부서·가상그룹 각각에서 C 지정과 필드 생략을 나눠 A로 등록한다. 커밋 후 별도 트랜잭션에서 행의 OID·등록자 A·수정자 A·서버 등록 시각을 읽는다. 그룹 소유자와 처리자가 구분되는지도 확인한다.
3. B로 이름을 변경하고 다시 커밋한 뒤 같은 행을 새 트랜잭션에서 읽는다. 등록자 A와 최초 등록 시각이 유지되고 이름과 수정자 B가 반영돼야 한다. 요청 시각을 구별할 수 있는 값을 사용하고 시계의 해상도에 의존하지 않는다. 성공 시 ADD·EDIT 발행도 확인한다.
4. 로그인 정보가 불완전한 등록·수정은 예외를 확인한 뒤 별도 트랜잭션에서 신규 행 부재와 기존 행 불변을 대조한다. 준비용 등록과 검사 대상의 이벤트를 구분해 거부된 요청의 발행이 0회인지 확인한다. 각 검사 후 독립 DB 자원을 닫는다.

## 4. 3단계 · 문서와 최종 검증

[그룹 규칙](../../../docs/reference/now-hr/membership.md#22-부서-계층과-fullpath)에 두 GraphQL 명령의 처리자 출처, 등록자 보존과 로그인 정보 누락 시 동작을 기록한다. 다른 저장 경로나 실제 관리자 서버 전체의 인증을 검증했다고 확대 해석하지 않는다.

| 단계 | 필수 검사 | 변경 및 결과 기록 |
| --- | --- | --- |
| 1 | R 실패 확인 → R 통과 → A → B | 컨트롤러·단위 검사, 계획·할 일, 1단계 보고와 Graphify 갱신 |
| 2 | A → I → B | 격리 H2 검사, 2단계 보고 |
| 3 | A → I → B | 그룹 규칙, 3단계 보고 |
| FINAL | A → I → B 및 전체 변경 독립 대조 | 독립 검증과 최종 보고, 할 일 갱신 |

A·I·B는 [수행계획 §5의 명령](task_m100_255.md#5-검증과-중단-기준)을 그대로 사용한다. 모든 Gradle 명령은 먼저 `--dry-run`으로 생성·자동 수정 태스크가 없음을 확인한다. I는 기존 소속 5건과 신규 통합 검사, B는 기존 HR 359건과 신규 컨트롤러 검사를 포함한다. A는 B에 포함되므로 합산하지 않는다. 실행별 XML을 분리해 클래스·검사 이름·횟수를 비교하고 신규 클래스가 실제 실행됐는지 별도로 확인한다.

각 단계에서 허용 경로, `git diff --check`, 기존 단언 보존과 필수 검사 종료 0을 확인하고 변경과 보고를 함께 커밋한다. 예상과 다른 R 실패, 필수 검사 실패·누락, 범위나 예산 변경, 외부 접근 필요 시 중단한다. 복구 시 단계 커밋을 역순으로 되돌리며 1단계 복원 시 요청의 처리자 값이 다시 전달될 위험을 고려한다.

구현에 참여하지 않은 검증자가 최초 기준 `ba0d15812312d3dada8c2c942362463a46ce036d`부터 3단계 완료 커밋까지 직접 대조한다. [독립 검증 기록](../../working/2026_12/task_m100_255_verify.md)에 FINAL PASS를 남긴 뒤 최종 승인을 요청한다. 병합·이슈 종료·원격 반영은 포함하지 않는다.
