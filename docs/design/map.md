---
type: Reference
title: "업무에서 코드로"
description: "업무명과 도메인 접두사에서 데이터 모델 및 처리 동작의 코드 위치를 찾도록 연결한다."
tags: [업무, 코드탐색, 도메인]
---
# 업무에서 코드로

[시작점](../guide/README.md) · `now_gen@0b74b8604` 기준. 도메인 접두사와 아래 이름을 붙여 검색한다. 예를 들어 인사 소속은 `HrGroupUser`다. `HrGroupUserService`, `HrGroupUserJPARepository`처럼 기능명에 계층 이름을 붙여 범위를 좁힌다.

## 업무 데이터 53종

`src/main/java`의 `*JPARepository.java`와 `*JPAdapterRepository.java`에서 같은 접두사를 찾은 결과다. 테이블이 없는 동작은 다음 표에서 찾는다.

| 업무 / 접두사 | 이름 | 먼저 볼 동작 또는 테스트 |
|---|---|---|
| 권한 `Am` | EntityHash, Perm, PermHash, PermHashList, PermSubject, PermSubjectCond, Resource, Role, RolePerm, RoleSubject | `DefaultAmAccessChecker`, `AmGraphQLAuthorizationTest` |
| 콘텐츠 `Cms` | Board, Content, ContentBoard, ContentMediaRef, ContentPubEvent, ContentReview, ContentRevision, ContentTaxon, PreviewToken, Route, Taxon, Webhook, WebhookEvent | `CmsContentGuard`, `CmsContentTransactionIntegrationTest` |
| 회사 `Corp` | Company, Group, Schema | `DefaultCorpModelInterService.getSchema`, `DefaultCorpModelInterServiceTest` |
| 클라이언트 `Ct` | Client, ClientUri, ClientUser | `DefaultCtClientService`, `DefaultCtClientServiceTest` |
| 파일 `Flm` | Attach, File, FileAsset, FileFolder, FileItem | `DefaultFlmFileInterService.saveAttach`, `DefaultFlmFileInterServiceTest` |
| 인사 `Hr` | Group, GroupMeta, GroupUser, User, UserMeta | `HrGroupUserPeriodPolicy`, `HrGroupUserQueryIntegrationTest` |
| 로그인 `Login` | Alk, Config, History, InUser, UserInfo | `DefaultLoginHistoryInterService`, `DefaultLoginHistoryTest` |
| 공유 `Share` | AuthCode, Code, Config, DbCache, Group, History, IpFilter, ServerKey, SolidCache | `ShareModelCacheReloadTest`, `ShareCacheKeyContractTest` |

## 기능이 여러 모듈에 걸칠 때

| 찾는 것 | 첫 검색어 → 함께 확인할 곳 |
|---|---|
| 사용자 알림 | [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java) → `DefaultNoticeCenter`, `JdbcNoticeRepository`, `NoticeWorker`, `NoticeStandaloneTest` |
| 공통 추가·수정·삭제 | `AbstractCmService` → `CmRepository`, `CmValidator`, `AbstractEventListener` |
| 트리·캐시 | `AbstractTreeService`, `AbstractTreeJPAAdapter` → `AbstractSolidCacheService`, `DefaultAmCacheInvalidationServiceTest` |
| 조건·페이징 | `SearchParam` → `AbstractJPAAdapter`, `OffsetLimitPageable`, 도메인 어댑터 |
| GraphQL | `AbstractBaseQueryGqlController`, `AbstractBaseMutationGqlController` → `AbstractGqlService`, [공통·업무별 SDL](../ref/schema.md)과 실행 앱의 로딩 설정 |
| 콘텐츠 검증 | `CmsSceneValidationQueryGqlController` → 같은 이름의 `Test`. JPA 접두사 목록 밖에 있다. |
| 로그인·세션 | `SecurityAuthenticationSuccessHandler`, `DefaultAdminLoginHttpAction` → `AbstractHttpLoginSuccessService`, `DefaultHttpLoginSuccessService.loginHistory` |
| 회사별 DB | `SchemaCurrentTenantIdentifierResolver` → `SchemaMultiTenantConnectionProvider`, `SingleSchemaHibernateIntegrationTest` |
| 관리자 화면 | `ui/runtime/src/data/screens.json` → 등록된 `pages/`의 JS·Express, `adapters/`, `src/info/`, `src/locales/` |
| 서버 연결 | `AdminTemplateController`, `cfg.template.mappings.xml` → 뷰 키로 `--refs`, `A2uiPageValidator` |
| 파일 접근 | `AdminFileAccessChecker` → `FileAccessChecker`, `AdminFileAccessCheckerTest` |
| 생성기 | `SourceGenMain` → `SourceGenerateService`, `OutputPlan`, `DbmlGenerationTest` |
| 빌드·검증 | [프로젝트 목록](../../settings.gradle), [공통 빌드](../../build.gradle), [표본 선택](../../gradle/quality.gradle), [검사 대상](../../gradle/quality-domains.json), [JS 명령](../../ui/runtime/package.json) |

## 이름이 안 맞을 때

- 업무명으로 못 찾으면 화면 문구, GraphQL 필드, 오류 키, 빈 이름을 `--refs`로 추적한다. 예를 들어 `admin/adminHrGroupUser`는 서버 XML, 화면 등록부, 화면 클래스로 연결된다. `HrDeptUser`와 `HrVugroupUser`는 소속 화면의 다른 진입점이다.
- [locate.py](../tools/locate.py)는 저장소 기준 `platform`, `components`, `adapters`, `ui`, `solutions`, `tools`, `gradle`, 루트 Gradle 설정에서 지원하는 소스 확장자를 찾는다. Git 추적 파일과 무시되지 않은 새 파일을 포함한다. 본문 검색은 문자열 일치이므로 주석도 잡힌다. 파일명은 대소문자와 구분자를 무시한다. 결과 없음은 종료 코드 1이다.
- 목록에 없는 파일·설정은 `rg --files`와 `rg -n -F`로 경로를 지정해 찾는다. 상속, 런타임 등록, 동적 문자열은 호출 그래프와 다를 수 있다. 실제 주입 대상과 실행 테스트까지 확인한다. 새 접두사·예외를 추가하면 해당 행만 갱신한다.
