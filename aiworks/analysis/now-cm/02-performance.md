# now-cm 성능 & 효율성 분석 (재분석)

## 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-11 |
| 기준 커밋 | `b50276cdb` (formatter 적용) |
| 분석 대상 | `D:\now_works\now-msa\now-cm` 운영 소스 **372개** Java 파일 |
| 총 finding | **20건** (🔴 High 3 / 🟡 Medium 8 / 🔵 Low 9) |
| 분석 방식 | 정적 소스 검토 (`ast_grep_search` / `grep` / `read`) + 이전 finding 재검증 |
| 제외 경로 | `now-cm/now-cm-gen/**`, `**/build/**`, `**/target/**`, `**/src/test/**`, `**/.gradle/**` |

**이전 17건 대비 요약:** 완전 해결 5건, 부분 해결 2건, 잔존 10건, 신규 9건.

> 이 보고서는 이전 `02-performance.md`를 폐기하고 현재 코드를 다시 검증한 결과다. 이전 finding은 코드로 재확인하여 "해결/부분/잔존"을 판정한 뒤 반영했다.

---

## 1. 이전 finding 재평가 결과

| 이전 ID | 내용 | 판정 | 근거 |
|---|---|---|---|
| H-1 | `addAll` 단건 루프 → 배치 미사용 | **부분 해결** | `AbstractJPAAdapter.addAll`은 `BATCH_SIZE=100` 배치로 개선됨. 그러나 서비스 계층 `AbstractCmService.addAll`은 여전히 단건 `add` 루프 (PF-0004) |
| H-2 | `getFetchJoin` 빈 맵 → N+1 | **잔존** | `AbstractJPAAdapter.java:239-241` 여전히 `Collections.emptyMap()` (PF-0002) |
| H-3 | `findAllEntity` 무제한 조회 | **잔존** | `AbstractJPAGenericAdapter.java:93-95` 여전히 `findAll()` (PF-0001) |
| M-1 | `Pattern.matches` 재컴파일 | **해결** | `PatternValidator`가 `PATTERN_CACHE`(ConcurrentHashMap) 사용 |
| M-2 | `DateTimeFormatter.ofPattern` 매 호출 | **부분 해결** | `toStr` 경로는 `FORMATTER_CACHE` 적용. 파싱 경로(182·207행)는 미적용 (PF-0005) |
| M-3 | `replaceAll` 정규식 재컴파일 | **부분 해결** | `DataNormUtil`은 `NON_DIGIT` 상수로 해결. `MaskingUtil.onlyDigits`는 미해결 (PF-0012) |
| M-4 | `getParameterMap()` 매 호출 복사 | **잔존** | `CmHttpServletRequestWrapper.java:171` 매 호출 `copyParameterMap` (PF-0010) |
| M-5 | OIDC `IDTokenValidator` 매 호출 | **잔존** | `AbstractOIDCSnsAuthService.java:258` (PF-0006) |
| M-6 | JWK 파싱/직렬화 캐시 부재 | **잔존** | `JwtKey.getJwkList()` 매 호출 Base64 재계산 (PF-0007) |
| M-7 | 인메모리 어댑터 Map 전체 복사 | **부분 해결** | `listAll()`은 `unmodifiableMap` 뷰로 해결. `get()`은 여전히 복사 (PF-0014) |
| M-8 | 캐시 Write-Behind `runAsync` 스레드 홉 | **해결** | `cacheExecutor.execute(...)` 직접 사용, `CompletableFuture.runAsync` 제거 |
| L-1 | `digestMsg(InputStream)` 미종료 | **해결** | `finally`에서 `in.close()` 수행 (`AbstractBaseCryptoService.java:536-544`) |
| L-2 | 해시 유틸 `MessageDigest` 매 호출 생성 | **잔존** | `ShaUtil`, `StaticCryptoService`, `FileContentInfo`, `AbstractBaseCryptoService` (PF-0011, PF-0013) |
| L-3 | 무거운 보안 static 초기화 | **잔존** | `AbstractCryptoService` DRBG static 블록 (변동 없음) |
| L-4 | `JpaCriteriaSupport.traversePath` split 재컴파일 | **해결** | `DOT_PATTERN` 상수 사용 (`JpaCriteriaSupport.java:237-243`) |
| L-5 | `removeByPrefix` 컬렉션 재생성 | **잔존** | `LocalDistCmCache.java:187-190` (PF-0015) |
| L-6 | 소규모 오버헤드 묶음 | **부분/잔존** | OIDC `getJWTClaimsSet()` 중복·`parallelStream`·`saveGetParam split("&")` 잔존 (PF-0016, PF-0017) |
| (별도) M-9 | `GqlSchemaMappingAspect` 리플렉션 반복 | **해결** | `fieldCache`/`pathCache` ConcurrentMap 캐시 도입 |

---

## 2. High

### [PF-0001] PF-0001: `findAllEntity()` 무제한 전체 테이블 조회
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAGenericAdapter.java:93-95`
- **현재 문제**: 조건·정렬·페이징 없이 `getJPARepository().findAll()`을 호출한다. `AbstractJPAAdapter.listEntityBySearchParam(null)` 경로에서도 `param == null`이면 전체 로드 경로로 이어진다. 읽기 전용 대용량 테이블에서 OOM/응답 지연 위험이 있다. (이전 H-3 잔존, 재확인)
- **개선 코드**:
  ```java
  // Before
  protected List<E> findAllEntity() {
      return getJPARepository().findAll();
  }

  // After: 상한/페이징 강제 (읽기 전용 대용량 대비)
  protected List<E> findAllEntity(int maxRows) {
      Pageable limit = PageRequest.of(0, maxRows, Sort.by("oid"));
      return getJPARepository().findAll(limit).getContent();
  }
  ```
- **기대 효과**: 무제한 로딩으로 인한 메모리 폭증 방지, 조회 응답 시간 안정화.
- **측정 가능 지표**: 전체 행 100만 건일 때 힙 점유 수백 MB → 상한(예: 1만)으로 수 MB, GC pause 감소.

### [PF-0002] PF-0002: 기본 `getFetchJoin` 빈 맵 → DTO 변환 시 지연 로딩 N+1
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java:239-241`, `:143-149`
- **현재 문제**: 기본 `getFetchJoin`이 `Collections.emptyMap()`을 반환하므로 to-one 연관이 지연 로딩된다. `convertListToDTO`가 `entityList.stream().map(convertToDTO)`로 항목별 매핑할 때 DTO 매핑이 연관 필드를 참조하면 목록 건수만큼 추가 SELECT가 발생한다. 방어 장치가 서브클래스 오버라이드에만 의존한다. (이전 H-2 잔존)
- **개선 코드**:
  ```java
  // Before
  protected Map<String, JoinType> getFetchJoin(SearchParam searchParam) {
      return Collections.emptyMap();
  }

  // After: 목록 응답에 필요한 to-one 연관을 명시적으로 fetch
  @Override
  protected Map<String, JoinType> getFetchJoin(SearchParam searchParam) {
      return Map.of("dept", JoinType.LEFT, "code", JoinType.LEFT);
  }
  ```
  연관이 복잡하면 리포지토리 조회에 `@EntityGraph(attributePaths = {"dept", "code"})`를 병행한다.
- **기대 효과**: 목록 조회 시 `1 + N` 쿼리 → `1` 쿼리.
- **측정 가능 지표**: 100건 목록 기준 쿼리 101회 → 1회, 응답 지연 대폭 감소.

### [PF-0003] PF-0003: `InterActionRegistry` 생성자가 빈 `snapshot`을 순회 → 액션 미등록
- **심각도**: 🔴 High
- **대상**: `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/impl/InterActionRegistry.java:22-26`
- **현재 문제**: `snapshot = new HashMap<>(actionMap.size())`로 **빈** 맵을 만들어 놓고 `for (String name : snapshot.keySet())`를 순회한다. 따라서 `register`가 단 한 번도 호출되지 않아 `actionMap`의 액션이 전혀 등록되지 않고, `getAction()`은 항상 `NOT_FOUND`를 던진다. `actionMap`은 `size()`/`isEmpty()` 확인 외에 사용되지 않는다. (신규 — 이전 보고서 미탐지, 단순 성능이 아니라 기능 결함)
- **개선 코드**:
  ```java
  // Before
  Map<String, CmAction<InterActionParam, CmDataMap>> snapshot = new HashMap<>(actionMap.size());
  for (String name : snapshot.keySet()) {
      this.register(name, snapshot.get(name));
  }

  // After
  actionMap.forEach(this::register); // InterAction extends CmAction<...>
  ```
- **기대 효과**: 액션 레지스트리 정상 등록, 빈 HashMap 할당/무의미 순회 제거.
- **측정 가능 지표**: 등록 건수 0 → N, `getAction()` NOT_FOUND 오동작 제거.

---

## 3. Medium

### [PF-0004] PF-0004: 서비스 계층 `addAll`이 단건 `add`를 루프로 반복 (배치 경로 미사용)
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java:64-66`
- **현재 문제**: `AbstractJPAAdapter.addAll`은 배치 persist로 개선되었지만, 서비스 계층 `addAll`은 여전히 `for (D dto : dtoList) add(dto);`로 단건 `add`(→ `convertToEntity` + `touchInsertUpdate` + `persist`)를 반복한다. 어댑터의 배치 경로를 우회하므로 항목마다 ModelMapper 변환/터치 오버헤드가 누적되고, 배치 사이즈 기반 flush도 적용되지 않는다.
- **개선 코드**:
  ```java
  // Before
  for (D dto : dtoList) {
      add(dto); // 단건과 동일한 라이프사이클
  }

  // After: 어댑터의 배치 경로로 위임
  getRepository().addAll(dtoList);
  ```
- **기대 효과**: 항목별 변환/터치 비용 및 flush 왕복 감소.
- **측정 가능 지표**: 1만 건 등록 시 단건 변환 1만 회 → `BATCH_SIZE=100` 단위 배치, SQL 왕복 대폭 감소.

### [PF-0005] PF-0005: `DateUtil` 파싱 경로가 `FORMATTER_CACHE`를 우회
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/DateUtil.java:180-183`, `:205-208`
- **현재 문제**: `toStr(dateTime, pattern)`은 `FORMATTER_CACHE`를 사용하도록 개선되었으나, 파싱 경로 `toLocalDateTime(String, String)`(182행)과 `toTimeMillis(String, String)`(207행)은 여전히 `DateTimeFormatter.ofPattern(pattern)`을 직접 호출해 매번 새 포매터를 생성한다. (이전 M-2 부분 잔존)
- **개선 코드**:
  ```java
  // Before
  public static LocalDateTime toLocalDateTime(String dateStr, String pattern) {
      Objects.requireNonNull(pattern, "pattern must not be null");
      return toLocalDateTime(dateStr, DateTimeFormatter.ofPattern(pattern));
  }

  // After
  public static LocalDateTime toLocalDateTime(String dateStr, String pattern) {
      Objects.requireNonNull(pattern, "pattern must not be null");
      return toLocalDateTime(dateStr, FORMATTER_CACHE.computeIfAbsent(pattern, DateTimeFormatter::ofPattern));
  }

  // toTimeMillis(String, String) 도 동일하게 FORMATTER_CACHE 사용
  ```
- **기대 효과**: 반복 날짜 파싱 시 포매터 생성 비용 제거.
- **측정 가능 지표**: 파싱 1만 회 기준 포매터 생성 1만 회 → 패턴별 1회.

### [PF-0006] PF-0006: OIDC 토큰 검증 시 `IDTokenValidator` 매 호출 생성 → JWKS 재조회
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java:246-268` (특히 258행)
- **현재 문제**: 검증마다 `new IDTokenValidator(..., jwkSetURL)`를 생성한다. Nimbus validator 내부 JWKSet 캐시가 인스턴스별로 초기화되어 SNS 콜백(로그인)마다 JWKS 원격 재조회가 발생할 수 있다. `opMetadata`는 캐시하지만 validator는 캐시하지 않는다. (이전 M-5 잔존)
- **개선 코드**:
  ```java
  private final Map<JWSAlgorithm, IDTokenValidator> validatorCache = new ConcurrentHashMap<>();

  protected void validateTokenSign(JWT idToken, String nonceValue) {
      if (opMetadata == null || opMetadata.getJWKSetURI() == null) return;
      JWSAlgorithm jwsAlg = (JWSAlgorithm) idToken.getHeader().getAlgorithm();
      IDTokenValidator validator = validatorCache.computeIfAbsent(jwsAlg, alg -> {
          try {
              return new IDTokenValidator(getOidcIssuer(), getOidcClient(), alg, opMetadata.getJWKSetURI().toURL());
          } catch (MalformedURLException e) {
              throw new CmException(CmErrorCode.SNS_FAILED, e);
          }
      });
      Nonce nonce = StringCheck.isEmpty(nonceValue) ? null : new Nonce(nonceValue);
      validator.validate(idToken, nonce);
  }
  ```
- **기대 효과**: 로그인마다 발생하던 JWKS 원격 조회 제거, 인증 지연 감소.
- **측정 가능 지표**: 로그인 100회 기준 JWKS 원격 조회 100회 → (캐시 TTL 내) 1회.

### [PF-0007] PF-0007: `JwtKey.getJwkList()`가 매 호출 Base64/키 생성 재계산 (캐시 없음)
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-token-jwt/src/main/java/com/nowone/cm/token/jwt/dto/JwtKey.java:141-154`, `:110-119`, `:209-236`
- **현재 문제**: `getJwkList()`는 호출 시마다 키별 `Base64Util.toBase64Url(modulus/exponent)`를 다시 계산한다. `getToken()`은 `token` 문자열만 캐시하며 JWK 목록 결과는 캐시하지 않는다. 또한 생성자에서 `List.copyOf`/`Map.copyOf`로 **불변 복사한 뒤** `parse()`가 `keyList.add(kidMap.put...)`를 수행하므로 token 기반 생성 시 `UnsupportedOperationException` 위험이 있다(불변화 리팩토링 부작용). (이전 M-6 잔존 + 신규 결함)
- **개선 코드**:
  ```java
  // 1) JWK 목록 캐시
  private volatile List<Map<String, String>> jwkListCache;

  public List<Map<String, String>> getJwkList() {
      List<Map<String, String>> cached = jwkListCache;
      if (cached == null) {
          cached = buildJwkList();
          jwkListCache = cached;
      }
      return cached;
  }

  // 2) parse() 이후에 불변화
  private JwtKey(Builder builder) {
      this.keyList = new ArrayList<>(builder.keyList);
      this.kidMap = new HashMap<>(builder.kidMap);
      this.useMap = new HashMap<>(builder.useMap);
      this.algMap = new HashMap<>(builder.algMap);
      if (builder.token != null) {
          this.token = builder.token;
          parse(); // 이 시점 map/list는 가변
      }
      this.keyList = List.copyOf(this.keyList);
      this.kidMap = Map.copyOf(this.kidMap);
      this.useMap = Map.copyOf(this.useMap);
      this.algMap = Map.copyOf(this.algMap);
  }
  ```
- **기대 효과**: JWKS 엔드포인트 반복 호출 시 Base64 재계산 제거, token 기반 생성 오류 방지.
- **측정 가능 지표**: JWKS 요청 1,000회 기준 Base64 재계산 1,000회 → 1회.

### [PF-0008] PF-0008: `CmPathNode.addChild`가 자식 추가마다 서브트리 DFS + `List.contains` 수행 → O(N²)
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/CmPathNode.java:104-120`, `:123-138`
- **현재 문제**: `addChild`마다 ① `containsNode(child, this)`가 `IdentityHashMap`+`ArrayDeque`를 새로 만들어 child 서브트리를 DFS하고, ② `this.children.contains(child)`가 O(자식 수)로 선형 탐색한다. 트리를 조립할 때 노드마다 이 두 비용이 발생해 전체 조립이 최악 O(N²)이 된다. `TreeUtil.toTreeList`가 모든 노드에 대해 `addChild`를 호출하므로 대형 메뉴 트리에서 비용이 급증한다. (신규)
- **개선 코드**:
  ```java
  // Before: addChild 내부에서 순환 DFS + contains 선형 탐색 수행
  if (child == this || containsNode(child, this)) {
      throw new IllegalArgumentException("Adding child would create a circular tree: " + child.getId());
  }
  if (!this.children.contains(child)) { this.children.add(child); }

  // After: 순환 검증은 TreeUtil.validateNoCycles 로 일원화(이미 구현됨), addChild는 순수 연결만 담당
  public void addChild(CmPathNode child) {
      if (child == null || child == this) return;
      if (Objects.equals(this.id, child.getId())) return;
      if (!this.children.contains(child)) {
          this.children.add(child);
      }
  }
  ```
- **기대 효과**: 트리 조립 비용 O(N²) → O(N·평균자식수).
- **측정 가능 지표**: 노드 10,000개 트리 조립 시 서브트리 DFS 1만 회 → 0회(1회 검증으로 대체).

### [PF-0009] PF-0009: `SearchUtil.isWhere`의 IN/NOT_IN이 `List.contains` O(n) + 행마다 리스트 재생성
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchUtil.java:74-92`, `:34-52`
- **현재 문제**: `IN`/`NOT_IN` 비교에서 `toStringList(keyword)`로 매번 새 `List<String>`을 만들고 `strList.contains(valueStr)`로 O(n) 선형 탐색을 한다. 인메모리 필터링에서 이 메서드가 **행마다** 호출되면 `O(행수 × 키워드수)`가 된다. (신규)
- **개선 코드**:
  ```java
  // 오버로드: 키워드 집합을 1회 변환해 재사용
  public static boolean isWhere(Object value, Set<String> keywordSet, OpType opType) {
      if (value == null) return OpType.NULL == opType;
      if (opType == OpType.NOT_NULL) return true;
      if (opType == OpType.IN)     return keywordSet.contains(String.valueOf(value));
      if (opType == OpType.NOT_IN) return !keywordSet.contains(String.valueOf(value));
      // ... 기존 비교 로직
      return false;
  }

  // 호출 측(필터 루프 진입 전 1회)
  Set<String> keywordSet = new HashSet<>(toStringList(keyword));
  // 행 루프 안에서 isWhere(value, keywordSet, OpType.IN) 사용
  ```
- **기대 효과**: 행마다 발생하던 리스트 생성/선형 탐색 제거.
- **측정 가능 지표**: 행 10만 × IN 키워드 1,000개 시 1억 회 비교 → 10만 회 해시 조회.

### [PF-0010] PF-0010: `getParameterMap()`이 매 호출 전체 파라미터 복사 + 배열 clone
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/CmHttpServletRequestWrapper.java:168-172`, `:109-123`
- **현재 문제**: `getParameterMap()`이 호출될 때마다 `copyParameterMap(params)`로 새 `HashMap`을 만들고 모든 값 배열을 `clone()`한다. 필터/프레임워크가 반복 호출하면 파라미터 수 × 호출 수만큼 배열 복사가 발생한다. (이전 M-4 잔존)
- **개선 코드**:
  ```java
  private Map<String, String[]> immutableParams;

  @Override
  public Map<String, String[]> getParameterMap() {
      Map<String, String[]> cached = immutableParams;
      if (cached == null) {
          cached = Collections.unmodifiableMap(copyParameterMap(params));
          immutableParams = cached;
      }
      return cached;
  }

  private void invalidateParamSnapshot() {
      this.immutableParams = null;
  }
  // setParameter(...) / removeParameter(...) 끝에서 invalidateParamSnapshot() 호출
  ```
- **기대 효과**: 요청당 1회 복사 후 재사용, 반복 호출 비용 제거.
- **측정 가능 지표**: 파라미터 20개 × 호출 10회 시 배열 복사 200회 → 20회.

### [PF-0011] PF-0011: `AbstractBaseCryptoService`가 JCE 객체(`Cipher`/`MessageDigest`/`KeyFactory`)를 매 연산 생성
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/AbstractBaseCryptoService.java:172-193`, `:231-247`, `:253-267`, `AbstractCryptoService.java:333-339`
- **현재 문제**: `getCipher`/`getMessageDigest`/`getKeyFactory`가 모두 `createCryptoObj`로 매번 `Cipher.getInstance`/`MessageDigest.getInstance`/`KeyFactory.getInstance`(프로바이더 조회 포함)를 호출한다. `createCryptoObj`는 캐시를 두지 않는다. 암호화/해시 연산마다 프로바이더 조회 비용이 누적된다. (이전 L-2의 확장형, 잔존)
- **개선 코드**:
  ```java
  // Before
  protected <T> T createCryptoObj(CryptoFactory<T> factory, String algorithm, String provider) {
      try {
          return factory.create(algorithm, provider);
      } catch (GeneralSecurityException e) {
          throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
      }
  }

  // After: 알고리즘별 ThreadLocal 캐시 예시 (MessageDigest)
  private static final ThreadLocal<Map<String, MessageDigest>> MD_CACHE =
      ThreadLocal.withInitial(HashMap::new);

  protected MessageDigest getMessageDigest(CryptoEnum.HashType hashType, String provider) {
      String algorithm = getHashAlgorithm(hashType);
      return MD_CACHE.get().computeIfAbsent(algorithm, alg -> {
          try {
              return (provider != null) ? MessageDigest.getInstance(alg, provider) : MessageDigest.getInstance(alg);
          } catch (GeneralSecurityException e) {
              throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
          }
      });
  }
  ```
  (`Cipher`/`Signature`는 상태를 가지므로 캐시 시 `init` 재호출/리셋 주의. `MessageDigest`·`KeyFactory`부터 적용 권장)
- **기대 효과**: 반복 암호 연산 시 프로바이더 조회/객체 생성 비용 제거.
- **측정 가능 지표**: 해시 10만 회 기준 `MessageDigest.getInstance` 10만 회 → 스레드당 알고리즘 1회.

### [PF-0012] PF-0012: `MaskingUtil.onlyDigits`가 `replaceAll` 정규식 재컴파일 (DataNormUtil과 불일치)
- **심각도**: 🟡 Medium
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/MaskingUtil.java:188-190`
- **현재 문제**: `value.replaceAll("[^0-9]", "")`가 호출마다 정규식을 컴파일한다. 동일한 정규화 책임을 가진 `DataNormUtil`은 `NON_DIGIT` 상수(`Pattern.compile`)를 사용하도록 이미 개선되어 두 파일의 정책이 불일치한다. 마스킹/정규화는 저장·로그 경로에서 자주 호출된다. (이전 M-3 부분 잔존)
- **개선 코드**:
  ```java
  // Before
  private static String onlyDigits(String value) {
      return value == null ? null : value.replaceAll("[^0-9]", "");
  }

  // After
  private static final java.util.regex.Pattern NON_DIGIT = java.util.regex.Pattern.compile("[^0-9]");
  private static String onlyDigits(String value) {
      return value == null ? null : NON_DIGIT.matcher(value).replaceAll("");
  }
  ```
- **기대 효과**: 전화번호 정규화 반복 호출 시 정규식 컴파일 제거.
- **측정 가능 지표**: 정규화 1만 회 기준 `Pattern.compile` 1만 회 → 1회.

---

## 4. Low

### [PF-0013] PF-0013: 해시 유틸이 호출마다 `MessageDigest.getInstance("SHA-256")` 생성
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/ShaUtil.java:9-20`, `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/StaticCryptoService.java:259-262`, `:547`
- **현재 문제**: 호출마다 `MessageDigest.getInstance`를 수행해 프로바이더 조회 비용이 반복된다. 대량 해시 시 누적된다. (이전 L-2 잔존)
- **개선 코드**:
  ```java
  private static final ThreadLocal<MessageDigest> SHA256 = ThreadLocal.withInitial(() -> {
      try {
          return MessageDigest.getInstance("SHA-256");
      } catch (NoSuchAlgorithmException e) {
          throw new IllegalStateException(e);
      }
  });
  ```
- **기대 효과**: 반복 해시 시 프로바이더 조회 비용 제거.
- **측정 가능 지표**: 해시 1만 회 기준 `getInstance` 1만 회 → 스레드당 1회.

### [PF-0014] PF-0014: `DefaultMapDataAdapter.get()`이 매 조회마다 Map 복사
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java:76-79` (참고 `:127-129`)
- **현재 문제**: `get(oid)`가 매번 `copy()`로 `new HashMap<>(data)`를 수행한다. `listAll()`은 `unmodifiableMap` 뷰로 개선되었으나 `get()`은 그대로다. 읽기 위주 경로에서 불필요한 복사가 누적된다. (이전 M-7 부분 잔존)
- **개선 코드**:
  ```java
  // Before
  public Map<String, Object> get(String oid) {
      return oid == null ? null : copy(dataById.get(oid));
  }

  // After: 읽기 경로는 불변 뷰 반환 (변경이 필요하면 호출자가 복사)
  public Map<String, Object> get(String oid) {
      Map<String, Object> data = (oid == null) ? null : dataById.get(oid);
      return data == null ? null : Collections.unmodifiableMap(data);
  }
  ```
- **기대 효과**: 인메모리 조회 시 방어적 복사 제거.
- **측정 가능 지표**: 조회 1만 회 기준 Map 복사 1만 회 → 0회.

### [PF-0015] PF-0015: `LocalDistCmCache.removeByPrefix`가 키마다 분산 캐시 왕복
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/LocalDistCmCache.java:180-191`, `CmCache.java:73`
- **현재 문제**: `removeByPrefix`가 로컬 키를 `HashSet`으로 복사한 뒤 접두어 매칭 키마다 `this::remove`를 호출한다. 각 `remove`는 분산 캐시 왕복을 유발하므로 매칭 키 수만큼 네트워크 왕복이 발생한다. `keys()`도 매 호출 로컬+분산 키를 새 `HashSet`으로 병합한다. (이전 L-5 잔존)
- **개선 코드**:
  ```java
  // 분산 캐시가 배치/prefix 삭제를 지원하면 위임
  @Override
  public void removeByPrefix(String prefix) {
      if (prefix == null || prefix.isEmpty()) return;
      localCache.removeByPrefix(prefix);
      distributedCache.removeByPrefix(prefix); // 서버측 prefix 삭제 (미지원 시 배치 delete)
  }
  ```
- **기대 효과**: 대량 키 삭제 시 캐시 왕복/컬렉션 복사 감소.
- **측정 가능 지표**: 접두어 매칭 1,000키 삭제 시 분산 왕복 1,000회 → 1회(배치).

### [PF-0016] PF-0016: 소규모 맵에 `parallelStream` + `toConcurrentMap` 사용
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-web/src/main/java/com/nowone/web/cm/service/abst/AbstractWebScriptCrypto.java:297-309`
- **현재 문제**: 복호화 대상 맵이 소규모여도 `parallelStream().collect(Collectors.toConcurrentMap(...))`를 사용한다. 병렬화 이득 없이 ForkJoin 스케줄링과 `ConcurrentHashMap` 오버헤드만 발생한다. (이전 L-6 잔존)
- **개선 코드**:
  ```java
  // Before
  return encMap.entrySet().parallelStream()
          .filter(e -> StringCheck.isNotEmpty(e.getValue()))
          .collect(Collectors.toConcurrentMap(Map.Entry::getKey, e -> decrypt(e.getValue(), keyBundle)));

  // After
  return encMap.entrySet().stream()
          .filter(e -> StringCheck.isNotEmpty(e.getValue()))
          .collect(Collectors.toMap(Map.Entry::getKey, e -> decrypt(e.getValue(), keyBundle)));
  ```
- **기대 효과**: 소규모 맵 처리 시 스레드 스케줄링/ConcurrentMap 오버헤드 제거.
- **측정 가능 지표**: 항목 5개 맵 기준 병렬 태스크 생성 0회.

### [PF-0017] PF-0017: OIDC `getSnsUserInfo`의 `getJWTClaimsSet()` 중복 호출 + `Scope.parse` 매 호출
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java:276-298` (280·295행), `:301-314` (312행)
- **현재 문제**: `getSnsUserInfo`가 280행에서 `idToken.getJWTClaimsSet()`을 호출하고 295행에서 다시 호출한 뒤 `toJSONObject()`를 수행한다(파싱 중복). 또한 `snsUserInfo`가 매 호출 `Scope.parse(getScope())`을 수행하는데, 캐시된 `getOidcScope()`가 존재한다. (이전 L-6 잔존)
- **개선 코드**:
  ```java
  // Before
  JWTClaimsSet claimsSet = idToken.getJWTClaimsSet();
  // ...
  idToken.getJWTClaimsSet().toJSONObject());

  // After
  JWTClaimsSet claimsSet = idToken.getJWTClaimsSet();
  // ...
  claimsSet.toJSONObject());

  // Scope 재사용
  Scope scope = getOidcScope(); // 기존 캐시 메서드 사용
  ```
- **기대 효과**: SNS 콜백마다 중복 파싱/파싱 객체 생성 제거.
- **측정 가능 지표**: 콜백 1회당 `getJWTClaimsSet()` 2회 → 1회, `Scope.parse` 1회 → 0회.

### [PF-0018] PF-0018: `CmCookieService.getCookieMap`이 `List.contains`로 쿠키 이름 필터링
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/service/impl/CmCookieService.java:139-159`, `:600`
- **현재 문제**: 쿠키 배열을 순회하며 `cookieNames`(List)에 대해 `contains`를 호출한다. 쿠키 수 × 허용 이름 수만큼 선형 탐색이 발생한다. (신규)
- **개선 코드**:
  ```java
  // Before
  if (cookieNames != null && !cookieNames.contains(name)) {
      continue;
  }

  // After: 진입 시 1회 Set 변환
  Set<String> nameSet = (cookieNames == null) ? null : new HashSet<>(cookieNames);
  // ...
  if (nameSet != null && !nameSet.contains(name)) {
      continue;
  }
  ```
- **기대 효과**: 쿠키 필터링 시 선형 탐색 제거.
- **측정 가능 지표**: 쿠키 50 × 허용 이름 20 기준 비교 1,000회 → 50회 해시 조회.

### [PF-0019] PF-0019: `SearchUtil.compareNumbers`/`parseNumber`가 비교마다 `new BigDecimal` 생성
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchUtil.java:159-183`
- **현재 문제**: 숫자 비교마다 `new BigDecimal(left.toString())`/`new BigDecimal(value.toString())`로 문자열 왕복 + 객체를 생성한다. 인메모리 필터링에서 호출 빈도가 높다. (신규)
- **개선 코드**:
  ```java
  // 키워드는 1회만 변환해 재사용, 값 비교는 원시 타입이면 double/long 직접 비교
  private static int compareNumbers(Number left, Number right) {
      if (left instanceof Double || left instanceof Float
              || right instanceof Double || right instanceof Float) {
          return Double.compare(left.doubleValue(), right.doubleValue());
      }
      if (left instanceof Long || left instanceof Integer || left instanceof Short || left instanceof Byte) {
          return Long.compare(left.longValue(), right.longValue());
      }
      BigDecimal l = (left instanceof BigDecimal ld) ? ld : new BigDecimal(left.toString());
      BigDecimal r = (right instanceof BigDecimal rd) ? rd : new BigDecimal(right.toString());
      return l.compareTo(r);
  }
  ```
- **기대 효과**: 일반 숫자 비교 시 `BigDecimal`/문자열 왕복 제거.
- **측정 가능 지표**: 숫자 비교 10만 회 기준 `BigDecimal` 생성 20만 회 → 0회(원시 타입 경로).

### [PF-0020] PF-0020: `AbstractHttpParam.bind`가 요청마다 리플렉션 생성자 조회 + `synchronized(this)`
- **심각도**: 🔵 Low
- **대상**: `now-cm/now-cm-http-service/src/main/java/com/nowone/web/cm/http/action/abst/AbstractHttpParam.java:166-193`, `:77-100`
- **현재 문제**: `bind()`가 요청마다 `clazz.getDeclaredConstructor().newInstance()`로 생성자를 재조회한다(리플렉션). 또한 `getParamMap()`의 이중 검사 락이 `synchronized(this)`로 노출되어 있고, `paramMapCache`는 비휘발성 필드라 빠른 경로에서 안전한 공개가 보장되지 않는다. (신규)
- **개선 코드**:
  ```java
  // 생성자 캐시
  private static final Map<Class<?>, Constructor<?>> CTOR_CACHE = new ConcurrentHashMap<>();

  protected <T> T bind(Class<T> clazz, boolean isValidate) {
      Constructor<?> ctor = CTOR_CACHE.computeIfAbsent(clazz, c -> {
          try { return c.getDeclaredConstructor(); }
          catch (NoSuchMethodException e) { throw new CmException(e); }
      });
      @SuppressWarnings("unchecked")
      T target = (T) ctor.newInstance();
      // ...
  }

  // paramMapCache 를 volatile 로 선언하고 전용 락 객체 사용
  private volatile Map<String, String> paramMapCache;
  private final Object paramLock = new Object();
  ```
- **기대 효과**: 요청마다 반복되는 생성자 조회 제거, 파라미터 맵 캐시 가시성 보장.
- **측정 가능 지표**: 요청 1만 회 기준 `getDeclaredConstructor` 1만 회 → 클래스당 1회.

---

## 5. 이전 분석 대비 변경점 요약

- **해결(N)**: 5건 완전 해결
  - M-1 정규식 검증 캐시, M-8 캐시 Write-Behind 스레드 홉 제거, L-1 `digestMsg(InputStream)` close, L-4 `JpaCriteriaSupport` split 상수화, (별도) M-9 Aspect 리플렉션 캐시
- **부분 해결(K)**: 4건
  - H-1(`AbstractJPAAdapter` 배치 O / 서비스 계층 잔존 → PF-0004), M-2(`toStr` O / 파싱 잔존 → PF-0005), M-3(`DataNormUtil` O / `MaskingUtil` 잔존 → PF-0012), M-7(`listAll` O / `get` 잔존 → PF-0014)
- **잔존(R)**: H-2(PF-0002), H-3(PF-0001), M-4(PF-0010), M-5(PF-0006), M-6(PF-0007), L-2(PF-0011·PF-0013), L-3, L-5(PF-0015), L-6(PF-0016·PF-0017)
- **신규(NEW)**: 9건
  - PF-0003 `InterActionRegistry` 등록 누락(기능 결함), PF-0008 `CmPathNode` O(N²) 트리 조립, PF-0009 `SearchUtil` IN/NOT_IN 선형 탐색, PF-0018 `CmCookieService` List.contains, PF-0019 `SearchUtil` BigDecimal 반복 생성, PF-0020 `AbstractHttpParam` 리플렉션/동시성, PF-0011 JCE 객체 캐시 부재(L-2 확장), PF-0007 불변 컬렉션 버그 부기, PF-0004 서비스 계층 배치 미사용 재분류

## 6. 발견하지 못한 카테고리 (명시)

다음 카테고리는 이번 정적 분석에서 **신규/유의미한 사례를 확정하지 못했다**:

- **I/O 비효율 (Stream 미종료)**: 이전 L-1이 해결되었고, 신규 미종료 사례는 확인되지 않음(`DefaultInitKeyService`는 수동 close지만 종료는 수행).
- **메모리 릭 (ThreadLocal 미정리 / Listener 미해제 / 캐시 무한 증가)**: `ThreadLocal` 신규 사용 사례가 없고, 캐시는 TTL/사이즈 정책을 delegate에 위임하고 있어 확정 결함은 미발견.
- **Lazy evaluation 미사용 (eager computation)**: `ScopedValue`/`CompletableFuture` 기반 구조가 이미 적용되어 신규 확정 사례 없음.
- **toString/equals/hashCode 비효율**: 확정 사례 미발견.
- **Reflection 남용**: `bind`/`call`의 리플렉션은 요청 1회성으로 판단되어 PF-0020(Low)에만 반영.
- **JPA dirty checking 부주의 / OpenSessionInView**: 정적 소스만으로 확정하기 어려워 finding에서 제외.

## 7. 우선 조치 권고

1. **PF-0003** `InterActionRegistry` — 기능 결함, 최우선 즉시 수정
2. **PF-0001 / PF-0002** — 데이터 계층 공통 결함(모든 도메인 서비스 전파)
3. **PF-0004** — 서비스 계층 배치 위임(대량 등록 경로)
4. **PF-0005 / PF-0006 / PF-0007 / PF-0011** — 핫패스(날짜 파싱·SNS 로그인·JWT/JWK·암호 연산) 캐시 적용
5. **PF-0008 / PF-0009** — 인메모리 트리/검색의 O(N²) 해소
