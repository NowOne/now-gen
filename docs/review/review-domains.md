---
type: Report
title: "업무 6개 영역의 구현 경로와 회귀 기준"
description: "여섯 업무 영역의 입력 변환과 저장 조건, 계층 간 호출을 회귀 테스트 관찰값에 연결한다."
tags: [도메인, 구현경로, 회귀]
---
# 업무 6개 영역의 구현 경로와 회귀 기준

[전체 검토](java-review.md) · [모듈 색인](../ref/index.md) · [실행 명령](../guide/run.md)

기존 리팩토링에서 직접 변경하지 않은 운영 파일 366개를 기준으로 작성했다. 입력 변환, 호출 대상, 저장 조건과 테스트의 관찰값을 연결했다. 아래 숫자는 이 검토에 포함한 파일 수다. 각 모듈의 전체 파일 수는 [모듈별 통계](java-modules.md)에서 확인한다.

| 모듈 접두사 | 공통 모델 | 연동 계약 / 구현 | 서비스 계약 / 구현 | 저장소 계약 / JPA | 일반 / 스키마 엔티티 | GraphQL 계약 / 구현 / 컨트롤러 | 소계 |
|---|---:|---:|---:|---:|---:|---:|---:|
| [now-am](../ref/now-am.md) | 11 | 1 / 3 | 11 / 11 | 10 / 20 | — | 10 / 10 / 19 | 106 |
| [now-corp](../ref/now-corp.md) | 4 | 1 / 1 | 3 / 3 | 3 / 3 | 3 / 3 | 3 / 3 / 6 | 36 |
| [now-ct](../ref/now-ct.md) | 4 | 2 / 2 | 3 / 3 | 3 / 3 | 3 / 3 | 3 / 3 / 3 | 35 |
| [now-flm](../ref/now-flm.md) | 6 | 1 / 1 | 5 / 11 | 5 / 10 | — | 5 / 5 / 7 | 56 |
| [now-hr](../ref/now-hr.md) | 7 | 2 / 2 | 6 / 17 | 5 / 12 | — | 5 / 5 / 9 | 70 |
| [now-login](../ref/now-login.md) | 6 | 4 / 4 | 5 / 5 | 5 / 5 | 5 / 5 | 5 / 5 / 9 | 63 |

## 어디에서 동작이 결정되는가

- `cmm`의 31개 업무 모델은 `Input.toDTO`의 빌더에 옮기는 필드와 이벤트 대상이 다르다. 예를 들어 `AmPerm`은 자원·동작·범위를, `HrGroupUser`는 사용자·그룹·기간을 보낸다. 동일한 요청·응답 래퍼를 줄이려고 모델 타입을 합치면 개별 입력 경계가 사라진다.
- 현재 [모듈 구조](../design/architecture.md#solution-assembly)에서 `api`는 업무 연동·서비스·저장소 계약을 제공한다. `application`은 연동과 상태 전이를 구현하고 `persistence-jpa`는 저장소 계약을 구현한다.
- `graphql`의 조회·변경 진입점은 `@QueryMapping` 또는 `@MutationMapping`에서 해당 타입의 게이트를 반환한다. 클라이언트의 단순 위임은 [CtCrudConfiguration](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/service/CtCrudConfiguration.java)에서 기본 빈 이름과 DTO별 주입 타입을 확인한다.
- `persistence-jpa-entity`와 `persistence-jpa-entity-schema`는 같은 정규화 클래스 이름을 갖는다. 두 변형을 함께 로딩하지 않는다. 11쌍에서 `CorpGroupEntity`는 테이블 매핑까지 같고, 나머지 10쌍은 스키마 변형에 `public_schema`가 있다. 회사 그룹에 일괄적으로 스키마를 붙이면 현재 동작이 달라진다.
- 검토 당시 여섯 `webmvc` 모듈은 현재 업무별 `starter`로 통합했다. HTTP 진입점은 관리자 서버와 공통 웹 모듈에서 찾는다.

## AM · 권한

**조회** `DefaultAmAccessChecker.check`는 사용자로 클라이언트를 결정하고 URL에 해당하는 활성 리소스와 권한 해시를 확인한다. 사용자 권한과 리소스 권한에 교집합이 있어야 통과한다. `GqlAmAccessChecker`는 설정된 역할 목록을 대조한다. 이 두 판정은 따로 유지한다.

**캐시** `DefaultAmModelInterService`에서 역할·권한은 접두사와 조회 함수만 달라 같은 함수로 모았다. 결과가 `null`이면 쓰지 않고 빈 목록은 `[]`로 저장한다. 메뉴는 `CmPathNode` 변환이 필요하고 클라이언트 메뉴는 캐시에 든 `clientOid`까지 대조한다. `DefaultAmCacheInvalidationService`는 사용자별로 일반 메뉴 키와 클라이언트 메뉴 키를 모두 지운다.

**변경** `AmResourceMutationGqlController.addPermList` → `DefaultAmResourceGqlService` → `DefaultAmResourceService` → `DefaultAmEntityHashService.savePermList` 순서다. 기존 권한을 합칠 때 전달받은 목록을 수정했고, 삭제할 때도 연동 결과를 직접 수정했다. 두 지점에서 변경이 필요한 경우 복사한 목록을 사용한다. `DefaultAmPermHashService`는 정렬·중복 제거 후 저장된 집합을 조회한다. 조건 추가·삭제는 `DefaultAmPermSubjectCondGqlService`에서 부모 서비스로 보내 조건 수를 갱신한다.

**저장** `AmRolePerm`과 `AmPermHashList`의 표시용 `permName`과 `permCode`만 `amPerm` 내부 조인으로 찾는다. 두 JPA 어댑터는 패키지 내부 `AmPermissionJoin`을 공유한다. `permOid`는 루트, 점으로 구분된 경로는 상위 어댑터의 규칙을 유지한다.

- [DefaultAmEntityHashServiceTest.java](../../components/authorization/application/src/test/java/com/nowone/am/service/impl/DefaultAmEntityHashServiceTest.java) — 수정 전 읽기 전용 목록으로 추가·삭제 시 모두 예외가 발생했다. 수정 후 요청 순서와 마지막 권한 삭제를 확인했다.
- [DefaultAmModelInterServiceCacheInvalidationTest.java](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceCacheInvalidationTest.java) 및 [DefaultAmCacheInvalidationServiceTest.java](../../components/authorization/application/src/test/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationServiceTest.java) — 권한 없음과 조회 결과 없음, 메뉴 키 두 종류의 무효화를 구분한다.
- [AmPermissionJoinTest.java](../../components/authorization/persistence-jpa/src/test/java/com/nowone/am/persistence/jpa/AmPermissionJoinTest.java) — 두 표시 필드의 조인, 중첩 경로, 질의 간 조인 맵 격리를 확인한다.
- [AmResourceGqlControllerTest.java](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmResourceGqlControllerTest.java) — 부모·선행 OID를 서비스로 그대로 전달한다. [AmGraphQLAuthorizationTest.java](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java) — 비로그인 역할 변경을 `NOT_LOGIN`으로 거부한다.

## Corp · 회사와 스키마

`DefaultCorpModelInterService.getSchema`는 회사 OID와 활성 상태로 조회한다. 해당 행이 없으면 활성 스키마가 전혀 없는 경우와 특정 회사만 누락된 경우를 구분한다. 앞의 경우는 `null`, 뒤의 경우는 `USER_NOT_FOUND`다. 전체 목록 키와 회사별 키를 섞지 않는다.

`DefaultCorpCompanyService`는 `compId`로 회사를 찾고, `CorpCompanyJPARepository`는 이름과 OID 조회를 지원한다. `DefaultCorpSchemaService`는 공통 CRUD에 스키마 저장소를 연결한다. `CorpGroupMutationGqlController`의 위치·사용 변경은 `DefaultCorpGroupGqlService`를 거쳐 `DefaultCorpGroupService`에서 처리한다. 그룹 삭제는 트리 처리 결과를 `edit`로 저장한다. 회사 단건의 삭제와 구분한다.

- [DefaultCorpModelInterServiceTest.java](../../components/company/application/src/test/java/com/nowone/corp/inter/impl/DefaultCorpModelInterServiceTest.java) — 전체 맵과 다른 회사의 캐시를 동시에 준비하고 각각의 값이 추가 저장소 조회 없이 반환되는지 확인한다.
- [CorpCompanyEditTest.java](../../components/company/persistence-jpa/src/test/java/com/nowone/corp/persistence/jpa/CorpCompanyEditTest.java) — 변경하지 않은 회사 ID 보존, 기존 엔티티 한 번 조회, 없는 회사에 대한 오류를 확인한다. 스키마별 실제 DB 연결은 이 테스트 범위 밖이다.

## CT · 클라이언트

`DefaultCtModelInterService`는 클라이언트 단건과 클라이언트별 활성 URI 맵을 분리한다. `CtClientUriService.get`의 두 번째 키는 URI 유형, `CtClientUserService.get`의 두 번째 키는 사용자 OID다. `DefaultCtInterService`는 미등록과 비활성 연결을 모두 거부한다. `DefaultCtClientService`는 비밀값이 제공되지 않은 등록과 명시적인 교체를 분리한다. 입력값의 가공은 서비스에 남겨 두고, 조회 컨트롤러 세 개는 해당 GraphQL 서비스로 연결한다.

- [DefaultCtInterServiceTest.java](../../components/client/application/src/test/java/com/nowone/ct/inter/impl/DefaultCtInterServiceTest.java) — 요청한 클라이언트의 연결만 조회하고 비활성 연결을 거부한다.
- [DefaultCtClientServiceTest.java](../../components/client/application/src/test/java/com/nowone/ct/service/impl/DefaultCtClientServiceTest.java) — 신규 발급과 기존 입력 보존을 비교한다. [CtEventRoutingTest.java](../../components/client/application/src/test/java/com/nowone/ct/service/event/CtEventRoutingTest.java) — 등록·변경·삭제에서 원본 이벤트가 한 번씩만 전달되고 미지원 유형이 무시되는지 확인한다.

## FLM · 파일과 첨부

`DefaultFlmFileInterService.saveFile` → `DefaultFlmFileService.saveFile`에서 파일 OID로 찾고 없으면 같은 출처의 항목을 찾는다. 현재 버전과 해시가 같으면 기존 항목을 갱신한다. 파일 자체, 버전별 항목, 파생 자산의 저장 책임을 구분한다. 폴더 생성은 `DefaultFlmFileFolderGqlService`에서 소유자를 보강하고 `DefaultFlmFileFolderService`에서 부모와 순서를 처리한다.

`DefaultFlmAttachService`는 임시 첨부 재사용 시 `TEMP`, 비활성 상태, 입력자 일치를 요구한다. 항목 저장·제거 뒤에 개수와 크기를 다시 계산한다. `FlmEventHistory`는 공통 이력 구성만 담당한다. 파일 항목의 회사 OID 전달과 다섯 이벤트의 커밋 후 비동기 수신 경계는 각 리스너에 남아 있다.

- [DefaultFlmFileInterServiceTest.java](../../components/file/application/src/test/java/com/nowone/flm/service/impl/DefaultFlmFileInterServiceTest.java) — 폴더 ID, 항목 객체, 파싱 옵션을 그대로 전달하는지 확인한다. [FlmEventHistoryTest.java](../../components/file/application/src/test/java/com/nowone/flm/service/event/FlmEventHistoryTest.java) — 이력 전후 값과 회사 OID, 이력 서비스 예외 전파를 확인한다.
- [FileHttpContractTest.java](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) — 접근 검사 거부 시 업로드 서비스를 호출하지 않는다. 이 검사는 파일 버전 충돌이나 외부 저장소 업로드의 성공을 보장하지 않는다.

## HR · 사용자와 소속

`DefaultHrUserStatusService.confirmAdmission`은 처리자와 부서 계획을 확인하고 사용자 상태 변경, 소속 등록, 예정 정보 정리를 수행한다. `HrUserTransitionPolicy`는 사용자 구분별 초기 상태를 검사하고 `HrUserProfilePatch`는 프로필 변경과 연락처 생략을 구분한다. `HrUserJPAdapterRepository`는 명시적 `flush`를 유지한다. `HrDtoMapper`의 공통 필드 복사와 원본 연락처 처리의 책임은 다르다.

`DefaultHrGroupUserService`는 사용자 잠금 후 대표 부서 전환과 일반 소속 기간 검증을 구분한다. `HrGroupUserJPARepository.findUserCount`는 활성 그룹과 관계를 대상으로 사용자 OID를 중복 제거한다. 일반 소속의 시작은 포함하고 종료는 제외한다. `HrGroupUserEventListener`는 커밋 전에 필요한 값을 복사하고 커밋 뒤 `HrGroupUserHistoryRecorder`를 통해 기록과 재시도 확인을 분리한다.

`DefaultHrGroupInterService`는 메타를 한 번에 가져와 그룹별로 모은다. `HrGroupEventListener`는 변경 전후 그룹에서 캐시 키를 바로 구하고, `HrGroupMetaEventListener`는 그룹 OID를 중복 제거한 뒤 그룹을 조회한다. 메타 삭제 이력은 이전 DTO만으로도 대상을 복구한다. 두 경로의 조회 비용과 삭제 의미가 달라 분리했다. `HrGroupMetaValidator.validate`는 현재 비어 있어 주입된 저장소만 보고 검증이 수행된다고 판단하면 안 된다.

- [HrGroupUserConcurrencyIntegrationTest.java](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserConcurrencyIntegrationTest.java) — 두 대표 부서 요청이 끝난 뒤 활성 대표 한 건과 커밋된 변경을 확인한다. [HrGroupUserQueryIntegrationTest.java](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java) — 반열린 기간과 과거 종료값 규칙을 검사한다.
- [DefaultHrGroupInterServiceTest.java](../../components/organization/application/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java) — 두 부서의 메타를 하나의 IN 조회로 가져와 각 부서에 연결한다.
- [HrUserQueryGqlControllerTest.java](../../components/organization/graphql/src/test/java/com/nowone/hr/graphql/controller/HrUserQueryGqlControllerTest.java) — 자식 필드의 상태별 별칭을 구분하고 같은 조건의 부모들은 묶어서 조회한다. [HrMetaHistoryTest.java](../../components/organization/application/src/test/java/com/nowone/hr/service/event/HrMetaHistoryTest.java) — 대상이 없는 이벤트는 요청 순번을 소비하지 않는다.

## Login · 계정과 세션

`DefaultLoginUserInterService.registerAlkIfAbsent` → `DefaultLoginAlkService.addIfAbsent`는 유형·사이트·외부 ID 조합을 조회한다. 소유자가 같으면 기존 값을 반환하고 다르면 변경을 거부한다. 일반 등록에는 기존 연결을 수정하는 경로가 있어 두 진입점을 합치지 않는다. `LoginAlkEntity`의 유일 제약도 같은 세 필드다.

`DefaultLoginInfoInterService`는 계정을 잠그고 `DefaultLoginInUserService`의 실제 만료 결과에 따라 로그인 수를 조정한다. `LoginInUserJPARepository.expireActive`와 `LoginUserInfoJPARepository`의 계정 잠금·카운트 변경은 같은 업무의 다른 저장 책임이다. `DefaultLoginUserInfoGqlService.initPassword`는 명시 입력과 자동 생성의 검증 경로를 분리한다. 설정 조회와 로그인 이력 추가는 각 연동 계약을 통해 호출한다.

- [DefaultLoginAlkServiceTest.java](../../components/identity/application/src/test/java/com/nowone/login/service/impl/DefaultLoginAlkServiceTest.java) — 다른 소유자일 때 저장·수정과 새 OID 발급이 없는지 확인한다. [DefaultLoginUserInterServiceTest.java](../../components/identity/application/src/test/java/com/nowone/login/inter/impl/DefaultLoginUserInterServiceTest.java) — 신규 전용 호출을 지원하지 않을 때 일반 등록으로 넘어가지 않는다.
- [LoginSessionExpirationTest.java](../../components/identity/application/src/test/java/com/nowone/login/inter/impl/LoginSessionExpirationTest.java) — 반복 만료해도 소유자 카운트 감소는 한 번이다. [DefaultLoginUserInfoGqlServiceTest.java](../../components/identity/graphql/src/test/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlServiceTest.java) — 자동 생성에는 명시 입력 검증을 적용하지 않는다.

## 검증 범위

이번 추가 수정에서 AM 캐시·조인 테스트 22건을 변경 전후 같은 입력으로 비교했다. 권한 목록의 읽기 전용 입력은 별도 2건으로 실패를 재현하고 수정 후 통과를 확인했다. 나머지 테스트 링크는 해당 경로가 무엇을 검증하는지 보여 준다. 외부 DB별 실행, 실제 부하에서의 성능, 별도 솔루션의 모든 배포 조합까지 이 수치에 포함하지 않는다.
