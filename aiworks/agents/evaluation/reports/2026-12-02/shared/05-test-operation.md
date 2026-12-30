# Stage 05. 공통 테스트·빌드·운영 평가 결과 (shared)

| 항목 | 내용 |
|---|---|
| 평가 회차 | 2026-12-02 |
| 평가 단계 | 05 (테스트·성능·빌드·운영) — 공통 환경 |
| 평가 대상 | `shared` (공통 테스트 환경·빌드 재현성·운영 준비·AI 개발 환경) |
| 평가 일시 | 2026-12-02 |
| 기준 브랜치 | `local/devel` |
| 기준 커밋 | `ef23da5e5ee357f74dd2afdd50b27d3b98798499` (소스는 Stage 01 기준 `7aa7e4eb`와 동일) |
| 작업 트리 상태 | 평가 범위 밖 외부 미커밋 변경 존재(`aiworks/agents/evaluation/project-eval.md` 수정, `docs/evaluation/` 미추적 디렉터리 — 모두 보존 중, 평가 소스와 무관) |
| 검토 수준 | 전수(테스트 인벤토리 247파일·@Test 2,670개 집계, 절대경로·메트릭 의존성·hook·IDE 파일, @Index 선언 수) + 상세(대표 테스트 12개, 캐시·비동기·로그 구성) + 표본(인덱스-조건 대조, GraphQL 리졸버). **빌드·테스트 미실행 — 작업지시자 결정(2026-12-02): 정적 평가만 수행** |
| 평가 상태 | COMPLETED (정적 확인 범위 — 성능 수치·커버리지 미측정·미제시) |
| 주요 발견 ID | F-05-001 ~ F-05-013 (신규), F-04-008 서술 정정(log4j2) |

---

## 1. 단계 종합 결론

1. **테스트 스위트는 "회귀 안전망"으로 기능하지 못한다.** `@Test` 2,670개 중 **1,542개(57.8%)가 단언 없는 소스 생성기 실행**(GenTest)이고, 실질 검증은 약 1,100개다. 루트 `test` 태스크에 태그·제외 필터가 전무해(`build.gradle:104-123`, `//enabled = false` 주석만 존재) `./gradlew test` 한 번이 매뉴얼이 금지하는 GenTest 전체 실행(소스 기록)으로 직결된다. CI 부재(F-01-003)와 결합해 실행 통제는 "사람이 조심하는 것"이 유일한 장치다.
2. **잘 만든 축과 검증 공백 축이 명확히 갈린다.** CMS는 기준 사례다 — 실 H2 기반 제약 12파일 36 @Test, 트랜잭션·동시성 통합 테스트, GraphQL 계약(SDL↔`@SchemaMapping` 리플렉션 1:1)·실행 3건, Guard 7종. 반면 **인증 실패·HTTP 401/403은 0건, 테넌트 격리는 0건**(`setSchemaId`/스키마 전환 테스트 전무), `@SpringBootTest`는 단언 0인 1개뿐이고 `now-cm-multi-tenant`·`now-inter:security-impl`·am/hr 영속성 어댑터·corp/ct/login 도메인 전체가 테스트 없는 구현이다.
3. **Stage 04의 확정 결함을 잡았어야 할 테스트가 결함을 은폐한다.** 권한 캐시 무효화(F-04-005 키 불일치)를 검증하는 테스트가 구현과 동일한 잘못된 키를 복사했고, `DefaultAmRoleSubjectServiceTest.java:230`는 **본문이 빈 테스트**, 3건은 이름("afterClearAll")과 본문이 불일치, `HrGroupUserPeriodOverlapTest.java:75,131`은 `assertThrows(RuntimeException.class)` 약단언이다(오케스트레이터 직접 확인).
4. **성능은 "구조적 억제는 있으나 핵심 인덱스가 비어 있다."** GraphQL DTO 평면 구조로 전형적 리졸버 N+1은 구조적으로 차단되고 배치 청크(500)·트리 prefix 조회·캐시 2단 설계가 있다. 그러나 @Index가 **now-am·now-login·now-ct 0건, now-hr 1건(vs now-cms 31건)**이며, 로그인마다 사용하는 `now_am_role_subject`(선행 컬럼 `role_oid`로 `subject_oid` 조건에 무용), 트리 조회의 유일한 검색축 `full_path`가 무인덱스다. 측정치는 0건 — 본 보고서의 성능 서술은 전부 정적 예상이다.
5. **운영 준비는 사실상 미구축이다.** CI·배포 문서·Dockerfile·마이그레이션 도구(Flyway/Liquibase 0건)·메트릭(actuator/micrometer 0건) 전무, 헬스체크는 화이트리스트에만 등재되고 **컨트롤러 매핑이 없다**(`/server/alive` — 404 위험, GraphQL `isAlive`는 `Mono.just(true)` 상수). 배포 기본 프로필이 `ddl-auto: create` H2라 운영 배포 시 **스키마 재생성(데이터 소실)** 등급 위험이다(F-04-011 연계).
6. **신규 커밋 시크릿 1건(High)**: `SnsConfig.java:27-28`에 **Google OAuth client secret이 `@Value` 기본값으로 커밋**되어 있다(오케스트레이터 직접 확인, 값 미기재). F-04-007(정적 암호키)·F-01-001(Nexus 평문)과 함께 시크릿 3계열이 저장소 이력에 남아 있어 회전 없이는 무효화 불가다.
7. **영역 점수: D 2 / E 2 / I 1 / M 2.** AI 개발 환경(M)은 절차 문서·state 템플릿의 재현성이 우수하고 테스트 96%가 외부 인프라 불필요(클론 후 검증에 유리)하지만, JDK 25 사전 설치·절대경로 3건·hook 부재·지침 SSOT 드리프트가 "다른 머신·다른 런타임에서 그대로 재현"을 막는다.

## 2. 평가 대상 및 검증 범위

- Stage 01(구조·빌드 제한)·02(GenTest 81개·CI 부재·`security-impl` bootJar 미확인)·04(prod 프로필 부재·실패 시나리오 목록 §9)의 결과를 재사용했다.
- **실행 정책**: 작업지시자 결정(2026-12-02)으로 **정적 평가만 수행** — 빌드·테스트 미실행. toolchain 실제 탐지·의존성 해석·`security-impl` bootJar는 미확인으로 기록한다. 회차 README §6.4에 결정 반영 완료.
- 성능 수치·커버리지는 미측정·미제시(EVAL-05 §4 준수). 모든 성능 서술은 코드 근거의 정적 예상이다.

## 3. 확인된 강점

1. **CMS 테스트가 기준 사례다.** 실 H2(Hibernate `Configuration` + UUID 스키마 → 테스트 간 완전 격리, `CmsJpaTestSupport.java:23-125`)로 DB 제약 36 @Test·트랜잭션 롤백(`CmsContentTransactionIntegrationTest`)·동시성(`CmsRouteConcurrencyIntegrationTest` CyclicBarrier)·GraphQL 계약(`CmsContentGraphQlContractTest` SDL↔리졸버 1:1)·실행 3건(`graphQL.execute`)·Guard 7종을 검증한다.
2. **테스트 환경의 이식성이 높다.** 테스트 96%(247 중 외부 의존 10개 제외)가 H2 인메모리·스텁으로 외부 인프라 불요, `src/test/resources` 설정·필수 환경 변수 0건 → 클론 직후(도구만 갖추면) 실행 가능. Testcontainers/embedded-redis 불필요.
3. **GraphQL 구조가 N+1을 구조적으로 억제한다.** DTO 평면 반환 + 부모 목록 루프 리졸버 부재 + 배치 헬퍼 `GqlBatchLoadHelper`(IN 절 1회·CHUNK 500) — 전형적 리졸버 N+1 경로가 없다(DataLoader 사용은 hr 2개 파일뿐이나 그 외에는 평면 구조가 방어).
4. **트리 조회가 재귀 쿼리가 아니다.** `listTree`는 루트별 `fullPath LIKE` 1회 + 메모리 DFS 조립(`DefaultCmsBoardService.java:316-349`) — 깊이 비례 쿼리 없음.
5. **대량 처리·배치 설정이 갖춰져 있다.** `addAll` 100건 청크 flush+clear(`AbstractJPAAdapter.java:653-676`), `jdbc.batch_size: 100` + `order_inserts/updates: true`(`application.yml:137-142`), 업로드 전역 상한 100MB/150MB.
6. **AI 절차 문서의 재현성이 우수하다.** `.opencode/commands/todaytodo.md`(인자·모드 분기·산출물 위치·중단 조건 결정적 서술), `.scratch/workflow/state/` front matter(구조화 승인·상태), `.agents` 3스킬 전부 추적·경로 유효(AGENTS.md 참조 누락 0건).
7. **로그 설정이 log4j2로 존재한다(Stage 04 서술 정정).** `log4j2-spring.xml`(`now-mvc-server/.../src/main/resources`, MDC 패턴 `%X{REQUEST_ID}`·`%X{USER_ID}` 등 + Console + RollingFile) — Stage 04 F-04-008의 "기본 콘솔 패턴" 서술은 정정한다. 다만 **민감값 마스킹 패턴은 여전히 부재**하므로 F-04-008의 핵심은 유지된다. 롤오버 `LOGBACK_ROLLINGPOLICY_*` sys 프로퍼티가 미설정(`DefaultRolloverStrategy` 주석)이라 총량 상한은 미적용이다.
8. **산출물·캐시 추리는 표준적이다.** `build/`, `.gradle`, `bin/`, `logs/`, `graphify-out/` 전부 `.gitignore` 커버(추적 0건), IDE 파일 미커밋, 인코딩 UTF-8 3중 고정.

## 4. 영역별 평가 (§8.1)

| 대상(공통 축) | D | E | I | M | 주요 근거 | 검증 한계 |
|---|---|---|---|---|---|---|
| 테스트 스위트 전체 | 2 | — | — | — | CMS 기준 사례 vs 횡단 관심사 0건·은폐 테스트·실행 통제 부재 | 실행 미검증, 커버리지 미측정 |
| 데이터 접근·조회 성능 | — | 2 | — | — | N+1 구조적 억제·배치·2단 캐시 vs 인덱스 공백(am/login/ct 0, hr 1)·단일 인스턴스 전제 | 측정 0건 |
| 빌드·배포·운영 | — | — | 1 | — | 산출물 단일 bootJar(225MB, Boot 4.1.2, layers.idx)·모듈 단위 검증 가능 vs CI·배포 문서·마이그레이션·계측·헬스체크 전무, 배포 기본값 데이터 소실 | 빌드 미실행, 배포 구성 미확인 |
| AI 개발 환경 | — | — | — | 2 | 절차 문서·state 재현성·외부 불필요 테스트 vs JDK 25 미문서화·절대경로 3건·hook 부재·SSOT 드리프트 | 런타임 동작(opencode.json) 미확인 |

## 5. 테스트 평가 (§8.2)

| 기능·위험 | 현재 테스트 | 검출 가능성 | 빠진 시나리오 |
|---|---|---|---|
| 로그인 실패·계정 잠금 | 없음(`SecurityAuthenticationFailureHandler` 테스트 0) | 없음 | 실패 응답 매핑, 잠금 이력, SIMPLE 메시지 통제 |
| HTTP 역할 인가(401/403) | `SecurityConfigAuthorizationTest`(설정 배열만, 자체 범위 한정 주석) | 낮음 | 필터 체인 실행, CSRF, permitAll 낙차(`/graphql/schema`) |
| GraphQL 작업 인가 | `AmGraphQLAuthorizationTest`(check 결과 stub) + `DefaultAmAccessCheckerTest`(교집합 규칙) + `CmsMenuAccessTest`(실시드 1건) | 중간 | 실 DB 권한 end-to-end, 미등록 리소스 fail-open(F-04-002) |
| 테넌트 격리 | **0건**(`setSchemaId`·스키마 전환 테스트 전무, `now-cm-multi-tenant` 테스트 0) | 없음 | 스키마 전환, 교차 조회 차단, 미소속 회사 거부, @Async·DataLoader 전파 |
| DB 제약(CMS) | `Cms*ConstraintTest` 12파일 36 @Test | 높음 | (운영 DDL 대응 — 마이그레이션 부재 연계) |
| DB 제약(HR, F-04-013) | 서비스 mock 6건(저장소 조작 + 약단언) | 낮음 | 엔티티 unique·동시 삽입 — 모듈 자체가 테스트 없음 |
| 트랜잭션·동시성 | CMS 롤백·CyclicBarrier 통합 | 높음(CMS 한정) | hr 그룹 동시 이동(F-04-013 연계), am 권한 동시 변경 |
| 폐기 멱등(F-04-015) | 발급·1회 폐기만 | 낮음 | 동일 토큰 재폐기, 만료 후 폐기 |
| GraphQL 계약·실행 | SDL↔리졸버 리플렉션 + 실행 3건 | 중상 | HTTP 계층·권한 결합 |
| 이벤트 리스너 신뢰성(F-04-016) | fallback 3건(직접 호출) | 낮음 | `eventHistoryService.add` 예외, @Async 스레드, AFTER_COMMIT 시점 |
| 권한 캐시 무효화(F-04-005) | 2 파일 — **결함과 동일한 키 복사·빈 본문·이름 불일치** | **은폐** | put→remove→get 라운드트립 |
| 업무 규칙 Guard | CMS 7종·hr 기간 중복 | 높음 | am/hr guard 일부 |

테스트 인벤토리(전수): 122개 모듈 중 `src/test` 보유 30개(24.6%), 파일 247개(@Test 2,670개 — GenTest 1,542 + 실질 약 1,128). `@SpringBootTest` 1개(단언 0), `@DataJpaTest`/`@WebMvcTest` 0건, MockMvc는 standaloneSetup만(필터 체인 미검증).

## 6. 성능 위험 (§8.3) — 전항목 미측정, 정적 예상

| # | 대상 | 코드 근거 | 예상 위험 | 측정 | 필요한 측정 |
|---|---|---|---|---|---|
| P-1 | 로그인 role/perm 조회 | `AmRoleSubjectEntity.java:38-44`(선행 `role_oid`)·`db.query.common.xml:128-141` | `subject_oid`·기간 조건 무인덱스 → 로그인마다 스캔 | 미측정 | role_subject 10만/100만 행 EXPLAIN + 동시 로그인 10/50 p95 |
| P-2 | 트리 목록 | `DefaultCmsBoardService.java:316-349`·`CmsBoardEntity.java:33-43` | 루트 N개→쿼리 N회 + `full_path LIKE` 무인덱스 | 미측정 | 노드 1만/10만 listTree 지연·SQL 수 |
| P-3 | GraphQL 무제한 list | F-04-012 연계(isAll/size) | 단일 요청 힙·응답 폭증 | 미측정 | 1만/10만 건 응답·GC |
| P-4 | 클라이언트 유발 N+1 | DataLoader 2/100 파일 | 화면의 개별 조회 반복 | 미측정 | 대표 화면 렌더 시 요청 수 |
| P-5 | 캐시 확장 일관성 | `AbstractLocalSolidCache.java:11-23`(불일치 자체 명시)·`CacheConfig.java:77-129`(`{` 키 오타 5곳) | 인스턴스별 최대 60초 불일치, 설정 외부화 불가 | 미측정 | 2인스턴스 권한 반영 지연 |
| P-6 | Async 포화 | `AsyncConfig.java:19-32`(하드코딩 10/50/100 + CallerRuns) | 후처리가 요청 스레드로 전이 | 미측정 | 이벤트 폭주 시 API p99 |
| P-7 | 커넥션 풀 | 운영 Hikari 미정의(Boot 기본 10) | 배치+트리+업로드 경합 | 미측정 | 동시 20/50 Hikari pending |
| P-8 | 100MB 업로드 | 전역 상한만(도메인별 없음) | 동시 업로드 힙·임시 디스크 | 미측정 | 100MB×10/30 동시 |
| P-9 | 스케줄러 중복 | `CmsContentPubEventWorker.java:42`·`CmsWebhookWorker.java:29`, ShedLock 부재 | N인스턴스 = N배 중복 처리 | 미측정 | 2인스턴스 처리 수 |
| P-10 | 세션 메모리 | `AbstractHttpParamService.java:115,225`(파라미터 맵 세션 저장)·spring-session 부재 | 세션 힙 증가, 수평 확장 불가 | 미측정 | 세션당 크기·1천 사용자 힙 |

측정 전제: 운영 후보 DB(MariaDB/MySQL) + 계측 수단 부재(F-05-006)를 먼저 해소해야 함.

## 7. 빌드·운영 재현성 (§8.4)

| 항목 | 현재 방식 | 검증 상태 | 개선 필요 |
|---|---|---|---|
| 실행 산출물 | admin 서버 bootJar 1개(225MB, `Main-Class: JarLauncher`, Boot 4.1.2, `layers.idx`) — `build/libs` 산출물 확인 | 정적 확인(빌드 미실행) | 레이어 경량화·JVM 옵션 문서화 |
| `security-impl` bootJar | boot 플러그인 적용·main 없음·`-plain.jar`만 존재 → 루트 `build` 성공 여부 미확인 | **미검증(빌드 승인 시 1회 확정)** | bootJar 비활성화 또는 플러그인 제거 (F-05-008) |
| 프로필·마이그레이션 | `test` 하드코딩 + `ddl-auto: create`, Flyway/Liquibase 0건 | 정적 확인 | prod 프로필·마이그레이션 도구 (F-05-007) |
| 헬스체크 | `/server/alive` 매핑 없음(404), `isAlive` 상수 반환 | 정적 확인 | readiness(DB 포함) 구현 (F-05-006) |
| 메트릭·추적 | actuator/micrometer 0건 | 전수 확인 | 최소 계측 도입 (F-05-006) |
| 로그 | log4j2 콘솔+RollingFile, sys 프로퍼티 미설정·총량 상한 미적용 | 정적 확인 | LOGBACK_ROLLINGPOLICY_* 필수화·삭제 정책 |
| CI·배포 문서 | 부재(F-01-003), scripts 3개 유틸만 | 정적 확인 | 최소 CI(compileTestJava 중심)·실행 절차 문서 |
| toolchain | JDK 25 고정, foojay resolver 부재 → 미설치 머신 구성 실패 | 정적 확인 | resolver 추가·설치 문서화 (F-05-011) |
| 저장소·자격증명 | mavenLocal 우선·milestone 상시·Nexus 평문(F-01-001/04-017) | 정적 확인 | (기존 발견) |
| 빌드 성능 설정 | parallel/caching/configuration-cache 전무, 전 모듈 withSourcesJar+spotless | 정적 확인 | 성능 설정·선택적 적용 |
| 절대경로 | 테스트 3개 파일 활성 의존 | 전수 확인 | (F-05-010) |

## 8. AI 개발 환경 (§8.5)

| 항목 | 현재 설정 | 격리 여부 | 위험 | 개선안 |
|---|---|---|---|---|
| JDK/toolchain | 25 고정(`build.gradle:81-87`), vendor 미지정, 자동 다운로드 없음, 설치 문서 없음 | 부분 | HIGH — 온보딩 차단 | foojay resolver + README JDK 25 명시 |
| Gradle 성능 | `jvmargs` 인코딩만, parallel/caching/Xmx 전무 | — | MEDIUM — 100+ 모듈 콜드 빌드 | 성능 설정 도입 |
| 절대경로 테스트 | 3개 파일 활성(`AbstractSourceGenTest.java:10`, `ClientHttpApiTest.java:158`, `CmClientApiManagerTest.java:75`) | 미흡 | HIGH — 타 환경 실패·생성기 오경로 기록 | 시스템 프로퍼티화·조건부 skip |
| OS 중립 | 문서 예시 `./gradlew.bat` 편중(71개), `.gitattributes` 4행 | 미흡 | MEDIUM | `./gradlew` 병기·`* text=auto` |
| 시크릿 | Nexus 평문·정적 암호키(F-04-007)·**OAuth secret(F-05-009)** | 미흡 | HIGH/CRITICAL | 회전 + 외부화 |
| Git/Worktree 실제 | `../wt` 잔여물(task133/134, 등록 worktree는 원본 1개), `local/task117` upstream 설정, hook 0건 | 문서-실제 불일치 | MEDIUM | 절차-실제 정합·hook 도입 |
| 미커밋 보호 | 문서 규율만, pre-commit 없음 | 없음 | HIGH — 산출물 덮어쓰기 | hook으로 GenTest 실행 차단·보호 경로 검사 |
| 상태 공유 | `.scratch/` 전체 무시(추적 0건) | 의도적 | MEDIUM — 새 세션 재개 불가 | state 요약을 `aiworks/working/` 동기화 |
| 이슈 소스 | AGENTS.md(GitHub/GitLab 공식) vs `issue-tracker.md`(aiworks/scratch) vs 실제 `.scratch` — 3중 | 불일치 | MEDIUM | 단일 소스 확정 |
| 지침 SSOT | `aiworks/coding-agent/opencode`와 `.opencode` 2벌, `memory/module_rules.md`가 존재하지 않는 모듈 규정, `opencode.json` 사실상 비어 있음 | 부분 | MEDIUM — 드리프트 실증 | 단일화·현행화 |
| 검증 명령 | 모듈 단위 부분 검증 구조는 Gradle 표준으로 가능, GenTest 물리 분리(now-cm-gen 1개 모듈)는 성립하나 실행 차단은 문서뿐 | 부분 | HIGH — 루트 test 사고 | 태스크 레벨 가드 |
| 승인 게이트 검증 | 문서·state front matter만 — 기계적 검증·사후 확인 수단 없음 | 없음(기술적) | HIGH — 사후 검증 불가 | **Stage 06(O 영역) 상세 평가로 전달** |
| Graphify | CLI 저장소 미선언, `graphify-out/` 무시 | — | LOW — 초기 세션 지시 공허 | fallback 명시(이미 존재)·유지 |

## 9. 안전한 실행 명령 (§8.6) — 정적 안전성 확인분만 제시 (미실행)

| 목적 | 명령 | 사전 조건 | 주의사항 |
|---|---|---|---|
| 컴파일(생성 없음) | `./gradlew compileJava compileTestJava -x :now-cm:now-cm-gen:compileTestJava` | JDK 25 설치 | GenTest 컴파일 제외 시에도 gen 모듈 main 컴파일 포함 |
| CMS 실증 테스트 | `./gradlew :now-cms:now-cms-persistence-jpa:test`, `:now-cms:now-cms-service-default:test`, `:now-cms:now-cms-cmm:test` | H2 인메모리(외부 불필요) | 정적 안전성 확인 — 실행 전 1회 승인 권장 |
| 공통 유틸·캐시 | `./gradlew :now-cm:now-cm-cmm:test :now-cm:now-cm-data:test :now-cm:now-cm-data-jpa:test` | 동일 | 동일 |
| GenTest 선언 확인 | `./gradlew :now-cm:now-cm-gen:compileTestJava` | 매뉴얼 권장 안내 | 실행(`test`) 금지 |
| **실행 금지(정적 확인)** | `./gradlew test`, `./gradlew build`, `:now-cm:now-cm-gen:test`, `:now-mvc-server:now-admin-mvc-server:test`(node·@SpringBootTest·CWD 탐색), `:now-cm:now-cm-client:test`(절대경로·localhost) | — | GenTest 1,542 실행·node 의존·외부 서버 의존 |

주의: `:now-am:now-am-inter-default:test`는 F-05-003의 키/CTX 불일치로 실패 가능성이 높다(정적 추론). 실패 시 **코드가 아니라 테스트가 낡은 것**으로 판정할 것.

## 10. 주요 발견

### [F-05-001] 테스트 실행 통제·회귀 안전망 부재 — 루트 `test`가 GenTest 1,542개를 포함 실행

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | D, M |
| 발견 유형 | 검증 공백 + 자체 결함(통제 장치 부재) — F-02-009 확정·확장 |
| 원인 프로젝트 | 루트 `build.gradle`(테스트 태스크), CI 부재(F-01-003) |
| 영향 프로젝트 | 전체(소스 덮어쓰기 위험 경로) |
| 심각도 | Medium |
| 확신도 | 높음 (루트 `build.gradle:104-123` 직접 확인 — 태그·필터 전무, `//enabled = false` 주석) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — 실행 통제 없는 멀티모듈 구성이 신규 저장소·작업 관행으로 복제 |
| 개선 우선순위 | P1 — CI 도입 전 최소 안전장치 |

- 근거: `build.gradle:104-123`(전 모듈 Test 공통 설정에 `excludeTags`/`excludeTestsMatching` 0건, 비활성화 시도 흔적만 주석), `now-cm-gen/build.gradle`에 테스트 설정 없음, GenTest 81개 클래스 1,542 @Test가 단언 없이 디스크 기록 수행. 매뉴얼(`source-generation-workflow.md:60-67`)의 전체 `test` 금지와 루트 태스크 구성이 직접 충돌.
- 최소 개선안: ① 루트 test에서 `:now-cm:now-cm-gen` 제외(또는 GenTest를 별도 sourceSet/태그로 분리), ② pre-commit/CI에서 안전 명령만 허용(§9 목록), ③ GenTest에 `@Tag("gen")` + 기본 제외.
- 완료 검증: 루트 `./gradlew test`가 GenTest를 실행하지 않는지 태스크 그래프로 확인(승인 시 1회).

### [F-05-002] 핵심 축의 검증 공백 — 인증·인가 HTTP·테넌트·무테스트 핵심 모듈

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | D |
| 발견 유형 | 검증 공백 |
| 원인 프로젝트 | 테스트 스위트 전체 |
| 영향 프로젝트 | Stage 04 HIGH 결함 전체(검출 불능) |
| 심각도 | High(핵심 보안 경계의 검증 근거 부족) |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인(전수) |
| AI 복제 위험도 | R3 |
| 개선 우선순위 | P1 |

- 근거: 인증 실패 핸들러 테스트 0건, HTTP 401/403·CSRF·permitAll 낙차 0건(`SecurityConfigAuthorizationTest.java:20-21` 자체 범위 한정), 테넌트 격리 0건(`setSchemaId`·스키마 전환 전무, `now-cm-multi-tenant` 테스트 없음), `@SpringBootTest` 1개(단언 0)·`@DataJpaTest`·`@WebMvcTest` 0건, 무테스트 구현 모듈(`security-impl` 17파일, am/hr persistence-jpa, corp/ct/login 도메인 전체).
- 영향: Stage 04의 F-04-003/004/005 등 HIGH 결함이 현재 테스트로는 검출 불가 — 회귀 시 무경고.
- 최소 개선안: ① F-04 시나리오 테스트(§8.2 빠진 시나리오 우선순위순), ② `SecurityConfigAuthorizationTest`에 standaloneSetup+필터 체인 실행 케이스 1개 추가, ③ multi-tenant 스키마 전환 통합 테스트 1개(전제: F-04-004 보강 후).
- 완료 검증: 보고서 §8.2 "빠진 시나리오" 상위 3종의 테스트 존재.

### [F-05-003] 결함을 은폐하는 테스트 — 키 불일치 복제·빈 본문·이름 불일치·약단언

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | D |
| 발견 유형 | 자체 결함(테스트 품질) — F-04-005 은폐 확정 |
| 원인 프로젝트 | `now-am`(테스트), `now-hr`(테스트) |
| 영향 프로젝트 | F-04-005 수정 작업(선행 조건) |
| 심각도 | Medium |
| 확신도 | 높음 (빈 본문·약단언은 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — AI가 이 테스트 패턴을 복제해 신규 도메인 테스트 작성 |
| 개선 우선순위 | P1 |

- 근거: ① `DefaultAmModelInterServiceCacheInvalidationTest.java:90,111,135`·`DefaultAmCacheInvalidationServiceTest.java:41-73` — put 키(`compOid:PREFIX:userOid`)와 remove 키(`PREFIX:userOid`) 불일치를 검증하지 못하게 동일 잘못 키 복사, ② `DefaultAmRoleSubjectServiceTest.java:230` 빈 본문(`{}` — 대조: `DefaultAmResourceServiceTest.java:44`는 본문 존재), ③ "afterClearAll" 이름 3건 본문 불일치, ④ `HrGroupUserPeriodOverlapTest.java:75,131` `assertThrows(RuntimeException.class)`(어떤 런타임 예외든 통과), ⑤ `BdsHrWebServerApplicationTests` 단언 0.
- 최소 개선안: 키 조립 단일화(F-04-005 개선안) 후 테스트를 실제 put→remove→get 라운드트립으로 재작성, 빈 테스트·이름 불일치 정리, 예외 타입·에러 코드 지정.
- 완료 검증: 리펙터 후 테스트가 F-04-005 결함을 역방향으로 검출하는지(고의 키 불일치 주입 시 실패) 확인.

### [F-05-004] 인덱스 공백 — am·login·ct 0건, hr 1건 vs cms 31건

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | E |
| 발견 유형 | 자체 결함(정적 위험 — 데이터 규모 의존) |
| 원인 프로젝트 | `now-am`·`now-login`·`now-ct`·`now-hr` 엔티티 |
| 영향 프로젝트 | 로그인 경로·트리 조회·이력 누적 쿼리 |
| 심각도 | Medium(정적 위험, 미측정) |
| 확신도 | 높음(선언 부재 사실) / 성능 영향은 규모 의존 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — 신규 도메인이 hr/am 패턴(제약·인덱스 없는 엔티티)을 복제 |
| 개선 우선순위 | P2 |

- 근거: @Index 선언 수(am 0, login 0, ct 0, hr 1, corp 2, share 3, cms 31 — 전수 카운트). 핵심: `AmRoleSubjectEntity.java:38-44` 유니크 선행 컬럼이 `role_oid`라 `subject_oid`(로그인 경로 `AmRoleJPAdapterRepository.java:253-270`) 조건에 무용, `now_hr_user`·`now_hr_group_user` 무인덱스(조건 컬럼 userOid/groupOid/orgYn), `now_login_*` 이력·동시 로그인 검사 무인덱스, `now_cms_board.full_path` prefix 검색 무인덱스(E-2).
- 반대 근거: 스키마 단위 테넌트로 스캔 범위가 회사 스키마로 한정, cms는 정합 사례로 기준 제공.
- 최소 개선안: DBML에 인덱스 정의 추가 후 엔티티 재생성(GenTest 승인 절차 준수) — 우선순위는 role_subject(userOid 조건), hr_user(user_id), login 이력(userOid·expired), cms_board(full_path).
- 완료 검증: DBML↔엔티티 인덱스 전수 일치 + P-1/P-2 측정에서 full scan 부재.

### [F-05-005] 다중 인스턴스 확장 전제 부재 — 캐시·비동기·세션·스케줄러

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | E |
| 발견 유형 | 자체 결함(확장성 전제 — 현재 단일 인스턴스는 정상 동작) |
| 원인 프로젝트 | `now-cm-cache`·`CacheConfig`·`AsyncConfig`·스케줄러 |
| 심각도 | Medium |
| 확신도 | 높음(캐시 불일치는 코드 주석이 자체 명시) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 근거: `AbstractLocalSolidCache.java:11-23`("다른 인스턴스의 로컬 캐시를 무효화하지 않는다" 주석), `CacheConfig.java:77,89,103,116,129` 프로퍼티 키 `{` 오타 5곳(외부 설정 불가·항상 기본값 60) + `:152-160` 등록 누락 3종, `AsyncConfig.java:19-32` 하드코딩(10/50/100·CallerRunsPolicy — 후처리가 요청 스레드 전이), ShedLock 의존 0건(스케줄러 2종 N배 중복), spring-session 0건(인메모리 세션), `AbstractHttpParamService.java:115,225` 파라미터 맵 세션 축적.
- 최소 개선안: ① `{` 오타 정정·등록 누락 정리, ② Async 풀 설정 외부화·거부 정책 검토, ③ ShedLock 도입(다중 인스턴스 계획 시), ④ 파라미터 맵 세션 저장의 용도·만료 명시.
- 완료 검증: 설정 키로 TTL/사이즈 오버라이드 가능, 2인스턴스 권한 반영 지연 측정(P-5).

### [F-05-006] 운영 관측·헬스체크 부재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | I, E |
| 발견 유형 | 검증 공백 + 자체 결함 |
| 원인 프로젝트 | `now-admin-mvc-server`(설정·컨트롤러) |
| 심각도 | Medium |
| 확신도 | 높음 (엔드포인트 매핑 부재 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 근거: `/server/alive`·`/api/server/alive`가 보안 화이트리스트에만 등재되고 컨트롤러 매핑이 존재하지 않음(전수 grep — 헬스체크 404), GraphQL `isAlive`는 `Mono.just(true)`(`RootGqlController.java:21-24`, DB 미검사 — liveness도 아님), actuator/micrometer 0건(전수), log4j2 롤오버 `LOGBACK_ROLLINGPOLICY_*` sys 프로퍼티 미설정 + `DefaultRolloverStrategy` 주석(총량 상한 미적용).
- 최소 개선안: ① readiness 엔드포인트 구현(DB ping 포함) 또는 화이트리스트 경로 정리, ② actuator+micrometer 최소 도입(헬스·풀·HTTP 지표), ③ 롤오버 정책 필수화.
- 완료 검증: 헬스체크 200 + 지표 노출 확인.

### [F-05-007] 마이그레이션 도구 부재 — 배포 기본값이 데이터 소실 등급

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | I, H |
| 발견 유형 | 검증 공백 + 자체 결함(운영 사고 등급 — F-04-011 연계) |
| 원인 프로젝트 | `now-admin-mvc-server`(application.yml)·저장소 전체 |
| 심각도 | High(잠재 — 배포 구성 미확인) |
| 확신도 | 높음(설정 사실) / 배포 실태는 미확인 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P1 |

- 근거: `application.yml:15-18,132,149-150` — 활성 프로필 `test` + `ddl-auto: create`가 배포 기본값. 운영 jar를 프로필 오버라이드 없이 기동하면 스키마 재생성(데이터 소실) + H2 시드·콘솔 노출. Flyway/Liquibase 의존 0건(전수), 롤백 시 애플리케이션 파일 교체만 가능하고 데이터 복구와 분리 불가, 마이그레이션 문서 부재.
- 최소 개선안: ① prod 프로필 + `ddl-auto: validate`(F-04-011 공통), ② 마이그레이션 도구 도입 또는 운영 DDL 관리 절차 문서화, ③ 배포 체크리스트(프로필·키·헬스체크·롤백).
- 완료 검증: prod 프로필 기동 시 기존 스키마 보존 확인.

### [F-05-008] `security-impl` bootJar 재현성 미검증 — Stage 01 미확인의 부분 해소

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | I |
| 발견 유형 | 검증 공백 |
| 원인 프로젝트 | `now-inter:security-impl`(build.gradle) |
| 심각도 | Low~Medium |
| 확신도 | 중간(산출물 상태 기반 추론) |
| 확인 상태 | 추가 검증 필요(빌드 승인 시 1회) |
| AI 복제 위험도 | R1 |
| 개선 우선순위 | P2 |

- 근거: `security-impl/build.gradle:2` boot 플러그인 적용, main 클래스 없음(전 저장소 main 4개 중 미포함), `build/libs`에 `-plain.jar`만 존재 → `:now-inter:security-impl:bootJar`는 main 미해석 실패 가능성, 루트 `./gradlew build`의 성공 여부가 미확인 상태로 남는다. Stage 01 예상("bootJar 산출 위험")의 실측 근거.
- 최소 개선안: bootJar `enabled=false` 선언(라이브러리 모듈 관례 — `now-cm-webmvc-boot/build.gradle:18-20` 참조) 또는 플러그인 제거.
- 완료 검증: 루트 `build` 1회 성공(승인 시) 또는 태스크 비활성 확인.

### [F-05-009] Google OAuth client secret 저장소 커밋

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C(보안 — Stage 04 범위의 신규 사실로 이 단계에서 발견·기록), I |
| 발견 유형 | 자체 결함(자격증명 노출 — 값 미기재) |
| 원인 프로젝트 | `now-admin-mvc-server`(SnsConfig) |
| 심각도 | High(잠재 — 클라이언트 교향·토큰 발급 위조 가능성, 유효성은 미확인) |
| 확신도 | 높음 (오케스트레이터 직접 확인: `@Value` 기본값으로 client ID·secret 커밋) |
| 확인 상태 | 정적 확인 (유효성·회전 상태는 추가 검증 필요) |
| AI 복제 위험도 | R3 — "시크릿을 코드 기본값으로" 패턴 복제 |
| 개선 우선순위 | P1 |

- 근거: `now-mvc-server/.../config/SnsConfig.java:27-28` — Google OAuth client ID·secret이 `@Value("${sns.google.client.secret:...}")` 기본값으로 하드코딩. F-01-001(Nexus 평문)·F-04-007(정적 암호키)와 합쳐 시크릿 3계열이 저장소 이력에 존재 → 유출 전제 시 회전 없이 무효화 불가.
- 최소 개선안: ① 해당 secret Google 콘솔에서 폐기·재발급(회전), ② 기본값 제거·환경 설정 주입, ③ 시크릿 관리 정책 문서화(F-04-007과 통합).
- 완료 검증: 저장소에 시크릿 값 0건 + 신규 secret이 외부 주입으로 동작.

### [F-05-010] 활성 절대경로 테스트 3건 + OS 편중 문서 — F-02-009 확장

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | M, D |
| 발견 유형 | 자체 결함(이식성) |
| 원인 프로젝트 | `now-cm-client`(테스트 2), `now-cm-gen`(AbstractSourceGenTest) |
| 심각도 | Medium |
| 확신도 | 높음 (3건 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 근거: `ClientHttpApiTest.java:158`·`CmClientApiManagerTest.java:75`(개발자 로컬 properties 파일 + localhost:8031/8041 실서버 의존, `@Disabled` 없음), `AbstractSourceGenTest.java:10`(생성기 basePath — 엉뚱한 경로 기록 위험). 문서의 실행 예시가 `./gradlew.bat` 편중(71개 문서, `source-generation-workflow.md:70-77` PowerShell 블록만), `.gitattributes` 4행(`* text=auto` 부재).
- 최소 개선안: basePath 시스템 프로퍼티/`-D` 인자화, 클라이언트 테스트 조건부 skip(`@EnabledIfSystemProperty`), 문서에 POSIX 명령 병기.
- 완료 검증: 절대경로 문자열 전수 0건(주석 제외), 타 환경 테스트 실행 확인.

### [F-05-011] 신규 환경 온보딩 재현성 부재 — JDK 25 자동 프로비저닝 없음·빌드 성능 설정 전무

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | M |
| 발견 유형 | 검증 공백 |
| 원인 프로젝트 | 저장소 루트(빌드 구성·README) |
| 심각도 | Medium |
| 확신도 | 높음(설정 사실) |
| 확인 상태 | 정적 확인(실행 성공 여부는 미실행) |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 근거: toolchain 25(`build.gradle:81-87`)에 foojay resolver·자동 다운로드 설정 부재 → JDK 25 미설치 환경은 구성 단계 실패, 설치 절차 문서 없음(README 1줄), `gradle.properties`에 parallel/caching/Xmx 전무(100+ 모듈 빌드 비용), 신규 세션 최소 절차 문서 부재(본 보고서 §14 초안 제시).
- 최소 개선안: foojay resolver 추가, JDK 25·검증 명령(§9)을 포함한 온보딩 문서, Gradle 성능 설정.
- 완료 검증: 클린 환경에서 §14 최소 절차로 컴파일+모듈 테스트 성공.

### [F-05-012] Git/Worktree·미커밋 보호·이슈 소스의 문서-실제 불일치

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | M |
| 발견 유형 | 자체 결함(운영 정합성) + 프로젝트 문서 부정확(하위 문서 모순) |
| 원인 프로젝트 | Git 운영 실태, `aiworks/agents/issue-tracker.md` |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 근거: ① `../wt/`에 task133·task134 디렉터리 잔여(등록 worktree는 원본 1개뿐 — AGENTS.md §8 절차와 실제 불일치), ② `local/task117`에 `origin` upstream 설정(§8 "원격 push 금지"가 문서 규율에만 의존), ③ hook 0건(pre-commit/pre-push 부재 — 미커밋 변경·GenTest 사고에 기술적 보호 없음), ④ `.scratch/workflow/state` 파일 21개(Stage 06 전수 확인 — 본 보고서 초안의 23개는 `.`·`..` 포함 집계 오류)가 전부 무시 대상(새 AI 세션은 진행 이력 상실), ⑤ 이슈 소스 3중(AGENTS.md: GitHub/GitLab 공식 vs issue-tracker.md: aiworks/scratch vs 실제 .scratch state).
- 최소 개선안: ① wt 잔여물 정리 승인, ② upstream 해제 스크립트/가이드, ③ pre-commit(금지 명령·보호 경로), ④ state 요약의 docs 동기화, ⑤ 이슈 소스를 AGENTS.md 기준으로 하위 문서 정정.
- 완료 검증: 문서 절차와 실제 상태 일치 검사(스크립트 가능).

### [F-05-013] AI 지침 SSOT 중복·드리프트 — 스킬 2벌·허위 모듈 규정·빈 런타임 설정

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | M (O — Stage 06 전달 사항 포함) |
| 발견 유형 | 기술 부채 + 프로젝트 문서 부정확 |
| 원인 프로젝트 | `.opencode/`, `aiworks/coding-agent/` |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — 낡은 지침이 신규 세션에 로드·복제 |
| 개선 우선순위 | P2 |

- 근거: `aiworks/coding-agent/opencode/`(12파일)와 `.opencode/`가 병행 존재(스킬 2벌 — SSOT 불명, F-01-002 계열), `.opencode/memory/module_rules.md`가 존재하지 않는 모듈(`:auth-service` 등)을 규정(드리프트 실증), `.opencode/opencode.json` 사실상 비어 있음(권한·모델·instructions 미설정), graphify CLI가 저장소 의존로 선언되지 않고 `graphify-out/`이 무시 대상(클론 직후 AGENTS.md §9 지시가 공허).
- Stage 06 전달: 승인 게이트의 기계적 검증 불가(문서·state front matter만, hook/CI 0건 — "승인 없는 커밋"을 기술적으로 차단할 수단 없음)은 O(AI 작업 통제) 영역의 본격 평가 대상.
- 최소 개선안: ① 스킬·명령 단일 소스 확정(또는 병행 이유 문서화), ② `module_rules.md` 현행화·삭제, ③ graphify 설치·fallback 절차 문서화.
- 완료 검증: 중복 지침 0건·모듈명 실재 일치.

## 11. 실행 기록 (§8.7)

| 명령 | 실행 여부 | 결과 | 사유 |
|---|---|---|---|
| 빌드·테스트 일체 | 미실행 | — | 작업지시자 결정(2026-12-02): 정적 평가만 — 승인 제한(미실행 사유 분류) |
| `git status`·`git worktree list`·`git ls-files`(읽기 전용) | 실행 | 외부 변경 감지(project-eval.md 수정·`docs/evaluation/` 미추적·wt 잔여물 확인) | EVAL-00 허용 범위(상태 확인) |

- 조사: 읽기 전용 레인 3개 병렬(D 테스트 충분성, E/I 성능·빌드·운영, M AI 환경) + 오케스트레이터 직접 재검증 5건(빈 테스트 본문, 루트 test 태스크 주석, log4j2 존재, `/server/alive` 매핑 부재, SnsConfig OAuth secret).
- 성능 수치·커버리지: 미측정(§6 명시). 측정 전제: 계측 수단 도입(F-05-006) + 운영 후보 DB.
- 발견 ID: F-05-001 ~ F-05-013 신규 발급. 기존 발견과 중복 없음 확인(F-02-009·F-04-005·F-04-007·F-01-001/003은 확장·연계로만 기록).
- 서술 정정: F-04-008의 "logback 부재 → 기본 콘솔" → log4j2-spring.xml 존재(마스킹 부재·총량 상한 미적용은 유지). 회차 README §9.2에 재평가 기록.
- 소스·설정·기존 문서 변경: 없음(평가 결과 파일만 생성·갱신). 외부 미커밋 변경(`project-eval.md`, `docs/evaluation/`)은 보존.

## 12. 후속 평가 전달 정보

- **완료한 평가 범위**: 공통 테스트·빌드·운영 환경(shared) — D=2/E=2/I=1/M=2, P1 5건 포함 신규 발견 13건.
- **Stage 06 전달(공통 AI 기준 적합성)**: ① 승인 게이트 기계적 검증 불가(문서·state만, hook/CI 0) — O 영역 핵심 평가 대상, ② AI 지침 SSOT 드리프트(F-05-013), ③ 테스트 은폐 패턴(F-05-003)이 AI 생성 테스트에 복제될 위험, ④ GenTest 무단언 실행이 "통과"로 오인되는 AI 보고 위험(F-05-001).
- **Stage 03 전달(개별 프로젝트 평가 시)**: corp/ct/login 도메인은 구현 대비 테스트 0(품질 평가의 검증 한계 명시 필요), am 캐시·hr 기간 테스트의 은폐 수정(F-05-003), 인덱스·제약 신규 추가 시 GenTest 승인 절차.
- **작업지시자 확인 필요**: 빌드 실행 승인(잔여 — `security-impl` bootJar·toolchain·의존성 해석 1회 실증), 시크릿 회전 정책(F-05-009·F-04-007·F-01-001 통합), `../wt/` 잔여물·`local/task117` upstream 정리, CI 도입 시점, 다중 인스턴스 운영 계획 여부(F-05-005 전제).
- **성능 측정 제안**: §6 P-1~P-10 중 P-1(로그인 경로)·P-2(트리)·P-3(무제한 list) 우선 — 계측 도입 후 운영 후보 DB에서 실시, 판정 기준은 §6 표.
