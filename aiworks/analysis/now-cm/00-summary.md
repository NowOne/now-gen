# now-cm 종합 분석 보고서 (2026-10-11 재분석)

> **대상:** `D:\now_works\now-msa\now-cm` (33개 모듈, 운영 소스 372개 Java 파일)
> **기준 HEAD:** `b50276cdb` (working tree clean)
> **산출 언어:** 한국어
> **이전 분석:** 76건 (H19 / M37 / L20) → **현재 90건 (H21 / M40 / L29)**
> **참조:** [01-code-smells.md](01-code-smells.md) · [02-performance.md](02-performance.md) · [03-spring-best-practices.md](03-spring-best-practices.md) · [04-exception-handling.md](04-exception-handling.md)

---

## 0. 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-11 |
| 분석 대상 | `D:\now_works\now-msa\now-cm` 운영 소스 |
| 기준 커밋 | `b50276cdb` (formatter 적용) |
| 분석 대상 파일 수 | **372** Java 파일 (운영 소스, `git ls-files '*.java'`) |
| 프레임워크 기준 | Spring Boot 4.1.1 / Spring Framework 7.0.8 / JDK 25 |
| 분석 방식 | 4개 specialist 레인 병렬 (code-smells / performance / spring / exception) + 정적 소스 검증 |
| 분석 도구 | `ast_grep_search` / `grep` / `read` / 각 finding 라인 단위 재확인 |
| 제외 경로 | `now-cm/now-cm-gen/**`, `**/build/**`, `**/target/**`, `**/bin/**`, `**/src/test/**`, `**/.gradle/**` |

---

## 1. 영역별 finding 집계

| 영역 | 문서 | 총건 | 🔴 High | 🟡 Medium | 🔵 Low |
|---|---|---:|---:|---:|---:|
| 코드 스멜 & 가독성 | [01-code-smells.md](01-code-smells.md) | **28** | 8 | 14 | 6 |
| 성능 & 효율성 | [02-performance.md](02-performance.md) | **20** | 3 | 8 | 9 |
| Modern Java & Spring | [03-spring-best-practices.md](03-spring-best-practices.md) | **22** | 3 | 10 | 9 |
| 예외 처리 & Null 안전성 | [04-exception-handling.md](04-exception-handling.md) | **20** | 7 | 8 | 5 |
| **합계** | — | **90** | **21** | **40** | **29** |

> 이전 76건 대비 +14건 증가(High +2 / Medium +3 / Low +9). 신규 finding 비중이 큰 영역: 코드 스멜(+9), 성능(+3), 예외(±0), Spring(+3).

---

## 2. 이전 분석 대비 변화

| 영역 | 이전 | 현재 | 신규 | 잔존 | 해결 | 부분 해결 |
|---|---:|---:|---:|---:|---:|---:|
| 코드 스멜 | 19 | 28 | 15 | 9 | 3 | 3 |
| 성능 | 17 | 20 | 9 | 10 | 5 | 2 (4건) |
| Spring | 18 | 22 | 3 | 14 | 2 | 0 |
| 예외 처리 | 22 | 20 | 12 | 8 | 9 | 0 |
| **합계** | **76** | **90** | **39** | **41** | **19** | **5** |

### 2.1 해결된 핵심 결함 (사용자 리팩토링으로 해소)

| # | 결함 | 영역 | 해소 방식 |
|---|---|---|---|
| 1 | `CmErrorCode` i18n 키 오타 (`errro.type.mismatch`) | 예외 | `error.type.mismatch`로 수정 |
| 2 | `StaticCryptoService.clear()` 무효화 루프 | 코드/예외 | throw 변경, 키 폐기 실패 시 예외 전파 |
| 3 | restclient 컨트롤러 100줄 복붙 | 코드 | `AbstractRepositoryRestController` + `executeResponse` 템플릿으로 통합 |
| 4 | `SearchUtil` `? true : false` 삼항식 | 코드 | switch expression으로 리팩토링 |
| 5 | `Pattern.matches` 재컴파일 | 성능 | `PatternValidator`에 `PATTERN_CACHE` (ConcurrentHashMap) 도입 |
| 6 | 캐시 Write-Behind `CompletableFuture.runAsync` | 성능 | `cacheExecutor.execute(...)` 직접 호출로 제거 |
| 7 | `digestMsg(InputStream)` 미종료 | 성능 | `finally`에서 `in.close()` |
| 8 | `JpaCriteriaSupport` `DOT_PATTERN` | 성능 | static 상수로 추출 |
| 9 | `GqlSchemaMappingAspect` 리플렉션 | 성능 | `fieldCache`/`pathCache` ConcurrentMap 도입 |
| 10 | 전역 예외 핸들러 부재 | 예외 | `AbstractExceptionHandler`/`AbstractGlobalExceptionHandler`/`AbstractGlobalRestExceptionHandler` 추가 |
| 11 | `CmException` Builder + 불변 dataMap | 예외 | 도메인 예외 구조 재정비 |
| 12 | `@Value` 필드 주입 (HTTP Action) | Spring | 일부 `AbstractHttpAction` 생성자 파라미터 주입으로 전환 |

### 2.2 부분 해결 (일부 경로만 해소)

| # | 결함 | 잔존 부분 |
|---|---|---|
| 1 | H-1 `addAll` 배치 | `AbstractJPAAdapter`는 BATCH_SIZE=100, 그러나 `AbstractCmService`는 단건 `add` 루프 잔존 (PF-0004) |
| 2 | M-2 `DateTimeFormatter` 캐시 | `toStr` 적용, 파싱 경로(`toLocalDateTime` 182행·`toTimeMillis` 207행) 미적용 (PF-0005) |
| 3 | M-3 `replaceAll` 정규식 | `DataNormUtil`은 `NON_DIGIT` 상수로 해결, `MaskingUtil.onlyDigits` 잔존 (PF-0012) |
| 4 | M-7 인메모리 Map 복사 | `listAll()`은 unmodifiableMap, `get()`은 매번 `new HashMap<>(data)` 잔존 (PF-0014) |

### 2.3 신규 39건 카테고리 (재분석에서 새로 발견)

| 카테고리 | 신규 건수 | 대표 사례 |
|---|---:|---|
| **기능 결함** | 1 | `InterActionRegistry` 빈 snapshot 순회 → 액션 미등록 (PF-0003, High) |
| **불변성 계약 결함** | 1 | `JwtKey` 생성자 `List.copyOf`/`Map.copyOf` → 후속 `parse()`가 `UnsupportedOperationException` (PF-0007) |
| **데이터 계층 결함** | 2 | `AbstractJPAAdapter` `getFetchJoin` N+1, `findAllEntity` 무제한 |
| **인코딩/Mojibake** | 5 | 한글 주석 깨짐 5개 파일 (CS-0006, CS-0010) |
| **거대 dead code** | 3 | 70줄 `SchemaMultiTenantConnectionProvider` 주석, `Holder.set()` 빈 메서드, `ClientHttpApi` `if (publicKey == null) {}` |
| **자동생성 TODO** | 3 | `// TODO Auto-generated catch block` 잔존 (EX-0001, CS-0008 외) |
| **조건 반전 결함** | 1 | `AbstractHttpModelService.initExtJsVersion` (SP-003, High) |
| **Dead infra** | 1 | `CmRequestContextTaskDecorator` 등록 안 됨 (SP-020) |
| **Self-invocation 트랜잭션 우회** | 1 | `AbstractSolidCacheService`/`AbstractTreeService` 외부 진입 메서드에 `@Transactional` 누락 (SP-013) |
| **예외 메시지 사용자 노출** | 1 | `AbstractGlobalRestExceptionHandler`에서 `e.getMessage()` 그대로 반환 (EX-0014) |
| **`catch (Throwable)`** | 1 | `GqlSchemaMappingAspect:79` (EX-0015) |
| **null NPE** | 4 | `ClientHttpApi` config null, `AbstractClientApiManager` config null/인덱스, `MsOIDCSnsAuthService` issuer null, `request.getData()` NPE |
| **반복 객체 생성/캐시 미적용** | 4 | `getOrLoad` 122줄 거대 메서드, `OIDC IDTokenValidator` 매 호출, JWK Base64 재계산, `MessageDigest.getInstance` |
| **컬렉션 O(N²)** | 1 | `CmPathNode.addChild` DFS + contains (PF-0008) |
| **오타/문자열 결함** | 1 | `CmRequestContextFilter.DEFAULT_TENANT = "pubilc"` (CS-0017) |
| **HTML escape 미흡** | 1 | `AbstractTemplateHttpService` HTML append (SP-019) |
| **데이터 흐름 결함** | 1 | `JwtKey` 불변 후 add/put (PF-0007) |
| **자원 정리/close** | 2 | `AbstractBaseCryptoService` close 무음, `DefaultInitKeyService` close 누락 |
| **I/O·I18N·문서** | 6 | 위 카테고리 외 기타 |

---

## 3. Top 10 우선 개선 (영역 통합)

| # | ID | 영역 | 제목 | 모듈 | 심각도 | 영향 |
|---|---|---|---|---|:---:|---|
| 1 | **PF-0003** | 성능 | `InterActionRegistry` 빈 snapshot 순회 → 액션 등록 안 됨 | now-cm-action | 🔴 H | **기능 결함** — `getAction()`이 항상 `NOT_FOUND` |
| 2 | **SP-003** | Spring | `AbstractHttpModelService.initExtJsVersion` 조건 반전 | now-cm-webmvc | 🔴 H | EXTJS 버전 분기 반전 → 잘못된 JS 로딩 |
| 3 | **EX-0002** | 예외 | `PkiCryptoParam.clear()` 키 폐기 실패 무음 (보안) | now-cm-crypto | 🔴 H | 민감 키 메모리 잔존, 모니터링 불가 |
| 4 | **PF-0007** | 성능 | `JwtKey` `List.copyOf` 후 `parse()` add/put → `UnsupportedOperationException` | now-cm-token-jwt | 🔴 H | 토큰 기반 키 생성 시 런타임 크래시 |
| 5 | **CS-0002** | 코드 | `AbstractBaseCryptoService` 899줄 God Class | now-cm-crypto | 🔴 H | 단일 책임 위반, 변경 파급 큼 |
| 6 | **CS-0003** | 코드 | `ClientHttpApi.call()` 110줄 거대 메서드 + dead code | now-cm-client | 🔴 H | 가독성/테스트성 저하, 숨은 결함 |
| 7 | **EX-0001** | 예외 | `AbstractFileUploadController` `printStackTrace()` + TODO | now-cm-webmvc-upload | 🔴 H | 고아 파일, 로그 누락, APM 미수집 |
| 8 | **PF-0001** | 성능 | `findAllEntity` 무제한 `findAll()` | now-cm-data-jpa | 🔴 H | OOM 위험, 응답 지연 |
| 9 | **PF-0002** | 성능 | `getFetchJoin` 빈 맵 → DTO 변환 시 N+1 | now-cm-data-jpa | 🔴 H | 목록 조회 시 쿼리 1+N 회 발생 |
| 10 | **SP-001/002** | Spring | 구성 베이스 `@Value` 필드 주입 (쿠키/메시지) | now-cm-webmvc-boot | 🔴 H | 테스트성/계약 가시성 저하 |

### 3.1 Cross-Cutting 결함 (여러 영역에서 동시 지적)

| 대상 | 코드 | 성능 | Spring | 예외 | 심각도 |
|---|:---:|:---:|:---:|:---:|:---:|
| `AbstractBaseCryptoService` (God Class 899줄) | ✅ | — | — | ✅(close) | 🔴 H |
| `ClientHttpApi.call()` (110줄 + dead if) | ✅ | — | — | ✅(null) | 🔴 H |
| `AbstractJPAAdapter` (isOrigin 무시 + 무제한 + N+1) | ✅ | ✅ | — | — | 🔴 H |
| `StaticCryptoService.clear()` (보안) | ✅ | — | — | ✅ | 🔴 H |
| `AbstractFileUploadController` (printStackTrace) | ✅ | — | — | ✅ | 🔴 H |
| `AbstractClientApiManager` (FQCN/빈 catch) | ✅ | — | — | ✅ | 🔴 H |
| `@Value` 필드 주입 (구성 베이스) | ✅ | — | ✅ | — | 🔴 H |

> **의미**: 동일 모듈·클래스가 여러 영역 결함을 동시에 보유. 우선순위 결정 시 **Cross-Cutting 결함**을 단일 묶음으로 처리하면 수정 효율이 높다.

---

## 4. 모듈별 위험 매트릭스

| 모듈 | finding | High | 관찰 |
|---|---:|---:|---|
| `now-cm-crypto` | **17** | 5 | God Class(899줄), `clear()` 무음, 키 폐기 실패 무음, DRBG static, `MessageDigest` 반복, `JCE` 객체 캐시 부재, `BandiLicense` |
| `now-cm-data-jpa` | **9** | 4 | `findAll` 무제한, `getFetchJoin` N+1, `isOrigin` 무시, `JpaCriteriaSupport` `traversePath` 잔존, DTO `Response.data` null |
| `now-cm-webmvc` | **12** | 2 | 250줄 복붙(`AbstractTemplateHttpService` ↔ `AbstractTemplateHtmlHttpAction`), `initExtJsVersion` 조건 반전, self-invocation, `getParameterMap` 복사, `MessageConverter` 1MB 하드코딩, HTML escape 미흡 |
| `now-cm-webmvc-boot` | **6** | 2 | `@Value` 필드 주입(쿠키 6개·메시지 2개), `AbstractCommonBeanConfig` 가변 필드, `TaskDecorator` 미등록 |
| `now-cm-webmvc-upload` | **3** | 1 | `printStackTrace`+TODO, `getOrLoad` 122줄, `Param` DTO null getter |
| `now-cm-client` | **5** | 1 | `ClientHttpApi.call` 110줄, `RequestParam` DTO 방어적 복사, `bind()` 동기화 + `getDeclaredConstructor` 리플렉션 |
| `now-cm-cmm` | **7** | 1 | `StaticCryptoService.clear` 잔존, `CmException` builder 500 패턴, `NetUtil` 매직 넘버, `Utf8Code` 매직 넘버, `SearchUtil` IN `contains` O(n), `ClrUtil` `UnsupportedOperationException` |
| `now-cm-token-jwt` | **3** | 1 | `JwtKey` 불변 후 add/put, `IDTokenValidator` 매 호출, `getJwkList` Base64 재계산 |
| `now-cm-sns` | **4** | 1 | `MsOIDCSnsAuthService` issuer null, `getJWTClaimsSet` 중복, `parallelStream`, `Scope.parse` 캐시 미사용 |
| `now-cm-cache` | **3** | 0 | `removeByPrefix` 네트워크 홉, `LocalDistSolidCache` self-invocation, 키 set HashSet |
| `now-cm-graphql` | **3** | 0 | `catch (Throwable)`, OID IN `toList`, GqlSchemaMapping 리플렉션 캐시 OK |
| `now-cm-action` | **1** | 1 | **`InterActionRegistry` 빈 snapshot (기능 결함)** |
| `now-cm-validator` | **2** | 0 | `Pattern` 캐시 OK, `TypeCastUtil` 다중 캐스트 |
| `now-cm-graphql-controller` | **2** | 0 | GraphQL 어드바이스, OID IN |
| `now-cm-security-cert-bc` | **1** | 0 | `BcSelfSignedCertificateService` |
| `now-cm-token` | **1** | 0 | `TokenResType` enum |
| `now-cm-data` | **1** | 0 | `SearchParam` |
| 기타 (passwd/data/event/multi-tenant/web/...) | 10 | 0 | 낮은 밀도 |
| **합계** | **90** | **21** | |

---

## 5. 해결/잔존 추이 (이전 분석 → 현재)

```
                 이전(76)  ──▶  현재(90)
                 H19/M37/L20   H21/M40/L29
                                    │
                ┌───────────────────┴───────────────────┐
                ▼                                       ▼
        해결 19건 (25%)                          잔존 41건 (46%)
        - i18n 오타 (EX)                        - @Value 필드 주입 (SP-001/002)
        - clear() 무효화 (EX)                   - God Class 899줄 (CS-0002)
        - 컨트롤러 복붙 (CS)                     - getFetchJoin N+1 (PF-0002)
        - SearchUtil 삼항 (CS)                  - findAll 무제한 (PF-0001)
        - Pattern 캐시 (PF)                     - InterActionRegistry 빈 snapshot (PF-0003)
        - digest close (PF)                     - printStackTrace (EX-0001)
        - DOT_PATTERN (PF)                      - JwtKey 불변 add/put (PF-0007)
        - GqlSchema 캐시 (PF)                   - PkiCryptoParam clear 무음 (EX-0002)
        - 전역 핸들러 신설 (EX)                  - AbstractFileUploadController TODO
        - CmException Builder (EX)              - ClientHttpApi 110줄 + dead if
        - HTTP Action @Value 전환 (SP)           - DEFAULT_TENANT 오타 (CS-0017)
                                                - initExtJsVersion 조건 반전 (SP-003)
        신규 39건 (43%)                          부분 해결 5건 (6%)
        - 인코딩 깨짐 5건                        - addAll 단건 루프 (PF-0004)
        - dead code 3건                         - DateTimeFormatter 파싱 (PF-0005)
        - TODO 잔존 3건                         - replaceAll MaskingUtil (PF-0012)
        - self-invocation (SP-013)              - get() Map 복사 (PF-0014)
        - TaskDecorator 미등록 (SP-020)         - 미해결 추적용 (PF-0005)
        - 조건 반전 (SP-003)
        - dead 클래스 2개 (SP-021)
        - 외 31건
```

---

## 6. 4단계 개선 로드맵

### 6.1 Phase 1: 즉시 (1~2일, Hotfix)

**목표:** 기능/보안 결함 차단.

| ID | 액션 | 파일 | 효과 |
|---|---|---|---|
| PF-0003 | `InterActionRegistry` 생성자에서 `actionMap` 직접 복사 | `now-cm-action/.../InterActionRegistry.java:22-26` | 액션 등록 정상화 |
| EX-0002 | `PkiCryptoParam.clear()` 실패 시 throw + 로깅 | `now-cm-crypto/.../PkiCryptoParam.java:215-226` | 키 폐기 실패 가시화 |
| PF-0007 | `JwtKey` 불변화 시점 조정 또는 `parse()`에 가변 List 사용 | `now-cm-token-jwt/.../dto/JwtKey.java` | 런타임 크래시 차단 |
| EX-0001 | `printStackTrace` → `logger.warn(..., e)` + `CmException` | `AbstractFileUploadController.java:78-81` | 고아 파일 추적 |
| SP-003 | `initExtJsVersion` 조건 반전 수정 | `AbstractHttpModelService.java` | EXTJS 버전 분기 정상화 |
| EX-0014 | `AbstractGlobalRestExceptionHandler` 메시지 마스킹 | `AbstractGlobalRestExceptionHandler.java:32` | 내부 메시지 노출 차단 |

**체크리스트:** 기능 회귀 없음, 보안 로그 가시화, 테스트 케이스 추가.

### 6.2 Phase 2: 단기 (1주, 핵심 결함)

**목표:** Cross-Cutting 결함의 공통 부분 해결.

| 그룹 | 액션 | 모듈 |
|---|---|---|
| JPA 데이터 계층 | `findAll` 상한, `getFetchJoin` 기본 fetch 1개, `convertToDTO` 일관성 | `now-cm-data-jpa` |
| `@Value` → 생성자 주입 | `AbstractCommonBeanConfig`, `AbstractMessageConfig` 전환 | `now-cm-webmvc-boot` |
| 250줄 복붙 해소 | `TemplateModelSupport` 합성 컴포넌트 추출 | `now-cm-webmvc` |
| God Class 분해 | `AbstractBaseCryptoService` → `PkiOperations` / `MacOperations` / `HashOperations` | `now-cm-crypto` |
| `ClientHttpApi.call` 분해 | 110줄 → 4~5개 private 메서드 | `now-cm-client` |

**체크리스트:** 빌드 통과, 기존 테스트 보존, 신규 회귀 테스트.

### 6.3 Phase 3: 중기 (2주, 결함 일괄 처리)

**목표:** 잔존 41건 + 부분 해결 5건.

| 카테고리 | 건수 | 전략 |
|---|---:|---|
| null NPE | 4+ | `Objects.requireNonNull` + `@NonNull` 일괄 적용, `Optional` 도입은 호출 빈도 보고 결정 |
| 자원 close | 2 | try-with-resources 일괄 |
| self-invocation | 1 | 별도 Bean 추출 또는 `AopContext.currentProxy()` |
| Modern Java | 다수 | `record`, `sealed`, switch expression, `var` 일괄 적용 |
| `@Value` 잔존 | 다수 | `@ConfigurationProperties` 클래스 추출 |

### 6.4 Phase 4: 장기 (1개월, 구조 개선)

**목표:** 신규 39건의 잔존 + 도메인 예외 계층 신설.

| 액션 |
|---|
| 도메인 예외 계층 신설: `CmException` 외 `BusinessException`/`ValidationException`/`IntegrationException` |
| 캐시 정책 표준화: `AbstractSolidCacheService`/`AbstractTreeService` AOP 도입 |
| 트랜잭션 일관성: `@Transactional(readOnly=true)` 일괄 적용 + self-invocation 차단 |
| HTML escape: `AbstractTemplateHttpService` `append()` → `HtmlEscape` 적용 |
| `JwtKey` 구조 재설계: 빌더 + 불변 검증 |
| dead code 제거: `SchemaMultiTenantConnectionProvider` 주석, `Holder.set`, `ClientHttpApi` dead if |

---

## 7. 도메인 권고 (전 영역 통합)

### 7.1 아키텍처
1. **도메인 예외 계층 신설**: 비즈니스/검증/통합/보안 4개 카테고리 분리 (`CmException` → 4개 상위)
2. **JPA 데이터 계층 추상화 보강**: `getFetchJoin` 기본값을 `Collections.emptyMap()` → 최소 1개 fetch 권장
3. **God Class 분해**: 책임별 합성(Composition) 위임으로 전환
4. **구성 외부화**: `@Value` 다발 → `@ConfigurationProperties` 레코드 클래스

### 7.2 안전성
1. **`printStackTrace` 전면 금지** (빌드 검출: `grep -rn "printStackTrace" src/main` → 0건)
2. **try-with-resources 전면 적용** (`grep -rn "} finally {" src/main` 검토)
3. **null 검출** (`@NonNull`/`@Nullable` JSR-305 일괄 도입)
4. **민감 키 폐기 실패 throw** (현재 `catch (Exception)` + 로그 → throw 변경)

### 7.3 성능
1. **JPA N+1 빌드 차단**: `findAll()` 매칭 시 `@EntityGraph` 또는 `getFetchJoin` 강제
2. **JCE 객체 캐시**: `Cipher`/`MessageDigest`/`KeyFactory` `ThreadLocal` 캐시
3. **`parallelStream` 자제**: I/O 바운드 작업은 가상 스레드 또는 명시적 executor
4. **포매터/정규식 캐시**: 모든 `*Formatter.ofPattern` / `Pattern.compile`은 `static final` 상수화

### 7.4 Modern Java & Spring
1. **필드 주입 0건 정책** (`@Autowired` 필드, `@Value` 필드)
2. **DTO는 `record` 우선** (현재 `@Setter`/`@Getter` DTO 다수)
3. **switch expression / pattern matching** 전면 도입 (JDK 25)
4. **Spring Boot 4.0 deprecation 해소** (`javax.*` 0건, `WebSecurityConfigurerAdapter` 0건, `RestTemplate` 0건 확인)
5. **Lombok `@Data` 자제** (양방향 참조 시 toString 순환)

### 7.5 운영 관측성
1. **구조화 로깅**: SLF4J MDC + key-value 페어, `logger.warn("msg {}", arg, e)` 일관
2. **메트릭**: `AbstractExceptionHandler` 카운터, `AbstractBaseCryptoService` 캐시 히트율
3. **헬스체크**: Actuator 도입 (현재 부재)

---

## 8. 검증 방법론 (재현 가능성)

각 finding은 다음 절차로 재현/검증 가능:

```bash
# 1) working tree clean + 기준 커밋
git checkout b50276cdb

# 2) JCE 객체 캐시 결함 (PF-0011, PF-0013) — Cipher/MessageDigest 인스턴스화 횟수
grep -rn "Cipher.getInstance\|MessageDigest.getInstance" now-cm/now-cm-crypto/src/main

# 3) printStackTrace 검출
grep -rn "printStackTrace" now-cm --include="*.java" | grep -v test

# 4) N+1 후보 검출
grep -rn "convertListToDTO\|getFetchJoin" now-cm/now-cm-data-jpa/src/main

# 5) @Value 필드 주입 검출
grep -rn "@Value" now-cm --include="*.java" | grep -v "(@Value\| @Bean\| @ConfigurationProperties"

# 6) God Class 검출 (300줄+)
find now-cm -name "*.java" -path "*/src/main/*" | xargs wc -l | awk '$1>300'

# 7) 모듈별 finding 재현
cat aiworks/analysis/now-cm/00-summary.md
```

### 8.1 분석 도구 체인

| 도구 | 용도 | 결과 |
|---|---|---|
| `ast_grep_search` | 패턴 매칭 (Before/After) | 90건 finding 위치·라인 |
| `grep` | 보조 검색 | 인코딩/오타/매직넘버 |
| `read` | 코드 단편 확인 | 정확한 라인 번호 |
| `git log --oneline` | 변경 추적 | 사용자가 수정한 영역 추출 |
| `graphify-out/GRAPH_REPORT.md` | 모듈 의존성 | God 모듈 식별 |

---

## 9. 종료 보고 (요약)

### 9.1 결과
- **총 90건 (H21 / M40 / L29)** — 이전 76건 대비 **+14건**
- 4개 영역 specialist 병렬 분석 + 정적 검증
- 모든 finding은 실제 코드 위치·라인 번호 포함 + Before/After 개선 코드 제시
- 한국어 산출, 모듈별 위험 매트릭스, 4단계 로드맵 포함

### 9.2 핵심 메시지
1. **기능 결함 1건** — `InterActionRegistry` 액션 미등록 (PF-0003). 즉시 수정 필요.
2. **보안 결함 1건** — `PkiCryptoParam.clear()` 키 폐기 실패 무음 (EX-0002).
3. **Cross-Cutting 결함 7건** — 동일 클래스가 여러 영역 결함 동시 보유. 묶음 처리 권장.
4. **사용자 리팩토링 효과** — 19건 완전 해결, 5건 부분 해결. (예: `clear()`, `findAllEntity`는 부분 해소)
5. **신규 발견 39건** — dead code, 인코딩 깨짐, self-invocation, 조건 반전 등 신규 카테고리 등장.
6. **잔존 41건** — High 16건은 Phase 1~2에서 우선 처리.

### 9.3 다음 단계 (사용자 결정 사항)
- [ ] Phase 1 즉시 수정 착수 (6건)
- [ ] Phase 2 Cross-Cutting 결함 단일 묶음 처리
- [ ] 도메인 예외 계층 신설 (Phase 4 일부)
- [ ] 빌드 검출 룰 추가 (`printStackTrace`, `@Value` 필드, N+1, `findAll` 등)

### 9.4 전문가 관점 추가 분석 (이전 세션에서 미완)
이전 세션의 4개 expert 레인(architecture/concurrency/security/resilience)은 cancelled 상태로 종료. 의도 평가·데이터 흐름 추적·위협 모델링 관점이 필요한 경우 새 레인 디스패치 가능 (현재 산출물과 직교).
