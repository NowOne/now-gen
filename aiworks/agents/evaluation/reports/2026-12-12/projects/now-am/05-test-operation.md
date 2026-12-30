# now-am · 05 테스트·성능·빌드·운영

<a id="am-review2"></a>

## 2026-12-15 두 번째 평가 · PARTIAL

**리소스와 퍼미션 해시 리스너 테스트 2건이 현재 구현과 어긋난다. 현 커밋 실행 결과는 미확인이다.**

2026-12-12 회차 · 05 · now-am 11개 모듈 · 2026-12-15 17시 33분~17시 41분 KST · devel @ `1603995d83e5cbd9ee8a683b0defe3094e053468`. 사용자 요청으로 처음부터 재검토했다. 회차 원본은 `e26e1cea5`이며 최초 AM 평가 이후 코드 변경은 없다. 시작 시 회차 README 수정본과 미추적 AM 보고서 4개를 보존했다. [01](../../01-project-discovery.md)·[02](../../02-architecture-foundation.md)·[공통 05](../../shared/05-test-operation.md)의 선행 근거를 재사용했다. 별도 표시가 없는 모듈별 점수와 한계는 아래 최초 평가와 같다.

### 테스트 구성과 실행 증거

선언 119개를 다시 집계했다. 아래 최초 평가의 11개 모듈별 파일 수·선언 수와 일치한다. [DefaultAmRoleSubjectServiceTest.java:112](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRoleSubjectServiceTest.java#L112) 의 비활성 사례와 [DefaultAmRoleSubjectServiceTest.java:230](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRoleSubjectServiceTest.java#L230) 의 빈 본문도 포함된다. D는 service-default를 2에서 **1**로 낮춘다. 변경 이벤트 2개에 대해 단언의 전제가 현행 처리와 맞지 않는다. E·I·M과 다른 프로젝트의 D는 유지한다.

로컬에 남아 있던 `now-am/now-am-*/build/test-results/test/TEST-*.xml`을 읽었다. 아래는 서로 다른 시점의 파일을 합산한 수치다. 커밋과 연결할 근거가 없어 현행 성공률·빌드 상태에 사용하지 않았다.

| 모듈 | XML 시점(UTC) | 파일 | 사례 | 실패 | 오류 | 건너뜀 | 현행과 비교 |
|---|---|---|---|---|---|---|---|
| graphql-service-default-controller | 11월 11일 | 2 | 17 | 4 | 0 | 0 | AmGraphQLAuthorizationTest의 허용 분기 3건과 경로 형식 1건에서 CmGraphQLException. 이후 테스트와 Aspect 변경 |
| inter-default | 12월 11일 | 6 | 54 | 0 | 0 | 0 | 캐시·계산 대역의 한계는 그대로다 |
| service-default | 11월 13일 | 12 | 47 | 2 | 0 | 1 | [AmEntityHashEventListenerTest.java:18](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmEntityHashEventListenerTest.java#L18) 에 대응하는 파일이 없다 |
| 합계 | 2026년 | 20 | 118 | 6 | 0 | 1 | 이번 평가 중 실행한 사례는 0건 |

컨트롤러 실패 뒤 테스트(`413558d06`)와 Aspect(`362616680`)가 바뀌었다. [AmGraphQLAuthorizationTest.java:198](../../../../../../../now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java#L198) · 218·238행의 모의 메타데이터는 amRole·amPerm을 필드로 직접 지정한다. [AmRoleQueryGqlController.java:29](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmRoleQueryGqlController.java#L29) 의 루트 매핑과 [AbstractBaseQueryGqlController.java:114](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlController.java#L114) 의 하위 필드 매핑을 구분해야 한다. 테스트 260행의 list 사례와 [AmAuthorizationWiringTest.java:56](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java#L56) 의 빈 검증을 함께 보더라도 실제 요청의 경로 결합은 재확인이 필요하다.

### [F-05-018] 리스너 테스트가 현행 처리에서 실행되지 않는 호출을 전제한다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | D · 자체 검증 공백 |
| 원인 → 영향 | now-am-service-default 테스트 → 리소스 트리와 메뉴 캐시 회귀 판정 |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 소스 불일치 확인, 현 커밋 재실행 전 |
| 복제 위험 · 우선순위 | R2 · P1 · OPEN |

- **리소스**　[AmResourceEventListenerTest.java:54](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmResourceEventListenerTest.java#L54) 는 ADD 후 65행에서 `updateChildrenPath("parent-1", 0)`을 검증한다. [AmResourceEventListener.java:126](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java#L126) 의 활성 처리는 이력과 메뉴 갱신이며 하위 경로 호출은 주석이다. 과거 XML은 WantedButNotInvoked를 기록했다. [DefaultAmResourceService.java:106](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java#L106) 과 [AbstractTreeService.java:367](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L367) 에서 실제 부모 변경에 따른 경로 보정을 따로 처리한다. 이 단언만으로 등록 때도 하위 경로 갱신이 필요하다고 볼 수 없다.
- **퍼미션 해시**　[AmPermHashEventListenerTest.java:46](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmPermHashEventListenerTest.java#L46) 는 listPerms에 예외를 설정하고 메뉴 캐시 초기화를 확인한다. [AmPermHashEventListener.java:109](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermHashEventListener.java#L109) → [AmPermHashEventListener.java:82](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermHashEventListener.java#L82) 는 목록 조회 없이 캐시를 지운다. 과거 XML의 UnnecessaryStubbingException과 일치한다. 캐시 초기화 호출을 확인하더라도 예외 복구 경로는 검증되지 않는다.
- **개선과 완료 기준**　등록·수정 시 처리 책임부터 확정한다. 리스너에서는 이력·캐시 호출을 명시하고 트리 불변식은 서비스에서 저장 후 재조회한다. 해시 테스트는 실제 정상 분기와 예외가 날 수 있는 협력 객체의 실패를 구분한다. 두 테스트의 불필요한 대역과 거짓 실패가 사라지고 의도적 경로·캐시 처리 누락은 검출해야 한다. 빈 본문 등 F-05-003과 별도로 관리한다.

### 04 결과를 검출할 수 있는지 다시 확인한 범위

| 대상 | 현재 한계와 검증 순서 |
|---|---|
| F-04-026·027·028 | F-05-017 OPEN 유지. 직접 부여 등록·수정 후 기간 경계에서 실제 조회를 비교하고 조건의 소속을 바꾼 뒤 양쪽 건수와 커밋·롤백별 이벤트 수를 확인한다. |
| F-03-009·F-04-024·029·031 | [DefaultAmPermServiceTest.java:57](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmPermServiceTest.java#L57) · [DefaultAmResourceServiceTest.java:44](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmResourceServiceTest.java#L44) 의 이벤트 검사와 [AmResourceGqlControllerTest.java:57](../../../../../../../now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmResourceGqlControllerTest.java#L57) 의 위임 검사로는 저장된 코드·경로·상태·순번 차이를 잡지 못한다. 생략 수정과 전용 변경을 같은 초기 자료에서 비교한다. |
| F-04-030·032 | 같은 해시를 두 번 저장해 연결 수·이력 수를 비교한다. 캐시 적중 상태에서 연결과 순서를 바꾸고 커밋 후 같은 사용자로 재조회한다. |

**성능과 실행 범위**　[DefaultAmPermHashListService.java:93](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashListService.java#L93) 의 항목별 등록·발행과 [AmPermHashListJPAdapterRepository.java:145](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermHashListJPAdapterRepository.java#L145) 의 관계 접근, [AmPermHashListEntity.java:56](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermHashListEntity.java#L56) 의 연관 선언을 확인했다. 목록 크기별 SQL 수와 커밋 후 처리 횟수를 측정해야 한다. 추가 조회 횟수와 운영 인덱스 효과는 미확인이다(F-05-004 RECHECK). F-05-003은 PARTIAL 유지다.

[gradle.md:53](../../../../../../../docs/manual/gradle.md#L53) 의 선별 범위에 위 리스너와 AM 컨트롤러 검증을 추가해야 한다. 실행 승인을 받은 뒤 아래 최초 평가의 생성 위험 점검을 거쳐 `:now-am:now-am-service-default:test`의 두 리스너와 `:now-am:now-am-graphql-service-default-controller:test`의 AmGraphQLAuthorizationTest를 먼저 격리 실행한다. 같은 커밋·프로필의 결과와 테스트 필터를 함께 기록한다. 06에서는 리스너 테스트 복제를 제한한다.

**실행 범위**　Graphify 조회 후 현행 설정·코드·관련 테스트를 정적으로 대조했다. 빌드·테스트·생성·DB 접속은 하지 않았다. 보고서만 변경해 그래프 갱신을 생략했다.

---

## 최초 평가 기록

테스트 선언 119개를 확인했다. 권한 계산 대역이 직접 부여의 저장·조회 결함을 검출하지 못한다. 실행 결과와 운영 준비도는 판단 보류다.

| 항목 | 내용 |
|---|---|
| 평가 회차 · 단계 · 대상 | 2026-12-12 · 05 · now-am 하위 11개 Gradle 프로젝트 |
| 평가 일시 · 상태 | 2026-12-15 17시 30분 KST · PARTIAL |
| 기준 브랜치 · 커밋 | devel @ 1603995d83e5cbd9ee8a683b0defe3094e053468 · 회차 원본 local/devel @ e26e1cea5 유지 |
| 작업 트리 · 범위 | 연속 평가 착수 시 clean. 회차 README와 AM 결과만 작성. 현행 소스 정적 평가, 실행·생성 승인 없음 |
| 검토 수준 · 선행 결과 | 모듈·관련 선언 전수 검색, 아래 경로 상세 또는 표본 검토. [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 05](../../shared/05-test-operation.md) · [03 구성·기준 차이](03-project-quality.md) |

## 범위와 강점

[03 품질](03-project-quality.md)·[04 무결성](04-security-integrity.md)에서 추적한 변경을 중심으로 AM 전체 Java 파일과 테스트 선언을 세고 위험별 단언을 상세 검토했다. 운영 127개, 테스트 소스 23개(테스트 클래스 21개와 준비 자료 2개), @Test 119개다. 비활성 1개와 빈 본문 1개도 선언 수에 포함한다. 통과 수나 커버리지로 환산하지 않았다.

| 프로젝트 | D | E | I | M | 테스트 파일 / 선언 · 근거 | 한계 |
|---|---|---|---|---|---|---|
| cmm | 2 | N/A | 3 | 3 | 0/0 · 소비 테스트의 DTO 생성 | 필드 왕복 미확인 |
| graphql-service | N/A | N/A | 3 | 3 | 0/0 · 제네릭 계약 | 실제 스키마 호환 별도 |
| graphql-service-default | 1 | 2 | 3 | 2 | 0/0 · 조건 위임과 집계 호출 | 이벤트 중복·트랜잭션 미실측 |
| graphql-service-default-controller | 2 | 2 | 3 | 3 | 2/17 · Aspect와 리소스 위임 | 요청 크기·실제 매핑 미검증 |
| inter | N/A | N/A | 3 | 3 | 0/0 · 모델 조회 계약 | 호출자 격리 별도 |
| inter-default | 2 | 2 | 2 | 3 | 7/54 · 접근 거절과 캐시 분기 | 계산·캐시 대역 |
| persistence | N/A | N/A | 3 | 3 | 0/0 · 전용 사용자 조회 계약 | 대체 구현 미확인 |
| persistence-jpa | 1 | 2 | 2 | 2 | 0/0 · 전용 SQL과 수동 변환 | 저장 후 계산·실행계획 미확인 |
| service | N/A | N/A | 3 | 3 | 0/0 · 공통 서비스 확장 | 구현에서 거래 검증 필요 |
| service-default | 2 | 2 | 2 | 3 | 14/48 · 기간·역산 실패 분기 | 커밋 경계·동시성 미검증 |
| webmvc | N/A | N/A | 3 | 3 | 0/0 · 조립 선언 | 서버 기동 미실행 |

I와 M은 각 모듈의 선언·부분 검증 가능성 기준이다. 3은 Wrapper·프로젝트 경로와 공통 태스크를 식별할 수 있는 범위, 2는 별도 DB·캐시·서버 설정이나 수동 검증이 필요한 범위다. 라이브러리 독립 운영은 해당 없음이다.

## 검출 능력과 기존 발견

| 기능 · ID | 실제 단언 | 검출 가능성 · 남은 검사 |
|---|---|---|
| 요청 F-04-002·003 | [DefaultAmAccessCheckerTest.java:61](../../../../../../../now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java#L61) 미등록 거절과 후속 호출 금지, 124행 교집합. [AmGraphQLAuthorizationTest.java:96](../../../../../../../now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java#L96) 예외와 210행 진행 | 분기 검출 양호. [AmAuthorizationWiringTest.java:56](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java#L56)은 두 빈·업무 호출을 구분하나 사용자와 역할은 대역이다. 실제 HTTP·객체·회사 경계 F-05-002 유지 |
| 계약 F-03-007·008 | [DefaultAmRoleSubjectServiceTest.java:66](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRoleSubjectServiceTest.java#L66) 기본값, 95행 역전, 112행 양쪽 생략 시험 비활성 | 등록 일부만 검출. SDL 필드 대조와 한쪽 수정 후 반대쪽 유지·거절 결과 필요 |
| 무효화 F-05-003 | [DefaultAmRoleSubjectServiceTest.java:230](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRoleSubjectServiceTest.java#L230) 빈 본문. [DefaultAmModelInterServiceCacheInvalidationTest.java:87](../../../../../../../now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceCacheInvalidationTest.java#L87) 및 109·149·185행은 연속 두 번 miss를 설정한다 | clear/remove가 실제로 호출되지 않아도 재조회 단언이 성립한다. [DefaultAmCacheInvalidationServiceTest.java:36](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationServiceTest.java#L36)은 삭제 키 자체는 검사한다. 실제 저장→적중→무효화→재조회 및 다른 사용자 유지가 필요 |
| 이벤트 F-04-028 | [DefaultAmPermSubjectServiceTest.java:44](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmPermSubjectServiceTest.java#L44)는 저장소 대역·발행 검증, [AmPermSubjectCondEventListenerTest.java:27](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmPermSubjectCondEventListenerTest.java#L27)은 개별 리스너 동작 확인 | 두 계층을 연결한 발행 수, 수정, 커밋·롤백 필요. [AmRoleSubjectEventListenerTest.java:84](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmRoleSubjectEventListenerTest.java#L84)의 역산 실패 대체 처리는 좋은 단위 표본 |
| 이력 F-04-016 | [AmEntityHashEventListenerTest.java:18](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/event/AmEntityHashEventListenerTest.java#L18) 이력 위임을 직접 확인한다. [DefaultAmEntityHashService.java:78](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmEntityHashService.java#L78)은 이벤트를 발행한다 | [AmBeanConfig.java:56](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/AmBeanConfig.java#L56) 이하 명시적 등록 목록에서 해당 리스너는 찾지 못했다. [#182 결정 기록](../../../../../../working/2026_12/task_m100_176_consumer_audit.md#L111)에 따라 의도적으로 미등록했다. 직접 호출 단언으로 운영 이력 저장을 보장하지 않으며 미등록은 결함에서 제외한다 |
| 사용자 계산 F-04-026·027 | 아래 F-05-017 | 입력·DB·조회 SQL을 잇는 회귀 필요 |

[2026-12-02 공통 05](../../../2026-12-02/shared/05-test-operation.md)의 F-05-003은 AM 키 형식 차이가 해소됐으나 빈 본문과 미스 대역이 남아 PARTIAL이다. [HR 05](../now-hr/05-test-operation.md)의 기간 오류 개선은 HR에 한정한다. F-05-004는 AM 엔티티 선언 차이를 재확인했고 실 DB 영향은 RECHECK다.

### [F-05-017] 권한 계산 테스트가 완성된 권한 목록을 미리 반환한다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | D · 검증 공백 |
| 원인 → 영향 | now-am-inter-default 테스트·persistence-jpa → AM 변경 및 관리 서버 검증 |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 정적 확인 |
| AI 복제 위험도 · 개선 우선순위 | R3 · P1 · OPEN |

- **기대와 근거**　[authority-test-data.md:16](../../../../../../../docs/reference/now-am/authority-test-data.md#L16)의 조건 판정과 21행 SQL을 검증하려면 저장과 실제 계산을 통과해야 한다.
- **실제와 영향**　[DefaultAmModelInterServicePermCalculationTest.java:175](../../../../../../../now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServicePermCalculationTest.java#L175) 및 190~200행은 조건 일치·거부 제외를 마친 목록을 listPermByUser 대역에서 반환한다. [DefaultAmModelInterServiceIntegrationTest.java:30](../../../../../../../now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceIntegrationTest.java#L30) 도 업무 서비스와 캐시를 대체한다. 실제 JPA가 기간을 누락하거나 집계가 달라져도 이 단언에는 전달되지 않는다.
- **반대 근거와 복제**　캐시 적중과 위임 검사에는 알맞다. [CmsMenuAccessTest.java:76](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/CmsMenuAccessTest.java#L76)은 시드와 JDBC 조회를 조합하지만 직접 부여 어댑터로 저장한 결과를 검사하지 않는다. 이름만 보고 SQL 검증 예로 복제하기 쉽다. F-05-003의 캐시 삭제 문제와 검증 대상이 다르다.
- **최소 개선·완료 검증**　기존 단위 검사를 남기고 격리 DB에 직접 부여 및 조건을 서비스로 저장한다. flush·clear 뒤 실제 저장소 조회와 사용자별 집합을 대조한다. 기간·조건 변경과 롤백 전후에 F-04-026·027의 불일치를 검출하고 수정 후 기대 집합과 일치해야 한다.

## 성능과 운영 재현성

전 항목 미측정이다. 아래는 비교 계획이며 운영 수치나 장애 판정이 아니다.

| 대상 | 근거와 위험 | 측정 및 통과 기준 |
|---|---|---|
| 사용자별 계산 F-05-004 | [am.dbml:96](../../../../../../../docs/db/dbml/am.dbml#L96) 및 187행의 대상·기간 인덱스와 달리 AM 엔티티 10개에서 @Index 선언을 찾지 못했다. [AmRoleSubjectEntity.java:40](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmRoleSubjectEntity.java#L40)의 유일 키는 역할 선두다 | 실제 DDL 확인 후 동일 분포·행 수 증가별 계획, 읽은 행, p95, 풀 대기 비교. 결과 동일 및 합의한 지연 예산 충족 |
| 권한·메뉴 | [DefaultAmAccessChecker.java:72](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java#L72) 목록 간 contains, [DefaultAmModelInterService.java:132](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java#L132) 메뉴 전체 변환·직렬화 | 권한 수·메뉴 깊이·적중 여부별 할당량과 응답 크기, p95 측정. 기준선 대비 회귀 확인 |
| 그룹 변경 | [DefaultAmRoleSubjectService.java:165](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java#L165) 전체 대상 조회, 그룹 일괄 조회 후 [DefaultAmCacheInvalidationService.java:92](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationService.java#L92) 사용자별 세 캐시 제거 | 소속 수·동시 변경 증가별 쿼리 수와 큐·커밋 후 반영 시간 확인. 일괄 조회 이점 유지, 누락 0건 |
| 로컬·공유 캐시 | [CacheConfig.java:110](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/CacheConfig.java#L110) 및 129~132·148행 설정 키 철자가 일관되지 않다. [AbstractLocalSolidCache.java:103](../../../../../../../now-inter/common/src/main/java/com/nowone/common/abst/AbstractLocalSolidCache.java#L103)은 유효 초를 밀리초로 변환한다 | 환경 재정의 반영·노드별 만료와 장애 복귀를 검증한다. 양수 위임은 [Share F-03-003](../now-share/03-project-quality.md)의 기본 TTL 경로와 구분한다 |

| I·M 항목 | 현재 근거와 격리 | 남은 검증 |
|---|---|---|
| 도구·환경 | 루트 build.gradle 82~83행 Java 25, gradle/wrapper/gradle-wrapper.properties의 9.1.0. IDE 없이 모듈 지정 가능 | 빈 캐시의 저장소 접근·사설 의존성, macOS·Windows·Linux 재현은 미실행. BOM 혼용 F-02-007 |
| 생성 격리 | now-cm/now-cm-gen/build.gradle 36~47행 일반 test에서 생성 태그 제외, 전용 태스크 분리 | 생성·출력 경로 미검증 F-02-009. 기존 엔티티 재생성 금지 |
| Git·병렬 실행 | 기존 devel 읽기, Worktree 생성 없음. 모듈 build 산출물·프로젝트 캐시와 사용자 홈 의존성 캐시 구분 | 실행 시 작업별 출력·DB·포트와 프로필 분리, 인증 정보는 외부 주입. 공유 DB 사용 금지 |
| 배포·관측 | 서버 build.gradle 120~125행 AM 구현 조립. [gradle.md:69](../../../../../../../docs/manual/gradle.md#L69) 후보 SHA와 XML 수동 대조 | CI 필수 차단 F-06-005, 실제 운영 로그·메트릭·헬스·배포물 SHA·백업 복원·스키마별 롤백 증거 미확인 |

## 검증 명령과 실행 기록

[gradle.md:53](../../../../../../../docs/manual/gradle.md#L53)의 인가 검증 명령을 현행 클래스와 대조했다. 승인 후 JDK 25, Wrapper, 의존성, 격리된 출력 및 테스트 설정을 확인하고 태스크 목록을 먼저 점검한다. 준비된 캐시에서만 offline을 쓸 수 있다. 다음 명령은 서비스·JPA 신규 회귀를 포함하지 않는다.

```bash
./gradlew --console=plain --continue \
  :now-am:now-am-inter-default:test --rerun \
    --tests 'com.nowone.am.inter.impl.DefaultAmAccessCheckerTest' \
    --tests 'com.nowone.am.inter.impl.DefaultAmModelInterService*Test' \
  :now-mvc-server:now-admin-mvc-server:test --rerun \
    --tests 'com.nowone.web.mvc.spring.config.AmAuthorizationWiringTest' \
  -x :now-cm:now-cm-webui:minifyJS
```

| 작업 | 실행 여부 | 결과 또는 사유 |
|---|---|---|
| git diff·rg·Python 파일 집계 및 단언 검토 | 실행 | 위 정적 근거. 선행 공통 실행 수는 AM 실적으로 합산하지 않았다 |
| 위 Gradle 명령·컴파일·기동·부하·DB | 미실행 | 승인 범위가 보고서와 정적 분석에 한정된다. 코드 실패로 집계하지 않았다 |
| GenTest·그래프 갱신 | 미실행 | 생성 금지, 평가 문서만 변경 |

**후속 전달**　P1은 F-05-017과 F-05-003의 실제 저장·갱신 회귀 및 F-05-002의 요청 경계다. P2는 F-05-004의 DDL·실행계획과 캐시 설정 검증이다. 06에서 모의 계산과 실제 판정의 참고 범위를 구분한다.
