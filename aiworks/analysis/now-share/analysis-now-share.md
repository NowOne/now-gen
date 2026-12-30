# now-share 코드 분석 보고서

> **대상 모듈**: `now-share` (모든 프로젝트 공통 공유 라이브러리)
> **분석 일자**: 2026-10-09
> **대상 환경**: Spring Boot 4.0 + JDK 25 LTS
> **분석 범위**: 14개 하위 모듈 / 143개 Java 파일
> **분석 기준**: 4가지 (코드 악취 / 성능 / Modern Java / 예외 처리)

---

## 1. 개요 (Executive Summary)

`now-share`는 모든 도메인(`now-am`, `now-cms`, `now-login`, `now-hr` 등)이 의존하는 **공통 공유 라이브러리**이다. 본 모듈은 **인터페이스/구현 모듈 분리(Hexagonal/Ports & Adapters)**, **영속성 이중화(JPA / RestClient)**, **도메인 변경 이력/롤백 정책**이라는 세 가지 핵심 책임을 가지며, 모든 도메인이 사용하는 만큼 **공개 계약 보존과 장애 전파 차단이 가장 중요한 품질 기준**이다.

분석 결과, 코드량·중복·스타일에 비해 **동작 안정성과 무효화 정책, 롤백 안전성, 공개 계약의 일관성** 측면에서 우선 조치가 필요한 항목들이 발견되었다. 단순 리팩토링(중복 제거·DTO 개편)보다 **현재 동작의 정합성 확인과 정책 표준화**가 먼저 선행되어야 한다.

### 핵심 발견 (Top 5)

| # | 발견 | 심각도 |
|---|------|--------|
| 1 | 광범위 `catch(Exception)` + 실패 정책 부재 (읽기 miss / 쓰기·삭제 무응답) | **High** |
| 2 | 실패와 부재를 구분 못하는 반환 계약 (`null` / `0` sentinel) | **High** |
| 3 | 캐시 키 오타 `"SHRE_CONFIG_MAP"` (무효화 불일치 가능성) | **High** |
| 4 | DTO 10종 중복 boilerplate (~2,800줄) — 유지보수 부채 | **Medium** |
| 5 | JPA Adapter 매핑 중복 + 부분 수정 의미 보존 위험 | **Medium** |

### 절대 손대면 안 되는 영역 (안전성 가드)

- **롤백 정책**: 초기 허용 대상은 `ShareConfig`, `ShareCode`만. 최신 버전만 롤백 가능, ROLLBACK 이력 재롤백 금지.
- **이력 무결성 (SHA-256)**: `AbstractShareEventHistoryService`의 해시 알고리즘·필드 순서·문자 인코딩·JSON 정규화 방식 변경 금지.
- **트랜잭션 원자성**: 대상 복원과 새 이력 기록의 원자성, 후속 처리(캐시 무효화·이벤트 발행)는 **커밋 후 실행** 경계 보존.
- **공개 계약**: DTO·Inter/SPI 시그니처, `n0/Optional.empty()` 의미, 캐시 키 인코딩·해시·서버 키 버전 의미의 무승인 변경 금지.

---

## 2. 분석 대상 및 기준

### 2.1 분석 대상 (14개 모듈)

| 모듈 | 책임 | 빌드 의존 |
|------|------|-----------|
| `now-share-cmm` | 공통 DTO·상수 | `now-cm-cmm`, `now-cm-event` |
| `now-share-inter` | 타 도메인용 inter-service 계약 | `now-cm-cmm`, `now-cm-event`, `now-share-cmm` |
| `now-share-inter-default` | inter-service 구현 | `now-cm-cache`, `now-share-service`, `now-share-inter` |
| `now-share-service` | 도메인 서비스 인터페이스 | `now-cm-service`, `now-share-cmm` |
| `now-share-service-default` | 도메인 서비스 구현 | `now-cm-cache`, `now-cm-crypto`, `now-inter:common`, `now-share-persistence`, `now-share-service` |
| `now-share-persistence` | Repository 인터페이스 | `now-cm-repository`, `now-share-cmm` |
| `now-share-persistence-jpa` | JPA 어댑터 + Entity | `now-cm-data-jpa`, `now-share-persistence` |
| `now-share-persistence-rest` | RestClient 기반 Repository 구현 | `now-cm-restclient-service`, `now-share-persistence` |
| `now-share-persistence-rest-controller` | REST 컨트롤러(원격 노출) | `now-cm-restclient-service`, `now-share-persistence` |
| `now-share-graphql-service` | GraphQL 서비스 인터페이스 | `now-cm-graphql-service`, `now-share-service` |
| `now-share-graphql-service-default` | GraphQL 서비스 구현 | `now-share-graphql-service` |
| `now-share-graphql-service-default-controller` | GraphQL `@Controller` 진입점 | `now-cm-graphql-controller`, `now-share-graphql-service` |
| `now-share-webmvc` | UI/웹 자원 (Java 소스 없음) | `now-cm-data`, `now-cm-webmvc`, `now-share-service` |
| `now-share-webmvc-server` | Spring Boot 실행 서버 (조립 루트) | 서비스/영속/graphql/webmvc 전 계층 |

### 2.2 분석 기준

1. **코드 악취 및 가독성**: 거대한 클래스/메서드, 중복 코드, 하드코딩된 상수, 명명 불일치, 주석 미비
2. **성능 및 비효율성**: N+1, 비효율 JPA, 리소스 미반납, 캐싱 가능/부적용, 매직 넘버
3. **Modern Java & Spring Best Practices**: Deprecated API, 생성자 주입, 불변성, JDK 25 신기능
4. **예외 처리 및 견고성**: 광범위 catch, 예외 무시, Custom Exception, Null Safety, 로깅

---

## 3. 발견사항 상세 (Before & After)

각 발견사항은 [우선순위] [대상 파일/위치] [현재 문제] [Before] [After] [기대 효과] 형식으로 정리한다. 우선순위 표기는 `ora-1`의 가중 위험도·비용 대비 지표·절대 안전 영역 검토를 반영한다.

---

### 3.1 [High] #F-01 광범위 `catch (Exception e)` — 실패 정책 부재

**대상 파일/위치**
- `now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareSolidCacheInterService.java:27, 43, 66, 79, 92` (5회)
- `now-share-persistence-rest-controller/src/main/java/com/nowone/share/persistence/rest/controller/ShareServerKeyRestRepositoryController.java:143, 159`
- `now-share-persistence-rest-controller/src/main/java/com/nowone/share/persistence/rest/controller/ShareHistoryRestRepositoryController.java:143`

**현재 문제**
- 최상위 `Exception`을 일괄 포착해 모든 실패를 동일 처리 → 세분화된 복구/재시도/전파 불가
- 읽기는 `Optional.empty()`(로그 남김), 쓰기·삭제는 로그만 남기고 호출자에게 실패 전달하지 않음
- 무효화 실패 시 **오래된 상태가 유지**되어 설정·IP 정책 반영이 지연될 위험
- `removeByGroup()`은 예외를 잡지 않아 단건 삭제와 정책 비대칭

**Before (DefaultShareSolidCacheInterService.java:27-30, 79-83)**

```java
// :27-30 ── 읽기
        try {
            value = service.getValueByKey(key);
        } catch (Exception e) {
            log.error("L2 cache read failed for key: {}", key, e);
            return Optional.empty();
        }

// :79-83 ── 쓰기
        try {
            service.setValueByKey(key, valueBytes, ttl);
        } catch (Exception e) {
            log.error("L2 cache write failed for key: {}", key, e);
            return;        // 호출자에게 실패 전달 안 됨
        }
```

**After (1차안: 캐시 read는 fail-soft 유지, write/evict는 의미 분리)**

```java
public Optional<byte[]> getValueByKey(String key) {
    try {
        return doGetValueByKey(key);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        log.warn("Cache get interrupted, fallback to DB: key={}", key, e);
        return Optional.empty();
    } catch (CmException | CacheAccessException e) {
        // 접근 불가(설정·회로 차단)는 fail-soft
        log.warn("Cache get unavailable, fallback to DB: key={}", key, e);
        return Optional.empty();
    } catch (SerializationException e) {
        // 직렬화 실패는 데이터 결함 → 상위로 전파(무음 처리 금지)
        log.error("Cache value deserialize failed: key={}", key, e);
        throw new CmException(CmErrorCode.CACHE_DESERIALIZE_FAILED, e);
    }
}

public void setValueByKey(String key, byte[] value, Duration ttl) {
    try {
        doSetValueByKey(key, value, ttl);
    } catch (CacheAccessException e) {
        // write 실패는 호출자가 알 수 있도록
        throw new CmException(CmErrorCode.CACHE_WRITE_FAILED, e)
            .addContext("key", key);
    }
}
```

**기대 효과**
- read/write/evict의 실패 의미가 메서드별로 분리되어 호출자가 정책 결정 가능
- 직렬화 실패(데이터 결함)와 접근 실패(인프라 일시 장애) 구분 → 알람·재시도 정책 분기 가능
- 무효화 실패가 더 이상 무음으로 처리되지 않음

---

### 3.2 [High] #F-02 실패와 부재를 구분 못하는 

 sentinel 반환 (`null` / `0`)

**대상 파일/위치**
- `now-share-inter-default/.../DefaultShareModelInterService.java:141, 163, 222`
- `now-share-persistence-jpa/.../ShareSolidCacheJPAdapterRepository.java:236, 239, 257, 260`
- `now-share-service-default/.../DefaultShareServerKeyService.java:73-77` (`getMaxVersionByKeyType` → `return 0;`)

**현재 문제**
- 조회 실패/부재를 `null` 또는 `0`으로 반환 → caller NPE 위험 + 원인 추적 불가
- "데이터가 없다"와 "조회가 실패했다"가 동일하게 표현되어 운영 알람 분리 불가

**Before (DefaultShareModelInterService.java:141-143)**

```java
        Map<String, String> configMap = getConfigMap();
        if (configMap == null) {
            return null;     // 로그 없음, caller NPE 위험
        }
```

**Before (DefaultShareServerKeyService.java:65-78)**

```java
    protected Integer getMaxVersionByKeyType(String keyType) {
        SearchParam sp = SearchParam.builder()
                .addColumn("keyType", keyType)
                .addSort("keyVersion", SortOrderType.DESC)
                .build();

        ShareServerKey.DTO dto = this.getFirst(sp);
        if (dto != null) {
            return dto.getKeyVersion();
        }
        return 0;   // 부재와 실패가 동일하게 표현됨
    }
```

**After (1차안: 부재와 실패 분리, 로깅 보강)**

```java
// DefaultShareModelInterService.java
public Map<String, String> getConfig(String compOid, String configId) {
    Optional<String> opt = stringSolidCache.get(CACHE_KEY_CONFIG_MAP);
    if (opt.isPresent()) {
        Map<String, String> cached = JsonUtil.toStringMap(opt.get());
        Map<String, String> result = filterByConfigId(cached, configId);
        if (result == null) {
            log.warn("Config not found in cached map: compOid={}, configId={}", compOid, configId);
        }
        return result;
    }
    Map<String, String> fresh = getConfigMap();
    if (fresh == null) {
        log.error("Config source unavailable: compOid={}, configId={}", compOid, configId);
        throw new CmException(CmErrorCode.CONFIG_UNAVAILABLE)
            .addContext("compOid", compOid)
            .addContext("configId", configId);
    }
    return filterByConfigId(fresh, configId);
}

// DefaultShareServerKeyService.java
protected int getMaxVersionByKeyType(String keyType) {
    return shareServerKeyRepository
        .findMaxKeyVersionByKeyType(keyType)
        .orElseThrow(() -> {
            log.warn("No server key registered: keyType={}", keyType);
            return new CmException(CmErrorCode.SERVER_KEY_NOT_REGISTERED)
                .addContext("keyType", keyType);
        });
}
```

**기대 효과**
- "부재"와 "실패"가 호출자 코드에서 분기 가능 (Optional vs Exception)
- 운영 알람 분리 가능 (WARN vs ERROR)
- 동시성 경합에서 `MAX+1` 경쟁 문제도 별도 트랜잭션·유니크 제약으로 해결 가능

---

### 3.3 [High] #F-03 캐시 키 오타 `"SHRE_CONFIG_MAP"` 및 매직 스트링

**대상 파일/위치**
- `now-share-inter-default/.../DefaultShareModelInterService.java:133` (`"SHRE_CONFIG_MAP"`)
- `:155` (`"SHARE_CODE_" + codeType`)
- `:208` (`"COMMON_IP_" + compOid`)
- `now-share-inter-default/.../DefaultShareSolidCacheInterService.java:155-157` (`PageRequest.of(0, 1000)`, `increment(1000)`, `1_000_000`)

**현재 문제**
- `"SHRE_CONFIG_MAP"`는 **SHARE의 오타**. 다른 무효화 주체와의 불일치 여부가 핵심(단순 교체는 장애 해결을 보장하지 않음)
- 매직 스트링이 10여 곳에 흩어져 있어 키 충돌·누락 위험
- 컴파일 타임 검증 불가, 런타임에야 오타 발견 가능

**Before (DefaultShareModelInterService.java:131-141)**

```java
@Override
public Map<String, String> getConfig(String compOid, String configId) {
    // ... 
    String cacheOid = "SHRE_CONFIG_MAP";   // ← SHARE 의 오타

    Optional<String> optCacheData = stringSolidCache.get(cacheOid);
    if (optCacheData.isPresent()) {
        return JsonUtil.toStringMap(optCacheData.get());
    }
    // ...
}
```

**After (1차안: 상수 추출 + 키 빌더 + 검증)**

```java
public final class ShareCacheKeys {
    public static final String CACHE_KEY_CONFIG_MAP = "SHARE_CONFIG_MAP";   // 오타 수정

    private ShareCacheKeys() {}

    public static String codeMap(String codeType) {
        return "SHARE_CODE_" + Objects.requireNonNull(codeType, "codeType");
    }

    public static String commonIpFilter(String compOid) {
        return "COMMON_IP_" + Objects.requireNonNull(compOid, "compOid");
    }

    /** 기동 시 모든 키가 정상 문자열인지 검증 */
    public static void validate() {
        // SHARE_CONFIG_MAP, SHARE_CODE_*, COMMON_IP_* 형식 정규식 검증
        if (!CACHE_KEY_CONFIG_MAP.matches("[A-Z_]+")) {
            throw new IllegalStateException("Invalid cache key: " + CACHE_KEY_CONFIG_MAP);
        }
    }
}
```

```java
// DefaultShareModelInterService.java
String cacheOid = ShareCacheKeys.CACHE_KEY_CONFIG_MAP;
String cacheOid = ShareCacheKeys.codeMap(codeType);
String cacheOid = ShareCacheKeys.commonIpFilter(compOid);
```

**기대 효과**
- 오타 가능성 제거 (`SHARE_CONFIG_MAP` 상수 1곳 정의)
- 키 충돌·누락 시 컴파일 또는 기동 시점에 검증
- 다중 노드·혼합 버전 배포 시 키 일관성 보장

---

### 3.4 [Medium] #F-04 DTO 10종 boilerplate 중복 (~2,800줄)

**대상 파일/위치**
- `now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareHistory.java:352` (352줄)
- `ShareGroup.java:296`, `ShareAuthCode.java:284`, `ShareServerKey.java:276`, `ShareIpFilter.java:273`
- `ShareCode.java:267`, `ShareConfig.java:263`, `ShareSolidCache.java:240`, `ShareDbCache.java:240`
- 10개 DTO 모두 `Event / Id / DTO / Input / Request / RequestInput / Response / ResponseInput` 8개 nested class 반복

**현재 문제**
- 10개 DTO가 글자 단위로 동일 골격 반복 → 약 2,800줄 중복
- 일부 필드 변경 시 10개 파일 동기화 필요 → 누락 위험
- `architecture.md:195-208`에 명시된 "표준 구조"이므로 무승인 변경 위험 존재

**Before (ShareHistory.java:151-158 외 10개 파일 동일 패턴)**

```java
    @Getter
    @Setter
    @ToString
    @SuperBuilder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Input extends CmmDTO.Input {
        private static final long serialVersionUID = 1L;
        private String histId;
        private String histType;
        // ... 약 30~50개 필드 동일 패턴
    }

    public static class RequestInput implements Serializable {
        private static final long serialVersionUID = 1L;
        private DTO dto;
        private Map<String, String> params;

        public Request toDTO() {
            return Request.builder().dto(dto).params(params).build();
        }
    }
```

**After (1차안: Lombok `@RequiredArgsConstructor` + Java 25 `record` 활용 검토, 단 API 변경 없이 부분 자동화 우선)**

```java
// 1) 직렬화/빌더 보일러플레이트만 통합 (동작 변경 없음)
public abstract class ShareDtoSupport<DTO extends Serializable> implements Serializable {
    private static final long serialVersionUID = 1L;
    protected DTO dto;
    protected Map<String, String> params;
}

// 2) nested class는 유지하되, 내부 빌더 호출만 표준화
public static class RequestInput implements Serializable {
    private static final long serialVersionUID = 1L;
    private DTO dto;
    private Map<String, String> params;

    public Request toDTO() {   // 명명 정정도 별도 작업으로 분리 (3.10 참조)
        return Request.builder().dto(this.dto).params(this.params).build();
    }
}
```

> **주의**: DTO nested class 자체의 통합/제거는 `architecture.md:195-208`의 "공개 표준"이므로 별도 이슈로 분리하고, **소비 도메인의 재컴파일·GraphQL 스키마 회귀 검증 후** 진행한다. 1차 권고는 **코드 생성기(annotation processor) 도입 검토**이며, 직접 통합은 보수적으로 미룬다.

**기대 효과**
- 1차: 빌더 호출 표준화로 가독성 개선, 새 DTO 추가 비용 절감
- 2차: 코드 생성 도입 시 중복 자동 제거, 필드 누락 차단

---

### 3.5 [Medium] #F-05 JPA Adapter 매핑 중복 + 부분 수정 의미 보존 위험

**대상 파일/위치**
- `now-share-persistence-jpa/.../ShareGroupJPAdapterRepository.java:125-258`
- `now-share-persistence-jpa/.../ShareSolidCacheJPAdapterRepository.java:107-194, 221-261, 315-367` (367줄, 최대 파일)
- `now-share-persistence-jpa/.../ShareDbCacheJPAdapterRepository.java` (312줄)
- 그 외 7개 어댑터

**현재 문제**
- `convertToEntity`/`convertToDTO`/`updateToEntity`/`edit` 보일러플레이트가 어댑터 간 거의 동일
- `ShareSolidCacheJPAdapterRepository`와 `ShareDbCacheJPAdapterRepository`는 캐시키 로직까지 1:1 동일 (복붙)
- 부분 수정에서 `null`을 값 삭제, 빈 문자열·0을 실제 변경으로 처리하는 의미를 임의로 변경하면 데이터 손상

**Before (ShareSolidCacheJPAdapterRepository.java:221-261, ShareDbCache와 1:1 동일)**

```java
@Override
@Transactional(readOnly = true)
public byte[] getIdByKey(String key) {
    long keyHash = generateHash(key);
    Optional<ShareSolidCacheEntity> optEntity = jpaRepository.findByKey(keyHash);
    if (optEntity.isPresent()) {
        ShareSolidCacheEntity entity = optEntity.get();
        byte[] keyBytes = getBytes(key);
        if (ByteUtil.equals(keyBytes, entity.getCacheKey())) {
            return entity.getCacheId();
        }
        return null;
    }
    return null;
}

@Override
@Transactional(readOnly = true)
public byte[] getValueByKey(String key) {
    long keyHash = generateHash(key);
    Optional<ShareSolidCacheEntity> optEntity = jpaRepository.findActive(keyHash, System.currentTimeMillis());
    if (optEntity.isPresent()) {
        ShareSolidCacheEntity entity = optEntity.get();
        byte[] keyBytes = getBytes(key);
        if (ByteUtil.equals(keyBytes, entity.getCacheKey())) {
            return entity.getCacheValue();
        }
        return null;
    }
    return null;
}
```

**After (1차안: 캐시키 어댑터는 제네릭 `AbstractKeyCacheJPAdapter`로 통합, 부분 수정 의미는 protected hook으로 보존)**

```java
public abstract class AbstractKeyCacheJPAdapter<E extends AbstractKeyCacheEntity, ID>
        extends AbstractJPAAdapter<E, ID> {

    protected abstract byte[] entityKey(E e);
    protected abstract byte[] entityValue(E e);

    @Transactional(readOnly = true)
    public Optional<byte[]> findValueByKey(byte[] key, long nowMillis) {
        long keyHash = generateHash(key);
        return jpaRepository.findActive(keyHash, nowMillis)
            .filter(e -> ByteUtil.equals(key, entityKey(e)))
            .map(this::entityValue);
    }

    @Transactional(readOnly = true)
    public Optional<byte[]> findIdByKey(byte[] key) {
        long keyHash = generateHash(key);
        return jpaRepository.findByKey(keyHash)
            .filter(e -> ByteUtil.equals(key, entityKey(e)))
            .map(this::entityId);   // entityId() 도 abstract
    }
}

@Repository("shareSolidCacheJPAdapterRepository")
public class ShareSolidCacheJPAdapterRepository
        extends AbstractKeyCacheJPAdapter<ShareSolidCacheEntity, Long> {

    @Override protected byte[] entityKey(ShareSolidCacheEntity e) { return e.getCacheKey(); }
    @Override protected byte[] entityValue(ShareSolidCacheEntity e) { return e.getCacheValue(); }
    @Override protected byte[] entityId(ShareSolidCacheEntity e) { return e.getCacheId(); }

    // updateToEntity, edit는 기존 로직 그대로 (부분 수정 의미 보존)
}
```

**기대 효과**
- 7개 어댑터의 보일러플레이트 약 60% 제거
- 부분 수정 의미(`null`=미변경, 빈 문자열·0=실제 변경, 감사 필드=별도 규칙)는 protected hook으로 보존
- 새 어댑터 추가 시 200줄 → 50줄 수준으로 감소

---

### 3.6 [Medium] #F-06 캐싱 비대칭 (`listIpFilter`, `listNames` 미적용)

**대상 파일/위치**
- `now-share-inter-default/.../DefaultShareModelInterService.java:195-202` (`listIpFilter`)
- `:234` (`listNames`)

**현재 문제**
- 동일 파일의 `getConfig`/`getCodeMap`/`listCommonIpFilter`는 `stringSolidCache` 캐시 적용
- `listIpFilter`/`listNames`는 매 호출 DB 조회 → 캐시 정책 비대칭

**Before (DefaultShareModelInterService.java:195-202)**

```java
@Override
public List<ShareIpFilter.DTO> listIpFilter(String compOid, String entityType, String entityOid) {
    SearchParam sp = SearchParam.builder()
            .addColumn("compOid", compOid)
            .addColumn("entityOid", entityOid)
            .addColumn("entityType", entityType)
            .build();

    return shareIpFilterService.list(sp);    // 캐시 없이 매 호출 DB 조회
}
```

**After (1차안: 동일 키 prefix 정책 적용, TTL 표기, 부재 시 null 캐시 회피)**

```java
public static final Duration IP_FILTER_TTL = Duration.ofMinutes(5);

@Override
public List<ShareIpFilter.DTO> listIpFilter(String compOid, String entityType, String entityOid) {
    String cacheKey = ShareCacheKeys.ipFilter(compOid, entityType, entityOid);
    Optional<String> opt = stringSolidCache.get(cacheKey);
    if (opt.isPresent()) {
        return JsonUtil.toList(opt.get(), ShareIpFilter.DTO.class);
    }
    SearchParam sp = SearchParam.builder()
            .addColumn("compOid", compOid)
            .addColumn("entityOid", entityOid)
            .addColumn("entityType", entityType)
            .build();
    List<ShareIpFilter.DTO> list = shareIpFilterService.list(sp);
    if (!list.isEmpty()) {   // 빈 결과는 캐시하지 않음(잘못된 음성 방지)
        stringSolidCache.set(cacheKey, JsonUtil.toJson(list), IP_FILTER_TTL);
    }
    return list;
}
```

**기대 효과**
- 호출 빈도가 높은 IP 필터 조회의 DB 부하 감소
- 캐시 정책이 단일 표(`ShareCacheKeys`)로 통일되어 무효화 누락 감소

---

### 3.7 [Low] #F-07 QueryDslConfig 14단 if-else 체인

**대상 파일/위치**
- `now-share-webmvc-server/src/main/java/com/nowone/web/spring/config/QueryDslConfig.java:57-87`

**현재 문제**
- DB 이름 문자열 비교 if-else 14단 → 매 빈 생성 시 선형 탐색, 가독성 저하
- DB 추가 시 누락 위험

**Before (QueryDslConfig.java:57-87)**

```java
        if ("Oracle".equalsIgnoreCase(dbname)) {
            return OracleTemplates.builder().build();
        } else if ("MySQL".equalsIgnoreCase(dbname) || "mariadb".equalsIgnoreCase(dbname)) {
            return MySQLTemplates.builder().build();
        } else if ("PostgreSQL".equalsIgnoreCase(dbname)) {
            return PostgreSQLTemplates.builder().build();
        } else if ("SQLServer".equalsIgnoreCase(dbname)) {
            return SQLServerTemplates.builder().build();
        } else if ("SQLServer2005".equalsIgnoreCase(dbname)) {
            return SQLServer2005Templates.builder().build();
        } else if ("SQLServer2008".equalsIgnoreCase(dbname)) {
            return SQLServer2008Templates.builder().build();
        } else if ("SQLServer2012".equalsIgnoreCase(dbname)) {
            return SQLServer2012Templates.builder().build();
        } else if ("SQLite".equalsIgnoreCase(dbname)) {
            return SQLiteTemplates.builder().build();
        } else if ("CUBRID".equalsIgnoreCase(dbname)) {
            return CUBRIDTemplates.builder().build();
        } else if ("DB2".equalsIgnoreCase(dbname)) {
            return DB2Templates.builder().build();
        } else if ("Derby".equalsIgnoreCase(dbname)) {
            return DerbyTemplates.builder().build();
        } else if ("Firebird".equalsIgnoreCase(dbname)) {
            return FirebirdTemplates.builder().build();
        } else if ("HSQLDB".equalsIgnoreCase(dbname)) {
            return HSQLDBTemplates.builder().build();
        } else if ("Teradata".equalsIgnoreCase(dbname)) {
            return TeradataTemplates.builder().build();
        } else {
            return H2Templates.builder().build();
        }
```

**After (JDK 25 switch expression + Map)**

```java
private static final Map<String, Supplier<SQLTemplates>> TEMPLATE_FACTORIES = Map.ofEntries(
    Map.entry("Oracle", OracleTemplates::builder),
    Map.entry("MySQL", MySQLTemplates::builder),
    Map.entry("mariadb", MySQLTemplates::builder),
    Map.entry("PostgreSQL", PostgreSQLTemplates::builder),
    Map.entry("SQLServer", SQLServerTemplates::builder),
    Map.entry("SQLServer2005", SQLServer2005Templates::builder),
    Map.entry("SQLServer2008", SQLServer2008Templates::builder),
    Map.entry("SQLServer2012", SQLServer2012Templates::builder),
    Map.entry("SQLite", SQLiteTemplates::builder),
    Map.entry("CUBRID", CUBRIDTemplates::builder),
    Map.entry("DB2", DB2Templates::builder),
    Map.entry("Derby", DerbyTemplates::builder),
    Map.entry("Firebird", FirebirdTemplates::builder),
    Map.entry("HSQLDB", HSQLDBTemplates::builder),
    Map.entry("Teradata", TeradataTemplates::builder)
);

@Bean
public SQLTemplates sqlTemplates(@Value("${spring.datasource.dbname}") String dbname) {
    return Optional.ofNullable(TEMPLATE_FACTORIES.get(dbname))
        .map(Supplier::get)
        .map(SQLTemplates.Builder::build)
        .orElseGet(H2Templates.builder()::build);
}
```

**기대 효과**
- O(1) 조회, 가독성·유지보수성 향상
- DB 추가 시 `Map.entry` 1줄만 추가
- 데드코드(`:90-114`) 정리

---

### 3.8 [Low] #F-08 `@Autowired` + `final` 필드 모순 (중복 주입)

**대상 파일/위치**
- `now-share-persistence-jpa/.../ShareConfigJPAdapterRepository.java:34-35`
- `now-share-persistence-rest-controller/.../ShareSolidCacheRestRepositoryController.java:33-40`

**현재 문제**
- `@Autowired` 필드 주입과 생성자 주입이 공존 → DI 경로 이중
- `final` 필드에 `@Autowired`는 의미 없음/모순

**Before (ShareConfigJPAdapterRepository.java:34-35)**

```java
    @Autowired
    protected final ShareConfigJPARepository jpaRepository;

    public ShareConfigJPAdapterRepository(
            ShareConfigJPARepository jpaRepository,
            EntityManager entityManager,
```

**After (생성자 주입 단일화)**

```java
    protected final ShareConfigJPARepository jpaRepository;

    public ShareConfigJPAdapterRepository(
            ShareConfigJPARepository jpaRepository,
            EntityManager entityManager,
            // ... 기타 의존성
    ) {
        super(entityManager);
        this.jpaRepository = jpaRepository;
        // ... 기타 초기화
    }
```

> **주석 잔재(`// @Autowired`, `// @Resource`) 57건**도 함께 정리. 과거 빈 선택 의도가 현재 생성자 주입에 보존되어 있는지 먼저 확인.

**기대 효과**
- DI 경로 단일화, 테스트 용이성 향상
- 불변성 보장

---

### 3.9 [Low] #F-09 `getFirst`로 `MAX(keyVersion)` 조회

**대상 파일/위치**
- `now-share-service-default/.../DefaultShareServerKeyService.java:65-78`

**현재 문제**
- 최대 버전 산출에 `getFirst`로 전건 정렬 후 1건 fetch (실제 SQL은 `AbstractJPAAdapter.first()` 사용으로 확인 필요)
- `MAX(keyVersion)+1`은 동시 생성 경쟁 해결 안 됨

**Before (DefaultShareServerKeyService.java:65-78)**

```java
protected Integer getMaxVersionByKeyType(String keyType) {
    SearchParam sp = SearchParam.builder()
            .addColumn("keyType", keyType)
            .addSort("keyVersion", SortOrderType.DESC)
            .build();

    ShareServerKey.DTO dto = this.getFirst(sp);
    if (dto != null) {
        return dto.getKeyVersion();
    }
    return 0;
}
```

**After (Repository에 집계 쿼리 위임 + Optional)**

```java
// ShareServerKeyRepository.java
@Query("SELECT MAX(k.keyVersion) FROM ShareServerKeyEntity k WHERE k.keyType = :keyType")
Optional<Integer> findMaxVersionByKeyType(@Param("keyType") String keyType);

// DefaultShareServerKeyService.java
protected int getMaxVersionByKeyType(String keyType) {
    return shareServerKeyRepository.findMaxVersionByKeyType(keyType)
        .orElseThrow(() -> new CmException(CmErrorCode.SERVER_KEY_NOT_REGISTERED)
            .addContext("keyType", keyType));
}
```

> 동시성 안전은 별도: `(keyType, keyVersion)` 유니크 제약 + 충돌 시 재시도/증가분 할당.

**기대 효과**
- DB I/O 감소(전건 fetch → 단일 집계)
- 부재와 실패의 의미 분리

---

### 3.10 [Low] #F-10 `toDTO()` 명명 오류 (반환 타입 불일치)

**대상 파일/위치**
- `now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareSolidCache.java:167, 230` (Request/ResponseInput의 `toDTO()`가 Request/Response 반환)
- 10개 DTO, 27회 발견

**현재 문제**
- `RequestInput.toDTO()` 메서드가 `DTO`가 아닌 `Request`를 반환 → 이름과 반환 타입 불일치
- 소비자가 IDE 자동완성·Javadoc만으로 오해 가능

**Before (ShareSolidCache.java:159-170)**

```java
public static class RequestInput implements Serializable {
    private static final long serialVersionUID = 1L;
    private DTO dto;
    private Map<String, String> params;

    public Request toDTO() {       // 이름은 toDTO, 반환은 Request
        return Request.builder().dto(dto).params(params).build();
    }
}
```

**After (1차안: 새 명명 메서드 추가 + 기존 위임, 점진적 deprecate)**

```java
public static class RequestInput implements Serializable {
    private static final long serialVersionUID = 1L;
    private DTO dto;
    private Map<String, String> params;

    /** @deprecated 명명 오해 유발. {@link #toRequest()} 사용. */
    @Deprecated(since = "2.0.0", forRemoval = true)
    public Request toDTO() {
        return toRequest();
    }

    public Request toRequest() {
        return Request.builder().dto(dto).params(params).build();
    }
}
```

> **주의**: `Input.toDTO()`가 정상(`DTO` 반환)인 경우도 혼재. 반환 타입이 `DTO`인지 `Request`인지 확인 후 일관 적용.

**기대 효과**
- 명명 혼동 제거, IDE 자동완성 정확도 향상
- 기존 호출자는 `@Deprecated` 경고만 받으며 동작 유지

---

### 3.11 [Low] #F-11 `InterruptedException` 무시 + 상태 복원 부재

**대상 파일/위치**
- `now-share-persistence-jpa/.../ShareSolidCacheJPAdapterRepository.java:363` (`try { Thread.sleep(50); } catch (InterruptedException e) {}`)
- `:333` (주석 내, 정리 대상)

**현재 문제**
- 인터럽트 상태 복원(`Thread.currentThread().interrupt()`) 없이 빈 catch → 상위 인터럽트 전파 차단
- Virtual Threads 환경에서는 인터럽트 의미가 더 중요해짐

**Before (ShareSolidCacheJPAdapterRepository.java:363)**

```java
            try { Thread.sleep(50); } catch (InterruptedException e) {}
```

**After**

```java
            try {
                Thread.sleep(Duration.ofMillis(50));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();   // 인터럽트 상태 복원
                throw new IllegalStateException("Cache retry interrupted", e);
            }
```

**기대 효과**
- 인터럽트 정책 준수, Virtual Threads 호환

---

### 3.12 [Low] #F-12 `System.out.println` 잔재 (주석 블록 내)

**대상 파일/위치**
- `now-share-webmvc-server/src/main/java/com/nowone/web/spring/config/QueryDslConfig.java:107` (주석 블록 내)

**현재 문제**
- 주석 처리되어 실행 영향은 없으나, 향후 주석 해제 시 운영 로깅 우회 위험

**After**
- 블록 주석 정리 시 함께 제거 (3.7 작업에 통합)

---

### 3.13 [Low] #F-13 매직 스트링·매직 넘버 (PageRequest, Thread.sleep)

**대상 파일/위치**
- `now-share-inter-default/.../DefaultShareSolidCacheInterService.java:155-157` (PageRequest.of(0, 1000), 1_000_000)
- `now-share-persistence-jpa/.../ShareSolidCacheJPAdapterRepository.java:363` (Thread.sleep 50)

**현재 문제**
- 페이지 크기·임계값이 코드 내 매직 값으로 분산

**After**

```java
public final class CacheConstants {
    public static final int PAGE_SIZE_CLEANUP = 1000;
    public static final long CLEANUP_THRESHOLD = 1_000_000L;
    public static final Duration RETRY_BACKOFF = Duration.ofMillis(50);

    private CacheConstants() {}
}
```

**기대 효과**
- 설정 단일화, 운영 튜닝 용이

---

### 3.14 [Low] #F-14 시간 조회 API 혼용

**대상 파일/위치**
- `now-share-persistence-jpa/.../ShareSolidCacheJPAdapterRepository.java:246, 319, 358` (`System.currentTimeMillis()`)
- `now-share-persistence-jpa/.../ShareDbCacheJPAdapterRepository.java:245` (`System.currentTimeMillis()`)
- 기타: `DateUtil.currentTime()` 사용처도 일부 존재

**현재 문제**
- 동일 계층에서 시간 단위/표준 혼용 가능성
- 캐시 TTL·만료 경계 계산 시 일관성 결여 위험

**After (1차안: 시간 추상화 인터페이스)**

```java
public interface ClockProvider {
    long now();
}

@Component
@Primary
public class SystemMillisClock implements ClockProvider {
    @Override public long now() { return System.currentTimeMillis(); }
}

// 사용
public class ShareSolidCacheJPAdapterRepository ... {
    private final ClockProvider clock;
    public ShareSolidCacheJPAdapterRepository(..., ClockProvider clock) {
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<ShareSolidCacheEntity> findActive(long keyHash) {
        return jpaRepository.findActive(keyHash, clock.now());
    }
}
```

**기대 효과**
- 단위 테스트에서 시간 주입 가능
- 시간 단위·시계 소스 일관성 보장

---

### 3.15 [Low] #F-15 Null Safety 어노테이션 부재 (`@NullMarked`, `@Nullable`)

**대상 파일/위치**
- now-share 전역 (143개 파일)

**현재 문제**
- `@NonNull`/`@Nullable`/`@NullMarked` 사용 0건 (Spring `org.springframework.lang`는 Boot 4.0에서 deprecated, JSpecify 권장)
- 공개 API의 null 계약이 명시되지 않음 → 호출자 NPE 위험 + IDE 지원 부족

**After (점진 적용)**

```java
// build.gradle (now-share-cmm)
dependencies {
    implementation("org.jspecify:jspecify:1.0.0")
}

// package-info.java
@NullMarked
package com.nowone.share.cmm.dto;

// 공개 API
public @Nullable ShareConfig.DTO findConfig(String configId);   // null 가능 명시
public ShareConfig.DTO getRequiredConfig(String configId);      // null 불가 명시
```

**기대 효과**
- IDE 경고 활성화, 컴파일 타임 null 검증
- 공개 계약 명확화

---

### 3.16 [Low] #F-16 DTO `Input` 클래스의 `@Setter` (GraphQL 입력 노출 위험)

**대상 파일/위치**
- `now-share-cmm/.../dto/ShareHistory.java:151-152` (`Input` `@Setter`)
- 그 외 9개 DTO 동일 패턴

**현재 문제**
- `DTO`는 `@Getter` only(불변), `Input`은 `@Setter`(가변) → DTO 자체 setter 남용은 제한적
- 그러나 `Input`이 GraphQL 입력으로 그대로 노출될 경우 **불변성·검증 부재** 위험

**After (검증 + 불변성 강화)**

```java
@Builder(toBuilder = true)
@Getter
public static class Input extends CmmDTO.Input {
    @NotBlank
    @Size(max = 36)
    private String histId;

    @NotBlank
    @Size(max = 20)
    private String histType;

    // ... Bean Validation 적용
}
```

**기대 효과**
- 입력 검증 표준화, NPE/오염 데��터 사전 차단

---

## 3.A. oracle 재검토 결과 — 추가 발견 (N-01 ~ N-12)

> 작성 근거: oracle(`ora-2`) 재검토 시 `docs/manual/architecture.md`, `docs/manual/persistence-jpa-guide.md`, `docs/architecture/webui.md`, `docs/db/dbml/share.dbml` 등 매뉴얼과 cross-check.

### 3.17 [Critical 후보] #N-01 History `edit/remove` 경로 — append-only 정책 충돌

**대상 파일/위치**
- `now-share-graphql-service-default-controller/.../ShareHistoryMutationGqlController.java`
- `now-share-persistence-rest-controller/.../ShareHistoryRestRepositoryController.java:69-77`

**현재 문제**
- `share.history.graphqls:83-84`에 `edit/remove`가 정의되어 있고, `ShareHistoryMutationGqlController`는 공통 CRUD 컨트롤러를 상속
- 문서 §5.1은 **기존 이력 수정·삭제 금지** (append-only)
- 정상 운영 API에서 기존 이력 변경이 가능한지 우선 검증 필요

**조치 권고**
- 별도 발견사항으로 즉시 등록. 실제 권한·서비스 차단 여부 확인 후, 차단 미흡 시 Critical 등급

---

### 3.18 [High] #N-02 롤백 이력 — 기존 `requestId/requestSeq/histChecksum` 재사용

**대상 파일/위치**
- `now-share-service-default/.../DefaultShareHistoryService.java:78-88`

**현재 문제**
```java
int targetVersion = getNextTargetVersion(...);
...
.targetVersion(targetVersion)
.requestSeq(originalDto.getRequestSeq())   // ← 원본 재사용
.histChecksum(originalDto.getHistChecksum()) // ← 원본 재사용
```
- DBML의 `(comp_oid, request_id, request_seq)` 유니크 제약이 있으면 **원본과 충돌**
- 제약이 없다면 요청 식별 의미 중복

**조치 권고**
- DB에 해당 유니크 제약 존재 여부 확인 → 새 이력의 요청 식별자·체크섬 생성 책임 별도 정의

---

### 3.19 [High 후보] #N-03 GraphQL `privateKey`·이력 payload 노출, 객체별 권한 미확인

**대상 파일/위치**
- `share.serverkey.graphqls:9` — `privateKey` 필드 노출
- `share.history.graphqls` — `histBefore/histAfter` 전체 payload 반환

**현재 문제**
- 공통 mutation은 context와 `LoggedInfoService`를 사용하지 않고 입력 DTO를 그대로 전달
- 다른 회사 OID 접근, actor/compOid 위조 가능성 미검증
- 개인키 반환 필요성, payload 마스��� 미확인

**조치 권고**
- 필드·행·회사별 접근 제어 검증, 미인증·저권한 차단, 무권한 노출 재현 시 Critical

---

### 3.20 [High] #N-04 서버 키 REST 경로 — 서비스 상태 전이 우회

**대상 파일/위치**
- `ShareServerKeyRestRepositoryController.java:141, 157`
- `ShareServerKeyJPAdapterRepository.java:231-252, 257-275`

**현재 문제**
- REST controller가 adapter의 `enable(...)` / `expire(...)`을 **직접 호출**
- `DefaultShareServerKeyService.enable/expire`에는 만료·사용 중 키 검사가 있으나, JPA adapter에는 동일 검사 없음
- "만료 키 활성화", "사용 중 키 폐기" 같은 잘못된 상태 전이 가능

**조치 권고**
- REST persistence를 도메인 명령 API로 노출 여부 결정, JPA adapter에도 서비스의 상태 검사 추가

---

### 3.21 [Medium] #N-05 REST 서버 키 수정자에 `keyType` 전���

**대상 파일/위치**
- `ShareServerKeyRestRepositoryController.java:141, 157` — `enable(input.getOid(), input.getKeyType())`, `expire(input.getOid(), input.getKeyType())`

**현재 문제**
- JPA adapter의 두 번째 인자는 **`updateUser`** (감사 필드)인데, REST에서 `keyType`을 전달
- 감사 필드에 `keyType`이 저장되는 인자 의미 불일치

**조치 권고**
- 신뢰 가능한 현재 사용자 식별값의 전달 책임 확인, 감사 필드 회귀 테스트 추가

---

### 3.22 [High] #N-06 캐시 조회·삭제 조건 ≠ DB 유니크 키 (group 불일치)

**대상 파일/위치**
- `ShareSolidCacheJPAdapterRepository.java:226-260`
- `ShareDbCacheJPAdapterRepository.java:225-248`
- DBML 유니크: `(cache_group, key_hash, cache_key)`

**현재 문제**
- 캐시 JPA repository의 조회는 `keyHash`만으로 `Optional<Entity>` 반환
- 삭제도 `keyHash`만 사용
- 같은 key를 서로 다른 group에 넣으면 **조회 복수 결과·그룹 간 삭제** 가능
- 해시 충돌 시 원문 비교 전에 복수 결과 발생 가능

**조치 권고**
- 그룹의 의미와 조회 식별 계약부터 확정, `cacheGroup + keyHash` 또는 `cacheGroup + keyHash + cacheKey` 조회로 변경

---

### 3.23 [High 후보] #N-07 합성 캐시 비동기 put/evict race, TTL 차이

**대상 파일/위치**
- `LocalDistSolidCache.java:55-69` (L1 동기 / L2 비동기 저장)
- `CmSolidCache.put` TTL 단위(초) vs `ShareSolidCacheInterService` TTL 단위(밀리초) 불일치

**현재 문제**
- 일반 L1에는 호출 TTL·group이 전달되지 않음
- **오래된 비동기 put이 evict 이후 실행되는 재삽입** 가능 (stale read race)
- L1/L2 만료 차이, executor 포화·실패 처리 미검증
- L2 예외가 원 호출자에게 전달되지 않을 수 있음

**조치 권고**
- `stringSolidCache` 빈의 L1/L2 TTL·group 일치 확인, 비동기 put의 원자성·실패 시 롤백 정책 설계

---

### 3.24 [High] #N-08 (=#10) `MAX+1` read-modify-write — 동시 롤백 버전 중복

**대상 파일/위치**
- `ShareHistoryJPARepository.java:24` — `COALESCE(MAX(targetVersion),0)+1`
- `DefaultShareHistoryService.java:63-90` — read 후 write

**현재 문제**
- `MAX(targetVersion)+1`만으로는 동시 생성 경쟁 해결 안 됨
- 이력 DBML의 요청 유니크 키는 **대상 버전 중복을 방지하지 않음**
- 동시 롤백 2건이 동일 `targetVersion` 생성 → unique 제약 위반 또는 이력 순서 붕괴

**조치 권고**
- `(target_type, target_oid, target_version)` 유니크 제약 추가 또는 비관적 락·할당 테이블·시퀀스 도입
- 충돌 시 재시도 정책 명시

---

### 3.25 [High/Medium] #N-09 DBML ↔ entity 제약·인덱스 선언 차이

**대상 파일/위치**
- DBML: `docs/db/dbml/share.dbml:221`
- Entity: `now-share-persistence-jpa/.../entity/Share*Entity.java`

**현재 문제**
- Config/Code/History/ServerKey/IpFilter entity의 `@Table`에는 DBML 유니크·인덱스 선언이 없음
- entity에 없다고 실제 DB에 없다고 단정 금지 (3자 비교 필요)
- 우선 비교 제약:
  - 서버 키 `(key_type, key_version)`
  - 이력 `(comp_oid, request_id, request_seq)`
  - 설정 `(comp_oid, config_group, config_id)`
  - 코드 `(code_type, code)`
  - 그룹 순서·���메인 키
  - 캐시 `(cache_group, key_hash, cache_key)`

**조치 권고**
- DBML → migration DDL → 실제 DB metadata 3자 비교
- 유니크 부재는 High, 성능 인덱스 부재는 실측 후 Medium

---

### 3.26 [Medium] #N-10 now-share 회귀 테스트 ���반 부재

**대상 파일/위치**
- now-share 전역 (`now-share/**/src/test` 미확인)

**현재 문제**
- `now-share/**/src/test`가 본 탐색에서 확인되지 않음
- 다른 모듈의 통합 테스트 존재 여부 미확인
- 안전성 변경의 검증 수단이 없음

**조치 권고**
- 회귀 테스트 기반 확보를 **리팩토링의 선행 조건**으로 지정
- 도메인·계약 회귀 테스트 작성 (예: DTO 직렬화 round-trip, GraphQL schema, 캐시 evict 동작)

---

### 3.27 [Medium 후보] #N-11 REST/GraphQL 오류 계약·입�� 검증 경계 미검증

**대상 파일/위치**
- REST: `CmmDTO.Response` + HTTP 200 기반 처리
- GraphQL: 공통 mutation 입력 `@Valid` 부재

**현재 문제**
- REST는 envelope 실패 판정이 일관되지 않을 수 있음
- GraphQL은 null request/data, 필드 길이·enum·OID 소유권·중첩 검증 부재
- 공통 오류 resolver·REST 클라이언트의 실패 해석 미검토

**조치 권고**
- HTTP 상태 변경보다 envelope 일관성 우선 검증
- GraphQL 오류 payload 누출 확인, stack trace·개인키·이력 payload 노출 점검

---

### 3.28 [Medium/Low] #N-12 로그 상관관계·민감 키·로그 폭주

**대상 파일/위치**
- now-share 전역

**현재 문제**
- 캐시 catch가 raw key와 예외를 기록
- MDC/구조화 로그의 기존 공통 지원 미확인
- 키 마스킹, 실패 지표, 반복 로그 ��한 미검토
- **이 모듈에 MDC 코드가 없다는 이유만으로 전역 MDC 부재를 단정하지 말 것** (다른 모듈에 있을 수 있음)

**조치 권고**
- 공통 로깅·마스킹 정책 확인 후 적용

---

## 3.B. explorer 재검토 결과 — 추가 발견 (#1 ~ #13, 성능/동시성/메모리)

> 작성 근거: explorer(`exp-3`) 추가 grep/Read. 이전 16개와 중복되지 않는 **새 발견**만 정리.

### 3.29 [High] #1 RestClient 빈 qualifier 불일치 (6/9 repo)

**대상 파일/위치**
- `ShareServerKeyRestRepository.java:32` 외 8개 REST repo
- 주석은 `shareRestClient`이나, 실제 `@Qualifier`는 6개가 `cmsRestClient`

**현재 문제**
- 9개 REST repo 중 3개는 `shareRestClient`, 6개는 `cmsRestClient` 사용
- 의도와 다른 커넥션 풀·타임아웃·라우팅 사용
- 장애 시 6/9 서비스 동시 영향, 원격 호출당 잘못된 타임아웃

**조치 권고**
- 주석과 실제 qualifier 일치 확인, 명시적 빈 이름으로 통일

---

### 3.30 [Medium] #2 `new HashMap<>()` 용량 미지정 5회

**대상 파일/위치**
- `DefaultShareModelInterService.java:74, 87, 177, 186, 246`

**현재 문제**
- 5회 모두 `return new HashMap<>();` (capacity 미지정)
- 캐시맵(`getCodeMap` 등)은 프로세스 전�� 재사용 → 요소 수천 건 시 rehash 발생, peak 메모리 ~2배

**After (개선)**
```java
// 예상 크기(또는 기본값)로 capacity 지정
private static final int DEFAULT_MAP_CAPACITY = 16;

return new HashMap<>(DEFAULT_MAP_CAPACITY);
```

**기대 효과**: rehash 빈도 감��, peak 메모리 안정화

---

### 3.31 [Low] #3 `getByGroup` 수동 for 루프 + 행마다 `substring`

**대상 파일/위치**
- `DefaultSharePersistCacheInterService.java:36-47`

**현재 문제**
- 수동 for 루프 + `new HashMap<>()` + 행마다 `substring` 호출

**After (Stream + Collector)**
```java
Map<String, String> map = list.stream()
    .collect(Collectors.toMap(
        dto -> dto.getCacheName(),
        dto -> dto.getCacheValue(),
        (a, b) -> b,   // 중복 키 정책 명시
        () -> new HashMap<>(list.size())
    ));
```

**기대 효과**: 가독성, 중복 키 정책 명시, 초기 capacity 지정

---

### 3.32 [Medium] #4 `listNames` 캐시 없이 수동 루프

**대상 파일/위치**
- `DefaultShareModelInterService.java:240-251`

**현재 문제**
- 동일 파일의 `getConfig/getCodeMap/listCommonIpFilter`는 `stringSolidCache` 캐시 적용
- `listNames`는 매 호출 DB 조회, 수동 for 루프 + Map 구성

**조치 권고**
- 캐시 정책 일관성 위해 캐시 적용 (N-07의 캐시 일관성 정책과 함께 검토)

---

### 3.33 [High] #5 SHA-256 `getBytes()` 기본 charset — 환경별 checksum 비결정적

**대상 파일/위치**
- `AbstractShareEventHistoryService.java:10` — `value.getBytes()`

**현재 문제**
- `getBytes()`는 **플랫폼 기본 charset** 사용 (JVM `file.encoding` 의존)
- 서버 인코딩이 다르면 **같은 DTO가 다른 `histChecksum` 생성** → "Integrity Suspect History" 오탐
- 영향은 회당 비용은 미미하나 **롤백 전체 차단** 수준 (기능 정지)

**After (명시적 charset)**
```java
private static final Charset HISTORY_CHARSET = StandardCharsets.UTF_8;

return ShaUtil.toSha256Hex(value.getBytes(HISTORY_CHARSET));
```

**기대 효과**: 환경 독립적 checksum, 무관한 오탐 제거

---

### 3.34 [High] #6 `Collectors.toMap` merge 함수 누락 → 중복 키 시 전면 실패

**대상 파일/위치**
- `DefaultShareModelInterService.java:79, 93, 191`

**현재 문제**
- merge 함수 없는 `toMap(keyMapper, valueMapper)`는 중복 키 시 `IllegalStateException`
- 캐시 miss 때마다 대상 테이블에 중복 키가 1건만 있어도 **API 전체 실패**
- N+1보다 심각한 **전면 장애**

**After**
```java
.collect(Collectors.toMap(
    ShareCode.DTO::getOid,
    ShareCode.DTO::getCodeName,
    (a, b) -> b,                    // 또는 (a, b) -> a
    LinkedHashMap::new
));
```

**기대 효과**: 중복 키에 대한 정책 명시, 런타임 전면 실패 방지

---

### 3.35 [High] #7 캐시 무효화 (`@CacheEvict`) 전면 부재

**대상 파일/위치**
- `ShareGroupEventListener.java:51-69` — `removeCache` 본문 전체 주석 처리
- now-share 전체 `@Cacheable` / `@CacheEvict` 전무

**현재 문제**
- `ShareGroup` 수정/삭제 후 캐시가 갱신되지 않아 **잘못된 부서 데이터가 TTL(300s) 만료까지 최대 수백~수천 요청에 전파**
- stale 읽기 = **정합성 오류 지속**

**조치 권고**
- `@CacheEvict`로 변경 시 즉시 무효화 또는 명시적 캐시 키 제거 호출

---

### 3.36 [High] #9 `@Async` 이벤트 리스너 빈 미등록

**대상 파일/위치**
- `ShareGroupEventListener.java:15, 24-26`

**현재 문제**
- `@Async` + `@TransactionalEventListener` 리스너가 Spring 빈으로 등록되지 않음
- `@Component/@Service` 없음, `new` 호출도 0건
- 등록 안 됐다면 이벤트 후처리(캐시 무효화 등)가 **아예 실행되지 않음** → #7과 결합해 무효화 로직 전면 무효

**조치 권고**
- `@Component` 추가 또는 `@Bean` 등록, 비동기 실행 시 `TaskExecutor`·예외 처리 명시

---

### 3.37 [Low] #11 이벤트 타입 분기 if-else 5단 체인

**대상 파일/위치**
- `ShareGroupEventListener.java:29-44`

**현재 문제**
- `if (ADD.equals(...)) { onAdded } else if (EDIT ...) ...` 5단 체인

**After (switch expression)**
```java
switch (eventType) {
    case ADDED -> onAdded(dto);
    case EDITED -> onEdited(dto);
    case REMOVED -> onRemoved(dto);
    case MOVED -> onMoved(dto);
    case REFRESHED -> onRefreshed(dto);
}
```

**기대 효과**: 가독성·유지보수성 향상

---

### 3.38 [Low] #12 L1 (Caffeine) 캐시 전면 주석 상태

**대상 파일/위치**
- `DefaultShareSolidCacheInterService.java:102-119, 127-161`
- 활성 캐시는 L2 solid cache뿐

**현재 문제**
- `private <T> Optional<T> getLocalCache(...)` 등 L1 캐시 코드 전부 주석
- TTL/용량 정책 미확인, L1 부재로 매 요청 L2 round-trip

**조치 권고**
- L1 활성화 시 eviction·용량 정책 명시, L1/L2 일관성(N-07) 검증 후 적용

---

### 3.39 [Low] #13 `synchronized`/`volatile`/`ConcurrentHashMap`/`ThreadLocal` 0건

**대상 파일/위치**
- now-share 전체

**현재 문제**
- 공유 변수 보호 메커니즘 부재
- N-08, N-07의 동시성 결함과 결합 시 위험 증가

**조치 권고**
- 동시성 필요 지점에 `ReentrantLock`, `ConcurrentHashMap` 등 적용
- 단, `synchronized`를 Virtual Threads 환경에서 일괄 `ReentrantLock`로 바꾸라는 권고는 부적절 (JEP 491로 JDK 24에서 pinning 문제 개선)

---

## 3.C. Spring Boot 4.0 + JDK 25 참고 — 정오표

> 작성 근거: `lib-1` 결과 + ora-2 검토의 정정 사항.

| 항목 | 잘못된 표현 | 정정 |
|------|------------|------|
| synchronized | "Virtual Threads 환경에서 `synchronized` → `ReentrantLock` 일괄 교체" | JEP 491 (JDK 24)로 일반적인 pinning 문제 개선. **일괄 교체 권고는 부��절** |
| ScopedValue | "하위 virtual thread에 자동 상속" | 임의 생성 thread에 자동 상속되지 않음. **structured concurrency의 상속 조건 구분** 필요. SLF4J MDC·Spring SecurityContext와 자동 연동 안 됨 |
| Structured Concurrency | "7.1에서 6차 Preview" | Spring 버전과 혼동. JDK 버전 기준으로 7차 Preview 예정 (JEP 525, JDK 26) |
| switch expression | "Java 21 정식" | Java 14 정식, **pattern matching for switch**는 Java 21 정식 |
| Resilience | "Spring Retry 라이브러리 제거됨" | Spring Framework 코어에 resilience 기능 추가. **Spring Retry 라이브러리 보편적 제거는 아님** — 저장소 의존·사용 여부 확인 필요 |
| `javax.*` | "전체 제거" | **Jakarta로 이동한 EE 패키지만** 대상. JUnit 4·Springfox는 Boot 4.0에서의 지원 종료이며 프로젝트 자체의 deprecated와 구분 |
| Boot 4.0 일반 조합 | "Boot 4.0 GA + Hibernate 7.1" | 실제 분석 대상 resolved dependency는 **Boot 4.1.0 + Hibernate 7.4.1.Final** — 일반 조합과 구분 |
| `ProblemDetail` | "일괄 도입" | 현재 `CmmDTO.Response/processError` 표준과 호환되지 않을 수 있음. **공통 REST 계약 변경안**으로 별도 다룸 |
| `com.fasterxml.jackson` | "전부 Jackson 3로 마이그레이션" | `jackson-annotations`는 호환. Gson 기반 `JsonUtil` 사용처는 별도 확인 |
| `@NullMarked` | "package annotation으로 자동 적용" | 하위 패키지 전체에 자동 적용되지 않음. **DTO·부분 수정의 nullable 필드를 먼저 기술** 필요. IDE 또는 정적 분석 도구·CI 판정 기준까지 명시 |
| record | "DTO nested class와 호환되지 않음" | record는 nested class로 선언 가능. **장벽은 `CmmDTO.DTO/Input` 상속 제약**과 공통 GraphQL controller의 상�� 사용. record/sealed 통합을 기본 목표에서 제외 |

---

## 4. 우선순위 매트릭스 및 조치 순서

> ora-1 결과 기반. 가중치: 영향도(I: 1~5) × 발생 가능성(P: 0~5) × 도메인 전파(W: 1~3), 비용 대비 지표 = 가중 위험도 / 수정 비용(C).


> **재검토 반영**: oracle(ora-2) + explorer(xp-3) 결과를 통합한 **40개 발견** 매트릭스. 비용 매핑 Trivial=1, S=2, M=3, L=5, XL=8.

| 순위 | 발견 ID | 항목 | I | P | W | 가중 위험도 | C | 비용 대비 | 조치 시점 |
|------|---------|------|--:|--:|--:|-----------:|--:|----------:|-----------|
| 1 | **N-01** | History edit/remove, append-only 정책 충돌 | 5 | 2 | 3 | 30 | M | 10.0 | **P0 즉시 검증** |
| 2 | **N-03** | GraphQL 개인키·이력 payload 노출, 객체별 권한 미확인 | 5 | 2 | 3 | 30 | M | 10.0 | **P0 즉시 검증** |
| 3 | **N-04** | 서버 키 REST 경로 서비스 상태 전이 우회 | 4 | 3 | 3 | 36 | M | 12.0 | **P0 즉시 검증** |
| 4 | **N-02** | 롤백 이력 requestId/requestSeq/histChecksum 재사용 | 4 | 3 | 3 | 36 | S | 18.0 | **P0 즉시 검증** |
| 5 | **#5** | SHA-256 getBytes() 기본 charset → 환경별 checksum 비결정적 | 5 | 1 | 3 | 15 | S | 7.5 | **P1 단기** |
| 6 | **#6** | Collectors.toMap merge 함수 누락 → 중복 키 시 전면 실패 | 4 | 2 | 3 | 24 | S | 12.0 | **P1 단기** |
| 7 | **#7** | 캐시 무효화 (@CacheEvict) 전면 부재 | 4 | 4 | 3 | 48 | M | 16.0 | **P1 단기** |
| 8 | **#9** | @Async 이벤트 리스너 빈 미등록 | 4 | 3 | 3 | 36 | S | 18.0 | **P1 단기** |
| 9 | **N-08=#10** | MAX+1 read-modify-write, 동시 롤백 버전 중복 | 4 | 3 | 3 | 36 | M | 12.0 | **P1 단기** |
| 10 | **N-06** | 캐시 조회·삭제 조건 ≠ DB 유니크 키 (group 불일치) | 4 | 2 | 3 | 24 | M | 8.0 | **P1 단기** |
| 11 | **N-07** | 합성 캐시 비동기 put/evict race, TTL 차이 | 4 | 2 | 3 | 24 | M | 8.0 | **P1 단기** |
| 12 | **N-09** | DBML ↔ entity 제약·인덱스 선언 차이 | 3 | 3 | 3 | 27 | M | 9.0 | **P1 단기** |
| 13 | F-01 | 캐시 read/write/evict 실패 정책 부재 | 4 | 3 | 3 | 36 | M | 12.0 | **P1 정책·관측성** |
| 14 | **N-10** | now-share 회귀 테스트 기반 부재 | 4 | 4 | 2 | 32 | L | 6.4 | **P1 선행 조건** |
| 15 | **N-11** | REST/GraphQL 오류 계약·입력 검증 경계 미검증 | 3 | 3 | 3 | 27 | M | 9.0 | **P1 단기** |
 
| 16 | F-02 | `null`/`0` sentinel 반환 (일부 정정됨) | 2 | 3 | 3 | 18 | L | 3.6 | P2 (조사) |
| 17 | **#1** | RestClient 빈 qualifier 불일치 (6/9 repo) | 3 | 3 | 2 | 18 | S | 9.0 | P2 |
| 18 | F-06 | 캐싱 비대칭 (listIpFilter, listNames) | 2 | 2 | 3 | 12 | M | 4.0 | P2 (조사) |
| 19 | F-16 | Input 검증·서버 소유 필드 통제 미확인 (Setter는 표준) | 2 | 2 | 2 | 8 | M | 2.7 | P2 |
| 20 | F-03 | 캐시 키 오타 "SHRE_CONFIG_MAP" (무효화 검증 후 결정) | 1 | 1 | 2 | 2 | S | 1.0 | P2 |
| 21 | F-09 | getFirst MAX 조회 (성능 가설, 동시성은 N-08) | 1 | 2 | 2 | 4 | S | 2.0 | P2 (검증 후) |
| 22 | **N-05** | REST 서버 키 수정자에 keyType 전달 (인자 의미 불일치) | 2 | 2 | 2 | 8 | S | 4.0 | P2 |
| 23 | **#8** | GraphQL @BatchMapping 부재 (N+1 위험) | 3 | 3 | 2 | 18 | M | 6.0 | P3 |
| 24 | **#4** | listNames 캐시 없이 수동 루프 | 2 | 4 | 1 | 8 | S | 4.0 | P3 |
| 25 | **#3** | getByGroup 수동 for 루프 | 1 | 4 | 1 | 4 | S | 2.0 | P3 |
| 26 | **#2** | `new HashMap<>()` 용량 미지정 5회 | 1 | 4 | 1 | 4 | S | 2.0 | P3 |
| 27 | **#11** | 이벤트 타입 분기 if-else 5단 체인 | 1 | 4 | 1 | 4 | Trivial | 4.0 | P3 |
| 28 | **#12** | L1 (Caffeine) 캐시 전면 주석 상태 | 1 | 1 | 1 | 1 | M | 0.5 | P3 |
| 29 | **#13** | synchronized/olatile/ConcurrentHashMap 0건 | 1 | 2 | 2 | 4 | - | - | (개선 가이드) |
| 30 | **N-12** | 로그 상관관계·민감 키·로그 폭주 | 2 | 2 | 2 | 8 | M | 2.7 | P3 |
| 31 | F-07 | QueryDslConfig if-else 14단 | 1 | 2 | 1 | 2 | S | 1.0 | P3 |
| 32 | F-08 | @Autowired+inal 중복 주입 | 1 | 2 | 2 | 4 | S | 2.0 | P3 |
| 33 | F-14 | 시간 조회 API 혼용 (동일 단위 확인됨) | 1 | 2 | 2 | 4 | S | 2.0 | P3 |
| 34 | F-05 | JPA Adapter 매핑 중복 (파일럿 후 확대) | 2 | 4 | 2 | 16 | L | 3.2 | P3 |
| 35 | F-04 | DTO 10종 boilerplate (코드 생성 검토) | 2 | 3 | 3 | 18 | XL | 2.3 | P3 |
| 36 | F-15 | Null Safety 어노테이션 부재 (조사 후) | 3 | 2 | 3 | 18 | L | 3.6 | P3 |
| 37 | F-10 | 	oDTO() 명명 오류 | 1 | 2 | 3 | 6 | M | 2.0 | P3 |
| 38 | F-11 | InterruptedException 무시 (주석 코드) | - | - | - | 0 | Trivial | - | (정리 시 종료) |
| 39 | F-12 | System.out.println 잔재 (주석 코드) | - | - | - | 0 | Trivial | - | (정리 시 종료) |
| 40 | F-13 | 매직 스트링·넘버 (주석 코드 일부) | - | - | - | 0 | Trivial | - | (정리 시 종료) |

> **범례**: 굵은 항목(**N-XX**, **#XX**)은 oracle(ora-2)·explorer(xp-3) 재검토로 **새로 추가된 발견**. N-08과 #10은 동일 항목 통합 표기. F-11/12/13은 주석 코드이므로 런타임 결함에서 제외. F-02는 ora-2 검토로 일부 정정됨 (일부 n0은 정상 초기값, 장애 은폐 부분은 F-01로 통합).

> **상향 조건**: 캐시 evict 실패가 무음으로 누적되어 허용되지 않는 데이터가 노출된 사례, 필수 저장 실패를 성공으로 처리한 사례, 회사 간 설정 혼합 재현 시 관련 항목을 High/Critical로 재평가.

---

## 5. 절대 손대면 안 되는 영역 (안전성 가드)

`ora-1` 검토 결과, 일반 리팩토링 작업에서 **승인 없이 의미를 변경해서는 안 되는 영역**은 다음과 같다. 결함이 발견되면 **별도 안전성 작업으로 분리**하여 처리한다.

### 5.1 롤백 정책 (`GLOSSARY.md:24-54`)

- 초기 허용 대상: `ShareConfig`, `ShareCode`만
- 생성 시점 정책과 현재 실행 정책이 모두 허용해야 롤백 가능
- **최신 대상 버전만** 롤백 가능
- 현재 상태와 원본 `histAfter` 일치 검증 필수
- `ROLLBACK` 이력의 재롤백 금지
- 하드 삭제를 일반 롤백으로 복원하지 않음
- 소프트 삭제 복원 시 현재 도메인 키 충돌 검사 유지

### 5.2 이력 무결성 (SHA-256 · 스냅샷)

- 기존 이력을 덮어쓰거나 삭제하지 않고, 롤백은 **새 이력 + 새 대상 버전**으로 기록
- 체크섬 입력 필드·순서·null 표현·문자 인코딩·JSON 정규화 방식 임의 변경 금지
- 현재 해시: `AbstractShareEventHistoryService.java:9-22`의 문자열 결합에 의존
- 기존 이력 체크섬을 일괄 재계산해 검증 실패를 덮지 않음
- 체크섬은 운영용 변조 탐지 값이며, 보안 서명·부인 방지 수단으로 확대 해석 금지

### 5.3 트랜잭션 · 후속 처리

- 대상 복원과 새 이력 기록의 원자성 보존
- 캐시 무효화·외부 발행 등 후속 처리는 **커밋 후 실행**
- 후속 처리 실패가 이미 커밋된 롤백을 되돌리게 해서는 안 됨 (재시도·보정으로 다룸)
- 이벤트 발행 코드 위치를 단순 이동하거나 예외를 추가하면서 이 경계를 바꾸지 않음

### 5.4 공개 계약 · 영속성 의미

- DTO·Inter/SPI 시그니처, `n0/Optional.empty()` 의미를 무승인 변경 금지
- 부분 수정에서 `null`을 값 삭제로 바꾸지 않음
- 캐시 키 인코딩·해시·그룹·유니크 키와 서버 키 버전 의미를 중복 제거 과정에서 변경 금지

### 5.5 추가 확인 권장: 롤백 구현과 문서 정책의 불일치 가능성

`ora-1` 검토에서 별도 확인 권고된 사항:

- `DefaultShareHistoryService.java:70-94`에 정책·체크섬·최신 버전·현재 상태 검증 로직이 보이지 않음
- 변경 필드를 바꾼 새 롤백 이력에 기존 체크섬이 복사되는 경로가 있음
- 기본 발행 구현 `DefaultRollbackEventInterService.java:28-30`은 `HrUser`를 처리하지만, `now-share/GLOSSARY.md:44-48`의 초기 허용 대상은 `ShareConfig`·`ShareCode`만

> **권고**: 실제 활성 빈·엔드포인트·이벤트 리스너를 추적해 별도 검증이 있는지 확인. 검증 없이 실행 가능한 상태라면 **Critical 후보**로 별도 이슈화.

---

## 6. 1단계 액션 플랜

### 6.1 즉시 조치 (2주)

| 작업 | 작업 번호 | 완료·승인 기준 |
|------|-----------|----------------|
| 캐시 실패 정책 정리 (read/write/evict 분리) | F-01 | read는 fail-soft 유지, write/evict는 호출자 알림 |
| 

 sentinel 반환 정리 (Optional/Exception 분리) | F-02 | 부재 vs 실패 코드 분기 가능, 로그/알람 분리 |
| 캐시 키 오타 검증 (`SHRE_CONFIG_MAP` + 무효화 경로 추적) | F-03 | 오타 수정 + 다중 노드·혼합 버전 테스트 |
| 롤백 정책·구현 일치 여부 검증 | (안전성) | 정책 위반 시나리오 회귀 테스트 |
| 주석 잔재 정리 (`// @Autowired`, `// @Resource` 57건, 데드코드) | F-08, F-12, F-13 | 빌드·기동 영향 없음 확인 |

### 6.2 단기 (1개월)

| 작업 | 작업 번호 | 완료·승인 기준 |
|------|-----------|----------------|
| 캐시 관측성 보강 (오류율·무효화 실패·대체 조회량) | F-01 | 메트릭/알람 등록 |
| 캐시 정책표 작성 (키·회사별 격리·TTL·무효화·전파) | F-06, F-03 | 정책 문서화 |
| 중복 주입 정리 (생성자 주입 단일화) | F-08 | 컨텍스트 기동·Qualifier 검증 |
| `MAX(keyVersion)` 집계 쿼리 전환 + 동시성 검토 | F-09 | 인덱스·유니크 제약·재시도 정책 |
| 시간·TTL 계약 확인 (DateUtil vs System) | F-14 | 단위 테스트 |
| 매직 스트링/넘버 상수화 | F-13 | `CacheConstants` 등 단일 표 |

### 6.3 중기 (3개월)

| 작업 | 작업 번호 | 완료·승인 기준 |
|------|-----------|----------------|
| JPA Adapter 매핑 공통화 (1개 어댑터 파일럿) | F-05 | 부분 수정 의미 보존 확인 |
| Null 계약 단계적 강화 (package-info `@NullMarked`) | F-15 | 공개 입력/반환 null 의미 정의 |
| 트리 성능 측정 (`ShareGroup` 등) | (성능) | 실측 후 projection/fetch join 검토 |
| QueryDslConfig Map 전환 | F-07 | DB별 설정 테스트 |
| `Input` 클래스 Bean Validation 적용 | F-16 | 검증 표준화 |

### 6.4 장기 (3개월+)

| 작업 | 작업 번호 | 완료·승인 기준 |
|------|-----------|----------------|
| DTO 전면 개편 (record/sealed 검토) | F-04 | 유지보수 절감 효과 입증 후 버전별 전환 |
| `toDTO()` 명명 개선 (위임 + deprecate) | F-10 | 기존 호출자 마이그레이션 완료 후 제거 |

### 6.5 전제 조건

- **특성화 테스트 확보**: 본 탐색에서 `now-share/**/src/test` 파일이 확인되지 않음. 다른 모듈·외부 통합 테스트 존재 여부를 먼저 확인하고, 없다면 리팩토링의 **선행 조건**으로 삼는다.
- **소비 도메인 회귀 검증**: 공개 계약 변경 시 소비 도메인 재컴파일만으로 호환성 검증이 끝나지 않음. GraphQL 스키마·JSON 직렬화 형식까지 검증 대상에 포함.

---

## 7. 결론

`now-share`는 코드량·중복·스타일 측면에서 개선 여지가 다수 발견되었으나, **공통 라이브러리라는 특성상 동작 안정성·공개 계약 보존·장애 전파 차단이 최우선 품질 기준**이다. 본 보고서가 제안하는 작업은 다음 원칙을 따른다:

1. **즉시(2주)**: 현재 동작의 정합성 확인 — 실패 정책·sentinel·캐시 키·롤백 안전성
2. **단기(1개월)**: 안전한 내부 정리 — 주석 잔재·중복 주입·집계 쿼리·상수화
3. **중기(3개월)**: 매핑 공통화·Null 계약·설정 단순화 (파일럿 검증 후 확대)
4. **장기**: DTO 개편·명명 개선 (효과 입증 후)

**권장 작업 순서**: 롤백 안전성 확인 → 캐시 실패·무효화 확인 → 계약·회귀 기준선 → 작은 내부 정리 → 실측 최적화 → DTO 개편 검토.

구현은 저장소 규칙(AGENTS.md)에 따라 **이슈 → 브랜치 → 할일 → 계획서 → 단계별 승인 → 커밋** 흐름으로 진행하며, 본 보고서의 발견 ID를 이슈 단위로 분할하여 작업을 시작할 수 있다.

---

## 부록 A: 코드 리뷰 grep 패턴 (Spring Boot 4.0 + JDK 25)

```bash
# 1. javax.* 잔존
rg -n "import javax\.(annotation|inject|persistence|servlet|validation|transaction)"
rg -n "javax\.(annotation|inject)\.[A-Z]"

# 2. RestTemplate 사용 (RestClient 권장)
rg -n "\bRestTemplate\b"
rg -n "new RestTemplate\(|AsyncRestTemplate"

# 3. Spring Security 구식 API
rg -n "WebSecurityConfigurerAdapter|authorizeRequests\(|antMatchers\(|mvcMatchers\(|regexMatchers\(|AccessDecisionManager|AccessDecisionVoter"

# 4. 필드 주입 (생성자 주입 권장)
rg -n -U "@Autowired\s+(private|protected)\s"

# 5. 제거된/비권장 API
rg -n "ListenableFuture|webjars-locator-core|spring-jcl|okhttp3"
rg -n "com\.fasterxml\.jackson"          # Jackson3 = tools.jackson (단, jackson-annotations 예외)
rg -n "springfox|io\.swagger|@Api\("     # Swagger2/Springfox → springdoc-openapi
rg -n "org\.springframework\.lang\.(Nullable|NonNull)"   # → org.jspecify

# 6. JPA/성능 안티패턴
rg -n "spring\.jpa\.open-in-view\s*[:=]\s*true"          # OSIV 유지 의도 확인
rg -n "FetchType\.EAGER|@OneToMany\([^)]*fetch\s*=\s*FetchType\.EAGER"
rg -n "\.findAll\(\)"                                    # N+1/전량조회 의심
rg -n "System\.out\.println|printStackTrace\(\)"          # SLF4J 미사용

# 7. 동시성/가상스레드 점검
rg -n "ThreadLocal<|InheritableThreadLocal"              # ScopedValue 전환 검토
rg -n "new Thread\(|Executors\.newFixedThreadPool|newCachedThreadPool"
rg -n "StructuredTaskScope"                              # preview → --enable-preview 필요 확인
rg -n "spring\.threads\.virtual\.enabled"                # VC 활성 여부

# 8. 컨트롤러/예외 처리
rg -n "@ControllerAdvice"                                # REST 전용이면 @RestControllerAdvice 검토
rg -n "catch\s*\(\s*Exception\s+\w+\s*\)\s*\{\s*\}"      # 예외 삼킴
rg -n "@Transactional" -A3                               # private/self-invocation 프록시 무효 확인
```

## 부록 B: 출처

- [Spring Boot 4.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
- [Spring Boot 4.0 GA](https://spring.io/blog/2025/11/20/spring-boot-4-0-0-available-now)
- [Spring Framework 7.0 Release Notes](https://github.com/spring-projects/spring-framework/wiki/Spring-Framework-7.0-Release-Notes)
- [The state of HTTP clients in Spring](https://spring.io/blog/2025/09/30/the-state-of-http-clients-in-spring)
- [Spring Security 7 migration](https://docs.spring.io/spring-security/reference/7.0/migration/)
- [Null-safe applications with Spring Boot 4](https://spring.io/blog/2025/11/12/null-safe-applications-with-spring-boot-4)
- [Open EntityManager in View (OSIV)](https://docs.spring.io/spring-boot/reference/data/sql.html)
- [JEP 444: Virtual Threads](https://openjdk.org/jeps/444)
- [JEP 485: Stream Gatherers](https://openjdk.org/jeps/485)
- [JEP 505: Structured Concurrency (Preview)](https://openjdk.org/jeps/505)
- [JEP 506: Scoped Values](https://openjdk.org/jeps/506)
- [OpenJDK JDK 25 Project](https://openjdk.org/projects/jdk/25/)

---

> **문서 메타**
> - 작성 근거 탐색: `exp-1` (구조/모듈/의존성), `exp-2` (코드 패턴/Before 발췌), `lib-1` (Spring Boot 4.0 모범 사례), `ora-1` (우선순위/안전성 가드)
> - 작성일: 2026-10-09
> - 후속 작업: 본 보고서의 발견 ID를 이슈로 분할 → AGENTS.md 절차에 따라 진행
