# now-hr · 03 프로젝트 품질

> 최신 판정 · [#253 병합 후 재평가](#hr253) · 신규 등록과 이동이 같은 유형 검사를 사용한다. 기존 데이터와 정렬 충돌은 별도 확인이 필요하다.

> 이전 판정 · [#251·#252 및 JPA 변경 후 재평가](#hr252) · 상태와 트리 변경을 일반 수정에서 통제한다. 새 그룹을 등록할 때는 부모와 자식의 유형 검사가 빠져 있다.

> 이전 판정 · [#249·#250 통합 후 재평가](#hr250) · 이름만 수정할 때 부서 구조를 보존한다. 상태와 부모를 지정하는 일반 수정은 추가 보완이 필요하다. 아래 이전 평가는 당시 기준으로 보존한다.

> 2026-12-15 [HR-07 재평가](#hr07) · 소속 등록과 사용자 별칭 문제를 해결했다. 아래 원문과 행 번호는 `39daa878e` 당시 기록이다.

소속 등록의 종료 시각 처리와 사용자 하위 목록의 상태 구분을 먼저 고쳐야 한다. 계층 분리는 양호하지만 두 경로의 변경 안전성은 보완이 필요하다.

| 항목 | 내용 |
|---|---|
| 회차 · 단계 · 상태 | 2026-12-12 · 03 · COMPLETED |
| 평가 일시 · 대상 | 2026-12-14 11:40 KST · now-hr 하위 11개 Gradle 프로젝트 |
| 브랜치 · 기준 커밋 | `local/devel` · 회차 `e26e1cea5` → 이번 검토 `39daa878e22ac54d3a5777424ad319d43c66b44c` |
| 작업 트리 · 검토 수준 | HR 착수 시 clean · 정적 전수 검색과 소속·사용자 흐름 상세 검토, 그 외 표본 |
| 선행 결과 | [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 03](../../shared/03-project-quality.md) |

모듈명은 `:now-hr:now-hr-` 뒤의 이름이다. 상위 `:now-hr`은 구조 전용으로 N/A다. 파일 링크는 검토 시점의 저장소 경로와 시작 행을 가리킨다.

## 1. 프로젝트별 판정

[01 직접 의존·소비자 표 284–294행](../../01-project-discovery.md#L284)와 현재 모듈 build.gradle, settings.gradle 80–90행을 대조했다. HR 하위 빌드 선언은 동일하다. HR 변경 11건은 README, 이력 리스너 4개, 테스트 6개다. 공통 모듈과 관리 서버는 실제 연결 지점만 확인했다. 저장과 조회에 모두 영향을 주는 기간·대표 부서·중첩 필터를 상세 검토했다. 루트 AGENTS.md와 프로젝트 Java 규칙을 적용했다.

| 모듈 | 운영/테스트 Java | B | F | G | K | 책임·계약과 근거 |
|---|---|---|---|---|---|---|
| cmm | 7/1 | 3 | 3 | 3 | 2 | [HrGroupUser 161–237](../../../../../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java#L161) 입력→DTO 기간·상태 전달. inter·서비스·저장소와 외부 common까지 필드 영향 |
| graphql-service | 5/0 | 3 | 3 | 3 | 3 | HrGroupUserGqlService가 공통 GqlService 타입을 지정. 컨트롤러와 구현 연결 |
| graphql-service-default | 5/3 | 3 | 3 | 2 | 3 | [DefaultHrGroupUserGqlService 66–99](../../../../../../../now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java#L66) 목록별 JOB 조회 1회, 페이지 정보 보존. shareModelService 주입명은 타입명 규칙과 차이 |
| graphql-service-default-controller | 10/1 | 2 | 2 | 2 | 2 | [HrUserQueryGqlController 103–146](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java#L103) 상태 인수와 배치 키 불일치 F-03-006. 그룹은 분리 |
| inter | 2/0 | 3 | 2 | 3 | 2 | HrGroupInterService·HrUserInfoInterService를 AM·common-impl에 공개. 사용자 목록에 종료 관계를 포함할지 불명확 |
| inter-default | 2/2 | 2 | 2 | 2 | 2 | [DefaultHrGroupInterService 103–177](../../../../../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java#L103) 회사별 목록과 상태 기반 사용자 조회. 기간 요건 확인 필요 |
| persistence | 5/0 | 3 | 2 | 2 | 2 | [HrGroupUserRepository 21–39](../../../../../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java#L21) 기간 검사 분리. 대표 해제의 효과와 집계 기준 설명 부족 |
| persistence-jpa | 15/0 | 3 | 2 | 2 | 2 | [HrGroupUserJPARepository 25–53](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java#L25) 일괄 갱신·반열림 구간 구현. 유일 키 매핑 차이 |
| service | 6/0 | 3 | 2 | 3 | 2 | [HrGroupUserService 21–49](../../../../../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java#L21) 종료·목록·정리 계약. [HrGroupService 18](../../../../../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java#L18) Bean 교체 예시 F-02-004 |
| service-default | 16/14 | 2 | 2 | 2 | 2 | [DefaultHrGroupUserService 87–117](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L87) 기간 정규화 F-03-005. [DefaultHrGroupService 66–126](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L66) 트리 변경과 검증 분리 |
| webmvc | 0/0 | N/A | 3 | 3 | 3 | build.gradle로 cm-data·cm-webmvc·HR service 조립. 관리 서버 소비, 독립 업무 로직 없음 |

| 영역 | 판정·점수 | 근거와 한계 |
|---|---|---|
| B 코드 품질 | 보완 필요 2 | 수동 확장 분리는 양호하나 null 처리와 배치 인수 손실 확인. 전 경로 실행 미확인 |
| F 문서 일치 | 부분 일치 2 | 아래 기간 계약·SDL 차이. 실제 DDL 미확인 |
| G 유지보수 | 보완 필요 2 | 주입명·무주석 계약·배치 방식 편차. 포맷 검사 미실행 |
| K 변경 안전성 | 보완 필요 2 | 단위 테스트가 일부 경계를 잡지만 쿼리와 사용자 별칭 회귀 근거 부족 |
| 의존 위험 | 조건부 | [02](../../02-architecture-foundation.md) F-02-001 공개 HR 타입과 F-02-008 SDL 호환은 소비자 검증 필요. F-02-002 조립 전용 구조는 결함으로 집계하지 않음 |

## 2. 자체 발견

| 항목 | F-03-005 · 무기한 소속 등록 실패 | F-03-006 · 사용자 하위 목록의 상태 혼용 |
|---|---|---|
| 영역 · 유형 | B·F·K 자체 결함 | B·F·G·K 자체 결함 |
| 원인 → 영향 | service-default → GraphQL·서비스 호출자 | graphql-service-default-controller → 관리 서버 조회 |
| 심각도 · 확신도 · 확인 | Medium · 높음 · 정적 확인 | Medium · 높음 · 정적 확인 |
| 복제 · 우선순위 | R2 · P1 | R3 · P1 |

### F-03-005 · 가입 시각과 종료 시각을 혼동한다

- **기대와 경로**　[소속 규칙 §8](../../../../../../../docs/reference/now-hr/membership.md)에서 일반 관계의 종료 생략은 무기한이다. [hr.groupuser.graphqls 33–55](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.groupuser.graphqls#L33) → [HrGroupUserMutationGqlController 21–34](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java#L21) → [HrGroupUser 207–220](../../../../../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java#L207) → [DefaultHrGroupUserGqlService 108–112](../../../../../../../now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java#L108) → [DefaultHrGroupUserService 252–272](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L252) 순으로 값이 전달된다.
- **실제와 영향**　일반 소속에 시작·가입 시각을 주고 종료를 비우면 [HrGroupUserValidator 66–75](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java#L66) 를 통과한다. normalizeAddPeriod 93행은 가입 시각이 있으면 종료 시각에 equals를 호출한다. null이면 112행의 무기한 보정 전에 예외가 나서 저장하지 못한다. 97–101행에서 보정한 시작 시각도 일반 관계 빌더에 반영되지 않는다.
- **반대 근거와 복제**　가입 시각까지 비우면 단락 평가로 정상 경로다. [DefaultHrGroupUserServiceTest 96–120](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java#L96) 는 이 조합을 다룬다. 같은 날짜 보정 코드를 옮기면 반복될 수 있다.
- **최소 개선과 완료 기준**　가입 시각 자체의 null·기준값을 검사하고 시작 기준값의 의미를 정해 저장값과 일치시킨다. 가입·종료 시각 지정과 생략을 교차해 지정값 보존, 무기한 END_TIME, 잘못된 기간 저장 0회를 단언한다.

### F-03-006 · 사용자 메타와 소속의 배치 키에 상태가 없다

- **기대와 실제**　[hr.user.graphqls 76–77](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.user.graphqls#L76) 의 metaList와 deptList는 각각 itemStatus를 받는다. [HrUserQueryGqlController 40–69](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java#L40) 및 103–146행은 필드 종류별 요청 컨텍스트에 처음 받은 null 이외의 상태 하나를 두고 부모 DTO만 load한다. [GqlBatchLoadHelper 76–99](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java#L76) 및 127–128행은 한 묶음에 상태 하나를 적용한다.
- **조건과 영향**　한 사용자의 같은 필드를 활성·비활성·무필터 별칭으로 조회하면 서로 다른 조건을 동시에 표현하지 못한다. 두 필드끼리는 키가 다르며 단일 상태 요청에는 이 충돌이 없다. 공통 helper에 상태별 부모 집합을 넘기면 분리가 가능하다.
- **복제와 최소 개선**　신규 중첩 필드로 전파되기 쉽다. 같은 모듈의 [HrGroupQueryGqlController 77–127](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupQueryGqlController.java#L77) 처럼 부모와 상태를 함께 키로 쓰고 null을 별도로 조회한다.
- **완료 기준**　[HrGroupQueryGqlControllerTest 103–206](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupQueryGqlControllerTest.java#L103) 의 세 별칭, 동일 조건 병합, 부모 간 일괄 조회를 사용자 두 필드에 각각 적용한다. 별칭 순서를 바꿔도 결과가 같고 요청 간 값이 남지 않아야 한다.

## 3. 문서 대조와 변경 경로

| 문서·규칙 | 구현·판정 | 정비 방향 |
|---|---|---|
| docs/manual/architecture.md · docs/modules/now-hr.md · 용어집 | service → persistence → JPA, 업무 사용자와 기간 관계 분리 일치 | 인터페이스 경계 유지 |
| docs/db/dbml/hr.dbml 115–147 · ADR 0002/0003 | [HrGroupUserEntity 38–89](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupUserEntity.java#L38) Long 기간 대응. 사용자·그룹 유일 키 매핑 불일치. ADR의 과거 결정과 현행 차이는 명시됨 | 재가입과 대표 유일성을 04에서 검토 |
| docs/reference/graphql/domains.md 68 · 활성 SDL | 변경 필드와 상속 매핑 일치. 하위 목록 의미는 부분 일치 | F-03-006 회귀 검증 |
| 생성 절차 · Java 규칙 | [HrGroupUserJPAdapterRepository 376–395](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java) 수동 확장 확인. repository 등 주입명 부분 불일치 | 공통 [F-06-001](../now-cm/06-ai-reference.md) 참조. 기존 코드 직접 유지 |
| 서비스 선택 · 화면 | F-02-004 예시는 현재도 주석. HR 전용 WebUI 구현은 11개 밖 | 실제 조립을 기준으로 안내. 화면 N/A |

| 변경 시나리오 | 직접 영향 | 간접 영향 | 검증·복구 |
|---|---|---|---|
| 무기한 종료 표현 변경 | DBML end_time → Entity → [HrGroupUserJPAdapterRepository 126–176](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java#L126) 및 308–314행 → DTO·Input·SDL | add·edit·cleanupForOut 및 중복 쿼리의 null·기준값 해석, inter 소비자 | 구·신 값을 읽는 호환 기간, 인접·자기 제외·미래 예약 회귀. 변환 전 원본과 복원 절차 확인 |

**실행·전달**　git diff, rg, Graphify query·explain으로 범위를 확인했다. path에서 서비스→어댑터 방향 경로가 나오지 않아 인터페이스와 현재 코드를 대조했다. 보고서만 변경해 그래프 갱신을 생략했다. 빌드·테스트·생성은 승인 범위 밖이다. 04에 대표 변경 검증과 감사 이력, 05에 입력 조합과 실제 DB 검증, 06에 그룹별 상태 키 및 JOB 일괄 조회 후보를 전달한다.

<a id="hr07"></a>

## 2026-12-15 HR-07 재평가

2026-12-12 회차 · 03 · COMPLETED · local/task246. [변경 이력과 판정 범위](../../README.md#hr07)의 `037baeff7`에서 `9216693e7`까지 반영했다. 기존 점수는 과거 기록으로 보존한다.

[모듈 안내](../../../../../../../docs/modules/now-hr.md)와 [소속 규칙](../../../../../../../docs/reference/now-hr/membership.md)에서 구현과 회귀 테스트를 함께 찾을 수 있다.

| 발견 | 변경과 재검증 | 현재 판단 |
|---|---|---|
| F-03-005 | #240에서 가입 시각과 종료를 분리했다. #245의 HrGroupUserPeriodPolicy가 등록·부분 수정의 생략과 0을 구분한다. DefaultHrGroupUserServiceTest의 add_shouldNormalizeJoinTimeIndependentlyOfEndTime, add_shouldRejectNonIncreasingPeriod, edit_shouldValidateEndTimeAgainstStoredStart 통과 | OPEN → RESOLVED. 기존 null·0 종료는 조회 시 보정하며 운영 데이터 정비 여부는 별도다. |
| F-03-006 | #242에서 HrUserQueryGqlController가 부모·상태별로 나눈다. HrUserQueryGqlControllerTest의 separatesAliasesInBothOrders, batchesParentsAndCoalescesDuplicateAliases, reloadsInNextRequest 통과 | OPEN → RESOLVED. 사용자 메타·부서의 별칭 순서와 요청 격리를 확인했다. 실제 서버에서 전 필드 호환은 미확인이다. |
| F-02-004 | #245의 HrGroupService와 #246의 9개 인터페이스를 대조했다. HR은 타입 주입과 명시한 한정자를 쓰며 AM의 pickBean만 해당 선택 키를 소비하는 사례다. | HR 예시 해결. 공통 범위는 PARTIAL로 분리해 다른 계약의 설정 소비와 대체 빈 기동을 확인한다. |

공통 F-02-001·002·008은 [회차별 판정](../../README.md#hr07)에 남겼다. 공개 의존 관계, 조립용 webmvc와 활성 SDL의 범위는 바뀌지 않았다. 대표 자격과 이력은 [04](04-security-integrity.md#hr07)를 따른다.

<a id="hr250"></a>

## 2026-12-15 #249·#250 통합 후 재평가

2026-12-12 회차 · 03 · COMPLETED · [local/devel `bb50ce953`](../../README.md#hr250)

[Gradle 구성](../../../../../../../settings.gradle#L80)의 11개 경로는 같다. #246 이후 5개 모듈의 Java 23개가 변경됐다. 모듈명은 `:now-hr:now-hr-` 뒤의 이름이다. B는 코드 품질, F는 문서 일치, G는 유지보수, K는 변경 안전성이다. 이전 판정을 변경한 경우 현재 근거를 우선한다.

| 모듈 | 운영/테스트 Java | B | F | G | K | 현재 근거와 제한 |
|---|---|---|---|---|---|---|
| cmm | 7/1 | 3 | 3 | 3 | 2 | HrGroup 입력 변환은 상태·경로까지 전달한다. 소비자가 변경 가능 범위를 결정한다. |
| graphql-service | 5/0 | 3 | 3 | 3 | 3 | 타입 계약 유지. 공개 필드는 관리자 SDL로 판정한다. |
| graphql-service-default | 5/3 | 3 | 3 | 2 | 3 | 조회 보강과 페이지 보존 12건 범위. 그룹 수정은 위임한다. |
| graphql-service-default-controller | 10/4 | 3 | 3 | 3 | 2 | 사용자 하위 조회의 상태별 분리와 요청 격리 확인. 그룹 입력은 공통 edit 사용 |
| inter | 2/0 | 3 | 3 | 3 | 2 | 현재 소속과 캐시 무효화 대상의 차이를 구현과 대조했다. |
| inter-default | 2/2 | 3 | 3 | 3 | 3 | [그룹](../../../../../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java#L84)·[사용자](../../../../../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java#L74) 현재 정보 구성 시 DISABLED 메타 제외 |
| persistence | 5/0 | 3 | 3 | 3 | 2 | 두 메타 저장소의 직접 삭제 금지와 어댑터 동작 일치 |
| persistence-jpa | 16/0 | 3 | 3 | 3 | 2 | 두 어댑터의 삭제 거부와 실제 행 보존 확인. 운영 DDL 보류 |
| service | 6/0 | 3 | 3 | 3 | 2 | 메타 삭제 계약과 상태 전환, 기존 소속 종료 API 유지 |
| service-default | 20/27 | 2 | 2 | 3 | 2 | 기간과 프로필 처리 분리, 메타 보존과 입사 롤백 확인. 그룹 edit의 두 제약 누락 |
| webmvc | 0/0 | N/A | 3 | 3 | 3 | 조립 의존성 유지. 직접 구현 대상 없음 |

운영 78개와 테스트 37개다. [#249 검증](../../../../../../working/2026_12/task_m100_249_verify.md)은 삭제 전후 값, 입사 처리와 회사별 캐시의 계약을 확인했다. [#250 검증](../../../../../../working/2026_12/task_m100_250_verify.md)은 이름 변경 시 부모·경로·깊이·순서 및 자손 보존을 확인했다. [일반 수정](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85)에서 부모 생략을 처리하는 조건은 이 목적에 맞다.

F-03-005·006은 RESOLVED 유지다. 일반 수정에 상태나 부모·경로가 함께 입력되는 경우는 [F-04-023·024](04-security-integrity.md#hr250)로 관리한다. 03에 중복 발급하지 않는다.

<a id="hr252"></a>

## 2026-12-15 #251·#252 통합 및 JPA 변경 후 재평가

2026-12-12 회차 · 03 · COMPLETED · [local/devel `e44f2d4b8` · 평가 시점과 범위](../../README.md#hr252)

[이전 표](#hr250)와 비교해 [11개 Gradle 경로](../../../../../../../settings.gradle#L80)와 Java 파일 수는 운영 78개·테스트 37개로 같다. HR Java 9개와 [그룹 규칙](../../../../../../../docs/reference/now-hr/membership.md#L45)이 변경됐다. 변경 3개 모듈과 공통 트리 호출부를 상세 검토했다. 공개 필드와 메서드 시그니처는 유지됐다.

| 모듈 | B | F | G | K | 근거와 판정 변화 |
|---|---|---|---|---|---|
| service | 3 | 3 | 3 | 2 | [그룹 계약](../../../../../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java#L17)과 일반 수정의 상태·유형·위치 처리 일치 |
| service-default | 2 | 3 | 3 | 2 | F 2 → 3. [edit](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85)는 상태·유형을 확인하고 서버가 경로를 결정한다. [add](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L66)는 부모 유형을 비교하지 않아 변경 안전성 보완 필요 |
| persistence-jpa | 3 | 3 | 3 | 2 | 5개 어댑터의 수정 경로에서 등록자 재설정을 제거했다. [등록과 수정](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L89)의 처리자 출처와 생성기 일치는 별도 과제 |

cmm, graphql-service, graphql-service-default, graphql-service-default-controller, inter, inter-default, persistence, webmvc는 [이전 모듈별 점수와 제한](#hr250)을 유지한다. 업무 규칙 변경의 소비 경로로 그룹 입력과 GraphQL 위임을 재확인했다.

**변경 안전성**　관리자 [유형 선택·정렬 입력](../../../../../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/hr/hr.group.ui.info.js#L72)은 남아 있다. 일반 수정에서 유형 변경은 요청 전체를 거부하고 정렬 입력은 무시한다. 이름 변경 시 기본 순번 0이 기존 순서를 덮지 않는다. 화면에서 수정 가능 여부와 전용 정렬 안내를 확인할 필요가 있다.

**후속 검증**　F-03-005·006은 RESOLVED 유지다. 일반 수정은 [단위 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L153)와 [실제 이동·롤백](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L236)을 함께 참고한다. 신규 등록과 기존 혼합 계층은 [F-04-025](04-security-integrity.md#hr252), 생성 시 등록자 대입이 다시 생기는 문제는 [F-06-009](06-ai-reference.md#hr252)에서 추적한다. 두 항목 모두 03에 중복 발급하지 않았다.

<a id="hr253"></a>

## 2026-12-15 #253 병합 후 재평가

2026-12-12 회차 · 03 · COMPLETED · [local/devel `6c62b28ed` · 기준과 검토 범위](../../README.md#hr253)

**프로젝트 자체 품질은 양호하다.** [직전 평가](#hr252)에서 남았던 신규 등록의 검증 누락을 해소했다. 업무 데이터의 운영 안전성은 [04](04-security-integrity.md#hr253)에서 별도로 판단한다.

| 모듈 | B 코드 | F 문서 | G 유지보수 | K 변경 안전성 | 재평가 근거 |
|---|---|---|---|---|---|
| service-default | 3 | 3 | 3 | 3 | B·K 2 → 3. [등록](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L66), [일반 수정](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L124), [전용 이동](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L159)이 같은 유형 비교를 사용한다. [오류와 정상 등록 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L87)가 함께 있다. |
| service | 3 | 3 | 3 | 2 | 공개 계약 유지. [그룹 규칙](../../../../../../../docs/reference/now-hr/membership.md#L45)에는 이동 시 유형 제한이 명시돼 있다. 등록 시에도 같은 제한을 적용한다는 설명을 추가하면 호출자가 동작을 예측하기 쉽다. |
| persistence-jpa | 3 | 3 | 3 | 2 | [부모 잠금](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L209)은 저장된 부모를 반환하며 없으면 오류를 낸다. 실제 DB의 형제 순번 유일 제약은 미확인이다. |

[일괄 등록](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java#L61)도 단건 등록을 거친다. 부모 잠금의 반환값을 활용해 유형 확인을 위한 조회를 추가하지 않았다. 이후 [공통 등록 처리](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L201)는 그대로 부모를 읽고 경로·깊이·순번을 계산한다. 기존에 여러 유형이 섞인 자료를 수정하는 동작은 이번 변경에 없다.

cmm, graphql-service, graphql-service-default, graphql-service-default-controller, inter, inter-default, persistence, webmvc는 [모듈별 기준표](#hr250)를 유지한다. 11개 프로젝트의 Java 파일 수는 운영 78개, 테스트 37개로 같다. F-03-005·006은 RESOLVED 유지다. 추가 검증은 [F-04-025](04-security-integrity.md#hr253)와 [F-06-009](06-ai-reference.md#hr253)로 연결한다.
