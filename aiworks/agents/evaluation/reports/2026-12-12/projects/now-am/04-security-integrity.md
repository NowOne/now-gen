# now-am · 04 보안·데이터 무결성

<a id="am-review2"></a>

## 2026-12-15 두 번째 평가 · PARTIAL

**리소스 일반 수정의 트리·상태 처리와 해시 재저장에 보완이 필요하다. 실제 운영 영향은 미확인이다.**

2026-12-12 회차 · 04 · now-am 11개 모듈 · 2026-12-15 17시 33분~17시 39분 KST · devel @ `1603995d83e5cbd9ee8a683b0defe3094e053468`. 사용자 요청으로 처음부터 재검토했다. 회차 원본은 `e26e1cea5`이며 최초 AM 평가 이후 코드 변경은 없다. 시작 시 회차 README 수정본과 미추적 AM 보고서 4개를 보존했다. [01](../../01-project-discovery.md)·[02](../../02-architecture-foundation.md)·[공통 04](../../shared/04-security-integrity.md)의 선행 근거를 재사용했다. 별도 표시가 없는 모듈별 점수와 한계는 아래 최초 평가와 같다.

### 기존 판정 재검증

[03 재평가](03-project-quality.md#am-review2)의 전수 검색에 이어 변경 전후의 값을 직접 대조했다. C는 기존 판정을 유지한다. H는 service-default·persistence-jpa 1을 유지한다. graphql-service-default의 일반 위임과 특수 변경, controller의 입력, cmm·service·persistence의 계약을 다시 추적했다. inter·inter-default의 조회 결과 갱신은 아래 F-04-032의 제한을 추가한다. webmvc는 조립만 담당한다.

| ID | 최초 → 현재 | 다시 확인한 증거와 한계 |
|---|---|---|
| F-04-026 | OPEN → OPEN | [AmPermSubjectJPAdapterRepository.java:114](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectJPAdapterRepository.java#L114) 등록에는 두 기간 필드가 없고 191행 수정은 종료만 대입한다. [AbstractJPAGenericAdapter.java:68](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAGenericAdapter.java#L68) 은 전달받은 엔티티를 persist한다. 직접 DB에 미리 넣은 행으로는 이 누락을 확인할 수 없다. |
| F-04-027 | OPEN → OPEN | [AmPermSubjectCondJPAdapterRepository.java:158](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectCondJPAdapterRepository.java#L158) 부모 변경과 [DefaultAmPermSubjectService.java:145](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java#L145) 집계가 분리됐다. 등록·삭제 때 ATTR 이름을 처리하는 어댑터 207·231행은 수정 경로의 부모별 건수를 보정하지 않는다. |
| F-04-028 | OPEN → OPEN | 부모 서비스와 조건 서비스 양쪽에서 ADD·REMOVE를 발행한다. 일반 edit은 두 서비스에서 상속한다. 커밋 이후의 실제 처리 횟수는 미측정이다. |
| F-04-002·005 | PARTIAL 유지 | [SecurityConfig.java:135](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java#L135) 의 기본 검사기와 141행의 GraphQL 전용 검사기를 구별했다. 캐시 키 일치는 메뉴 갱신 시점까지 보장하지 않는다. |
| F-04-014·016 | AM OPEN·RECHECK 유지 | 어댑터 10개에 등록자 재대입이 남는다. [AmPermHashListMutationGqlController.java:35](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmPermHashListMutationGqlController.java#L35) 는 누락된 값만 채운다. 엔티티 해시 이력 리스너의 의도적 미등록은 별도 결함으로 세지 않았다. |

#### F-04-024 · 공통 트리 처리의 AM 적용 결과

[HR에서 해결한 같은 처리 경로](../now-hr/04-security-integrity.md#hr252)를 재사용한다. **HR RESOLVED 유지, AM OPEN**이다. H · 공통 서비스와 AM 어댑터 통합 · High · 높음 · 정적 확인 · R3 · P1. 공통 원인은 now-cm-service, 소비 경로는 now-am-service-default와 persistence-jpa다.

- 기존 자식의 이름만 고치면 부모·전체 경로·깊이가 모두 유지되어야 한다. [AmResource.java:177](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmResource.java#L177) 에서 부모가 생략되면 null이다. [DefaultAmResourceService.java:98](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L98) → [AbstractTreeService.java:236](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L236) 은 기존 부모와 비교하고, 값이 다르면 94~103행에서 부모 없는 경로와 깊이 0을 만든다.
- [AmResourceJPAdapterRepository.java:215](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java#L215) 는 null 부모 대입을 건너뛰고 264~273행에서 새 경로·깊이를 반영한다. 저장 전후 부모 ID가 같아 서비스 106행의 하위 경로 갱신도 실행되지 않는다. 전용 이동의 [AbstractTreeService.java:153](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L153) 검증은 일반 수정에서 호출되지 않는다.
- 기존 부모를 계속 보내는 화면에서는 생략 문제가 드러나지 않는다. 일반 수정에서는 저장된 트리 필드를 유지하고 실제 이동은 검증된 전용 처리로 통일한다. 세 단계 트리에서 이름만 수정한 뒤 모든 경로·깊이·순서를 재조회하고 정상 이동과 잘못된 부모 거절도 비교한다. 공통 코드 복제 범위는 06에 전달한다.

### [F-04-029] 리소스 일반 수정과 전용 변경의 상태 전파가 다르다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | H · 자체 결함 |
| 원인 → 영향 | now-am-service-default·persistence-jpa → 자원 트리·메뉴 조회 |
| 심각도 · 확신도 · 확인 상태 | High(잠재) · 높음 · 분기 정적 확인, 실제 자료 영향 미확인 |
| 복제 위험 · 우선순위 | R3 · P1 · OPEN |

- **기대**　[permission-requirements.md:175](../../../../../../../docs/specs/now-am/permission-requirements.md#L175) 는 비활성화를 하위 자원에 전파하고 비활성 부모 아래에서 자식만 활성화하지 않도록 정한다.
- **실제**　[am.resource.graphqls:29](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.resource.graphqls#L29) 의 일반 입력은 itemStatus를 포함한다. [AmResource.java:191](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmResource.java#L191) → [DefaultAmResourceService.java:102](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L102) → [AmResourceJPAdapterRepository.java:276](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java#L276) 은 한 행에 상태를 대입한다. [AmResourceEventListener.java:139](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java#L139) 의 후처리는 이력과 메뉴 캐시를 처리한다.
- **영향·반대 근거**　일반 수정이 상태까지 포함하면 부모·자식 상태가 서로 달라질 수 있다. 반면 [AmResourceMutationGqlController.java:69](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmResourceMutationGqlController.java#L69) → [DefaultAmResourceService.java:166](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L166) → [AbstractTreeService.java:407](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L407) 은 상위 상태 검사와 하위 일괄 처리를 수행한다. HR 대표 부서 자격을 다룬 F-04-023과 달리 여기서는 FR-AM-014의 하위 전파가 기준이다.
- **복제·개선·완료 검증**　공통 DTO를 수정에 그대로 사용하는 방식은 제한한다. 일반 수정에서 상태 변경을 거절하거나 전용 규칙을 공유한다. 두 진입점에서 부모 비활성화, 자식 활성화 시도, 이름만 수정, 롤백 후 전체 계층의 저장 상태를 확인한다.

### [F-04-030] 이미 같은 해시가 연결돼도 새 연결을 등록한다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | H · 자체 결함 |
| 원인 → 영향 | now-am-service-default → 엔티티 해시 JPA·리소스 권한 편집 |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 중복 등록 시도 정적 확인, 실제 예외 시점 미확인 |
| 복제 위험 · 우선순위 | R2 · P1 · OPEN |

- **기대**　[permission-requirements.md:151](../../../../../../../docs/specs/now-am/permission-requirements.md#L151) 및 177행에 따라 같은 조합은 재사용하고 기존 연결은 보존해야 한다.
- **실제**　[DefaultAmResourceService.java:178](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L178) → [DefaultAmEntityHashService.java:165](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmEntityHashService.java#L165) 는 기존 목록을 합친다. [DefaultAmPermHashService.java:100](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashService.java#L100) 은 정렬·중복 제거 후 기존 해시를 반환한다. 그러나 [DefaultAmEntityHashService.java:121](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmEntityHashService.java#L121) 의 save는 기존 해시가 다를 때만 edit하고 나머지는 add한다.
- **영향·반대 근거**　변경이 없는 재요청은 동일 OID의 새 엔티티를 [AmEntityHashJPAdapterRepository.java:113](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmEntityHashJPAdapterRepository.java#L113) 에서 만들어 [AbstractJPAGenericAdapter.java:69](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAGenericAdapter.java#L69) 로 보낸다. [AmEntityHashEntity.java:40](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmEntityHashEntity.java#L40) 의 기본 키와 충돌할 수 있다. 신규 연결과 다른 해시로의 교체는 다른 경로다. 해시 본체의 재사용과 연결 행의 멱등성을 구분한다.
- **복제·개선·완료 검증**　저장 분기를 신규·동일·변경으로 구분하고 기존 해시가 null일 수 있음도 고려한다. 동일·순서만 다른 목록을 반복 저장한 뒤 연결 한 행, 불필요한 ADD 없음, 실제 변경 후 재조회와 최종 해제를 검증한다.

### [F-04-031] 루트 이동 저장값과 형제 순번 갱신 조건이 다르다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | H · 통합 결함 |
| 원인 → 영향 | now-cm-service·now-am-persistence-jpa → 리소스 정렬 |
| 심각도 · 확신도 · 확인 상태 | Medium(잠재) · 높음 · 정적 확인, 운영 DB별 결과 추가 검증 필요 |
| 복제 위험 · 우선순위 | R3 · P1 · RECHECK |

- **기대와 실제**　[AbstractTreeService.java:213](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L213) 은 최초 루트에 null을 쓰고 [AbstractTreeService.java:317](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L317) 은 이동 시 빈 문자열을 쓴다. [AmResourceJPAdapterRepository.java:215](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java#L215) 는 빈 문자열을 그대로 대입한다. 326행 루트 순번 변경은 [AmResourceJPARepository.java:34](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/repository/AmResourceJPARepository.java#L34) 의 IS NULL 조건만 사용한다.
- **조건·영향**　빈 문자열을 보존하는 DB에서 이동한 루트가 다음 순번 변경에서 제외될 수 있다. [am.dbml:251](../../../../../../../docs/db/dbml/am.dbml#L251) 의 유일 키와 345행의 부모 참조가 적용된 경우에는 저장 충돌 여부도 확인해야 한다. 빈 문자열을 null로 변환하는 DB·별도 변환기에서는 결과가 다를 수 있다.
- **복제·개선·완료 검증**　이동 시 부모 해제와 일반 수정의 생략을 구분하고 등록·이동·정렬의 루트 표현을 통일한다. 신규 루트와 이동한 루트를 섞어 두 번 재정렬한 뒤 부모값·순번·자식 경로를 지원 DB별로 재조회한다.

### [F-04-032] 메뉴 연결 변경과 같은 부모 안의 재정렬이 메뉴 캐시 갱신으로 이어지지 않는다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | H · 통합 결함 |
| 원인 → 영향 | now-am-service-default·공통 트리 처리 → now-am-inter-default 메뉴 목록 |
| 심각도 · 확신도 · 확인 상태 | Medium · 중간 · 정적 경로 확인, 실제 지연 추가 검증 필요 |
| 복제 위험 · 우선순위 | R2 · P2 · RECHECK |

- **기대·실제**　[DefaultAmModelInterService.java:119](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java#L119) 는 적중한 메뉴 목록을 바로 반환한다. [DefaultAmResourceService.java:193](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L193) 및 210행은 엔티티 해시 서비스에 연결 변경을 맡긴다. [DefaultAmEntityHashService.java:158](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmEntityHashService.java#L158) 은 엔티티 해시를 저장한다. 기존 해시 재사용 시 새 해시 이벤트가 없으며 [AmPermHashEventListener.java:100](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermHashEventListener.java#L100) 의 신규 해시 처리도 이력만 남긴다.
- **추가 조건**　[AbstractTreeService.java:375](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L375) 는 부모가 달라져야 콜백을 호출한다. 같은 부모 안에서 순서만 변경하면 [DefaultAmResourceService.java:159](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L159) 의 PATH_CHANGE와 [AmResourceEventListener.java:115](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java#L115) 의 메뉴 갱신이 이어지지 않는다.
- **영향·보완**　이미 캐시된 메뉴의 표시·정렬이 다음 재계산까지 남을 수 있다. TTL과 다른 변경의 무효화로 해소될 수 있다. [public-menu-sql.md:20](../../../../../../../docs/reference/now-am/public-menu-sql.md#L20) 에 따른 메뉴 목록에 한정하며 일반 요청의 인가 결과로 해석하지 않는다. F-04-005의 키 형식 문제와 구분한다.
- **복제·최소 개선·검증**　이력 리스너 등록 여부에 의존하지 말고 실제 메뉴 연결·순번 변경의 커밋 후에 갱신한다. 미리 캐시한 상태에서 동일 부모 정렬·기존 해시 연결·마지막 연결 해제 후 다음 목록을 DB와 비교하고 롤백 시에는 기존 결과를 확인한다.

**인계**　05에서 기존 기간·집계·발행 회귀에 일반 수정의 트리 보존과 상태, 동일 연결 재시도, 루트 순서, 캐시 적중 후 목록을 추가한다. 실제 DB·서버·비동기 실행 전까지 이 변경 경로는 기준 구현으로 사용하지 않는다.

**실행 범위**　Graphify 조회 후 현행 설정·코드·관련 테스트를 정적으로 대조했다. 빌드·테스트·생성·DB 접속은 하지 않았다. 보고서만 변경해 그래프 갱신을 생략했다.

---

## 최초 평가 기록

직접 부여 기간 매핑과 권한 조건 변경의 집계·이벤트 처리를 보완해야 한다. 운영 인가·데이터 영향은 판단 보류다.

| 항목 | 내용 |
|---|---|
| 평가 회차 · 단계 · 대상 | 2026-12-12 · 04 · now-am 하위 11개 Gradle 프로젝트 |
| 평가 일시 · 상태 | 2026-12-15 17시 27분 KST · PARTIAL |
| 기준 브랜치 · 커밋 | devel @ 1603995d83e5cbd9ee8a683b0defe3094e053468 · 회차 원본 local/devel @ e26e1cea5 유지 |
| 작업 트리 · 범위 | 연속 평가 착수 시 clean. 회차 README와 AM 결과만 작성. 현행 소스 정적 평가, 실행·생성 승인 없음 |
| 검토 수준 · 선행 결과 | 모듈·관련 선언 전수 검색, 아래 경로 상세 또는 표본 검토. [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 04](../../shared/04-security-integrity.md) · [03 구성·기준 차이](03-project-quality.md) |

## 경계와 판정

[03](03-project-quality.md)의 역할 대상과 구분해 직접 부여(AmPermSubject)와 부여 조건(AmPermSubjectCond)을 상세 검토했다. **확인한 것은 저장 변환·변경 처리의 불일치다.** 실제 접근 사고나 권한 우회, 운영 DB 손상은 판정하지 않았다. AM의 독립 운영은 해당 없음이며 소비 서버의 운영 준비도는 판단 보류다.

| 경계 | 진입점 → 보호 방식 | 검토 수준 · 제한 |
|---|---|---|
| 인증 → 화면 | [SecurityAuthenticationProvider.java:221](../../../../../../../now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java#L221) 인증·303행 principal 생성 → [DefaultAdminTemplateHtmlHttpAction.java:42](../../../../../../../now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/impl/DefaultAdminTemplateHtmlHttpAction.java#L42) → [SecurityConfig.java:135](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java#L135) 기본 검사기 → [DefaultAmAccessChecker.java:42](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java#L42) | 표본. 미등록·비활성 거절, 활성 리소스는 권한 해시 유무에 따라 공개 또는 교집합 판정. 메뉴 노출과 구분 |
| GraphQL → 업무 | [SecurityConfig.java:140](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java#L140) → [GqlSchemaMappingAspect.java:54](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java#L54) 로그인·사용자 확인 → [GqlAmAccessChecker.java:41](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java#L41) 역할 확인 → 상속한 [AbstractBaseMutationGqlController.java:67](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java#L67) | 상세. 관리자 역할 기준이다. 세부 객체·소유자 정책, 실제 서버의 모든 매핑 적용은 HOLD |
| 변경 입력 → 저장 | 요청 회사 문맥 처리 → [AmPermSubjectMutationGqlController.java:32](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmPermSubjectMutationGqlController.java#L32) → [AbstractGqlService.java:40](../../../../../../../now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java#L40) → [DefaultAmPermSubjectService.java:56](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java#L56) → [AbstractJPAAdapter.java:591](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java#L591) | 상세. 트랜잭션·변환을 구분했다. F-04-026 |
| 저장 → 권한 계산 | [DefaultAmModelInterService.java:86](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java#L86) → [DefaultAmPermService.java:123](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java#L123) → [AmPermJPAdapterRepository.java:311](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermJPAdapterRepository.java#L311) → [db.query.common.xml:281](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml#L281) | 상세. 사용자 인수 바인딩과 직접 부여 시간 조건, ALLOW·DENY 집계 확인. 운영 DB별 실행 미확인 |
| 변경 → 후속 처리 | [AmBeanConfig.java:76](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/AmBeanConfig.java#L76) 및 82행에 리스너 등록. [AmPermSubjectEventListener.java:31](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectEventListener.java#L31)과 [AmPermSubjectCondEventListener.java:26](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectCondEventListener.java#L26)은 커밋 후 동작 | 상세. F-04-027·028. 역할 대상 이력은 [AmRoleSubjectEventListener.java:137](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleSubjectEventListener.java#L137)에서 무효화보다 먼저 호출한다. 실패 후 재시도는 미확인 |
| 외부 의존 실패 | [DefaultAmRoleSubjectService.java:188](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java#L188) HR 그룹 조회 및 [AmRoleSubjectEventListener.java:81](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleSubjectEventListener.java#L81) 역산 처리 | 표본. 역산 실패 시 전체 삭제로 보완한다. 선행 이력 실패나 프로세스 중단 시 원거래는 이미 커밋됐다. 원격 쓰기는 해당 표본에 없음 |

| 프로젝트 | C | H | 근거 · 발견 |
|---|---|---|---|
| cmm | 2 | 3 | [AmPermSubject.java:163](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmPermSubject.java#L163) 기간 전달, 처리자 출처는 상위 계층 검증 필요 F-04-014 |
| graphql-service | N/A | 3 | 타입 계약, 별도 인가 집행 책임 없음. 위임 대상은 03 참조 |
| graphql-service-default | 2 | 2 | 조건 등록·삭제는 부모 서비스로 위임, 수정은 상속 F-04-027·028 |
| graphql-service-default-controller | 2 | 2 | 입력 변환·로그인 검사 분리, 실제 객체 정책 HOLD F-04-002·003·014 |
| inter | N/A | 2 | 사용자별 조회 계약, 결과 시점·갱신 보장 불명확 F-04-005 |
| inter-default | 2 | 2 | 검사기 분리와 키 일치. 최신성·다중 인스턴스 HOLD F-04-002·005 |
| persistence | N/A | 3 | 사용자 조회 계약 분리. DDL 강제 책임은 구현에 있음 |
| persistence-jpa | 2 | 1 | 사용자 바인딩 확인, 직접 부여 기간 누락·조건 이동 F-04-026·027 |
| service | N/A | 2 | [AmPermSubjectService.java:30](../../../../../../../now-am/now-am-service/src/main/java/com/nowone/am/service/AmPermSubjectService.java#L30) 재집계 API와 일반 변경 계약의 결합 규칙 보완 필요 F-04-027 |
| service-default | 2 | 1 | 역할 대상 유형·기간 검사, 조건 집계와 이벤트 처리 불일치 F-03-008·F-04-027·028 |
| webmvc | N/A | N/A | 의존 조립만 담당. 인증·DB는 서버에서 평가 |

## 신규 발견

### [F-04-026] 직접 부여의 기간이 등록 시 누락되고 수정 시 시작값이 반영되지 않는다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | H·C · 자체 결함, 계산 결과로 전파 가능 |
| 원인 → 영향 | now-am-persistence-jpa → service-default·inter-default·관리 서버 |
| 심각도 · 확신도 · 확인 상태 | High · 높음 · 변환 정적 확인, 운영 결과 추가 검증 필요 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P1 · OPEN |

- **기대**　[am.permsubject.graphqls:33](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.permsubject.graphqls#L33)과 [AmPermSubject.java:163](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmPermSubject.java#L163) 입력 기간을 [am.dbml:174](../../../../../../../docs/db/dbml/am.dbml#L174)의 두 열과 [AmPermSubjectEntity.java:78](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermSubjectEntity.java#L78)에 보존해야 한다.
- **실제**　[DefaultAmPermSubjectService.java:73](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java#L73)이 등록을 위임한다. [AmPermSubjectJPAdapterRepository.java:109](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectJPAdapterRepository.java#L109)의 convertToEntity는 두 값을 옮기지 않는다. 146~147행은 둘 다 읽지만 [AmPermSubjectJPAdapterRepository.java:191](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectJPAdapterRepository.java#L191)의 수정은 종료만 대입한다. [AbstractEditEntity.java:44](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java#L44)는 감사 시각을 처리한다.
- **조건과 영향**　명시적인 유효기간도 소실된다. [db.query.common.xml:426](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml#L426)은 두 시각과 현재 시각을 비교하므로 NULL로 저장된 행은 해당 집계에 들어가지 않는다. DBML의 종료 NULL 무기한 설명과도 다르다. 실제 판정은 기존 데이터와 DB 보정 여부에 달려 있다.
- **반대 근거·복제**　[AmRoleSubjectJPAdapterRepository.java:66](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java#L66)은 두 값을 전달한다. 사전 적재한 데이터로 조회만 시험하면 차이가 드러나지 않는다. 직접 부여 어댑터를 복제하면 쓰기 누락도 따라간다.
- **최소 개선·완료 검증**　두 변환을 맞추고 생략·무기한·경계값 정책을 확정한다. 기존 NULL 행은 원래 기간을 확인하기 전에 일괄 보정하지 않는다. 격리 DB에서 정상·예약·만료·기간 변경을 저장하고 영속성 문맥을 비운 뒤 원본 값과 사용자 계산 결과를 함께 비교한다.

### [F-04-027] 조건의 소속이 바뀌어도 두 부모의 조건 수를 다시 계산하지 않는다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | H · 통합 결함 |
| 원인 → 영향 | graphql-service-default·service-default·persistence-jpa → 권한 조회 |
| 심각도 · 확신도 · 확인 상태 | High(잠재) · 높음 · 코드 경로 정적 확인, 실제 자료 영향 추가 검증 필요 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P1 · OPEN |

- **기대**　[FR-AM-008](../../../../../../../docs/specs/now-am/permission-requirements.md#L27)은 조건 수 동기화를 포함한다. [am.dbml:177](../../../../../../../docs/db/dbml/am.dbml#L177)의 cond_count는 연관 조건의 집계다. 소속 변경을 지원하면 이전·이후 부모 모두 현재 건수와 일치해야 한다.
- **실제**　[am.permsubjectcond.graphqls:17](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.permsubjectcond.graphqls#L17) 및 43행, [AmPermSubjectCond.java:139](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmPermSubjectCond.java#L139)에 부모 식별자가 있다. [DefaultAmPermSubjectCondGqlService.java:42](../../../../../../../now-am/now-am-graphql-service-default/src/main/java/com/nowone/am/graphql/service/impl/DefaultAmPermSubjectCondGqlService.java#L42)는 등록·삭제만 별도 처리한다. 수정은 [AbstractGqlService.java:45](../../../../../../../now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java#L45) → [AbstractCmService.java:79](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java#L79) → [AmPermSubjectCondJPAdapterRepository.java:158](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectCondJPAdapterRepository.java#L158) 및 183~192행으로 이어진다. 부모 키를 대입하고 반환한다.
- **조건·영향**　다른 부모로 변경이 커밋되면 원래 부모와 새 부모의 집계값이 실제 행 수와 달라질 수 있다. [db.query.common.xml:455](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml#L455) 및 481행은 저장한 건수를 조건 판단에 사용한다.
- **반대 근거·복제**　[DefaultAmPermSubjectService.java:105](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java#L105)의 등록 및 124행 삭제는 updateCondCount를 호출한다. 이름만 바꾸면 개수는 같다. 운영 트리거 유무는 미확인이다. 등록과 삭제만 특수화한 구조를 복제하면 수정 경로가 빠지기 쉽다.
- **최소 개선·완료 검증**　이동 불가 정책이면 부모 변경을 거절한다. 허용하면 단일 트랜잭션에서 양쪽을 재집계하고 부모의 일반 수정에서도 파생값을 보호한다. 정상 변경·중간 실패·동시 변경 후 부모별 실제 건수와 저장값의 일치 및 롤백을 확인한다.

### [F-04-028] 직접 부여와 조건의 변경 종류별 이벤트 발행 횟수가 다르다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | H·C · 자체 결함 |
| 원인 → 영향 | now-am-service-default → 인가 모델 및 메뉴 캐시 |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 발행 경로 정적 확인, 캐시 지속 시간 미측정 |
| AI 복제 위험도 · 개선 우선순위 | R3 · P1 · OPEN |

- **기대와 실제**　[NFR-AM-002](../../../../../../../docs/specs/now-am/permission-requirements.md#L36)는 조건 변경을 이벤트로 후처리하도록 정한다. 변경 한 건당 해당 이벤트의 책임을 한 계층에 둔다. [DefaultAmPermSubjectCondService.java:58](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectCondService.java#L58) 및 77행이 발행한 뒤 [DefaultAmPermSubjectService.java:116](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java#L116) 및 137행도 같은 종류를 발행한다. 두 서비스의 일반 수정은 [AbstractCmService.java:79](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java#L79)의 저장소 위임을 상속해 EDIT를 발행하지 않는다.
- **영향**　정상 등록·삭제 시 두 발행 지점을 거친다. 조건이나 부여 수정에서는 등록된 [AmPermSubjectCondEventListener.java:65](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectCondEventListener.java#L65) 및 [AmPermSubjectEventListener.java:69](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermSubjectEventListener.java#L69)의 갱신 경로가 작동할 근거가 부족하다. 이미 캐시한 결과의 새로고침이 늦어질 수 있다.
- **반대 근거·복제**　[SpringEventPublisher.java:18](../../../../../../../now-cm/now-cm-event-spring/src/main/java/com/nowone/cm/event/impl/SpringEventPublisher.java#L18)은 Spring에 위임한다. 중복 clear는 결과가 같을 수 있고 TTL도 있다. 커밋 이후 실제 호출 횟수나 지연은 미확인이다. 퍼미션 수정의 [DefaultAmPermService.java:76](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java#L76)과 같은 명시적 발행 패턴을 비교한다. 상위·하위 서비스에 동시에 발행을 추가하는 예는 제외한다.
- **최소 개선·완료 검증**　업무 변경과 내부 집계 수정을 구분하고 한 곳에서 해당 이벤트를 발행한다. 실제 빈으로 변경별 커밋 후 한 번, 롤백 후 0번을 검증하고 미리 채운 권한·메뉴가 다음 조회에서 갱신되는지 확인한다.

## 기존 발견 재검증과 테넌트 격리

[2026-12-02 공통 04](../../../2026-12-02/shared/04-security-integrity.md)의 F-04-002·005는 당시 OPEN이었다. 현 기준은 위 devel 커밋이다. 다른 프로젝트의 상태는 유지한다.

| ID · 원인 | 지금 확인한 범위 | 남은 검증 · 상태 |
|---|---|---|
| F-04-002 AM·공통 Aspect | 기본 검사기는 미등록을 거절한다. GraphQL은 전용 역할 검사기를 연결한다. [AmAuthorizationWiringTest.java:56](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java#L56)의 두 경계 검증이 있다 | 과거 일반 검사기의 허용 결론을 철회한다. 작업별 역할 정책과 실제 HTTP 요청 검증은 PARTIAL |
| F-04-005 AM·세션 | [DefaultAmModelInterService.java:65](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java#L65) 및 91·117행의 접두사+사용자 키와 [DefaultAmCacheInvalidationService.java:67](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationService.java#L67) 및 77·87행이 일치 | 과거 키 차이는 해소. 세션 갱신·다중 노드 전파는 PARTIAL. 발행 문제는 F-04-028로 분리 |
| F-04-014 [기존 감사](../now-hr/04-security-integrity.md) · AM 적용 | [AbstractBaseMutationGqlController.java:60](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java#L60)의 회사 처리와 별개로 [AmPermSubject.java:165](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmPermSubject.java#L165) → [AmPermSubjectJPAdapterRepository.java:195](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectJPAdapterRepository.java#L195)의 등록자 재대입이 남는다. AM 어댑터 10개에서 수정부 대입 확인 | 등록자 불변 및 서버 처리자 강제 여부를 재조회로 확인한다. AM 경로 OPEN, 기존 HR 판정 유지 |
| F-04-016 [기존 이력](../now-hr/04-security-integrity.md) · AM 적용 | 역할 대상 AFTER_COMMIT 이력 실패가 다음 처리에 미치는 영향 | 재시작·중복 방지·실패 재처리 RECHECK. HR 전용 보완을 AM에 일반화하지 않는다 |

[멀티테넌트 기준](../../../../../../../docs/architecture/multi-tenant.md)은 단일 스키마가 기본이다. 회사 열 부재는 감점하지 않았다.

| 경계 | 격리 방식 | 실패·정리 | 판단 |
|---|---|---|---|
| 요청 → 회사 | 공통 요청 문맥에서 회사 선택 | 입력 변환 시 회사가 없으면 예외, 요청 범위 종료는 공통 계층 | 사용자 소속·객체 인가 HOLD, [공통 04](../../shared/04-security-integrity.md) F-04-003 |
| 회사 → DB | [JpaConfig.java:25](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/JpaConfig.java#L25) resolver·provider → 스키마별 JPA | 공통 H2에서 연결 복원 확인. 기본 스키마 조회 연결 반납 F-04-018 별도 | 운영 구성·복귀 실패 HOLD F-02-005·F-05-002 |
| 캐시·비동기 | 사용자 키, 커밋 후 비동기 처리 | 개별 삭제·전체 삭제, 문맥 전파와 정리 실측 없음 | 전역 OID 전제와 다른 회사 전환은 HOLD |

**P1 검증 순서와 사용 제한**　먼저 F-04-026·027의 저장 후 기간과 조건 수를 검증하고 F-03-008의 기간 수정과 F-04-028의 갱신·롤백을 함께 확인한다. 다음으로 실제 역할별 요청 거절과 감사 주체를 확인한다. 위 수정 경로의 복제는 보류한다. 일반 검사기는 등록 정책과 함께 사용한다. 운영 DDL의 유일 제약(특히 [am.dbml:119](../../../../../../../docs/db/dbml/am.dbml#L119)와 [AmRolePermEntity.java:37](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmRolePermEntity.java#L37)), 시간 경계와 외부 장애 복구는 추가 확인한다. 실제 중복이나 접근 침해로 확정하지 않는다.

**실행 기록·전달**　현재 서버 설정·이벤트 등록·SQL·상위 위임과 AM 원문을 rg 및 행 번호로 대조했다. 프로필 기동·DB 접근·네트워크·빌드·테스트는 하지 않았다. 공급망·TLS·파일 처리는 공통 결과 범위로 한정했다. 05에 저장 후 계산, 부모 집계 및 실제 커밋 검증을 전달한다. 문서만 변경해 그래프 갱신을 생략했다.
