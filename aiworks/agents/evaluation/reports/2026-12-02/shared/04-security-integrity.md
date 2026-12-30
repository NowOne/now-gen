# Stage 04. 공통 보안 및 데이터 무결성 평가 결과 (shared)

| 항목 | 내용 |
|---|---|
| 평가 회차 | 2026-12-02 |
| 평가 단계 | 04 (보안 및 데이터 무결성) — 공통 보안 경계 |
| 평가 대상 | `shared` (전체 저장소의 공통 보안 경계: 인증·인가·테넌트·자격증명·데이터 접근·GraphQL·WebUI·공급망) |
| 평가 일시 | 2026-12-02 |
| 기준 브랜치 | `local/devel` |
| 기준 커밋 | `ef23da5e5ee357f74dd2afdd50b27d3b98798499` (소스는 Stage 01 기준 `7aa7e4eb`와 동일) |
| 작업 트리 상태 | 클린 (미커밋 변경 0건 — Stage 02 종료 시 검증 완료) |
| 검토 수준 | 상세 검토(AbstractSecurityConfig 695줄·SecurityAuthenticationProvider·AbstractPasswordEncoder·테넌트 클래스 전문 정독, 인증 흐름 전체 추적) + 전수 검색(@PreAuthorize/@Version/기능 보안 어노테이션/PBKDF2 배선/native query/XXE·역직렬화/캐시 키 문자열) + 표본(도메인 GraphQL 컨트롤러 6종, DB 제약 3도메인). 빌드·테스트·공격 검증 미실행 |
| 평가 상태 | COMPLETED (정적 확인 범위 — §8 추가 검증 항목 명시) |
| 주요 발견 ID | F-04-001 ~ F-04-018 (신규), F-02-005 서술 정정, F-01-001 상세화(F-04-017) |

---

## 1. 단계 종합 결론

1. **인증 프레임워크의 뼈대는 동작하나 가장 중요한 두 축에 확정 결함이 있다.** ① 비밀번호 저장이 **단일 SHA-512+salt 접두**이며 저장소에 존재하는 PBKDF2(600,000회) 구현은 어디에도 배선되지 않았다(`CryptoConfig.java:91-95`, 전수 grep). ② HTTP 계층 인가는 `"/"`, `"/adm/**"`(운영 시 `/graphql`,`/gpiq`)만 역할 게이트로 보호하고 **나머지 전 경로가 `anyRequest().permitAll()`**이어서 보호가 각 컨트롤러의 자체 검사에 위임되어 있으며, 그 위임도 불완전하다(`/cm/{*cmd}` 검사 누락, URL 접근 필터 사문화).
2. **GraphQL 필드 인가는 커스텀 AOP(`GqlSchemaMappingAspect`)로 존재하나 fail-open이다.** `am_resource`에 등록되지 않은 경로는 통과(`DefaultAmAccessChecker.java:48-51`, 주석 "등록 되어 있지 않으면 통과")하며, `@QueryMapping`/`@MutationMapping`은 Aspect 대상이 아니다. 계획서에 명시된 의도 설계이나, 신규 필드가 자동 개방되는 구조는 일반 사용자 대상 GraphQL 서버 추가 시 즉시 위험화된다.
3. **테넌트 격리의 전제가 깨져 있다(잠재 High).** cms compOid는 격리 조건이 아니라 귀속 필드로 확인되어 F-02-006의 위반 혐의는 해소되었으나(`CmsContentGuard.java:139-151` 명시), 격리가 의존하는 스키마 분리 활성화 시 결함이 3경로에서 확정된다 — ① 회사 전환 API가 **로그인 사용자의 소속 검증 없이** 세션 스키마를 덮어쓴다, ② GraphQL DataLoader 배치가 `boundedElastic` 스레드에서 **컨텍스트 유실→기본 스키마 폴백**, ③ 리졸버에 화이트리스트가 없다. 현재 단일 스키마 배포에서는 발현 조건 미충족 상태다.
4. **운영 프로필이 저장소에 존재하지 않는다.** `application.yml:20`의 `spring.profiles.active: test` 하드코딩 + H2 console 원격 허용 + graphiql/schema printer 활성 + CORS·CSRF ignore의 test 분기가 저장소 기본 상태다. 배포 시 외부 오버라이드 여부는 미확인이며, fail-fast 안전장치가 없다.
5. **데이터 무결성은 도메인 편차가 크다.** cms는 비관적 잠금·DBML-엔티티 unique 정합·트랜잭션 원자성의 기준 사례인 반면, hr는 DB unique 제약(DBML 3종)과 앱 사전 검증이 **둘 다 없고**, `HrUser` 삭제는 물리 삭제이며, login 접속 카운트에는 확정 로직 결함 2건(비원자 갱신, 필터 의도 반전)이 있다. ADR-0007(outbox·멱등키)은 구현 없이 문서만 존재한다.
6. **영역 점수: C(보안) 2 / H(무결성) 3.** 보안은 구조가 있으나 인증 강도·인가 위임·프로필 기본값의 보완이 중요하다. 무결성은 공통 트랜잭션·잠금 체계가 실제로 성립하나 도메인별 편차와 감사 추적 공백이 있다.
7. 확인된 결함과 의심을 구분했다. 본 보고서의 "확인된" 항목은 정적 코드 경로로 확정된 것이며, 실행 재현(공격 검증)은 미수행했다(EVAL-04 §6 준수).

## 2. 평가 대상 및 검증 범위

- Stage 01(구조·시스템 경계)·02(보안 추상 구조·멀티테넌트 구조·F-02-005/006) 결과를 재사용했다. 보안 추상 위치·세션 기반·yml 설정·평문 자격증명·compOid 잔재의 재조사는 하지 않았다.
- 범위: 공통 인증·인가(now-inter:security-impl + 서버 SecurityConfig), 멀티테넌트(now-cm-multi-tenant + JpaConfig), API·GraphQL(GraphQlConfig·GqlSchemaMappingAspect), WebUI·업로드(now-cm-webmvc(-upload)·now-cm-webui), 암호화·자격증명(now-cm-{crypto,passwd,token-jwt,sns}·gradle.properties), 데이터 접근·무결성(AbstractCmService/JPAAdapter·hr/cms/login 표본).
- 제외: 개별 업무 도메인의 전수 비즈니스 로직 검증(Stage 03+), 공격 검증·운영 DB 접근(EVAL-04 §6 금지 준수).
- 민감값(키·비밀번호·자격증명)은 값 미기재, 위치만 기록한다.

## 3. 보안 경계 (§7.1)

| 경계 | 진입점 | 보호 방식 | 검증 수준 | 주요 위험 |
|---|---|---|---|---|
| 폼 로그인 | `/mng/login/process` (`user_id`/`pw`, RSA+대칭 복호화 `Provider:161-198`) | SecurityAuthenticationProvider → validateUser(잠금·기간·상태) → SHA-512+salt 검증(상수시간) → 세션 고정 보호(changeSessionId) | 상세(전 체인) | 단일 SHA-512(F-04-001), 계정 잠금 후 세션 미반영(F-04-005) |
| 관리자 웹 | `/`, `/adm/**` | `hasAnyRole("ADMIN")` (운영 분기) | 상세 | 그 외 경로 `anyRequest().permitAll()`(F-04-003) |
| GraphQL | `/graphql`(test: permitAll, 운영: ADMIN) | `GqlSchemaMappingAspect`: 로그인 검사 + `GQL:type.field` 권한 | 상세+표본 6종 | fail-open·Aspect 미적용 경로(F-04-002), 자원 제한(F-04-012) |
| REST/HTML 액션 | `/api/hi/**`, `/hi/**`, `/cm/**`, `/page/**` | 컨트롤러 자체 `requireAccess`(단 `/cm/{*cmd}` 누락) | 전수 | HTTP 계층 무인가 전제(F-04-003) |
| 테넌트 | 세션 `SESS_SCHEMA_ID` → ScopedValue → Hibernate 리졸버 → `setSchema` | 스키마 전환, 실패 시 예외(폴백 없음) | 상세 | 전환 API 소속 무검증·DataLoader 유실·화이트리스트 부재(F-04-004) |
| 업로드/다운로드 | `/api/upload`, `/api/attach`, `/api/files/view/{id}` | UUID 파일명, `toRealPath`+`startsWith` 경로 검증, multipart 100MB 제한 | 상세 | MIME·확장자·코드 상한 미검증, inline 서빙, 현재 스텁(F-04-009) |
| 콘텐츠 렌더링 | Thymeleaf 템플릿, nowjs | 기본 escaping + DOMPurify 번들 | 상세+표본 | 메뉴 `th:utext` 무이스케이프(F-04-010) |
| 클라이언트 암호화 | WebScriptCrypto(RSA-OAEP+AES-GCM, 60초 시간창) | 공개키만 전달, 서버 개인키는 DB | 상세 | 정적 키 커밋(F-04-007) |
| 공급망 | gradle.properties·build.gradle 저장소 | — | 전수 | 평문 자격증명(F-01-001)+mavenLocal 우선(F-04-017) |

## 4. 확인된 강점

1. **SQL 주입·명령 주입·역직렬화·XXE 표면이 사실상 없다.** SearchParam은 Criteria 파라미터화로만 바인딩(`JpaCriteriaSupport.java:544-567`), native query 11곳은 전부 고정문+`setParameter`(`AbstractJPAAdapter.java:548-560` 등), `Runtime.exec` 운영 코드 0건, Jackson default typing 0건, XML 파서 0건(전수).
2. **다운로드 경로 탐색 방어가 올바르다.** `toRealPath()` 기준 `startsWith(realRoot)` + `isRegularFile` 이중 검증으로 심볼릭 링크 탈출 차단(`AbstractFileDownController.java:133-161`), 저장 파일명은 서버 생성 UUID(`AbstractFileUploadController.java:123-126`).
3. **계정 잠금·메시지 통제가 있다.** 실패 5회(빌더 기본) 잠금 + 자동 해제 없음(`AuthCheck.java:74-78`), SIMPLE 모드에서 사용자 불일치/비밀번호 불일치 구분 노출 차단(`AbstractErrorMsgService.java:90-106`), 비밀번호 비교는 상수시간(`AbstractPasswordEncoder.java:234-237`).
4. **세션 관리 기본기가 있다.** 세션 고정 보호(`changeSessionId`), 동시 세션 1개·기존 세션 만료 전략, `HttpSessionEventPublisher` 등록, remember-me 미사용, remember-me 없이 CSRF는 운영 기본 저장소로 활성.
5. **SSRF·리다이렉트 통제가 구조적으로 존재한다.** 외부 호출 URL은 설정 기반(`ClientHttpApi.java:321-333`), OAuth redirect_uri는 설정값 고정(`AbstractOauthSnsAuthService.java:81,116`), `trust-all` SSL은 기본 false.
6. **cms의 무결성 체계가 기준 사례다.** 저장·게시·상태전이 전 경로 `PESSIMISTIC_WRITE` 잠금(`CmsContentJPARepository.java:33-35` 외 6종), 리비전+콘텐츠+매핑 단일 트랜잭션(`DefaultCmsContentService.java:128-200`), DBML unique와 엔티티 제약 1:1 정합, soft delete+삭제자 기록.
7. **테넌트 컨텍스트 정리·커넥션 위생이 기본적으로 양호하다.** `ScopedValue.call()` 자동 해제(`CmRequestContextFilter.java:47-50`), `getConnection`/`releaseConnection` 실패 시에도 `finally` close(`SchemaMultiTenantConnectionProvider.java:55-84`), 존재하지 않는 스키마는 조용한 폴백이 아니라 예외.
8. **compOid 격리 혐의 해소(F-02-006 후속).** cms는 compOid를 조회 조건으로 쓰지 않는다("테넌트 격리는 Schema-per-Tenant로 처리… 회사 값은 소유권 비교에 사용하지 않는다", `CmsContentGuard.java:139-151`; `DefaultCmsContentBoardService.java:384-394`; `CmsSearchParamQueryTest.java:70-90` 계약 고정). Stage 02의 "행 단위 분리 위반 후보"는 귀속 필드 사용으로 판정 종료.

## 5. 영역별 평가 (§7.2)

| 프로젝트 | C. 보안 | H. 무결성 | 근거 | 발견 ID |
|---|---|---|---|---|
| `now-inter:security-impl` | 2 | N/A | 프레임워크 동작·세션 관리 양호, 인가 위임·세션 스냅샷 고정 | F-04-003, 005 |
| `now-cm-passwd` | 1 | N/A | PBKDF2 구현 보유에도 **미배선**, 단일 SHA-512가 실행 인코더 | F-04-001 |
| `now-am` (inter/service-default) | 2 | 3 | 필드 인가 체계 존재하나 fail-open, 권한 캐시 무효화 키 불일치 | F-04-002, 005 |
| `now-cm-multi-tenant` + 서버 JpaConfig | 2 | 3 | 컨텍스트 정리·예외 처리 양호, 전환 검증 3경로 결함 | F-04-004, 018 |
| `now-cm-webmvc(-upload)` | 2 | 3 | 다운로드 경로 검증 양호, 업로드 MIME·크기 통제 부재·스텁 | F-04-009 |
| `now-cm-webui` | 2 | N/A | DOMPurify 번들, 메뉴 `th:utext` 무이스케이프 경로 | F-04-010 |
| `now-cm-crypto` (+jasypt) | 2 | N/A | 구조는 정돈, 정적 키 커밋·회전 부재·Jasypt 미사용 | F-04-007 |
| `now-login` | 2 | 2 | ADR 0006 부분 구현·0007 미구현, 카운트 비원자·필터 반전 | F-04-015 |
| `now-hr` | 3 | 2 | 트리 soft delete·부모 잠금 양호, DB unique 이중 공백·edit 무잠금 | F-04-013, 014 |
| `now-cms` | 3 | 4 | 비관적 잠금·제약 정합·soft delete 기준 사례 | (강점 §4-6) |
| `now-cm-graphql-controller` | 2 | N/A | 인가 Aspect·배치 헬퍼 존재, fail-open·컨텍스트 유실 | F-04-002, 004, 012 |
| `now-admin-mvc-server` (설정·yml) | 2 | 3 | permitAll 기본·프로필 test 하드코딩·오류 메시지 노출 | F-04-003, 008, 011 |

**영역 점수: C(보안) 2 — 기본 구조는 있으나 중요한 보완 필요(High 3건 포함). H(무결성) 3 — 목적에 적합하나 도메인 편차·감사 공백의 제한적 개선 필요.**

## 6. 주요 발견 (§7.3)

### [F-04-001] 비밀번호 저장이 단일 SHA-512+salt 접두 — PBKDF2는 미배선

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (확인된 취약점) |
| 원인 프로젝트 | `now-admin-mvc-server`(CryptoConfig), `now-cm-passwd` |
| 영향 프로젝트 | 전 로그인 사용자 자격증명 |
| 심각도 | High |
| 확신도 | 높음 (오케스트레이터 직접 확인: `CryptoConfig` 배선 + PBKDF2 참조 전수 0건) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — CryptoConfig가 유일 서버의 기준 조립 코드로 신규 서버에 복제됨 |
| 개선 우선순위 | P1 |

- 관련 파일: `now-mvc-server/.../config/CryptoConfig.java:91-95`(`new DefaultPasswordEncoder(...)` 유일 배선), `now-cm-passwd/.../abst/AbstractPasswordEncoder.java:23,147-204`(SHA-512 1회, salt를 문자열로 비밀번호 앞에 병합), `now-cm-passwd/.../PBKDF2PasswordEncoder.java:21`(600,000회 — 참조 0건).
- 기대 동작: 현대적 KDF(느린 해시)로 저장. 저장소에 PBKDF2 구현이 존재하므로 배선만의 문제다.
- 실제 동작: 단일 SHA-512는 GPU 오프라인 크래킹에 매우 취약. 사용자별 salt(기본 32자, `AbstractPasswordInterService.java:29-32`)로 레인보우테이블은 방어되나 대규모 유출 시 본 해시가 무방비다. `CryptoConfig`의 Javadoc이 "password encoder Factory 예제"로 되어 있어 예제 코드가 그대로 실행 배선인 상태.
- 반대 근거 및 보완 장치: 비교는 상수시간, salt 적용, 계정 잠금 5회 존재. 해시 유출 전제(별도 침해)가 필요한 위험.
- AI 복제 영향: 신규 서버 조립 시 이 팩토리를 그대로 복제 → 약한 KDF가 표준화.
- 최소 개선안: `PBKDF2PasswordEncoder`로 배선 전환 + 로그인 성공 시 기존 해시 재해시 마이그레이션. salt는 바이트 결합 방식 검토.
- 완료 검증: CryptoConfig가 PBKDF2 배선, 기존 계정 로그인 성공·재해시 확인, 신규 저장 형식이 PBKDF2임을 저장 포맷으로 구분 가능.

### [F-04-002] GraphQL 필드 인가가 fail-open — 미등록 경로 허용, Aspect 미적용 경로 존재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (의도 설계로 문서화됨 — 정책 반전 검토 필요) |
| 원인 프로젝트 | `now-am`(DefaultAmAccessChecker), `now-cm-graphql-controller`(Aspect) |
| 영향 프로젝트 | 전 도메인 GraphQL 필드, 향후 일반 사용자 GraphQL 서버 |
| 심각도 | Medium |
| 확신도 | 높음 (직접 확인: `resource == null → return true`) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 |
| 개선 우선순위 | P2 (일반 사용자 GraphQL 서버 추가 전에는 P1급 전제) |

- 관련 파일: `now-am/now-am-inter-default/.../DefaultAmAccessChecker.java:48-51`(미등록 통과, 주석 명시), `GqlSchemaMappingAspect.java:54-73`(`@SchemaMapping`만 대상 — `@QueryMapping`/`@MutationMapping` 제외), `aiworks/plans/2026_11/task_m100_94_impl.md:28`(의도 문서화), DataLoader/`@BatchMapping` 현행 0건.
- 기대 동작: 신규 필드는 기본 보호(deny-by-default)되거나, 최소한 Mutation은 보호된다.
- 실제 동작: `GQL:X.y`가 `am_resource`에 등록되지 않으면 모든 로그인 사용자에게 허용. 현재 운영 분기는 `/graphql` 자체가 ADMIN 전용이어서 실노출은 제한적(test 분기는 permitAll+로그인 Aspect만).
- 발생 조건 및 영향: 일반 사용자용 GraphQL 서버(또는 test 프로필 배포)에서 신규 필드가 자동 개방. `am_resource` 시드 등록률은 미확인(§8).
- 반대 근거 및 보완 장치: 로그인 검사는 Aspect에서 항상 수행(`:59-63`). 운영 `/graphql` ADMIN 게이트. 의도된 설계(문서 존재).
- AI 복제 영향: 신규 도메인의 GraphQL 필드가 "등록 없이도 동작"하는 경험이 표준으로 학습됨.
- 최소 개선안: ① `GQL:*Mutation*`은 미등록 시 거부, ② 미등록 허용을 설정 토글(기본 deny)로, ③ Aspect 포인트컷에 `@QueryMapping`/`@MutationMapping` 추가.
- 완료 검증: 미등록 Mutation 필드 요청 거부 확인, QueryMapping 경로에 Aspect 적용 확인.

### [F-04-003] HTTP 계층 인가가 위임 기반(`anyRequest().permitAll()`) — 통제 누락·사문화 3건

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (확인된 취약점 — 경로별 노출 조건 상이) |
| 원인 프로젝트 | `now-inter:security-impl`, `now-admin-mvc-server` |
| 영향 프로젝트 | `/api/**`, `/cm/**`, `/page/**`, `/mng/**` 전체 |
| 심각도 | High |
| 확신도 | 높음 (직접 확인: `anyRequest()` 3곳) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 |
| 개선 우선순위 | P1 |

- 관련 파일: `AbstractSecurityConfig.java:530,548`(`anyRequest().permitAll()`, test·운영 양 분기), `:257`, `DefaultHtmlActionController.java:43-52`(`/cm/{*cmd}` — `requireAccess` 호출 없음, `/hi/{*cmd}` `:54-65`와 비대칭), `WebConfig.java:20-74`(`CmAccessUrlHttpFilter` 미등록 — 사문화), `SecurityConfig.java:97-100`(`/api/hi/**` permitAll에 회사 전환 액션 포함, `cfg.action.url.mapping.xml:24`).
- 기대 동작: 기본 거부(denyAll)+명시적 허용, 또는 위임하는 경우 위임 체크의 전수 적용.
- 실제 동작: HTTP 인가는 `"/"`,`"/adm/**"`(+운영 `/graphql`,`/gpiq`)뿐. `/api/hi/{cmd}`는 컨트롤러 `requireAccess`가 보호하나, `/cm/{cmd}`는 보호 누락, `/api/tree/*` 테스트 컨트롤러는 무검사, 의도된 URL 필터는 등록조차 안 됨.
- 발생 조건 및 영향: 액션 레지스트리에 등록된 모든 경로가 HTTP 계층 무인가. 개별 컨트롤러의 자체 검사 유무에 따라 노출이 결정(혼선 구조).
- 반대 근거 및 보완 장치: 주요 `/hi/**` 액션은 requireAccess+accessChecker로 보호, 운영 `/adm/**`·`/graphql`은 역할 게이트. `/mng/login` 공개는 정상.
- AI 복제 영향: "permitAll 기본 + 컨트롤러 자율" 패턴이 신규 서버 보안 구성의 기본값으로 복제.
- 최소 개선안: ① `anyRequest().authenticated()`(또는 denyAll+명시 목록) 전환, ② `/cm/{*cmd}` requireAccess 추가, ③ CmAccessUrlHttpFilter 등록 또는 삭제, ④ `/api/tree/*` 테스트 컨트롤러 프로필 분리.
- 완료 검증: 미등록 경로 접근 시 401/403, 사문화 필터의 존재·부재가 문서와 일치.

### [F-04-004] 스키마 전환 활성화 시 테넌트 격리 붕괴 경로 3종 (F-02-005 보안 상세화·서술 정정)

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C, H |
| 발견 유형 | 자체 결함 (발현 조건 미충족 — 활성화 전 수정 필수) |
| 원인 프로젝트 | `now-inter:web-admin-impl`(전환 액션), `now-cm-graphql-controller`(배치), `now-admin-mvc-server`(JpaConfig·리졸버) |
| 영향 프로젝트 | 테넌트 격리 전체 (다중 스키마 활성 시 전 도메인) |
| 심각도 | High (잠재 — 단일 스키마 현 배포에서는 미발현) |
| 확신도 | 높음 (3경로 전부 코드 경로로 확정, 전환 API는 오케스트레이터 직접 확인) |
| 확인 상태 | 정적 확인 (런타임 재현 미실행) |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P1 — **다중 스키마 활성화의 선행 조건** |

- 관련 파일: ① `DefaultChangeCompanyRestHttpAction.java:50-77` — compOid 존재·회사 존재는 검사하나 **로그인 사용자의 해당 회사 소속은 검사하지 않고** `SESS_SCHEMA`/`SESS_COMPOID`를 세션에 기록(활성 코드). 주석 처리는 현재 요청 컨텍스트 갱신 1줄(`:74`)뿐. ② `GqlBatchLoadHelper.java:105-114` — `subscribeOn(Schedulers.boundedElastic())`로 스레드 전환, `Hooks.enableAutomaticContextPropagation`/`ThreadLocalAccessor` 등록 전수 0건 → 배치 조회 시 `ctx()` null → `defaultSchema` 폴백(`SchemaCurrentTenantIdentifierResolver.java:39-42`). ③ `SchemaCurrentTenantIdentifierResolver.java:33-46` — `schemaMap` 빈 상태(`JpaConfig.java:35`)로 화이트리스트·존재 검증 없음. 로그인 경로도 동일 무검증(`SecurityAuthenticationProvider.java:255-261`).
- **F-02-005 서술 정정**: Stage 02는 "회사 전환 액션 주석 처리"로 기술했으나, 액션의 세션 기록은 활성이며 주석은 컨텍스트 갱신 1줄만이다. 회차 README §9.2에 재평가 기록을 남긴다.
- 기대 동작: 테넌트 전환은 (a) 사용자-회사 소속 검증, (b) 배치·비동기 컨텍스트 전파 보장, (c) 스키마 화이트리스트를 전제로 활성화해야 한다.
- 실제 동작: 3개 전제가 모두 미충족. 단일 스키마(`NO_SCHEMA`) 현 배포에서는 `getSchema()`가 null→NO_SCHEMA 폴백으로 무해하다.
- 반대 근거 및 보완 장치: `Ui25dMultiplayerService.identity():213-239`에 세션·컨텍스트·리졸버 3중 비교 패턴이 존재(공통 필터 승격 가능한 보기). 스케줄 워커는 명시 바인딩(`CmsContentPubEventWorker.java:47-54`).
- AI 복제 영향: "세션 값 신뢰" 전환 패턴이 신규 인터/액션 구현에 복제 가능.
- 최소 개선안: ① 전환 API에 소속 검증+권한+감사 기록, ② 배치 헬퍼에 컨텍스트 캡처·재바인딩(또는 리졸버 fail-closed 옵션), ③ 리졸버에 스키마 화이트리스트(`corp_schema` 조회 기반).
- 완료 검증: 미소속 회사 전환 요청 거부, 배치 조회의 스키마 일치 실행 확인, 화이트리스트 밖 스키마 예외.

### [F-04-005] 권한·계정 상태의 세션·캐시 갱신 결함

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (2건 — 세션 스냅샷 고정, 캐시 무효화 키 불일치) |
| 원인 프로젝트 | `now-inter:security-impl`(UserDetails), `now-am`(캐시) |
| 영향 프로젝트 | 권한 회수·계정 잠금의 실효성 |
| 심각도 | Medium |
| 확신도 | 높음 (캐시 키 불일치는 오케스트레이터 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 관련 파일: `SecurityUserDetails.java:16,22`(enabled/locked 등 플래그 하드코딩 true), `SecurityLoginUtil.java:55-67`(`refreshUserDetails` 존재하나 호출 전수 0건) → 잠금·비활성화가 **최대 세션 2시간**(`application.yml:6-7`)까지 기존 세션에 미반영. 캐시: 쓰기 키 `compOid + ":" + ROLE_LIST_PREFIX + userOid`(`DefaultAmModelInterService.java:72,100,128`) vs 삭제 키 `ROLE_LIST_PREFIX + userOid`(`DefaultAmCacheInvalidationService.java:67,77,87`) → 개별 무효화 미작동, 권한 회수 후 **TTL(기본 60초)까지 구 권한 유지**. 테스트가 구 키 형식으로 스텁 작성되어 결함을 가림(`DefaultAmModelInterServiceCacheInvalidationTest.java:90,111,135`).
- 기대 동작: 권한 변경·계정 상태 변경이 합리적 시간 내 반영.
- 실제 동작: 세션은 재로그인까지, 캐시는 개별 무효화 경로가 미작동(그룹 삭제 `removeByGroup`은 유효).
- 최소 개선안: ① UserDetails 상태를 실제 값으로 + 권한 변경 시 refreshUserDetails 호출(또는 요청 시 상태 재검증 필터), ② 캐시 키 조립·무효화를 단일 함수 통합, ③ 테스트 픽스처를 현행 키로 갱신.
- 완료 검증: 권한 회수 직후 캐시 무효화 확인, 잠긴 계정의 활성 세션 요청 차단 확인.

### [F-04-006] 로그아웃 오픈 리다이렉트 — `r_ul` 파라미터 무검증

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (확인된 취약점) |
| 원인 프로젝트 | `now-inter:security-impl` |
| 영향 프로젝트 | 로그아웃 사용자 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 (미재현) |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 관련 파일: `SecurityLogoutSuccessHandler.java:64-70`(`request.getParameter("r_ul")` → `sendRedirect` 무검증), `CmParam.java:104`.
- 기대 동작: 리다이렉트 대상은 상대경로 또는 허용 목록.
- 실제 동작: 임의 외부 URL 리다이렉트 가능(피싱 연계). 로그인 성공 핸들러는 세션 값 기반이라 상대적으로 안전(`SecurityAuthenticationSuccessHandler.java:108-118` — 세션 값 출처는 추가 확인).
- 최소 개선안: `r_ul`을 상대경로만 허용(절대 URL 차단) 또는 화이트리스트.
- 완료 검증: 외부 도메인 `r_ul` 요청 시 리다이렉트 거부.

### [F-04-007] 정적 암호키·시드가 저장소에 커밋 — 회전 절차 부재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (값 미기재· 위치 기록) |
| 원인 프로젝트 | `now-admin-mvc-server`(yml), `now-cm-crypto` |
| 영향 프로젝트 | 로그인 파라미터 암호화·REST 암호화·인코더 |
| 심각도 | Medium (잠재 — 암호문 자산 범위 미확인) |
| 확신도 | 높음(존재) / 암호화 데이터 범위는 중간 |
| 확인 상태 | 정적 확인 (영향은 추가 검증 필요) |
| AI 복제 위험도 | R3 — "키를 yml에 커밋" 패턴이 신규 서버 구성에 복제 |
| 개선 우선순위 | P1 |

- 관련 파일: `application.yml:77-80`(`custapp.yeksthash`/`custapp.bdskisv` 정적 키·IV 시드), `now-cm-crypto/.../key/impl/DefaultStaticKey.java:16-19,39-44`(하드코딩 상수 + "컴파일 산출물에서 키 추출 가능" 자체 주석), `SecretInitKeyService.java:90-125`(단일 키, IV 파생 고정), 키 버전·회전 코드 전수 0건. 서버 RSA 개인키는 DB 보관(`DefaultShareServerKeyService.java:85-91`). Jasypt는 구현만 존재하고 `ENC(...)` 사용처 0건.
- 기대 동작: 키는 배포 시크릿·KMS·환경변수로 주입되고 회전 가능해야 한다.
- 실제 동작: 저장소 접근자는 정적 키를 확보 가능. 회전 부재로 유출 시 무효화 불가.
- 반대 근거 및 보완 장치: WebScriptCrypto의 RSA 개인키는 클라이언트 미전달, 60초 시간창 존재. 외부 배포 구성이 키를 오버라이드할 가능성은 미확인.
- 최소 개선안: ① 키를 외부 주입으로 전환(기본값 제거), ② 회전 절차·키 버전 관리 설계, ③ Jasypt `ENC()` 실사용 또는 모듈 정리.
- 완료 검증: 저장소에 키 값 0건, 기동 시 외부 키 주입 확인.

### [F-04-008] 오류 메시지 원문 노출 + 로그 민감정보 마스킹 부재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 |
| 원인 프로젝트 | `now-cm-webmvc-boot`, `now-cm-graphql`, 서버 yml |
| 영향 프로젝트 | REST·GraphQL 오류 응답 수신자 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 |
| 개선 우선순위 | P2 |

- 관련 파일: `AbstractGlobalRestExceptionHandler.java:29-42`(`e.getMessage()` 응답 본문 직접 포함 — JDBC URL·파일 경로·클래스명 노출 가능), `CmGraphQLException.java:75-85` + `AbstractDataFetcherExceptionResolver.java:85-143`(원본 예외 메시지 `errors[].message` 직렬화), logback 설정 파일 부재·마스킹 패턴 0건, `application.yml:147-148`(`show_sql/format_sql: true`)·`:68`(`graphql: debug`) — 프로필 분기 없음.
- 기대 동작: 오류 응답은 오류 ID+i18n 메시지, 내부 정보는 서버 로그로 한정.
- 실제 동작: 예외 메시지가 그대로 외부 응답에 포함될 수 있다. 로그에는 마스킹 필터가 없다.
- 최소 개선안: 응답에서 `e.getMessage()` 제거(오류 ID+i18n), logback 마스킹 패턴 도입, 운영 프로필 SQL·debug 로그 분리.
- 완료 검증: 고의 예외 유발 응답에 내부 경로·URL 미포함 확인.

### [F-04-009] 업로드·다운로드 보안 통제 부재 + 현재 스텁 서비스

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (잠재 — 실배선 시 즉시 위험) |
| 원인 프로젝트 | `now-cm-webmvc-upload`, 서버 조립 |
| 영향 프로젝트 | 업로드 기능 사용자, 서버 디스크 |
| 심각도 | Medium (잠재) |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 — **실배선 전 필수 해결** |

- 관련 파일: `FileContentInfo.java:242-265`(확장자·Content-Type 미검증, multipart 보고 크기와 실측 일치만 검사), `AbstractFileDownController.java:95-106,227-233`(`Content-Disposition: inline` + 업로더 지정 MIME 그대로 서빙), `DefaultFileUploadService.java:12-66`(**전 메서드 null 반환 스텁 — 현재 업로드는 NPE 실패**), `AbstractFileUploadController.java:152-171`(`uploadAttach` 실패 정리 부재 → 고아 파일), `application.yml:25-27`(100MB/150MB 전역 상한).
- 기대 동작: 업로드는 확장자·MIME 허용목록+magic-byte+파일별 상한으로 통제, view 서빙은 위험 MIME 차단.
- 실제 동작: 경로 탐색은 방어되나(§4-2) 콘텐츠 검증이 전무. 스텁으로 현재 무기능이나, 배선 즉시 `text/html`·SVG 업로드→동일 출처 스크립트 실행 경로가 성립한다.
- 최소 개선안: 허용목록+magic-byte+크기 상한, `isView` 시 위험 MIME `text/plain` 강제, attach 실패 정리, 스텁에 `UnsupportedOperationException`으로 명시적 실패 전환.
- 완료 검증: `text/html` 업로드 거부, view 응답 Content-Type 안전 강제 확인.

### [F-04-010] 메뉴 저장형 XSS 경로 + DOMPurify 우회 흔적

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C |
| 발견 유형 | 자체 결함 (잠재 — 메뉴 편집 권한자 전제) |
| 원인 프로젝트 | `now-inter:web-common-impl`, `now-cm-webui` |
| 영향 프로젝트 | 모든 관리자 화면 |
| 심각도 | Medium (잠재) |
| 확신도 | 높음(경로) / 도달성은 중간 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 관련 파일: `AdminLTEPathNodeService.java:57-69`(메뉴 `path/icon/title`을 무이스케이프 문자열 연결로 HTML 조립) + `fragments/adminlayout.html:132`(`th:utext`) → `am_resource` 편집 가능 권한자의 입력이 모든 관리자 사이드바에서 실행. 우회 흔적: `cm.ui.crud.js:508-509`, `cm.ui.common.js:1676-1677`(sanitizeHtml 주석 처리 후 원문 삽입), `cm.wubtree.js:327`(`insertAdjacentHTML`).
- 기대 동작: 서버 조립 HTML도 출력 시 이스케이프하거나 허용 태그만 조립.
- 실제 동작: 메뉴 메타데이터 경로에서 무이스케이프. nowjs는 DOMPurify를 표준 제공하므로 프레임워크 결함은 아니다.
- 최소 개선안: 메뉴 조립 시 HTML 이스케이프(또는 텍스트 노드 조립), 우회 주석 3곳의 의도 확인·복원.
- 완료 검증: `<script>`가 포함된 메뉴 항목 렌더링 시 실행되지 않음 확인.

### [F-04-011] 운영 프로필 부재 — 개방형 보안 구성이 저장소 기본값

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C, I |
| 발견 유형 | 검증 공백 + 자체 결함 (기본값 문제) |
| 원인 프로젝트 | `now-admin-mvc-server`(application.yml·SecurityConfig) |
| 영향 프로젝트 | 배포 전체 |
| 심각도 | High (잠재 — 배포 시 프로필 미오버라이드 가정) |
| 확신도 | 높음(저장소 사실) / 배포 오버라이드 여부는 미확인 |
| 확인 상태 | 추가 검증 필요 (배포 환경) |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P1 |

- 관련 파일: `application.yml:20`(`profiles.active: test` 하드코딩), `:42-50`(schema printer·graphiql 활성), `:153-159`(H2 console `web-allow-others: true`), `AbstractSecurityConfig.java:310,334`(test 분기 `/graphql`·`/h2` permitAll·CSRF ignore — **GraphiQL 실제 경로 `/gpiq`와 ignore 목록 `/graphiql` 불일치**), `:264-267`(프로필 판정: test·local만 개방 분기), `checkAfterAuthenticate` IP 검사 주석(`Provider.java:136`).
- 기대 동작: 저장소 기본값은 안전한 운영 구성이고, 개방 설정은 test 전용 프로필에 격리된다.
- 실제 동작: 유일한 런타임 yml에 개방 설정이 기본값이고 운영 프로필 파일이 없다. 배포가 이 파일 그대로 기동되면 H2 console·graphiql·무인가 경로가 열린다(§8 배포 확인 필요).
- 반대 근거 및 보완 장치: 운영 분기 코드는 존재(roles에 `/graphql` 포함, CSRF 기본 저장소). 외부 배포 시 `--spring.profiles.active=prod` 오버라이드 가능성.
- 최소 개선안: ① prod 프로필 yml 추가(개방 설정 제거), ② 기동 시 운영 프로필 미지정이면 fail-fast, ③ `/gpiq` 경로 불일치 정정.
- 완료 검증: prod 프로필 기동 시 H2 console·graphiql 비활성·`anyRequest` 정책 적용 확인.

### [F-04-012] GraphQL·검색 자원 제한 부족 — 깊이 12만, `isAll`/`size` 무제한

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C (DoS·대량 추출) |
| 발견 유형 | 방어 강화 필요 + 자체 결함(상한 부재) |
| 원인 프로젝트 | `now-cm-graphql-controller`, `now-cm-data-jpa` |
| 영향 프로젝트 | 전 GraphQL 소비자 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 |
| 개선 우선순위 | P2 |

- 관련 파일: `GraphQlConfig.java:29-33`(깊이 12 유일 계측 — complexity·alias·토큰 상한 없음, introspection 제어 없음), `AbstractJPAAdapter.java:469-475`(`isAll=true` 전체 조회 무제한), `:436-454`(`size` 상한 검증 없음), `SearchInput.java:212-246`+`AbstractJPAAdapter.java:405-434`(정렬·필터 컬럼 화이트리스트 없음 — SQL 주입은 아니나 민감 컬럼 정렬·추론 오라클 가능).
- 기대 동작: 인증된 호출자에게도 자원 상한과 허용 컬럼 목록이 적용된다.
- 최소 개선안: complexity·토큰 상한 추가, `limit`/`size` 최대값, `isAll` 관리자 한정, 컬럼 allowlist.
- 완료 검증: 상한 초과 요청 거부 확인.

### [F-04-013] hr 데이터 무결성 이중 공백 — DB unique 제약·DBML 정합 부재 + 앱 검증 부재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | H, F |
| 발견 유형 | 자체 결함 + 데이터 SSOT 위반 |
| 원인 프로젝트 | `now-hr`(엔티티), 소스 생성 정합 관리 |
| 영향 프로젝트 | hr 전체, 신규 도메인의 제약 생성 관행 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — DBML이 SSOT인 체계에서 엔티티 제약 누락이 신규 생성물로 확산 |
| 개선 우선순위 | P1 |

- 관련 파일: `docs/db/dbml/hr.dbml:69,71,142`(`(parent_oid,sort_order)`·`(group_type,group_id)`·`(user_oid,group_oid)` unique) ↔ `HrGroupEntity.java:31-34`, `HrGroupUserEntity.java:38`, `HrUserEntity.java:35`(unique 선언 없음) → `ddl-auto: create`(`application.yml:132`)로 DB에 제약 미생성. 서비스 사전 검사도 없음(`HrGroupValidator.java:30-57`, `DefaultHrUserService.java:157-191` userId 중복 검사 없음). cms는 DBML-엔티티 6종 정합(§4-6)으로 대조 사례.
- 기대 동작: 데이터 SSOT(DBML)의 제약이 엔티티·DDL에 반영되거나 앱 계층이 대체 검증한다.
- 실제 동작: dev/test에서 중복 `group_id`·형제 `sort_order`·userId가 삽입 가능. 운영 DB가 별도 DDL 관리라는 근거는 저장소에 없음(미확인).
- 최소 개선안: ① hr 엔티티에 `@UniqueConstraint` 추가(DBML 1:1) 후 GenTest 재실행으로 재생성, ② 서비스 중복 사전 검사 추가, ③ 운영 `ddl-auto` 정책 문서화. GenTest 실행은 승인 절차 필수(기존 제한 유지).
- 완료 검증: hr 엔티티 제약과 DBML unique 전수 일치.

### [F-04-014] 감사 추적 결함 — HrUser 물리 삭제, insert_user 미기록

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | H |
| 발견 유형 | 자체 결함 (소프트 삭제 규약 불일치) |
| 원인 프로젝트 | `now-hr`, `now-cm-data-jpa`·`now-cm-graphql-controller`(공통) |
| 영향 프로젝트 | hr 감사 데이터, 참조 무결성 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 |
| 개선 우선순위 | P2 |

- 관련 파일: `DefaultHrUserService.java:212-229` → `AbstractJPAAdapter.java:600-605`(`delete()` 물리 삭제 — `now_hr_group_user`·메타·로그인 참조 고아, 삭제자·시각 미기록), `AbstractEditEntity.java:43-59`(`insertTime/updateTime`만 자동 — `insertUser` 자동 기록 없음, AuditorAware 0건), `AbstractBaseMutationGqlController.java:60-75`(compOid만 주입, insertUser 미주입 → `HrGroupMutationGqlController` 비재정의 경로의 `insert_user` NULL). cms는 서비스 계층 채움(`DefaultCmsContentService.java:172-173`)·`HrUserMetaMutationGqlController.java:32-48`만 예외적으로 채움.
- 기대 동작: 삭제는 soft delete+삭제자 기록(공통 `item_status`·`deleteUser/deleteTime` 규약), 생성자는 자동 기록.
- 실제 동작: 도메인별 감사 품질 제각각, hr 사용자 삭제는 규약 위반 물리 삭제.
- 최소 개선안: ① HrUser soft delete 전환+참조 정리 규칙, ② `AuditorAware`/`@EnableJpaAuditing` 도입 또는 공통 컨트롤러에서 로그인 사용자 주입, ③ 도메인별 감사 규약 문서화.
- 완료 검증: hr 주요 테이블 생성 행의 insert_user 채움 확인, 사용자 삭제 후 참조·이력 상태 확인.

### [F-04-015] login 접속 상태 무결성 결함 + ADR-0007 미구현

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | H, F |
| 발견 유형 | 자체 결함 (확정 로직 버그 2건) + ADR-구현 불일치 |
| 원인 프로젝트 | `now-login` |
| 영향 프로젝트 | 중복 로그인 정책(`allowCount=5`) |
| 심각도 | Medium |
| 확신도 | 높음 (`listValid` 필터 반전·비원자 갱신은 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P1 |

- 관련 파일: `DefaultLoginInUserService.java:108-110`(**기기 필터 의도 반전** — `isEmpty(loginDevice)`일 때만 조건 추가: 기기를 지정하면 필터가 빠지고 비었을 때 빈 기기를 조회), `DefaultLoginInfoInterService.java:34-53`(`add` 후 `plusLoggedCount(+1)` 별도 호출, `@Transactional` 없음 → 원자성 결여), `DefaultLoginInUserService.java:77-95`(`expire` 상태 무가드 → 중복 만료 시 `loggedCount` 중복 감소 drift), `LoginUserInfoJPARepository.java:32-37`(원자적 증감 쿼리 자체는 존재), `docs/adr/0007-...md`(outbox·멱등키 — 코드 전수 0건, 미구현), ADR-0004 상태 집합 불일치(`UserStatusType.java:6-14`에 `CHANGE_PW` 없음·`DISPATCH` 추가).
- 기대 동작: ADR-0006 "최초 전환 1회만", 중복 로그인 정책의 정확한 기기 필터.
- 실제 동작: drift·정책 왜곡. ADR은 hr(구현됨)과 달리 login에서 설계만 존재한다.
- 최소 개선안: ① 필터 조건 반전 수정, ② `add/expire` 단일 트랜잭션+상태 가드(`WHERE expired_yn='N'` + affected rows), ③ ADR-0007을 "미착수"로 상태 명시하거나 구현.
- 완료 검증: 기기 지정 조회의 필터 적용, 중복 expire 시 count 불변 확인.

### [F-04-016] AFTER_COMMIT+@Async 감사 이력의 무보상 유실 허용

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | H |
| 발견 유형 | 자체 결함 (신뢰성 설계 부재) |
| 원인 프로젝트 | `now-hr`(리스너), `now-cm-event` 체계 |
| 영향 프로젝트 | 감사 이력·캐시 무효화의 실효성 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — 표준 이벤트 패턴으로 신규 도메인에 복제 중 |
| 개선 우선순위 | P2 |

- 관련 파일: `HrGroupEventListener.java:41-45`(`@Async`+`REQUIRES_NEW`+`AFTER_COMMIT`), `AsyncUncaughtExceptionHandler` 등록 0건(예외 시 로그만), `:97-112`(감사 이력에 compOid 미기록, `ctx.getSessionId()` 무조건 호출 — 미바인딩 스레드에서 NPE로 이력 유실), 순서 `removeCache → addEventHistory`(캐시 삭제는 되고 이력은 유실 가능).
- 기대 동작: 감사 이력은 장애 시에도 보존되거나 보상·재시도가 있다.
- 실제 동작: 업무 커밋 후 리스너 실패는 정상 동작으로 허용(보상 없음). 원자성 영향은 없다(커밋 후) — 무결성보다 **추적성 손실** 문제.
- 최소 개선안: ① AsyncUncaughtExceptionHandler 등록, ② 감사 이력과 캐시 무효화의 트랜잭션 분리, ③ 실패 이력 테이블 또는 outbox(ADR-0007과 통합 검토), ④ `getSessionId`의 null-safe 처리.
- 완료 검증: 리스너 예외 주입 시 이력 보존·경보 확인.

### [F-04-017] 공급망 잔여 — mavenLocal 우선 해석·의존성 검증 부재·자격증명 템플릿 전파 (F-01-001 상세화)

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C (공급망) |
| 발견 유형 | 자체 결함 + 검증 공백 |
| 원인 프로젝트 | 저장소 루트 빌드 구성 |
| 영향 프로젝트 | 빌드 무결성 전체, 생성 프로젝트 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 관련 파일: `build.gradle:38-39`(`mavenLocal()`이 `mavenCentral()`보다 우선 — 로컬 아티팩트 오염 시 동일 좌표 무검증 해석), `build.gradle:290`(`allowInsecureProtocol=true`), `gradle/verification-metadata.xml` 부재·dependency locking 부재, `now-cm-gen/source/*/build.gradle`(평문 자격증명 참조가 생성 템플릿에 하드코딩 전파), webjar 스크립트 무결성 검증(SRI) 없음 — F-01-001(평문 자격증명)·F-02-007(저장소·버전 관리)과 부분 겹치며 여기선 무결성 관점만 기록.
- 최소 개선안: `mavenLocal()` 최후순위/제거, dependency verification 도입, 생성 템플릿에서 자격증명 참조 제거.
- 완료 검증: 저장소 선언 순서·검증 메타데이터 존재.

### [F-04-018] JpaConfig 기동 시 커넥션 누수

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | H (리소스 위생) |
| 발견 유형 | 자체 결함 |
| 원인 프로젝트 | `now-admin-mvc-server`(JpaConfig) |
| 심각도 | Low |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P3 |

- 관련 파일: `JpaConfig.java:29`(`ds.getConnection().getSchema()` close 없이 호출 — 기동 시 커넥션 1개 영구 점유), 같은 파일 `:31-32` TODO·`printStackTrace()`(Stage 03 전달 사항重複). F-02-005의 yml 오타와 함께 JpaConfig 정리 시 일괄 수정 대상.
- 최소 개선안: try-with-resources 적용.
- 완료 검증: 기동 후 유휴 커넥션 수 확인.

## 7. 테넌트 격리 (§7.5)

| 경계 | 격리 방식 | 실패 처리 | 정리 방식 | 판단 |
|---|---|---|---|---|
| 요청→컨텍스트 | 세션 속성→`CmRequestContext`→ScopedValue(`CmRequestContextFilter:31-50`) | 스키마 없으면 `NO_SCHEMA`(의도된 기본) | `ScopedValue.call()` 자동 해제 | 양호 (제외 URL 미설정으로 익명 세션 생성 — 비격리 부작용) |
| 컨텍스트→Hibernate | 리졸버가 `ctx.getSchemaId()` 반환 | ctx null→`defaultSchema` **무음 폴백** | — | **결함**(F-04-004-③: 화이트리스트 부재) |
| Hibernate→JDBC | `setSchema(tenant)` | 실패 시 커넥션 close+예외(폴백 없음) | — | 양호 |
| JDBC→풀 반납 | `releaseConnection` 원복 | 원복 실패 예외 후 close | `finally` close | 양호(잔여 스키마 리셋은 Hikari 동작 — §8 추가 확인) |
| 요청→@Async | TaskDecorator 동일 인스턴스 재바인딩 | ctx null이면 무바인딩 실행 | 자동 해제 | 조건부 양호(공유 가변 객체 의심) |
| 요청→DataLoader | **없음**(`boundedElastic`) | ctx null→defaultSchema | — | **결함**(F-04-004-②) |
| 스케줄 워커 | 회사별 명시 바인딩 | 회사 단위 skip | run 종료 시 해제 | 양호 |
| 회사 전환 API | 세션 덮어쓰기 | 회사 존재만 확인 | — | **결함**(F-04-004-①: 소속 무검증) |
| 행 단위(compOid) | 미사용(스키마 격리 전제, cms Guard 명시) | — | — | 설계 일관(전제가 F-04-004로 취약) |
| 권한 캐시 | 키에 compOid(쓰기)/**무효화는 키 불일치** | — | TTL 60초 | **결함**(F-04-005-②) |
| DB 제약 | cms 정합 / hr 부재 | — | — | **결함**(F-04-013) |

## 8. 추가 검증 필요 (§7.4)

| 의심 사항 | 현재 근거 | 부족한 근거 | 필요한 검증 |
|---|---|---|---|
| 로그인 타이밍 차로 사용자 열거 | 존재/부존재 userId의 처리 경로 차(`Provider:255` vs 해시 연산) | 실측 없음 | 타이밍 측정(동의된 테스트 환경) |
| `am_resource` 시드의 `GQL:*` 등록률 | fail-open 코드(`DefaultAmAccessChecker:48-51`) | 시드 데이터 미조사 | init SQL·운영 DB 대조(F-04-002 영향폭) |
| 배포 시 프로필 오버라이드 여부 | yml 하드코딩 `test` | 배포 환경 미확인 | 배포 구성 확인(F-04-011 실효 판정) |
| 운영 `/graphql` ADMIN 전용 → 일반 사용자 서버 별도 존재 여부 | 운영 분기 roles 목록 | 저장소에 admin 서버뿐 | 배포 아키텍처 확인 |
| 레거시 수동 로그인 경로(`/cm/login`→`DefaultLoginHttpAction`) 인증 우회 | SecurityContext 미설정·세션 속성만 기록 | 라우팅 도달성 미실측 | 라우팅 실행 확인 |
| `is_admin` 요청 파라미터 신뢰가 사용자 조회 분기를 조작 가능한지 | `Provider.java:150-155` | `getById(userId, isAdmin)` 구현 미조사 | UserInfoInterService 구현 확인 |
| `releaseConnection` 원복 실패 시 Hikari의 스키마 리셋 | 커스텀 코드는 close만 | 풀 프록시 동작 | 운영 DB·풀 설정 확인 |
| 커밋 정적 키로 실제 복호화 가능한 자산 범위 | 키 위치·사용처(로그인 파라미터·REST 암호화) | 암호문 자산·운영 오버라이드 미확인 | 키 사용 데이터 흐름 추적 |
| hr 동시성(`edit`·형제 정렬 무잠금) 손상 재현 | 잠금 없는 UPDATE 경로 | 동시 재현 테스트 없음 | 경합 테스트(Stage 05 승인 시) |
| `/graphql/schema`가 운영에서 익명 노출되는지 | 정확 매칭 `/graphql` vs `permitAll` 낙차 | PathPattern 해석·스키마 프린터 경로 미실측 | 기동 후 경로 확인 |

## 9. 필요한 실패 시나리오 테스트 (§7.6)

| 기능 | 실패 시나리오 | 기대 결과 | 우선순위 |
|---|---|---|---|
| 회사 전환 | 미소속 compOid로 전환 요청 | 403 + 감사 기록 | 높음(F-04-004) |
| DataLoader 배치 | 다중 스키마에서 배치 조회 | 요청 테넌트 스키마 데이터만 반환 | 높음(활성화 전) |
| 권한 회수 | 역할 제거 직후 GraphQL 요청 | 즉시 거부(캐시 무효화 확인) | 높음(F-04-005) |
| 계정 잠금 | 활성 세션에서 잠긴 계정 요청 | 거부 | 중간 |
| expire 중복 | 동일 접속 만료 2회 호출 | `logged_count` 1회만 감소 | 중간(F-04-015) |
| 이벤트 리스너 실패 | 감사 이력 insert 예외 주입 | 이력 보존 또는 경보 | 중간(F-04-016) |
| hr unique | 동일 `(parent_oid,sort_order)` 2건 삽입 | DB 제약 거부 | 중간(F-04-013) |
| CSRF | 타 출처 POST `/graphql`·`/api/upload` | 403 | 중간 |
| 업로드 | `text/html` 업로드 후 view | 저장 거부 또는 `text/plain` 서빙 | 중간(F-04-009, 실배선 전) |

## 10. 사용 제한 (§7.7)

- **기준 코드로 사용하면 안 되는 구현**: `CryptoConfig.java:91-95`의 `DefaultPasswordEncoder` 배선(단일 SHA-512), `AdminLTEPathNodeService` 무이스케이프 HTML 조립, `AbstractGlobalRestExceptionHandler`의 `e.getMessage()` 응답, `DefaultChangeCompanyRestHttpAction`의 무검증 세션 덮어쓰기, `DefaultLoginInUserService.listValid`의 필터 조건(반전 버그), `DefaultAmCacheInvalidationService`의 키 조립.
- **사용 조건이 필요한 구현**: `DefaultAmAccessChecker`(fail-open — 신규 `GQL:*` 경로는 등록 전 제한), `GqlBatchLoadHelper`(단일 스키마 전제 — 다중 스키마 활성화 전 컨텍스트 전파 보강), `CmGraphQlCryptoInterceptor`(기본 비활성 — 활성화 시 키 관리 F-04-007 선행), 업로드 컨트롤러(실배선 전 검증 강화 필수), `application.yml`(배포 시 프로필·키 오버라이드 필수).
- **해결 전 신규 개발에 적용하면 안 되는 패턴**: yml에 키·시드 커밋, `anyRequest().permitAll()` 기본 보안 구성, DBML 제약 누뮤 엔티티 생성(F-04-013 — GenTest 재생성 시 unique 누락 재생산), AFTER_COMMIT 비동기 감사 이력(보상 없음 패턴의 도메인 확산).

## 11. 개선 우선순위

| 우선순위 | 발견 | 요약 |
|---|---|---|
| P1 | F-04-001 | PBKDF2 배선 전환 + 재해시 마이그레이션 |
| P1 | F-04-003 | `anyRequest()` 기본 정책 반전 + `/cm`·사문화 필터 정리 |
| P1 | F-04-004 | 테넌트 전환 3경로 보강 — **다중 스키마 활성화의 선행 조건** |
| P1 | F-04-007 | 커밋 키 폐기·외부 주입 전환 |
| P1 | F-04-011 | prod 프로필 추가·fail-fast 안전장치 |
| P1 | F-04-013 | hr DBML-엔티티 제약 정합(GenTest 승인 절차 준수) |
| P1 | F-04-015 | login 필터 반전·원자성 버그 수정 |
| P2 | F-04-002, 005, 006, 008, 009, 010, 012, 014, 016, 017 | 각 발견의 최소 개선안 순차 적용 |
| P3 | F-04-018 | JpaConfig 리소스 위생 |

운영 준비도(공통 보안 기반): **운영 전 개선 필요**(P1 7건 해소 전 배포 확대 금지 권고). AI 기준 적합성: **조건부 적합**(§10 사용 제한 준수 시 인증·인가·지속화 구조 참조 가능 — cms 무결성 패턴은 기준 사례로 권장).

## 12. 실행 기록

- 조사: 읽기 전용 정적 분석. 조사 레인 3개 병렬(① 인증·인가·세션, ② 입력·데이터·API·WebUI·공급망, ③ 테넌트·무결성). 핵심 파일 전문 정독: AbstractSecurityConfig(695줄)·SecurityAuthenticationProvider(414줄)·DefaultAuthInterService(308줄)·AbstractPasswordEncoder(238줄)·테넌트 클래스·업로드/다운로드 컨트롤러.
- 오케스트레이터 직접 재검증 7건: ① `CryptoConfig` 인코더 배선+PBKDF2 미배선, ② `anyRequest().permitAll()` 3곳, ③ `DefaultAmAccessChecker` fail-open, ④ 회사 전환 액션 세션 기록 활성(주석은 컨텍스트 1줄뿐 — F-02-005 서술 정정), ⑤ am 캐시 키 불일치(쓰기 vs 삭제), ⑥ `GqlBatchLoadHelper` `boundedElastic` 전환, ⑦ `listValid` 필터 의도 반전.
- 빌드·테스트·공격 검증: 미실행(EVAL-04 §6, EVAL-00 §3 준수).
- 민감값: 키·비밀번호·자격증명 값 미기재, 위치만 기록.
- 발견 ID: F-04-001 ~ F-04-018 신규 발급. F-01-002(문서 일치)·F-02-005/006 관련 재검증 결과 기록(정정 1건, 해소 1건).
- 소스·설정·기존 문서 변경: 없음(평가 결과 파일만 생성·갱신).
- 외부 변경 감지: 최종 작업 트리 검증에서 `aiworks/agents/evaluation/project-eval.md`(평가 명령 문서)의 미커밋 수정 2건(목적 범위 `now-cm/now-cm-cmm` 한정, 보고서 경로 `reports/projects`)이 확인되었다. 본 평가 및 조사 레인이 수행한 변경이 아니며, 평가 기준 소스·설정과 무관하다. 규칙에 따라 보존하고 작업지시자 확인을 요청한다.

## 13. 후속 평가 전달 정보

- **완료한 평가 범위**: 공통 보안 경계(shared) — 인증·인가·테넌트·자격증명·입력·GraphQL·WebUI·공급망·데이터 무결성. C=2, H=3, P1 7건 포함 신규 발견 18건.
- **F-02-006 판정 종료**: compOid는 격리 조건 아님(귀속 필드) — Stage 03에서는 DTO 드리프트 정리 관점만, Stage 04에서는 격리 관점 종결. README 발견 표에 반영.
- **Stage 05 전달**: prod 프로필 부재·배포 확인(F-04-011), GenTest 샌드박스 실측(F-02-009 연계 — hr 제약 재생성 전제), hr 동시성 경합 테스트 승인 건, `security-impl` bootJar 산출, GraphQL 자원 상한 검증, 로그 마스킹(logback) 구성.
- **Stage 03 전달(개별 프로젝트 품질)**: `JpaConfig.java:31-32` TODO·printStackTrace, `@RestControllerAdvice` 패키지 한정 일치, `now-inter:common-impl` 캐시 서버 등록 대조, 도메인 파생 쿼리 실측, ADR-0004 상태 집합 불일치, DOMPurify 우회 주석 3곳의 의도 확인.
- **Stage 04 잔여(개별 도메인 수행 시)**: am_resource 시드 등록률, 레거시 로그인 라우팅, `is_admin` 파라미터 신뢰, hr 동시성 재현 — §8 목록.
- **작업지시자 확인 필요**: fail-open 인가 정책의 의도 확정(F-04-002), 일반 사용자 GraphQL 서버 계획 여부(F-04-002 전제), 업로드 스텁의 배선 예정(F-04-009), 키 관리 정책(F-04-007), 다중 스키마 활성화 일정(F-04-004 우선순위 판단).
