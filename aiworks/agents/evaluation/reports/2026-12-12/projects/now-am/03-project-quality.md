# now-am · 03 프로젝트 품질

<a id="am-review2"></a>

## 2026-12-15 두 번째 평가 · COMPLETED

**자체 품질은 보완 필요다. 퍼미션 수정에서 식별 코드가 구성 필드와 달라질 수 있다.**

2026-12-12 회차 · 03 · now-am 11개 모듈 · 2026-12-15 17시 33분~17시 38분 KST · devel @ `1603995d83e5cbd9ee8a683b0defe3094e053468`. 사용자 요청으로 처음부터 재검토했다. 회차 원본은 `e26e1cea5`이며 최초 AM 평가 이후 코드 변경은 없다. 시작 시 회차 README 수정본과 미추적 AM 보고서 4개를 보존했다. [01](../../01-project-discovery.md)·[02](../../02-architecture-foundation.md)·[공통 03](../../shared/03-project-quality.md)의 선행 근거를 재사용했다. 별도 표시가 없는 모듈별 점수와 한계는 아래 최초 평가와 같다.

### 모듈과 공개 계약 재대조

[모듈 안내](../../../../../../../docs/modules/now-am.md)와 settings.gradle 132~142행, 빌드 선언 11개를 다시 대조했다. 역할 조회 외에 퍼미션 코드 변경과 리소스 이동·권한 연결을 추적했다. Graphify query에서 리소스 서비스·엔티티 해시·변경 컨트롤러를 먼저 조회했다. 운영 Java 127개에서 변환·이벤트·컨트롤러 선언을 검색하고 표본 흐름은 상위 구현까지 읽었다. 운영 소스 전부를 한 줄씩 검토한 범위는 아니다.

| 대상 | 재확인 결과와 점수 근거 |
|---|---|
| cmm · graphql-service · graphql-service-default · graphql-service-default-controller | 서버 AM SDL 9개에서 Query 9개·Mutation 9개를 추출했다. 컨트롤러 20개 중 18개와 이름이 대응한다. [AmPermHashQueryGqlController.java:30](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmPermHashQueryGqlController.java#L30) 과 [AmPermHashMutationGqlController.java:41](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmPermHashMutationGqlController.java#L41) 의 amPermHash는 공개 루트가 아니다. [permission-requirements.md:198](../../../../../../../docs/specs/now-am/permission-requirements.md#L198) 도 amPermHashList만 공개한다고 구분한다. 공개 API 누락으로 감점하지 않았다. |
| service · service-default | FR-AM-002의 실제 수정 분기를 재검토했다. F-03-009로 service-default의 K를 2에서 1로 변경한다. 역할 부여 기간 외에도 파생값 보존 규칙이 누락된다. |
| persistence · persistence-jpa | 엔티티 10개에 직접 선언된 String·Long·Integer 필드와 어댑터의 등록·수정 setter를 주석 제외 후 비교했다. 등록 누락은 AmPermSubject의 두 기간 필드다. 수정 시 역할 대상 식별자 3개는 별도 취급한다. [AmRoleSubjectJPAdapterRepository.java:97](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java#L97) 에서 역할·대상 ID 대입은 주석 안에 있다. 변경 가능 계약을 확인하기 전 누락 결함으로 집계하지 않았다. |
| inter · inter-default | [AmModelInterService.java:11](../../../../../../../now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java#L11) 의 세 조회와 [DefaultAmModelInterService.java:112](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java#L112) 의 메뉴 변환·캐시 반환을 대조했다. 사용자 키 일치는 유지된다. 변경 직후 시점은 04로 전달한다. |
| webmvc | Java 구현 0개. 서버 build.gradle 120~125행에서 6개 AM 구현·조립 프로젝트를 직접 연결한다. |

**영역 판단**　B 2 · F 2 · G 2 · K 2를 유지한다. 도메인 전체에서 역할 조회 구조는 일관되지만 부분 수정과 데이터 재조회 회귀가 부족하다. F-03-007은 FR-AM-006·007과 두 실행 SDL의 필드 차이가 그대로여서 OPEN이다. F-03-008은 [DefaultAmRoleSubjectService.java:129](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java#L129) 에서 양쪽 생략과 한쪽 생략의 처리가 달라 RECHECK다. 업무상 생략한 값의 의미는 확정하지 않았다.

### [F-03-009] 퍼미션 수정 시 기존 구성과 같은 경우 입력 코드가 그대로 저장된다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | B·F·K · 자체 결함 |
| 원인 → 영향 | now-am-service-default → persistence-jpa · 퍼미션 조회와 연관 DTO |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 정적 확인 |
| 복제 위험 · 우선순위 | R2 · P1 · OPEN |

- **기대**　[permission-requirements.md:21](../../../../../../../docs/specs/now-am/permission-requirements.md#L21) 에 따르면 permCode는 리소스 유형·동작·범위의 조합이다. [DefaultAmPermService.java:58](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java#L58) 은 등록 시 서버가 계산한 값으로 교체한다.
- **실제**　[am.perm.graphqls:33](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.perm.graphqls#L33) → [AmPerm.java:178](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmPerm.java#L178) → [AmPermMutationGqlController.java:32](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmPermMutationGqlController.java#L32) → [DefaultAmPermService.java:78](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermService.java#L78). 수정은 계산값이 기존 코드와 다를 때만 입력 코드를 교체한다. 구성 필드가 그대로이고 별도 코드가 전달되면 [AmPermJPAdapterRepository.java:215](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermJPAdapterRepository.java#L215) 가 그 값을 대입한다.
- **영향·반대 근거**　화면에서 이름만 편집하면서 별도 코드를 보내지 않으면 기존 값이 유지된다. 구성이 바뀌면 재계산된다. 불일치가 저장되면 [AmRolePermJPAdapterRepository.java:157](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRolePermJPAdapterRepository.java#L157) 등의 표시값도 달라진다. 접근 판정 결과 변화를 입증한 것은 아니다.
- **복제·최소 개선**　등록과 수정이 다른 파생값 정책을 쓰는 사례를 복제하지 않는다. 최종 구성값을 먼저 정한 뒤 서버 계산값을 항상 사용한다.
- **완료 검증**　구성 유지·변경, 코드 생략·불일치 조합별로 저장한 후 재조회한다. 기존 자료의 코드와 최종 조합도 비교한다. [DefaultAmPermServiceTest.java:57](../../../../../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmPermServiceTest.java#L57) 은 이 경우 발행 여부만 단언한다.

**후속 전달**　04에는 리소스의 일반 수정과 전용 이동·상태 변경, 동일 조합 재저장을 전달한다. 05에는 저장값 단언과 과거 실패 이력, 06에는 공개 루트 선택과 트리 생성 입력을 전달한다.

**실행 범위**　Graphify 조회 후 현행 설정·코드·관련 테스트를 정적으로 대조했다. 빌드·테스트·생성·DB 접속은 하지 않았다. 보고서만 변경해 그래프 갱신을 생략했다.

---

## 최초 평가 기록

보완 필요. 역할 조회는 계층을 따라 추적할 수 있다. 역할 매핑 문서와 기간 일부를 수정하는 방식을 정비해야 한다.

| 항목 | 내용 |
|---|---|
| 평가 회차 · 단계 · 대상 | 2026-12-12 · 03 · now-am 하위 11개 Gradle 프로젝트 |
| 평가 일시 · 상태 | 2026-12-15 17시 25분 KST · COMPLETED |
| 기준 브랜치 · 커밋 | devel @ 1603995d83e5cbd9ee8a683b0defe3094e053468 · 회차 원본 local/devel @ e26e1cea5 유지 |
| 작업 트리 · 범위 | 연속 평가 착수 시 clean. 회차 README와 AM 결과만 작성. 현행 소스 정적 평가, 실행·생성 승인 없음 |
| 검토 수준 · 선행 결과 | 모듈·관련 선언 전수 검색, 아래 경로 상세 또는 표본 검토. [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 03](../../shared/03-project-quality.md) |

## 판정과 조사 범위

회차 시작과 비교해 AM은 README, GqlAmAccessChecker, AmEntityHashEventListener와 테스트 3개가 바뀌었다. settings.gradle 132~142행의 AM 경로는 동일하다. 공통 A2UI 추가 전의 01 집계는 그대로 두었다. AM 빌드 선언은 유지됐고 공통 JPA·GraphQL·서비스 및 HR 변경이 있어 현재 호출부와 상위 클래스를 다시 읽었다. 적용 지침은 루트 AGENTS.md와 프로젝트 Java 규칙이다. AM 하위 별도 지침은 발견하지 못했다.

| 항목 | 판정 | 점수 | 근거 · 발견 | 한계 |
|---|---|---|---|---|
| B 코드 품질 | 보완 필요 | 2 | 역할 등록의 유형·시간 검사와 해시 정렬은 명시적이다. 한쪽 시각을 수정하면 반대쪽도 바뀐다. F-03-008 | 부분 수정 의도 미확정 |
| F 문서 일치 | 부분 일치 | 2 | 역할 조회와 11개 모듈 표는 일치한다. FR-AM-006·007과 실행 계약 차이 F-03-007 | 제안 설계는 요구로 강제하지 않음 |
| G 유지보수성 | 보완 필요 | 2 | 생성 후 업무 확장 위치가 분명하다. [AmModelInterService.java:10](../../../../../../../now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java#L10) 세 메서드에 빈 입력·반환 계약 설명이 없고 서비스의 repository 명명은 F-06-001과 같은 형태다 | 포맷 도구 미실행 |
| K 변경 안전성 | 보완 필요 | 2 | DTO와 JPA의 수동 매핑, 이벤트와 SQL까지 변경 범위가 넓다. F-03-008, F-02-008 | 실제 소비자 호환 미검증 |
| 의존 위험 | 조건부 | — | HR 소속·공통 캐시·관리 서버 SQL 및 빈 조립에 의존한다 | 운영 프로필 미확인 |

### 모듈별 근거

아래 및 후속 표에서 이름 X는 `:now-am:now-am-X`, 경로는 `now-am/now-am-X/`다. 마지막 열은 운영·테스트 Java 파일 수다. 직접 의존과 역방향 소비자는 [01](../../01-project-discovery.md)의 AM 11행과 각 build.gradle을 대조했다. CM·HR·Share·Inter는 외부 도메인, 서버는 now-admin-mvc-server다. 점수는 위 B/F/G/K 순서다.

| 모듈 | 책임 · 공개 표본 | 직접 의존 → 소비자 | 수준 · 자체 판정과 근거 | B/F/G/K | 파일 |
|---|---|---|---|---|---|
| cmm | [AmRoleSubject.java:128](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmRoleSubject.java#L128) 입력·DTO | CM cmm/event → inter, persistence, service, Inter common | 상세 · 기간 전달은 양호, 매핑 문서 보완 | 3/2/3/2 | 11/0 |
| graphql-service | [AmRoleGqlService.java:20](../../../../../../../now-am/now-am-graphql-service/src/main/java/com/nowone/am/graphql/service/AmRoleGqlService.java#L20) | service, CM graphql-service → 아래 구현·컨트롤러 | 표본 · 양호, 공통 제네릭 경계 | 3/3/3/3 | 10/0 |
| graphql-service-default | [DefaultAmRoleGqlService.java:20](../../../../../../../now-am/now-am-graphql-service-default/src/main/java/com/nowone/am/graphql/service/impl/DefaultAmRoleGqlService.java#L20) | graphql-service, Share inter → 서버 | 상세 · 단순 위임 양호, 조건 변경 우회 경로 회귀 필요 | 3/3/3/2 | 10/0 |
| graphql-service-default-controller | [AmRoleQueryGqlController.java:22](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmRoleQueryGqlController.java#L22) | graphql-service, CM graphql-controller → 서버 | 상세 · 루트와 하위 처리 분리 양호, 상속 메서드까지 대조 필요 | 3/3/3/2 | 20/2 |
| inter | [AmModelInterService.java:10](../../../../../../../now-am/now-am-inter/src/main/java/com/nowone/am/inter/AmModelInterService.java#L10) | cmm → inter-default, Inter common-impl/web-admin-impl/web-common-impl | 상세 · 반환 계약 주석 보완 | 3/2/2/2 | 1/0 |
| inter-default | [DefaultAmModelInterService.java:59](../../../../../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java#L59) | inter, service, CM cache → 서버 | 상세 · 캐시 구분 양호, null과 빈 목록 및 갱신 주기 구분 필요 | 3/2/3/2 | 3/7 |
| persistence | [AmRoleRepository.java:37](../../../../../../../now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmRoleRepository.java#L37) | cmm, CM repository → JPA, service-default | 표본 · 양호, 사용자 전용 조회 계약 분리 | 3/3/3/3 | 10/0 |
| persistence-jpa | [AmRoleJPAdapterRepository.java:253](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleJPAdapterRepository.java#L253) | persistence, CM data-jpa, HR persistence-jpa → 서버 | 상세 · 수동 필드 대응과 제약 보완, 04 전달 | 2/2/2/2 | 30/0 |
| service | [AmRoleService.java:39](../../../../../../../now-am/now-am-service/src/main/java/com/nowone/am/service/AmRoleService.java#L39) | cmm, CM service → graphql-service, inter-default, service-default, webmvc | 표본 · 사용자 조회 구분, 기간 수정 계약 보완 | 3/2/3/2 | 11/0 |
| service-default | [DefaultAmRoleSubjectService.java:100](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java#L100) | service, persistence, CM cache/event, HR·Share inter → 서버 | 상세 · 등록과 수정 규칙 보완 | 2/2/2/2 | 21/14 |
| webmvc | build.gradle 28~31행 조립 | service, CM data/webmvc → 서버 | 선언 전수 · 양호, 업무 Java 책임 없음 | N/A/3/3/3 | 0/0 |

## 문서 대조와 대표 구현

| 문서·규칙 | 구현과 참고 패턴 | 판정 · 정비 방향 |
|---|---|---|
| [domains.md:125](../../../../../../../docs/reference/graphql/domains.md#L125) 역할 조회 및 docs/modules/now-am.md | [AmRoleQueryGqlController.java:25](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmRoleQueryGqlController.java#L25) → [DefaultAmRoleGqlService.java:22](../../../../../../../now-am/now-am-graphql-service-default/src/main/java/com/nowone/am/graphql/service/impl/DefaultAmRoleGqlService.java#L22) → [DefaultAmRoleService.java:33](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleService.java#L33) → [AmRoleRepository.java:22](../../../../../../../now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmRoleRepository.java#L22) → [AmRoleJPAdapterRepository.java:35](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleJPAdapterRepository.java#L35) | 일치. 일반 조회의 위임과 변환 위치를 참고한다. 사용자 전용 조회 108행은 별도 경로다. AM 내부 SDL 사본은 찾지 못했다 |
| docs/specs/now-am/GLOSSARY.md · FR-AM-009 | [DefaultAmPermHashService.java:96](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermHashService.java#L96) TreeSet 정렬·중복 제거 후 기존 해시 우선 조회, 신규 시 목록과 함께 저장 | 단일 요청 일치. 동시 요청까지 보장하는 예로 쓰지 않는다 |
| [am.dbml:79](../../../../../../../docs/db/dbml/am.dbml#L79) · FR-AM-006·007 | [AmRoleSubjectEntity.java:38](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmRoleSubjectEntity.java#L38) 유일 키 3열 일치, 역할-퍼미션의 기간은 아래 차이 | 부분 일치. DBML과 실제 지원 기능 구분 |
| docs/specs/now-am/03-Architecture.md 3·115행 | 제안 상태의 종료 배타 조건과 [db.query.common.xml:158](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml#L158) 종료 포함 비교 | 부분 일치. 경계값 합의 후 문서와 테스트를 맞춘다 |
| 공통 WebUI 역할 대상 조회 | [am.rolesubject.gql.query.js:14](../../../../../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/am/am.rolesubject.gql.query.js#L14) 기간 두 필드와 [am.rolesubject.graphqls:13](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.rolesubject.graphqls#L13) 대응 | 표본 일치. 실제 화면 전송값·기능 폐기 이력 미확인 |

## 자체 발견과 개선 계획

### [F-03-007] 구현 완료로 표시한 역할 매핑 필드가 현재 계약과 다르다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | F·K · 통합 결함(문서) |
| 원인 → 영향 | now-am 현행 요구사항 → cmm·GraphQL·JPA 소비자 |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 정적 확인 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P1 · OPEN |

- **근거와 기대**　[permission-requirements.md:25](../../../../../../../docs/specs/now-am/permission-requirements.md#L25) 및 225~226행은 두 매핑 모두 기간과 사용 여부를 구현한 것으로 설명한다.
- **실제와 영향**　[am.roleperm.graphqls:18](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.roleperm.graphqls#L18) → [AmRolePerm.java:121](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmRolePerm.java#L121) → [AmRolePermEntity.java:37](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmRolePermEntity.java#L37) 및 [am.dbml:107](../../../../../../../docs/db/dbml/am.dbml#L107)에는 매핑 기간과 useYn이 없다. [am.rolesubject.graphqls:21](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/am/am.rolesubject.graphqls#L21)에는 기간만 있다. 문서대로 클라이언트 입력을 만들면 SDL과 맞지 않는다.
- **반대 근거와 복제**　역할 자체 상태나 대상 기간으로 일부 정책은 표현할 수 있다. 개별 연결의 필드와 구분하지 않으면 새 폼에도 같은 차이가 생긴다.
- **최소 개선·완료 검증**　역문서화한 표를 먼저 현행화하고 신규 기능 여부는 별도 결정한다. 두 입력·출력과 DTO·DBML의 필드 대조 및 예제 스키마 검증으로 확인한다.

### [F-03-008] 역할 대상 기간의 한쪽만 수정하면 반대쪽이 기본값으로 바뀐다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | B·K · 자체 동작 확인, 부분 수정 계약 검증 공백 |
| 원인 → 영향 | service-default → GraphQL 변경·JPA·역할 조회 |
| 심각도 · 확신도 · 확인 상태 | High(잠재) · 높음(대입) · 정적 확인, 업무 의도 추가 검증 필요 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P1 · RECHECK |

- **기대와 근거**　[AmRoleSubjectMutationGqlController.java:32](../../../../../../../now-am/now-am-graphql-service-default-controller/src/main/java/com/nowone/am/graphql/controller/AmRoleSubjectMutationGqlController.java#L32) → [AmRoleSubject.java:165](../../../../../../../now-am/now-am-cmm/src/main/java/com/nowone/am/cmm/dto/AmRoleSubject.java#L165) → [DefaultAmRoleSubjectService.java:122](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java#L122). 기간을 부분 수정할 수 있다면 생략한 값은 보존하고 최종 기간을 검사해야 한다.
- **실제와 영향**　두 값 모두 없으면 유지한다. 하나만 오면 64~84행의 등록용 정규화가 빠진 쪽을 [CmConst.java:234](../../../../../../../now-cm/now-cm-cmm/src/main/java/com/nowone/cm/constant/CmConst.java#L234)의 시작 또는 종료 기본값으로 채운다. [AmRoleSubjectJPAdapterRepository.java:113](../../../../../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java#L113)에서 양쪽을 반영한다. 기존 유한 기간이 의도보다 길어질 수 있다.
- **보완과 복제**　두 값이 함께 오면 순서를 검사한다. 양 끝을 항상 보낸다는 계약은 확인하지 못했다. 등록용 함수를 그대로 재사용하면 같은 문제가 반복된다.
- **최소 개선·완료 검증**　부분 수정이면 기존 값과 먼저 합치고, 쌍 입력 정책이면 한쪽 입력을 거절한다. 둘 다 생략·각 한쪽·양쪽·역전·종료 0에 대해 저장 후 재조회와 거절 시 무변경을 검사한다.

## 의존 위험·변경 시나리오와 인계

| 원인 · ID | 직접 영향 → 간접 영향 | 보완 · 필요한 회귀 |
|---|---|---|
| 서버 조립 F-02-002 · 계약 F-02-008 | 기간 필드 변경 시 SDL → Input·DTO → 서비스 → JPA → 권한 SQL과 UI·캐시 | webmvc가 조립 역할만 맡는다. 기존 nullable 호출과 저장 데이터 재조회, 이전 버전으로 복귀 시 값 보존 확인 |
| 공통 생성기 [F-06-001](../../projects/now-cm/06-ai-reference.md) | [DefaultAmRoleSubjectService.java:36](../../../../../../../now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java#L36) repository 명명 → 신규 서비스 복제 | 타입 주입은 유지된다. 신규 코드에서 주입 이름을 검사한다 |
| 서버·공통 JPA F-02-005·006 | 회사 문맥과 스키마 선택 → AM 조회 | 회사 열을 추가하지 않는다. 04에서 적용 프로필을 구분한다 |

**실행 기록**　git status·diff, Graphify query·path·explain, rg와 행별 원문 대조, 파일 집계를 실시했다. 그래프의 검사기→모델 방향 경로 검색은 결과가 없어 원본을 우선했다. 빌드·테스트·생성은 미실행이다. 평가 기록만 변경해 그래프 갱신을 생략했다.

**후속 전달**　04는 직접 부여 기간의 저장·조회, 이벤트 발행과 감사 필드를 확인한다. 05는 위 P1 두 건의 검출 능력을, 06은 조회 위임과 직접 유지하는 매핑의 참고 범위를 구분한다.
