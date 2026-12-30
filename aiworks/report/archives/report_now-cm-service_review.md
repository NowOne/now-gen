# now-cm-service 코드 리뷰 및 리팩토링 제안서

| 항목 | 값 |
| --- | --- |
| 대상 모듈 | `now-cm/now-cm-service` |
| 분석 대상 | 인터페이스 9 / 추상 클래스 4 / 구현체 2 (총 15개 Java 파일) |
| 분석 범위 | 가독성·성능·Modern Java·예외처리·Null Safety |
| 보고서 작성일 | 2026-10-05 |

> 본 보고서는 **read-only 분석**이며 소스 수정은 포함하지 않습니다. 모든 권고안은 작업지시자 승인 후 별도 작업으로 진행해야 합니다.

---

## 0. 분석 요약 (TL;DR)

| # | 제목 | 심각도 | 카테고리 |
| -- | --- | --- | --- |
| H-1 | `AbstractSolidCacheService.saveValue` Race Condition 위험 | High | 동시성 |
| H-2 | `AbstractTreeService.lockParentScope` dead code | High | 가독성/오류 |
| H-3 | `AbstractTreeService.processChangeParentOrder` N+1 + 트랜잭션 미지정 | High | 성능/견고성 |
| H-4 | `AbstractTreeService.processAdd` N+1 (부모/막자식 조회 다수) | High | 성능 |
| H-5 | `AbstractSolidCacheService` silent return 정책 일관성 부재 | High | 견고성 |
| H-6 | `AbstractSolidCacheService.add` `@SuppressWarnings("unchecked")` 남용 | High | 타입 안전성 |
| H-7 | `AbstractSolidCacheService.remove(String)`의 builder 직접 사용 | High | 캡슐화 |
| H-8 | `AbstractTreeService.processRemove` `@TODO` 미완성 주석 | High | 완성도 |
| H-9 | `CmTreeService.changeUseYn`의 `String useYn` 타입 | High | Modern Java |
| H-10 | `CmSolidCacheService` 메서드 시그니처 일관성/책임 모호 | High | 가독성 |
| M-1 | `AbstractCmService` read 메서드에 `@Transactional(readOnly = true)` 미적용 | Medium | 성능/DB |
| M-2 | `AbstractCmService.idGenerator` `final` 부재 | Medium | 불변성 |
| M-3 | `AbstractErrorMsgService.containsErrorCode` List → Set | Medium | 성능 |
| M-4 | `AbstractSolidCacheService.getSolidCacheRepository` 명명 일관성 | Medium | 가독성 |
| M-5 | `AbstractTreeService.getTreeRepository` 다운캐스팅 | Medium | 타입 안전성 |
| M-6 | `AbstractTreeService.isDescendant` 경계 조건 검증 | Medium | 정확성 |
| M-7 | `AbstractSolidCacheService.add` `0L` → `null` 변환 정책 미명시 | Medium | 명세 |
| M-8 | `AbstractTreeService.processAdd` 락 미보장 | Medium | 동시성 |
| M-9 | `AbstractErrorMsgService` 매직 스트링 디폴트 코드 | Medium | 유지보수성 |
| M-10 | `LogDataService.LOGIN_HISTORY` 인터페이스 상수 안티패턴 | Medium | 설계 |
| M-11 | `CmAccessChecker.check` 파라미터 순서/명명 명확성 부족 | Medium | 가독성 |
| M-12 | `AbstractErrorMsgService.isSimple` `equalsIgnoreCase` 매번 호출 | Medium | 성능(미세) |
| L-1 | `CmService`/`ReadService` 메서드 Javadoc 부재 | Low | 가독성 |
| L-2 | `AbstractCmService.newOid` Javadoc 부재 | Low | 가독성 |
| L-3 | `DefaultNoticeService` 스텁 표시 부재 | Low | 명세 |
| L-4 | `AbstractTreeService` 클래스 454줄 — 단일 책임 원칙 위배 | Low | 설계 |
| L-5 | `AbstractErrorMsgService.parseToList` 분리 가능 | Low | 가독성 |
| L-6 | `@NonNull`/`@Nullable` 어노테이션 미사용 | Low | Null Safety |

---

## 1. 대상 모듈 현황

### 1.1 모듈 위치

```
now-cm/now-cm-service/src/main/java/com/nowone/cm/service/
├── CmAccessChecker.java         (interface)
├── CmService.java               (interface)
├── CmSolidCacheService.java     (interface)
├── CmTreeService.java           (interface)
├── ErrorMsgService.java         (interface)
├── LogDataService.java          (interface)
├── LoggedInfoService.java       (interface)
├── NoticeService.java           (interface)
├── ReadService.java             (interface)
├── abst/
│   ├── AbstractCmService.java          (98 lines)
│   ├── AbstractErrorMsgService.java    (120 lines)
│   ├── AbstractSolidCacheService.java  (157 lines)
│   └── AbstractTreeService.java        (454 lines) ← 핵심 트리 비즈니스 로직
└── impl/
    ├── DefaultErrorMsgService.java     (16 lines)
    └── DefaultNoticeService.java       (19 lines)
```

### 1.2 계층 구조

```
[Service Interface]
       │
       ▼
[Abstract Service] ← 트랜잭션/공통 로직
       │
       ▼
[Domain Service 구현체 (각 도메인 now-*-service-default)]
```

본 모듈은 `now-cm-repository`를 의존성으로 가지며, 9개 도메인(am/cms/corp/ct/flm/hr/login/share/sync)의 모든 Service 진입점입니다.

---

## 2. High Priority

### H-1. `AbstractSolidCacheService.saveValue` Race Condition 위험

| 항목 | 내용 |
| --- | --- |
| 대상 | `com.nowone.cm.service.abst.AbstractSolidCacheService` Lines 95–115 (`saveValue(String, String, Long, String)`) |
| 카테고리 | 동시성 / 정합성 |

**문제점**
```java
// 데이터 있는지 검사
byte[] cacheId = getSolidCacheRepository().getByKey(key);

if (cacheId == null) {
    cacheId = getNewCacheId();
}

getSolidCacheRepository().saveValue(cacheId, key, toBytes(value), ttlMillis, group);
```
- **읽기 → 분기 → 쓰기** 사이에 락이 없음.
- 두 요청이 동시에 같은 `key`로 INSERT 시도 시 **중복 row** 생성 가능.
- `key`에 대한 unique 제약이 구현체 측 DB에 없다면 정합성 깨짐.

**After (정책 명세 + UPSERT 권장안)**
```java
/**
 * 캐시 값을 저장한다 (upsert).
 *
 * <p>동시 요청에 대한 정책:</p>
 * <ul>
 *   <li>key 충돌 시 마지막 저장값으로 덮어쓰기 (last-writer-wins)</li>
 *   <li>엄격한 동시성 보장이 필요하면
 *       {@link #saveValueIfAbsent(String, String, Long, String)} 사용</li>
 * </ul>
 *
 * @param key 캐시 키 (null 불가)
 * @param value 저장 값 (null 허용)
 * @param ttlMillis TTL (0 또는 음수 시 IllegalArgumentException)
 * @param group 그룹명 (null 시 "COMMON")
 */
@Override
@Transactional
public void saveValue(String key, String value, Long ttlMillis, String group) {
    requireNonNull(key, "key");
    if (ttlMillis != null && ttlMillis < 0) {
        throw new IllegalArgumentException("ttlMillis must be >= 0");
    }

    String groupOrDefault = (group == null) ? "COMMON" : group;
    byte[] cacheId = getNewCacheId(); // 매번 신규 ID (DB 측 UPSERT로 처리)

    getSolidCacheRepository().saveValue(cacheId, key, toBytes(value), ttlMillis, groupOrDefault);
}
```
- DB 측에서 `INSERT ... ON DUPLICATE KEY UPDATE` 또는 `MERGE`를 사용하도록 구현체 가이드 보강 필요.
- 기존 데이터 조회 단계 제거로 race condition 해소 + DB 왕복 1회 감소.

**기대 효과**
- 동시 저장 시 정합성 보장.
- DB 왕복 1회 감소 → 캐시 쓰기 지연 단축.
- 정책 명세로 호출자 혼란 차단.

---

### H-2. `AbstractTreeService.lockParentScope` dead code

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` Lines 67–72 |
| 카테고리 | 가독성 / 명확한 오류 |

**문제점**
```java
protected void lockParentScope(String parentOid) {
    if (StringCheck.isNotEmpty(parentOid)) {
        getTreeRepository().lockByOid(parentOid);
        return;
    }
}
```
- `if (StringCheck.isNotEmpty(parentOid))` 내부에 `return;`이 있어 **Lines 71–72는 실행될 수 없는 dead code**.
- 메서드 본문이 사실상 비어있는 형태 → 코드 리뷰 시 의도가 불명확.

**Before**
```java
protected void lockParentScope(String parentOid) {
    if (StringCheck.isNotEmpty(parentOid)) {
        getTreeRepository().lockByOid(parentOid);
        return;
    }
}
```

**After (Option A: 명시적 단일 분기)**
```java
/**
 * 부모 노드(루트 제외)에 비관적 락을 시도한다.
 *
 * @implNote REST 구현체는 {@link UnsupportedOperationException}을 던진다.
 *           호출자는 분산 락을 별도 획득해야 한다.
 * @param parentOid 부모 OID. null/빈 문자열이면 no-op.
 */
protected void lockParentScope(String parentOid) {
    if (StringCheck.isNotEmpty(parentOid)) {
        getTreeRepository().lockByOid(parentOid);
    }
}
```

**After (Option B: 빈 문자열을 root로 명시화)**
```java
protected void lockParentScope(String parentOid) {
    if (StringCheck.isNotEmpty(parentOid)) {
        getTreeRepository().lockByOid(parentOid);
        return;
    }
    // root 이동(parentOid == null or "")은 락 대상 없음 — no-op
}
```

**기대 효과**
- 코드 리뷰/유지보수 시 의도 즉시 파악.
- 정적 분석 도구(SpotBugs, SonarQube)에서 dead code 경고 제거.

---

### H-3. `AbstractTreeService.processChangeParentOrder` N+1 + 트랜잭션 미지정

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` Lines 321–375 |
| 카테고리 | 성능 / 동시성 / 견고성 |

**문제점**
```java
protected D processChangeParentOrder(
        String oid, String parentOid, String preOid, BiFunction<D, D, D> onCheck, BiConsumer<D, D> onAfter) {
    // lock을 설정 한다.
    lockParentScope(parentOid);

    D beforeDTO = get(oid);                                  // DB 조회 1

    validateTreeMove(oid, parentOid, preOid, beforeDTO);     // 내부에서 get(normalizedParentOid), get(preOid)
                                                            // → DB 조회 2~3

    String checkParentOid = parentOid;
    if (StringCheck.isEmpty(parentOid)) {
        checkParentOid = null;
    }

    boolean isParentChange = !Objects.equals(checkParentOid, beforeDTO.getParentOid());

    Long changeSortOrder = -1L;
    D preDTO = null;
    if (preOid != null) {
        preDTO = get(preOid);                                // DB 조회 4 (Line 159와 중복)
        if (preDTO != null) {
            changeSortOrder = preDTO.getSortOrder();
        }
    }

    getTreeRepository().plusChildSortOrder(parentOid, changeSortOrder, 1);   // DB 쓰기 1

    D psDTO = processParentOrder(oid, parentOid, preDTO, isParentChange);    // 내부에서 get(parentOid)
                                                                            // → DB 조회 5 (또는 processParentOrder 내 1회)

    if (isParentChange && StringCheck.isNotEmpty(parentOid)) {
        D parentDTO = get(parentOid);                        // DB 조회 6
        psDTO = onCheck.apply(psDTO, parentDTO);
    }

    D savedDTO = super.edit(psDTO);                          // DB 쓰기 2

    if (isParentChange) {
        Integer depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();
        updateChildrenPath(savedDTO.getOid(), depthOffset);  // DB 쓰기 3
    }

    if (onAfter != null && isParentChange) {
        onAfter.accept(savedDTO, beforeDTO);
    }

    return savedDTO;
}
```

**세 가지 중대한 문제**

| # | 문제 | 영향 |
| --- | --- | --- |
| 1 | **트랜잭션 미지정**: 메서드 자체에 `@Transactional` 없음 → 부모 변경/순서 변경/자식 path 업데이트가 **부분 실패 시 정합성 깨짐** | 데이터 무결성 |
| 2 | **N+1 문제**: `get()` 4~6회 호출. `validateTreeMove` 내부 + 본문 + `processParentOrder` 내부에서 동일 노드를 **중복 조회** | 성능 저하 |
| 3 | **중복 조회**: `get(preOid)`가 Line 159(`validateTreeMove` 내부)와 Line 341에서 2회 호출 | 성능 저하 |

**After**
```java
/**
 * 부모 변경 또는 순서 변경을 트랜잭션 단위로 처리한다.
 *
 * <p>내부에서 다음 순서로 처리한다:</p>
 * <ol>
 *   <li>부모 노드 비관적 락 시도 (REST 구현은 {@link UnsupportedOperationException})</li>
 *   <li>이동 대상 / pre / parent DTO를 일괄 조회 (1+1+1 쿼리)</li>
 *   <li>트리 이동 검증 (순환 참조 방지)</li>
 *   <li>{@code plusChildSortOrder} → {@code edit} → {@code updateChildrenPath}</li>
 * </ol>
 *
 * @param oid 이동 대상 노드 OID
 * @param parentOid 새 부모 OID (root 이동이면 null/빈 문자열)
 * @param preOid 새 위치 직전 형제 OID (첫 위치면 null)
 * @param onCheck 부모 변경 시 추가 검증 콜백
 * @param onAfter 부모 변경 후 후처리 콜백
 * @return 저장된 DTO
 */
@Override
@Transactional
protected D processChangeParentOrder(
        String oid, String parentOid, String preOid,
        BiFunction<D, D, D> onCheck, BiConsumer<D, D> onAfter) {

    lockParentScope(parentOid);

    // [Step 1] 검증에 필요한 DTO 일괄 조회 (기존 4~6회 → 3회로 축소)
    D beforeDTO = get(oid);
    if (beforeDTO == null) {
        throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
    }

    String normalizedParentOid = normalizeParentOid(parentOid);
    D parentDTO = (normalizedParentOid != null) ? get(normalizedParentOid) : null;
    D preDTO   = (preOid != null) ? get(preOid) : null;

    // [Step 2] 검증 (DB 추가 조회 없음)
    validateTreeMove(oid, normalizedParentOid, preOid, beforeDTO, parentDTO, preDTO);

    boolean isParentChange = !Objects.equals(normalizedParentOid, beforeDTO.getParentOid());

    Long changeSortOrder = (preDTO != null) ? preDTO.getSortOrder() : -1L;

    // [Step 3] 형제 sortOrder 벌크 업데이트
    getTreeRepository().plusChildSortOrder(parentOid, changeSortOrder, 1);

    D psDTO = processParentOrder(oid, parentOid, preDTO, isParentChange);

    if (isParentChange && parentDTO != null) {
        psDTO = onCheck.apply(psDTO, parentDTO);
    }

    D savedDTO = super.edit(psDTO);

    if (isParentChange) {
        int depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();
        updateChildrenPath(savedDTO.getOid(), depthOffset);
    }

    if (onAfter != null && isParentChange) {
        onAfter.accept(savedDTO, beforeDTO);
    }

    return savedDTO;
}
```

그리고 `validateTreeMove`를 오버로드:
```java
protected void validateTreeMove(String oid, String parentOid, String preOid,
                                D beforeDTO, D parentDTO, D preDTO) {
    if (beforeDTO == null) {
        throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
    }
    if (Objects.equals(oid, parentOid)) {
        throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
    }
    if (Objects.equals(oid, preOid)) {
        throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"preOid"});
    }
    if (parentDTO == null && parentOid != null) {
        throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"parentOid"});
    }
    if (parentDTO != null && isDescendant(beforeDTO, parentDTO)) {
        throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"parentOid"});
    }
    if (preDTO == null && preOid != null) {
        throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"preOid"});
    }
    if (preDTO != null) {
        String preParentOid = normalizeParentOid(preDTO.getParentOid());
        if (!Objects.equals(parentOid, preParentOid)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"preOid"});
        }
    }
}
```

**기대 효과**
- 트랜잭션 경계 명시 → 부분 실패 시 자동 롤백.
- DB 왕복 4~6회 → 3회로 감소.
- `processChangeParentOrder`를 `@Transactional`로 보호 → 부모/자식 path 정합성 보장.

---

### H-4. `AbstractTreeService.processAdd` N+1 (부모/막자식 조회 다수)

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` Lines 176–211 |
| 카테고리 | 성능 |

**문제점**
```java
protected D processAdd(D dto) {
    // ... oid 발급 ...

    String parentOid = dto.getParentOid();
    if (StringCheck.isEmpty(parentOid)) {
        builder.parentOid(null);
        builder.fullPath(genFullPath(null, oid));
        builder.nodeDepth(0);
    } else {
        D parentDTO = get(parentOid);                  // DB 조회 1
        if (parentDTO != null) {
            builder.fullPath(genFullPath(parentDTO.getFullPath(), oid));
            builder.nodeDepth(parentDTO.getNodeDepth() + 1);
        }
    }

    D lastChild = this.getLastChild(parentOid);        // DB 조회 2
    if (lastChild != null) {
        builder.sortOrder(lastChild.getSortOrder() + 1);
    } else {
        builder.sortOrder(0L);
    }

    return result;
}
```

- `add()` 호출 시마다 DB 조회 2회 (부모 + 막자식).
- 트랜잭션 미지정.
- `parentDTO == null`이지만 parentOid가 있을 때 silent 처리 (예외 없음).

**After**
```java
@Override
@Transactional
public D add(D dto) {
    return super.add(processAdd(dto));
}

protected D processAdd(D dto) {
    requireNonNull(dto, "dto");

    CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

    String oid = dto.getOid();
    boolean isNew = StringCheck.isEmpty(oid, true);
    if (isNew) {
        oid = newOid();
        builder.oid(oid);
    }

    String parentOid = dto.getParentOid();
    if (StringCheck.isEmpty(parentOid)) {
        builder.parentOid(null);
        builder.fullPath(genFullPath(null, oid));
        builder.nodeDepth(0);
        builder.sortOrder(nextSortOrder(null));        // 일괄 계산
    } else {
        D parentDTO = get(parentOid);
        if (parentDTO == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"parentOid"});
        }
        builder.fullPath(genFullPath(parentDTO.getFullPath(), oid));
        builder.nodeDepth(parentDTO.getNodeDepth() + 1);
        builder.sortOrder(nextSortOrder(parentOid));   // 일괄 계산
    }

    @SuppressWarnings("unchecked")
    D result = (D) builder.build();
    return result;
}

/** 부모의 마지막 sortOrder + 1 (없으면 0). null이면 root의 마지막. */
protected long nextSortOrder(String parentOid) {
    D lastChild = getLastChild(parentOid);
    return (lastChild == null) ? 0L : lastChild.getSortOrder() + 1L;
}
```

**기대 효과**
- 부모 미존재 시 silent 처리 → 명시적 예외로 데이터 정합성 강화.
- 트랜잭션 경계 명시.
- `nextSortOrder` 분리 → 재사용성↑ (예: 부모 변경 시).

> **추가 권장**: 동일 부모에 대한 자식 추가 burst 시 `MAX(sortOrder) + 1`을 DB 함수로 직접 계산하면 1회 round-trip으로 단축 가능.

---

### H-5. `AbstractSolidCacheService` silent return 정책 일관성 부재

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractSolidCacheService.java` Lines 86–135 |
| 카테고리 | 견고성 / 명세 |

**문제점**
```java
// saveValue(String, String) — key null이면 silent return
if (key == null) {
    return;
}

// saveValue(String, String, Long, String) — key null이면 silent return
if (key == null) {
    return;
}

// removeByKey — key null이면 silent return
if (key == null) {
    return;
}

// removeByGroup — group null이면 silent return
if (group == null) {
    return;
}
```

- 4개 메서드 모두 null 입력 시 silent return → 호출자가 실패를 모름.
- 정책이 인터페이스 Javadoc에 명시되어 있지 않음.
- `ttlMillis < 0` 등 다른 invalid 입력은 검사하지 않음.

**After**
```java
private static void requireNonNullKey(String key) {
    if (key == null) {
        throw new IllegalArgumentException("key must not be null");
    }
}

@Override
@Transactional
public void saveValue(String key, String value) {
    requireNonNullKey(key);
    saveValue(key, value, null, null);
}

@Override
@Transactional
public void saveValue(String key, String value, Long ttlMillis, String group) {
    requireNonNullKey(key);
    if (ttlMillis != null && ttlMillis < 0) {
        throw new IllegalArgumentException("ttlMillis must be >= 0");
    }
    String groupOrDefault = (group == null) ? "COMMON" : group;
    // ... 본 로직 ...
}

@Override
@Transactional
public void removeByKey(String key) {
    requireNonNullKey(key);
    getSolidCacheRepository().removeByKey(key);
}

@Override
@Transactional
public void removeByGroup(String group) {
    if (group == null || group.isBlank()) {
        throw new IllegalArgumentException("group must not be null/blank");
    }
    getSolidCacheRepository().removeByGroup(group);
}
```

**기대 효과**
- 호출자가 invalid 입력을 즉시 인지.
- silent failure로 인한 캐시 누락/오염 차단.
- 정책이 Javadoc에 명확히 드러남.

---

### H-6. `AbstractSolidCacheService.add` `@SuppressWarnings("unchecked")` 남용

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractSolidCacheService.java` Lines 138–156, 67–71 |
| 카테고리 | 타입 안전성 / Modern Java |

**문제점**
```java
@Override
@Transactional
public D add(D dto) {
    SolidCache.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

    if (dto.getCacheId() == null) {
        builder.cacheId(getNewCacheId());
    }

    if (dto.getExpiresAt() != null && Objects.equals(dto.getExpiresAt(), 0L)) {
        builder.expiresAt(null);
    }

    builder.insertTime(DateUtil.currentTime());

    @SuppressWarnings("unchecked")
    D finalDto = (D) builder.build();

    return super.add(finalDto);
}
```
- `SolidCache.DTO.DTOBuilder<?, ?>`는 와일드카드 → build 시 raw 타입 캐스팅.
- Lombok `@SuperBuilder` 패턴에서는 정적 메서드(`@SuppressWarnings` 회피)를 활용 가능.

**After**
```java
@Override
@Transactional
public D add(D dto) {
    requireNonNull(dto, "dto");

    SolidCache.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

    if (dto.getCacheId() == null) {
        builder.cacheId(getNewCacheId());
    }

    // [정책] expiresAt == 0L → 만료 없음(null) 의미로 정규화
    if (Long.valueOf(0L).equals(dto.getExpiresAt())) {
        builder.expiresAt(null);
    }

    builder.insertTime(DateUtil.currentTime());

    D finalDto = castBuilder(builder).build();
    return super.add(finalDto);
}

/**
 * 와일드카드 빌더를 타입 안전하게 캐스팅.
 * Lombok {@code @SuperBuilder} 환경에서 컴파일 경고 회피용 헬퍼.
 */
@SuppressWarnings("unchecked")
private static <D extends SolidCache.DTO> SolidCache.DTO.DTOBuilder<?, ?> castBuilder(
        SolidCache.DTO.DTOBuilder<?, ?> b) {
    return b;
}
```

또는 더 깔끔하게:
```java
// DTO 측에 build 제네릭 헬퍼 추가 권장
public abstract static class DTO {
    @SuppressWarnings("unchecked")
    public <D extends DTO> D buildThis() { return (D) this; }
}
```

**기대 효과**
- raw 타입 캐스팅이 한 곳(헬퍼)으로 응집.
- IDE/정적 분석 도구의 안전성 향상.

---

### H-7. `AbstractSolidCacheService.remove(String)`의 builder 직접 사용

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractSolidCacheService.java` Lines 63–71 |
| 카테고리 | 캡슐화 |

**문제점**
```java
@Override
public void remove(String oid) {
    byte[] cacheId = UuidUtil.toBytes(oid);

    @SuppressWarnings("unchecked")
    D dto = (D) SolidCache.DTO.builder().cacheId(cacheId).build();

    remove(dto);
}
```
- Service 레이어에서 `SolidCache.DTO.builder()`를 직접 호출 → DTO 내부 구조 노출.
- `remove(D dto)` 호출 시 itemStatus 등 추가 필드 검증/세팅 누락 가능 (실제 `AbstractTreeService.processRemove`은 `itemStatus=DELETED`로 변경).

**After**
```java
@Override
@Transactional
public void remove(String oid) {
    if (StringCheck.isEmpty(oid)) {
        throw new IllegalArgumentException("oid must not be null/empty");
    }
    byte[] cacheId = UuidUtil.toBytes(oid);

    D dto = removeTarget(cacheId);
    super.remove(dto);
}

/**
 * 삭제 대상 DTO를 만든다. 하위 도메인에서 필드 추가 시 override.
 */
protected D removeTarget(byte[] cacheId) {
    SolidCache.DTO template = SolidCache.DTO.builder().cacheId(cacheId).build();
    @SuppressWarnings("unchecked")
    D typed = (D) template;
    return typed;
}
```

**기대 효과**
- DTO 빌더 직접 사용이 한 곳(`removeTarget`)으로 응집.
- 하위 도메인이 `removeTarget`을 오버라이드해 필드 추가 가능 (예: `itemStatus` 세팅).

---

### H-8. `AbstractTreeService.processRemove` `@TODO` 미완성 주석

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` Lines 249–267 |
| 카테고리 | 완성도 / 명세 |

**문제점**
```java
/**
 * 삭제
 * @TODO 추가 처리 필요
 * @param oid
 * @return
 */
protected D processRemove(D dto) {

    if (dto == null) {
        return null;
    }

    CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder().itemStatus(CmConst.ItemStatus.DELETED);

    @SuppressWarnings("unchecked")
    D result = (D) builder.build();

    return result;
}
```
- `@TODO` 주석만 남겨두고 실제 자식 노드 처리/soft-delete 검증 등 미구현.
- `processRemove`가 `itemStatus = DELETED`만 설정하고 실제 DB row 삭제는 Repository 위임.
- 자식 노드가 있는 부모 삭제 시 정합성 깨질 위험.

**After (정책 명시 + 자식 검증 추가)**
```java
/**
 * 삭제 대상 DTO를 가공한다.
 *
 * <p>현재 구현은 itemStatus='DELETED' 설정만 수행한다(soft delete).
 * 자식 노드 존재 여부 검증, 캐스케이드 정책 등은 도메인 Service에서
 * override하거나 {@code processRemoveChildren}를 통해 수행할 것.</p>
 *
 * @implSpec 자식 노드 일괄 삭제 / useYn='N' 전파가 필요한 경우
 *           하위 클래스에서 {@link CmTreeService#remove(D)} 호출 전에
 *           별도 트랜잭션 메서드로 처리할 것.
 * @param dto 삭제 대상 DTO
 * @return itemStatus=DELETED로 마킹된 DTO
 */
protected D processRemove(D dto) {
    if (dto == null) {
        return null;
    }

    CmmTree.DTO.DTOBuilder<?, ?> builder = dto.toBuilder().itemStatus(CmConst.ItemStatus.DELETED);

    @SuppressWarnings("unchecked")
    D result = (D) builder.build();
    return result;
}
```

또는 완전 구현:
```java
@Override
@Transactional
public D remove(D dto) {
    if (dto == null) return null;
    requireNonNull(dto.getOid(), "oid");

    // [1] 자식 노드 존재 검증
    SearchParam childSp = SearchParam.builder()
            .addColumn("parentOid", dto.getOid())
            .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
            .build();
    long childCount = getTreeRepository().count(childSp);
    if (childCount > 0) {
        throw new CmException(CmErrorCode.HAS_CHILDREN, new String[] {dto.getOid()});
    }

    // [2] soft delete
    return super.remove(processRemove(dto));
}
```

**기대 효과**
- 자식 있는 부모 삭제 시도 → 명시적 예외로 silent corruption 방지.
- 정책이 코드와 Javadoc에 명확히 드러남.

---

### H-9. `CmTreeService.changeUseYn`의 `String useYn` 타입

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmTreeService.java` Line 41 (그리고 `CmTreeRepository.changeSelfAndChildrenUseYn`) |
| 카테고리 | Modern Java / 타입 안전성 |

**문제점**
```java
D changeUseYn(ID oid, String useYn);
```
- `"Y"`, `"N"` 외 다른 값 입력 시 컴파일 타임에 잡히지 않음.
- `CmConst.YES`/`CmConst.NO` 상수와 매직 스트링 혼재.

**After**
```java
public interface CmTreeService<D, ID> extends CmService<D, ID> {

    default String getDelim() { return CmmTree.delim(); }

    D changeParentOrder(ID oid, ID parentOid, ID preOid);

    /**
     * 사용여부를 변경한다.
     *
     * <p>자식이 모두 useYn='N'으로 전파되며,
     * useYn='Y' 변경 시 부모 중에 'N'이 있으면 차단된다.</p>
     *
     * @param oid 대상 노드 ID
     * @param useYn 사용여부
     * @return 변경된 DTO. 변경 불가능한 조건(부모 disable 등)일 시 원본 반환.
     */
    D changeUseYn(ID oid, UseYn useYn);

    void updateChildrenPath(ID parentOid, int depthOffset);
}
```

```java
// com.nowone.cm.persistence.UseYn (now-cm-repository 보고서 H-5와 동일 enum)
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
- 컴파일 타임 enum 검증.
- 호출부에서 `UseYn.Y`/`UseYn.N` 명시 사용 → 가독성↑.

---

### H-10. `CmSolidCacheService` 메서드 시그니처 일관성/책임 모호

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmSolidCacheService.java` Lines 22–42 |
| 카테고리 | 가독성 / API 설계 |

**문제점**
```java
public interface CmSolidCacheService<D extends SolidCache.DTO> extends CmService<D, byte[]> {

    SolidCache.DTO get(String oid);          // 부모 get(ID)과 다른 시그니처 (String vs byte[])
    void remove(String oid);                 // 부모 remove(D)와 다른 시그니처
    String getByKey(String key);             // String 반환 (Repository는 byte[])
    void saveValue(String key, String value);
    void saveValue(String key, String value, Long ttlMillis, String group);
    void removeByKey(String key);
    void removeByGroup(String group);
}
```

**모호한 점**
1. `get(String oid)` vs `get(ID)` — 부모는 `byte[]`, 자식은 `String`. **이름이 같지만 시그니처 다름**.
2. `get(String oid)`는 `SolidCache.DTO`를 반환 — 제네릭 `D` 무시.
3. `getByKey`는 `String` 반환, Repository는 `byte[]` 반환 — Service 레이어에서 인코딩 책임.
4. `remove(String oid)`가 `remove(D)`와 별도로 존재 — `byte[]` ID를 외부에서 알 수 없으므로 String 오버로드가 필요하지만, **이름이 같아 위험**.

**After (오버로드 이름 명확화)**
```java
public interface CmSolidCacheService<D extends SolidCache.DTO> extends CmService<D, byte[]> {

    // 부모 get(ID), remove(D)와 이름 충돌 방지를 위해 접미어 부여

    /** ID로 조회. ID는 String(UUID) 형태여야 한다. */
    Optional<D> findByOid(String oid);

    /** ID로 삭제. */
    void deleteByOid(String oid);

    /** 키로 값 조회. */
    Optional<String> findValueByKey(String key);

    void saveValue(String key, String value);
    void saveValue(String key, String value, Long ttlMillis, String group);

    void removeByKey(String key);
    void removeByGroup(String group);
}
```

**기대 효과**
- 메서드명만으로 의도가 명확.
- `Optional` 반환으로 null 정책 명세화.
- `CmService<D, byte[]>`의 ID 정책과의 충돌 해소.

> **영향이 큰 변경**이므로 점진적 도입 권장 (default method + `@Deprecated`).

---

## 3. Medium Priority

### M-1. `AbstractCmService` read 메서드에 `@Transactional(readOnly = true)` 미적용

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractCmService.java` Lines 75–97 (`list`, `listWithPage`, `count`, `countAll`) |
| 카테고리 | 성능 / DB |

**문제점**
```java
@Override
public List<D> list(SearchParam sp) {
    return getRepository().list(sp);
}

@Override
public PageResult<D> listWithPage(SearchParam sp) {
    return getRepository().listWithPage(sp);
}
// ... count, countAll 동일 패턴
```
- read 메서드에 트랜잭션이 없어 Hibernate의 dirty checking/flush overhead 발생 가능.
- HikariCP 등 connection pool 관점에서 readOnly 트랜잭션이 분리되면 모니터링/튜닝 유리.

**After**
```java
@Override
@Transactional(readOnly = true)
public List<D> list(SearchParam sp) {
    return getRepository().list(sp);
}

@Override
@Transactional(readOnly = true)
public PageResult<D> listWithPage(SearchParam sp) {
    return getRepository().listWithPage(sp);
}

@Override
@Transactional(readOnly = true)
public long count(SearchParam sp) {
    return getRepository().count(sp);
}

@Override
@Transactional(readOnly = true)
public long countAll() {
    return getRepository().countAll();
}
```

**기대 효과**
- Hibernate의 auto-flush 비활성화 → 읽기 성능 향상.
- DB read-only connection 분리 가능 (드라이버별).
- 모니터링에서 read/write 트랜잭션 분리 가시화.

---

### M-2. `AbstractCmService.idGenerator` `final` 부재

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractCmService.java` Line 24 |
| 카테고리 | 불변성 / Modern Java |

**문제점**
```java
protected IdGenerator idGenerator;
```
- `final`이 없어 자식 클래스에서 재할당 가능 → 불변성 깨짐.

**After**
```java
protected final IdGenerator idGenerator;

public AbstractCmService(IdGenerator idGenerator) {
    this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
}
```

**기대 효과**
- 런타임 변경 시도 → 컴파일 단계 차단.
- 의도치 않은 재할당으로 인한 ID 생성기 변경 방지.

---

### M-3. `AbstractErrorMsgService.containsErrorCode` List → Set

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractErrorMsgService.java` Lines 26–64, 113–119 |
| 카테고리 | 성능 |

**문제점**
```java
protected List<String> excludesList;
protected List<String> throwErrorCodeList;

protected boolean isSimpleExclude(String errorId) {
    if (errorId == null) return false;
    return excludesList.contains(errorId);   // O(n)
}

protected boolean containsErrorCode(String errorId) {
    if (StringCheck.isEmpty(errorId)) return false;
    return throwErrorCodeList.contains(errorId);   // O(n)
}
```
- 매 호출마다 linear scan. 일반적으로 5~10개지만 호출량이 많으면 누적 비용 발생.

**After**
```java
protected final Set<String> excludesSet;
protected final Set<String> throwErrorCodeSet;

public AbstractErrorMsgService(
        @Value("${login.error.msg.type:SIMPLE}") String loginErrorMsgType,
        @Value("${login.error.simple.type.excludes:}") String simpleTypeExcludes,
        @Value("#{environment['now.login.throw.error.codes'] ?: ''}") String throwErrorCodes) {
    this.loginErrorMsgType = loginErrorMsgType;
    this.simpleTypeExcludes = simpleTypeExcludes;
    this.throwErrorCodes = throwErrorCodes;

    this.excludesSet = toSet(simpleTypeExcludes);
    this.throwErrorCodeSet = toThrowSet(throwErrorCodes);
}

private static Set<String> toSet(String csv) {
    if (StringCheck.isEmpty(csv)) return Set.of();
    return Arrays.stream(csv.trim().replace(" ", "").split(","))
            .filter(StringCheck::isNotEmpty)
            .collect(Collectors.toUnmodifiableSet());
}

private static Set<String> toThrowSet(String csv) {
    Set<String> set = toSet(csv);
    return set.isEmpty()
            ? Set.of("CLIENT_NOT_EXISTED", "CLIENT_INVALID",
                     "USER_ACCOUNT_IS_SLEEPER", "USER_ACCOUNT_IS_LOCKED",
                     "CLIENT_USER_NOT_ALLOWED")
            : set;
}
```

**기대 효과**
- contains() 호출이 O(1)로 단축.
- `final` 필드로 불변성 보장.

---

### M-4. `AbstractSolidCacheService.getSolidCacheRepository` 명명 일관성

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractSolidCacheService.java` Line 33 |
| 카테고리 | 가독성 |

**Before**
```java
protected abstract CmSolidCacheRepository<D> getSolidCacheRepository();
```

**문제점**
- `AbstractCmService.getRepository()`와 별도로 존재 → 어떤 게 우선인지 모호.
- 캐시 도메인에서는 단일 Repository만 존재하므로 굳이 별도 추상 메서드가 불필요.

**After (Option A: 부모 추상 메서드 오버라이드)**
```java
// AbstractCmService
protected abstract CmRepository<D, ID> getRepository();

// AbstractSolidCacheService
@Override
protected CmSolidCacheRepository<D> getRepository() {
    return getSolidCacheRepository();
}
```

**After (Option B: 명확한 이름 유지 + 도큐먼트)**
```java
/**
 * 캐시 저장소. 부모 {@link #getRepository()}와 동일한 구현체를 반환하지만,
 * 캐시 전용 메서드({@code getByKey}, {@code saveValue} 등)에 접근하기 위한
 * 타입-좁힘(narrow) 메서드.
 */
protected abstract CmSolidCacheRepository<D> getSolidCacheRepository();
```

**기대 효과**
- 메서드 의도 명확화.

---

### M-5. `AbstractTreeService.getTreeRepository` 다운캐스팅

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` Lines 37–40 |
| 카테고리 | 타입 안전성 |

**문제점**
```java
protected CmTreeRepository<D, String> getTreeRepository() {
    return (CmTreeRepository<D, String>) getRepository();
}
```
- unchecked 캐스팅 + `ClassCastException` 런타임 위험.

**After**
```java
protected abstract CmTreeRepository<D, String> getTreeRepository();
```
- 하위 클래스에서 정확한 타입 반환.
- 또는:
```java
@SuppressWarnings("unchecked")
protected CmTreeRepository<D, String> getTreeRepository() {
    CmRepository<D, String> repo = getRepository();
    if (!(repo instanceof CmTreeRepository)) {
        throw new IllegalStateException(
            "Tree service must be backed by a CmTreeRepository: " + repo.getClass());
    }
    return (CmTreeRepository<D, String>) repo;
}
```

**기대 효과**
- `ClassCastException`을 명시적 `IllegalStateException`으로 변환 → 진단 용이.

---

### M-6. `AbstractTreeService.isDescendant` 경계 조건 검증

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` Lines 96–108 |
| 카테고리 | 정확성 |

**문제점**
```java
protected boolean isDescendant(D dto, D parentDTO) {
    if (dto == null || parentDTO == null) return false;

    String fullPath = dto.getFullPath();
    String parentFullPath = parentDTO.getFullPath();
    if (StringCheck.isEmpty(fullPath) || StringCheck.isEmpty(parentFullPath)) return false;

    return parentFullPath.startsWith(fullPath + getDelim());
}
```
- `dto.getFullPath() + getDelim()`이 `/root`이면 `/root/`이 됨 → `parentFullPath.startsWith("/root/")`로 정확.
- **그러나** `getDelim()`이 빈 문자열이면 `/root` → `parentFullPath.startsWith("/root")` → 다른 노드도 매치될 수 있음.
- 또한 `parentFullPath`가 `dto.getFullPath()`와 정확히 같은 경우 self-match 가능성 (이미 위에서 차단했지만 추가 안전장치 필요).

**After**
```java
protected boolean isDescendant(D dto, D parentDTO) {
    if (dto == null || parentDTO == null) return false;

    String fullPath = dto.getFullPath();
    String parentFullPath = parentDTO.getFullPath();
    if (StringCheck.isEmpty(fullPath) || StringCheck.isEmpty(parentFullPath)) return false;

    String delim = getDelim();
    if (StringCheck.isEmpty(delim)) {
        // delim 미정의 시 fullPath 단독 비교로 self-match 방지
        return parentFullPath.length() > fullPath.length()
                && parentFullPath.startsWith(fullPath);
    }
    return parentFullPath.startsWith(fullPath + delim);
}
```

**기대 효과**
- delim 미정의 환경에서도 안전한 동작.
- 자기 자신 매치 회피 명확화.

---

### M-7. `AbstractSolidCacheService.add` `0L` → `null` 변환 정책 미명시

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractSolidCacheService.java` Lines 146–148 |
| 카테고리 | 명세 |

**문제점**
```java
if (dto.getExpiresAt() != null && Objects.equals(dto.getExpiresAt(), 0L)) {
    builder.expiresAt(null);
}
```
- 왜 `0L`을 `null`로 변환하는지 Javadoc 없음.
- 호출자가 의도적으로 `0L`을 보냈는데 silent 변환될 위험.

**After**
```java
/**
 * 캐시 엔트리를 추가한다.
 *
 * <p>추가 정책:</p>
 * <ul>
 *   <li>{@code dto.cacheId == null} → 신규 UUID 발급</li>
 *   <li>{@code dto.expiresAt == 0L} → {@code null}로 정규화 (만료 없음)</li>
 *   <li>{@code insertTime} → 현재 시각으로 자동 세팅</li>
 * </ul>
 */
@Override
@Transactional
public D add(D dto) {
    // ... 본 로직 ...
}
```

**기대 효과**
- silent 변환 동작이 Javadoc으로 명세화 → 호출자 혼란 차단.

---

### M-8. `AbstractTreeService.processAdd` 락 미보장

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` Lines 176–211 |
| 카테고리 | 동시성 |

**문제점**
- `processAdd`는 부모 노드의 `lastChild.getSortOrder() + 1`로 sortOrder 계산.
- 동시에 같은 부모에 자식 추가 시 **sortOrder 중복** 가능.

**After**
```java
@Override
@Transactional
public D add(D dto) {
    String parentOid = dto.getParentOid();
    if (StringCheck.isNotEmpty(parentOid)) {
        // [추가] 부모 노드 락
        lockParentScope(parentOid);
    }
    return super.add(processAdd(dto));
}
```

**기대 효과**
- 동시 추가 시 sortOrder 중복 방지.

---

### M-9. `AbstractErrorMsgService` 매직 스트링 디폴트 코드

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractErrorMsgService.java` Lines 55–61 |
| 카테고리 | 유지보수성 |

**Before**
```java
return List.of(
    "CLIENT_NOT_EXISTED",
    "CLIENT_INVALID",
    "USER_ACCOUNT_IS_SLEEPER",
    "USER_ACCOUNT_IS_LOCKED",
    "CLIENT_USER_NOT_ALLOWED"
);
```

**After**
```java
private static final List<String> DEFAULT_THROW_ERROR_CODES = List.of(
    CmErrorCode.CLIENT_NOT_EXISTED.name(),
    CmErrorCode.CLIENT_INVALID.name(),
    CmErrorCode.USER_ACCOUNT_IS_SLEEPER.name(),
    CmErrorCode.USER_ACCOUNT_IS_LOCKED.name(),
    CmErrorCode.CLIENT_USER_NOT_ALLOWED.name()
);
```

**기대 효과**
- enum/상수 일관성 → 오타 차단.
- enum 이름 변경 시 컴파일 단계에서 추적 가능.

---

### M-10. `LogDataService.LOGIN_HISTORY` 인터페이스 상수 안티패턴

| 항목 | 내용 |
| --- | --- |
| 대상 | `LogDataService.java` Line 11 |
| 카테고리 | 설계 |

**문제점**
```java
public interface LogDataService {
    String LOGIN_HISTORY = "LoginHistory";
    void addLog(String type, CmmDTO.Holder holder);
}
```
- 인터페이스에 public static 상수 → **Effective Java Item 22**: 인터페이스는 타입 정의용으로만 사용.
- 다른 로그 타입이 추가될 때마다 인터페이스에 상수 추가 → 인터페이스 오염.

**After**
```java
public interface LogDataService {
    void addLog(String type, CmmDTO.Holder holder);
}
```
```java
// com.nowone.cm.constant.LogType
public final class LogType {
    private LogType() {}

    public static final String LOGIN_HISTORY = "LoginHistory";
    public static final String ACCESS_HISTORY = "AccessHistory";
    // ...
}
```

**기대 효과**
- 인터페이스 순수성 유지.
- 로그 타입 enum/상수의 단일 출처 확보.

---

### M-11. `CmAccessChecker.check` 파라미터 순서/명명 명확성 부족

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmAccessChecker.java` Line 11 |
| 카테고리 | 가독성 |

**Before**
```java
boolean check(String compOid, String userOid, String requestPath);
```
- `compOid`가 첫 번째, `userOid`가 두 번째 — 어떤 게 "주체"인지 모호.
- 메서드명 `check` — 무엇을 check하는지 모호.

**After**
```java
/**
 * 사용자가 특정 경로에 접근 가능한지 판단한다.
 *
 * @param companyOid 회사 OID (멀티테넌시 컨텍스트)
 * @param userOid 사용자 OID
 * @param requestPath 접근 시도 경로
 * @return 접근 가능 여부
 */
boolean hasAccess(String companyOid, String userOid, String requestPath);
```

**기대 효과**
- 메서드명만으로 의도 파악.
- 파라미터 순서가 논리적 흐름(회사 → 사용자 → 경로)을 따름.

---

### M-12. `AbstractErrorMsgService.isSimple` `equalsIgnoreCase` 매번 호출

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractErrorMsgService.java` Line 81 |
| 카테고리 | 성능(미세) |

**Before**
```java
@Override
public boolean isSimple() {
    return CmConst.ErrorMsgType.SIMPLE.equalsIgnoreCase(loginErrorMsgType);
}
```

**After (생성자에서 정규화)**
```java
public AbstractErrorMsgService(
        @Value("${login.error.msg.type:SIMPLE}") String loginErrorMsgType,
        ...) {
    this.loginErrorMsgType = loginErrorMsgType;
    this.simpleMode = CmConst.ErrorMsgType.SIMPLE.equalsIgnoreCase(loginErrorMsgType);
    ...
}

@Override
public boolean isSimple() {
    return simpleMode;
}
```

**기대 효과**
- 호출 시점에 매번 `equalsIgnoreCase` 회피.
- 마이너 성능 개선이지만 hot path에서 누적 효과 가능.

---

## 4. Low Priority

### L-1. `CmService`/`ReadService` 메서드 Javadoc 부재

| 항목 | 내용 |
| --- | --- |
| 대상 | `CmService.java`, `ReadService.java` |
| 카테고리 | 가독성 |

**문제점**
- `add`, `addAll`, `edit`, `remove`, `list`, `listWithPage`, `count`, `countAll` 모두 Javadoc 없음.
- 트랜잭션 정책/예외/반환값 정책 미명시.

**After** — `now-cm-repository` 보고서 H-1과 동일한 패턴으로 보강.

---

### L-2. `AbstractCmService.newOid` Javadoc 부재

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractCmService.java` Lines 36–38 |
| 카테고리 | 가독성 |

**After**
```java
/**
 * {@link IdGenerator} 기반 신규 OID를 발급한다.
 *
 * @return 프레임워크 표준 ID 생성기로 발급한 고유 키
 */
public String newOid() {
    return idGenerator.id();
}
```

---

### L-3. `DefaultNoticeService` 스텁 표시 부재

| 항목 | 내용 |
| --- | --- |
| 대상 | `DefaultNoticeService.java` Lines 13–18 |
| 카테고리 | 명세 |

**Before**
```java
@Override
public void send(Notice.DTO dto) {
    log.info("[Notice] start ! ******************************");
    log.info("from:{}", dto.getSender());
    log.info("title:{}", dto.getTitle());
    log.info("[Notice] end! ******************************");
}
```
- 실제 알림 발송이 아닌 단순 로그 → 운영 환경에서 알림 누락.

**After**
```java
/**
 * 알림 발송 (기본 구현: 로그 출력).
 *
 * <p>프로덕션 환경에서는 SMS/이메일/카톡 등 외부 채널 어댑터로 교체해야 한다.</p>
 */
@Slf4j
@Service("defaultNoticeService")
public class DefaultNoticeService implements NoticeService {

    @Override
    public void send(Notice.DTO dto) {
        log.warn("[Notice] STUB implementation: real notification NOT sent. from={}, title={}",
                dto.getSender(), dto.getTitle());
    }
}
```

---

### L-4. `AbstractTreeService` 클래스 454줄 — 단일 책임 원칙 위배

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractTreeService.java` 전체 |
| 카테고리 | 설계 |

**문제점**
- 1개 클래스에 트리 이동 검증, 추가/수정/삭제, useYn 변경, 부모/순서 변경 등 **모든 트리 비즈니스 로직** 응집.
- SRP(단일 책임 원칙) 위배.

**After (단계적 분리 권장안)**
```
AbstractTreeService (얇은 facade)
├── TreeMoveValidator        (validateTreeMove, isDescendant)
├── TreeAddProcessor         (processAdd, getLastChild, nextSortOrder)
├── TreeEditProcessor        (processEdit)
├── TreeRemoveProcessor      (processRemove)
├── TreeUseYnProcessor       (processUseYn, processChangeUseYn)
└── TreeMoveProcessor        (processChangeParentOrder, processParentOrder, lockParentScope)
```
- 각 Processor는 protected 메서드 묶음으로 분리.
- 기존 facade에서 위임하여 호환성 유지.

**기대 효과**
- 단위 테스트 용이성↑.
- 변경 영향 범위 축소.

---

### L-5. `AbstractErrorMsgService.parseToList` 분리 가능

| 항목 | 내용 |
| --- | --- |
| 대상 | `AbstractErrorMsgService.java` Lines 43–50 |
| 카테고리 | 가독성 |

**After**
```java
private static List<String> parseToList(String csv) {
    if (StringCheck.isEmpty(csv)) return Collections.emptyList();
    return Arrays.stream(csv.trim().replace(" ", "").split(","))
            .filter(StringCheck::isNotEmpty)
            .collect(Collectors.toUnmodifiableList());
}
```
- `Stream.of(...)` → `Arrays.stream(...)` (split 결과는 String[]).
- `private static`으로 명시.

---

### L-6. `@NonNull`/`@Nullable` 어노테이션 미사용

`now-cm-repository` 보고서 L-2와 동일 — `org.jspecify.annotations` 도입 검토.

---

## 5. 종합 권고 우선순위 로드맵

### Phase 1 — 동시성·정합성 즉시 수정 (1 PR)
- **H-1**: `saveValue` Race Condition → UPSERT 전환 가이드 + 구현체 가이드
- **H-3**: `processChangeParentOrder` `@Transactional` 추가 + N+1 축소
- **H-8**: `processRemove` 정책 명세/예외 추가
- **H-2**: `lockParentScope` dead code 제거

### Phase 2 — 타입 안전성·API 명세 (1~2 PR)
- **H-5**: `AbstractSolidCacheService` silent return → 명시적 예외
- **H-6**: `@SuppressWarnings("unchecked")` 응집
- **H-7**: `remove(String)` builder 직접 사용 → `removeTarget` 헬퍼
- **H-9**: `useYn` enum 도입
- **H-10**: `CmSolidCacheService` 메서드명 명확화 (점진적)
- **M-1**: `AbstractCmService` read 메서드에 `@Transactional(readOnly=true)`
- **M-2**: `idGenerator` `final`
- **M-3**: List → Set
- **M-5**: `getTreeRepository` 캐스팅 안전화

### Phase 3 — 성능·확장 (중장기)
- **H-4**: `processAdd` N+1 → 일괄 조회 또는 DB MAX 함수
- **M-6**: `isDescendant` 경계 조건 보강
- **M-8**: `processAdd` 락 추가
- **M-12**: `isSimple` 정규화 결과 캐싱

### Phase 4 — 리팩토링 (장기)
- **L-4**: `AbstractTreeService` Processor 분리
- **L-6**: `@NonNull`/`@Nullable` 도입

---

## 6. 매뉴얼(`persistence-jpa-guide.md`)과의 정합성

| Service 메서드 | 매뉴얼 표기 | 코드 | 정합성 |
| --- | --- | --- | --- |
| `get(ID)` | ✅ | `AbstractCmService.get` | ✅ |
| `add(D)` | ✅ | `AbstractCmService.add` (@Transactional) | ✅ |
| `edit(D)` | ✅ | `AbstractCmService.edit` (@Transactional) | ✅ |
| `remove(D)` | 매뉴얼은 `remove(ID)` | `AbstractCmService.remove(D)` | ❌ (이전 보고서 H-2와 동일) |
| `list(SearchParam)` | ✅ | `AbstractCmService.list` | ✅ (단, `@Transactional(readOnly=true)` 권장 M-1) |
| `listWithPage(SearchParam)` | ✅ | `AbstractCmService.listWithPage` | ✅ |
| `count(SearchParam)` | ✅ | `AbstractCmService.count` | ✅ |
| `countAll()` | ✅ | `AbstractCmService.countAll` | ✅ |
| `addAll(List<D>)` | ✅ | `AbstractCmService.addAll` (@Transactional) | ✅ |

> 트랜잭션 정책이 매뉴얼에는 명시되어 있지 않음. 본 보고서 Phase 2에서 매뉴얼 보강 권장.

---

## 7. 마무리

`now-cm-service` 모듈은 9개 인터페이스와 4개 추상 클래스(특히 `AbstractTreeService` 454줄, `AbstractSolidCacheService` 157줄)로 구성되어 모든 도메인의 Service 비즈니스 로직 진입점입니다.

본 보고서의 핵심 권고는 다음 두 축입니다.

1. **동시성·정합성**: H-1(레이스 컨디션), H-3(트랜잭션 미지정 + N+1), H-8(자식 검증 부재)
2. **API 명세·타입 안전성**: H-5(silent return), H-9(`useYn` enum), H-10(메서드 시그니처 일관성)

**가장 시급한 항목**은 H-1(`saveValue` Race Condition)과 H-3(`processChangeParentOrder` 트랜잭션 미지정)입니다. 이 두 항목은 운영 환경에서 silent corruption을 일으킬 수 있는 위험 요소로, 가급적 빠른 승인과 수정을 권장합니다.

작업 진행 시 AGENTS.md 규칙에 따라 모든 권고안은 작업지시자 승인 후 이슈 등록 → `local/task{N}` 브랜치 → 수행계획서 → 구현 단계로 진행해야 합니다.
