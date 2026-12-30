# now-hr · 04 보안·무결성

> 최신 판정 · [#253 병합 후 재평가](#hr253) · #253이 서로 다른 유형의 신규 등록을 차단한다. 기존 계층이 섞여 있는지와 해당 자료의 비활성화 결과는 미확인이다.

> 이전 판정 · [#251·#252 및 JPA 변경 후 재평가](#hr252) · F-04-023·024는 해결됐다. 그룹 신규 등록 시 부모와 자식의 유형이 일치하는지 검사하지 않는다.

> 이전 판정 · [#249·#250 통합 후 재평가](#hr250) · 그룹 일반 수정에서 상태 전환과 트리 검증이 빠지는 두 경로를 확인했다. 아래 이전 평가는 당시 기준으로 보존한다.

> 2026-12-15 [HR-07 재평가](#hr07) · 대표 수정과 소속 이력은 확인했다. 운영 DB·인가·공통 감사는 보류한다. 아래 원문과 행 번호는 `39daa878e` 당시 기록이다.

대표 부서 수정에 등록과 같은 자격 검증이 적용되지 않는다. 소속 이력 리스너는 의도적으로 미등록 상태다. 실제 관리자 요청의 객체별 권한, 운영 DDL, 이력 대체 경로는 보류한다.

| 항목 | 내용 |
|---|---|
| 회차 · 단계 · 상태 | 2026-12-12 · 04 · PARTIAL |
| 평가 일시 · 대상 | 2026-12-14 11:42 KST · now-hr 하위 11개 Gradle 프로젝트 |
| 브랜치 · 기준 커밋 | `local/devel` · 회차 `e26e1cea5` → 이번 검토 `39daa878e22ac54d3a5777424ad319d43c66b44c` |
| 작업 트리 · 검토 수준 | HR 착수 시 clean · 앞 단계 HR 보고서와 회차 README만 변경 · 정적 전수 검색과 소속·사용자 흐름 상세 검토, 그 외 표본 |
| 선행 결과 | [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 04](../../shared/04-security-integrity.md) · [HR 03](03-project-quality.md) |

모듈명은 `:now-hr:now-hr-` 뒤의 이름이다. 상위 `:now-hr`은 구조 전용으로 N/A다. 파일 링크는 검토 시점의 저장소 경로와 시작 행을 가리킨다.

## 1. 보안 경계와 확인 범위

| 경계 | 진입점 → 보호 방식 | 정적 판단과 남은 검증 |
|---|---|---|
| 인증·인가 | 관리 서버 [SecurityConfig 134–143](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java#L134) → [GqlSchemaMappingAspect 54–80](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java#L54) 로그인과 경로 검사 → [GqlAmAccessChecker 41–54](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java#L41) 관리자 역할 확인 → [AbstractBaseMutationGqlController 67–84](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java#L67) → HR 서비스 | [AmAuthorizationWiringTest 56–100](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java#L56) 에 익명·일반·관리자 구분이 있다. 실제 HR 상속 매핑·원문 조회·개별 객체 접근은 HOLD. 공통 F-04-003을 HR 침해로 단정하지 않는다 |
| 입력·감사 | [HrGroupUserMutationGqlController 21–38](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java#L21) → [HrGroupUser 207–232](../../../../../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java#L207) → 서비스 검증 → 저장 | 공통 processInput은 회사 값을 덮어쓴다. 처리자 필드의 서버 귀속은 별도 검증 필요. [HrUserMetaMutationGqlController 32–48](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserMetaMutationGqlController.java#L32) 의 보완을 전체에 일반화하지 않는다 |
| 업무 변경 | [DefaultHrGroupUserService 252–307](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L252) 트랜잭션 → [HrGroupUserJPAdapterRepository 355–365](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java#L355) → 변경 감지 | 기존 대표 해제와 저장을 같은 범위에서 처리. 수정 자격 F-04-021, 동시성 F-04-013 |
| 이력·장애 | 커밋 이후 비동기 리스너 → ShareEventHistoryInterService. [DefaultHrGroupUserGqlService 108–126](../../../../../../../now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java#L108) 은 저장 호출 후 JOB 조회 | 리스너 실패로 원 업무를 되돌릴 수 없다. 외부 트랜잭션이 없으면 후처리 오류와 저장 성공이 공존할 수 있다. 재요청·중복 방지 미확인. HR REST 저장 구현은 발견되지 않음 |
| 공급망·네트워크 | 공통 [02](../../02-architecture-foundation.md) F-02-007 및 [공통 04](../../shared/04-security-integrity.md) 재사용 | 실제 해석 목록·배포 프로필·CI 비밀 주입·공식 권고 대조는 HOLD. 별도 파일·웹 서버·인증 발급은 HR 책임 밖 |

**확인 구분**　업무 규칙 적용 차이는 정적으로 확인했다. 인증 우회나 운영 데이터 손실을 확인한 근거는 없다. 실행 경계는 HOLD이며 역할별 회귀 및 이력 복구 검사는 방어 강화 제안이다.

| 프로젝트 | C | H | 근거·발견 |
|---|---|---|---|
| cmm | HOLD | 2 | 입력과 DTO에 상태·처리자 전달. 출처 보장은 상위 책임 F-04-014 |
| graphql-service | N/A | N/A | 타입 계약만 정의. 인가·저장은 구현과 소비자에서 평가 |
| graphql-service-default | HOLD | 2 | 원문 조회 위임, 변경 후 코드명 보강 실패와 재시도 미검증 |
| graphql-service-default-controller | HOLD | 2 | 상속 매핑·객체 권한 미실행, F-03-006 상태 혼용 및 F-04-014 |
| inter | N/A | 2 | 목록 계약상 기간과 행 상태의 구분 필요 |
| inter-default | HOLD | 2 | 회사별 그룹 목록 키 확인. 사용자 캐시·현재 소속 기간 판단은 아래 참조 |
| persistence | N/A | 2 | 중복 검사와 쓰기 계약 분리. 원자성은 구현 필요 F-04-013 |
| persistence-jpa | HOLD | 2 | JPQL 인수 바인딩·일괄 갱신, 실제 스키마와 제약 확인 필요 F-04-013 |
| service | N/A | 2 | 소속 종료·OUT 정리 계약 분리, 호출자 트랜잭션 보장 미확인 |
| service-default | HOLD | 1 | 등록 검증과 수정 차이 F-04-021, 감사 범위 F-04-014·F-04-016·F-04-022 |
| webmvc | N/A | N/A | 의존성 조립 전용. 실행 서버 경계는 별도 HOLD |

## 2. 신규 발견

| 항목 | F-04-021 · 대표 수정 자격 검사 누락 | F-04-022 · 필수 이력과 등록 범위 차이 |
|---|---|---|
| 영역 · 유형 | H · 자체 결함 | H·F · 검증 공백 |
| 원인 → 영향 | service-default → 소속 저장·조회 소비자 | 관리 서버 조립·HR 업무 규칙 → 소속 이력 소비자 |
| 심각도 · 확신도 | High · 높음 | Medium(잠재) · 중간 |
| 확인 상태 | 정적 확인 | 추가 검증 필요. 미등록 자체는 정적 확인 |
| 복제 · 우선순위 | R2 · P1 | R2 · P2 |

### F-04-021 · 대표로 변경하는 경로가 검증기를 호출하지 않는다

- **기대**　[ADR 0002](../../../../../../../docs/adr/0002-now-hr-representative-department-policy.md)와 [소속 규칙 §§3·6](../../../../../../../docs/reference/now-hr/membership.md)에 따라 대표는 활성 DEPT이고 SYSTEM 사용자는 대표를 가질 수 없다.
- **실제**　[HrBeanConfig 97–101](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/HrBeanConfig.java#L97) 이 조립하는 [HrGroupUserValidator 31–75](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java#L31) 는 사용자와 그룹을 검사한다. add는 이를 호출한다. edit 278–280행은 orgYn이 N일 때만 호출해 검증기의 Y 분기에 진입하지 않는다. Y로 수정하면 기간 정규화와 이전 대표 조회 이후 필요시 기존 대표를 해제하고 [AbstractCmService 78–80](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java#L78) 에 위임한다. [HrGroupUserJPAdapterRepository 278–294](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java#L278) 는 전달된 그룹·사용자·대표 표시를 반영한다.
- **영향과 반대 근거**　수정 권한이 있는 호출에서도 일반 관계를 대표로 변경할 때 비활성 부서나 가상그룹 등이 대표가 될 수 있다. 이전 대표 해제와 트랜잭션은 자격을 확인하지 않는다. 별도 DB 검증과 실제 저장 결과는 미확인이다. 이 분기를 다른 상태 전환에 복사하면 등록과 수정의 규칙이 갈라진다.
- **최소 개선과 완료 기준**　부분 수정은 기존 행과 입력을 합친 최종 상태로 자격을 검사한 뒤 이전 대표를 해제한다. SYSTEM·비활성·VG의 대표 지정은 오류, 기존 대표 유지, 갱신·이벤트 0건이어야 한다. 정상 변경은 활성 대표 1개와 변경 이벤트 1건을 확인한다.

### F-04-022 · 발행과 이력 저장의 보장 범위가 다르다

- **기대와 실제**　소속 규칙 §§3·8.3은 대표 변경 이력과 미래 예약 무효화 기록을 요구한다. [DefaultHrGroupUserService 176–197](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L176) 및 238–250, 370–376행에서 발행하고 [HrGroupUserEventListener 22–86](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java#L22) 에 처리 코드가 있다. [HrBeanConfig 40–70](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/HrBeanConfig.java#L40) 의 리스너 4개에는 이 클래스가 없다. [RegisteredEventListenerIsolationS0Test 64–87](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerIsolationS0Test.java#L64) 는 정확한 등록 목록을 고정한다.
- **반대 근거와 영향**　[기존 소비자 조사 145–158행](../../../../../../working/2026_12/task_m100_176_consumer_audit.md#L145)에 #182의 의도적 미등록 결정이 있다. 이 팩터리에서는 해당 리스너로 이력이 남지 않는다. 다른 감사 수단까지 없다고 단정할 수 없다. 직접 생성 테스트만 복제하면 같은 보장 범위를 오해한다.
- **최소 개선과 완료 기준**　결정을 유지하면서 업무 문서에 기록 주체와 예외를 명시한다. 대체 저장 경로에서 커밋 시 각 이벤트 한 건, 롤백 시 0건을 확인한다. 대체 경로가 없다면 등록 정책 변경 여부를 별도 검토한다. F-04-016은 등록된 리스너의 실패 복구 문제다.

## 3. 기존 발견 재검증

[2026-12-02 공통 04](../../../2026-12-02/shared/04-security-integrity.md)의 ID를 재사용했다. 현재 커밋의 HR 범위에 한정한다.

| ID · 상태 | 현재 근거와 영향 | 최소 개선·완료 조건 |
|---|---|---|
| F-04-013 OPEN | hr.dbml 69·71·142·207–208의 유일 키와 [HrGroupEntity 31–34](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupEntity.java#L31) · [HrGroupUserEntity 38](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupUserEntity.java#L38) · [HrUserEntity 35](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrUserEntity.java#L35) 선언 차이가 남는다. [HrGroupUserJPARepository 30–53](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java#L30) 의 갱신·중복 조회만으로 서로 다른 두 부서에 대한 동시 최초 대표 등록을 직렬화하지 못한다 | 운영 제약은 미확인. 동일 조합 다기간 허용과 사용자별 대표 유일성을 먼저 구분하고 실제 DDL·동시 커밋·롤백 대조. 기존 엔티티 재생성 금지 |
| F-04-014 OPEN | [DefaultHrUserService 212–229](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java#L212) → [HrUserJPAdapterRepository 504–507](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java) → [AbstractJPAAdapter 610–615](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java#L610) → [AbstractJPAGenericAdapter 83–88](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAGenericAdapter.java#L83) 삭제 위임과 이벤트 발행 유지. 소속 무효화 경로와 다르다 | 삭제 허용·보존 정책에 맞춰 참조가 있는 삭제와 감사 주체를 검증. 고아 행 발생 단정 보류 |
| F-04-016 PARTIAL | [HrGroupEventListener 45–49](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java#L45) 및 73–122행에서 ctxOrSystem과 요청 순번 사용, [AsyncConfig 14–32](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/AsyncConfig.java#L14) 는 컨텍스트 전파. 이전 미바인딩 우려 완화 | 커밋 후 저장 실패의 탐지·재처리·중복 방지를 확인해야 한다. 과거 장애 가설을 그대로 적용하지 않는다 |

## 4. 격리와 실패 시나리오

| 경계 | 격리·실패·정리 | 판단 |
|---|---|---|
| 요청 → 저장소 | 공통 04의 회사 선택·요청 스코프 → [AbstractBaseMutationGqlController 40–65](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java#L40) 의 회사 누락 거절 → [JpaConfig 25–50](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/JpaConfig.java#L25) → [SchemaCurrentTenantIdentifierResolver 34–46](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolver.java#L34) 의 스키마 ID 부재 시 기본값 | 단일 스키마 기본. 확장 시 회사 소속과 매핑 실패는 F-02-005·F-05-002 HOLD. F-02-006 DTO 전달을 행 필터로 해석하지 않음 |
| JDBC → 풀 | [SchemaMultiTenantConnectionProvider 44–86](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java#L44) 에서 전환 실패 시 반납·예외, 종료 시 기본값 복원과 close | 공통 H2 왕복은 과거 근거. HR 서버·운영 풀은 미실행 |
| 캐시·비동기 | [DefaultHrGroupInterService 131–146](../../../../../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java#L131) 회사별 목록 키, [DefaultHrUserInfoInterService 56–73](../../../../../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java#L56) 사용자 OID 키. 요청 종료 시 스코프 해제와 캐시 만료는 별도 | 전역 OID 전제, 비동기 실패·회사 전환 후 값 분리 확인 필요 |

| 우선순위 | 실패 시나리오 | 기대 결과 |
|---|---|---|
| P1 | 익명·권한 없는 역할·다른 회사의 HR 변경, 원문 조회 | 거절, 저장·원문 반환 없음. F-04-003 |
| P1 | 대표 변경 도중 실패·동시 등록 | 기존 대표 복원 또는 유일한 대표로 수렴. F-04-013·F-04-021 |
| P2 | 커밋 후 이력 저장 장애 또는 JOB 조회 실패 | 저장 상태 구별, 중복 없는 재처리와 경보. F-04-016·F-04-022 |

**실행·전달**　rg와 행별 대조로 확인했다. 요청 전송·빌드·테스트·DB 접근·생성은 하지 않았다. 대표 수정 분기의 신규 복제는 보류하고 등록 검증은 수정과 함께 검증한 뒤 사용한다. 05에 실제 빈·롤백·입력 회귀를, 06에 미등록 리스너의 참고 제한을 전달한다.

<a id="hr07"></a>

## 2026-12-15 HR-07 재평가

2026-12-12 회차 · 04 · PARTIAL · local/task246. [변경 이력과 판정 범위](../../README.md#hr07)의 `037baeff7`에서 `9216693e7`까지 반영했다. 기존 점수는 과거 기록으로 보존한다.

[대표·기간·상태](../../../../../../../docs/reference/now-hr/membership.md)와 [이력 처리](../../../../../../../docs/reference/event-history.md)의 실행 근거를 대조했다.

| 발견 | 구현 및 실행 근거 | 변경 판정과 잔여 위험 |
|---|---|---|
| F-04-013 | #241 소속 OID와 기간 인덱스, HrUserJPARepository의 쓰기 잠금, HrGroupUserSchemaIntegrationTest와 HrGroupUserConcurrencyIntegrationTest에서 인접 재가입·대표 경합·실패 복원 확인 | OPEN → PARTIAL. [DB별 제약](../../../../../../../docs/reference/now-hr/membership-migration.md) 적용과 실제 그룹·사용자 유일 키 및 직접 쓰기는 미검증이다. |
| F-04-014 | #243 사용자 서비스와 JPA 어댑터가 물리 삭제를 거부한다. HrUserLifecycleIntegrationTest에서 삭제 거부와 OUT 정리를, 사용자·소속 Mutation 컨트롤러 검사에서 서버 처리자 적용을 확인했다. #247은 동일 연락처 재요청의 부수 효과를 제한한다. | OPEN → PARTIAL. 그룹 등 HR 전체 생성 행의 insert_user와 공통 감사 자동화를 보장할 증거가 없다. |
| F-04-016 | #244 소속 이력은 발행 시 값을 복사하고 같은 키로 최대 3회 저장을 시도한다. 관리자 격리 검사로 응답 유실과 저장 실패를 확인했다. | PARTIAL 유지. 기존 그룹·사용자·메타 리스너에 같은 복구 보장이 없고 소속도 재시작 복구는 없다. |
| F-04-021 | #240·241 수정 시 행을 다시 읽고 합친 값을 검사한다. rejectIneligibleRepresentativeOnAddAndEdit에서 SYSTEM·비활성·VG의 해제·추가·갱신·발행 0건, concurrentRepresentatives에서 최종 대표와 변경 발행 각 1건 확인 | OPEN → RESOLVED. 서비스 경로 기준이다. 운영 제약은 F-04-013에서 추적한다. |
| F-04-022 | #244에서 미등록 결정을 변경했다. HrBeanConfig에 등록한 HrGroupUserEventListener와 HrGroupUserHistoryRecorder를 통해 대표 변경과 미래 예약 무효화를 저장한다. RegisteredEventListenerHrMembershipTest가 두 종류의 커밋 후 저장과 롤백 시 0건을 확인한다. | RECHECK → RESOLVED. 최초 지정·같은 부서 내 교체·퇴사와 시작이 같은 예약은 해당 이력에서 제외한다. 저장 장애는 F-04-016으로 분리한다. |

처리자 식별만으로 객체별 접근 권한과 회사 경계를 판정하지 않는다. F-02-005·006, F-04-003, F-05-002는 [회차별 판정](../../README.md#hr07)대로 유지한다. [05](05-test-operation.md#hr07)에서 선별 검사와 비교 회귀를 구분했다.

<a id="hr250"></a>

## 2026-12-15 #249·#250 통합 후 재평가

2026-12-12 회차 · 04 · PARTIAL · [local/devel `bb50ce953`](../../README.md#hr250)

[소속 규칙 §2.2·2.3](../../../../../../../docs/reference/now-hr/membership.md#L45)에 따라 상태 변경과 부모 변경을 따로 평가했다. 두 건 모두 서비스와 저장 경로를 정적으로 확인했다. 운영 중 훼손 사례나 HTTP 인가 실패를 관찰한 것은 아니다.

### 공통 호출 경로

- 관리자 [HrGroupInput](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.group.graphqls#L30)은 parentOid·fullPath·sortOrder·itemStatus를 받으며 [수정과 전용 명령](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.group.graphqls#L70)을 구분한다. nodeDepth는 이 SDL에 없다.
- [HrGroupMutationGqlController](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupMutationGqlController.java#L35)의 상속 메서드 [processInput과 edit](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java#L60)는 회사를 채우고 [Input.toDTO](../../../../../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroup.java#L198)로 변환한다. [DefaultHrGroupGqlService](../../../../../../../now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupGqlService.java#L24)와 [공통 위임](../../../../../../../now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java#L45)을 거친다.
- [DefaultHrGroupService.edit](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85) → [HrGroupValidator.validate](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java#L29)는 수정 시 그룹 유형의 열거값만 검사한다. [super.edit](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java#L79) → [HrGroupJPAdapterRepository.edit](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L192)가 기존 엔티티에 입력을 반영한다.

| 항목 | F-04-023 · 일반 수정의 상태 전환 | F-04-024 · 일반 수정의 트리 변경 |
|---|---|---|
| 관련 평가 영역·유형 | H·자체 결함 | H·자체 결함 |
| 원인 프로젝트 | now-hr-service-default | now-hr-service-default |
| 영향 프로젝트 | now-hr-persistence-jpa, 관리자 그룹 수정, 소속 조회 | now-hr-persistence-jpa, 관리자 그룹 수정, 조직도 및 하위 부서 검사 |
| 심각도·확신도 | High·높음 | High·높음 |
| 확인 상태·진행 | 정적 확인·OPEN | 정적 확인·OPEN |
| AI 복제 위험도·우선순위 | R2·P1 | R2·P1 |

### F-04-023 · 대표 부서의 상태 변경 제약이 일반 수정에는 적용되지 않는다

- **기대 동작**　대표 부서의 비활성화·삭제를 금지한다. 자손에 대표 부서가 있어도 상위 부서 비활성화를 거부한다.
- **실제 동작과 영향**　일반 수정으로 itemStatus를 바꾸면 [updateToEntity](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L172)가 그 값을 쓴다. 대표 소속이 남은 상태에서 대상 부서만 비활성화되거나 하위 부서와 상태가 달라질 수 있다. 대표 소속 자체의 변경을 다룬 F-04-021과 원인이 다르다.
- **보완 장치와 복제 위험**　[remove·changeUseYn](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L99)은 저장된 상태와 [대표 사용 여부](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java#L77)를 검사한다. 일반 edit에는 그 검사가 없다. 전체 DTO를 그대로 갱신하는 예시를 복제하면 다른 상태 전환에도 같은 공백이 생긴다.
- **최소 개선과 완료 검증**　저장값과 다른 상태가 입력되면 일반 수정에서 거부하고 전용 명령을 사용하도록 한다. 기존 호출자가 상태 변경을 필요로 하면 동일한 검증·하위 처리 규칙을 공유한다. 대표 사용 중인 부서와 그 상위를 대상으로 단위·H2 검사에서 거부, 재조회 시 기존 상태 유지, 저장·발행 0회를 확인한다. 같은 상태를 포함한 이름 수정과 허용된 전용 전환도 유지한다.

### F-04-024 · 일반 수정으로 부모와 경로의 일관성을 깨뜨릴 수 있다

- **기대 동작**　부모를 변경할 때 자기 자신·자손·다른 유형의 부모를 배제한다. 경로와 깊이는 실제 계층에서 계산한다.
- **실제 동작과 영향**　[processEdit](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L236)는 부모가 바뀌면 부모를 읽어 경로를 계산하지만 전용 이동의 검사를 호출하지 않는다. 기존 A→B→C에서 B의 부모로 C를 지정해도 이 단계에서 순환을 거부하지 않는다. 부모가 같거나 생략되면 전달된 fullPath가 [엔티티에 반영](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L136)되며 부모가 같아 하위 갱신도 생략된다. 경로 기반 하위 부서 조회와 [대표 사용 검사](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java#L109)의 범위가 달라질 수 있다.
- **보완 장치와 복제 위험**　[validateTreeMove](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L153)는 [전용 이동](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L345)에서 호출하고 [placeUnderParent](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L126)가 유형을 검사한다. [거부 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L454)도 전용 이동에 해당한다. #250은 이름만 바꿀 때의 경로 보존을 확인했다. 부분 수정 예시를 트리 전체의 검증 사례로 복제하면 이 두 조건을 놓친다.
- **최소 개선과 완료 검증**　일반 수정의 정상 이동은 유지하고 변경 전 저장값과 새 부모에 전용 이동과 같은 검사를 적용한다. 경로·깊이는 서버가 결정한다. 일반 edit에서 자기·자손·다른 유형 부모를 거부하고 쓰기·하위 갱신·발행 0회를 확인한다. 부모 생략·동일 부모와 오래된 경로가 함께 들어와도 B·C의 구조가 보존되는지, 적법한 이동은 하위 경로가 한 번 갱신되는지 H2로 확인한다.

### 기존 판정과 모듈별 영향

1절의 C·H 표와 [HR-07 재평가](#hr07)를 기준으로 한다. service-default의 H는 최초 1에서 2로 조정한다. 대표 수정과 커밋 후 이력, 메타 보존은 확인했으나 위 두 경로가 남았다. inter-default와 persistence-jpa는 H 2를 유지한다. 나머지 8개 모듈의 기존 C·H 판정과 실제 인가에 대한 HOLD도 유지한다.

- F-04-014 PARTIAL. [사용자](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java#L92)·[그룹](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java#L94) 메타를 DISABLED로 변경하며 [사용자 어댑터](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserMetaJPAdapterRepository.java#L206)·[그룹 어댑터](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupMetaJPAdapterRepository.java#L212)의 직접 삭제를 거부한다. [#249 검증](../../../../../../working/2026_12/task_m100_249_verify.md)으로 행 보존과 롤백을 확인했다. 일반 그룹 수정에서 [등록자·수정자 입력](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L176)을 수용하는 범위는 남는다.
- F-04-013·016 PARTIAL, F-04-021·022 RESOLVED 유지. 운영 DB 제약과 이력 저장 최종 실패 후 재시작 복구는 이번 범위에 포함되지 않았다. F-02-005·006, F-04-003, F-05-002는 실제 회사 전환과 객체별 거부 검사가 필요하다.

<a id="hr252"></a>

## 2026-12-15 #251·#252 통합 및 JPA 변경 후 재평가

2026-12-12 회차 · 04 · PARTIAL · [local/devel `e44f2d4b8` · 평가 시점과 범위](../../README.md#hr252)

### 일반 수정 재검증

| 발견 | 이전 → 현재 | 변경 근거와 완료 조건 |
|---|---|---|
| F-04-023 | OPEN → RESOLVED | [상태 비교](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L91)는 저장값과 다른 상태를 거부한다. [단위 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L273)와 [H2](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L108)에서 대표 부서·상위 부서 보호, 같은 상태의 이름 수정, 이름과 비활성화 동시 요청의 전체 거부를 확인했다. |
| F-04-024 | OPEN → RESOLVED | [prepareTreeEdit](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L110)가 부모 생략·동일 부모면 저장된 구조를 유지하고 이동 시 [공통 검사](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L153)와 유형 검사를 적용한다. [단위 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L153)에서 잘못된 부모의 저장·하위 변경·발행 차단, [H2](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L175)에서 유형 변경 거부·오래된 입력 무시·같은 깊이 이동과 롤백을 확인했다. |

두 판정은 [#251](../../../../../../../aiworks/working/2026_12/task_m100_251_verify.md)과 [#252](../../../../../../../aiworks/working/2026_12/task_m100_252_verify.md)의 독립 실행 및 [XML 대조](05-test-operation.md#hr252)에 근거한다. 이후 HR 변경은 JPA 수정 시 등록자 대입 제거와 공백에 한정된다. 해당 대입과 상태·계층 필드를 구분해 대조했다. 이번 HEAD의 실행 결과는 없다.

<a id="f-04-025"></a>

### F-04-025 · 그룹 신규 등록 시 부모·자식 유형 일치 검증 누락

| 영역·유형 | 원인 → 영향 | 심각도·확신도 | 확인 상태 | 복제·우선순위·판정 |
|---|---|---|---|---|
| H · 자체 결함 | now-hr-service-default → 그룹·대표 소속 및 관리자 화면 | High · 높음 | 정적 확인, DB 재현 전 | R2 · P1 · OPEN |

일반 수정과 전용 이동은 부모를 바꿀 때 부모와 자식의 유형이 다르면 요청을 거부한다. 신규 등록에서는 부모가 존재하는지와 자식의 유형이 유효한지만 확인한다. 따라서 가상그룹(VG) 아래 부서(DEPT) 또는 부서 아래 가상그룹이 등록될 수 있다.

**등록 경로**　[관리자 입력](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.group.graphqls#L30)은 부모와 유형을 함께 받는다. [add](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L66)는 부모 범위를 잠그고 [자식 유형의 열거값](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java#L29)을 검사한다. [processAdd](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L201)는 부모 존재와 경로·순서를 처리하나 유형을 비교하지 않는다. [저장 매핑](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L73)은 두 값을 모두 사용한다.

**조건부 영향**　[그룹 유형 규칙](../../../../../../../docs/reference/now-hr/membership.md#L33)에 따라 가상그룹은 대표 부서가 될 수 없다. 아래 상황은 가상그룹 아래에 등록된 부서가 사용자의 대표 부서로 지정된 경우에 해당한다.

1. 활성 VG 아래 활성 DEPT가 만들어지면 [대표 부서 검사](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java#L49)는 그 부서 자체의 유형과 상태를 확인한다. 상위 VG는 검사 대상에 없다.
2. [상위 VG 비활성화](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L169) 때 [자신](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java#L77)과 [하위 대표 검사](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java#L109)는 모두 시작점이 DEPT일 때만 수행된다. 반면 [공통 상태 변경](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L400)과 [공통 SQL](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml#L40)·[H2 SQL](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.h2.xml#L6)은 유형 구분 없이 자손까지 변경한다. 대표 소속이 남은 채 부서가 비활성화될 수 있다.

**보완 장치와 한계**　[VG 단위 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java#L195)는 일반 VG에 소속이 있어도 비활성화하는 정상 동작을 보장한다. 하위 DEPT가 있는 경우는 검사하지 않는다. 운영 DB의 별도 제약, 실제 혼합 데이터 유무와 관리자 요청의 실행 결과는 미확인이다. 기존 F-04-024는 일반 수정만 대상으로 하므로 분리했다.

**최소 개선과 완료 기준**　등록 시 저장된 부모와 자식의 유형을 비교한다. 기존 혼합 자료도 조사하고, 정리 전에는 VG 아래 부서가 있을 때 일괄 비활성화로 대표 부서가 변경되지 않도록 보호한다. 혼합 등록은 저장·발행 0회, 기존 VG 아래 대표 부서가 있는 H2 사례는 재조회 시 양쪽 상태 및 소속 보존과 발행 0회, 정상 부서 등록과 순수 VG 비활성화는 성공해야 한다. 등록 시 열거값 검사만 복제하면 같은 문제가 반복된다.

### 감사와 운영 제약

- **F-04-014 PARTIAL**　HR 5개 어댑터의 `edit → updateToEntity`에서 등록자 덮어쓰기가 제거됐다. 다만 [그룹 입력](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.group.graphqls#L47)의 등록자·수정자는 [회사 설정](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java#L60) 후 [DTO](../../../../../../../now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroup.java#L217)로 전달된다. [등록](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L89)과 [수정자 대입](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L176)에 요청값이 사용될 수 있다. [소속 처리자 고정](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java#L42)을 참고해 로그인 주체와 다른 입력 및 생략 시 실제 저장값을 확인한다. 메타 입력 SDL에는 이 두 필드가 없다.
- **F-04-013 PARTIAL**　[DBML](../../../../../../../docs/db/dbml/hr.dbml#L69)의 부모·순번 유일 키가 [엔티티](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupEntity.java#L31)에 없다. 이동 대상에 같은 순번의 자식이 있으면 실제 제약에 따라 저장 거부 또는 중복이 가능하다. 빈 부모로의 성공과 구분해 실제 DDL 및 충돌 시 롤백을 확인한다.
- F-04-016 PARTIAL, F-04-021·022 RESOLVED 유지. [기존 경계 평가](#hr250)의 11개 모듈 C·H 점수를 유지한다. service-default H 2는 등록과 일괄 변경의 불일치, persistence-jpa H 2는 실제 제약 미확인이 근거다. 실제 인가와 회사 전환은 HOLD다.

<a id="hr253"></a>

## 2026-12-15 #253 병합 후 재평가

2026-12-12 회차 · 04 · PARTIAL · [local/devel `6c62b28ed` · 기준과 검토 범위](../../README.md#hr253)

### F-04-025 · OPEN → PARTIAL

**[이슈 #253](https://github.com/NowOne/now-msa/issues/253)의 신규 등록 결함은 해결됐다.** [직전 평가의 완료 기준](#f-04-025)은 기존 혼합 계층의 보호까지 포함했다. 이번 이슈가 다루지 않은 기존 자료에 한해 검증이 남았다.

| 조건 | 확인 결과 | 근거 |
|---|---|---|
| VG 아래 DEPT 또는 DEPT 아래 VG 등록 | TYPE_MISMATCH, 저장·발행 0회 | [서비스](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L66)와 [양방향 거부 검사](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L129). 수정 전 두 건 실패, 수정 후 두 건 통과 |
| 같은 유형의 자식, 루트, 없는 부모 | 정상 등록의 경로·깊이·순번과 ADD 유지, 없는 부모는 DATA_NOT_FOUND | [등록 테스트](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L87)와 [저장소 구현](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L209). 신규 사례의 저장소는 모의 구현이다. |
| 이미 VG 아래에 있는 DEPT | 실제 자료 유무와 대표 부서 보호는 확인 전 | [대표 소속 검사](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java#L109)는 시작점이 DEPT일 때 동작한다. [일괄 변경](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml#L40)은 부모 관계로 자손을 찾는다. 이 경로는 변경되지 않았다. |

가상그룹은 대표 부서가 될 수 없다. 남은 위험은 기존 VG의 자손인 **부서**가 대표 부서로 쓰이는 경우에 한정된다. 먼저 각 대상 스키마에서 부모와 자식의 유형이 다른 관계가 있는지 읽기 전용으로 확인한다. 발견되면 격리 H2에서 상위 VG 비활성화 전후의 부서 상태·대표 소속·이벤트를 대조하고 보호 또는 정리 방침을 결정한다. 실제 발생을 단정하지 않는다.

### 기존 발견과 검증 우선순위

1. **F-04-013 · P1 · PARTIAL**　[이동 시 유지하는 순번](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L116)과 [DBML 유일 키](../../../../../../../docs/db/dbml/hr.dbml#L69)를 운영 DDL과 대조한다. 목적지에 같은 순번의 자식이 있을 때 중복 처리와 실패 시 하위 경로 복원을 확인한다. 빈 목적지의 이동 성공만으로 판정할 수 없다.
2. **F-04-014 · P2 · PARTIAL**　[사용자 입사 확정](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java#L268)은 재조회한 등록자 유지와 수정자 기록을 확인한다. [그룹 입력](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.group.graphqls#L47)에서 온 등록자·수정자를 서버 로그인 주체로 고정하는지는 별개다. [등록](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L89)과 [수정](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L176)에 로그인 주체와 다른 값을 전달한 경우와 생략한 경우를 검사한다.
3. **F-04-016 · P2 · PARTIAL**　제한 재시도 이후의 복구 보장은 이전과 같다. 재시작 후 자동 복구는 승인된 구현 범위에 없었다.

[기존 C·H 판정](#hr252)을 유지한다. service-default H 2는 기존 계층과 정렬 충돌, persistence-jpa H 2는 실제 DDL 확인이 남아 있다. 나머지 9개 모듈의 경계는 변경되지 않았다. F-04-021~024는 RESOLVED 유지다. 실제 관리자 요청의 객체별 인가와 회사 전환은 HOLD다.
