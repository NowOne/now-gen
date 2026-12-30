# now-cm 예외 처리 & Null 안전성 분석 (재분석)

> **대상:** `D:\now_works\now-msa\now-cm` 프로덕션 소스
> **산출 언어:** 한국어
> **기준 HEAD:** `b50276cdb` (working tree clean)

---

## 0. 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-11 |
| 분석 대상 파일 수 | 372개 (`git ls-files '*.java'` 기준, 제외 경로 반영) |
| 총 finding 수 | **20건** |
| High | **7건** |
| Medium | **8건** |
| Low | **5건** |

### 분석 범위 및 제외 경로
- 포함: `now-cm/` 하위 33개 모듈의 운영(main) 소스
- 제외: `now-cm/now-cm-gen/`, `**/build/`, `**/target/`, `**/src/test/`, `**/.gradle/`
- 제외: `now-cm-gen` 하위 `project_template/`, `source/` 생성 템플릿
- 레퍼런스: 이전 보고서(`04-exception-handling.md`, 22건), `00-summary.md`(76건)는 **참고만** 하고 전면 재검증

### 검색 스냅샷 (프로덕션)
- `catch (Exception|Throwable|RuntimeException)` 프로덕션 약 60건
- `printStackTrace()` 프로덕션 **1건** (`AbstractFileUploadController:80`)
- 빈 `catch {}` 프로덕션 **3건** (`AbstractClientApiManager:268`, `DefaultInitKeyService:66`, `PkiCryptoParam:223`)
- `throw new RuntimeException(...)` 직접 사용 **2건** (`AbstractRestClient:105,128`)
- `catch (Throwable)` **1건** (`GqlSchemaMappingAspect:79`)
- `@Nullable`/`@NonNull` **0건** (전면 부재)
- 커스텀 예외 하위 타입: `CmGraphQLException`(GraphQL 전용) **1개**, 그 외 도메인 하위 타입 0개
- 신규 인프라: `AbstractExceptionHandler`, `AbstractGlobalExceptionHandler`, `AbstractGlobalRestExceptionHandler`, `AbstractDataFetcherExceptionResolver` (리팩토링으로 추가됨)

---

## 1. 요약

| 구분 | 건수 | 대표 위치 |
|---|---|---|
| 프로덕션 `printStackTrace()` | 1 | `AbstractFileUploadController:80` |
| 빈 `catch {}` (무음) | 3 | `AbstractClientApiManager:268`, `DefaultInitKeyService:66`, `PkiCryptoParam:223` |
| `RuntimeException` 직접 throw | 2 | `AbstractRestClient:105,128` |
| `catch (Throwable)` | 1 | `GqlSchemaMappingAspect:79` |
| null 미검증 NPE 위험 | 4+ | `ClientHttpApi:261`, `AbstractClientApiManager:350/409`, `MsOIDCSnsAuthService:102/129`, `AbstractRepositoryRestController:45` |
| 예외 메시지 사용자 노출 | 1 | `AbstractGlobalRestExceptionHandler:32` |
| `e.getMessage()`만 로깅 (스택 유실) | 2 | `AbstractHttpParamService:103,138` |
| null 반환 공개 API | 3 | `CmmDTO:88/128/175`, `AbstractErrorHttpService:21/27/50` |
| `@Nullable`/`@NonNull` 사용 | 0 | — (전면 부재) |
| 커스텀 예외 하위 타입 (도메인) | 0 | `CmException` + `CmGraphQLException` 단일 |

---

## 2. High

### [EX-0001] 파일 삭제 실패를 `printStackTrace()`로 삼키는 프로덕션 코드
- **심각도**: 🔴 High
- **대상**: `now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java:78-81`
- **현재 문제**:
  ```java
  } catch (IOException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
  }
  ```
  파일 물리 삭제 실패가 표준출력으로만 남고 SLF4J 로거에 전혀 기록되지 않아 로그 수집기·APM에 남지 않는다. 삭제 실패가 무음으로 무시되어 DB 메타데이터와 파일시스템 불일치(고아 파일)를 감지할 수 없다. `// TODO Auto-generated catch block`까지 잔존한다.
- **개선 코드**:
  ```java
  // Before
  try {
      Path targetPath = resolveExistingFile(uploadPath, storedFilename);
      Files.deleteIfExists(targetPath);
  } catch (IOException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
  }

  // After (logger 필드 추가)
  private static final Logger logger = LoggerFactory.getLogger(AbstractFileUploadController.class);

  try {
      Path targetPath = resolveExistingFile(uploadPath, storedFilename);
      Files.deleteIfExists(targetPath);
  } catch (IOException e) {
      logger.warn("첨부파일 물리 삭제 실패. itemOid={}, storedFilename={}", itemOid, storedFilename, e);
      throw new CmException(CmErrorCode.HTTP_CONNECT, e);
  }
  ```
- **기대 효과**: 삭제 실패가 구조화 로그/APM에 기록되어 고아 파일·권한 문제를 추적할 수 있다.
- **안전성 영향**: 데이터 손상(DB-파일시스템 불일치), 운영 관측성 결여

---

### [EX-0002] 암호화 키 폐기 실패를 완전 무음 처리 (보안 민감)
- **심각도**: 🔴 High
- **대상**: `now-cm-crypto/src/main/java/com/nowone/cm/crypto/param/PkiCryptoParam.java:215-226`
- **현재 문제**:
  ```java
  public void clear() {
      try {
          super.clear();
          ClrUtil.clear(bytePrivateKey);
          ClrUtil.clear(bytePublicKey);
          ClrUtil.clear(privateKey);
          ClrUtil.clear(publicKey);
      } catch (Exception e) {
          // 삭제 에러 무시
      }
  }
  ```
  `ClrUtil.clear(Key)`는 `Destroyable`이 아닌 키(예: JDK `KeyFactory`가 반환하는 `RSAPublicKeyImpl`)에 대해 `UnsupportedOperationException`을 던진다(ClrUtil.java:186-187). 따라서 일반 키 객체에서는 `clear(privateKey)`/`clear(publicKey)`가 실패하는데, 이를 광범위 `catch (Exception)`이 로그 없이 삼킨다. **키 소거 실패가 메모리 잔존으로 이어지는데 아무 흔적도 남지 않는다.**
- **개선 코드**:
  ```java
  // Before
  } catch (Exception e) {
      // 삭제 에러 무시
  }

  // After (logger 필드 사용, 보안 이벤트로 기록)
  } catch (RuntimeException e) {
      logger.warn("PkiCryptoParam 키 소거 실패(메모리 잔존 가능)", e);
      throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
  }
  ```
  (정책상 clear는 best-effort라면 `warn`만 남기고 swallow하되 최소한 로그는 필수)
- **기대 효과**: 키 소거 실패를 보안 이벤트로 탐지·대응할 수 있다.
- **안전성 영향**: 민감정보(개인키) 메모리 잔존

---

### [EX-0003] 응답 null 시 `RuntimeException`을 직접 던지는 REST 클라이언트
- **심각도**: 🔴 High
- **대상**: `now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractRestClient.java:105,128`
- **현재 문제**:
  ```java
  throw (response != null) ? response.toException() : new RuntimeException("API Response is null");
  ```
  동일 클래스에 `processError(Throwable)`가 있고 `CmException` 체계를 이미 사용하는데도 표준 `RuntimeException`을 사용해 errorId/msgId/statusCode가 유실된다. 상위 `AbstractRestController.processError`가 다시 `REST_ERROR`로 뭉뚱그려 실제 원인("응답 null")을 잃는다.
- **개선 코드**:
  ```java
  // Before
  throw (response != null) ? response.toException() : new RuntimeException("API Response is null");

  // After
  if (response == null) {
      throw new CmException(CmErrorCode.RSOCKET_ERROR, "API Response is null");
  }
  if (!response.isSuccess()) {
      throw response.toException();
  }
  return response.getData();
  ```
- **기대 효과**: 모든 REST 실패가 `CmException`으로 정규화되어 상위 핸들러·i18n 경로가 일관 동작한다.
- **안전성 영향**: 오류 분류 불가, 다국어 메시지 매핑 실패

---

### [EX-0004] `ClientHttpApi` — config/publicKey null 미검증 (NPE 및 무음 무시)
- **심각도**: 🔴 High
- **대상**: `now-cm-client/src/main/java/com/nowone/cm/client/ClientHttpApi.java:254-263, 313-317`
- **현재 문제**:
  ```java
  ApiConfig config = configMap.get(param.getConfigName());
  if (config == null) {
      config = configMap.get(DEFAULT_CONFIG);   // 이것도 null일 수 있음
  }
  String serverUrl = config.getServerUrl();      // NPE

  // ...
  PublicKey publicKey = config.getPublicKey();
  if (publicKey == null) {}                      // 빈 블록: null 공개키를 그대로 사용
  msgEncrypt = genMsgEncrypt(paramMap, dataKey, publicKey);
  ```
  설정이 두 번 모두 null이면 `config.getServerUrl()`에서 NPE. 또한 공개키가 null인 경우 **빈 if 블록으로 무시**하여 null 공개키로 암호화를 시도한다(런타임 오류 또는 잘못된 암호문).
- **개선 코드**:
  ```java
  // After
  ApiConfig config = configMap.get(param.getConfigName());
  if (config == null) {
      config = configMap.get(DEFAULT_CONFIG);
  }
  if (config == null) {
      throw new CmException(CmErrorCode.CONFIG_NOT_FOUND,
              "API config not found: " + param.getConfigName());
  }

  // ...
  PublicKey publicKey = config.getPublicKey();
  if (publicKey == null) {
      throw new CmException(CmErrorCode.SERVER_KEY_NOT_FOUND, "공개키가 설정되지 않았습니다");
  }
  ```
  (주: `CmErrorCode.CONFIG_NOT_FOUND`가 없으면 `SERVER_KEY_NOT_FOUND`/`CLIENT_API_NOT_INIT` 등 기존 코드로 대체)
- **기대 효과**: 설정 누락이 NPE 대신 명시적 도메인 예외로 드러난다.
- **안전성 영향**: NullPointerException, 암호화 실패

---

### [EX-0005] `AbstractClientApiManager` — config null 및 빈 키 목록 인덱스 접근
- **심각도**: 🔴 High
- **대상**: `now-cm-client/src/main/java/com/nowone/cm/client/AbstractClientApiManager.java:342-356, 406-416`
- **현재 문제**:
  - `signKeyFromServer(...)` 344-350행: `result.getContent()`, `jwtKey.getKeyList().get(0)` — 서버 응답이 null이거나 키 목록이 비면 NPE / `IndexOutOfBoundsException`.
  - `call(RequestParam)` 408-409행: `configMap.get(...)` 결과 null 시 `config.getPublicKey()`에서 즉시 NPE.
- **개선 코드**:
  ```java
  // signKeyFromServer()
  Result result = clientHttpApi.call(param);
  if (result == null || result.getContent() == null) {
      throw new CmException(CmErrorCode.RSOCKET_ERROR, "빈 sign key 응답");
  }
  JwtKey jwtKey = JwtKey.builder().token(result.getContent()).build();
  if (jwtKey.getKeyList() == null || jwtKey.getKeyList().isEmpty()) {
      throw new CmException(CmErrorCode.SERVER_SIGN_KEY_NOT_FOUND, "서버 sign key 목록이 비었습니다");
  }
  PublicKey signKey = jwtKey.getKeyList().get(0);

  // call()
  ApiConfig config = configMap.get(param.getConfigName());
  if (config == null) {
      throw new CmException(CmErrorCode.CONFIG_NOT_FOUND, "config: " + param.getConfigName());
  }
  ```
- **기대 효과**: 외부 응답 이상을 명시적 예외로 변환해 장애 원인을 즉시 특정한다.
- **안전성 영향**: NullPointerException / IndexOutOfBoundsException

---

### [EX-0006] SNS OIDC 메타데이터/설정 null 미검증 (NPE)
- **심각도**: 🔴 High
- **대상**:
  - `now-cm-sns/src/main/java/com/nowone/com/sns/service/impl/MsOIDCSnsAuthService.java:100-102, 129`
  - `now-cm-sns/src/main/java/com/nowone/com/sns/service/impl/AppleOIDCSnsAuthService.java:90`
- **현재 문제**:
  ```java
  JSONObject jsonObject = httpResponse.getBodyAsJSONObject();
  String msIssuer = (String) jsonObject.get("issuer");
  if (msIssuer.contains("{tenantid}")) { ... }     // issuer 부재 시 NPE
  // ...
  if (getMsClientSend().equals("post")) { ... }     // msClientSend null 시 NPE
  // Apple: getAppleClientSend().equals("post")
  ```
  `JSONObject.get`은 키 부재 시 null을 반환하므로 `.contains`에서 NPE. 또한 `getMsClientSend()`/`getAppleClientSend()`가 null이면 `.equals` 호출에서 NPE. (해당 catch는 `catch (Exception)`이므로 `CmException(SNS_FAILED)`로 뭉개져 실제 원인이 사라진다.)
- **개선 코드**:
  ```java
  // After
  String msIssuer = (String) jsonObject.get("issuer");
  if (msIssuer == null) {
      throw new CmException(CmErrorCode.SNS_FAILED, "issuer 메타데이터 누락");
  }
  if (msIssuer.contains("{tenantid}")) { ... }

  // 상수 좌변 비교로 NPE 제거
  if ("post".equals(getMsClientSend())) { ... }
  ```
- **기대 효과**: 설정/메타데이터 누락을 명시적 예외로 처리하고, 상수-좌변 비교로 NPE를 방지한다.
- **안전성 영향**: NullPointerException

---

### [EX-0007] REST 컨트롤러에서 `request.getData()` null 미검증 NPE
- **심각도**: 🔴 High
- **대상**: `now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/controller/AbstractRepositoryRestController.java:43-51`
- **현재 문제**:
  ```java
  protected CmmDTO.Response<Boolean> addAll(CmmDTO.Request<List<I>> request) {
      return executeResponse(() -> {
          List<D> dtoList = request.getData().stream()...   // getData() null → NPE
  ```
  payload 누락 시 NPE가 `executeResponse`의 `catch (Exception)`에 걸려 `REST_ERROR`로 뭉뚱그려지므로 실제 원인이 "요청 data 누락"임을 알 수 없다.
- **개선 코드**:
  ```java
  // After
  protected CmmDTO.Response<Boolean> addAll(CmmDTO.Request<List<I>> request) {
      return executeResponse(() -> {
          List<I> inputList = request.getData();
          if (inputList == null) {
              throw new CmException(CmErrorCode.REQUIRED_ERROR, "요청 data가 null입니다");
          }
          List<D> dtoList = inputList.stream().map(this::inputToDTO).collect(Collectors.toList());
          getCmRepository().addAll(dtoList);
          return Boolean.TRUE;
      });
  }
  ```
- **기대 효과**: 누락된 페이로드를 명확한 파라미터 오류로 응답한다.
- **안전성 영향**: NullPointerException

---

## 3. Medium

### [EX-0008] 스트림 close 실패를 완전 무음 처리 (빈 `catch`)
- **심각도**: 🟡 Medium
- **대상**: `now-cm-client/src/main/java/com/nowone/cm/client/AbstractClientApiManager.java:229-232, 266-269`
- **현재 문제**:
  ```java
  } catch (IOException e) {
      // TODO Auto-generated catch block
      // e.printStackTrace();
  }
  // ...
  } catch (Exception e) {
  }
  ```
  `loadFromFile`/`loadClientInfoFromFile`의 `finally`에서 `is.close()`의 `IOException`을 빈 블록으로 삼킨다. 파일 핸들 누수/오류가 전혀 관측되지 않는다.
- **개선 코드**:
  ```java
  // After
  } catch (IOException e) {
      logger.warn("InputStream close 실패", e);
  }
  ```
- **기대 효과**: 리소스 반환 실패가 로그로 남아 파일 핸들 누수를 추적할 수 있다.
- **안전성 영향**: 자원 누수(파일 핸들)

---

### [EX-0009] 키 파일 로딩 스트림 close 실패 무음
- **심각도**: 🟡 Medium
- **대상**: `now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/DefaultInitKeyService.java:62-69`
- **현재 문제**:
  ```java
  } finally {
      if (is != null) {
          try {
              is.close();
          } catch (Exception e) {
          }
      }
  }
  ```
  `finally`의 `is.close()` 예외를 빈 catch로 삼킨다. 초기화 키 파일 처리 중 리소스 오류가 관측되지 않는다.
- **개선 코드**:
  ```java
  // After
  } catch (IOException e) {
      logger.warn("키 파일 스트림 close 실패: {}", file, e);
  }
  ```
- **기대 효과**: 초기화 키 파일 처리 중 리소스 오류를 가시화한다.
- **안전성 영향**: 자원 누수(파일 핸들)

---

### [EX-0010] `AbstractBaseCryptoService` 해시 스트림 close 실패 무음
- **심각도**: 🟡 Medium
- **대상**: `now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/AbstractBaseCryptoService.java:536-544`
- **현재 문제**:
  ```java
  } finally {
      try {
          if (in != null) {
              in.close();
          }
      } catch (Exception e) {
          // do nothing
      }
  }
  ```
  스트림 close 예외를 주석과 함께 완전 무시한다.
- **개선 코드**:
  ```java
  // After
  } catch (IOException e) {
      LOGGER.warn("InputStream close 실패(해시 스트림)", e);
  }
  ```
- **기대 효과**: 파일/네트워크 스트림 반환 실패를 관측할 수 있다.
- **안전성 영향**: 자원 누수

---

### [EX-0011] IP 검증 유틸의 광범위 `catch (Exception)` → 무조건 `false`
- **심각도**: 🟡 Medium
- **대상**: `now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/util/HttpUtil.java:339-343`
- **현재 문제**:
  ```java
  try {
      return InetAddress.getByName(ip).getHostAddress() != null;
  } catch (Exception e) {
      return false;
  }
  ```
  검증 실패는 의도일 수 있으나 `Exception`을 통째로 잡아 버그성 예외(예: 보안매니저 오류)까지 "유효하지 않은 IP"로 위장한다.
- **개선 코드**:
  ```java
  // After
  try {
      return InetAddress.getByName(ip).getHostAddress() != null;
  } catch (UnknownHostException e) {
      return false;   // 정상적인 "해석 불가"
  } catch (RuntimeException e) {
      logger.warn("Unexpected error validating ip: {}", ip, e);
      return false;
  }
  ```
- **기대 효과**: 정상 검증 실패와 비정상 오류를 구분해 원인 분석이 쉬워진다.
- **안전성 영향**: 오류 은닉(오탐지), 로그 오염

---

### [EX-0012] `ShaUtil.digest` — 도달 불가/중복된 광범위 catch
- **심각도**: 🟡 Medium
- **대상**: `now-cm-cmm/src/main/java/com/nowone/cm/util/ShaUtil.java:9-20`
- **현재 문제**:
  ```java
  } catch (NoSuchAlgorithmException e) {
      throw new CmException(e);
  } catch (Exception e) {
      throw new CmException(e);
  }
  ```
  `MessageDigest.getInstance` 외에 checked 예외가 없어 두 번째 catch는 RuntimeException까지 삼켜 원인 분류를 흐리고 예외 메시지/코드가 `COMMON_ERROR`로 뭉개진다.
- **개선 코드**:
  ```java
  // After
  } catch (NoSuchAlgorithmException e) {
      throw new CmException(CmErrorCode.CRYPTO_ERROR, "지원하지 않는 해시 알고리즘: " + algo, e);
  }
  // (필요 시 catch (RuntimeException e)는 재던지기만)
  ```
- **기대 효과**: 예외 의도가 명확해지고 알고리즘 오류 메시지가 구체화된다.
- **안전성 영향**: 오류 분류 손실

---

### [EX-0013] 캐시 파라미터 서비스 — `e.getMessage()`만 로깅 + 무음 `return null`
- **심각도**: 🟡 Medium
- **대상**: `now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/abst/AbstractHttpParamService.java:100-103, 135-138, 228-230`
- **현재 문제**:
  ```java
  logger.error(
          "DefaultHttpParamService.setParamMap webCmCacheService.set:{} error:{}",
          cacheGroupId,
          e.getMessage());          // stack trace 유실
  // ...
  } catch (Exception e) {
      return null;                  // getMap: 로깅 없이 삼킴
  }
  ```
  cause를 인자로 넘기지 않아 `getMessage()`가 null인 예외는 로그가 비고 스택트레이스가 전혀 남지 않는다. `getMap`의 역직렬화 실패는 로그조차 없이 null을 반환한다.
- **개선 코드**:
  ```java
  // After
  logger.error("... set 실패. cacheGroupId={}", cacheGroupId, e);   // throwable을 마지막 인자로

  // getMap()
  } catch (RuntimeException e) {
      logger.error("캐시 Map 역직렬화 실패. cacheGroupId={}, name={}, value={}", cacheGroupId, name, value, e);
      return null;
  }
  ```
- **기대 효과**: 스택트레이스와 cause가 온전히 남아 동시성 PK 충돌/캐시 손상 원인을 분석할 수 있다.
- **안전성 영향**: 운영 관측성 결여

---

### [EX-0014] REST 전역 예외 핸들러가 내부 예외 메시지를 그대로 응답
- **심각도**: 🟡 Medium
- **대상**: `now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/exception/AbstractGlobalRestExceptionHandler.java:29-42`
- **현재 문제**:
  ```java
  protected CmmDTO.Response<String> getErrorDTO(HttpServletRequest request, Exception e) {
      String errorId = CmErrorCode.SERVER_ERROR.getErrorId();
      return new CmmDTO.Response<String>(false, errorId, e.getMessage());   // 내부 메시지 노출
  }
  ```
  모든 예외(SQL, 경로, 파서 등)의 `e.getMessage()`를 클라이언트에 그대로 반환한다. 내부 구현·경로·스키마 정보가 노출될 수 있고 다국어 메시지/i18n 경로를 우회한다.
- **개선 코드**:
  ```java
  // After
  protected CmmDTO.Response<String> getErrorDTO(HttpServletRequest request, Exception e) {
      CmException ce = e instanceof CmException cm ? cm
              : new CmException(CmErrorCode.SERVER_ERROR, e);

      String errorMsg = i18n(ce, request);          // i18n 적용
      return new CmmDTO.Response<String>(false, ce.getErrorId(), errorMsg);
  }
  ```
- **기대 효과**: 사용자에게는 정제된 다국어 메시지만, 로그에는 스택트레이스가 남는다.
- **안전성 영향**: 정보 노출(경로/스키마/내부 구현), i18n 우회

---

### [EX-0015] `catch (Throwable)` — `Error`까지 도메인 예외로 래핑
- **심각도**: 🟡 Medium
- **대상**: `now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java:75-82`
- **현재 문제**:
  ```java
  } catch (CmException e) {
      throw new CmGraphQLException(e);
  } catch (Throwable t) {
      throw new CmGraphQLException(new CmException(CmErrorCode.COMMON_ERROR, t));
  }
  ```
  `OutOfMemoryError`, `StackOverflowError`, `ThreadDeath` 같은 치명적 `Error`까지 잡아 정상 GraphQL 에러로 변환해 **프로세스 상태를 훼손**할 수 있다.
- **개선 코드**:
  ```java
  // After
  } catch (CmException e) {
      throw new CmGraphQLException(e);
  } catch (RuntimeException e) {   // Error는 전파
      throw new CmGraphQLException(new CmException(CmErrorCode.COMMON_ERROR, e));
  }
  ```
- **기대 효과**: 치명적 `Error`는 그대로 전파되어 애플리케이션 상태를 왜곡하지 않는다.
- **안전성 영향**: 프로세스 상태 훼손, 장애 은닉

---

## 4. Low

### [EX-0016] DTO 공개 getter가 부재를 `null`로 표현 (Optional 미사용)
- **심각도**: 🔵 Low
- **대상**: `now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmDTO.java:88-95, 127-133, 174-180`
- **현재 문제**:
  ```java
  public <T> T get(String name) {
      if (dataMap == null) {
          return null;
      }
      return (T) dataMap.get(name);
  }
  ```
  `Holder.get`, `Request.getParam`, `Response.getParam` 모두 부재를 null로 반환해 호출자의 NPE 위험을 높이고 "왜 null인지" 구분이 불가능하다.
- **개선 코드**:
  ```java
  // After (하위 호환을 위해 신규 Optional 계열 추가 권장)
  public <T> Optional<T> getOptional(String name) {
      return dataMap == null ? Optional.empty() : Optional.ofNullable((T) dataMap.get(name));
  }
  ```
- **기대 효과**: "없음"의 의미가 타입으로 드러나 NPE를 억제한다.
- **안전성 영향**: NullPointerException 위험

### [EX-0017] `StaticCryptoService.decryptLegacy` — 1차 복호화 실패 무음 fallback
- **심각도**: 🔵 Low
- **대상**: `now-cm-cmm/src/main/java/com/nowone/cm/secure/StaticCryptoService.java:510-511`
- **현재 문제**:
  ```java
  } catch (Exception e) {
      // 에러시 한단계 이전 키로 비교한다.
  }
  ```
  이전 키로 재시도하는 의도된 fallback이지만 어떤 예외도 남기지 않아 신규 키 실패가 정상인지 이상인지 구분 불가. 키 로테이션 모니터링이 불가능하다.
- **개선 코드**:
  ```java
  // After
  } catch (RuntimeException e) {
      logger.debug("현재 키 복호화 실패, 이전 키로 재시도", e);
  }
  ```
- **기대 효과**: fallback 발생 빈도를 관측해 키 로테이션 상태를 모니터링할 수 있다.
- **안전성 영향**: 관측성 결여

### [EX-0018] 에러 화면 서비스가 `null` 뷰를 반환 (TODO 스텁)
- **심각도**: 🔵 Low
- **대상**: `now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/abst/AbstractErrorHttpService.java:18-28, 47-51`
- **현재 문제**:
  ```java
  @Override
  public String errorRedirect(Model model, ...) {
      // TODO Auto-generated method stub
      return null;
  }
  ```
  `errorRedirect`, `userLock`, `accessDenied`가 미구현 stub으로 null을 반환한다. `@RequestMapping` String 메서드가 null을 반환하면 뷰 해석이 호출자/컨테이너 기본 동작에 의존해 500/무한 포워딩 위험이 있다.
- **개선 코드**:
  ```java
  // After
  @Override
  public String errorRedirect(Model model, HttpServletRequest request, HttpServletResponse response) {
      return "redirect:/error";
  }
  ```
- **기대 효과**: 에러 흐름이 명시적 뷰로 고정된다.
- **안전성 영향**: 뷰 미해석, 에러 페이지 루프 가능성

### [EX-0019] `CmException.Builder.cause`가 cause 메시지를 예외 메시지로 유입
- **심각도**: 🔵 Low
- **대상**: `now-cm-cmm/src/main/java/com/nowone/cm/exception/CmException.java:141-149`
- **현재 문제**:
  ```java
  public Builder cause(Throwable cause) {
      this.cause = cause;
      if (this.message == null && cause != null) {
          this.message = cause.getMessage();
      }
      return this;
  }
  ```
  `message`에 내부 cause 메시지가 그대로 복사되면 `Response`/핸들러 경로에서 그 값이 사용자 응답으로 흘러갈 수 있어 노출 위험이 있다(EX-0014와 결합 시 증폭).
- **개선 코드**:
  ```java
  // After
  public Builder cause(Throwable cause) {
      this.cause = cause;
      return this;   // message는 명시 설정 또는 i18n 코드로만 결정
  }
  ```
- **기대 효과**: 내부 메시지가 응답으로 유출될 경로가 줄어든다.
- **안전성 영향**: 정보 노출

### [EX-0020] 도메인 예외 계층 여전히 부족
- **심각도**: 🔵 Low
- **대상**: `now-cm-cmm/src/main/java/com/nowone/cm/exception/` — `CmException`, `CmErrorCode`, `ErrorCode`, `ValidatorErrorCode`; `now-cm-graphql/.../CmGraphQLException`만 하위 타입
- **현재 문제**:
  리팩토링으로 `CmGraphQLException`(GraphQL 전용)이 추가되었으나, HTTP/암호화/캐시/검증 실패를 코드로 구분할 수 있는 `CmException` 하위 타입은 여전히 없다. 그 결과 `AbstractRepositoryRestController`, `AbstractRestController` 등에서 `catch (Exception e)`로 뭉뚱그린다.
- **개선 코드**:
  ```java
  // cmm/exception 에 도메인별 하위 예외 추가
  public class CmCryptoException extends CmException { ... }   // crypto
  public class CmHttpException   extends CmException { ... }   // web/http
  public class CmCacheException  extends CmException { ... }   // cache
  public class CmValidationException extends CmException { ... } // validator

  // 사용처
  } catch (CmException e) {           // 도메인 예외는 코드 보존
      return new CmmDTO.Response<>(e);
  } catch (IllegalArgumentException e) {
      return processError(new CmException(CmErrorCode.REQUIRED_ERROR, e));
  } catch (RuntimeException e) {
      return processError(new CmException(CmErrorCode.REST_ERROR, e));
  }
  ```
- **기대 효과**: 계층적 catch가 가능해져 광범위 `catch (Exception)` 남용이 줄고 장애 분류가 명확해진다.
- **안전성 영향**: 오류 분류 손실, 운영 대응 지연

---

## 5. 양호 사례 (참고)

리팩토링으로 개선된 모범 패턴. 신규 코드의 기준으로 삼을 만하다.

- `now-cm-web-http-client/.../HttpUrlConnService.java:237-240` — `InterruptedException`을 잡아 `Thread.currentThread().interrupt()`로 인터럽트 플래그를 복원 후 `IOException`으로 전환. 모범.
- `now-cm-cache/.../LocalDistCmCache.java:281-284` — `awaitTermination` 중단 시 `shutdownNow()` 후 인터럽트 플래그 복원. 모범.
- `now-cm-cache` 전반(`DefaultCmCache`, `AbstractCmCacheManager`, `AbstractSingleFlightCache`) — `catch (RuntimeException e)`로 좁히고 throwable을 마지막 인자로 로깅, `Optional` 기반 계약. 매우 양호.
- `now-cm-graphql/.../AbstractDataFetcherExceptionResolver.java:157-168` — `CmGraphQLException` → `GraphQLError` → 일반 예외 래핑의 명확한 분기 정책.
- `now-cm-cmm/.../util/ClrUtil.java` — 키 폐기 실패를 `UnsupportedOperationException`/`CmException`으로 명시. (그러나 EX-0002의 광범위 catch가 이를 삼킨다.)
- `now-cm-webmvc-upload/.../FileContentInfo.java:177-212` — 실패 시 임시파일 정리 실패를 `addSuppressed`로 원 예외 보존.
- `now-cm-validator/.../impl/*` — 검증 실패를 일관되게 `CmException` + `ValidatorErrorCode`로 던짐.
- `now-cm-webmvc-upload/.../controller/abst/AbstractFileUploadController.java:130-146` — 업로드 실패 시 생성 산출물을 `addSuppressed`로 정리.

---

## 6. 발견하지 못한(특이사항 없는) 카테고리

- **Checked vs Unchecked 남용**: 의미 있는 사례 없음. checked 예외는 IO 경계에서 적절히 wrap됨.
- **`finally` 블록의 `return` 오버라이드**: 발견되지 않음.
- **`Optional` 오용(`Optional.get()` 무검증)**: `AbstractJPAGenericAdapter:61-62`는 `isPresent()` 후 `get()`으로 정상. 필드/파라미터 `Optional` 없음.
- **예외 + 트랜잭션(`rollbackFor` 누락)**: `@Transactional`은 다수 있으나 모두 RuntimeException 계열(`CmException`)만 전파하므로 기본 롤백 정책으로 충분. 결함으로 판정하지 않음.
- **`ExceptionHandler` 중복**: `AbstractGlobalExceptionHandler`(MVC)와 `AbstractGlobalRestExceptionHandler`(REST)는 대상 컨트롤러 유형이 달라 중복 아님.
- **i18n 키 오타**: 이전 `CmErrorCode.TYPE_MISMATCH("errro.type.mismatch")` 오타는 `error.type.mismatch`로 **수정됨**.

---

## 7. 이전 분석 대비 변경점 요약

| 구분 | 내용 |
|---|---|
| **해결 (9건)** | ① `CmErrorCode` i18n 키 오타 수정 ② `StaticCryptoService.clear()` 무효화 수정 ③ 전역 예외 핸들러 인프라 신설(`AbstractExceptionHandler`/`AbstractGlobalExceptionHandler`) ④ GraphQL 예외 Resolver 신설(`AbstractDataFetcherExceptionResolver`) ⑤ `CmException` Builder + 불변 `dataMap` + null-safe getter 도입 ⑥ `CmmDTO.Response` 빌더/`toException()` 정비 ⑦ 캐시 모듈의 무음 catch 제거 및 throwable 로깅 ⑧ `AbstractFileUploadController.uploadFile` 산출물 정리 `addSuppressed` 적용 ⑨ `ClrUtil`의 명시적 실패 계약 도입 |
| **잔존 (8건)** | ① `printStackTrace()`(EX-0001) ② `PkiCryptoParam.clear()` 무음(EX-0002) ③ `RuntimeException` 직접 throw(EX-0003) ④ `MsOIDC` issuer NPE(EX-0006) ⑤ `ShaUtil` 중복 catch(EX-0012) ⑥ `HttpUtil.isValidIp` 광범위 catch(EX-0011) ⑦ `getMessage()`만 로깅(EX-0013) ⑧ 도메인 예외 계층 부족(EX-0020) |
| **신규 (12건)** | `ClientHttpApi` config/publicKey null(EX-0004), `AbstractClientApiManager` config null/인덱스(EX-0005), `request.getData()` NPE(EX-0007), `AbstractBaseCryptoService` close 무음(EX-0010), REST 핸들러 내부 메시지 노출(EX-0014), `catch (Throwable)`(EX-0015), DTO null getter(EX-0016), `decryptLegacy` 무음 fallback(EX-0017), `AbstractErrorHttpService` null 뷰(EX-0018), `Builder.cause` 메시지 유입(EX-0019), `DefaultInitKeyService` close 무음(EX-0009), DTO `Response.data` null 계약 등 |

> 이전 보고서가 22건이었던 데 비해 이번 재분석은 **20건**이다. 이전 finding 중 상당수(도메인 예외 계층, DTO Optional, processError 세분화)는 여전히 유효하나, 리팩토링으로 **예외 인프라가 대폭 개선**되어 "인프라 부재" 성격의 High가 "개별 코드 결함" 성격으로 이동했다.

---

## 8. 우선 개선 권고 순서

1. **즉시 (High)** — `printStackTrace` 제거(EX-0001), `PkiCryptoParam.clear()` 보안 이벤트 로깅(EX-0002), `RuntimeException` → `CmException` 정규화(EX-0003), 외부 응답/설정 null 검증(EX-0004~0007)
2. **단기 (Medium)** — 빈 catch 3건에 최소 로깅(EX-0008~0010), `getMessage()` 로깅 → throwable 로깅(EX-0013), REST 핸들러 i18n 경로 복원(EX-0014), `catch (Throwable)` → `catch (RuntimeException)`(EX-0015), `ShaUtil`/`HttpUtil` catch 좁히기(EX-0011~0012)
3. **중기 (Low)** — DTO `Optional`/계약 명시(EX-0016), fallback 로깅(EX-0017), 에러 화면 stub 구현(EX-0018), `Builder.cause` 정책 정리(EX-0019), `CmException` 도메인 하위 계층 신설(EX-0020)
