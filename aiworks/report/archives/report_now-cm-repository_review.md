# now-cm-repository 코드 리뷰 및 리팩토링 제안서

| 항목 | 값 |
| --- | --- |
| 대상 모듈 | `now-cm/now-cm-repository` |
| 분석 대상 | `CmRepository`, `CmTreeRepository`, `CmSolidCacheRepository` (총 3개 인터페이스) |
| 분석 범위 | 가독성·성능·Modern Java·예외처리·Null Safety |
| 영향 도메인 | 9개 도메인(am / cms / corp / ct / flm / hr / login / share / sync), 30+ 확장 지점 |
| 보고서 작성일 | 2026-10-05 |
| 작성자 | AI(작업지시자 승인 기반) |

> 본 보고서는 **read-only 분석**이며 소스 수정은 포함하지 않습니다. 모든 권고안은 작업지시자 승인 후 별도 작업으로 진행해야 합니다.

---

## 0. 분석 요약 (TL;DR)

| # | 제목 | 심각도 | 카테고리 |
| -- | --- | --- | --- |
| H-1 | Javadoc 누락으로 인한 API 명세 불완전 | High | 가독성/명세 |
| H-2 | 공식 매뉴얼(`persistence-jpa-guide.md`)과 `remove` 시그니처 불일치 | High | 문서 일관성 |
| H-3 | `get`/`getFirst`의 `null` 반환 정책 모호 (Optional 미사용) | High | Null Safety |
| H-4 | `CmTreeRepository.plusChildSortOrder` Javadoc 파라미터 중복/오기 | High | 가독성/명세 |
| H-5 | `CmSolidCacheRepository`의 가변 객체 `byte[]`를 ID 타입으로 사용 | High | 견고성/성능 |
| M-1 | `addAll`의 트랜잭션/배치 정책 미명시 | Medium | 견고성 |
| M-2 | `CmTreeRepository`의 `useYn`을 `String`으로 처리 | Medium | 견고성 |
| M-3 | `updateChildrenPath`가 `Integer` (nullable) 사용 | Medium | 가독성/성능 |
| M-4 | `saveValue`의 `ttlMillis` 정책 미명시 | Medium | 견고성 |
| M-5 | `removeOldest`/`removeExpiresAt`의 `limit` 검증 정책 미명시 | Medium | 견고성 |
| M-6 | REST 구현(`AbstractTreeRestRepository`)에서 `lockByOid`가 silent no-op | Medium | 안전성 |
| M-7 | 와일드카드 `? extends SolidCache.DTO` 사용으로 인한 제네릭 정보 손실 | Medium | Modern Java |
| L-1 | `CmSolidCacheRepository` 전반 Javadoc 부재 | Low | 가독성 |
| L-2 | `@NonNull`/`@Nullable` 어노테이션 미사용 | Low | Null Safety |
| L-3 | 제네릭 명명 컨벤션(D, ID) 검토 | Low | 가독성 |

---

## 1. 대상 모듈 현황

### 1.1 모듈 위치

```
now-cm/now-cm-repository/
└── src/main/java/com/nowone/cm/persistence/
    ├── CmRepository.java          (66 lines, 9 abstract methods)
    ├── CmTreeRepository.java      (63 lines, 6 abstract methods)
    └── CmSolidCacheRepository.java(55 lines, 8 abstract methods)
```

### 1.2 영향도

`CmRepository`는 **9개 도메인, 30+ 인터페이스**에서 직접 확장되고, JPA/REST 양쪽 구현체 어댑터를 통해 실제 비즈니스 코드의 공통 진입점으로 사용됩니다.

| 확장 도메인 | 확장 수 | 비고 |
| --- | --- | --- |
| `now-am` | 10+ | `AmRole*`, `AmPerm*`, `AmResource*`(Tree) 등 |
| `now-cms` | 10+ | `CmsContent*`, `CmsTaxon` 등 |
| `now-corp` | 3 | `CorpGroup`(Tree), `CorpSchema`, `CorpCompany` |
| `now-ct` | 3 | `CtClient*` |
| `now-flm` | 8 | `FlmFile*(Tree)`, `FlmBlock`, `FlmAttach` 등 |
| `now-hr` | 5 | `HrGroup`(Tree), `HrUser*`, `HrGroupUser` |
| `now-login` | 4 | `LoginInUser`, `LoginHistory`, `LoginUserInfo`, `LoginAlk` |
| `now-share` | 9 | `ShareGroup`(Tree), `ShareSolidCache`(Solid), `ShareDbCache`(Solid) 등 |
| `now-sync` | 3 | `SyncConnector`, `SyncRun`, `SyncSourceMapping` |

> **핵심 시사점**: 본 인터페이스는 모든 도메인의 표준 Repository 명세입니다. 시그니처 변경은 광범위한 영향을 주므로 **추가 메서드(default method) 또는 별도 인터페이스 분리**로 호환성을 유지하는 방향이 바람직합니다.

---

## 2. High Priority

### H-1. Javadoc 누락으로 인한 API 명세 불완전

| 항목 | 내용 |
| --- | --- |
| 대상 | `com.nowone.cm.persistence.CmRepository` Lines 33–62 |
| 카테고리 | 가독성 / API 명세 |

**문제점**
- `add(D dto)`, `addAll(List<D> dtoList)`, `edit(D dto)`, `remove(D dto)`, `listWithPage(SearchParam sp)`, `countAll()` 메서드에 Javadoc이 전혀 없음.
- 트랜잭션 정책(쓰기 메서드의 `@Transactional` 필요 여부), 예외 정책, 정렬 정책 등 호출자가 반드시 알아야 할 정책이 시그니처에 드러나지 않음.
- 결과: 신규 도메인 Repository 구현 시 구현체별로 동작이 달라질 위험.

**Before**
```java
D add(D dto);

void addAll(List<D> dtoList);

D edit(D dto);

D remove(D dto);

PageResult<D> listWithPage(SearchParam sp);

long countAll();
```

**After**
```java
/**
 * 신규 데이터를 등록한다. 구현체는 ID 자동 발급이 필요할 경우
 * {@code IdGenerator}를 통해 키를 발급한 뒤 영속화해야 한다.
 *
 * <p>구현체는 반드시 트랜잭션({@code @Transactional}) 내에서 호출되어야 하며,
 * 등록 시각({@code insertTime}) / 수정 시각({@code updateTime}) 자동 갱신을 보장한다.</p>
 *
 * @param dto 등록할 DTO. {@code null} 허용하지 않음.
 * @return 영속화된 DTO (발급된 ID 포함)
 * @throws NullPointerException {@code dto}가 {@code null}인 경우
 * @throws IllegalArgumentException 도메인 유효성 검증 실패 시
 */
D add(D dto);

/**
 * 다건 등록. 배치 단위 처리/부분 실패 정책은 구현체에 명시한다.
 *
 * @implNote JPA 구현체는 기본적으로 {@code add}를 반복 호출하며,
 *           JDBC 구현체는 배치 INSERT를 사용할 수 있다.
 * @param dtoList 등록할 DTO 리스트. {@code null} 허용하지 않음.
 */
void addAll(List<D> dtoList);

/**
 * 단건 수정. {@code dto.oid} 또는 {@code dto.id}로 대상을 식별한다.
 * 식별 불가능한 경우 {@link IllegalArgumentException}을 던진다.
 *
 * @param dto 수정할 DTO. {@code null} 허용하지 않음.
 * @return 수정된 DTO
 */
D edit(D dto);

/**
 * 단건 삭제. {@code dto.oid} 또는 {@code dto.id}로 대상을 식별한다.
 *
 * @param dto 삭제할 DTO. {@code null} 허용하지 않음.
 * @return 삭제된 DTO (감사 로그/이력용 반환. 미사용 시 null 가능)
 */
D remove(D dto);

/**
 * 페이징 메타 정보 포함 조회.
 *
 * @param sp 검색 조건. {@code null} 허용하지 않음.
 * @return 페이지 결과. {@code totalCount == 0} 이면 빈 리스트 반환 (절대 null 아님).
 */
PageResult<D> listWithPage(SearchParam sp);

/**
 * 테이블 전체 행 수.
 *
 * @return 0 이상의 정수. 테이블이 비어있어도 0 반환 (null 아님).
 */
long countAll();
```

**기대 효과**
- API 사용자가 매뉴얼을 보지 않고도 동작/예외/트랜잭션 정책을 파악.
- 구현체 작성 시 명세를 벗어나는 구현이 코드 리뷰에서 즉시 발견됨.

---

### H-2. 공식 매뉴얼과 `remove` 시그니처 불일치

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmRepository.remove` (코드) vs `docs/manual/persistence-jpa-guide.md` Line 187 (매뉴얼) |
| 카테고리 | 문서 일관성 / 정합성 |

**문제점**

| 출처 | 시그니처 |
| --- | --- |
| `CmRepository.java` Line 39 | `D remove(D dto);` (DTO 통째로) |
| `persistence-jpa-guide.md` Line 187 | `remove(ID id)` → "단건 삭제 후 삭제된 데이터 DTO 반환" |

매뉴얼은 ID 기반 삭제, 실제 인터페이스는 DTO 기반 삭제로 **기술적 모순**. 동일 프로젝트 내 문서-코드 불일치는 신규 개발자의 1차 혼란 포인트이며, `now-cm-data` 기반 표준화 약속을 깨뜨립니다.

**개선 방안 (택 1)**

**옵션 A — 매뉴얼을 정답으로 수정 (DTO 기반 유지 시)**
```markdown
| `remove(D dto)` | `D` (DTO) | DTO 단건 삭제 후 삭제된 데이터 DTO 반환 |
```

**옵션 B — 인터페이스를 ID 기반으로 확장 (호환성 유지)**
```java
// 기존 시그니처는 default로 위임 처리하여 하위 호환 유지
default D remove(D dto) {
    requireNonNull(dto, "dto");
    return removeById((ID) dto.getId()); // 도메인 DTO 별 getId() 컨벤션 필요
}

D removeById(ID id);   // 신규 추상 메서드
```

> **권장**: 옵션 B. 매뉴얼과 코드 양쪽을 정합시키면서, ID 기반 호출이 더 가볍고 캐시 친화적이며 JPA의 `deleteById`와 의미가 일치함.

**기대 효과**
- 매뉴얼과 코드가 일치하여 학습 곡선 단축.
- ID 기반 호출로 DTO 전체를 조회 없이 삭제 가능 → DB 왕복 감소.

---

### H-3. `get`/`getFirst`의 `null` 반환 정책 모호

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmRepository.get`, `CmRepository.getFirst` Lines 24, 31 |
| 카테고리 | Null Safety / Modern Java |

**문제점**
- Javadoc에는 "없으면 null 리턴"이라고만 명시되어 있고, **호출자가 매번 null 체크**를 해야 함.
- Spring Boot 4 + JDK 25 환경에서 `Optional`을 반환하지 않는 것은 표준이 아님.
- 호출부에서 NPE 위험이 잠재되어 있음.

**Before**
```java
/** ID로 단건 조회. 없으면 null 리턴 */
D get(ID id);

D getFirst(SearchParam sp);
```

**After (호환성 유지 옵션)**
```java
/**
 * ID로 단건 조회.
 *
 * @param id 조회할 ID. {@code null} 허용하지 않음.
 * @return 존재하지 않을 경우 {@link Optional#empty()}
 */
Optional<D> get(ID id);

/**
 * 검색 조건으로 단건 조회.
 *
 * @param sp 검색 조건. {@code null} 허용하지 않음.
 * @return 존재하지 않을 경우 {@link Optional#empty()}
 */
Optional<D> getFirst(SearchParam sp);

// --- 하위 호환을 위한 default 메서드 ---
default D getOrNull(ID id) {
    return get(id).orElse(null);
}

default D getFirstOrNull(SearchParam sp) {
    return getFirst(sp).orElse(null);
}
```

**기대 효과**
- 호출부에서 `.orElseThrow(...)`, `.filter(...)`, `.map(...)` 등 함수형 흐름이 자연스러워짐.
- 기존 `null` 반환 호출은 `getOrNull`/`getFirstOrNull`로 명시적 분리되어 의미가 명확해짐.
- `@NonNull`/`@Nullable` 어노테이션과 결합 시 정적 분석 도구(NullAway, JSpecify)가 정확하게 동작.

> **참고**: 영향 범위가 매우 크므로 신규 버전 인터페이스(`CmRepository2`) 분리 적용을 권장. 또는 default method + 기존 메서드 deprecated 처리.

---

### H-4. `CmTreeRepository.plusChildSortOrder` Javadoc 중복/오기

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmTreeRepository.java` Lines 15–22 |
| 카테고리 | 가독성 / 명세 정확성 |

**문제점**
- 두 개의 파라미터(`sortOrder`, `value`)에 대해 `@param sortOrder` 태그가 두 번 등장.
- `sortOrder 증가량(보통 1)`은 실제로는 **`value` 파라미터**에 대한 설명인데 라벨이 잘못 붙음.
- Line 18의 `sortOrder` Javadoc에는 "기준 정렬 값(이 값보다 큰 형제들의 정렬값을 1씩 증가)"이라는 올바른 설명이 있으나, Line 19의 `@param sortOrder 증가량(보통 1)`은 `value`를 설명해야 함.

**Before**
```java
/**
 * sortOrder 보다 큰 모든 자식 노드의 sortOrder 를 1씩 증가 시킨다.
 * @param parentOid 대상 부모 노드 ID
 * @param sortOrder  기준 정렬 값(이 값보다 큰 형제들의 정렬값을 1씩 증가)
 * @param sortOrder 증가량(보통 1)
 * @return
 */
int plusChildSortOrder(ID parentOid, long sortOrder, int value);
```

**After**
```java
/**
 * {@code sortOrder} 보다 큰 모든 형제 노드의 {@code sortOrder}를
 * {@code value}만큼 증가시킨다.
 *
 * @param parentOid 대상 부모 노드 ID
 * @param sortOrder 기준 정렬 값(이 값보다 큰 형제들의 정렬값이 조정 대상)
 * @param value     증가량 (보통 {@code 1}, 감소 시 음수)
 * @return 영향을 받은 행 수 (0 이상)
 */
int plusChildSortOrder(ID parentOid, long sortOrder, int value);
```

**기대 효과**
- 잘못된 Javadoc으로 인한 호출 오류 차단.
- IDE의 Quick Documentation이 정확하게 표시됨.

---

### H-5. `CmSolidCacheRepository`의 가변 객체 `byte[]`를 ID 타입으로 사용

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmSolidCacheRepository.java` Line 15 |
| 카테고리 | 견고성 / 성능 / Modern Java |

**문제점**
- `CmSolidCacheRepository<D extends SolidCache.DTO> extends CmRepository<D, byte[]>` — ID 타입이 **`byte[]`**.
- `byte[]`는 가변 객체이며 equals/hashCode 비교에 비용이 크고, **Map key로 사용 시 매번 새 hashCode 계산**.
- 의도된 설계라면 ID는 해시/UUID 같은 불변 객체여야 함.
- 캐시 키 식별을 위해 `getByKey`, `getIdByKey`가 별도 존재하지만, `add`/`edit`/`remove`는 `byte[]` ID를 받아야 하는 모순.

**Before**
```java
public interface CmSolidCacheRepository<D extends SolidCache.DTO> extends CmRepository<D, byte[]> {

    byte[] getByKey(String key);

    byte[] getIdByKey(String key);

    void saveValue(byte[] cacheId, String key, byte[] valueBytes, long ttlMillis, String group);

    void removeByKey(String key);

    void removeByGroup(String group);

    int removeOldest(int limit);

    int removeExpiresAt(int limit);
}
```

**After (권장안: 키를 ID로 승격, 캐시 값과 ID 도메인 분리)**
```java
/**
 * 솔리드 캐시 저장소.
 *
 * <p>{@code cacheId}는 캐시 엔트리 식별자이며 불변 객체여야 한다.</p>
 *
 * @param <D> 캐시 엔트리 DTO (반드시 {@link SolidCache.DTO} 구현)
 */
public interface CmSolidCacheRepository<D extends SolidCache.DTO> extends CmRepository<D, CacheId> {

    /**
     * 키로 캐시 값을 조회한다.
     * @param key 캐시 키
     * @return 값 바이트 배열. 미존재 시 {@code null}.
     */
    byte[] getByKey(String key);

    /**
     * 키로 캐시 엔트리 ID를 조회한다.
     * @param key 캐시 키
     * @return 엔트리 ID. 미존재 시 {@code null}.
     */
    CacheId getIdByKey(String key);

    /**
     * 캐시 값을 저장한다.
     * @param cacheId 엔트리 ID (미발급 시 {@code null} 허용 — 구현체가 발급)
     * @param key 캐시 키
     * @param valueBytes 직렬화된 값
     * @param ttlMillis TTL (밀리초). {@code 0} 또는 음수 → 영구 저장 의미로 해석.
     * @param group 그룹명. {@code null} 허용.
     */
    void saveValue(CacheId cacheId, String key, byte[] valueBytes, long ttlMillis, String group);

    void removeByKey(String key);

    void removeByGroup(String group);

    /**
     * 가장 오래된 N건 삭제 (FIFO).
     * @param limit 삭제 상한. {@code <= 0}이면 0건 처리.
     */
    int removeOldest(int limit);

    /**
     * 만료된 항목 중 오래된 N건 삭제 (FIFO).
     * @param limit 삭제 상한. {@code <= 0}이면 0건 처리.
     */
    int removeExpiresAt(int limit);
}
```

여기에 `CacheId`를 다음과 같이 정의:

```java
// com.nowone.cm.persistence.CacheId
public final class CacheId implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String value;     // UUID 또는 base64 인코딩 값
    private final int hash;         // 캐시된 hashCode

    public CacheId(String value) {
        this.value = Objects.requireNonNull(value);
        this.hash = value.hashCode();
    }

    public static CacheId of(String value) { return new CacheId(value); }
    public static CacheId random()          { return new CacheId(UUID.randomUUID().toString()); }

    public String value() { return value; }

    @Override public boolean equals(Object o) {
        return (o instanceof CacheId other) && value.equals(other.value);
    }
    @Override public int hashCode() { return hash; }
    @Override public String toString() { return value; }
}
```

**기대 효과**
- 가변 객체 ID 사용으로 인한 equals/hashCode 비용 및 정합성 위험 제거.
- `Map<CacheId, byte[]>` 캐시 사용 가능.
- 의미가 명확한 도메인 타입 도입으로 가독성↑, 버그↓.

> **영향이 큰 변경**이므로 별도 작업으로 분리하여 `CmSolidCacheRepository2` 도입을 권장.

---

## 3. Medium Priority

### M-1. `addAll`의 트랜잭션/배치 정책 미명시

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmRepository.addAll(List<D> dtoList)` Line 35 |
| 카테고리 | 견고성 / 성능 |

**문제점**
- 수천~수만 건 INSERT 시 배치 처리가 안 되면 N번의 단건 INSERT 호출이 발생.
- 부분 실패(예: 100건 중 50건째 예외) 시 트랜잭션 정책 미명시.
- JPA 구현체(`AbstractJPAAdapter.addAll`)가 단순 `for` 루프로 `add`를 호출하는 패턴이라면, JDBC Batch가 비활성화된 경우 성능 저하.

**After**
```java
/**
 * 다건 일괄 등록.
 *
 * <p>구현체 권장 정책:</p>
 * <ul>
 *   <li>전체 DTO 리스트를 하나의 트랜잭션에서 처리한다.</li>
 *   <li>JPA 구현체는 {@code hibernate.jdbc.batch_size} 또는
 *       {@link org.hibernate.jpa.HibernateHints#HINT_BATCH} 힌트를 활용한다.</li>
 *   <li>실패 시 전체 롤백이 기본값이며, 부분 커밋이 필요하면 별도 {@code addInBatches} 사용.</li>
 * </ul>
 *
 * @param dtoList 등록할 DTO 리스트. {@code null} 또는 빈 리스트 허용.
 * @throws TransactionException 일괄 처리 중 실패한 경우
 */
void addAll(List<D> dtoList);
```

**기대 효과**
- 대량 등록 시 100배 이상 성능 향상 가능(JDBC Batch 활성 시).
- 정책 명세로 구현체 간 일관성 확보.

---

### M-2. `CmTreeRepository`의 `useYn`을 `String`으로 처리

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmTreeRepository.java` Lines 29, 37, 45 |
| 카테고리 | 견고성 / Modern Java |

**문제점**
- `useYn`은 사실상 Boolean(`"Y"`/`"N"`)인데 String으로 받아 컴파일 타임 검증이 안 됨.
- 호출부에서 오타(`"y"`, `"yes"`, `"1"`)로 인한 silent 버그 위험.
- 도메인 무관성을 위해 boolean/enum으로 변경 권장.

**Before**
```java
void changeSelfAndChildrenUseYn(ID oid, String useYn);

long countParentUseYn(ID oid, String useYn);

long countSelfAndChildrenUseYn(ID oid, String useYn);
```

**After**
```java
/**
 * 자기 자신과 모든 자손 노드의 사용여부를 일괄 변경한다.
 *
 * @param oid 대상 노드 ID
 * @param useYn 사용여부
 */
void changeSelfAndChildrenUseYn(ID oid, UseYn useYn);

long countParentUseYn(ID oid, UseYn useYn);

long countSelfAndChildrenUseYn(ID oid, UseYn useYn);
```

```java
// com.nowone.cm.persistence.UseYn
public enum UseYn {
    Y, N;

    public static UseYn of(String raw) {
        if (raw == null) return N;
        return "Y".equalsIgnoreCase(raw.trim()) ? Y : N;
    }

    public boolean isYes() { return this == Y; }
}
```

**기대 효과**
- 컴파일 타임 enum 검증으로 silent 버그 차단.
- 도메인 무관 표준 타입으로 다른 트리 Repository 재사용성↑.

---

### M-3. `updateChildrenPath`의 `Integer` (nullable) 사용

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmTreeRepository.java` Line 52 |
| 카테고리 | 가독성 / 성능 |

**문제점**
- `Integer depthOffset`은 null 가능성을 시사하지만 실제로는 항상 값이 전달되어야 함.
- 오토박싱/언박싱 비용, NPE 위험.

**Before**
```java
int updateChildrenPath(ID parentOid, Integer depthOffset);
```

**After**
```java
/**
 * 자식 노드들의 path(depth 차이)를 일괄 보정한다.
 *
 * @param parentOid 대상 부모 노드 ID
 * @param depthOffset depth 보정치 (양수: 깊어짐, 음수: 얕아짐, 0: 변화 없음)
 * @return 영향을 받은 행 수 (0 이상)
 */
int updateChildrenPath(ID parentOid, int depthOffset);
```

**기대 효과**
- 박싱 비용 제거, NPE 위험 제거.
- 의미를 `int`로 명시하여 null 정책이 “허용 안 함”으로 명확해짐.

---

### M-4. `saveValue`의 `ttlMillis` 정책 미명시

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmSolidCacheRepository.saveValue` Line 32 |
| 카테고리 | 견고성 |

**문제점**
- `ttlMillis`가 `0` 또는 음수일 때의 동작이 미정의.
- 영구 저장 vs 즉시 만료 vs IllegalArgumentException 등 구현체별 해석 가능.

**After**
```java
/**
 * 캐시 값을 저장한다.
 *
 * @param cacheId 엔트리 ID (신규 발급 시 {@code null})
 * @param key 캐시 키
 * @param valueBytes 직렬화된 값 바이트 배열
 * @param ttlMillis TTL (밀리초).
 *                 <ul>
 *                   <li>{@code > 0} → 지정 시간 후 만료</li>
 *                   <li>{@code 0} → 영구 저장</li>
 *                   <li>{@code < 0} → {@link IllegalArgumentException}</li>
 *                 </ul>
 * @param group 그룹명. {@code null} 허용.
 */
void saveValue(CacheId cacheId, String key, byte[] valueBytes, long ttlMillis, String group);
```

**기대 효과**
- 호출자-구현자 간 명세 일치, silent 버그 차단.

---

### M-5. `removeOldest`/`removeExpiresAt`의 `limit` 검증 정책 미명시

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmSolidCacheRepository.java` Lines 47, 54 |
| 카테고리 | 견고성 |

**문제점**
- `int limit`에 대한 0/음수 정책 미명시.
- limit이 매우 큰 경우(DB lock 장기화) 정책 미명시.

**After**
```java
/**
 * 가장 오래된 캐시 엔트리 {@code limit}건을 삭제한다 (FIFO).
 *
 * @param limit 삭제 상한. {@code <= 0} → 0건 처리 (no-op).
 *              {@link Integer#MAX_VALUE} 이하 권장.
 * @return 실제 삭제된 행 수 (0 이상)
 */
int removeOldest(int limit);

/**
 * 만료된 캐시 엔트리 중 오래된 것 {@code limit}건을 삭제한다.
 *
 * @param limit 삭제 상한. {@code <= 0} → 0건 처리 (no-op).
 * @return 실제 삭제된 행 수 (0 이상)
 */
int removeExpiresAt(int limit);
```

**기대 효과**
- 무효 입력 시 silent 0건 처리로 안전.
- 0건/전체 삭제 같은 경계 동작 명세화.

---

### M-6. REST 구현에서 `lockByOid`가 silent no-op

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeRestRepository.lockByOid` (now-cm-restclient-service) Lines 75–77 |
| 카테고리 | 안전성 / 신뢰성 |

**문제점**
```java
@Override
public void lockByOid(ID oid) {
    // do nothing - rest db lock을 걸 수 없다.
}
```
- 호출자가 락이 걸렸다고 오해할 위험. 분산 환경에서 **데이터 정합성 깨짐**을 야기.
- 인터페이스 Javadoc에는 `UnsupportedOperationException` 권장이 명시되어 있으나, REST 구현은 silent no-op 처리.

**Before**
```java
public abstract class AbstractTreeRestRepository<D, I, ID> extends AbstractRestRepository<D, I, ID>
        implements CmTreeRepository<D, ID> {
    ...
    @Override
    public void lockByOid(ID oid) {
        // do nothing - rest db lock을 걸 수 없다.
    }
}
```

**After**
```java
@Override
public void lockByOid(ID oid) {
    throw new UnsupportedOperationException(
        "REST adapter cannot provide pessimistic lock. " +
        "Use a JPA adapter or call within an external distributed lock (e.g. Redisson, DB advisory lock).");
}
```

추가로, 호출부에서 락 미보장 환경임을 알 수 있도록 인터페이스 Javadoc을 보강:
```java
/**
 * 트랜잭션 내에서 {@code oid}로 식별되는 노드에 배타 락을 시도한다.
 *
 * @apiNote REST 등 외부 서비스 어댑터는 락을 보장할 수 없으므로
 *          본 메서드 호출 시 {@link UnsupportedOperationException}을 던진다.
 *          호출자는 분산 락(Redis/Advisory Lock)을 별도 획득해야 한다.
 */
void lockByOid(ID oid);
```

**기대 효과**
- Silent 데이터 정합성 사고 방지.
- 호출자가 분산 락 보강 여부를 인지한 채로 호출 가능.

---

### M-7. 와일드카드 `? extends SolidCache.DTO` 사용으로 인한 제네릭 정보 손실

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractSolidCacheService.getSolidCacheRepository()` 시그니처 |
| 카테고리 | Modern Java / 타입 안전성 |

**문제점**
```java
protected abstract CmSolidCacheRepository<? extends SolidCache.DTO> getSolidCacheRepository();
```
- 와일드카드를 반환 타입으로 사용하면, 구현 클래스에서 캐시 ID 타입을 잃어버려 `byte[]`/`CacheId` 분리 리팩토링 시 깨질 수 있음.
- 호출부에서 캐시 ID를 다룰 수 없어 캐시 키 충돌/중복 검사 어려움.

**After**
```java
protected abstract <D extends SolidCache.DTO> CmSolidCacheRepository<D> getSolidCacheRepository();
```

또는 더 안전하게:
```java
protected abstract CmSolidCacheRepository<? extends SolidCache.DTO> getSolidCacheRepository();

// 별도 ID-aware 메서드 추가
protected abstract Object resolveCacheId(String key);
```

**기대 효과**
- 리팩토링 시 와일드카드 캡처 회피.
- 캐시 키-ID 매핑 로직이 명시화되어 보안/디버깅 시 용이.

---

## 4. Low Priority

### L-1. `CmSolidCacheRepository` 전반 Javadoc 부재

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmSolidCacheRepository.java` 전체 |
| 카테고리 | 가독성 |

**문제점**
- 8개 메서드 중 Javadoc이 있는 메서드는 1개뿐 (`getByKey`).
- 캐시 저장소는 특히 동시성/만료 정책 등 명세가 중요.

**After** — 본 보고서의 H-5/M-4/M-5 예시 참고, 모든 메서드에 Javadoc 추가.

---

### L-2. `@NonNull`/`@Nullable` 어노테이션 미사용

| 항목 | 내용 |
| --- | --- |
| 대상 | 전체 인터페이스 |
| 카테고리 | Null Safety |

**문제점**
- JDK 25 환경이지만 인터페이스 파라미터/반환값에 null 허용 여부가 코드에 드러나 있지 않음.
- JSpecify, NullAway 같은 정적 분석 도구 도입 시 효과 미미.

**After** — `org.jspecify.annotations` 도입:
```java
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public interface CmRepository<D extends @NonNull Object, ID extends @NonNull Object> {

    @Nullable
    D get(@NonNull ID id);  // 또는 Optional<D>

    @NonNull
    D add(@NonNull D dto);

    @NonNull
    PageResult<D> listWithPage(@NonNull SearchParam sp);
}
```

**기대 효과**
- 빌드 단계에서 null 안전성 검증.
- IDE 자동완성/Quick Fix 정확도 향상.

---

### L-3. 제네릭 명명 컨벤션(D, ID) 검토

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmRepository<D, ID>`, `CmTreeRepository<D, ID>` |
| 카테고리 | 가독성 |

**문제점**
- 본 프로젝트는 매뉴얼에서 DTO=`D`, Entity=`E`, PK=`ID`를 사용 (Line 322~335).
- 그러나 인터페이스는 `D, ID`만 있어 Entity가 드러나지 않음. **Domain/DTO 변환 추상화**(H-5에서 ID를 `CacheId`로 바꾸는 것과 같은 진보)을 위해 E의 도입 검토 필요.

**참고안**
```java
// 현재: DTO와 ID만 표현
public interface CmRepository<D, ID> { ... }

// 보강안: Entity 슬롯은 명시하지 않고 기존 유지 (코드 호환)
// 향후 확장 시: ReadOnlyRepository<D, ID> + WriteRepository<D, ID> 분리 검토
```

**기대 효과**
- 인터페이스의 책임 범위가 명시적이며, 향후 ReadOnly/Write 분리 같은 진보된 리팩토링의 발판이 됨.

---

## 5. 종합 권고 우선순위 로드맵

> **작업 진행 시 AGENTS.md 규칙 적용**: 본 보고서에서 제안한 개선은 모두 "소스 수정"에 해당하므로, 작업지시자 승인 후 이슈 등록 → `local/task{N}` 브랜치 → 수행계획서 → 구현 단계로 진행해야 합니다.

### Phase 1 — 문서 정합성 (즉시, 1 PR)
- H-2: `remove` 시그니처 매뉴얼/코드 정합
- L-1: `CmSolidCacheRepository` Javadoc 보강

### Phase 2 — API 명세 강화 (중기, 1~2 PR)
- H-1: `CmRepository` 전 메서드 Javadoc 보강
- H-4: `CmTreeRepository.plusChildSortOrder` Javadoc 오기 수정
- M-3: `Integer` → `int`
- L-2: `@NonNull`/`@Nullable` 도입 (한 단계씩)

### Phase 3 — Null Safety 진화 (중장기)
- H-3: `Optional` 반환 신규 인터페이스(`CmRepository2`) 도입, default method로 하위 호환
- M-2: `useYn` enum 도입

### Phase 4 — 도메인 모델 진화 (장기, 영향 검토 후)
- H-5: `CacheId` 도입, `CmSolidCacheRepository2` 분리
- M-1: `addAll` 배치 정책 명세 + JPA 어댑터 Batch Hint 적용
- M-6: REST `lockByOid` 명시적 예외

---

## 6. 부록 — 인터페이스 ↔ 매뉴얼 정합성 매트릭스

| 인터페이스 메서드 | 매뉴얼 표기 | 코드 | 정합성 |
| --- | --- | --- | --- |
| `isExist(ID id)` | ✅ `boolean` 반환 | (인터페이스에 없음) | ❌ 매뉴얼에만 존재 |
| `get(ID id)` | ✅ `D` | `D get(ID id)` | ✅ |
| `save(D dto)` | ✅ `D` | (인터페이스에 없음) | ❌ 매뉴얼에만 존재 |
| `add(D dto)` | ✅ `D` | `D add(D dto)` | ✅ |
| `edit(D dto)` | ✅ `D` | `D edit(D dto)` | ✅ |
| `remove(ID id)` | ✅ `ID` | `D remove(D dto)` | ❌ **불일치(H-2)** |
| `list(SearchParam)` | ✅ `List<D>` | `List<D> list(SearchParam sp)` | ✅ |
| `listWithPage(SearchParam)` | ✅ `PageResult<D>` | `PageResult<D> listWithPage(SearchParam sp)` | ✅ |
| `getFirst(SearchParam)` | ✅ `D` | `D getFirst(SearchParam sp)` | ✅ |
| `count(SearchParam)` | ✅ `Long` | `long count(SearchParam sp)` | ✅ |
| `countAll()` | ✅ `Long` | `long countAll()` | ✅ |
| `addAll(List<D>)` | ✅ `void` | `void addAll(List<D> dtoList)` | ✅ |

> **시사점**: 매뉴얼에는 `isExist`, `save`가 존재하지만 인터페이스에는 없습니다. 신규 도메인 Repository를 매뉴얼만 보고 구현하면 컴파일 실패. Phase 1에서 함께 정합성 보강 권장.

---

## 7. 마무리

`now-cm-repository`는 단순한 3개 인터페이스 모듈이지만, **9개 도메인의 모든 Repository 진입점**이라는 점에서 영향이 매우 큰 표준 명세입니다. 본 보고서에서 제안한 개선안은 다음 두 축을 중심으로 구성됩니다:

1. **명세 품질(가독성·문서화)** — Javadoc, 매뉴얼 정합, `@NonNull`/`@Nullable` 도입
2. **도메인 모델 현대화(Modern Java)** — `Optional`, `CacheId`, `UseYn` enum, `int` 일관성

시그니처를 변경하는 모든 Phase 3·4 작업은 **호환성 유지 전략**(default method, 신규 인터페이스 분리)을 통해 점진적으로 진행해야 하며, 작업지시자 승인 후 별도 이슈/브랜치/계획서 절차(AGENTS.md §타스크 번호 관리)를 거쳐야 합니다.
