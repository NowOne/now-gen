# now-hr · 06 AI 기준 적합성

> 최신 판정 · [#253 병합 후 재평가](#hr253) · 11개 모듈 모두 지정한 범위에서 조건부 적합하다. 공통 생성기의 등록자 제외는 반영됐고 생성 결과 검사가 남아 있다.

> 이전 판정 · [#251·#252 및 JPA 변경 후 재평가](#hr252) · 일반 수정의 구조 검증은 참고할 수 있다. 공통 생성기의 등록자 처리와 서로 다른 유형의 그룹 등록은 그대로 복제하지 않는다.

> 이전 판정 · [#249·#250 통합 후 재평가](#hr250) · 10개 모듈은 조건부 적합, 서비스 구현은 개선 후 재평가다. 선별해서 사용할 수 있는 사례가 늘었다. 아래 이전 평가는 당시 기준으로 보존한다.

> 2026-12-15 [HR-07 재평가](#hr07) · 11개 중 10개는 조건부 적합, 서비스 구현은 개선 후 재평가다. 아래 원문과 행 번호는 `39daa878e` 당시 기록이다.

AI 기준 코드로는 개선 후 재평가가 필요하다. 그룹 메타의 상태별 일괄 조회와 목록 보강은 참고할 수 있다. 대표 부서 수정, 사용자 하위 목록, 소속 검색과 생성 입력은 그대로 복제하지 않는다.

| 항목 | 내용 |
|---|---|
| 회차 · 단계 · 상태 | 2026-12-12 · 06 · COMPLETED |
| 평가 일시 · 대상 | 2026-12-14 11:46 KST · now-hr 하위 11개 Gradle 프로젝트 |
| 브랜치 · 기준 커밋 | `local/devel` · 회차 `e26e1cea5` → 이번 검토 `39daa878e22ac54d3a5777424ad319d43c66b44c` |
| 작업 트리 · 검토 수준 | HR 착수 시 clean · 앞 단계 HR 보고서와 회차 README만 변경 · 정적 전수 검색과 소속·사용자 흐름 상세 검토, 그 외 표본 |
| 선행 결과 | [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 06](../../shared/06-ai-reference.md) · [HR 03](03-project-quality.md) · [HR 04](04-security-integrity.md) · [HR 05](05-test-operation.md) |

모듈명은 `:now-hr:now-hr-` 뒤의 이름이다. 상위 `:now-hr`은 구조 전용으로 N/A다. 파일 링크는 검토 시점의 저장소 경로와 시작 행을 가리킨다.

## 1. 프로젝트별 기준

[모듈 안내](../../../../../../../docs/modules/now-hr.md)에서 업무 규칙·소스·테스트를 찾을 수 있다. 아래 J는 참고 가능한 구현의 완결성, O는 해당 실수를 검출할 수 있는 수준이다. 06 완료는 참고 범위를 분류했다는 의미이며 보류한 실행 검증은 [04](04-security-integrity.md)·[05](05-test-operation.md)에 남아 있다.

| 모듈 | J | O | AI 판정 | 권장 범위·제한 및 근거 |
|---|---|---|---|---|
| cmm | 2 | 2 | 조건부 적합 | [HrGroupUser 161–237](../../../../../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java#L161) Input 변환 구조. 기간·감사 출처와 생성 입력은 별도 대조 F-04-014·F-06-008 |
| graphql-service | 3 | 2 | 조건부 적합 | HrGroupUserGqlService 타입 경계. 상속 메서드의 SDL 호환을 추가 검증 F-02-008 |
| graphql-service-default | 3 | 3 | 조건부 적합 | 목록 보강과 메타데이터 유지. 변경 후 후처리 장애는 미확인 |
| graphql-service-default-controller | 2 | 2 | 개선 후 재평가 | 그룹 상태 키만 선별. 사용자 필터와 객체 권한 F-03-006·F-04-003 |
| inter | 3 | 2 | 조건부 적합 | [HrGroupInterService 1](../../../../../../../now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrGroupInterService.java#L1) 공개 계약 분리. 기간·무효 관계를 포함할지 먼저 명시 |
| inter-default | 2 | 2 | 조건부 적합 | 메타 일괄 조회. 회사별 캐시와 기간별 유효성 별도 검증 F-05-002 |
| persistence | 2 | 2 | 조건부 적합 | [HrGroupUserRepository 21–39](../../../../../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java#L21) 전용 쿼리 계약. 원자성·검색 필드 의미는 별도 F-04-013·F-05-016 |
| persistence-jpa | 2 | 1 | 개선 후 재평가 | 중복 JPQL의 비교식에 한정. 유일 키·연관 경로 DB 검증 필요 F-04-013·F-05-016 |
| service | 2 | 2 | 조건부 적합 | 종료와 정리 구분. 설정만으로 구현 교체를 가정하지 않는다 F-02-004 |
| service-default | 1 | 2 | 개선 후 재평가 | 기간 오류 단언만 선별. 등록 정규화·대표 수정·이력 전달 F-03-005·F-04-021·F-04-022 |
| webmvc | 3 | 2 | 조건부 적합 | 조립 전용 build.gradle 구조. 실제 서버 시작·Bean 등록은 별도 F-02-002 |

## 2. 참고할 코드와 제외 범위

| 분류·모듈 | 실제 구현·심볼 | 강점과 적용 조건 |
|---|---|---|
| 권장 · controller | [HrGroupQueryGqlController 77–127](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupQueryGqlController.java#L77) GroupMetaKey · [HrGroupQueryGqlControllerTest 103–206](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupQueryGqlControllerTest.java#L103) | 부모와 상태를 키로 사용하고 무필터를 분리한다. 같은 조건의 조회 병합과 결과 격리에만 적용한다 |
| 권장 · graphql-service-default | [DefaultHrGroupUserGqlService 66–99](../../../../../../../now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java#L66) processList·listWithPage · [DefaultHrGroupUserGqlServiceTest 39–90](../../../../../../../now-hr/now-hr-graphql-service-default/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlServiceTest.java#L39) | 빈 목록 생략, 코드맵 1회 조회, 원 DTO와 페이지 정보 보존. 읽기 경로에 한정 |
| 조건부 권장 · inter-default | [DefaultHrGroupInterService 59–93](../../../../../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java#L59) withMetaList · [DefaultHrGroupInterServiceTest 55–109](../../../../../../../now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java#L55) | 그룹 메타 일괄 조회 후 분류. 대량 IN·캐시 만료와 테넌트 키 검증 전제 |
| 조건부 권장 · service-default | [HrGroupUserPeriodOverlapTest 57–93](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java#L57) | 오류 ID·인수와 저장 차단 확인. 실제 DB 검증은 추가 |

| 제한·모듈 | 구현 | 대체·해제 조건 |
|---|---|---|
| 개선 후 사용 · service-default | [DefaultHrGroupUserService 87–117](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L87) 및 277–306 | F-03-005·F-04-021. 가입 시각과 종료 처리 분리, 최종 상태 검증 후 부적격 수정 시 무변경 단언 |
| 참고 제외 · controller | [HrUserQueryGqlController 103–146](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java#L103) | F-03-006 R3. GroupMetaKey 방식을 적용하고 사용자 별칭 회귀 통과 |
| 참고 제외 · service-default | [DefaultHrGroupUserServiceTest 272–289](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java#L272) | F-05-016 R2. 연관 검색 키를 실제 JPA로 검증한 뒤 표본 갱신 |
| 참고 제외 · service-default | [HrGroupUserEventListenerTest 29–35](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupUserEventListenerTest.java#L29) 직접 생성 | F-04-022. 등록 근거로 인용하지 않는다. [RegisteredEventListenerIsolationS0Test 64–87](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerIsolationS0Test.java#L64) 및 실제 커밋 후 기록으로 판정 |
| 개선 후 사용 · cmm·JPA 생성 예 | [HrGroupUserGenTest 16–35](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#hrgroupusergentest-e26e1cea5-l16) | F-06-008. DBML과 현재 구현을 우선 대조하고 아래 차이를 해소한다 |

## 3. 변경 시나리오와 생성 체계

| 시나리오·시작 문서 | 실제 참고 위치 → 변경 범위 | 자동 검증과 누락 위험 |
|---|---|---|
| 신규 HR 엔티티·업무 · GLOSSARY-MAP.md → docs/manual/source-generation-workflow.md §§3–4 | docs/db/dbml/hr.dbml 승인 → [AbstractHrGenTest 5–10](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstracthrgentest-e26e1cea5-l5) 하위 신규 입력 → 최초 생성 승인 절차 → cmm·persistence·JPA·service·default → 필요한 GraphQL 계층 및 관리 서버 graphqlall/hr·HrBeanConfig | 컴파일과 문서 계약 검사 일부. FK·인덱스·기본값, 입력 검증, 로그인·인가, 커밋 이후 이력·테스트 조립은 수동 대조 |
| 기존 종료 시각 규칙 · [03 변경 경로](03-project-quality.md) → membership.md §8 | [HrGroupUser 178–182](../../../../../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java#L178) · [HrGroupUserEntity 85–89](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupUserEntity.java#L85) · [HrGroupUserJPAdapterRepository 308–314](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java#L308) · [HrGroupUserJPARepository 44–53](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java#L44) · 서비스 정규화와 [hr.groupuser.graphqls 33–55](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.groupuser.graphqls#L33) 를 직접 유지 | 기간 단위 테스트 외에 null·기준값 호환, 부분 수정, 과거·예약·인접·동시성 DB 검증 필요. 기존 파일 재생성 금지 |
| JPA → REST · docs/architecture/persistence.md §원격 저장소 | HrGroupUserRepository 유지 → [HrGroupUserJPAdapterRepository 378–395](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java) 의 집계·대표 해제·기간 검사를 [AbstractRestRepository 5](../../../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractRestRepository.java#L5) 및 [AbstractRepositoryRestController 25](../../../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/controller/AbstractRepositoryRestController.java#L25) 기반 별도 구현으로 설계. 관리 서버 build.gradle 111–117행과 AM JPA build.gradle 40행의 HR JPA 의존 확인 | HR 대체 어댑터 미확인. 타입만 맞춰도 원격 해제와 저장의 원자성은 보장되지 않는다. 연산별 성공·오류·인증·테넌트·타임아웃·재시도·중복·복구와 소비자 컴파일을 대조한다. F-02-004 |

| 단계 | 근거 | 위험·통제 |
|---|---|---|
| 모델 → 입력 | [HrGroupUserGenTest 12–59](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#hrgroupusergentest-e26e1cea5-l12) 는 수동 FieldInfo와 EntityInfo 구성 | R2 · F-06-008. 지원되지 않는 제약은 목록화해 수동 반영 |
| 입력 → 템플릿 | [HrGroupUserGenTest 82–85](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#hrgroupusergentest-e26e1cea5-l82) → [AbstractMvcSourceGenerator 99–104](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractmvcsourcegenerator-e26e1cea5-l99) → now-cm/now-cm-gen/src/main/resources/template/service_default.txt 30·36·41행 | [F-06-001](../now-cm/06-ai-reference.md) R4 · 공통 repository 명칭이 Java 주입 규칙과 다름. 새 출력의 주입명 대조 |
| 최초 생성 → 직접 유지 | [AbstractSourceGenTest 9](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractsourcegentest-e26e1cea5-l9) 생성 태그와 now-cm-gen/build.gradle 36–60행. 현재 HR은 수동 확장됨 | F-02-009 R3. 태그 분리는 보완 수단이다. 실행 승인·출력 목록·기존 파일 보호·diff 검토 필요. 최초 생성 당시 산출물은 미복원 |

### F-06-008 · 소속 생성 입력의 필수 여부가 현재 모델과 다르다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | J·O · 개선 제안 |
| 원인 → 영향 | now-cm-gen의 HR 전용 입력 → 새 HR 엔티티 작성자. 현재 cmm·JPA는 직접 유지 |
| 심각도 · 확신도 · 확인 상태 | Low · 높음 · 정적 확인 |
| 복제 위험도 · 우선순위 | R2 · P2 |

[DBML 120–126행](../../../../../../../docs/db/dbml/hr.dbml#L120)에서 org_yn·sync_yn에는 NOT NULL이 없다. [HrGroupUserEntity 70–93](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupUserEntity.java#L70) 도 두 열에 nullable=true를 쓴다. 반면 [HrGroupUserGenTest 28–35](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#hrgroupusergentest-e26e1cea5-l28) 는 두 문자열의 nullable을 false로 넘긴다. [FieldInfo 48–60](../../../../../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/info/FieldInfo.java#L48) → [JPAEntityGenerator 58–63](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/mvc/JPAEntityGenerator.java#L58) 및 91–92·156–159행에 따라 같은 선언을 사용하면 필수 제약을 출력하는 경로다.

기존 엔티티 재생성은 금지돼 현재 저장 동작에 자동으로 전파되지 않는다. 이 예를 새 입력에 복사할 때 선택 필드가 필수가 될 수 있다. 신규 작성 시 DBML을 먼저 확인하고 기존 입력은 수동 유지 범위를 표시하거나 선언만 정렬한다. 출력 파일을 쓰지 않는 비교로 두 필드와 필수 키의 차이를 확인한다. 기존 파일에는 생성기를 실행하지 않는다.

## 4. 작업 통제와 인계

| 규칙 | 강제 수준·검출 범위 | 남은 검증 |
|---|---|---|
| 도메인 내부 참조·저장소 우회·중복 | Gradle 의존 가시성과 컴파일 일부, 수동 리뷰 | 이미 보이는 내부 타입·유사 구현은 검출 보장 없음 |
| 로그인·인가·테넌트·설정 약화 | 공통 인가·스키마 테스트 표본 | HR 객체와 역할·회사 조합 및 비동기 전파 확인 |
| DBML·SDL·REST | [문서 계약 검사](../../../../../../../scripts/docs_contracts.py#L147) 147–236행은 GraphQL 루트 매핑·표와 테이블·직접 열·길이를 대조 | nullable·유일 키·중첩 필터·JPA/REST 의미 차이는 미검출 가능 |
| 생성 덮어쓰기·의존성 승인 | Gradle 태그·대상 제한, 사용자 승인과 diff | 기존 파일 충돌·승인되지 않은 의존 변경은 별도 검토 |
| 테스트 삭제·약단언·예외 은폐·실패 무시 | JUnit 단언 및 개별 실패 경로. Spotless는 형식 검사 | F-05-003·F-05-016. 테스트 목록과 결과를 비교하고 실패 시 병합 차단 근거 확인 |
| 문서 누락·CI | scripts/check-docs.py 및 계약 검사, 수동 리뷰 | [공통 06](../../shared/06-ai-reference.md) F-06-005 PARTIAL. 외부 필수 병합 조건 미확인 |

**문맥과 문서 개선**　루트 AGENTS.md → GLOSSARY-MAP.md → docs/modules/now-hr.md → docs/reference/now-hr/membership.md 순으로 시작한다. HR 하위 별도 규칙은 발견하지 못했다. ADR 0002·0003의 과거 결정과 구현 차이는 현행 설명을 먼저 대조한다. 설계 변경은 DBML과 승인된 결정에 따른다. 모듈 안내에 상태별 그룹 표본과 F-03-006을, 소속 규칙에 F-04-022의 이력 범위를, 생성 절차에 F-06-008 비교 항목을 연결하면 중복 탐색을 줄일 수 있다.

**실행과 전달**　정적 소스·문서·테스트 대조만 했다. 생성·빌드·실행·결함 삽입은 하지 않았다. 인계 시 [회차 README](../../README.md), 현재 커밋과 diff, 03~05 발견의 변경 이유·미실행 검증·완료 기준을 함께 전달한다. 다른 모델의 독립 검토도 같은 파일과 심볼로 재개할 수 있다. 07에는 HR 11개 분류와 보류 범위만 전달하고 기존 종합은 갱신하지 않았다.

<a id="hr07"></a>

## 2026-12-15 HR-07 재평가

2026-12-12 회차 · 06 · COMPLETED · local/task246. [변경 이력과 판정 범위](../../README.md#hr07)의 `037baeff7`에서 `9216693e7`까지 반영했다. 기존 점수는 과거 기록으로 보존한다.

**now-hr 전체는 개선 후 재평가**로 유지한다. 아래 표의 각 범위에 한해 조건부로 참고할 수 있다. [모듈 안내](../../../../../../../docs/modules/now-hr.md)와 [실행 증거](05-test-operation.md#hr07)를 함께 사용한다. J는 해당 구현의 완결성, O는 오류를 검출할 통제 수준이다. 2점은 추가 검증이나 개선이 필요한 범위다.

| Gradle 하위 프로젝트 | J | O | 판정 | 참고할 코드와 근거 | 제외·추가 확인 |
|---|---|---|---|---|---|
| now-hr-cmm | 2 | 2 | 조건부 적합 | HrGroupUser 입력과 DTO 경계, F-06-008 선언 대조 | 감사 주체 판정과 전체 계약 테스트 |
| now-hr-graphql-service | 3 | 2 | 조건부 적합 | HrGroupUserGqlService 타입 계약, D 컴파일 | 상속 메서드의 공개 여부는 활성 SDL과 대조. F-02-008 |
| now-hr-graphql-service-default | 3 | 3 | 조건부 적합 | DefaultHrGroupUserGqlService 직무명·페이지 보강, 모듈 12건 통과 | 외부 조회 장애와 대량 처리 |
| now-hr-graphql-service-default-controller | 3 | 3 | 조건부 적합 | HrUserQueryGqlController 상태 키와 처리자 강제, 15건 통과. F-03-006 | 객체별 인가와 전체 HTTP 조립. F-04-003 |
| now-hr-inter | 3 | 2 | 조건부 적합 | HrGroupInterService 목록 계약과 소비 구현 구분 | 현재 인원과 캐시 삭제 후보의 조건을 혼용하지 않는다. |
| now-hr-inter-default | 3 | 2 | 조건부 적합 | DefaultHrGroupInterService 회사별 키와 목록 보강, 연동 14건 통과 | 실제 회사 전환과 캐시 장애. F-05-002 |
| now-hr-persistence | 3 | 2 | 조건부 적합 | HrGroupUserRepository의 업무별 조회·잠금 계약, H2 호출 확인 | 구현체별 트랜잭션·잠금 의미 재확인 |
| now-hr-persistence-jpa | 3 | 3 | 조건부 적합 | HrUserJPARepository 사용자 잠금, 소속 경로와 기간 JPQL, H2 경합·조회. F-05-016 | 운영 유일 키와 DB별 경합. F-04-013 |
| now-hr-service | 3 | 2 | 조건부 적합 | HrGroupUserService 종료와 정리 구분, 계약 컴파일·구현 대조 | 설정에 의한 일괄 교체 가정 제외. F-02-004 |
| now-hr-service-default | 2 | 2 | 개선 후 재평가 | HrGroupUserPeriodPolicy, HrUserTransitionPolicy, 소속 커밋 후 기록만 선별. A 230건 통과 | B 실패 14건의 그룹 리스너·메타 경로, 재시작 복구. F-04-016 |
| now-hr-webmvc | 3 | 2 | 조건부 적합 | build.gradle 조립 의존 관계와 관리자 소비 지점 | 서버 전체 기동과 대체 빈 확인. F-02-002 |

F-06-008은 OPEN → RESOLVED다. #246의 [생성 입력 대조](../../../../../../working/2026_12/task_m100_246_stage1.md)에서 orgYn·syncYn을 선택으로 정렬했다. DBML 22열, 입력 20개, 상속 포함 JPA 22열에서 비교 차이 0건이다. 삭제자·삭제 시각은 상속하고 item_status는 검증과 초기값을 구분한다. 연관 관계와 인덱스·DB별 제약은 수동 검토한다.

F-06-001은 공통 service_default.txt의 repository 이름이 남아 OPEN이다. F-02-009는 생성 작업의 격리와 출력 경로 검증이 남아 PARTIAL이다. 기존 엔티티를 재생성하지 않는다. F-06-005는 로컬 회귀 통과만으로 CI 필수 여부를 입증할 수 없어 PARTIAL이다. [07 전달 항목](../../README.md#hr07)은 보류 범위를 유지한다.

<a id="hr250"></a>

## 2026-12-15 #249·#250 통합 후 재평가

2026-12-12 회차 · 06 · COMPLETED · [local/devel `bb50ce953`](../../README.md#hr250)

[HR-07의 11개 모듈별 J·O 표](#hr07)를 기준으로 아래 항목을 갱신한다. 그룹 리스너와 메타의 기존 실패 14건은 해소됐다. [회귀 316건](05-test-operation.md#hr250)의 통과만으로 일반 그룹 수정까지 권장할 수는 없다.

| 모듈 | J | O | 판정 | 참고 가능 범위와 제한 |
|---|---|---|---|---|
| service-default | 2 | 3 | 개선 후 재평가 | 기간 정책, 메타 비활성화와 입사 롤백, 이름만 수정하는 사례는 조건부 권장. [F-04-023·024](04-security-integrity.md#hr250) 때문에 그룹 edit 전체는 개선 후 사용 |
| inter-default | 3 | 3 | 조건부 적합 | 현재 정보에 DISABLED 메타를 섞지 않는 사례. 이력 조회까지 같은 필터로 바꾸지 않는다. |
| persistence | 3 | 2 | 조건부 적합 | 메타 직접 삭제를 금지하는 계약. 구현체의 동작 확인 필요 |
| persistence-jpa | 3 | 3 | 조건부 적합 | DTO·OID 삭제 거부와 서비스 H2 검사. 운영 DB 제약은 F-04-013 |
| service | 3 | 2 | 조건부 적합 | 논리 삭제와 전용 명령 계약. 임의 입력의 유효성은 구현에서 확인 |
| graphql-service-default-controller | 3 | 3 | 조건부 적합 | 상태별 조회와 사용자·소속 처리자 적용은 참고 가능. 그룹 일반 수정에 전체 입력을 전달하는 방식은 참고 제외 |

나머지 cmm, graphql-service, graphql-service-default, inter, webmvc는 HR-07 표의 J·O와 조건부 적합 판정을 유지한다. cmm의 단일 테스트는 전체 필드 계약을 보장하지 않는다. 두 구현 모듈의 O 상향 근거는 #249·#250의 변경 전후 테스트 대조와 독립 검증 기록이다. CI 필수 검사 여부는 F-06-005에서 별도로 추적한다.

**적용 순서**　[소속 규칙](../../../../../../../docs/reference/now-hr/membership.md)에서 업무 조건을 확인하고 [#249](../../../../../../working/2026_12/task_m100_249_verify.md)와 [#250](../../../../../../working/2026_12/task_m100_250_verify.md)의 검증 단위만 참고한다. 상태 변경·이동은 일반 수정에서도 동일한 제약을 확인한 후 재평가한다. F-06-008은 RESOLVED, 공통 F-06-001은 OPEN, F-02-009·F-06-005는 PARTIAL을 유지한다.

<a id="hr252"></a>

## 2026-12-15 #251·#252 통합 및 JPA 변경 후 재평가

2026-12-12 회차 · 06 · COMPLETED · [local/devel `e44f2d4b8` · 평가 시점과 범위](../../README.md#hr252)

[기존 모듈별 평가](#hr250)의 10개 조건부 적합, service-default 개선 후 재평가를 유지한다. 제한 사유가 달라졌다.

| 모듈 | J / O | 권장 범위와 제한 |
|---|---|---|
| service-default | 2 / 3 | [일반 수정](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85)의 저장값 대조, [트리 구조 계산](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L110)과 [커밋·롤백 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L236)를 함께 참고한다. 신규 등록과 VG 비활성화의 결합은 [F-04-025](04-security-integrity.md#hr252) 해결 전까지 제외한다. |
| persistence-jpa | 3 / 3 | 기존 행의 등록자를 보존하는 [수정 방식](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L188)은 조건부 적합이다. 생성 결과와 운영 유일 키는 별도 검증한다. |
| graphql-service-default-controller | 3 / 3 | [소속의 서버 처리자 지정](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java#L42)은 참고한다. 그룹 입력을 그대로 처리자에 쓰는 방식은 F-04-014에 따라 제외한다. |

cmm, graphql-service, graphql-service-default, inter, inter-default, persistence, service, webmvc는 이전 J·O와 조건부 적합 판정을 유지한다. [일반 수정 규칙](../../../../../../../docs/reference/now-hr/membership.md#L50)을 시작점으로 입력 변환 → 저장된 그룹·부모 확인 → 같은 트랜잭션의 하위 갱신 → [회귀 검사](05-test-operation.md#hr252)를 따라간다.

### F-06-009 · JPA 어댑터 생성 시 수정 코드에 등록자 대입이 다시 포함된다

| 영역·유형 | 원인 → 영향 | 심각도·확신도 | 확인 상태 | 복제·우선순위·판정 |
|---|---|---|---|---|
| J·O · 상속 위험 | now-cm-gen → now-hr-persistence-jpa | Medium · 높음 | 정적 확인 | R4 · P1 · OPEN |

**기대와 실제**　현재 HR 어댑터 5개는 등록 때만 등록자를 넣고 수정할 때는 유지한다. 반면 [HrGroup 생성 입력](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#hrgroupgentest-e26e1cea5-l56)은 `insertUser`를 키가 아닌 문자열로 정의한다. HrGroupMeta·HrGroupUser·HrUser·HrUserMeta 입력도 같다. [MVC 생성기 등록](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractmvcsourcegenerator-e26e1cea5-l83)과 [필드 처리](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/mvc/JPAdapterRepositoryGenerator.java#L128)를 따라가면 수정 대상에서 키와 insertTime은 빠지지만 insertUser는 일반 문자열 대입으로 들어간다. [일반](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/jpa_adapter_repository.txt#L140)·[트리](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/tree_jpa_adapter_repository.txt#L156) 양쪽이 같은 수정 코드를 사용한다.

**발생 조건과 영향**　생성 결과를 채택하고 DTO에 등록자 값이 들어오면 기존 행의 등록자가 바뀔 수 있다. 현재 수동 수정본에는 해당 대입이 없고 생성 작업에는 별도 승인이 필요하다. 이번 평가에서 생성기를 실행하거나 기존 소스가 덮어써졌다고 판단하지 않았다. F-04-014는 현행 처리자 출처, F-02-009는 실행 격리, F-06-001은 주입 이름을 다루므로 발생 원인이 다르다.

**최소 개선과 완료 검증**　생성기의 수정 필드 선별에서 등록자를 제외한다. 파일을 쓰지 않는 문자열 단위 검사로 일반·트리 양쪽에서 등록 매핑에는 등록자가 있고 수정 매핑에는 없으며 수정자 대입은 유지되는지 확인한다. 이후 HR 5개 어댑터에서 수정 전후의 등록자를 재조회해 대조한다. 생성 결과를 신규 코드로 복제하기 전에 이 검사를 우선한다. F-06-008은 RESOLVED, 공통 F-06-005는 PARTIAL을 유지한다.

<a id="hr253"></a>

## 2026-12-15 #253 병합 후 재평가

2026-12-12 회차 · 06 · COMPLETED · [local/devel `6c62b28ed` · 기준과 검토 범위](../../README.md#hr253)

**AI 기준 코드 적합성은 개선 후 재평가에서 조건부 적합으로 변경한다.** service-default에서 등록과 이동의 유형 검사가 일치하고, 두 방향의 잘못된 등록을 검출하는 테스트가 추가됐다. 기존 계층의 안전성이나 운영 DB 제약까지 입증한 사례로 인용하지 않는다.

| 모듈 | J / O | 참고할 구현과 적용 조건 |
|---|---|---|
| service-default | 3 / 3 | J 2 → 3. [add](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L66)에서 잠근 부모를 사용하고 [같은 유형 검사](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L165)를 공유한다. [등록 테스트](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L129)의 오류와 무변경 단언을 함께 사용한다. 기존 유형 혼합 자료는 [04](04-security-integrity.md#hr253) 참조 |
| persistence-jpa | 3 / 3 | [실제 부모 잠금](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#hrgroupjparepository-l60)과 [부모 부재 처리](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L209)를 한 쌍으로 참고한다. 다른 구현의 잠금 반환 계약과 운영 DDL을 확인한다. |
| graphql-service-default-controller | 3 / 3 | [소속 처리자 지정](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java#L42)은 참고한다. 그룹 등록·수정의 감사 필드 전달은 제외한다. |

cmm, graphql-service, graphql-service-default, inter, inter-default, persistence, service, webmvc의 J·O와 참고 제한은 [직전 평가](#hr252) 및 [이전 모듈표](#hr250)를 유지한다. 운영 적용과 코드 참고 범위는 별도로 판단한다.

### F-06-009 · OPEN → PARTIAL

**생성기의 수정 필드 제외 규칙은 반영됐다.** `3ab165e72`의 [JPAdapterRepositoryGenerator](../../../../../../../now-misc/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/mvc/JPAdapterRepositoryGenerator.java#L128)는 등록 매핑을 구성한 뒤 수정 매핑에서 insertTime과 insertUser를 제외한다. updateTime은 현재 시각으로 설정하며 updateUser 대입은 유지한다.

- [일반 템플릿](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/jpa_adapter_repository.txt#L119)과 [트리 템플릿](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/tree_jpa_adapter_repository.txt#L135)에서 등록과 수정 자리를 대조했다. 두 템플릿에 등록자 대입을 별도로 고정한 코드는 없다.
- HrGroup, HrGroupMeta, HrGroupUser, HrUser, HrUserMeta의 생성 입력 5개와 현재 어댑터 5개를 전수 검색했다. 각 어댑터의 등록 변환에는 setInsertUser가 한 번 있고 updateToEntity에는 없으며 setUpdateUser는 남아 있다.
- [직전 완료 기준](#hr252) 중 일반·트리 생성 결과를 파일 쓰기 없이 비교하는 검사와 5개 어댑터 모두의 저장 후 재조회 근거는 부족하다. [HR 344건](05-test-operation.md#hr253)은 생성기 테스트를 포함하지 않는다. GenTest·소스 생성은 실행하지 않았다.

신규 생성 결과를 채택하기 전 등록자·수정자 매핑을 구분하는 검사를 추가한다. 기존 어댑터를 재생성할 필요는 없다. 공통 F-06-001과 F-02-007은 OPEN, F-06-005는 PARTIAL, HR F-06-008은 RESOLVED 유지다.
