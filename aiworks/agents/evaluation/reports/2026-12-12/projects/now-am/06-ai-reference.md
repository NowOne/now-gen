# now-am · 06 AI 기준 코드 적합성

<a id="am-review2"></a>

## 2026-12-15 두 번째 평가 · COMPLETED

**8개 모듈은 조건부 적합, 3개는 개선 후 재평가다. 리소스 생성 예제는 트리형 선택을 바로잡기 전까지 참고에서 제외한다.**

2026-12-12 회차 · 06 · now-am 11개 모듈 · 2026-12-15 17시 33분~17시 42분 KST · devel @ `1603995d83e5cbd9ee8a683b0defe3094e053468`. 사용자 요청으로 처음부터 재검토했다. 회차 원본은 `e26e1cea5`이며 최초 AM 평가 이후 코드 변경은 없다. 시작 시 회차 README 수정본과 미추적 AM 보고서 4개를 보존했다. [01](../../01-project-discovery.md)·[02](../../02-architecture-foundation.md)·[공통 06](../../shared/06-ai-reference.md)의 선행 근거를 재사용했다. 별도 표시가 없는 모듈별 점수와 한계는 아래 최초 평가와 같다.

### 재판정 근거

[03 필드와 계약](03-project-quality.md#am-review2) · [04 변경 경로](04-security-integrity.md#am-review2) · [05 검출 범위](05-test-operation.md#am-review2)를 대조했다. 최초 평가의 모듈별 J·O와 판정은 유지한다. 공통 생성기의 AM 입력과 특정 테스트의 참고 범위를 좁힌다.

| 모듈 | 재사용할 수 있는 범위 | 제한 |
|---|---|---|
| cmm·graphql-service·service·persistence | 타입과 요청·저장소의 계약을 찾는 출발점 | 부모 생략·상태 변경·파생 코드 처리 규칙은 계약만으로 결정하지 않는다. |
| graphql-service-default-controller·inter·inter-default·webmvc | 루트와 하위 필드 구분, [DefaultAmAccessCheckerTest.java:61](../../../../../../../now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java#L61) 의 거절 시 업무 미호출 단언, 조립 위치 | 모의 요청으로 실제 인가나 커밋 이후의 메뉴 갱신을 단정하지 않는다. |
| graphql-service-default·service-default·persistence-jpa | 일반 조회 위임과 어댑터 분리 구조만 국소 참고 | 퍼미션 코드, 직접 부여 기간과 조건, 트리 일반 수정, 해시 재저장, 리스너의 단언은 회귀 검증 전 복제하지 않는다. |

### [F-06-010] 리소스 생성 예제의 일반형 선택이 현재 트리형 계약과 다르다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | J·O · 공통 생성기에 전달하는 AM 입력의 불일치 |
| 원인 → 영향 | now-cm-gen의 AmResourceGenTest → AM을 본뜬 신규 트리 DTO·엔티티·어댑터·서비스 |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 선택 분기 정적 확인, 생성 파일과 최초 생성 이력 미확인 |
| 복제 위험 · 우선순위 | R3 · P1 · OPEN |

- **기대**　[am.dbml:225](../../../../../../../docs/db/dbml/am.dbml#L225) 의 트리 필드와 현재 [AmResource.java:97](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmResource.java#L97) · 141행, [AmResourceEntity.java:32](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmResourceEntity.java#L32) · [AmResourceJPAdapterRepository.java:34](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java#L34) · [DefaultAmResourceService.java:31](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L31) 는 트리용 상위 타입을 사용한다.
- **입력**　[AmResourceGenTest.java:21](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#amresourcegentest-e26e1cea5-l21) 및 37~39행에 parentOid·fullPath·sortOrder·nodeDepth가 있지만 [AmResourceGenTest.java:47](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#amresourcegentest-e26e1cea5-l47) 은 인자 세 개로 EntityInfo를 만든다. [EntityInfo.java:31](../../../../../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/info/EntityInfo.java#L31) 에서 NORMAL_TYPE을 지정하므로 78행의 isTree는 거짓이다. [HrGroupGenTest.java:61](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#hrgroupgentest-e26e1cea5-l61) 의 TREE_TYPE 명시는 비교할 수 있는 사례다.
- **전파**　[AbstractMvcSourceGenerator.java:83](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractmvcsourcegenerator-e26e1cea5-l83) · 103행은 기본 템플릿 이름을 넘긴다. [AbstractDtoGenerator.java:27](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/abst/AbstractDtoGenerator.java#L27) · 57행과 [JPAEntityGenerator.java:36](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/mvc/JPAEntityGenerator.java#L36) · 131행에서 트리 전용 필드 처리와 템플릿 선택이 갈린다. [JPAdapterRepositoryGenerator.java:37](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/mvc/JPAdapterRepositoryGenerator.java#L37) 과 [AbstractServiceDefaultGenerator.java:36](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/abst/AbstractServiceDefaultGenerator.java#L36) 에서도 일반형이면 tree_ 접두어를 붙이지 않는다. 필드명을 복사해도 트리용 상속과 전용 변경 메서드가 자동 선택되지 않는다.
- **영향과 반대 근거**　예제를 새 업무의 출발점으로 삼으면 여러 계층에서 트리 동작을 빠뜨릴 수 있다. 현행 AM은 이미 트리형이다. 이 입력이 운영 결함을 일으켰다고 판단할 근거는 없다. 수정 시 등록자 필드 제외를 다룬 F-06-009와 구분한다.
- **최소 개선과 완료 기준**　AM 예제에 트리형을 명시하고, 파일을 쓰지 않는 검사에서 일반형 대조군과 함께 타입·선택된 템플릿·상속·필드 중복 여부를 확인한다. 기존 AM 소스는 수동 유지한다. 입력을 고친 뒤에도 일반 수정과 전용 변경의 검증이 필요하다.

### 변경 시나리오별 추가 판단

| 변경 | 복제 전에 확인할 사항 |
|---|---|
| 신규 트리 추가 | F-06-010을 먼저 확인한다. [tree_service_default.txt:72](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/tree_service_default.txt#L72) 는 일반 수정에서 processEdit을 호출하고 부모가 달라져야 하위 경로를 바꾼다. 110·129행의 이동·상태 전용 경로와 함께 F-04-024·029 회귀를 검증한다. |
| 기존 AM 수정 | F-03-009·F-04-030~032의 생략값, 동일 입력 반복, 순번·메뉴 갱신을 저장 후 대조한다. F-05-018의 두 리스너 테스트는 기대 동작과 호출이 일치할 때까지 참고에서 제외한다. |
| 저장소 교체 | [permission-requirements.md:210](../../../../../../../docs/specs/now-am/permission-requirements.md#L210) 및 제거 커밋 `66e981a3b` 확인. [AmBeanConfig.java:31](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/AmBeanConfig.java#L31) 의 역할 대상 저장소 선택과 39행 이후 주석 처리된 REST 설정을 구분한다. AM 전체 대체 구현이 작동하는 예시로 사용할 수 없다. |

**07 전달**　도메인 전체는 개선 후 재평가다. F-06-010은 AM 생성 입력의 문제로 한정한다. 미리보기 결과, 트리 부분 수정·상태 전파, 리스너 테스트가 함께 검증돼야 신규 트리의 참고 범위를 넓힐 수 있다.

**실행 범위**　Graphify 조회 후 현행 설정·코드·관련 테스트를 정적으로 대조했다. 빌드·테스트·생성·DB 접속은 하지 않았다. 보고서만 변경해 그래프 갱신을 생략했다.

---

## 최초 평가 기록

도메인 전체는 개선 후 재평가다. 8개 모듈은 조건부 적합하며 GraphQL 서비스 구현·업무 구현·JPA 구현 3개는 개선 후 재평가한다.

| 항목 | 내용 |
|---|---|
| 평가 회차 · 단계 · 대상 | 2026-12-12 · 06 · now-am 하위 11개 Gradle 프로젝트 |
| 평가 일시 · 상태 | 2026-12-15 17시 31분 KST · COMPLETED |
| 기준 브랜치 · 커밋 | devel @ 1603995d83e5cbd9ee8a683b0defe3094e053468 · 회차 원본 local/devel @ e26e1cea5 유지 |
| 작업 트리 · 범위 | 연속 평가 착수 시 clean. 회차 README와 AM 결과만 작성. 현행 소스 정적 평가, 실행·생성 승인 없음 |
| 검토 수준 · 선행 결과 | 모듈·관련 선언 전수 검색, 아래 경로 상세 또는 표본 검토. [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 06](../../shared/06-ai-reference.md) · [03 구성·기준 차이](03-project-quality.md) |

## 판정과 최소 문맥

[03](03-project-quality.md)의 모듈 표와 기간 변경, [04](04-security-integrity.md)의 실제 검사기·저장·이벤트, [05](05-test-operation.md)의 단언 범위를 재사용했다. 역할 조회의 계층 분리와 거절 시 업무를 호출하지 않는 테스트는 좋은 표본이다. 권한 변경의 저장부터 캐시·이력까지 한 흐름으로 검증된 무조건 권장 사례는 선정하지 않았다.

기본 진입 문서는 루트 AGENTS.md → GLOSSARY-MAP.md → docs/specs/now-am/GLOSSARY.md → docs/modules/now-am.md 네 개다. now-am/README.md는 모듈 위치를 빠르게 찾는 대안이다. 데이터 변경은 DBML과 소스 생성 절차·JPA 가이드, 요청 변경은 docs/flows/authorization.md와 서버 SDL·설정, Java 검토는 프로젝트 Java 규칙을 추가한다. 제안 상태의 설계서와 현행 역문서화 표가 다르면 DBML을 모델 기준으로 삼고 실행 계약은 SDL·구현·테스트에서 확인한다. 요구 변경은 별도로 합의한다.

| 모듈 | J | O | 판정 | 참고 범위 · 제한과 근거 |
|---|---|---|---|---|
| cmm | 2 | 2 | 조건부 적합 | [AmPermSubject.java:136](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmPermSubject.java#L136) 입력 변환 구조만 참고. 감사자·파생값은 신뢰 경계 확인 F-04-014·027 |
| graphql-service | 3 | 2 | 조건부 적합 | [AmRoleGqlService.java:20](../../../../../../../now-am/now-am-graphql-service/src/main/java/com/nowone/am/graphql/service/AmRoleGqlService.java#L20) 타입 결합. 실제 SDL 대조 필요 F-02-008 |
| graphql-service-default | 2 | 1 | 개선 후 재평가 | 단순 조회 위임만 참고. 조건 변경 전체를 같은 기준으로 검증 F-04-027·028 |
| graphql-service-default-controller | 3 | 2 | 조건부 적합 | [AmRoleQueryGqlController.java:22](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmRoleQueryGqlController.java#L22) 루트와 하위 필드 연결. 실제 검사기와 함께 확인 F-04-002 |
| inter | 2 | 2 | 조건부 적합 | [AmModelInterService.java:10](../../../../../../../now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java#L10) 외부 호출 경계. 빈 입력·갱신 보장 문서화 F-04-005 |
| inter-default | 2 | 2 | 조건부 적합 | 일반 접근 분기와 단위 테스트. 역할 상수·계산 대역은 복제 제한 F-04-002·F-05-017 |
| persistence | 3 | 2 | 조건부 적합 | [AmRoleRepository.java:37](../../../../../../../now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmRoleRepository.java#L37) 전용 조회 계약. 주석만으로 교체 가능성을 판단하지 않는다 F-02-004 |
| persistence-jpa | 1 | 1 | 개선 후 재평가 | 어댑터 경계만 참고. 기간·등록자·조건 변경 검증 필요 F-04-014·026·027 |
| service | 2 | 2 | 조건부 적합 | [AmRoleService.java:39](../../../../../../../now-am/now-am-service/src/main/java/com/nowone/am/service/AmRoleService.java#L39) 업무별 조회 계약. 변경 시 생략값과 오류 규칙 보강 F-03-008 |
| service-default | 1 | 1 | 개선 후 재평가 | 정렬·중복 제거만 국소 참고. 기간·집계·발행 책임 정비 F-03-008·F-04-027·028 |
| webmvc | 3 | 2 | 조건부 적합 | build.gradle 28~31행 조립만 참고. 서버 빈 선택 검증 필요 F-02-002 |

J는 구현 참고 가능 범위, O는 강제 수단에 대한 점수다. 계약·표본에 타입 또는 단위 검사가 있어도 통합 검증이 필요하면 O 2, 핵심 저장·이벤트 오류를 현행 대역이 놓치면 O 1로 판단했다.

## 참고할 구현과 사용 제한

| 분류 | 구현·심볼 | 사용 조건 또는 대체 기준 | 해제 검증 |
|---|---|---|---|
| 권장 | [DefaultAmAccessCheckerTest.java:61](../../../../../../../now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java#L61) 미등록 거절, [AmAuthorizationWiringTest.java:56](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java#L56) 익명 요청 | 거절 결과와 후속 미호출을 함께 검사하는 단언 방식 | 실제 정책은 서버에서 별도 확인 |
| 조건부 권장 | [DefaultAmPermHashService.java:96](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashService.java#L96) save | 정렬·중복 제거와 기존 결과 재사용만 참고 | 동시 저장·충돌·빈 입력은 별도 검증 |
| 조건부 권장 | [AmRoleSubjectEventListenerTest.java:84](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmRoleSubjectEventListenerTest.java#L84) 그룹 조회 실패 | 대체 동작의 세 캐시 호출 검증에 한정 | 커밋·이력 장애·실제 캐시 회귀 |
| 개선 후 사용 | [AmPermSubjectJPAdapterRepository.java:109](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectJPAdapterRepository.java#L109) convertToEntity | 기간 대입은 [AmRoleSubjectJPAdapterRepository.java:66](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java#L66)과 비교, 등록자 대입은 복사 제외 | F-04-026 저장 후 계산 및 F-04-014 등록자 보존 |
| 개선 후 사용 | [DefaultAmPermSubjectCondGqlService.java:42](../../../../../../../now-am/now-am-graphql-service-default/src/main/java/com/nowone/am/graphql/service/impl/DefaultAmPermSubjectCondGqlService.java#L42)와 [DefaultAmPermSubjectService.java:105](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java#L105) | 부모 집계와 업무 이벤트의 단일 책임을 먼저 결정 | F-04-027·028 이동·동시 변경·롤백과 발행 횟수 |
| 참고 제외 | [GqlAmAccessChecker.java:52](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java#L52) 고정 역할, [DefaultAmModelInterServicePermCalculationTest.java:190](../../../../../../../now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServicePermCalculationTest.java#L190) 대역 | 전자는 현행 관리자 정책 전용, 후자는 위임 검사용. 신규 기능은 정책표와 격리 DB 계산 결과를 기준으로 한다 | 세부 인가 정책 승인과 F-05-017 실저장 회귀 |

## 변경 시나리오

| 시나리오 · 시작 문서 | 실제 참고 경로와 변경 대상 | 필요한 검증 · 누락 위험 |
|---|---|---|
| 신규 부여 관계 추가 · [source-generation-workflow.md:37](../../../../../../../docs/manual/source-generation-workflow.md#L37), [am.dbml:167](../../../../../../../docs/db/dbml/am.dbml#L167) | [AmPermSubjectGenTest.java:16](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#ampermsubjectgentest-e26e1cea5-l16)을 구조 표본으로 cmm → persistence/JPA → service/default → graphql-service·구현·controller와 서버 graphqlall/am, 필요 시 inter와 [AmBeanConfig.java:76](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/AmBeanConfig.java#L76) 연결 | DBML 유일 키·인덱스·FK와 기본값 수동 대조. 승인된 최초 생성만 허용. 입력 검증·인가·이벤트 등록과 커밋/롤백, [AmAuthorizationWiringTest.java:65](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java#L65) 등 실제 빈 검사 필요 |
| 기존 부여 기간 변경 · [source-generation-workflow.md:46](../../../../../../../docs/manual/source-generation-workflow.md#L46) 및 03·04 | [am.permsubject.graphqls:23](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.permsubject.graphqls#L23) → [AmPermSubject.java:163](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmPermSubject.java#L163) → [DefaultAmPermSubjectService.java:58](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java#L58) → [AmPermSubjectJPAdapterRepository.java:109](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectJPAdapterRepository.java#L109) → [db.query.common.xml:426](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml#L426) → [DefaultAmModelInterService.java:86](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java#L86) | 모델 변경 시 DBML 선행. 양방향 변환·기존 NULL 자료·시간 경계·갱신과 복구를 함께 검증한다. [DefaultAmPermSubjectServiceTest.java:44](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmPermSubjectServiceTest.java#L44) 만으로는 부족하다 |
| JPA를 REST로 교체 · docs/manual/architecture.md 47행, docs/architecture/persistence.md | [AmRoleSubjectRepository.java:20](../../../../../../../now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmRoleSubjectRepository.java#L20) 계약과 [AmRoleSubjectJPAdapterRepository.java:137](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java#L137)의 수정 의미를 유지하는 별도 어댑터가 필요하다. [AmBeanConfig.java:31](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/AmBeanConfig.java#L31)은 역할 대상에 한해 이름을 선택하고 39~50행 REST 빈은 주석이다. [AbstractRoutingConfigSupport.java:7](../../../../../../../now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractRoutingConfigSupport.java#L7)은 미등록 이름을 거절한다 | 두 구현의 조회·없는 ID·부분 수정·오류·인증·회사 전달·타임아웃·재시도 중복과 이벤트 시점을 같은 계약으로 시험한다. 원격 커밋 후 로컬 실패 및 복귀도 검사한다. [AmPermSubjectRepository.java:18](../../../../../../../now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmPermSubjectRepository.java#L18)의 예시만으로 다른 저장소 교체를 가정하지 않는다. F-02-004 |

## 생성 체계와 복제 위험

| 단계 | 확인한 구현 | 위험과 개선 |
|---|---|---|
| 입력 | [AmRoleSubjectGenTest.java:25](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#amrolesubjectgentest-e26e1cea5-l25) 및 [AmPermSubjectGenTest.java:28](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#ampermsubjectgentest-e26e1cea5-l28)에 두 시간 필드가 있다. [AbstractAmGenTest.java:8](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractamgentest-e26e1cea5-l8)이 AM을 선택한다 | F-04-026 R2. 입력이 있어도 유지 중인 변환에 빠질 수 있다. 생성기 자체의 기간 결함으로 일반화하지 않는다 |
| 템플릿 | [AbstractMvcSourceGenerator.java:79](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractmvcsourcegenerator-e26e1cea5-l79) → [JPAdapterRepositoryGenerator.java:138](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/mvc/JPAdapterRepositoryGenerator.java#L138) → [jpa_adapter_repository.txt:140](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/jpa_adapter_repository.txt#L140) 및 [tree_jpa_adapter_repository.txt:156](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/tree_jpa_adapter_repository.txt#L156) | [F-06-009](../now-hr/06-ai-reference.md#hr253) R4 PARTIAL. 생성기는 수정 시 등록자를 제외한다. 현행 AM 10개 수정부의 대입은 별도 문제다. 파일 쓰기 없는 출력 대조와 저장 후 재조회가 필요하다 |
| 주입 | now-cm/now-cm-gen/src/main/resources/template/service_default.txt 30·36·41행과 [DefaultAmRoleSubjectService.java:36](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java#L36)의 repository | [F-06-001](../now-cm/06-ai-reference.md) R4 OPEN. 타입 기반 주입 이름을 템플릿과 일치시키고 렌더링 결과를 검사한다 |
| 최초 생성·수동 유지 | [source-generation-workflow.md:39](../../../../../../../docs/manual/source-generation-workflow.md#L39) 및 46행, now-cm-gen/build.gradle 36~47행 | F-02-009 R3 PARTIAL. 태그와 별도 승인 적용. 최초 출력 이력 미확인. 기존 구현은 직접 수정하고 재생성으로 덮어쓰지 않는다 |

## 규칙 강제와 문서 정비

| 위험 | 현재 강제 수단·검출 범위 | 개선 및 확인 조건 |
|---|---|---|
| 내부 구현 직접 참조·저장소 우회·공통 중복 | Gradle 가시성과 컴파일로 미노출 타입은 검출 가능. HR JPA가 클래스패스에 있다. 중복 로직·허용 범위는 수동 검토 | 의존 선언과 실제 import 경계 검사 |
| 인가·테넌트 누락, 보안 설정 약화·예외 은폐 | 05의 거절·미호출, 실패 대체 단언은 일부 검출. 실제 회사·객체는 HOLD | 요청·직접 호출·비동기 문맥 검증 |
| DBML·Entity·SDL 불일치와 JPA/REST 차이 | Java 타입 검사로 대입 누락이나 SQL·외부 계약 의미를 확인하기 어렵다 | F-05-017 및 두 구현 공통 회귀 |
| 생성 덮어쓰기·승인 없는 의존성·문서 미갱신 | 생성 태그 제외 및 사용자 승인, Git 차이와 수동 검토 | 경로·생성 출력·빌드 선언·문서 대조를 후보 SHA에 연결 |
| 테스트 삭제·약한 단언·검증 실패 무시 | Spotless는 형식 중심, [gradle.md:69](../../../../../../../docs/manual/gradle.md#L69)의 XML 검토는 수동이다. [F-06-005](../now-cm/06-ai-reference.md) R3 PARTIAL | 대상 수와 건너뜀·실패를 확인한다. CI 병합 차단 여부는 미확인 |

| 기존 문서 | 최소 개선안 · 효과 |
|---|---|
| docs/specs/now-am/permission-requirements.md | F-03-007·008 매핑별 실제 필드와 생략·무기한 의미를 표시해 부분 수정 오해를 줄인다 |
| docs/modules/now-am.md | F-02-004·F-04-028 저장소 선택 가능 범위와 리스너 등록 위치를 함께 연결한다 |
| docs/reference/now-am/authority-test-data.md 및 security-cache-test-data.md | F-05-003·017의 대역·실 DB·캐시 적중 검증 범위를 구분한다 |

**실행·인계**　생성 입력·템플릿·서버 조립·관련 단언을 원문 대조했다. 빌드·생성·결함 주입·배포·독립 실행 검증은 하지 않았다. 보고서만 변경해 그래프 갱신을 생략했다. 06 신규 ID는 없다. 모델이나 도구가 바뀌어도 회차 README의 기준 SHA와 변경 파일, 03~05의 P1 및 미실행 목록을 먼저 대조한다. 업무 결정과 코드 반영, 실제 검증을 분리해 전달한다. 07에는 세 구현 모듈의 참고 제한을 유지하고 기간 왕복·집계·커밋 회귀가 확보된 뒤 재판정하도록 전달한다.
