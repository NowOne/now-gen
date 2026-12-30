# now-cm 코드 스멜 & 가독성 분석 (재분석)

## 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-11 |
| 대상 루트 | `D:\now_works\now-msa\now-cm` |
| 기준 커밋 | `b50276cdb` (formatter 적용) |
| 분석 대상 파일 수 | **372** Java 파일 (운영 소스) |
| 총 finding 수 | **28** |
| 심각도 분포 | 🔴 High **8** / 🟡 Medium **14** / 🔵 Low **6** |
| 분석 방식 | 정적 소스 검토 (read/ast_grep/grep로 각 finding 실제 코드 확인) |

**분석 범위 (제외 경로):** `now-cm/now-cm-gen/`, `**/build/`, `**/target/`, `**/src/test/`, `**/.gradle/` (생성 코드·테스트·빌드 산출물 제외)

**이전 분석 대비 요약**
- **해결**: 3건 완전 해결(`CmErrorCode` i18n 오타, restclient 컨트롤러 복붙, `SearchUtil` 삼항식/리터럴), 3건 부분 해결(HTTP 상수 일부, `AbstractBaseCryptoService` 팩토리 템플릿, PBKDF2 상수 일부).
- **잔존(재평가)**: 9건 (`ClientHttpApi.call`, `getOrLoad`, `StaticCryptoService.clear`, `CmCookieService`, `CmException`, `NetUtil`, `AbstractJPAAdapter isOrigin`, `AbstractClientApiManager`, `RequestParam`).
- **신규**: 15건 (모듈 복붙, 인코딩 깨짐(mojibake), 거대 주석 dead code, 다수 TODO 잔존, `DEFAULT_TENANT` 오타 등).

---

## 🔴 High

### [CS-0001] `AbstractTemplateHttpService` ↔ `AbstractTemplateHtmlHttpAction` 약 250줄 복붙
- **심각도**: 🔴 High
- **대상**:
  - `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/abst/AbstractTemplateHttpService.java:40-346`
  - `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/action/abst/AbstractTemplateHtmlHttpAction.java:41-346`
- **현재 문제**: 두 클래스가 `getTemplate`, `getFragmentTemplate`, `getPageId`, `getPageJs`, `setPublicModel`, `setPageModel`, `setPublicConfig`, `setPageConfig`, `errorHtml`, `getNotLogin`, `postNotLogin`, `checkUrlAccessible`, `processForbiddenHtml`, `processGet`, `processPost`를 **문자 단위로 거의 동일하게** 복제. 상속 계층(`AbstractHttpService` vs `AbstractHtmlHttpAction`)만 다름. 한쪽 로직 변경 시 다른 쪽 누락 위험.
- **개선 코드**:
  ```java
  // 공통 로직을 위임하는 컴포넌트(상속 아닌 합성)를 추출한다.
  // now-cm-webmvc/.../http/service/TemplateModelSupport.java
  public class TemplateModelSupport {
      private final HttpModelService httpModelService;
      private final String prefixTpl;
      private final String basePath;

      public TemplateModelSupport(HttpModelService httpModelService, String prefixTpl, String basePath) {
          this.httpModelService = httpModelService;
          this.prefixTpl = prefixTpl;
          this.basePath = basePath;
      }

      public String getTemplate(String pageId) {
          if (StringCheck.isEmpty(pageId)) pageId = "ttpl.admin.index";
          String tpl = httpModelService.getProperty(pageId, null);
          return StringCheck.isEmpty(tpl) ? "admin/adminIndex" : tpl;
      }

      public String getFragmentTemplate(String pageId) {
          return getTemplate(pageId) + " :: frag-content";
      }

      public String getPageId(HttpServletRequest request) {
          String path = httpModelService.getPath(basePath, request);
          return prefixTpl + (StringCheck.isEmpty(path) ? "index" : path);
      }
      // ... setPublicModel/processGet/processPost 등 공통 로직을 이 한 곳에만 구현
  }

  // 두 추상 클래스는 TemplateModelSupport에 위임만 한다.
  public abstract class AbstractTemplateHttpService extends AbstractHttpService implements TemplateHttpService {
      protected final TemplateModelSupport templateSupport;

      protected AbstractTemplateHttpService(HttpModelService httpModelService, ConversionService cs,
              Validator v, String basePath, String prefixTpl) {
          super(httpModelService, cs, v);
          this.templateSupport = new TemplateModelSupport(httpModelService, prefixTpl, basePath);
      }

      protected String getTemplate(String pageId) { return templateSupport.getTemplate(pageId); }
      protected String getPageId(HttpServletRequest request) { return templateSupport.getPageId(request); }
      // ...
  }
  ```
- **기대 효과**: 약 250줄 중복 제거, 템플릿/모델 정책 변경 지점 단일화, 두 클래스의 표류(drift) 차단.

---

### [CS-0002] `AbstractBaseCryptoService` — 899줄 God Class
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/AbstractBaseCryptoService.java`
- **현재 문제**: 단일 추상 클래스가 대칭키/키생성(`getKeyGenerator`), PKI(`getPkiCipher`, `encryptPki`, `decryptPki`), 서명(`sign`, `verifySign`), MAC(`getMACHash`, `verifyMac`), 해시(`digestMsg`), PBKDF2, IV 처리까지 담당(약 45개 메서드). `cryptoService` 자식이 팩토리 템플릿(`createCryptoObj`)으로 정리는 되었으나 파일 규모는 리팩터링 이전(921줄)과 거의 동일(899줄)해 단일 책임 위반은 그대로.
- **개선 코드**:
  ```java
  // 책임별로 분리(합성 위임). 기존 상속 API는 유지한다.
  public final class PkiOperations {          // PKI 전담
      private final CryptoFactorySupport support;
      public PkiOperations(CryptoFactorySupport support) { this.support = support; }
      public byte[] encrypt(byte[] msg, PublicKey key, CryptoEnum.PkiType type) { /* ... */ }
      public byte[] decrypt(byte[] enc, PrivateKey key, CryptoEnum.PkiType type) { /* ... */ }
  }

  public final class MacOperations {           // MAC 전담
      /* getMACHash / verifyMac */
  }

  public final class KeyFactorySupport {       // getKeyGenerator/getSignature/... 팩토리 전담
      /* createCryptoObj 기반 팩토리들 */
  }

  public abstract class AbstractBaseCryptoService extends AbstractCryptoService {
      protected final KeyFactorySupport keyFactory = new KeyFactorySupport(this);
      protected final PkiOperations pkiOps = new PkiOperations(keyFactory);
      protected final MacOperations macOps = new MacOperations(keyFactory);
      // 추상 계약(isSeed/isAria/isAES/isSignRSA/getProviderName)만 유지하고
      // 실제 알고리즘은 위 객체에 위임
  }
  ```
- **기대 효과**: 관심사 분리로 테스트 격리, 파일당 책임 축소, 알고리즘 추가 시 영향 범위 국소화.

---

### [CS-0003] `ClientHttpApi.call()` — 110줄 거대 메서드 + 데드코드 잔존
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-client/src/main/java/com/nowone/cm/client/ClientHttpApi.java:250-359`
- **현재 문제**:
  - 한 메서드가 (1) 데이터키 생성, (2) 비밀번호 파라미터 암호화, (3) 메시지 암호화, (4) HTTP 호출, (5) 응답 복호화까지 5개 책임을 담당(110줄).
  - 315행 `if (publicKey == null) {}` — 아무 동작도 하지 않는 **데드코드**(이전 분석 동일 라인에서 미해결).
  - 37-39행, 241행에 주석 처리된 자격증명/코드 데드 잔존, `finally`에서 `param.clear()`로 인자 객체 변경.
- **개선 코드**:
  ```java
  // BEFORE (315행): 의도 불명 데드코드
  if (publicKey == null) {}
  msgEncrypt = genMsgEncrypt(paramMap, dataKey, publicKey);

  // AFTER: null 처리 의도를 명시하고 메서드를 분해
  public Result call(RequestParam param) {
      return call(param, null);
  }

  private Result call(RequestParam param, String unused) {
      byte[] dataKey = genMsgDataKey();
      try {
          ApiConfig config = resolveConfig(param);
          Map<String, String> paramMap = param.getParamMap();
          encryptSensitiveParams(param, paramMap, config, dataKey);   // (2) 추출
          Map<String, String> sendMap = buildSendParams(param, paramMap, config, dataKey); // (3) 추출
          return executeEncryptedCall(param, config, sendMap, dataKey); // (4)(5) 추출
      } finally {
          ClrUtil.clear(dataKey);
      }
  }

  private ApiConfig resolveConfig(RequestParam param) {
      ApiConfig config = configMap.get(param.getConfigName());
      return config != null ? config : configMap.get(DEFAULT_CONFIG);
  }

  private void encryptSensitiveParams(RequestParam param, Map<String, String> paramMap, ApiConfig config, byte[] dataKey) {
      if (param.getPwChars() == null && param.getNewPwChars() == null && param.getAlkIdChars() == null) return;
      byte[] attrKey = param.isEncrypt() ? dataKey.clone() : genAttrDataKey(config.getClientId());
      try {
          putEncrypted(paramMap, CmParam.USER_PW_ENC, param.getPwChars(), attrKey);
          putEncrypted(paramMap, CmParam.USER_NEW_PW_ENC, param.getNewPwChars(), attrKey);
          putEncrypted(paramMap, CmParam.ALK_ID_ENC, param.getAlkIdChars(), attrKey);
      } finally {
          ClrUtil.clear(attrKey);
      }
  }
  ```
- **기대 효과**: 단위 테스트 가능, 데드코드 제거로 의도 명확화, 부수효과 국소화.

---

### [CS-0004] `AbstractSingleFlightCache.getOrLoad()` — 122줄 단일 메서드 잔존
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/abst/AbstractSingleFlightCache.java:214-335`
- **현재 문제**: 캐시 히트 → in-flight 공유 → LoadState 생성 → 등록 경합 → double-check → 로더 실행 → 예외 전파 → finally 정리를 한 메서드가 수행. 메서드 내부에 `// 1. ~ // 6.` 단계 주석이 있다는 사실 자체가 분해 필요 신호(이전 분석과 동일 규모).
- **개선 코드**:
  ```java
  @Override
  public Optional<T> getOrLoad(String key, Function<String, Optional<T>> loader) {
      Objects.requireNonNull(loader, "loader must not be null");
      if (key == null) return Optional.empty();

      Optional<T> hit = delegate.get(key);
      if (hit.isPresent()) return hit;

      LoadState<T> state = registerFlight(key);          // 2~5단계 추출
      if (state.owned()) return loadAndStore(key, loader, state);
      return awaitFuture(state.future());
  }

  private LoadState<T> registerFlight(String key) {
      LoadState<T> existing = inflight.get(key);
      if (existing != null) return LoadState.waiter(existing.future());

      LoadState<T> state = new LoadState<>(generation.get());
      LoadState<T> race = inflight.putIfAbsent(key, state);
      if (race != null) return LoadState.waiter(race.future());

      Optional<T> doubleCheck = delegate.get(key);
      if (doubleCheck.isPresent()) {
          state.future().complete(doubleCheck);
          inflight.remove(key, state);
          return LoadState.completed(doubleCheck);
      }
      return LoadState.owner(state);
  }

  private Optional<T> loadAndStore(String key, Function<String, Optional<T>> loader, LoadState<T> state) {
      try {
          Optional<T> loaded = Objects.requireNonNull(loader.apply(key), "loader must not return null");
          synchronized (state.raw()) {
              if (canStore(key, state.raw())) loaded.ifPresent(v -> delegate.put(key, v));
          }
          state.future().complete(loaded);
          return loaded;
      } catch (RuntimeException | Error e) {
          state.future().completeExceptionally(e);
          throw e;
      } finally {
          inflight.remove(key, state.raw());
      }
  }
  ```
- **기대 효과**: 동시성 로직 각 단계 단위 테스트 가능, 가독성 향상.

---

### [CS-0005] `AbstractJPAAdapter` — 694줄 Large Class + `isOrigin` 미사용 파라미터
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java`
- **현재 문제**:
  - 694줄·48개 메서드로 `CmRepository` 구현 + 변환 + 정렬 + 페이징 + Specification + native query + timestamp까지 담당.
  - `convertToDTO(E entity, boolean isOrigin)`(122-124행)와 `convertListToDTO(List<E>, boolean isOrigin)`(143-149행)의 `isOrigin`은 **본문에서 사용되지 않음**. 호출자(`listBySearchParam` 등)가 `isOrigin(param)`을 계산해 전달하지만 결과에 영향이 없어 계약 불일치(이전 분석 미해결).
- **개선 코드**:
  ```java
  // BEFORE: isOrigin이 무시됨 (계약과 구현 불일치)
  protected D convertToDTO(E entity, boolean isOrigin) {
      return (entity == null) ? null : modelMapper.map(entity, dtoClass);
  }

  // AFTER: 의도를 명시적으로 표현. 원본 필드 포함이 별도 정책이면 TODO 대신 명시적 분기/훅 제공
  /**
   * 엔티티를 DTO로 변환한다.
   * @param entity 변환 대상(null이면 null 반환)
   * @param isOrigin 원본(암호화 전) 필드 포함 여부. 기본 구현은 DTO 매핑 결과를 그대로 반환하며,
   *                 원본 필드 해석이 필요한 서브클래스는 {@link #resolveOriginFields(Object, Object)}를 오버라이드한다.
   */
  protected D convertToDTO(E entity, boolean isOrigin) {
      if (entity == null) return null;
      D dto = modelMapper.map(entity, dtoClass);
      return isOrigin ? resolveOriginFields(entity, dto) : dto;
  }

  /** 원본 필드 반영 훅. 기본 구현은 dto를 그대로 반환한다. */
  protected D resolveOriginFields(E entity, D dto) {
      return dto;
  }
  ```
- **기대 효과**: 미사용 파라미터 제거로 오해 차단, 상속 계약 명확화.

---

### [CS-0006] 한글 주석 인코딩 깨짐(mojibake) 5개 파일
- **심각도**: 🔴 High
- **대상**:
  - `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchSort.java:15` → `�젙�젹 議곌굔`
  - `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/support/JpaCriteriaSupport.java:305` → `타��� 보존`
  - `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java:153` → `그 외 일반 ���외`
  - `now-cm/now-cm-web-http-client/src/main/java/com/nowone/cm/web/http/client/ClientRequest.java:9,10,73,280,331` → `��`, `빌���`
  - `now-cm/now-cm-web-http-client/src/main/java/com/nowone/cm/web/http/client/HttpUrlConnService.java:396,407,448,469` → `운��`, `인���서`
- **현재 문제**: UTF-8 소스 중 일부 한글 주석이 다른 인코딩(EUC-KR/CP949)으로 혼입되어 U+FFFD 대체 문자가 박혀 있음. 컴파일에는 문제가 없으나 Javadoc/문서 신뢰도가 심각하게 훼손됨(검증: 5개 파일 모두 실제 U+FFFD 포함 확인).
- **개선 코드**:
  ```java
  // BEFORE (SearchSort.java:15)
  /**
   * �젙�젹 議곌굔
   */

  // AFTER
  /**
   * 정렬 조건
   */
  ```
  ```java
  // BEFORE (HttpUrlConnService.java:407 일부)
  * <p><b>절대 운�� 빌드에 포함되면 안 된다.</b>

  // AFTER
  * <p><b>절대 운영 빌드에 포함되면 안 된다.</b>
  ```
  빌드에 `-Dfile.encoding=UTF-8` 및 `tasks.withType<JavaCompile> { options.encoding = "UTF-8" }`를 명시하고, 위 5개 파일을 UTF-8로 재저장한다.
- **기대 효과**: 문서/주석 가독성 회복, 인코딩 혼입 재발 방지.

---

### [CS-0007] `SchemaMultiTenantConnectionProvider` — 70줄 주석 처리된 Dead Code
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java:101-170`
- **현재 문제**: 실제 동작 코드는 96행까지이며, 101-170행 전체가 `/* ... */` 블록 주석으로 남은 **대규모 dead code**. 주석 안에는 `applySchema`, `resetSchema`, `entityManagerFactoryBean`, `createProps` 등 실행되지 않는 코드가 70줄 포함되어 있고 그 안에 또 `catch (Exception ignore) {}` 빈 catch가 숨어 있음.
- **개선 코드**:
  ```java
  // AFTER: 블록 주석 전체를 제거하고, 정책이 필요하면 별도 문서(aiworks/tech)로 이관한다.
  @Override
  public boolean supportsAggressiveRelease() {
      return true; // HikariCP 환경에서 connection 반환 효율화
  }
  // (101~170행의 주석 블록 삭제. 필요 로직은 별도 커밋으로 실제 구현)
  ```
- **기대 효과**: 파일 크기 절반 감소, 유지보수자가 존재하지 않는 코드를 현행으로 오해하는 문제 제거.

---

### [CS-0008] `AbstractFileUploadController` — `printStackTrace()` + `// TODO` 잔존
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java:78-81`
- **현재 문제**:
  ```java
  } catch (IOException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
  }
  ```
  파일 삭제 실패를 표준출력으로만 남기고 삼킴. 로깅 프레임워크 미사용, 고아 파일(orphan file) 추적 불가, `// TODO Auto-generated`는 IDE 자동 생성 잔재.
- **개선 코드**:
  ```java
  private static final Logger logger = LoggerFactory.getLogger(AbstractFileUploadController.class);

  protected void removeItem(String itemOid, HttpServletRequest request) {
      FileInfo fileInfo = fileUploadService.removeFile(itemOid);
      String storedFilename = fileInfo.storedFilename();
      try {
          Path targetPath = resolveExistingFile(uploadPath, storedFilename);
          Files.deleteIfExists(targetPath);
      } catch (IOException e) {
          logger.warn("업로드 파일 삭제 실패. itemOid={}, storedFilename={}", itemOid, storedFilename, e);
      }
  }
  ```
- **기대 효과**: 운영 로그로 삭제 실패 추적, TODO/표준출력 제거.

---

## 🟡 Medium

### [CS-0009] `CmCookieService` — 768줄 Large Class + 6단계 텔레스코핑 오버로드
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/service/impl/CmCookieService.java:31-82, 189-278, 414-501`
- **현재 문제**: 6개 생성자와 `newCookie`/`addCookies`/`removeCookies`의 파라미터 전달식 오버로드가 다수. `newCookie(name, value, maxAge, false)`(190행)처럼 `isHttpOnly=false` 의미를 알 수 없는 boolean 리터럴 사용, 6-인자 메서드(253행 `newCookie`, 485행 `addCookies`) 존재. `"SameSite"`, `"Lax"` 등 문자열 하드코딩(275행).
- **개선 코드**:
  ```java
  // 설정 값 객체 도입으로 오버로드 축소 + boolean 리터럴 제거
  public record CookieOptions(int maxAge, boolean httpOnly, boolean secure, String domain, String sameSite) {
      public static CookieOptions defaults(CmCookieService svc) {
          return new CookieOptions(svc.getDefaultMaxAge(), svc.isDefaultHttpOnly(), svc.isDefaultSecure(),
                  svc.getDefaultDomain(), svc.getDefaultSameSite());
      }
      public static final String ATTR_SAME_SITE = "SameSite";
  }

  public Cookie newCookie(String name, String value, CookieOptions options) {
      Cookie c = new Cookie(name, value);
      String domain = (options.domain() == null || options.domain().isBlank()) ? defaultDomain : options.domain();
      if (domain != null) c.setDomain(domain);
      if (defaultPath != null) c.setPath(defaultPath);
      if (options.maxAge() >= 0) c.setMaxAge(options.maxAge());
      c.setHttpOnly(options.httpOnly());
      c.setSecure(options.secure());
      c.setAttribute(CookieOptions.ATTR_SAME_SITE, options.sameSite());
      return c;
  }
  ```
- **기대 효과**: 파라미터 의미 명확화, 오버로드 8개 → 1개, 상수화로 오탈자 방지.

---

### [CS-0010] `CmErrorCode` — 한국어 주석 오탈자 다수 + 도메인 응집도 부족
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/exception/CmErrorCode.java` (466줄)
- **현재 문제**:
  - 주석 오탈자: 26행 `// license 파일 이 유효하지 않습니다..`(불필요 공백, 마침표 중복), 47행 `// client Api 초기하 하지 않음.`, 264행 `// 이미 등록되지 있는 사용자 아이디입니다.`, 411행 `// rsocke Error`, 421/424/429/432행 `repoistory`(오타).
  - 하나의 enum(약 110개 상수)이 common/crypto/user/token/sns/repository/license/2FA 등 **8개 도메인**을 혼재해 응집도가 낮고, `private String msgId`(446행)가 `final`이 아님.
- **개선 코드**:
  ```java
  // BEFORE
  private String msgId;                      // 불변 필드인데 non-final
  // license 파일 이 유효하지 않습니다..

  // AFTER
  private final String msgId;                // enum 상수 필드는 final로
  // license 파일이 유효하지 않습니다.

  // 그리고 도메인별 enum 분리(인터페이스 ErrorCode 유지):
  //   CmCommonErrorCode implements ErrorCode
  //   CmUserErrorCode implements ErrorCode
  //   CmCryptoErrorCode implements ErrorCode
  //   CmRepositoryErrorCode implements ErrorCode ...
  ```
- **기대 효과**: 문서 품질 향상, 도메인별 에러코드 탐색 용이, 불변성 확보.

---

### [CS-0011] `StaticCryptoService.clear()` 무효화 + `s2b/b2s` 명명 (재평가)
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/StaticCryptoService.java:175-185, 199-202, 122-134`
- **현재 문제**:
  - 180-182행: 동일 배열을 3번 0으로 채우는 무의미 루프 `for (int i = 0; i < 3; i++) Arrays.fill(value, 0);`
  - 184행: `value = null;`은 매개변수 로컬 참조만 null로 만들어 호출자 배열은 그대로 남음 → 민감정보 제거 실패.
  - 200행: `// return 1234567890L;` 주석 처리된 dead code 잔존.
  - `b2s`/`s2b`(122, 132행) 메서드명이 의미 불명.
- **개선 코드**:
  ```java
  // BEFORE
  for (int i = 0; i < 3; i++) { Arrays.fill(value, (byte) 0); }
  value = null;

  // AFTER: 1회로 충분하며 파라미터 재할당 제거
  protected void clear(byte[] value) {
      if (value == null || value.length < 1) return;
      Arrays.fill(value, (byte) 0);
  }

  // s2b / b2s → stringToBytes / bytesToString 로 개명
  public byte[] stringToBytes(String value) throws UnsupportedEncodingException {
      return value.getBytes(strByteEncoding);
  }
  public String bytesToString(byte[] bytes) throws UnsupportedEncodingException {
      return new String(bytes, strByteEncoding);
  }
  ```
- **기대 효과**: 보안 의도 달성, 무의미 루프/dead 주석 제거, 명명 가독성 확보.

---

### [CS-0012] `NetUtil` 우선순위 계산 매직 넘버 (재평가)
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/NetUtil.java:164-172, 326-329`
- **현재 문제**: `calculatePriority`에서 `10`, `20`, `30`, `0`, `1`이, `calculateMacPriority`에서 `10`, `20`, `30`이 가중치/프로토콜 오프셋인데 의미가 상수화되지 않음. 주석(`// IPv4를 IPv6보다 우선시 함`)에 의존.
- **개선 코드**:
  ```java
  private static final int PRIORITY_PREFERRED = 10;
  private static final int PRIORITY_NORMAL    = 20;
  private static final int PRIORITY_FALLBACK  = 30;
  private static final int PROTOCOL_OFFSET_IPV4 = 0;
  private static final int PROTOCOL_OFFSET_IPV6 = 1;

  private static int calculatePriority(InetAddress addr, boolean isPreferredName, boolean isNormalType) {
      int base = isPreferredName ? PRIORITY_PREFERRED : (isNormalType ? PRIORITY_NORMAL : PRIORITY_FALLBACK);
      int protocolOffset = (addr instanceof Inet4Address) ? PROTOCOL_OFFSET_IPV4 : PROTOCOL_OFFSET_IPV6;
      return base + protocolOffset;
  }

  private static int calculateMacPriority(boolean preferred, boolean normalType) {
      return preferred ? PRIORITY_PREFERRED : (normalType ? PRIORITY_NORMAL : PRIORITY_FALLBACK);
  }
  ```
- **기대 효과**: 정렬 정책 명시, 가중치 조정 시 의미 추적 가능.

---

### [CS-0013] `AbstractClientApiManager` — FQCN 매직 스트링 + 항상-true 분기 + 빈 catch + 모호한 명명
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-client/src/main/java/com/nowone/cm/client/AbstractClientApiManager.java:64-76, 230-232, 264-270, 314, 402`
- **현재 문제**:
  - 68/70/72/74행: `"com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService"` 등 클래스명이 raw 문자열(리플렉션). 패키지 이동에 취약.
  - 64행 `String className = null;` 직후 66행 `if (className == null)` — **항상 참**인 무의미 분기(이전 분석에 없던 신규 결함).
  - 264-270행 `catch (Exception e) {}` 빈 catch → stream close 실패 완전 은폐.
  - 314행 `decryptoSecret(String yeksthash, String bdskisv)` 매개변수명 의미 불명.
  - 230, 402행 `// TODO Auto-generated catch block`, `* api call TODO: 후처리 필요` production 잔존.
- **개선 코드**:
  ```java
  private static final String CRYPTO_SERVICE_BC = "com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService";
  private static final String CRYPTO_SERVICE_DREAM3 = "com.nowone.crypto.service.impl.Magic30JavaBaseCryptoService";

  protected CryptoService getCryptoService(String cryptServiceName) {
      if (cryptoService != null) return cryptoService;
      if (StringCheck.isEmpty(cryptServiceName)) cryptServiceName = defaultCryptServiceName;

      String className = switch (cryptServiceName) {
          case "BOUNCY_CASTLE" -> CRYPTO_SERVICE_BC;
          case "DREAM3_JAVA"   -> CRYPTO_SERVICE_DREAM3;
          case "DEFAULT"       -> "com.nowone.crypto.service.impl.DefaultBaseCryptoService";
          default              -> "com.nowone.crypto.service.impl.MagicJavaBaseCryptoService";
      };
      try {
          this.cryptoService = (CryptoService) Class.forName(className).getDeclaredConstructor().newInstance();
          return cryptoService;
      } catch (Exception e) {
          logger.error("getCryptoService error. className={}", className, e);
          throw new CmException(e);
      }
  }

  // 모호한 명명 개선: yeksthash/bdskisv → encryptedSecret/clientKey
  protected String decryptSecret(String encryptedSecret, String clientKey) { /* ... */ }

  // 빈 catch → 최소 로깅
  } catch (IOException ignore) {
      logger.debug("stream close 실패", ignore);
  }
  ```
- **기대 효과**: 리플렉션 문자열 중앙화, 무의미 분기 제거, 실패 가시화, 도메인 용어 명명.

---

### [CS-0014] PBKDF2 반복 횟수(600000) 하드코딩이 2개 파일에 잔존
- **심각도**: 🟡 Medium
- **대상**:
  - `now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/impl/PBKDF2PasswordEncoder.java:19`
  - `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/param/PwHashCryptoParam.java:41, 94`
- **현재 문제**: `DefaultMsgCryptoService`(42-43행), `InputSecretInitKeyService`(35-36행)는 상수화되었으나, 위 2개 파일은 여전히 `600000`, `256`, `"PBKDF2WithHmacSHA512"`를 raw로 중복 정의. 보안 정책 변경 시 누락 위험(이전 분석 M-2 부분 잔존).
- **개선 코드**:
  ```java
  // now-cm-cmm 또는 now-cm-crypto에 공통 정책 상수 승격
  public final class CryptoPolicy {
      public static final String PBKDF2_ALGO = "PBKDF2WithHmacSHA512";
      public static final int PBKDF2_ITERATIONS = 600_000;
      public static final int PBKDF2_KEY_BITS = 256;
      private CryptoPolicy() {}
  }

  // PBKDF2PasswordEncoder
  public PBKDF2PasswordEncoder(CryptoService cryptoService) {
      this(cryptoService, CryptoPolicy.PBKDF2_ALGO, CryptoPolicy.PBKDF2_KEY_BITS, CryptoPolicy.PBKDF2_ITERATIONS);
  }

  // PwHashCryptoParam
  private int repeatCount = CryptoPolicy.PBKDF2_ITERATIONS;
  public PwHashCryptoParam(char[] msgChars, byte[] saltBytes, String algo) {
      this(msgChars, saltBytes, algo, CryptoPolicy.PBKDF2_ITERATIONS);
  }
  ```
- **기대 효과**: 보안 파라미터 단일 관리, 정책 강화 시 일괄 반영.

---

### [CS-0015] `FixedSecretInitKeyService` — TODO + 매직 넘버 + 미사용 파라미터 + 주석 dead code
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/FixedSecretInitKeyService.java:172, 227-237, 261-277, 338, 347, 456`
- **현재 문제**:
  - 456행 `// TODO Auto-generated method stub` (`clear()` 본문).
  - 172행 `getFixedEncryptKey(256, digestMsg(value, 7))`, 173/251행 `digestMsg(value, 7/11)`, `getFixedEncryptKey(256, ...)` — `256`, `7`, `11`이 의미 불명 매직 넘버.
  - 338/387행 `encrypt(byte[] msgBytes, String eckv)` / `decrypt(String encStr, String eckv)`의 `eckv`가 사용되지 않음(주석 `// eckv 사용하지 않음`).
  - 227-237, 261-277행 주석 처리된 dead code.
- **개선 코드**:
  ```java
  private static final int KEY_BITS = 256;
  private static final int KEY_DIGEST_COUNT = 7;
  private static final int MAC_KEY_DIGEST_COUNT = 11;
  private static final int IV_DIGEST_COUNT = 3;

  protected byte[] getKeyBytes(String value) {
      CryptoResult cryptoResult = null;
      try {
          cryptoResult = cryptoService.getFixedEncryptKey(KEY_BITS, digestMsg(value, KEY_DIGEST_COUNT));
          return cryptoResult.getResult();
      } finally {
          if (cryptoResult != null) cryptoResult.clear();
      }
  }

  // eckv 미사용이면 @Deprecated + 문서화 또는 인터페이스 정리
  @Override
  public void clear() {
      ClrUtil.clear(cachedKey);
      ClrUtil.clear(cachedIv);
  }
  ```
- **기대 효과**: 매직 넘버 제거, TODO/dead code 정리, 미사용 계약 명시.

---

### [CS-0016] `PemUtil` — 미사용 로컬 변수 + 불필요 세미콜론 + `@TODO` + 주석 메서드
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/util/PemUtil.java:96-106, 189-195`
- **현재 문제**:
  - 190-192행: `rawStr`를 BEGIN/END/개행 제거로 조립하지만 **이후 사용되지 않음**(dead local) — 바로 아래 `pkcs1Bytes = decodePem(pem, ...)` 결과만 사용.
  - 195행: `byte[] pkcs1Bytes = ...;` 뒤 불필요한 세미콜론 `;` 한 줄.
  - 97행 Javadoc `@TODO`, 102-104행 주석 처리된 `convertToRSAPem` 메서드.
- **개선 코드**:
  ```java
  // BEFORE
  String rawStr = pem.replace(PRIVATE_KEY_RSA_BEGIN, "");
  rawStr = rawStr.replace(PRIVATE_KEY_RSA_END, "");
  rawStr = rawStr.replace("\n", "");
  byte[] pkcs1Bytes = decodePem(pem, PRIVATE_KEY_RSA_BEGIN, PRIVATE_KEY_RSA_END);
  ;

  // AFTER: 죽은 문자열 가공 3줄과 세미콜론 제거
  byte[] pkcs1Bytes = decodePem(pem, PRIVATE_KEY_RSA_BEGIN, PRIVATE_KEY_RSA_END);
  ```
  ```java
  // 97행 @TODO Javadoc 및 102-104행 주석 메서드는 삭제하거나 실제 구현으로 승격
  /** PKCS#1 형식 개인키를 PEM으로 변환한다. */
  public static String (PrivateKey privateKey) {
      return convertToPem(privateKey.getEncoded(), PRIVATE_KEY_RSA_BEGIN, PRIVATE_KEY_RSA_END);
  }
  ```
- **기대 효과**: 데드 변수/구문 제거로 가독성·정적 분석 경고 해소.

---

### [CS-0017] `CmRequestContextFilter` — `DEFAULT_TENANT="pubilc"` 오타 + no-op 분기 + `@TODO`
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilter.java:16, 34-36`
- **현재 문제**:
  - 16행 `private static final String DEFAULT_TENANT = "pubilc";` — **오타(the "public" → pubilc)**. 테넌트 헤더 미존재 시 잘못된 기본 테넌트로 라우팅될 수 있는 런타임 결함 소지.
  - 34-36행: `if (compOid == null || compOid.isBlank()) { // @TODO 에러 발생 logout 필요 }` — 아무 동작도 하지 않는 빈 분기 + TODO.
- **개선 코드**:
  ```java
  private static final String DEFAULT_TENANT = "public";

  // compOid 부재 시 정책을 명시적으로 구현(예: 로그아웃 리다이렉트 또는 예외) 또는 제거
  String compOid = (String) request.getSession().getAttribute(SESSION_COMPOID);
  if (compOid == null || compOid.isBlank()) {
      response.sendRedirect(request.getContextPath() + "/logout");
      return;
  }
  ```
- **기대 효과**: 기본 테넌트 오타로 인한 라우팅 오류 방지, 미구현 분기 가시화.

---

### [CS-0018] 자동 생성 TODO 주석이 production 코드에 다수 잔존
- **심각도**: 🟡 Medium
- **대상**:
  - `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/filter/CmDocumentGraphqlInterceptor.java:14`
  - `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/abst/AbstractErrorHttpService.java:20, 26, 49`
  - `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/DefaultInitKeyService.java:84`
  - `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/exception/AbstractGlobalRestExceptionHandler.java:15`
- **현재 문제**: `// TODO Auto-generated method stub`(IDE 자동 생성 잔재)가 다수 production 메서드 본문/클래스에 그대로. 특히 `AbstractErrorHttpService`는 `errorRedirect`/`userLock`/`accessDenied`가 TODO와 함께 `return null`로 방치되어 구현 여부가 불명확. `CmDocumentGraphqlInterceptor.intercept`는 실제 로직이 있음에도 TODO가 남아 오해 유발.
- **개선 코드**:
  ```java
  // CmDocumentGraphqlInterceptor: 실 로직이 있으므로 TODO 주석 제거
  @Override
  public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
      return chain.next(request)
              .contextWrite(Context.of(GqlConst.CTX_DOCUMENT, request.getDocument()))
              .contextWrite(Context.of(GqlConst.CTX_VARIABLES, request.getVariables()));
  }

  // AbstractErrorHttpService: 미구현 메서드는 abstract로 승격해 컴파일 타임에 강제
  public abstract class AbstractErrorHttpService implements ErrorHttpService {
      @Override public abstract String errorRedirect(Model model, HttpServletRequest req, HttpServletResponse res);
      @Override public abstract String userLock(Model model, HttpServletRequest req, HttpServletResponse res);
      @Override public abstract String accessDenied(Model model, HttpServletRequest req, HttpServletResponse res);
  }
  ```
- **기대 효과**: 미구현 메서드 컴파일 타임 강제, TODO 잔재 제거.

---

### [CS-0019] `BouncyCastleCryptoService` — 동일 try/catch 6회 반복
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-crypto-bc/src/main/java/com/nowone/cm/crypto/service/impl/BouncyCastleCryptoService.java:150-239`
- **현재 문제**: `getKeyGenerator`/`getCipher`/`getPkiCipher`/`getSignature`/`getMac`/`getKeyFactory` 6개 메서드가 모두 `jceHelper.createXxx(algorithm)` 호출 후 동일한 `catch (NoSuchAlgorithmException e) { throw new CmException(CmErrorCode.CRYPTO_ERROR, e); }` 패턴을 반복. (부모의 `createCryptoObj` 템플릿이 있음에도 여기서는 미사용.)
- **개선 코드**:
  ```java
  @FunctionalInterface
  private interface JceFactory<T> {
      T create(String algorithm) throws NoSuchAlgorithmException, NoSuchPaddingException;
  }

  private <T> T create(JceFactory<T> factory, String algorithm) {
      try {
          return factory.create(algorithm);
      } catch (NoSuchAlgorithmException | NoSuchPaddingException e) {
          throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
      }
  }

  @Override
  protected KeyGenerator getKeyGenerator(CryptoEnum.BlockKeyType keyType, String provider) {
      KeyGenerator keyGen = create(jceHelper::createKeyGenerator, getBlockKeyAlgorithm(keyType));
      keyGen.init(keyType.getLength());
      return keyGen;
  }

  @Override
  protected Signature getSignature(CryptoEnum.SignType signType, String provider) {
      return create(jceHelper::createSignature, getSignAlgorithm(signType));
  }
  // 나머지 4개도 동일 템플릿 사용
  ```
- **기대 효과**: 중복 6곳 → 1곳, 알고리즘 추가/에러 정책 변경 시 단일 지점.

---

### [CS-0020] 긴 매개변수 목록(6개) 3곳
- **심각도**: 🟡 Medium
- **대상**:
  - `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java:137` — `validateTreeMove(String oid, String parentOid, String preOid, D beforeDTO, D parentDTO, D preDTO)`
  - `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java:346-347` — `processChangeParentOrder(String oid, String parentOid, String preOid, BiFunction<D,D,D> onCheck, BiConsumer<D,D> onAfter)`(6 params)
  - `now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java:77-83` 및 `AbstractOauthSnsAuthService.java:44-50` — 생성자 6 params
- **현재 문제**: 임계값(5개) 초과 매개변수. `oid/parentOid/preOid` 같은 동일 계열 인자가 위치 기반으로 전달되어 순서 실수 위험이 높음.
- **개선 코드**:
  ```java
  // 트리 이동 컨텍스트 객체로 묶기
  public record TreeMoveTarget(String oid, String parentOid, String preOid) {}

  protected void validateTreeMove(TreeMoveTarget target, D beforeDTO, D parentDTO, D preDTO) {
      if (beforeDTO == null) throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
      if (Objects.equals(target.oid(), target.parentOid()))
          throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
      // ...
  }

  // SNS 설정도 record로
  public record OidcConfig(String clientId, String clientSecret, String issuerUrl,
                           String scope, String redirectUrlPrefix, int refreshTime) {}
  ```
- **기대 효과**: 위치 인자 오류 방지, 호출부 가독성 향상.

---

### [CS-0021] `LicenseData` — `userConutWarn` 오타가 필드/빌더/게터 전반에 전파
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/license/LicenseData.java:36, 73, 168-172, 200, 239, 311-313`
- **현재 문제**: `userCount` 계열인데 `userConutWarn`(Count → Conut)으로 오타. 필드·빌더 필드·setter 파라미터(`userConutWarn`)·게터(`getUserConutWarn`)·`source()` 복사까지 동일 오타가 전파. JSON 직렬화 필드명까지 고정되어 소비자 계약에 영향.
- **개선 코드**:
  ```java
  // BEFORE
  private int userConutWarn = 90;
  public Builder userCountWarn(int userConutWarn) { this.userConutWarn = userConutWarn; return this; }
  public int getUserConutWarn() { return userConutWarn; }

  // AFTER: 필드/메서드명 교정. JSON 하위호환 필요 시 @JsonProperty 유지
  private int userCountWarn = 90;
  public Builder userCountWarn(int userCountWarn) { this.userCountWarn = userCountWarn; return this; }
  public int getUserCountWarn() { return userCountWarn; }
  ```
- **기대 효과**: API 명명 일관성, 소비자 혼란 제거.

---

### [CS-0022] `AbstractWebScriptCrypto` — 불필요 세미콜론 + 배열 길이 미검증 접근
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-web/src/main/java/com/nowone/web/cm/service/abst/AbstractWebScriptCrypto.java:199-220, 232-240`
- **현재 문제**:
  - 217-218행 `keyBundle.destroy(); ;` — 불필요한 빈 세미콜론 문장.
  - 199-204행: `encValue.split(":")` 후 `encKeyArr[0]`을 길이 검증 없이 접근, 204행에서야 `length < 2` 검사 → 200/202행 순서상 인덱스 1 접근은 조건부지만 검증이 뒤늦음.
  - 233-240행: `encKey:encTime:encTimeIV` 3개 인자를 `encKeyArr[1]`, `encKeyArr[2]`로 길이 검증 없이 접근 → 잘못된 입력 시 `ArrayIndexOutOfBoundsException`.
- **개선 코드**:
  ```java
  @Override
  public byte[] decrypt(String encValue, CmKeyBundle keyBundle) {
      String[] encKeyArr = encValue.split(":");
      if (encKeyArr.length < 1) {
          throw new CmException(CmErrorCode.PARAM_NOT_FOUND, new String[] {"encValue"});
      }
      byte[] sourceBytes = Base64Util.decode(encKeyArr[0]);
      if (encKeyArr.length < 2) {
          return decryptBlock(sourceBytes, keyBundle);
      }
      byte[] ivBytes = Base64Util.decode(encKeyArr[1]);
      CmKeyBundle newBundle = new CmKeyBundle(keyBundle.getKeyBytes(), ivBytes, keyBundle.getAlgo());
      try {
          return decryptBlock(sourceBytes, newBundle);
      } finally {
          newBundle.destroy();
      }
  }

  @Override
  public CmKeyBundle getKeyBundle(String encKey, PrivateKey privateKey) {
      String[] encKeyArr = encKey.split(":");
      if (encKeyArr.length < 3) {
          throw new CmException(CmErrorCode.PARAM_NOT_FOUND, new String[] {"encKey"});
      }
      // ...
  }
  ```
- **기대 효과**: 입력 검증으로 AIOOBE 제거, 불필요 문장 정리.

---

## 🔵 Low

### [CS-0023] `AbstractLocalDataAdapter.replace()` — 빈 구체 메서드(무동작)
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/abst/AbstractLocalDataAdapter.java:132-138`
- **현재 문제**: `replace(List<Map<String,Object>>)`가 `// 자식에서 구현` 주석과 함께 빈 본문으로 존재. 추상 메서드가 아니라 오버라이드 강제가 안 되어, 호출되어도 조용히 아무 일도 하지 않음.
- **개선 코드**:
  ```java
  // BEFORE
  public void replace(List<Map<String, Object>> dataList) {
      // 자식에서 구현
  }

  // AFTER: 기본 동작을 정의하거나 추상으로 승격
  public abstract void replace(List<Map<String, Object>> dataList);
  // 또는 기본 no-op이라면 @implSpec/@Deprecated로 의도 명시
  ```
- **기대 효과**: 미구현 은폐 제거, 컴파일 타임 강제.

---

### [CS-0024] `SearchParam` — 페이지 기본값 매직 넘버(10)
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchParam.java:84, 299, 337, 348`
- **현재 문제**: `size` 기본값/보정에 `10`이 4곳 반복. 페이지 크기 정책 변경 시 누락 가능.
- **개선 코드**:
  ```java
  private static final int DEFAULT_PAGE_SIZE = 10;

  private int size = DEFAULT_PAGE_SIZE;   // 빌더
  // 생성자/보정 로직
  int normalizedSize = size > 0 ? size : DEFAULT_PAGE_SIZE;
  return size > 0 ? size : DEFAULT_PAGE_SIZE;
  ```
- **기대 효과**: 기본 페이지 크기 단일 관리.

---

### [CS-0025] `DefaultJwtTokenGenerator` — 매직 넘버(repeatCount 3, `* 1000`)
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-token-jwt/src/main/java/com/nowone/cm/token/jwt/impl/DefaultJwtTokenGenerator.java:224, 285`
- **현재 문제**: `toHash`의 `.repeatCount(3)`, `validate`의 `expiredTime * 1000`(초→밀리초)이 의미 불명 리터럴.
- **개선 코드**:
  ```java
  private static final int PROVIDER_HASH_REPEAT = 3;
  private static final long MILLIS_PER_SECOND = 1_000L;

  hashParam = HashCryptoParam.builder().algo(CryptoEnum.MD_SHA256).repeatCount(PROVIDER_HASH_REPEAT).msg(msg).build();
  // ...
  boolean isCheckExpired = checkExpireTime(checkInfo, expiredTime * MILLIS_PER_SECOND);
  ```
- **기대 효과**: 해시 반복/시간 변환 의도 명시. (`DateUtil.MILLIS_PER_SECOND` 재사용 권장)

---

### [CS-0026] `CmHttpServletRequestWrapper` — multipart 여부 중복 계산
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/CmHttpServletRequestWrapper.java:72, 83`
- **현재 문제**: 72행에서 `this.isMultipartRequest = isMultipartRequest(request);`로 계산했는데, 83행에서 다시 `if (isMultipartRequest(request))`를 호출해 동일 계산을 반복(필드 미활용).
- **개선 코드**:
  ```java
  this.isMultipartRequest = isMultipartRequest(request);   // 72행

  if (this.isMultipartRequest) {                            // 83행: 필드 재사용
      this.cachedBody = null;
  } else {
      this.cachedBody = readBodyBytes(request, this.maxBodySize);
  }
  ```
- **기대 효과**: 불필요 재계산 제거, 일관성 확보.

---

### [CS-0027] `RequestParam` — 605줄 빌더 + 주석 처리된 dead 메서드
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-client/src/main/java/com/nowone/cm/client/RequestParam.java:177-185, 526-530`
- **현재 문제**: 605줄 빌더에 다수 위임 메서드 + 177-185행 `clientRandom/versionInfo` 주석 dead code, 526-530행 `getRemoteIp` 주석 dead code. 46행 `"application/x-www-form-urlencoded"` 리터럴도 `HttpUrlConnService.DEFAULT_FORM_CONTENT_TYPE`와 중복.
- **개선 코드**:
  ```java
  // 주석 처리된 메서드 블록(177-185, 526-530) 삭제
  // Content-Type 리터럴은 공통 상수 참조
  private String contentType = com.nowone.cm.web.http.client.ClientRequest.DEFAULT_CONTENT_TYPE;
  ```
- **기대 효과**: 파일 축소, 상수 중복 제거.

---

### [CS-0028] `CmmDTO.Holder` — 주석 처리된 dead 메서드
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmDTO.java:96-106`
- **현재 문제**: `Holder` 내부에 `set(String, Object)` 메서드가 통째로 주석 처리되어 dead code로 잔존.
- **개선 코드**:
  ```java
  // BEFORE (96-106행): 주석 처리된 set() 메서드 블록
  /*
  public Holder set(String name, Object obj) { ... }
  */

  // AFTER: 삭제. 실제로 필요하면 불변 규약(@Builder)을 고려해 재설계
  ```
- **기대 효과**: DTO 코드 청결성, 불필요 주석 제거.

---

## 부록: 이전 분석 finding 재평가 표

| 이전 ID | 항목 | 재평가 결과 |
|---|---|---|
| H-1 | `CmErrorCode` i18n 오타 | ✅ 해결 (`error.type.mismatch`) |
| H-2 | restclient 컨트롤러 복붙 | ✅ 해결 (`AbstractRepositoryRestController` + `executeResponse` 템플릿) |
| H-3 | `ClientHttpApi.call()` 110줄 | ❌ 잔존 → CS-0003 |
| H-4 | HTTP 상수 산재 | ⚠️ 부분 (HttpUrlConnService는 상수화, `RequestParam`/`ClientRequest`는 리터럴 잔존) |
| H-5 | `AbstractBaseCryptoService` God Class | ⚠️ 부분 (팩토리 템플릿 도입, 규모 899줄 잔존) → CS-0002 |
| H-6 | `getOrLoad()` 122줄 | ❌ 잔존 → CS-0004 |
| H-7 | `StaticCryptoService.clear()` 무효화 | ❌ 잔존 → CS-0011 |
| M-1 | `CmCookieService` | ❌ 잔존 → CS-0009 |
| M-2 | PBKDF2 매직값 | ⚠️ 부분 → CS-0014 |
| M-3 | `CmException` 생성자 중복/매직 500 | ❌ 잔존 (builder 도입에도 statusCode=500 3곳·생성자 반복) |
| M-4 | `new CmException(e)` 광범위 래핑 | ❌ 잔존 (`AbstractWebScriptCrypto`, `AbstractClientApiManager` 등) |
| M-5 | `SearchUtil.isWhere()` | ⚠️ 부분 (switch expression화, 여전히 98줄) |
| M-6 | `NetUtil` 매직 넘버 | ❌ 잔존 → CS-0012 |
| M-7 | `AbstractJPAAdapter` isOrigin 무시 | ❌ 잔존 → CS-0005 |
| M-8 | `AbstractClientApiManager` FQCN/빈 catch | ❌ 잔존 → CS-0013 |
| M-9 | UTF-8 리터럴 중복 | ❌ 잔존 |
| L-1 | 한글 주석 오탈자 | ❌ 잔존 + 인코딩 깨짐 신규 → CS-0006, CS-0010 |
| L-2 | `? true : false` 삼항식 | ✅ 해결 |
| L-3 | `RequestParam` 빌더 | ❌ 잔존 → CS-0027 |

## 종합 평가

`now-cm`은 최근 리팩터링으로 **REST 컨트롤러 복붙(H-2)과 i18n 키 오타(H-1)** 라는 가장 명확한 결함은 제거했다. 다만 (1) `AbstractBaseCryptoService`·`AbstractJPAAdapter`·`CmCookieService` 같은 God Class가 규모 면에서 거의 줄지 않았고, (2) `AbstractTemplateHttpService`/`AbstractTemplateHtmlHttpAction`처럼 **새로 확인된 대규모 복붙**이 남아 있으며, (3) 일부 파일의 한국어 주석에 **인코딩 깨짐(mojibake)** 이 섞여 문서 품질을 훼손한다. `CmRequestContextFilter.DEFAULT_TENANT = "pubilc"` 오타와 `PemUtil`의 미사용 변수는 컴파일로는 잡히지 않는 실질 결함이므로 우선 수정을 권장한다.
