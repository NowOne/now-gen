# now-cm Modern Java & Spring Best Practices 분석 (2026-10-11 재분석)

## 0. 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-11 |
| 기준 HEAD | `b50276cdb` (formatter 적용) |
| 분석 루트 | `D:\now_works\now-msa\now-cm` |
| 분석 대상 운영 소스 | **372개** `src/main/java` 파일 (제외 후) |
| 총 finding 수 | **22건** |
| High | **3건** |
| Medium | **10건** |
| Low | **9건** |
| 프레임워크 기준 | Spring Boot **4.1.1** / Spring Framework **7.0.8** / JDK toolchain **25** (`build.gradle:81-87,123-124`) |
| 분석 방식 | 정적 소스 검토 + 실제 파일 `read` 확인 (런타임 Bean 조합·컴파일러 deprecation 진단 미수행) |

### 분석 범위 (제외 경로)
- `now-cm/now-cm-gen/**` (코드 생성기 및 템플릿/샘플 소스)
- `**/build/**`, `**/target/**`, `**/bin/**`, `**/.gradle/**`
- `**/src/test/**`
- Java SE 정상 API(`javax.crypto`, `javax.net.ssl`, `javax.sql`, `javax.imageio`)는 위반으로 판정하지 않음

### 이전 분석(18건) 대비 요약
- **해결(2건)**: 이전 L-02의 `AbstractJPAAdapter.touchInsertUpdate/touchUpdate` 명시적 캐스팅은 현재도 남아 있으나, `SearchUtil`은 이미 패턴 매칭(`instanceof List<?> list`)과 switch expression으로 리팩토링됨. `AbstractHttpAction` 계열의 `@Value` 필드 주입은 생성자 파라미터 주입으로 전환됨.
- **잔존(대부분)**: `@Value` 필드 주입(H-01/H-02), DTO/이벤트/컬렉션 방어적 복사, 트랜잭션 경계, Modern Java 표현 미적용은 그대로 유지.
- **신규(3건)**: ① `AbstractHttpModelService.initExtJsVersion` 조건 반전 결함, ② `CmRequestContextTaskDecorator`(TaskDecorator) 미등록 dead infra, ③ `AbstractSolidCacheService`/`AbstractTreeService`의 self-invocation 트랜잭션 우회.
- **해결되지 않고 이번에 새로 검증된 기준**: 레거시 `javax.*`(Java EE), `WebSecurityConfigurerAdapter`/`authorizeRequests`, `RestTemplate`, 활성 `@Autowired` 필드 주입, `@Data`, Deprecated JPA API, `@PostConstruct`+`InitializingBean` 중복 → **모두 0건**.

---

## 1. High — 우선 개선 대상

### [SP-001] 구성 베이스 클래스의 `@Value` 필드 주입 (쿠키 설정 6개)
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractCommonBeanConfig.java:22-38` (사용: `44-56`)
- **현재 문제**: 쿠키 설정 6개를 `protected` 가변 필드에 `@Value` 필드 주입으로 채운다. 추상 구성 베이스이며, 하위 `CommonBeanConfig`가 상속한다. Bean 생성에 필요한 값이 생성 계약(생성자/`@Bean` 파라미터)에 드러나지 않고, Spring 컨테이너 밖에서는 필드 기본값과 주입 상태를 구분할 수 없다. **이전 보고서 H-01이 그대로 잔존**한다.
- **개선 코드**:
  ```java
  // Before
  @Value("${nowone.cookie.default.domain:localhost}")
  protected String cookieDefaultDomain = "localhost";
  // ... 총 6개 필드

  @Bean(name = "cmCookieService")
  CmCookieService cmCookieService() {
      return new CmCookieService(cookieDefaultDomain, cookieDefaultMaxAge, cookieDefaultPath,
              cookieDefaultSameSite, cookieDefaultHttpOnly, cookieDefaultSecure);
  }

  // After — 상태 없는 @Bean 메서드 파라미터 주입
  @Bean(name = "cmCookieService")
  CmCookieService cmCookieService(
          @Value("${nowone.cookie.default.domain:localhost}") String domain,
          @Value("${nowone.cookie.default.maxAge:-1}") int maxAge,
          @Value("${nowone.cookie.default.path:/}") String path,
          @Value("${nowone.cookie.default.sameSite:Lax}") String sameSite,
          @Value("${nowone.cookie.default.httpOnly:true}") boolean httpOnly,
          @Value("${nowone.cookie.default.secure:true}") boolean secure) {
      return new CmCookieService(domain, maxAge, path, sameSite, httpOnly, secure);
  }
  ```
- **기대 효과**: 구성 클래스에서 가변 설정 상태를 제거하고, 정확한 파라미터 순서(`domain, maxAge, path, ...`)가 계약으로 드러나 테스트 가능해진다.
- **참조**: Spring Framework — Constructor/`@Bean` method parameter injection, `@Value` 권장 위치.

---

### [SP-002] 메시지 구성 베이스의 `@Value` 필드 주입 + 가변 `String[]` 노출
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractMessageConfig.java:18-22` (사용: `25-31`)
- **현재 문제**: `baseNames`가 `protected String[]` 가변 배열이며 `@Value` 필드 주입으로 채워진다. 동일 배열이 `setBasenames(baseNames)`에 그대로 전달되어 내부 배열 참조가 공유된다. `@Bean`은 주석 처리되어 있으나 필드 주입 패턴 자체는 **이전 H-02가 그대로 잔존**한다.
- **개선 코드**:
  ```java
  // Before
  @Value("${spring.messages.basename:messages/message, messages/message-error}")
  protected String[] baseNames;
  @Value("${spring.messages.encoding:UTF-8}")
  protected String encoding;

  // After — 생성자 주입 + 방어적 복사
  protected final String[] baseNames;
  protected final String encoding;

  protected AbstractMessageConfig(
          @Value("${spring.messages.basename:messages/message, messages/message-error}")
          String[] baseNames,
          @Value("${spring.messages.encoding:UTF-8}") String encoding) {
      this.baseNames = baseNames.clone();
      this.encoding = encoding;
  }

  MessageSource messageSource() {
      ResourceBundleMessageSource source = new ResourceBundleMessageSource();
      source.setBasenames(baseNames.clone());
      source.setDefaultEncoding(encoding);
      return source;
  }
  ```
- **기대 효과**: 메시지 basename이 생성 시점에 확정되고, 배열 참조 공유로 인한 설정 변질이 차단된다.
- **참조**: `ResourceBundleMessageSource.setBasenames(String...)`.

---

### [SP-003] ExtJS 버전 설정 처리 조건 반전 (설정 값이 무시됨)
- **심각도**: 🔴 High *(설정 처리 기능 결함)*
- **대상**: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/abst/AbstractHttpModelService.java:168-177`
- **현재 문제**: `StringCheck.isNotEmpty(extJsVersion)`이면 **빈 맵을 반환**하고, 값이 비어 있을 때만 `JsonUtil.toStringMap(extJsVersion)`으로 파싱한다. 즉 ExtJS 버전 프로퍼티가 설정된 실제 운영 환경에서 버전 정보 맵이 항상 비어 있고, 미설정 시에만 파싱을 시도한다. 조건이 반대로 뒤집혀 있다.
- **개선 코드**:
  ```java
  // Before
  protected Map<String, String> initExtJsVersion(String extJsVersion) {
      if (StringCheck.isNotEmpty(extJsVersion)) {
          return Map.of();                    // ← 값이 있으면 무시
      }
      Map<String, String> map = JsonUtil.toStringMap(extJsVersion);
      return Collections.unmodifiableMap(map);
  }

  // After
  protected Map<String, String> initExtJsVersion(String extJsVersion) {
      if (StringCheck.isEmpty(extJsVersion)) {
          return Map.of();
      }
      return Collections.unmodifiableMap(JsonUtil.toStringMap(extJsVersion));
  }
  ```
- **기대 효과**: ExtJS 버전 정보가 정상적으로 버전 응답(`getVersionInfo()`)에 반영된다.
- **참조**: 설정 프로퍼티 처리(Configuration Properties) — 값 유무 분기 정확성.

---

## 2. Medium — Spring 경계/불변성 개선

### [SP-004] `@ConfigurationProperties` 빈이 가변 JavaBean + `@Component` 방식
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/prop/HttpActionUrlNameProperties.java:8-20`
- **현재 문제**: `@Component` + `@ConfigurationProperties`로 등록된 가변 JavaBean이며, `getUrlMapping()`이 내부 `HashMap`을 그대로 반환하고 `setUrlMapping()`이 남아 있다. 바인딩 후에도 외부에서 설정 맵을 변경할 수 있어, 이를 참조하는 `AbstractCmActionConfig.httpActionRegistry()`(`:42-46`)가 노출된 내부 맵을 그대로 전달받는다. Boot 4/Spring 7 권장 방식은 `@EnableConfigurationProperties`(또는 `@ConfigurationPropertiesScan`) + 불변 record다.
- **개선 코드**:
  ```java
  // Before
  @Component
  @ConfigurationProperties(prefix = "http-action")
  public class HttpActionUrlNameProperties {
      private Map<String, String> urlMapping = new HashMap<>();
      public Map<String, String> getUrlMapping() { return urlMapping; }
      public void setUrlMapping(Map<String, String> urlMapping) { this.urlMapping = urlMapping; }
  }

  // After
  @ConfigurationProperties(prefix = "http-action")
  public record HttpActionUrlNameProperties(Map<String, String> urlMapping) {
      public HttpActionUrlNameProperties {
          urlMapping = (urlMapping == null) ? Map.of() : Map.copyOf(urlMapping);
      }
  }
  ```
  등록:
  ```java
  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(HttpActionUrlNameProperties.class)
  class HttpActionPropertiesConfiguration {}
  ```
- **기대 효과**: 설정 값이 바인딩 후 고정되고, 반환 맵을 통한 내부 상태 변경 경로가 사라진다.
- **참조**: Spring Boot — `@ConfigurationProperties` + `@EnableConfigurationProperties`, record 바인딩.

---

### [SP-005] 공통 DTO 베이스의 `protected` non-final 필드
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmDTO.java:22-44`
- **현재 문제**: setter는 없지만 필드가 `protected final`이 아니어서 하위 클래스(`SolidCache.DTO` 등)에서 재할당 가능하다. "setter 없는 DTO"와 "언어 수준 불변 DTO"가 일치하지 않는다. **이전 M-02 잔존**.
- **개선 코드**:
  ```java
  // After (발췌) — 언어 수준 불변성 확보
  @Getter @ToString @SuperBuilder(toBuilder = true) @AllArgsConstructor
  public static class DTO implements Serializable {
      private static final long serialVersionUID = 1L;
      protected final String oid;
      protected final String compOid;
      protected final String itemStatus;
      // ... 나머지 필드도 final
  }
  ```
  (`@NoArgsConstructor` 제거 시 JSON 역직렬화·ModelMapper 기본 생성자 의존 확인 필요)
- **기대 효과**: 하위 DTO에서도 필드 재할당이 불가능해진다.
- **참조**: `docs/manual/architecture.md` DTO 불변성 방향.

---

### [SP-006] 네트워크 Request/Response의 setter 전면 노출
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmDTO.java:114-138` (`Request<T>`), `:144-224` (`Response<T>`)
- **현재 문제**: `@Setter`로 모든 필드가 공개되어, 요청/응답 메시지를 전달한 뒤에도 변경할 수 있다. 네트워크 계약 객체로서 프로젝트의 "Request/Response 불변 모델" 방향과 어긋난다. **이전 M-03 잔존**.
- **개선 코드** (호환 getter를 둔 record 예):
  ```java
  public record Response<T>(T data, boolean success, String errorId, String errorMsg,
                            String msgId, String[] msgArgs, int statusCode,
                            Map<String, String> params) {
      public Response {
          params = params == null ? null : Map.copyOf(params);
          msgArgs = msgArgs == null ? null : msgArgs.clone();
      }
      public boolean isSuccess() { return success; }
      public String getErrorMsg() { return errorMsg; }
      // ... 기존 builder/getter/toException 계약 단계적 이행
  }
  ```
- **기대 효과**: 메시지 확정 이후 우발적 변경이 줄고, `msgArgs` 배열 참조 노출도 차단된다.
- **참조**: `docs/manual/architecture.md` 서버 간 Request/Response 불변 모델.

---

### [SP-007] `CmmRequest.DTO` — "변경 불가능" 주석과 실제 동작 불일치
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmRequest.java:25-34`
- **현재 문제**: "변경 불가능한 DTO"로 문서화되어 있으나 필드가 `final`이 아니고, `params` Map을 복사 없이 그대로 보관한다. 호출자가 원본 Map을 수정하면 이미 만든 요청 DTO의 params도 바뀐다. **이전 M-04 잔존**.
- **개선 코드**:
  ```java
  // After (핵심 복사 정책)
  public DTO(T dto, Map<String, Object> params) {
      this.dto = dto;
      this.params = (params == null) ? null
              : Collections.unmodifiableMap(new LinkedHashMap<>(params));
  }
  public DTO(T dto) { this(dto, null); }
  ```
- **기대 효과**: 생성 경로와 무관하게 params가 외부 참조 변경의 영향을 받지 않는다.
- **참조**: `Collections.unmodifiableMap` + 복사 조합.

---

### [SP-008] 캐시 DTO의 `byte[]` 참조 노출 (`SolidCache`)
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/SolidCache.java:45-68` (`DTO` 필드, 특히 `cacheId:50`, `valueBytes:65`), `:105-124` (`Input.toDTO()`)
- **현재 문제**: 불변 DTO로 표기되었지만 `byte[]` 필드의 Lombok getter가 배열 참조를 그대로 반환하고, `Input.toDTO()`도 입력 배열을 그대로 builder에 전달한다. 캐시 값(민감할 수 있음)의 참조 공유가 발생한다. **이전 M-05 잔존**.
- **개선 코드**:
  ```java
  private static byte[] copy(byte[] v) { return v == null ? null : v.clone(); }

  public DTO toDTO() {
      return DTO.builder()
          .cacheId(copy(cacheId))
          .valueBytes(copy(valueBytes))
          // ...
          .build();
  }
  // DTO getter에서도 내부 배열을 직접 노출하지 않음
  public byte[] getCacheId() { return copy(cacheId); }
  public byte[] getValueBytes() { return copy(valueBytes); }
  ```
- **기대 효과**: 입력/DTO/조회 경계의 배열 참조 공유를 끊어 캐시 내부 상태 변조 경로를 차단한다.

---

### [SP-009] 응답 DTO `msgArgs` 배열이 불변성 경계를 통과
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmResponse.java:36` (필드), `:52-58` (생성자), `:111-121` (`toDTO()`)
- **현재 문제**: `msgArgs`가 생성자에서 그대로 저장되고 getter도 배열 참조를 반환한다. 입력 배열이나 조회 배열을 수정하면 이미 만들어진 응답 DTO의 메시지 인자도 변경된다. **이전 M-06 잔존**.
- **개선 코드**:
  ```java
  this.msgArgs = (msgArgs == null) ? null : msgArgs.clone();  // 생성자
  public String[] getMsgArgs() { return msgArgs == null ? null : msgArgs.clone(); } // getter
  ```
- **기대 효과**: 응답 확정 후 외부 배열 변경이 응답에 전파되지 않는다.

---

### [SP-010] 이벤트 `params` Map의 참조 공유
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEvent.java:174-179` (4인자 생성자), 필드 `:108-109`
- **현재 문제**: `params`는 `final`이지만, 수동 생성자는 전달받은 Map을 그대로 저장한다(`this.params = params;`). final은 재할당만 막으므로 원본 Map 변경이 이벤트에 반영된다. 클래스 Javadoc도 "params가 null일 수 있음"을 명시하지만 복사는 하지 않는다. **이전 M-07 잔존**.
- **개선 코드**:
  ```java
  public AbstractEvent(String eventType, D dto, D beforeDTO, Map<String, Object> params) {
      this.eventType = eventType;
      this.beforeDTO = beforeDTO;
      this.dto = dto;
      this.params = (params == null) ? null
              : Collections.unmodifiableMap(new LinkedHashMap<>(params));
  }
  ```
- **기대 효과**: 발행 이후 원본 Map 수정이 이벤트 내용을 바꾸지 못한다.

---

### [SP-011] `PageResult`의 원본 List 보관·직접 반환
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/PageResult.java:31-36` (전체 인자 생성자), `:69-71` (`getList()`)
- **현재 문제**: 생성자에서 List를 복사하지 않고 getter가 같은 List를 반환한다. 원본/반환 List 변경이 결과 객체의 스냅샷 의미를 훼손한다. **이전 M-08 잔존**.
- **개선 코드**:
  ```java
  private final List<T> list;

  public PageResult(List<T> list, int page, int size, long totalCount) {
      this.list = (list == null) ? null : List.copyOf(list);
      this.page = page;
      this.size = size;
      this.totalCount = totalCount;
  }
  public List<T> getList() { return list; }
  ```
  ※ `getList()` 결과를 하위에서 변경하는 호출처가 있으면 `List.copyOf`는 계약 변경이므로 사전 확인 필요.
- **기대 효과**: 페이징 결과를 생성 시점 스냅샷으로 취급할 수 있다.

---

### [SP-012] 단건 조회 서비스의 읽기 트랜잭션 경계 불일치
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java:44-52` (`get`, `getFirst`) vs `:88-108` (`list`, `listWithPage`, `count`, `countAll`은 `readOnly=true`)
- **현재 문제**: 목록·카운트 조회에는 `@Transactional(readOnly=true)`가 있으나 단건 조회(`get(ID)`, `getFirst(SearchParam)`)에는 없다. 서비스 경계가 일관되지 않다. **이전 M-09 잔존**.
- **개선 코드**:
  ```java
  @Override
  @Transactional(readOnly = true)
  public D get(ID oid) { return getRepository().get(oid); }

  @Override
  @Transactional(readOnly = true)
  public D getFirst(SearchParam sp) { return getRepository().getFirst(sp); }
  ```
- **기대 효과**: 단건/목록 조회 트랜잭션 계약이 일치하고, JPA 더티 체킹/flush 오버헤드가 줄어든다.
- **참조**: Spring — `@Transactional(readOnly = true)`.

---

### [SP-013] `AbstractSolidCacheService` 삭제/조회 편의 메서드의 self-invocation
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractSolidCacheService.java:59-74`
- **현재 문제**: 외부 진입점 `remove(String oid)`(`:66-74`)와 `get(String oid)`(`:59-64`)에 트랜잭션 annotation이 없고, 같은 객체의 `remove(D)`/`get(ID)`를 호출한다. 프록시 기반 AOP에서 이 내부 호출은 프록시를 통과하지 않아 `@Transactional`이 새로 적용되지 않는다. `remove(String)`은 쓰기 경로인데 트랜잭션 경계가 불명확하다. **이전 M-10 잔존**.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public void remove(String oid) {
      byte[] cacheId = UuidUtil.toBytes(oid);
      @SuppressWarnings("unchecked")
      D dto = (D) SolidCache.DTO.builder().cacheId(cacheId).build();
      remove(dto);   // 외부 진입점(프록시 통과)의 트랜잭션 경계로 진입
  }

  @Override
  @Transactional(readOnly = true)
  public SolidCache.DTO get(String oid) {
      return get(UuidUtil.toBytes(oid));
  }
  ```
- **기대 효과**: 편의 overload로 들어온 호출에도 트랜잭션 경계가 명시적으로 적용된다.
- **참조**: Spring AOP — self-invocation은 advice 미적용.

---

## 3. Low — Modern Java 표현 및 인프라 정리

### [SP-014] `TypeCastUtil`의 `instanceof` 검사 후 반복적 명시적 캐스팅
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/TypeCastUtil.java:45-46`, `:61-62`, `:77-78`, `:139-141`
- **현재 문제**: 타입 검사 통과 후 `(Integer) value`, `(Number) value`, `(Long) value`, `(Boolean) value`로 다시 캐스팅한다. **이전 L-02 중 `AbstractJPAAdapter` 부분은 잔존**(`AbstractJPAAdapter.java:681-692`)하나 `TypeCastUtil`도 미적용 상태다.
- **개선 코드**:
  ```java
  if (value instanceof Integer i) return i;
  if (value instanceof Number n) return n.intValue();
  // ...
  if (value instanceof Boolean b) return b;
  ```
- **기대 효과**: 타입 검사·사용 대상이 한 번에 연결되어 캐스팅 중복이 사라진다.

---

### [SP-015] 값 반환 중심 enum 분기에 switch expression 미사용 (crypto)
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/AbstractCryptoService.java:184-203`(`getBlockAlgorithm`), `:208-221`(`getPwHashAlgorithm`), `:226-239`(`getPkiAlgorithm`), `:244-257`(`getMacAlgorithm`), `:262-279`(`getHashAlgorithm`), `:287-297`(`getRandomAlgorithm`)
- **현재 문제**: enum 분기가 전통적 `switch` statement + 개별 `return`으로 구성되어 있다. JDK 25에서는 값 선택 로직을 switch expression으로 표현하는 것이 관용적이다. **이전 L-03 잔존**.
- **개선 코드**:
  ```java
  protected String getBlockAlgorithm(CryptoEnum.BlockType blockType) {
      requireNotNull(blockType, "blockType");
      return switch (blockType) {
          case AES_CBC_NOPAD  -> "AES/CBC/NoPadding";
          case AES_CBC_PKCS5  -> "AES/CBC/PKCS5Padding";
          case SEED_CBC_NOPAD -> "SEED/CBC/NoPadding";
          case SEED_CBC_PKCS5 -> "SEED/CBC/PKCS5Padding";
          case ARIA_CBC_NOPAD -> "ARIA/CBC/NoPadding";
          case ARIA_CBC_PKCS5 -> "ARIA/CBC/PKCS5Padding";
          default -> throw unsupported("BlockType", blockType);
      };
  }
  ```
- **기대 효과**: 분기별 반환 의도가 하나의 표현식으로 명확해진다.
- **참조**: JEP 361 (Switch Expressions).

---

### [SP-016] `PwEncodeDTO`의 "변경 불가능" params에 `final` 누락
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/PwEncodeDTO.java:13`
- **현재 문제**: 생성자에서 Map을 복사하여 `Collections.unmodifiableMap`으로 감싸는 처리는 적절하지만 필드에 `final`이 없어 재할당 금지 의도가 선언에 드러나지 않는다. **이전 L-01 잔존**.
- **개선 코드**:
  ```java
  private final String key;
  private final Map<String, Object> params;  // ← final 추가
  ```
- **기대 효과**: 불변성 계약이 선언 수준에서 명확해진다.

---

### [SP-017] 읽기 용도 Stream 수집에 `Collectors.toList()` 사용
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java:97`, `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractCmRestClient.java:31,37`
- **현재 문제**: GraphQL 배치 OID 목록은 이후 IN 조건으로만 전달되고 지역에서 변경하지 않는데 `Collectors.toList()`를 쓴다. **이전 L-04 잔존**(일부 리팩토링 흔적은 있으나 해당 라인은 그대로).
- **개선 코드**:
  ```java
  List<String> oidList = chunk.stream().map(parentOidGetter).toList(); // 불변
  ```
  ※ REST 클라이언트 반환 List처럼 외부 공개 계약이면 반환 타입의 가변성 계약을 먼저 확인.
- **기대 효과**: 읽기 전용 수집 의도가 명확해진다.

---

### [SP-018] 내부 전용 변환의 빈 결과에 가변 컬렉션 사용
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchUtil.java:42-44`
- **현재 문제**: private 변환 메서드 `toStringList`의 null 분기가 가변 `new ArrayList<>()`를 반환한다. 호출 경로는 반환 List에 `contains()`만 사용하므로 빈 결과에 가변성이 필요 없다. **이전 L-05 잔존**.
- **개선 코드**:
  ```java
  if (keyword == null) {
      return List.of();
  }
  ```
- **기대 효과**: 빈 결과가 읽기 전용 값이라는 의도가 명확해진다.

---

### [SP-019] 고정 다중 행 HTML 조각에 text block 미사용
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/TreeUtil.java:160-188` (`appendHtml`)
- **현재 문제**: 고정 HTML 조각을 여러 `append()`와 따옴표 escape, `\n`으로 표현한다(`:169-171` 등). **이전 L-06 잔존**.
- **개선 코드**:
  ```java
  html.append("""
          <li class="nav-item">
            <a href="#" class="nav-link">
              <i class="nav-icon bi bi-speedometer"></i>
          """);
  ```
  ※ text block의 incidental indentation과 마지막 줄바꿈이 기존 출력과 동일한지 검증 필요.
- **기대 효과**: 다중 행 문자열의 실제 마크업을 직접 읽을 수 있다.
- **참조**: JEP 378 (Text Blocks).

---

### [SP-020] `CmRequestContextTaskDecorator`(TaskDecorator) 미등록 — dead async 인프라
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/ctx/CmRequestContextTaskDecorator.java:1-88`
- **현재 문제**: ScopedValue/MDC를 `@Async` 스레드로 전파할 `TaskDecorator` 구현체가 존재하지만, 이를 반환하는 `@Bean`/`ThreadPoolTaskExecutor` 설정은 `:53-88`에 **주석으로만** 존재하고 `@EnableAsync`도 주석 상태다. 저장소 전체에서 이 클래스는 어디에도 Bean으로 등록/참조되지 않는다(구현체 1건 + 주석 1건). 활성 `@Async` 메서드도 0건. 즉 현재는 의도한 비동기 컨텍스트 전파가 동작하지 않는 dead infra다.
- **개선 코드**(의도한 활성화 예):
  ```java
  @Configuration
  @EnableAsync
  public class AsyncConfig {
      @Bean
      TaskDecorator taskDecorator() { return new CmRequestContextTaskDecorator(); }

      @Bean(name = "asyncExecutor")
      ThreadPoolTaskExecutor asyncExecutor(TaskDecorator taskDecorator) {
          ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
          executor.setCorePoolSize(5);
          executor.setMaxPoolSize(10);
          executor.setQueueCapacity(1000);
          executor.setThreadNamePrefix("Async-Task-");
          executor.setTaskDecorator(taskDecorator);
          executor.initialize();
          return executor;
      }
  }
  ```
  또는, 비동기를 사용하지 않을 계획이면 dead 클래스/주석을 제거한다.
- **기대 효과**: ScopedValue/MDC 전파 정책이 명시적으로 확정되고, 사용하지 않는다면 혼란스러운 dead code가 제거된다.
- **참조**: Spring — `ThreadPoolTaskExecutor`, `TaskDecorator`, `@EnableAsync`.

---

### [SP-021] 미사용 dead 클래스 (`AuditFlusher`, multi-tenant `AsyncConfig`)
- **심각도**: 🔵 Low
- **대상**:
  - `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/ctx/AuditFlusher.java:1-24` — 본문 전체가 주석 처리, 반환값/필드 없음
  - `now-cm/now-cm-multi-tenant/src/main/java/com/nowone/web/cm/tenant/config/AsyncConfig.java:1-23` — 클래스 본문 전체가 주석 처리된 빈 클래스
- **현재 문제**: 두 클래스 모두 실행 로직이 전부 주석으로 비활성화된 빈 껍데기이며 저장소 어디에서도 참조되지 않는다. 컴파일은 되지만 dead code로 유지보수 혼란을 준다.
- **개선 코드** (택1):
  ```java
  // 비활성 상태로 유지할 경우: 클래스 제거 또는 실제 구현 복원
  // 실제 구현 예 (AuditFlusher)
  public void flush(CmRequestContext ctx, int status) {
      logger.info("[AUDIT_FLUSH] traceId={} tenantId={} status={}",
              ctx.getRequestId(), ctx.getTenantId(), status);
      String e;
      while ((e = ctx.events.poll()) != null) {
          logger.info("[AUDIT] requestId={} tenantId={} msg={}",
                  ctx.getRequestId(), ctx.getTenantId(), e);
      }
  }
  ```
- **기대 효과**: dead code 제거 또는 로깅/감사 기능 복원으로 코드베이스 명확성 향상.
- **참조**: 없음(유지보수 관점).

---

### [SP-022] 추상 생성자의 `@Value` — 상속 시 중복·무효 주입
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractErrorMsgService.java:29-42` ↔ `DefaultErrorMsgService.java:10-15`
- **현재 문제**: 추상 클래스 생성자에 `@Value`가 붙어 있고, 하위 `DefaultErrorMsgService` 생성자에도 동일한 `@Value`가 다시 붙는다. Spring은 실제 생성되는 구체 클래스의 생성자만 처리하므로 추상 클래스 생성자의 `@Value`는 사실상 무효이며, 동일 프로퍼티 선언이 두 곳에 중복돼 유지보수 시 불일치 위험이 있다. (동일 패턴이 `FileDownController`/`FileUploadController` 하위 계열에서도 반복된다.)
- **개선 코드**:
  ```java
  // After: 추상 베이스는 순수 값만 받고, @Value 바인딩은 구체 Bean 생성자에 단일화
  public AbstractErrorMsgService(String loginErrorMsgType, String simpleTypeExcludes,
          String throwErrorCodes) {
      // ... 기존 초기화
  }
  ```
  (`DefaultErrorMsgService`의 `@Value` 선언만 남김)
- **기대 효과**: 프로퍼티 바인딩 지점이 구체 Bean에 단일화되어, 중복 선언·오해를 제거한다.
- **참조**: Spring — constructor injection은 인스턴스화되는 구체 클래스 기준.

---

## 4. 검증 결과 — 요청 카테고리 중 발견되지 않은 항목

다음은 소스 전수 검색으로 확인했으며 위반/사용이 **발견되지 않았다**(추측 finding에서 제외).

| # | 카테고리 | 결과 |
|---|---|---|
| 2 | 레거시 `javax.servlet/persistence/validation/annotation/transaction` | **0건** (모두 `jakarta.*`) |
| 2 | `WebSecurityConfigurerAdapter`, `authorizeRequests`, `antMatchers`, `SecurityFilterChain` | **0건** (`now-cm-webmvc-security`는 Java 소스 없음, build.gradle만 존재) |
| 2 | `RestTemplate` | **0건** (`AbstractRestClient`는 Spring `RestClient` 기반 — 적절) |
| 3 | 활성 `@Autowired` 필드 주입 | **0건** (주석 처리 `@Autowired` 1건만 `AbstractHttpModelService.java:25`) |
| 9 | `@Cacheable`/`@EnableCaching`/`@CacheEvict` | **0건** (커스텀 `CmCacheManager` 사용 — 별도 설계 판단) |
| 10 | 활성 `@Async`/`@EnableAsync` | **0건** (SP-020 참조: 인프라 미등록) |
| 11 | `@Retryable`/spring-retry | **0건** |
| 14 | `@Valid`/`@Validated` | **0건** (커스텀 `org.springframework.validation.Validator` + `@Size` 엔티티 검증 사용) |
| 15 | Spring Data REST / HATEOAS | **0건** (오버엔지니어링 없음) |
| 16 | Actuator | **0건** (전 저장소 `build.gradle`에 actuator 없음 — 운영 관측성은 별도 검토 필요) |
| 17 | Lombok `@Data` | **0건** (`@Getter/@Setter/@Builder/@AllArgsConstructor` 사용) |
| 21 | `final` 클래스/메서드로 인한 CGLIB 프록시 실패 | **0건** |

### 참고: 이미 올바르게 적용된 패턴 (개선 불필요)
- 생성자 주입 + 불변 필드: `SpringEventPublisher`(`:11-15`), `GqlSchemaMappingAspect`(`:45-52`), `AbstractJPAAdapter`(`:54-75`)
- JPA 어댑터 생성자 `@Value` 파라미터 주입: `AbstractTreeJPAAdapter.java:38-56`, `AbstractSolidCacheJPAAdapter.java:35-45`
- GraphQL 예외 해석: `AbstractDataFetcherExceptionResolver` — `DataFetcherExceptionResolverAdapter` 표준 훅과 pattern matching 사용
- 응답 암호화: `CmRestCryptoResponseAdvice` — `ResponseBodyAdvice` + pattern matching(`instanceof ServletServerHttpRequest servletRequest`)

### 환경 관찰 (finding 아님, 참고)
- `build.gradle:73-80`에 `sourceCompatibility/targetCompatibility = JavaVersion.VERSION_23`가 주석으로 남아 있고 실효 설정은 `toolchain { languageVersion = JavaLanguageVersion.of(25) }`(`:81-87`)이다. build script 정리 대상이지만 소스 결함은 아니다.

---

## 5. 우선순위 적용 권고

| 순위 | 대상 | 핵심 행동 |
|---|---|---|
| **1순위** | SP-001, SP-002 | 구성 클래스의 `@Value` 필드 주입 제거 |
| **2순위** | SP-003 | ExtJS 버전 처리 조건 반전 수정 (기능 결함) |
| **3순위** | SP-004 | `HttpActionUrlNameProperties` → record + `@EnableConfigurationProperties` |
| **4순위** | SP-008, SP-009, SP-010, SP-011 | 배열·컬렉션 방어적 복사 |
| **5순위** | SP-013, SP-012 | 서비스 진입점 트랜잭션 경계 정리 |
| **6순위** | SP-005, SP-006, SP-007 | DTO 불변성 계약(계약 영향도 확인 후) |
| **7순위** | SP-020, SP-021 | dead async infra/빈 클래스 정리 |
| **8순위** | SP-014~SP-019, SP-022 | Modern Java 표현 및 선언 명시성 |

### 권고하지 않는 일괄 변경
- 모든 DTO를 `record`로 전환(상속 DTO·ModelMapper·JSON 역직렬화 영향 큼)
- 모든 컬렉션을 `Map.of()`/`List.of()`로 치환(null 허용 동작 변경)
- `var` 미사용을 독립 위반으로 취급
- Java SE 정상 `javax.*`를 Jakarta로 치환
- 발견되지 않은 `RestTemplate`/레거시 Security 이전 작업 추가

---

## 6. 종료 보고

1. **작성 파일**: `aiworks/analysis/now-cm/03-spring-best-practices.md` (본 문서, 기존 18건 문서를 새 22건 분석으로 덮어씀)
2. **총 finding**: **22건** — High **3**, Medium **10**, Low **9**
3. **이전 분석 대비**:
   - **해결 확인**: 없음(핵심 High/Medium은 대부분 잔존). 단, `SearchUtil` 패턴 매칭/switch expression 도입, `AbstractTreeJPAAdapter`·`AbstractSolidCacheJPAAdapter`·`DefaultFileUploadController` 등의 생성자 `@Value` 주입 전환은 이미 반영됨.
   - **잔존**: SP-001(구 H-01), SP-002(구 H-02), SP-005~SP-012, SP-014~SP-019 (구 M-02~M-10, L-01~L-06 계열)
   - **신규**: SP-003(ExtJS 조건 반전), SP-013(트리/캐시 서비스 self-invocation), SP-020(TaskDecorator 미등록), SP-021(dead 클래스), SP-022(추상 생성자 `@Value` 중복)
4. **발견하지 못한 카테고리**: 위 4장 표 참조 — 레거시 API(카테고리 2), `@Autowired` 필드 주입(3), Spring Cache(9), Spring Async 활성(10), Spring Retry(11), Bean Validation(14), Data REST/HATEOAS(15), Actuator(16), Lombok `@Data`(17), AOP final 프록시(21)는 해당 없음. **저장소 차원의 Actuator/Spring Cache 미도입은 결함이 아니라 설계 선택**으로 판단하여 finding으로 만들지 않았으며, 운영 관측성은 별도 검토 항목으로 남긴다.
