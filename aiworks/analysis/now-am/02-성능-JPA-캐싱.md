# 02. 성능 / JPA / 캐싱 / 비동기 (Performance & Efficiency)

> **대상**: `now-am` JPA 어댑터·서비스 구현체·이벤트 리스너·inter 서비스·GraphQL controller
> **발견**: 총 **21건** (High 4 / Medium 7 / Low 10)

---

## HIGH

### H-1. 개별 INSERT 루프 — `DefaultAmPermHashListService.addList`

| 항목 | 내용 |
|---|---|
| 파일 | `now-am-service-default/.../impl/DefaultAmPermHashListService.java:86–105` |
| 검증 | ✅ 직접 확인: line 86–105 `addList` 메서드, for 루프 안 `add(dto)` 호출 |

**Before (현재)**

```java
public void addList(String hashOid, String compOid, List<String> permList) {
    if (hashOid == null || permList == null) return;
    long curTime = DateUtil.currentTime();
    for (String permOid : permList) {           // ← N회 반복
        AmPermHashList.DTO dto = AmPermHashList.DTO.builder()
                .oid(newOid())
                .compOid(compOid)
                .hashOid(hashOid)
                .permOid(permOid)
                .insertTime(curTime)
                .build();
        add(dto);                                 // ← 건당 INSERT 1 + 이벤트 1
    }
}
```

**영향**
- 권한 N개당 **N회 INSERT + N회 이벤트 발행**
- 권한 세트당 최소 **N+1 쿼리**(insert ×N + count 등)
- `AmPermHashService.save()` 및 `DefaultAmEntityHashService.processPermList()` 경유 시 누적 가중
- 대량 권한 부여 시 트랜잭션 내 쿼리 수 선형 폭증

**After (Batch Insert + 단일 이벤트)**

```java
@Override
@Transactional
public void addList(String hashOid, String compOid, List<String> permList) {
    if (hashOid == null || permList == null || permList.isEmpty()) return;

    long curTime = DateUtil.currentTime();
    List<AmPermHashList.DTO> batch = permList.stream()
            .map(permOid -> AmPermHashList.DTO.builder()
                    .oid(newOid())
                    .compOid(compOid)
                    .hashOid(hashOid)
                    .permOid(permOid)
                    .insertTime(curTime)
                    .build())
            .toList();

    addAll(batch);                                // ← saveAll (JPA batch)
    eventPublisher.publish(new AmPermHashList.Event(Event.ADD, batch));  // ← 단일 이벤트
}
```

JpaRepository `saveAll(Iterable)`은 Hibernate의 `hibernate.jdbc.batch_size` 설정에 따라 batch INSERT로 동작.

**build.gradle.kts 추가**
```kotlin
spring.jpa.properties.hibernate.jdbc.batch_size=50
spring.jpa.properties.hibernate.order_inserts=true
```

**기대 효과**: 100건 권한 부여 시 INSERT 100회 → 2~3회로 감소, 이벤트 발행도 100 → 1.

---

### H-2. `AmPermJPAdapterRepository.listPermAll` — lazy-init 가드 오류

| 항목 | 내용 |
|---|---|
| 파일 | `now-am-persistence-jpa/.../AmPermJPAdapterRepository.java:289–299` |
| 문제 | `if (permListUserQuery == null)` 검사로 `permListAllQuery` 필드를 초기화 → 잘못된 필드 검사 |

**Before (가드 오류)**

```java
public List<String> listPermAll(...) {
    if (permListUserQuery == null) {                    // ← 잘못된 필드
        permListAllQuery = permListQuery.replace(...);  // ← 다른 필드 할당
    }
    return entityManager.createNativeQuery(permListAllQuery)  // null일 수 있음
                          .getResultList();
}
```

**영향**
- `listPermByUser()`가 먼저 호출되어 `permListUserQuery != null`이 되면, 이후 `listPermAll()`은 초기화 블록 건너뛰고 **null 쿼리로 실행 → 예외 발생**
- public 필드 동기화 없는 lazy 초기화로 멀티스레드 경합 위험

**After (생성자 사전 초기화)**

```java
private final String permListUserQuery;
private final String permListAllQuery;

public AmPermJPAdapterRepository(...) {
    super(...);
    this.permListUserQuery = permListQuery.replace(USER_PLACEHOLDER, "");
    this.permListAllQuery = permListQuery.replace(USER_PLACEHOLDER, "");  // 또는 별도 SQL
}

public List<String> listPermByUser(String userOid) {
    return entityManager.createNativeQuery(permListUserQuery)
                          .setParameter("userOid", userOid)
                          .getResultList();
}

public List<String> listPermAll() {
    return entityManager.createNativeQuery(permListAllQuery).getResultList();
}
```

**동일 계열**: `AmRoleJPAdapterRepository.java:232–242` — `roleListAllQuery` 필드 선언만 되고 미사용 (dead field, 함께 정리).

**기대 효과**: 잠재 런타임 NPE/예외 제거, 멀티스레드 안전.

---

### H-3. `DefaultAmAccessChecker.check()` — 매 요청 비캐시 DB 조회 + O(n·m)

| 항목 | 내용 |
|---|---|
| 파일 | `now-am-inter-default/.../impl/DefaultAmAccessChecker.java:42–79` |
| 검증 | ✅ 직접 확인: line 42–79 `check()` 전체 |
| 문제 | 모든 인가 검사마다 resource 조회(매 요청 DB) + hash perm 조회(매 요청 DB, 캐시 없음) + `List.contains` O(n·m) |

**Before (현재)**

```java
public boolean check(String compOid, String userOid, String requestPath) {
    if (StringCheck.isEmpty(userOid) || StringCheck.isEmpty(requestPath)) return false;

    AmResource.DTO resource = amResourceService.getByResUrl(compOid, clientOid, requestPath);  // ① 매 요청 DB
    if (resource == null) return true;
    if (!CmConst.ItemStatus.ENABLED.equals(resource.getItemStatus())) return false;

    String permHashOid = resource.getPermHashOid();
    if (StringCheck.isEmpty(permHashOid, true)) return true;

    List<String> userPerms = amModelInterService.listPerms(compOid, userOid);          // ② 캐시됨
    if (userPerms == null || userPerms.isEmpty()) return false;

    List<String> resourcePerms = amPermHashService.listPerms(permHashOid);             // ③ 매 요청 DB (캐시 없음)
    if (resourcePerms == null || resourcePerms.isEmpty()) return false;

    for (String perm : userPerms) {                                                    // ④ O(n·m)
        if (resourcePerms.contains(perm)) return true;
    }
    return false;
}
```

**영향**
- ①②③ 중 ①③이 매 요청 DB 조회 → QPS = DB QPS (캐시 효과 50%만)
- `List.contains`는 ArrayList 선형 탐색 → 권한 100개, user perm 50개일 때 5000번 비교

**After (캐싱 + HashSet)**

```java
// 1) Resource → permHashOid 매핑 캐시 추가
@Cacheable(value = "amResourceByPath", key = "#compOid + ':' + #clientOid + ':' + #requestPath")
public AmResource.DTO getByResUrl(String compOid, String clientOid, String requestPath) { ... }

// 2) permHashOid → perm 목록 캐시 (AmPermHashService.listPerms)
@Cacheable(value = "amPermListByHash", key = "#permHashOid")
public List<String> listPerms(String permHashOid) { ... }

// 3) check() O(n+m)
public boolean check(String compOid, String userOid, String requestPath) {
    if (StringCheck.isEmpty(userOid) || StringCheck.isEmpty(requestPath)) return false;

    AmResource.DTO resource = amResourceService.getByResUrl(compOid, clientOid, requestPath);
    if (resource == null) return true;
    if (!CmConst.ItemStatus.ENABLED.equals(resource.getItemStatus())) return false;

    String permHashOid = resource.getPermHashOid();
    if (StringCheck.isEmpty(permHashOid, true)) return true;

    Set<String> userPermSet = Set.copyOf(amModelInterService.listPerms(compOid, userOid));
    if (userPermSet.isEmpty()) return false;

    Set<String> resourcePermSet = Set.copyOf(amPermHashService.listPerms(permHashOid));
    if (resourcePermSet.isEmpty()) return false;

    userPermSet.retainAll(resourcePermSet);     // O(min(n,m))
    return !userPermSet.isEmpty();
}
```

**기대 효과**: 매 요청 2쿼리 → 캐시 적중 시 0쿼리, 비교 O(n·m) → O(min(n,m)), 인가 응답 시간 50~90% 단축.

---

### H-4. `AmPermSubjectCond` add/remove 시 추가 조회 + dirty-checking 의존

| 항목 | 내용 |
|---|---|
| 파일 | `now-am-persistence-jpa/.../AmPermSubjectCondJPAdapterRepository.java:205–260` |

**Before (현재)**

```java
@Override
public DTO add(DTO dto) {
    DTO savedDTO = super.add(dto);
    Optional<AmPermSubjectEntity> otp = permSubjectJpaRepository.findById(permSubjectOid);  // ← 추가 SELECT
    otp.ifPresent(e -> { e.setSubjectName(...); });                                          // ← dirty-checking 의존
    return savedDTO;
}
```

**영향**: cond 1건당 INSERT + SELECT + (remove 시 getFirstEntity 추가 SELECT). `DefaultAmPermSubjectService.addCond/removeCond`가 다시 count/edit를 호출해 **누적 쿼리 3~4배**.

**After (단일 트랜잭션 내 일괄 처리 + 명시적 save)**

```java
@Override
@Transactional
public DTO add(DTO dto) {
    DTO savedDTO = super.add(dto);

    AmPermSubjectEntity target = permSubjectJpaRepository.findById(dto.getPermSubjectOid())
            .orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));
    target.setSubjectName(dto.getCondName());
    permSubjectJpaRepository.save(target);     // 명시적 save

    return savedDTO;
}
```

**기대 효과**: 동일 결과 보장하면서 의도 명확화, dirty-checking 의존 제거.

---

## MEDIUM

### M-1. `@ManyToOne` 기본 EAGER + `getFetchJoin` 항상 INNER fetch

| 파일 | 라인 | 내용 |
|---|---|---|
| `AmRoleSubjectEntity.java` | 64–66 | `@ManyToOne amRole` (EAGER) — DTO 변환 미사용 → 불필요 조인 |
| `AmRolePermEntity.java` | 57–68 | `@ManyToOne` |
| `AmPermHashListEntity.java` | 62–64 | 동일 |
| `AmRolePermJPAdapterRepository.java` | 86–92 | `getFetchJoin`이 searchParam 무시, 항상 `amPerm` INNER join 강제 |
| `AmPermHashListJPAdapterRepository.java` | 85–93 | 동일 |

**영향**: `DefaultAmPermHashService.listPerms()`는 `permOid`만 읽는데도 INNER join 강제 → 불필요 조인/스캔. `Attribute void` 등 perm 미연결 row가 필터링될 수 있어 **의미 변경 위험**.

**개선**: `fetch = FetchType.LAZY` + 필요한 조회에만 `@EntityGraph`.

```java
// Before
@ManyToOne
@JoinColumn(name = "am_role_oid")
private AmRoleEntity amRole;                          // EAGER

// After
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "am_role_oid")
private AmRoleEntity amRole;

// 필요한 조회에서만 fetch
@EntityGraph(attributePaths = {"amRole"})
List<AmRoleSubjectEntity> findBySubjectOid(String oid);
```

---

### M-2. 동일 조건 2회 분리 조회 (USER/GROUP)

| 파일 | 라인 |
|---|---|
| `now-am-service-default/.../impl/DefaultAmRoleSubjectService.java` | 164–204 |

**Before**

```java
SearchParam roleUserSp = ...;
SearchParam roleGroupSp = ...;
List<AmRoleSubject.DTO> users = this.list(roleUserSp);      // ①
List<AmRoleSubject.DTO> groups = this.list(roleGroupSp);    // ②
```

`AmRolePermEventListener.resolveAffectedUserOids()`(line 112)에서 **RolePerm 이벤트마다** 호출 → 이벤트 폭주 시 DB 부하.

**After (단일 IN 조회)**

```java
SearchParam sp = ...addColumn("subjectType", List.of(AmConst.SubjectType.USER, AmConst.SubjectType.GROUP));
List<AmRoleSubject.DTO> all = this.list(sp);
```

---

### M-3. count + edit + 이벤트 3중 연산

| 파일 | 라인 |
|---|---|
| `now-am-service-default/.../impl/DefaultAmPermSubjectService.java` | 103–157 |

**Before (현재 흐름)**

```java
addCond() → amPermSubjectCondService.add() → updateCondCount() {
    count → edit() → event                       // ① INSERT ② COUNT ③ UPDATE ④ EVENT
} → event                                          // ⑤ EVENT
```

cond 1건 add에 INSERT + COUNT + UPDATE + 이벤트 2건.

**After (카운트 증분 원자 UPDATE + 이벤트 단일화)**

```java
// JPQL 벌크 업데이트 (1쿼리)
@Modifying
@Query("UPDATE AmPermSubjectEntity e SET e.condCount = e.condCount + 1 WHERE e.oid = :oid")
int incrementCondCount(@Param("oid") String oid);

// 서비스에서 이벤트 1회만
eventPublisher.publish(new AmPermSubject.Event(Event.COND_ADD, dto));
```

---

### M-4. 캐시 무효화가 매 변경마다 전체 clear

| 파일 | 라인 |
|---|---|
| `AmRoleEventListener.java` | 67–71 |
| `AmPermEventListener.java` | 67–70 |
| `AmResourceEventListener.java` | 86–99 (dead branch 포함) |
| `AmPermSubjectEventListener.java` | 49–54 |
| `AmPermSubjectCondEventListener.java` | 44–49 |

**영향**: 역할/권한/리소스 1건 변경에도 전체 사용자 캐시 소거 → **캐시 미스 폭풍(thundering herd)**, DB 재조회 급증.

**개선**: 01-H-6과 동일하게 영향 받은 사용자 OID를 역산하여 해당 사용자 캐시만 purge.

---

### M-5. AFTER_COMMIT + @Async 무효화의 stale window

| 항목 | 내용 |
|---|---|
| 대상 | 전 이벤트 리스너 (`@Async` + `@Transactional(REQUIRES_NEW)` + `@TransactionalEventListener(AFTER_COMMIT)`) |

**영향**:
- 커밋 직후 비동기 스레드가 무효화 완료 전 동시 읽기가 stale 값으로 재적재 가능
- `addList` N건 각각 이벤트 → 비동기 태스크 N개 스폰(스레드 풀 포화 위험)

**개선**:
- 무효화를 커밋 트랜잭션 내 동기 처리, 또는
- 배치 이벤트 결합 (`RoleChangeBatchEvent` 단일 발행 → 1건 무효화), 또는
- 버전/토큰 기반 무효화 (e.g., `version++` 키 비교)

---

### M-6. 캐시 키의 사용자별 무한 성장 가능성

| 파일 | 라인 |
|---|---|
| `DefaultAmModelInterService.java` | 60, 82, 104 |

키가 `...:userOid`로 사용자 수에 비례. `DefaultCmCache`는 `maximumSize=1000`, `expireAfterWrite=60s`로 상한 있으나, active user > 1000이면 eviction 빈번.

**개선**: 캐시 사이즈/TTL 명시, 이벤트 이력 테이블 무한 증가 방지(보존 정책).

---

### M-7. `@Async` 태스크 풀 부하

`addList` N건이 각각 `@Async` 리스너 1개를 스폰 → N=100일 때 100 태스크.

**개선**: H-1과 결합하여 batch 이벤트 1건만 발행, 1개의 비동기 태스크에서 N건 일괄 무효화.

---

## LOW

### L-1. `permList.remove(permOid)` — 불변 리스트 예외 가능

| 파일 | 라인 |
|---|---|
| `DefaultAmEntityHashService.java` | 208–210 |

**Before**

```java
List<String> newList = new ArrayList<>(permList);
newList.remove(permOid);    // O(n) 제거
```

`permList`가 불변 리스트(`List.of()` 등)일 경우 `UnsupportedOperationException`. 호출자 패턴이 ArrayList라면 안전하지만 방어적 코드 필요.

**개선**: `newList.removeIf(permOid::equals);` 또는 명시적 가드.

---

### L-2. `permList.addAll(savedPermList)` — 입력 리스트 in-place mutation

| 파일 | 라인 |
|---|---|
| `DefaultAmEntityHashService.java` | 188 |

**Before**

```java
List<String> savedPermList = amPermHashService.listPerms(...);
permList.addAll(savedPermList);     // ← 입력 변형 (호출자 부작용)
```

**개선**: 방어적 복사.

```java
List<String> merged = new ArrayList<>(permList);
merged.addAll(savedPermList);
```

---

### L-3. Dead code — `builder.oid(oid).build()` 결과 폐기

| 파일 | 라인 |
|---|---|
| `DefaultAmPermSubjectService.java` | 65 |

**개선**: 삭제.

---

### L-4. Dead dependency — `amPermService` 미사용

| 파일 | 라인 |
|---|---|
| `DefaultAmCacheInvalidationService.java` | 31, 42 |

`amPermService` 주입 후 어디서도 사용하지 않음.

**개선**: 주입 제거.

---

### L-5. 빈 무효화 구현 — `AmPermHashListEventListener.invalidateCache`

| 파일 | 라인 |
|---|---|
| `AmPermHashListEventListener.java` | 67 |

`invalidateCache()` 빈 구현 → hash list 변경 시 메뉴 캐시 stale 가능.

**개선**: 명시적 무효화 로직 구현, 또는 무효화 불필요 시 주석/문서화.

---

### L-6. 동기화 없는 lazy field 초기화

| 파일 | 라인 |
|---|---|
| `AmRoleJPAdapterRepository.java` | 234 |

`roleListAllQuery` 미사용 dead field, lazy 초기화 경합 위험.

**개선**: H-2와 동일하게 사전 초기화 또는 완전 삭제.

---

### L-7. 중복 블록 — `insertUser` 2회

| 파일 | 라인 |
|---|---|
| `AmPermSubjectJPAdapterRepository.java` | 205–207 |

**개선**: 공통 메서드 추출.

---

### L-8. Dead code — `getSubjectType` / `removeSubjectType` 미사용

| 파일 | 라인 |
|---|---|
| `AmRoleSubjectJPAdapterRepository.java` | 182–209 |

**개선**: 사용처 확인 후 삭제 또는 `@Deprecated` 표시.

---

### L-9. `@Transactional(readOnly=true)` 부재

| 파일 | 라인 |
|---|---|
| `AbstractCmService.java` | 44–52 |

`get`/`getFirst`에 `@Transactional(readOnly=true)` 없음. 리포지토리 위임에 의존.

**개선**: 상위 추상 서비스의 조회 메서드에 readOnly 적용.

---

### L-10. `@TransactionalEventListener` 페이즈 부적절 가능성

일부 리스너는 `AFTER_COMMIT`이 아닌 `AFTER_COMPLETION`이 더 적절할 수 있음(롤백 시에도 무효화 필요 케이스). 도메인별 검토 필요.

---

## 카테고리별 통계

| 카테고리 | High | Medium | Low | 합계 |
|---|---|---|---|---|
| A. JPA/DB 성능 | 4 | 3 | 6 | **13** |
| B. 캐싱 | 0 | 2 | 2 | **4** |
| C. 비동기/병렬 | 0 | 1 | 1 | **2** |
| D. 리소스 누수 | 0 | 1 | 0 | **1** |
| E. 객체 생성/반복 | 0 | 0 | 1 | **1** |
| **합계** | **4** | **7** | **10** | **21** |

> D(리소스 누수)는 서비스 레이어에서 `InputStream/ResultSet/HttpClient` 직접 개방 코드가 없어 심각 이슈 없음 (rest 어댑터는 주입된 `RestClient` 사용). 유일한 누수성 위험은 캐시 키 성장 / async 태스크 큐.

---

## N+1 위험 Hot Spot 상위 5

| 순위 | 위치 | 위험 |
|---|---|---|
| 1 | `DefaultAmPermHashListService.addList()` (86–105) | 권한 N건당 개별 INSERT + 이벤트 N건 |
| 2 | `DefaultAmAccessChecker.check()` (42–79) | 인가 요청마다 resource + hash perm 조회 2쿼리 + O(n·m) |
| 3 | `AmPermSubjectCondJPAdapterRepository.add/remove` (212, 234, 250) | 건당 `findById`/`getFirstEntity` 추가 조회 |
| 4 | `DefaultAmRoleSubjectService.listUserOidsByRoleOid()` (168–203) | RolePerm 이벤트마다 USER/GROUP 2회 분리 조회 |
| 5 | `AmRoleSubjectEntity.amRole` EAGER / `getFetchJoin` 강제 INNER | 목록 조회 시 row당 불필요 조인, N+1 잠재 |

---

## 종합

- **가장 시급**: 권한 부여 시 건별 INSERT 루프(A/Bulk)와 `AmPermJPAdapterRepository.listPermAll`의 가드 오류, `DefaultAmAccessChecker` 비캐시 조회
- **캐시 인프라**: 구조적으로 잘 도입(per-user TTL + 이벤트 무효화), 단 무효화는 대부분 전체 clear → 정밀화 필요
- **이벤트/비동기**: `@Async` + `@TransactionalEventListener` 적용은 양호, 배치 이벤트 결합 필요
