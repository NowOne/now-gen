# Stage 02. 아키텍처 및 공통 기반 평가 결과

| 항목 | 내용 |
|---|---|
| 평가 회차 | 2026-12-02 |
| 평가 단계 | 02 (아키텍처 및 공통 기반) |
| 평가 대상 | 전체 저장소 (`all`) |
| 평가 일시 | 2026-12-02 |
| 기준 브랜치 | `local/devel` (Stage 01 기준 `devel`과 소스 동일) |
| 기준 커밋 | `ef23da5e5ee357f74dd2afdd50b27d3b98798499` — Stage 01 기준 `7aa7e4eb` 대비 차이는 평가 보고서 파일 2건 추가뿐, **소스·설정 완전 동일** (`git diff --stat` 확인) |
| 작업 트리 상태 | 클린 (미커밋 변경 0건, 단일 Worktree `/Users/nowone/nowworks/now-msa`) |
| 검토 수준 | 전수 검색(184개 build.gradle 의존성 그래프 기계 파싱·순환 탐색, now-cm→도메인 역방향 의존, `@Deprecated`·`javax.`·`@Conditional`·`@Profile` 전수) + 상세 검토(대표 호출 흐름 2도메인 전 체인, inter 호출 3건, 실행 서버 조립) + 표본 검토(DTO·서비스 사용처, 컨트롤러 3~4개). 빌드·테스트 미실행 |
| 평가 상태 | COMPLETED |
| 주요 발견 ID | F-02-001 ~ F-02-009 (신규), F-01-002 추가 사례 확인 |

---

## 1. 단계 종합 결론

1. **순환 의존 0건(전수 확인 — Stage 01 오탐 해소).** 184개 build.gradle을 기계 파싱해 DFS 순환 탐지를 수행한 결과 순환이 없다. `now-login-graphql-service-default → :now-inter:common → now-login-cmm`은 순환이 아니라 단방향 체인이며, 역방향 간선이 존재하지 않는다. 저장소가 순환으로 컴파일 불가 상태라는 추론은 성립하지 않는다.
2. **계층 분리·의존성 역전이 실제로 성립한다.** `-service`는 `-persistence` 계약만 알고(`now-cms/now-cms-service/build.gradle`), `-persistence`는 JPA를 모른다(`now-cms/now-cms-persistence/build.gradle`). JPA 구현은 `-persistence-jpa` 어댑터(48개, 전수 확인)에만 존재한다. 도메인 간 호출은 전부 inter 계약을 경유하는 **in-process 로컬 Bean 호출**이며 REST 원격 호출은 0건 — now-msa는 MSA가 아니라 **모듈러 모놀리식** 구조이고, inter 계층은 향후 프로세스 분리를 위한 seam으로 기능한다.
3. **실질 아키텍처 부채는 순환이 아니라 허브 결합이다.** `now-inter:common`이 5개 도메인 `-cmm` + `share-inter`를 `api`로 재수출하고(`now-inter/common/build.gradle:42-48`), `common-impl`은 5개 도메인 `-inter`를 묶으며 도메인 전용 구현(`HrUserSolidCache` 등)을 포함한다. 게다가 `now-cms-service-default`는 이 허브를 **사용하지 않으면서**(cms 전체 `com.nowone.common` import 0건, 전수 확인) `api` 의존한다(`now-cms-service-default/build.gradle:36`).
4. **공통 프레임워크의 확장 비용은 낮고 계약 준수 일관성은 높다.** 도메인 서비스 구현은 `getRepository()` 1개 메서드만 강제 구현하고 CRUD 10종은 상속 기본구현을 사용한다(2개 도메인 상세 검토 + 생성기 템플릿 구조 일치 확인). 다만 구현체 선택은 프로필·조건부 등록이 아니라 **실행 서버의 수작업 빈 등록**(설정 클래스 15개 + 빈 구성 7개)이며, 인터페이스 Javadoc에 기술된 `${bean.*}` 이름 기반 교체 약속은 저장소 내 어디에서도 구현되지 않았다(전수 grep).
5. **기술 스택은 현대적이고 Deprecated 의존이 사실상 0이다.** 자체 `@Deprecated` 1건(의도적 보존), `javax.servlet/persistence/validation` 잔존 0건, `WebSecurityConfigurerAdapter`/`RestTemplate` 0건(전수 확인). 약점은 버전이 아니라 **관리 방식**이다 — Version Catalog 없이 ext{} 100여 항목 하드코딩(확인된 최소 7개 미사용), 공개 계약·스키마의 버전 관리 부재, ADR 메타데이터 부재.
6. **영역 점수: A 3 / L 3 / N 3.** 구조·계약·기술 기반은 AI 기준 코드베이스로서 목적에 적합하나, 허브 결합·죽은 자산·조립 수작업·검증 공백(멀티테넌트 전환 경로)이 제한적 개선 대상이다. P1 1건(F-02-006), P2 8건.

## 2. 평가 대상 및 검증 범위

- Stage 01 결과(`01-project-discovery.md` §4~§11)를 재사용했다. 프로젝트 목록·의존성 축·시스템 경계 조사를 반복하지 않았다.
- 대상: 전체 저장소의 의존성 구조, 공통 기반(`now-cm` 32개, `now-inter` 6개), 실행 서버(`now-admin-mvc-server`)의 조합 구조, 기술 스택 지속 가능성.
- 제외: `now-cm-gen/source/{bds-test,project_template,...}` 등 settings.gradle 미포함 샘플(Stage 01과 동일), 개별 업무 구현의 상세 품질(Stage 03), 보안 취약점 상세(Stage 04).
- 실행 제한 준수: 빌드·테스트·gradlew 태스크 미실행, GenTest 미실행, 소스·설정·기존 문서 변경 없음. Graphify(`graphify-out/`)는 A레인에서 탐색 보조로만 참고했고, 최종 근거는 전부 실제 파일 원문이다.
- 조사 방식: 읽기 전용 조사 레인 3개(A/L/N) 병렬 수행 후, 오케스트레이터가 보고서 채택 핵심 주장 6건을 직접 재검증했다(§13 실행 기록).

## 3. 확인된 강점

1. **의존 방향이 깨끗하다(전수).** now-cm → 업무 도메인 역방향 의존 0건(build.gradle 전수 + Java import 전수). 순환 0건(184개 프로젝트 그래프 DFS). 도메인 내부 체인은 `cmm → persistence(계약) ← persistence-jpa(JPA)`로 DIP가 성립한다.
2. **대표 호출 흐름이 도메인 간 일관된다(상세 검토 2도메인).**
   - now-hr `HrGroup`: `HrGroupQueryGqlController`(`@SchemaMapping` + DataLoader 배치) → `HrGroupGqlService`(위임) → `DefaultHrGroupService`(SearchParam 기반) → `HrGroupRepository`(JPA 모름) → `HrGroupJPAdapterRepository`(`AbstractTreeJPAAdapter`, 수기 DTO↔Entity 변환) → `HrGroupEntity`.
   - now-cms `CmsBoard`: 동일 6단 체인(`CmsBoardQueryGqlController` → … → `CmsBoardJPAdapterRepository` → `CmsBoardEntity`).
   - 변환 책임 위치가 일관된다: Input→DTO는 GraphQL 컨트롤러 계층, DTO↔Entity는 영속 어댑터(공통 폴백 `AbstractJPAAdapter.java:102-123` ModelMapper).
3. **도메인 간 호출이 계약을 경유한다(상세 검토 3건).** now-am → `now-hr-inter`(`DefaultAmRoleSubjectService.java:24,45,188,199`), now-am → `now-share-inter`(`AmEntityHashEventListener.java:32-103`), now-hr GraphQL → `now-share-inter`(코드 조회, `DefaultHrUserGqlService.java:26-65`). 구현체는 자기 도메인 서비스에 의존하고(`now-hr-inter-default` → `now-hr-service`) 서버가 조립한다.
4. **확장 부담이 낮다.** `AbstractCmService`는 `getRepository()` 1개만 강제 구현(`AbstractCmService.java:33`), 이벤트 리스너는 템플릿 메서드 기본 no-op(`AbstractEventListener.java:22`), 보안은 `AbstractSecurityConfig` 추상 + 서버 훅 2개(`SecurityConfig.java:99,106`).
5. **Deprecated·레거시 의존이 사실상 0이다(전수).** 자체 `@Deprecated` 1건(`HttpUrlConnService.java:510`, 의도적 보존), `javax.*`는 JDK 표준 패키지만, `WebSecurityConfigurerAdapter`·`RestTemplate`·`@MockBean` 0건, Security는 `SecurityFilterChain` + lambda DSL(`AbstractSecurityConfig.java:175-176,518-547`).
6. **멀티테넌트 기본 동작이 문서와 일치한다.** `CmConst.Tenant.NO_SCHEMA`(`CmConst.java:65-73`)일 때 `SchemaMultiTenantConnectionProvider`가 커넥션을 그대로 반환(`:66-73`) = 기본 단일 스키마. 테넌트 결정은 로그인 시점 `SecurityAuthenticationProvider.java:260`의 `setSchemaId`.
7. **생성 체계의 레이어 책임이 매뉴얼과 일치한다.** `AbstractMvcSourceGenerator.java:34-340`의 생성 레이어가 `source-generation-workflow.md:47-58` 표와 일치(전수 대조). `AbstractJPAAdapter`·`SearchParam` 규칙(`persistence-jpa-guide.md §4 Step1`)과 실제 코드가 일치하고 `TransactionTemplate` 사용은 전수 0건(서비스 계층 남용 없음).

## 4. 전체 아키텍처 평가 (§8.1)

| 항목 | 현재 구조 | 장점 | 비용 및 위험 | 판정 |
|---|---|---|---|---|
| 배포 단위 | 모듈러 모놀리식 단일 서버(`now-admin-mvc-server`가 전 도메인 구현체 조립, 빌드타임 와이어링) | 빌드·기동 단순, in-process 호출 지연 없음, 트랜잭션 경계 단순 | 도메인 추가·교체 시 서버 모듈 수정 필수(F-02-004), 독립 배포 불가 | 적합(단일 배포 정책이 명시적 AGENTS.md §1 목표와 긴장 — 의도 확인 권장) |
| 계약/구현 분리 | 엔티티당 6모듈 체인(`-cmm/-service/-service-default/-persistence/-persistence-jpa/-graphql-service*`) | DIP 실제 성립, 구현 교체·테스트 대상 주입 가능, 도메인 간 결합 차단 | 위임 통과층 다수(`AbstractGqlService` 전량 위임), 모듈 수 폭발(신규 도메인 11~13개) | 구조 유지 권장, 통과층 정리는 선택 |
| inter 허브 | `now-inter:common(-impl)`이 5도메인 `-cmm`·`-inter`를 `api` 재수출 | cross-domain 계약 단일 진입점, 향후 프로세스 분리 seam | 도메인 `-cmm` 변경 시 전파 재컴파일, 허브에 도메인 전용 구현 유입(F-02-001) | **개선 필요(api→implementation 전환 + 구현 이전)** |
| 멀티테넌트 | Hibernate 스키마 전환 인프라(`now-cm-multi-tenant`)+ 커스텀 `HibernatePropertiesCustomizer` | 기본 단일 스키마 동작 확인, 격리 코드가 도메인에 누출되지 않음 | 회사→스키마 매핑 미연결(빈 `schemaMap`), 전환 액션 주석 처리, yml 죽은 설정(F-02-005) | 구조는 적합, **전환 경로 완결 필요** |
| GraphQL SDL | 서버 리소스 `graphqlall/` 63파일 단일 위치, 도메인별 `extend type` 확장 | 스키마 SSOT 단일화 정책 명시, 깊이 제한 12(`GraphQlConfig.java:29-33`) | 4개 도메인 모듈에 구 사본 54개 잔존·발산(F-02-003), `@deprecated`/버전 필드 0(F-02-008) | SSOT 정책은 좋으나 사본·버전 관리 보완 필요 |
| WebUI | `now-cm-webui` webjar(템플릿 116 + nowjs 354파일, Java 0) + 서버 classpath 스캔 | 계층 분리(templates/pagejs/ui/info) 명확, 의존 추가만으로 적용 | nowjs 버전 3곳 하드코딩, 압축 파이프라인 주석(미사용), 1.0.0 죽은 참조(F-02-002/007) | 적합, 빌드 구성 정리 필요 |
| 버전 관리 | 루트 ext{} 하드코딩, BOM import 병존 | 전 모듈 버전 단일 지점 | Catalog 부재, 유령 버전 ≥7, BOM 우회 혼용, milestone 저장소 상시(F-02-007) | **개선 필요** |

## 5. 영역별 평가 (§8.2)

| 영역 | 점수 | 근거 | 발견 ID | 검증 한계 |
|---|---|---|---|---|
| A. 아키텍처 | 3 | 순환 0(전수), DIP 성립, inter 호출 계약 경유, 조립 규칙성 확인. 허브 결합·죽은 의존이 제한적 개선 대상 | F-02-001, F-02-002, F-02-003 | 런타임 빈 충돌·`classpath:` 와일드카드 해석 미실행 확인 |
| L. 공통 프레임워크 | 3 | now-cm 역방향 의존 0, 계약 준수 일관(2도메인+전수 어댑터), 확장 부담 1메서드. 조립 수작업 집중·자동구성 부재·테넌트 전환 미완이 보완 대상 | F-02-004, F-02-005, F-02-006 | 멀티테넌트 전환 경로는 정적 확인만(실행 확인 필요), 예외 처리기 적용 범위 표본 |
| N. 기술 지속 가능성 | 3 | 최신 스택(Boot 4.1.2/JDK 25/Gradle 9.1), Deprecated 0(전수), javax 잔존 0. 버전 관리 방식·계약 버전 관리·ADR 관행이 약점 | F-02-007, F-02-008, F-02-009 | Boot 4.1.2 milestone 저장소 실제 해석 미확인(빌드 미실행), Hibernate deprecated 목록 대조 미실행 |

점수 기준: 3 = 목적에 적합하며 제한적 개선 필요. 해당 없음 영역에 억지 점수 없음.

## 6. 공통 프로젝트별 평가 (§8.3)

| 프로젝트 | 주요 책임 | A | L | N | 핵심 강점 | 주요 위험 |
|---|---|---|---|---|---|---|
| `now-cm-cmm` | 순수 기반 DTO/컨텍스트/예외/상수 | 3 | 4 | 4 | 프레임워크 무의존, 전 도메인 소비 | 중첩 모델 홀더 패턴(Event/Id/DTO/Input/... 한 클래스)이 3책임 겸용 |
| `now-cm-data(-jpa)` | SearchParam/AbstractJPAAdapter | 3 | 4 | 3 | 매뉴얼-코드 일치, 동적 조회 표준 | 서비스·어댑터 양측 `@Transactional` 이중 경계(동작 정상, 경계 분산) |
| `now-cm-service` | 서비스 계약+CRUD 템플릿 | 4 | 4 | 3 | 강제 구현 1메서드, 도메인 일관 적용 | `${bean.*}` Javadoc 교체 약속 미구현(F-02-004) |
| `now-cm-webmvc-boot` | 추상 구성 묶음+전역 예외 핸들러 추상 | 3 | 3 | 3 | 자동구성 대신 추상 상속으로 서버 통제 확보 | 소비 서버가 예외 처리기·빈을 수작업 등록해야 함(F-02-004) |
| `now-cm-multi-tenant` | 스키마 테넌트 인프라 | 3 | 2 | 3 | 기본 단일 스키마 동작 일치, 도메인 누출 없음 | 회사→스키마 매핑 미연결·yml 죽은 설정(F-02-005) |
| `now-cm-gen` | DBML→소스 생성기 | 2 | 3 | 2 | 레이어 책임 매뉴얼 일치, 생성 헤더 관행 | 도메인 지식 템플릿 내장, 안전장치 부재·문서 불일치(F-02-009) |
| `now-cm-webui` | 템플릿+nowjs webjar(Java 0) | 3 | 3 | 2 | 계층 분리 명확, webjar 배포 단순 | nowjs 버전 3곳 하드코딩·압축 파이프라인 미사용(F-02-002, F-02-007) |
| `now-cm-restclient-service` | REST 저장소 어댑터 추상 | 2 | 2 | 3 | 교체 가능성 타입 증거(`AbstractTreeRestRepository`) | 라이브 소비자 0(死藏), 계약 메서드가 SearchParam DSL에 고정(F-02-002) |
| `now-inter:common` | cross-domain 계약 허브 | 2 | 2 | 3 | 계약 단일 진입점 | 5도메인 `-cmm` api 재수출, 도메인 DTO 직접 참조(F-02-001) |
| `now-inter:common-impl` | inter 기본 구현 | 2 | 2 | 3 | 캐시·이력 기본 구현 제공 | 도메인 전용 구현 포함, 자체 AGENTS.md 안티패턴 부분 위반(F-02-001) |
| `now-inter:web-common(-impl)` | 공통 웹 계약/구현 | 2 | 2 | 3 | web-common-impl의 로그인 액션 표준 | `web-common` 소스 0(빈 모듈, F-02-002) |
| `now-inter:security-impl` | 보안 추상 베이스+컴포넌트 17종 | 3 | 3 | 3 | lambda DSL, 세션·핸들러 구조 정돈 | 보안 상세는 Stage 04 위임 |
| `now-admin-mvc-server` | 유일 실행·배포 서버 | 3 | 2 | 2 | 조립 규칙성(도메인별 동일 5종), 계약은 전이 의존만 | 수작업 조립 집중, 프로필 test만, yml 죽은 설정(F-02-004, F-02-005) |

## 7. 공통 기능 분류 (§8.4)

| 기능 | 제공 프로젝트 | 소비 프로젝트 | 분류 | 적용 조건 |
|---|---|---|---|---|
| DTO/컨텍스트/예외/상수 기반 | now-cm-cmm | 전 도메인 | 안정 기반 | — |
| 동적 조회(SearchParam/PageResult) | now-cm-data | 전 도메인 persistence·service | 안정 기반 | 파생 쿼리 대신 SearchParam 우선(AGENTS.md §5-7) |
| JPA 어댑터 템플릿 | now-cm-data-jpa | 48개 도메인 어댑터 | 안정 기반 | 수기 DTO↔Entity 변환 작성 의무 |
| 서비스 CRUD 템플릿 | now-cm-service | 전 도메인 service-default | 안정 기반 | `getRepository()` 구현, 필요 시 `add/edit/remove` 재정의 |
| 이벤트 발행/수신 | now-cm-event(-spring) | am/cms/hr 리스너 | 안정 기반 | AFTER_COMMIT+`@Async` 패턴 준수(hr 표본) |
| 캐시/검증/암호화/패스워드 | now-cm-{cache,validator,crypto*,passwd} | 도메인·서버 | 안정 기반 | — |
| WebUI webjar | now-cm-webui | 서버 1곳 | 안정 기반 | nowjs 버전은 3곳 하드코딩(F-02-007) |
| 멀티테넌트 스키마 인프라 | now-cm-multi-tenant | 서버 JpaConfig | 제한 조건 필요 | 기본 단일 스키마만 검증됨, 전환 경로 미완(F-02-005) |
| GraphQL 컨트롤러/인터셉터 | now-cm-graphql(-controller) | 전 도메인 컨트롤러 | 제한 조건 필요 | SDL SSOT는 서버 `graphqlall/`만(사본 금지, F-02-003) |
| Action/HttpAction 실행 | now-cm-{action,http-service,webmvc} | 서버 CmActionConfig | 제한 조건 필요 | 빈 등록은 서버 수작업(F-02-004) |
| 예외 처리기 추상 | now-cm-webmvc-boot | 서버 GlobalError*Handler | 제한 조건 필요 | `@RestControllerAdvice` 패키지 한정 일치 여부 Stage 03 확인 |
| inter 공통 계약 | now-inter:common(-impl) | 8개 모듈 | 개선 필요 | 신규 도메인 추가 시 허브 수정 필수(F-02-001) |
| REST 저장소 어댑터 | now-cm-restclient-service | 0(템플릿만) | 개선 필요 | 존치/삭제 결정 필요(F-02-002) |
| 도메인 -webmvc 모듈(8개 빈 껍데기) | 각 도메인 | 없음 | 사용 제한 | 새 코드를 여기 넣지 말 것 — 실제 조립은 서버 bean config(F-02-002/004) |
| 비예외 도메인 DTO compOid | am/hr/share/cms -cmm | 도메인 내부·서버 | 사용 제한 | 신규 구현에서 복제 금지(F-02-006) |
| 수작업 빈 조립(`config/bean/*BeanConfig`) | now-admin-mvc-server | — | 사용 제한 | 다른 서버 재사용 시 통째로 복제됨(F-02-004) |

## 8. 계약 및 구현 호환성 (§8.5)

| 계약 | 구현체 | 교체 가능성 | 확인된 차이 | 검증 한계 |
|---|---|---|---|---|
| `CmService`/`CmTreeService`(도메인 -service) | 도메인 service-default 1종씩(전수) | 타입상 열림, 실제 교체 사례 0. `${bean.*}` 이름 교체 약속은 미구현 | 교체는 build.gradle 수준에서만 가능 | 외부 프로파일의 `${bean.*}` 사용 여부 미확인 |
| `CmRepository`(도메인 -persistence) | JPA 어댑터 48개(전수) + restclient 추상 골격 3개(구현체 0) | JPA 외 구현 부재. 계약 메서드가 SearchParam·PageResult에 고정되어 원격 어댑터 구현 난이도 높음 | "교체 가능"보다 "테스트 대상 주입 가능"이 현실적 이점(도메인 테스트가 -persistence-jpa를 testImplementation으로 결합해 통합 검증) | REST 어댑터 실동작 미검증 |
| `GqlService`(도메인 -graphql-service) | graphql-service-default, `AbstractGqlService` 전량 위임 | 통과층 — 교체 필요성 낮음 | 구현 100% 위임 다수(`DefaultHrGroupGqlService.java:37-50`) | — |
| inter 계약(도메인 -inter) | inter-default, 자기 도메인 서비스에 의존 | 프로세스 분리 시 inter 구현체 교체 지점으로 국소화 가능 | 전부 in-process 로컬 Bean 호출, REST 0건 | now-cms-inter(-default)는 소비자 0 |
| 보안(`AbstractSecurityConfig`) | `SecurityConfig`(서버 1곳) | 서버별 훅 2개(`addPermitAllUrls`/`getRoles`) | 세션 기반(JSESSIONID) | filter chain·CSRF/CORS 상세는 Stage 04 |
| 멀티테넌트(resolver/provider) | Bean 1종씩, `HibernatePropertiesCustomizer`가 최종 주입 | — | yml 값 오기(Resolver 클래스명 지정)는 customizer가 덮어써 무해하나 죽은 설정 | 부팅 시 실제 적용 값 실행 확인 필요 |
| HTTP Action(`CmActionRegistry`) | 서버 `CmActionConfig` 수작업 등록 | — | 자동구성 아님 | — |

## 9. 위험 전파 (§8.6)

| 발견 ID | 원인 프로젝트 | 영향 프로젝트 | 전달 경로 |
|---|---|---|---|
| F-02-001 | now-inter:common(-impl) | 전 도메인(`api` 의존 모듈), 신규 도메인 | api 재수출 → 컴파일 클래스패스 전파, 신규 도메인 추가 시 허브 수정 강제 |
| F-02-002 | now-cms-service-default, now-cms-inter, now-cm-restclient-service, 각 도메인 -webmvc | AI·개발자의 구조 인식, 빌드 그래프 | 죽은 의존·빈 모듈이 "필요한 계층"으로 오인되어 신규 도메인에 복제 |
| F-02-003 | login/share/corp/ct -graphql-service | 해당 도메인 수정자, GraphQL 스키마 SSOT 신뢰성 | 로드되지 않는 사본 편집 → 반영 안 되는 변경(사일런트 실패) |
| F-02-004 | now-admin-mvc-server | 신규 서버·신규 도메인 추가 작업 전체 | 수작업 조립 패턴이 유일한 확장 경로로 복제 |
| F-02-005 | now-admin-mvc-server(JpaConfig·yml) | 회사(테넌트) 전환 기능 예상 사용자 | 전환 요청 시 매핑 부재로 기본 스키마 유지(잠재) |
| F-02-006 | am/hr/share/cms -cmm DTO·Input | 신규 도메인 DTO 설계, cms 후속 구현 | 대표 도메인 DTO 복제로 compOid 패턴 확산 |
| F-02-007 | 루트 build.gradle | 전 모듈 빌드 | 버전 충돌 시 원인 추적 비용, 유령 버전 오판 |
| F-02-008 | graphqlall/, dbml-gen-baseline.json, -entity-schema 3쌍 | 스키마·엔티티 계약 사용자(AI 포함) | 버전 관리 부재로 파괴적 스키마 변경이 무경고로 반영 |
| F-02-009 | now-cm-gen(GenTest·매뉴얼) | 소스 생성 워크플로우 사용 전체 | 매뉴얼 불일치로 안전성 근거가 잘못 전달, 무가드 테스트 우선 실행 |

## 10. 주요 발견

이 단계의 발견은 구조·공통 기반 수준이다. 개별 업무 구현 품질은 Stage 03, 보안 상세는 Stage 04로 전달한다.

### [F-02-001] now-inter:common(-impl) 허브 결합 — 도메인 중립 계약을 초월한 집계 모듈

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | A, L |
| 발견 유형 | 통합 결함 + 프로젝트 규칙 위반(자체 AGENTS.md 안티패턴 부분 위반) |
| 원인 프로젝트 | `now-inter:common`, `now-inter:common-impl` |
| 영향 프로젝트 | `api` 의존 전 도메인 모듈, 신규 도메인 추가 작업 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — 신규 도메인 추가·cross-domain 기능 작성 시 이 허브 경유가 표준 패턴으로 복제됨 |
| 개선 우선순위 | P2 |

- 관련 파일: `now-inter/common/build.gradle:42-48`(5도메인 `-cmm`+`share-inter` `api`), `now-inter/common-impl/build.gradle:46-50`(5도메인 `-inter` `api`), `now-inter/common/src/main/java/com/nowone/common/inter/UserInfoInterService.java:4`(`HrUser` import), `now-inter/common-impl/.../HrUserSolidCache.java:5`, `CtClientSolidCache`, `CorpCompanySolidCache`, `DefaultEventHistoryService.java:10-11`, `now-inter/AGENTS.md:38-42`(안티패턴 선언).
- 기대 동작: "cross-service communication 계약 + default 구현"(`now-inter/AGENTS.md:5-7`) — 도메인 로직·도메인 전용 구현을 포함하지 않아야 함.
- 실제 동작: common이 도메인 DTO를 직접 import하고, common-impl이 도메인 전용 캐시·이벤트 이력 구현을 보유한다. 안티패턴으로 선언된 "도메인 로직 금지"가 부분 위반된다(JPA 엔티티는 없음).
- 발생 조건 및 영향: 도메인 `-cmm`·`-inter` 변경 시 허브 재컴파일; `api` 재수출로 소비 모듈(예: `now-cms-service-default/build.gradle:36`)의 클래스패스에 비사용 도메인 DTO 5종이 유입.
- 반대 근거 및 보완 장치: `security-impl`은 도메인 직접 의존 없이 common 계약만 경유(`build.gradle:37-38`); 허브 경유가 아니면 도메인 간 DTO 참조가 더 흩어질 수 있어 허브 자체는 설계 선택으로 정당화 가능.
- AI 복제 영향: 현재는 cms의 죽은 `api` 의존처럼 무의미한 결합만 복제; 향후 도메인 추가 시 "inter 수정 필수"가 확장 비용으로 누적.
- 최소 개선안: ① 불가피한 재수출만 `api`로 남기고 나머지 `implementation` 전환, ② `HrUserSolidCache` 등 도메인 전용 구현을 `now-inter:common-impl`에서 해당 도메인 또는 서버 조립부로 이동, ③ `now-inter/AGENTS.md`에 허브의 실제 역할(집계 계층)과 추가 규칙을 명시해 문서-현실 일치 회복.
- 완료 검증: `now-inter:common`의 `api` 의존이 실사용 목록과 1:1; common-impl에 타 도메인 `*.DTO` import 0건; AGENTS.md 안티패턴 문단과 코드 전수 일치.

### [F-02-002] 죽은 의존·죽은 자산 다수 — 실사용 0인 계약·모듈·구성

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | A, L |
| 발견 유형 | 기술 부채(자체 결함, 동작 영향 0) |
| 원인 프로젝트 | `now-cms-service-default`, `now-cms-inter(-default)`, `now-cm-restclient-service`, 각 도메인 `-webmvc` 8개, `now-inter:web-common`, `now-cm-webui`(빌드 구성) |
| 영향 프로젝트 | 빌드 그래프 전체, AI·개발자의 구조 인식 |
| 심각도 | Low~Medium(누적 유지보수 비용) |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인(전수) |
| AI 복제 위험도 | R2 — "필요한 계층"으로 오인되어 신규 도메인에 빈 모듈·미사용 의존이 복제될 수 있음 |
| 개선 우선순위 | P2 |

- 관련 파일: `now-cms-service-default/build.gradle:36`(`:now-inter:common` api — cms 전체 `com.nowone.common` import 0건, 전수 확인), `DefaultAmPermSubjectCondGqlService.java:27,32,36`(주입 후 사용 0건), `settings.gradle:144-145`(now-cms-inter 포함, 자기 모듈 밖 `com.nowone.cms.inter` import 0건·서버 조립 미포함 `build.gradle:141-145`), `now-cm-restclient-service`(라이브 소비자 0 — 참조는 settings 미포함 gen 템플릿 12곳뿐), 도메인 `-webmvc` 8개·`now-inter/web-common`(`src/main` 부재, 오케스트레이터 직접 확인), `now-cm-webui/build.gradle`(nowjs `1.0.0` 죽은 참조·closure 압축 태스크 주석).
- 기대 동작: 선언된 의존·모듈은 실사용되거나, 의도(자리표시자·향후 계획)가 문서화되어야 한다.
- 실제 동작: 위 전부가 빌드에 포함되지만 소비·실행 근거가 없다.
- 발생 조건 및 영향: 컴파일 클래스패스 비대화, 신규 도메인 템플릿 복제 시 불필요 계층 확산, `now-cm-gen/source/*` 샘플과 함께 "동작하는 구조"로 오인할 위험.
- 반대 근거 및 보완 장치: `now-cm-restclient-service`는 교체 가능성의 타입 설계 증거로서 존치 가치 논쟁 여지; `-webmvc` 빈 모듈은 "도메인별 webmvc 자리" 표준 구조 유지 목적일 수 있음(의도 확인 필요).
- AI 복제 영향: 현재 영향 낮음(동작 무관), 신규 도메인 생성 시 gen 템플릿이 이 구조를 그대로 복제하므로 누적 확산.
- 최소 개선안: ① cms의 `:now-inter:common` 의존 제거, ② 미사용 주입 제거, ③ `now-cms-inter(-default)`·`restclient-service`·빈 `-webmvc` 모듈의 존치/삭제를 작업지시자 결정 후 문서화, ④ webui 빌드 스크립트의 죽은 참조 정리.
- 완료 검증: 각 항목 제거 또는 의도 문서화 후 빌드·테스트 변화 없음 확인(승인된 최소 검증 시).

### [F-02-003] 도메인 모듈 내 구 GraphQL 스키마 사본 54개 잔존·내용 발산

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | A, F |
| 발견 유형 | 기술 부채 + 검증 공백(AI 오 편집 위험) |
| 원인 프로젝트 | `now-login-graphql-service`(14), `now-share-graphql-service`(16), `now-corp-graphql-service`(16), `now-ct-graphql-service`(8) |
| 영향 프로젝트 | 해당 도메인 수정자, GraphQL 스키마 SSOT 운영 |
| 심각도 | Medium |
| 확신도 | 높음(잔존·발산 사실) / 발산 전체 범위는 표본 1파일 대조 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — AI가 도메인 모듈의 "가까운" 스키마 사본을 수정해 반영 안 되는 변경을 만들 수 있음 |
| 개선 우선순위 | P2 |

- 관련 파일: `now-login/now-login-graphql-service/src/main/resources/graphql/`(14 graphqls, 오케스트레이터 실측) 외 3모듈, `application.yml:34`(`schema.locations: classpath:graphqlall/**/, classpath:graphqlcstm/**/`), 발산 표본: 모듈 사본 `mvc.LoginAlk.graphqls`에는 `itemStatus` 없음 vs 서버 `login/login.alk.graphqls`에는 존재.
- 기대 동작: 스키마 SSOT는 서버 `graphqlall/` 단일(빌드 파일 주석이 정책 명시).
- 실제 동작: 4개 도메인 모듈이 로드되지 않는 사본을 보유하고 내용이 이미 발산했다.
- 발생 조건 및 영향: 도메인 모듈 사본을 수정해도 런타임 스키마에 반영되지 않는 사일런트 실패; schema drifting으로 신규 도메인 작성자가 잘못된 필드 정의를 참조.
- 반대 근거 및 보완 장치: `classpath:`(단일 루트) 와일드카드 해석 특성상 사본 로드 가능성은 런타임 확인 필요(§11-1). 로드된다면 오히려 중복 정의 충돌 위험.
- AI 복제 영향: 신규 도메인 생성 시 모듈별 스키마 사본을 "정상 구조"로 복제할 가능성.
- 최소 개선안: 4개 모듈의 `resources/graphql/` 제거(또는 서버 SSOT로 싱크 후 제거 정책 문서화).
- 완료 검증: 도메인 모듈에 `.graphqls` 0건, 서버 스키마 로드 로그 변화 없음.

### [F-02-004] 실행 서버 조립이 수작업에 집중 — 자동구성·조건부 선택 부재, 문서화된 빈 이름 라우팅 미구현

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | A, L |
| 발견 유형 | 기술 부채(확장 비용) + 문서-구현 불일치(Javadoc 약속) |
| 원인 프로젝트 | `now-mvc-server/now-admin-mvc-server` |
| 영향 프로젝트 | 신규 서버·신규 도메인 추가 작업 전체 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인(전수: `@Conditional*`·`@Profile` 활성 0건) |
| AI 복제 위험도 | R3 — 조립 방식이 유일 확장 경로라 신규 서버/도메인마다 복제됨 |
| 개선 우선순위 | P2 |

- 관련 파일: `now-mvc-server/.../config/*.java` 15개 + `config/bean/*BeanConfig.java` 7개, `now-cm/now-cm-webmvc-boot/.../AbstractRoutingConfigSupport.java:7`(`pickBean` 존재하나 도메인 BeanConfig에서만 사용, `AmBeanConfig.java:32-38` `@Value("${bean.am.rolesubject.repository:...}")`), 인터페이스 Javadoc `${bean.hr.group.service:defaultHrGroupService}` 패턴(`HrGroupService.java:18`, `HrGroupGqlService.java:20`, `HrGroupRepository.java:18`) — 해당 프로퍼티 키를 참조하는 Java/YAML/properties 전수 0건, `SnsConfig.java:15`(주석 처리된 `@ConditionalOnProperty`).
- 기대 동작: 계약 인터페이스에 명시된 이름 기반 구현 교체 약속이 동작하거나, 교체 방식이 문서로 명확해야 한다.
- 실제 동작: 구현체는 인터페이스당 정확히 1개, 주입은 타입 기반, 교체는 build.gradle 조립 변경으로만 가능. 프로필(`test` 1종)은 구현 선택과 무관.
- 발생 조건 및 영향: 구현 교체·새 환경 추가 시마다 서버 모듈 직접 수정. `@RestControllerAdvice(value="com.nowone.web.api")` 등 패키지 한정 조립의 누락·불일치가 런타임에 가정(Stage 03 확인 전달).
- 반대 근거 및 보완 장치: 수작업 조립은 "조립 규칙성"(도메인별 동일 5종 의존)으로 예측 가능하고, `pickBean` 기반 이름 라우팅이 부분 존재. 자동구성 부재는 명시적 통제라는 설계 선택일 수 있음(의도 확인 권장).
- AI 복제 영향: AGENTS.md §1 "도메인을 조합해 서비스를 구성" 목표를 AI가 해석할 때 서버 모듈 복제·수정이 유일 경로로 학습됨.
- 최소 개선안: ① Javadoc의 `${bean.*}` 약속을 실제 동작 방식(빌드타임 조립)으로 정정하거나 구현, ② 조립 체크리스트를 매뉴얼로 문서화, ③ (선택) 공통 BeanConfig 자동구성 전환은 별도 승인 작업으로 분리.
- 완료 검증: Javadoc-실제 주입 방식 일치; 조립 절차 문서 존재.

### [F-02-005] 멀티테넌트 스키마 전환 경로 미완결 — 빈 schemaMap·죽은 yml 설정·전환 액션 주석

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | L, (H — 무결성 관점 Stage 04 전달) |
| 발견 유형 | 검증 공백 + 구성 결함(죽은 설정) |
| 원인 프로젝트 | `now-admin-mvc-server`(JpaConfig·application.yml) |
| 영향 프로젝트 | 회사(테넌트) 전환 기능 예상 사용자, `now-cm-multi-tenant` 신뢰성 |
| 심각도 | Medium(잠재 — 전환 기능 미사용 상태 기준) |
| 확신도 | 높음(정적 사실) / 전환 미동작 추정은 중간 |
| 확인 상태 | 추가 검증 필요(런타임) |
| AI 복제 위험도 | R2 — 잘못된 yml 값(Resolver 클래스명 지정)이 다른 서버 구성에 복제될 수 있음 |
| 개선 우선순위 | P2 |

- 관련 파일: `application.yml:129-131`(`multi_tenancy: SCHEMA`, `multi_tenant_connection_provider: com.nowone.cm.tenant.SchemaCurrentTenantIdentifierResolver` — **Provider 자리에 Resolver 클래스명 오기**), `JpaConfig.java:24-52`(오케스트레이터 직접 확인: `HibernatePropertiesCustomizer`가 `:46-52`에서 올바른 `SchemaMultiTenantConnectionProvider` Bean으로 최종 덮어씀 — 기동 실패는 아니나 yml은 오해를 유발하는 죽은 설정), `JpaConfig.java:35`(`schemaMap = new HashMap<>()` 빈 맵 하드코딩 → 회사→스키마 매핑 미연결), `now-inter/web-admin-impl/.../DefaultChangeCompanyRestHttpAction.java:74`(회사 전환 액션 주석 처리), `SchemaCurrentTenantIdentifierResolver.java:38-47`(`CmRequestContext.getSchemaId()` 없으면 defaultSchema).
- 기대 동작: `docs/architecture/multi-tenant.md`의 회사→스키마 매핑 설계가 구성으로 연결되어 있어야 한다.
- 실제 동작: 매핑이 비어 있어 전환 요청 시 기본 스키마가 유지될 것으로 추정(정적). 전환 액션도 비활성.
- 발생 조건 및 영향: 기본 단일 스키마 동작은 정상(검증된 사실). 스키마 전환 필요 시점에 도입 비용이 재발생하고, yml만 보고 설정한 신규 서버는 오기 값을 복제.
- 반대 근거 및 보완 장치: 기본값이 단일 스키마(AGENTS.md §5 "기본 단일 스키마")로서 문서와 일치; 미완 결림은 "미사용 기능의 자리"일 수 있음(구현 예정 확인 필요 — README §6.2 작업지시자 확인 사항).
- AI 복제 영향: yml 오기·빈 맵 패턴이 신규 서버 JpaConfig 복제 시 그대로 확산.
- 최소 개선안: ① yml의 `multi_tenant_connection_provider` 값을 올바른 Provider 클래스로 정정하거나 프로그래밍 설정만 남기고 yml 키 제거, ② 빈 schemaMap에 매핑 출처(설정·저장소) 연결 또는 "미구현" 명시, ③ 회사 전환 액션의 상태(예정/보류) 문서화.
- 완료 검증: yml-코드 타입 일치; 스키마 전환 경로의 의도 문서화; (구현 시) 전환 실행 확인.

### [F-02-006] 비예외 도메인 DTO·Input의 compOid 잔재 — 엔티티·DBML 제거 후 생성 드리프트

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | L, F, (C/H — 격리 조건 여부 Stage 04 전달) |
| 발견 유형 | 프로젝트 규칙 위반 소지(AGENTS.md §5 comp_oid 금지) + 생성 드리프트 |
| 원인 프로젝트 | am/hr/share/cms 각 `-cmm` DTO·GraphQL Input |
| 영향 프로젝트 | 4개 도메인, 신규 도메인 DTO 설계 |
| 심각도 | Medium(잠재 — 행 단위 분리로 사용될 가능성은 미검증) |
| 확신도 | 높음(잔존 사실) / 위반 여부는 중간 |
| 확인 상태 | 정적 확인(잔존·전달 경로), 격리 조건 사용 여부는 추가 검증 필요 |
| AI 복제 위험도 | R3 — cms는 가장 성숙한 대표 도메인으로 AI 참조 빈도가 높고, Input→DTO 전달 패턴이 신규 도메인에 복제됨 |
| 개선 우선순위 | P1 |

- 관련 파일: `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsContent.java:229`(Input `toDTO()`가 `.compOid(compOid)` 전달 — 오케스트레이터 직접 확인), `now-hr-cmm/.../HrUser.java:326`, `HrGroup.java:201`, `HrGroupUser.java:210`, cms DTO compOid 관련 파일 10종(`CmsWebhook`, `CmsBoard`, `CmsRoute` 등), 사용처 `DefaultCmsContentService.java:146,448-461`(뮤테이션에서 서버가 결정해 리비전 DTO에 기록), `CmsContentMutationGqlController.java:85`(`actor.company()`→compOid).
- 기대 동작: AGENTS.md §5 — `comp_oid`는 예외 도메인(corp/ct/login)에만 두며, 비예외 도메인은 격리 조건이 아닌 업무 조건에도 사용하지 않는다. DBML에서 am/hr/share/cms의 comp_oid는 삭제되었다(`am.dbml:376`, `hr.dbml:279`, `share.dbml:696`, `cms.dbml:594`).
- 실제 동작: 비예외 4도메인의 JPA 엔티티에는 compOid 필드가 0건이지만(전수) DTO·Input 계층에는 잔존하며, cms는 뮤테이션 흐름에서 실제로 값을 전달·기록한다. 캐시 키 구분자 용도(`DefaultHrGroupInterService.java:137-145`)는 허용 범위에 해당.
- 발생 조건 및 영향: 현재 저장·조회에서 compOid가 행 분리 조건으로 쓰이는 증거는 확인되지 않았으나(엔티티에 컬럼 없음), DTO가 격리 조건처럼 보이는 상태로 남아 규칙 해석을 흐린다.
- 반대 근거 및 보완 장치: 엔티티·DBML 정렬은 완료 상태이므로 실질 데이터 무결성 영향은 없는 것으로 정적 확인됨; inter service 로컬 캐시 키 용도는 규칙이 명시 허용.
- AI 복제 영향: cms 패턴을 본 신규 도메인이 Input에 compOid를 포함 → 규칙 위반이 표준처럼 확산. 이것이 P1인 이유다.
- 최소 개선안: ① 비예외 도메인 DTO·Input·사용처에서 compOid 제거(생성기 재생성 전 매뉴얼 §5 정합 확인), ② 예외적 필요(소유 귀속 등)가 있으면 도메인 문서·ADR로 업무 조건임을 명시, ③ cms 리비전 귀속 필드 지위를 명확화.
- 완료 검증: 비예외 도메인 `compOid` 심볼 전수 0건(또는 문서화된 예외 목록과 1:1).

### [F-02-007] 버전 관리 구조 리스크 — Catalog 부재·유령 버전·BOM 혼용·저장소 정책

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | N |
| 발견 유형 | 기술 부채(누적 유지보수 비용) |
| 원인 프로젝트 | 저장소 루트(`build.gradle`, `settings.gradle`, `gradle.properties`, wrapper) |
| 영향 프로젝트 | 전 모듈 |
| 심각도 | Medium(누적) |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인(전수 나열·참조 대조) |
| AI 복제 위험도 | R2 — 신규 모듈·저장소 구성 시 하드코딩 패턴 복제 |
| 개선 우선순위 | P2 |

- 관련 파일: `build.gradle:125-270`(ext 100여 항목), 사용처 0 확인: `${graphqlJavaToolsVersion}`, `${graphqlBootVersion}`, `${embeddedRedisVersion}`, `${lettuceVersion}`, `${h2Version}`, `${queryDslVersion}`, `${springSecurityVersion}`(**graphql-java-tools는 ext 선언만 존재, 실사용 0 — 실제 GraphQL은 spring-graphql + extended-scalars**), `build.gradle:315-320`(BOM import) vs `now-corp-service-default/build.gradle:34-35`(BOM 외 별도 spring 버전 직접 지정), `settings.gradle:10-16`, `build.gradle:36-39`(milestone/snapshot 저장소 상시 포함), `gradle-wrapper.properties`(체크섬 없음), `build.gradle:1-7`, `settings.gradle:1-8`(Gradle 7.4.2 드리프트 주석), nowjs 버전 3곳 하드코딩(`now-cm-webui/build.gradle:74`, `SourceInfo.java`, `AbstractSourceGenTest.java`).
- 기대 동작: 버전은 단일 관리 수단(Catalog/BOM)으로 일원화되고 선언-사용이 일치해야 한다.
- 실제 동작: ext 하드코딩 + BOM 혼용 + 미사용 선언 + 죽은 주석 블록이 공존한다.
- 발생 조건 및 영향: 버전 충돌·업그레이드 시 원인 추적 비용 증가; 유령 선언이 실사용으로 오인; milestone 저장소 의존이 빌드 재현성을 제한(실제 해석 가능 여부는 빌드 미실행으로 미확인).
- 반대 근거 및 보완 장치: 단일 지점(루트) 관리라 전 모듈 일관성은 확보됨; 최신이 아님 자체는 본 평가에서 결함으로 삼지 않음(정적 확인된 관리 방식 문제만 기록).
- AI 복제 영향: 신규 모듈 build.gradle이 하드코딩 패턴을 따름.
- 최소 개선안: ① Version Catalog 또는 BOM 일원화 선택, ② 미사용 ext 7종+ 후보(`springBatchVersion` 등) 전수 대조 후 정리, ③ milestone 저장소를 필요 버전에 한정, ④ wrapper 체크섬 추가, ⑤ 7.4.2 주석·죽은 블록 정리, ⑥ nowjs 버전 단일 출처화.
- 완료 검증: ext 항목-사용처 1:1; Catalog/BOM 단일 출처; milestone 의존 제거 또는 근거 문서화.

### [F-02-008] 공개 계약·데이터 모델 버전 관리 부재 — SDL deprecated 0·baseline 신뢰 불가·고아 스키마 모듈

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | N, F |
| 발견 유형 | 검증 공백 + 기술 부채 |
| 원인 프로젝트 | `graphqlall/`(서버), `docs/db/dbml-gen-baseline.json`, corp/ct/login `-persistence-jpa-entity-schema` |
| 영향 프로젝트 | 스키마·엔티티 계약 사용자(AI 포함), 후속 도메인 작업 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인(전수) |
| AI 복제 위험도 | R2 — 버전 관리 없는 스키마 변경 패턴이 신규 도메인에 복제 |
| 개선 우선순위 | P2 |

- 관련 파일: `now-mvc-server/.../graphqlall/` 63파일(`@deprecated` 지시자 0건, 스키마 버전 필드 0건 — 전수), `application.yml:42-50`(`schema.printer.enabled`, graphiql 노출), `docs/db/dbml-gen-baseline.json`(변경 감지 캐시 — `aiworks/plans/2026_11/task_m100_104.md:100`이 스스로 "SSOT 사용 금지" 폐기 선언), `now-mvc-server/build.gradle:206-217`(주석 "CMS SSOT 단일 파일" vs 실제 `cms.*.graphqls` 14개), `-entity-schema` 3쌍(`settings.gradle:72-73,110-111,124-125` — 소비 모듈 0건, `now-corp-persistence-jpa/build.gradle:40`는 `-entity`만 의존), `sql/h2/db-schema.sql`(존재하나 `application.yml:103-104`에서 `schema-locations` 주석 — 미실행), init SQL 11개 중 4개 미참조(`application.yml:105-112`, flm/sync 관련 — F-01-004 연관).
- 기대 동작: 공개 GraphQL 계약과 데이터 모델은 변경 영향을 식별할 수 있는 버전 관리(지시자·이력·baseline 신뢰성)를 갖춰야 한다.
- 실제 동작: SDL에 폐기 표시·버전 수단이 없고, baseline은 폐기 선언 상태이며, 스키마 모듈 3쌍은 조립 그래프에서 고아다.
- 발생 조건 및 영향: 파괴적 스키마·DTO 변경이 무경고로 소비자(AI·WebUI nowjs gql)에 반영; 고아 모듈은 빌드에 포함되나 효과 0으로 오해 유발.
- 반대 근거 및 보완 장치: DBML이 데이터 SSOT로 존재하고 gen 파이프라인이 재생성 기반을 제공; schema 모듈은 멀티테넌트 확장 자리일 가능성(의도 확인 필요 — F-02-005와 동일한 작업지시자 확인 사항).
- AI 복제 영향: 신규 도메인 스키마 작성 시 버전 관리 없는 관행 복제.
- 최소 개선안: ① 폐기 예정 필드에 `@deprecated` 도입 규칙을 문서화, ② baseline 갱신 절차 정비(폐기 선언 상태 해소), ③ `-entity-schema` 존치/삭제 결정, ④ db-schema.sql·미참조 init SQL의 지위 정리, ⑤ build.gradle SSOT 주석 정정.
- 완료 검증: 스키마 변경 이력 규칙 문서 존재; baseline 신뢰 상태 명시; 고아 모듈 0 또는 의도 문서화.

### [F-02-009] GenTest 실행 통제가 문서에만 존재 — 무가드 81개·절대경로 하드코딩·매뉴얼-코드 불일치

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | N, M(AI 개발 환경), F |
| 발견 유형 | 검증 공백 + 프로젝트 문서 부정확 |
| 원인 프로젝트 | `now-cm-gen`(GenTest 81개), `docs/manual/source-generation-workflow.md` |
| 영향 프로젝트 | 소스 생성 워크플로우 사용 전체(AI 포함) |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인(전수 파일 수·가드 검색·save() 원문 확인) |
| AI 복제 위험도 | R3 — 소스 생성은 모든 신규 엔티티의 필수 경로로, 안전 근거가 잘못 전달되면 무가드 실행이 복제됨 |
| 개선 우선순위 | P2 |

- 관련 파일: `now-cm-gen/src/test/**/*GenTest.java` 81개(`@Disabled`/`@Tag`/조건부 가드 0건 — 전수), `AbstractSourceGenTest.java`(`getBasePath() → "/Users/nowone/nowworks"` 절대경로 하드코딩 — 매뉴얼 §7.2 "특정 개발자 절대경로 금지"와 충돌), `SourceInfo.java:280-298`(파일 존재 시 저장하지 않고 return — **매뉴얼 §84 "타임스탬프 백업 후 전체 덮어쓰기" 서술과 불일치**, git 이력 `59422893e`로 정정 확인), `ProjectGenerateService.java:315-354`(TRUNCATE 덮어쓰기 — 대상은 gen `source/` 샘플), `source-generation-workflow.md:60-67`(전체 test 금지 규정 — 문서 규정만 존재).
- 기대 동작: 위험한 테스트는 기술적 가드(@Tag 제외·조건부 skip)로 통제되고, 매뉴얼의 동작 서술은 코드와 일치해야 한다.
- 실제 동작: 통제가 문서 규정에만 의존한다. Stage 01이 인용한 "SourceInfo.save() 덮어쓰기" 근거는 현행 코드와 불일치한다(정정 필요 — 다만 `ProjectGenerateService` 경로의 덮어쓰기가 여전히 존재하므로 전체 test 금지 권장 자체는 유지 타당).
- 발생 조건 및 영향: `:now-cm-gen:test` 전체 실행 시 81개 생성 테스트가 전부 수행; 매뉴얼만 믿은 작업자·AI가 안전성을 과대평가하거나, 반대로 비근거 공포를 갖게 됨.
- 반대 근거 및 보완 장치: AGENTS.md §11·매뉴얼이 전체 test 금지를 명확히 규정 중(문서 통제는 존재); 절대경로는 개발 머신에서는 동작.
- AI 복제 영향: 신규 엔티티 GenTest 작성 시 무가드 패턴·절대경로가 표준으로 복제.
- 최소 개선안: ① GenTest에 태그·조건부 가드 도입(기본 비활성), ② `getBasePath()`를 설정/환경 변수 기반으로 변경, ③ 매뉴얼 §7.2·§84를 현행 코드에 맞게 정정(덮어쓰기 위험은 ProjectGenerateService 경로로 서술 정정), ④ 안전성 실태는 샌드박스 실행 검증으로 확정(§11-5).
- 완료 검증: 가드 적용 후 전체 `test` 실행이 소스를 변경하지 않음을 샌드박스에서 확인; 매뉴얼-코드 서술 일치.

### [F-01-002 추가 사례] 도메인 문서-실제 구성 불일치 (기존 발견 갱신, 신규 ID 없음)

F-01-002(문서-구현 불일치)와 동일 원인의 추가 인스턴스를 Stage 02에서 확인했다. 기존 ID를 유지하고 사례만 추가한다:

- `AGENTS.md §7`·README §3: 공통 GraphQL 스키마 위치를 `now-cm/now-cm-webmvc-boot/src/main/resources/graphqlall`로 기술 — 실제는 `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall`(63파일, 전수).
- `GLOSSARY-MAP.md`: `now-mvc-server/now-admin-mvc-msa-server`, `now-admin-ai-server` 참조 — 실존하지 않음(`now-admin-mvc-server`만 존재). nowjs 경로에서 `webjars` 세그먼트 누락.
- `now-mvc-server/build.gradle:206-217` 주석: "CMS SSOT는 `graphqlall/cms/cms.graphqls` 단일 파일" — 실제는 `cms.*.graphqls` 14개.
- `now-cm-gen/project_template/now-project/README.md:5-18`: `-persistence-rest(-controller)`, `-mvc` 접미어 나열 — 템플릿·settings에 해당 모듈 없음.
- `build.gradle:1-7`·`settings.gradle:1-8`: Gradle 7.4.2 드리프트 주석(실제 wrapper 9.1.0).
- `source-generation-workflow.md §84`: save() 동작 서술 불일치(F-02-009와 공유).

## 11. 추가 검증 필요 사항

| # | 항목 | 필요한 검증 | 담당 단계 |
|---|---|---|---|
| 1 | `classpath:graphqlall/**/`(≠`classpath*:`)의 실제 리소스 해석 범위 | 부팅 로그 `inspectSchemaMappings`(`GraphQlConfig.java:32`)로 도메인 모듈 사본 로드 여부 확인 | 05(승인 시 최소 기동) |
| 2 | 멀티테넌트 전환 경로 런타임 동작 | schemaMap·전환 액션 활성화 후 스키마 전환 실행 확인 | 04/05 |
| 3 | cms compOid가 행 분리 조건으로 쓰이는지 | 조회 경로·where 조건 전수 확인 | 04 |
| 4 | 도메인 JPA 레포지토리 파생 쿼리 남용 여부 | AGENTS.md §5-7 대비 전수 실측 | 03 |
| 5 | GenTest 전체 실행의 실제 부작용 | 샌드박스에서 실행 후 변경 파일 목록 캡처 | 05(별도 승인) |
| 6 | Boot 4.1.2 milestone 저장소 실제 해석 | 승인된 최소 빌드(`projects` 등) | 05(별도 승인) |
| 7 | `now-inter:common-impl` 캐시의 서버 수동 등록 여부 | `CacheConfig`·`*BeanConfig` 대조 | 03 |
| 8 | `@RestControllerAdvice(value="com.nowone.web.api")` 패키지 한정 일치 여부 | 실제 REST 컨트롤러 패키지 대조 | 03 |
| 9 | flm/sync·`-entity-schema`·`restclient-service` 존치 의도 | 작업지시자 확인 | — (README §6.4 지속) |

## 12. 개선 우선순위

| 우선순위 | 발견 | 요약 |
|---|---|---|
| P1 | F-02-006 | 비예외 도메인 DTO compOid 정리 또는 업무 조건 문서화 — 대표 도메인(cms) 복제 확산 전에 수행 |
| P2 | F-02-001 | now-inter 허브 api 재수출 축소·도메인 전용 구현 이전·AGENTS.md 정정 |
| P2 | F-02-002 | 죽은 의존·빈 모듈·죽은 빌드 구성 정리(존치 의도는 작업지시자 결정) |
| P2 | F-02-003 | 구 스키마 사본 54개 제거(SSOT 단일화) |
| P2 | F-02-004 | 빈 이름 라우팅 약속 정정·조립 절차 문서화 |
| P2 | F-02-005 | yml 오기 정정·schemaMap 연결 또는 미구현 명시 |
| P2 | F-02-007 | 버전 관리 일원화·유령 버전·저장소·wrapper 정리 |
| P2 | F-02-008 | 스키마 버전 관리 규칙·baseline·고아 모듈 정리 |
| P2 | F-02-009 | GenTest 가드·절대경로·매뉴얼 정정 |
| P3 | F-01-002 추가 사례 | 문서 경로·주석 정정(기존 P1 발견의 잔여 사례) |

## 13. 실행 기록

- 조사: 읽기 전용 정적 분석. 조사 레인 3개(A: 아키텍처·순환·호출 흐름, L: 공통 프레임워크, N: 기술 지속 가능성) 병렑 수행 — A레인은 184개 build.gradle을 파싱해 순환 탐지(DFS), L레인은 모듈 32개 책임·역방향 의존 전수 확인, N레인은 ext 버전·Deprecated·프로필 전수 확인.
- 오케스트레이터 직접 재검증 6건: ① `JpaConfig.java:24-52`·`application.yml:131` customizer 덮어쓰기 확인, ② 비예외 도메인 compOid DTO 잔재(cms/hr 원문), ③ 빈 `-webmvc` 8모듈 실측, ④ cms `com.nowone.common` import 0건 실측, ⑤ 구 스키마 사본 54개 graphqls 실측(14+16+16+8), ⑥ `DefaultCmsContentService.java:146,448-461` compOid 사용 성격 확인.
- 빌드·테스트: 미실행(실행 제한 준수).
- Graphify: `graphify-out/` 존재, A레인이 보조로만 참고. 최종 근거는 전부 실제 파일 원문.
- 발견 ID: F-02-001 ~ F-02-009 신규 발급. F-01-001~004와 중복 없음 확인(F-01-002는 추가 사례만 기록).
- 소스·설정·기존 문서 변경: 없음(평가 결과 파일만 생성·갱신).

## 14. 후속 평가 전달 정보 (§8.7)

- **세부 프로젝트가 따라야 할 공통 구조**: 6모듈 체인(`-cmm → -service(-default) → -persistence(-jpa) → -graphql-service(-default,-controller)`)과 DIP 원칙, `getRepository()` 1메서드 구현 패턴, SearchParam 기반 동적 조회, Input→DTO는 GraphQL 컨트롤러·DTO↔Entity는 영속 어댑터 변환 책임.
- **확인된 권장 패턴(AI 참조 기준)**: `now-hr` HrGroup 체인(컨트롤러→어댑터 전체), `DefaultAmRoleService`(계약 구현 최소 부담), `HrGroupEventListener`(AFTER_COMMIT+`@Async`+`REQUIRES_NEW`), `SecurityConfig`(추상 베이스+훅 2개), `AbstractGlobalRestExceptionHandler`(공통 응답 래핑).
- **사용을 제한할 공통 기능**: 도메인 `-webmvc` 빈 모듈에 코드 추가 금지(조립은 서버 bean config), `now-inter:common` 직접 확장 금지(계약만), 비예외 도메인 DTO compOid 복제 금지(F-02-006), 도메인 모듈 내 `.graphqls` 작성 금지(SSOT는 서버 `graphqlall/`), `now-cm-gen/source/*` 샘플을 실 구조로 오인 금지.
- **공통 발견 ID**: F-02-001~009 (+F-01-002 추가 사례).
- **보안 상세 검증 대상(Stage 04)**: 세션 기반 인증 체계, `H2 console web-allow-others: true`(`application.yml:153-159`), GraphQL 깊이 제한 12·graphiql 노출, `CmGraphQlCryptoInterceptor`·`CmRestCryptoResponseAdvice` 적용 범위, cms compOid 격리 조건 여부(F-02-006), gradle.properties 평문 자격증명(F-01-001 상세화).
- **테스트·계약 검증 대상(Stage 05)**: GenTest 가드·샌드박스 실행(F-02-009), `classpath:` 해석(F-02-003), 무부작용 빌드 태스크 승인·toolchain 확인, `now-inter:security-impl` bootJar 산출, 운영 프로필 부재(정적 확인 완료: Redis/SMTP/SSO 설정 0건 — 외부 배포 구성은 미확인).
- **문서 불일치 후보(Stage 03)**: F-01-002 추가 사례 목록(§10), `JpaConfig.java:31-32` TODO·`printStackTrace()` 코드 품질, `@RestControllerAdvice` 패키지 한정 일치, `now-inter:common-impl` 캐시 서버 등록 대조, 파생 쿼리 실측.
- **작업지시자 확인 필요**: flm/sync 구현 예정, `-entity-schema`·`restclient-service`·빈 `-webmvc` 존치 의도, 모듈러 모놀리식 단일 배포 정책이 AGENTS.md §1 "서비스 구성" 목표의 의도된 해석인지.
