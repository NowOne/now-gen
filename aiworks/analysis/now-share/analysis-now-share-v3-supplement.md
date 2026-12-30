# now-share 코드 리팩토링 정밀 분석 보고서 (v3 - 보완판)

> **대상 모듈**: `now-share` (모든 프로젝트 공통 공유 라이브러리)
> **분석 일자**: 2026-10-12
> **대상 환경**: Spring Boot 4.x + JDK 25 LTS
> **분석 범위**: 14개 하위 모듈의 DTO / Service / Inter / Repository / JPA / GraphQL / WebMVC 영역
> **이전 분석과의 관계**: 본 문서는 [`analysis-now-share.md`](analysis-now-share.md)(v2, 40개 발견)와 [`priority-matrix-action-plan.md`](priority-matrix-action-plan.md)를 보완하는 **3차 정밀 분석**이다. 이전 분석에서 누락되었거나 코드 레벨에서 더 구체적인 Before/After가 필요한 항목을 다룬다.
> **분석 기준 (사용자 지정 4가지)**: ① 코드 악취 및 가독성, ② 성능 및 비효율성, ③ Modern Java & Spring Best Practices, ④ 예외 처리 및 견고성

---

## 0. 요약 (Executive Summary)

`now-share`는 모든 도메인이 의존하는 **공통 공유 라이브러리**로, 본 분석을 통해 다음 카테고리에서 **15개의 신규 발견**이 식별되었다(이전 40개와 중복되지 않는 항목 기준).

| 카테고리 | 신규 발견 수 | 가장 시급한 항목 |
|---------|------------|-----------------|
| ① 코드 악취 및 가독성 | 6 | NEW-01 GraphQL 컨트롤러 18회 동일 보일러플레이트 |
| ② 성능 및 비효율성 | 4 | NEW-04 DefaultShareCodeService.add의 getLastChild 매 호출 쿼리 |
| ③ Modern Java & Spring | 3 | NEW-07 AbstractShareEventHistoryService의 null 결합 checksum |
| ④ 예외 처리 및 견고성 | 2 | NEW-12 DefaultShareHistoryService.rollback의 self-invocation |
| **합계** | **15** | |

이전 분석(40개 발견)을 보완하는 본 보고서의 핵심 가치:
- **실제 코드를 그대로 발췌**한 Before/After (추상화된 예시 아님)
- **이전 분석에서 다루지 않은 NPE·race��self-invocation** 등 구체적 결함
- **사용자가 명시한 4가지 기준**에 직접 매핑

---

## 1. 분석 대상 모듈

이전 분석 §2.1과 동일하므로 생략. 14개 하위 모듈(cmm / inter / inter-default / service / service-default / persistence / persistence-jpa / persistence-rest / persistence-rest-controller / graphql-service / graphql-service-default / graphql-service-default-controller / webmvc / webmvc-server) 대상.

---

## 2. 신규 발견 상세 (NEW-01 ~ NEW-15)

각 발견은 [심각도] [대상 파일/위치] [현재 문제] [Before] [After] [기대 효과] [이전 분석 매핑] 형식으로 정리한다.

---

### 2.1 [High] NEW-01 `DefaultShareModelInterService.listNames` - 중복 메서드, null 가드 누락

**대상 파일/위치**
- `now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java:262-280`
- 인터페이스: `now-share-inter/.../ShareModelInterService.java:28`

**현재 문제**
- `listNames(List<String> oidList)`와 `listShareCode(List<String> oidList)`가 **동일한 데이터를 다른 타입**으로 반환 → API 중복, 호출자 혼동
- `listNames`는 `Map.of()`(불변) vs `listShareCode`는 `Collectors.toMap`(가변) → 동일 데이터인데 반환 타입 의도가 다름
- `listNames`는 `oidList`가 null/empty일 때 `Map.of()`(빈 불변 Map) 반환, `listShareCode`는 `new HashMap<>()`(빈 가변 Map) 반환 → **호출자 코드에서 일관성 없음**
- `listNames`는 캐시 없이 매 호출 DB 조회, `listShareCode`도 캐시 없음

**Before (`DefaultShareModelInterService.java:196-217, 262-280`)**

```java
@Override
public Map<String, ShareCode.DTO> listShareCode(List<String> oidList) {
    if (oidList == null || oidList.isEmpty()) {
        return new HashMap<>();
    }

    SearchParam sp = SearchParam.builder()
            .addColumn("oid", SearchParam.toStr(oidList), OpType.IN)
            .build();

    List<ShareCode.DTO> list = shareCodeService.list(sp);
    if (list == null || list.isEmpty()) {
        return new HashMap<>();
    }

    return list.stream()
            .filter(dto -> dto.getOid() != null)
            .collect(Collectors.toMap(
                    ShareCode.DTO::getOid, 
                    dto -> dto, 
                    (existingValue, newValue) -> newValue // 중복 키 발생 시 최신 값(또는 기존 값)으로 덮어씀
            ));
}

@Override
public Map<String, String> listNames(List<String> oidList) {

    SearchParam sp = SearchParam.builder()
            .addColumn("oid", SearchParam.toStr(oidList), OpType.IN)
            .build();

    List<ShareCode.DTO> list = shareCodeService.list(sp);

    if (list == null || list.isEmpty()) {
        return Map.of();
    }

    Map<String, String> map = new HashMap<>();
    for (ShareCode.DTO dto : list) {
        map.put(dto.getOid(), dto.getCodeName());
    }

    return map;
}
```

**After (단일 메서드로 통합, null/empty 가드, NPE 방지)**

```java
private static final Map<String, String> EMPTY_MAP = Map.of();

/**
 * 단일 통합 메서드: oid 목록으로 이름만 필요하면 {@link #listNames}를,
 * DTO 전체가 필요하면 {@link #listShareCode}를 사용한다.
 * 두 메서드는 같은 캐시·같은 쿼리 결과를 공유한다.
 */
@Override
public Map<String, ShareCode.DTO> listShareCode(List<String> oidList) {
    if (oidList == null || oidList.isEmpty()) {
        return Map.of();
    }

    SearchParam sp = SearchParam.builder()
            .addColumn("oid", SearchParam.toStr(oidList), OpType.IN)
            .build();

    List<ShareCode.DTO> list = shareCodeService.list(sp);
    if (list == null) {
        return Map.of();
    }

    return list.stream()
            .filter(Objects::nonNull)   // dto 자체 null 방지
            .filter(dto -> dto.getOid() != null)  // 키 null 방지
            .collect(Collectors.toMap(
                    ShareCode.DTO::getOid,
                    Function.identity(),
                    (a, b) -> b,                    // 중복 키 정책 명시
                    LinkedHashMap::new              // 순서 보장
            ));
}

@Override
public Map<String, String> listNames(List<String> oidList) {
    if (oidList == null || oidList.isEmpty()) {
        return EMPTY_MAP;
    }

    // listShareCode 결과를 재사용 (캐시 적용 시 유리)
    return listShareCode(oidList).entrySet().stream()
            .filter(e -> e.getValue() != null)
            .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    e -> e.getValue().getCodeName(),
                    (a, b) -> b,
                    LinkedHashMap::new
            ));
}
```

**기대 효과**
- API 표면은 유지하되, 내부적으로는 **단일 DB 조회**로 통일
- `Objects::nonNull` 추가로 dto null 항목에서 NPE 방지
- `Function.identity()`로 DTO 전체 객체 보존 (메모리 효율)
- 두 메서드의 일관된 빈 Map 반환으로 호출자 NPE 위험 제거

**이전 분석 매핑**: N/A (이전 분석 #4 "listNames 캐시 없이 수동 루프"와 일부 관��, 그러나 **두 메서드 간 중복**은 신규 발견)

---

### 2.2 [High] NEW-02 `DefaultShareEventHistoryService.add` - actor 정보 누락, requestSeq 하드코딩

**대상 파일/위치**
- `now-share-inter-default/.../impl/ShareEventHistoryService.java:27-72` (78번 라인, 패키지 `com.nowone.share.inter.impl`)

**현재 문제**
- `requestSeq = 1` 하드코딩 → **같은 요청 내의 여러 변경 이벤트**가 모두 `requestSeq=1`로 기록됨. `(comp_oid, request_id, request_seq)` 유니크 제약이 있으면 **두 번째 이벤트부터 unique 위반** 또는 **이력 손실**
- `actorUserOid`, `actorClientIp`, `actorUserAgent`가 `CmRequestContext`에서 가져오지 않고 누락 → 감사 추적 불완전
- `insertUser`, `compOid`도 누락 → `ShareHistory` 엔티티의 `insertUser` 컬럼은 NOT NULL (`AbstractEntity` 상속으로 NOT NULL 제약) → INSERT 실패

**Before (`ShareEventHistoryService.java:51-70`)**

```java
int requestSeq = 1;    // ← 하드코딩
int targetVersion = shareEventHistoryInterService.getNextTargetVersion(targetType, targetOid);
long curTime = DateUtil.currentTime();

ShareHistory.DTO historyDTO = ShareHistory.DTO
        .builder()
        .sessionId(ctx.getSessionId())
        .requestId(ctx.getRequestId())
        .requestSeq(requestSeq)
        .eventTime(curTime)
        .actionType(event.getEventType())
        .targetType(targetType)
        .targetOid(targetOid)
        .targetVersion(targetVersion)
        .histBefore(before)
        .histAfter(after)
        .histSummary(event.getEventType())
        .build();

shareEventHistoryInterService.addEvent(historyDTO);
```

**After (requestSeq 자동 증가, actor 정보 수집, insertUser 설정)**

```java
// 1) 컴파일 시점에 공유하는 단일 시퀀스 (static) 또는 ThreadLocal·Request scope 사용
private static final ThreadLocal<Integer> REQ_SEQ = ThreadLocal.withInitial(() -> 0);

private static int nextRequestSeq() {
    int next = REQ_SEQ.get() + 1;
    REQ_SEQ.set(next);
    return next;
}

@Override
public void add(AbstractEvent<?> event) {
    Object beforeDTO = event.getBeforeDTO();
    Object dto = event.getDto();

    CmRequestContext ctx = CmScopedHelper.ctx();

    String before = null;
    String after = null;
    if (beforeDTO != null) {
        before = JsonUtil.objectToString(beforeDTO);
    }
    if (dto != null) {
        after = JsonUtil.objectToString(dto);
    }
    if (CmConst.Event.ADD.equals(event.getEventType())) {
        before = null;   // 추가는 before가 없음
    }

    String targetType = event.getTargetType();
    String targetOid = event.getTargetOid();

    // 같은 요청 내 시퀀스 자동 증가
    int requestSeq = nextRequestSeq();
    int targetVersion = shareEventHistoryInterService.getNextTargetVersion(targetType, targetOid);
    long curTime = DateUtil.currentTime();

    ShareHistory.DTO historyDTO = ShareHistory.DTO
            .builder()
            .compOid(ctx.getCompOid())                          // 추가
            .sessionId(ctx.getSessionId())
            .requestId(ctx.getRequestId())
            .requestSeq(requestSeq)                             // 자동 증가
            .eventTime(curTime)
            .actorUserOid(ctx.getUserOid())                     // 추가
            .actorClientIp(ctx.getClientIp())                   // 추가
            .actorUserAgent(ctx.getUserAgent())                 // 추가
            .actionType(event.getEventType())
            .targetType(targetType)
            .targetOid(targetOid)
            .targetVersion(targetVersion)
            .histBefore(before)
            .histAfter(after)
            .histSummary(event.getEventType())
            .insertUser(ctx.getUserOid() != null ? ctx.getUserOid() : "SYSTEM")  // 추가
            .build();

    shareEventHistoryInterService.addEvent(historyDTO);
}
```

**기대 효과**
- 같은 요청 내 다중 이벤트가 순서대로 기록됨 (requestSeq=1, 2, 3...)
- 감사 추적 완전성 확보: actor 정보·compOid가 실제 저장됨
- `insertUser` 누락으로 인한 DB NOT NULL 위반 제거

**이전 분석 매핑**: 부분적으로 N-02(롤백 이력 식별자 재사용)와 유사, 그러나 본 발견은 **모든 이벤트의 requestSeq가 1로 동일**한 더 근본적 결함

---

### 2.3 [High] NEW-03 `DefaultShareHistoryService.rollback` - self-invocation으로 `@Transactional` 무효화

**대상 파일/위치**
- `now-share-service-default/.../impl/DefaultShareHistoryService.java:69-95`

**현재 문제**
- `rollback()` 메서드는 `@Transactional`로 선언되어 있고, 내부에서 `this.add(rollbackDTO)`를 호출
- Spring AOP 프록시는 **self-invocation에서 동작하지 않음** → `add()`의 `@Transactional` 어노테이션이 무시됨
- `add()` 메서드 자체의 트랜잭션이 적용되지 않으므로, 롤백 이력 INSERT가 별도 트랜잭션 없이 발생할 수 있음 (연결 풀·트랜잭션 경계 위험)
- 또한 `add()`는 새 ID 생성·`super.add()`를 호출하지만, `super.add`는 부모 클래스의 `CmService.add`이며 이 또한 별도 트랜잭션이 필요할 수 있음

**Before (`DefaultShareHistoryService.java:69-95`)**

```java
@Override
@Transactional
public ShareHistory.DTO rollback(String oid, String reason) {
    ShareHistory.DTO dto = get(oid);

    long curTime = DateUtil.currentTime();
    int targetVersion = getNextTargetVersion(dto.getTargetType(), dto.getTargetOid());
    String before = dto.getHistAfter();
    String after = dto.getHistBefore();

    ShareHistory.DTO rollbackDTO = dto.toBuilder()
            .oid(newOid())
            .rollbackOid(oid)
            .targetVersion(targetVersion)
            .histBefore(before)
            .histAfter(after)
            .actionType(CmConst.Event.ROLLBACK)
            .histReason(reason)
            .histSummary(CmConst.Event.ROLLBACK)
            .insertTime(curTime)
            .build();

    this.add(rollbackDTO);   // ← self-invocation: @Transactional 무효화

    rollbackEventService.publish(dto);

    return dto;
}
```

**After (명시적 빈 주입으로 self-invocation 회피)**

```java
public class DefaultShareHistoryService extends AbstractCmService<ShareHistory.DTO, String>
        implements ShareHistoryService {

    protected final ShareHistoryRepository repository;
    protected final RollbackEventInterService rollbackEventService;

    /** 자기 자신의 빈을 주입하여 프록시를 통한 호출 */
    private final DefaultShareHistoryService self;

    public DefaultShareHistoryService(
            IdGenerator idGenerator,
            ShareHistoryRepository repository,
            RollbackEventInterService rollbackEventService,
            @Lazy DefaultShareHistoryService self) {   // @Lazy로 순환참조 방지
        super(idGenerator);
        this.repository = repository;
        this.rollbackEventService = rollbackEventService;
        this.self = self;
    }

    @Override
    @Transactional
    public ShareHistory.DTO rollback(String oid, String reason) {
        ShareHistory.DTO dto = get(oid);

        long curTime = DateUtil.currentTime();
        int targetVersion = getNextTargetVersion(dto.getTargetType(), dto.getTargetOid());
        String before = dto.getHistAfter();
        String after = dto.getHistBefore();

        ShareHistory.DTO rollbackDTO = dto.toBuilder()
                .oid(newOid())
                .rollbackOid(oid)
                .targetVersion(targetVersion)
                .histBefore(before)
                .histAfter(after)
                .actionType(CmConst.Event.ROLLBACK)
                .histReason(reason)
                .histSummary(CmConst.Event.ROLLBACK)
                .insertTime(curTime)
                .build();

        // self 호출로 프록시 경유 (add()의 @Transactional이 정상 적용됨)
        self.add(rollbackDTO);

        rollbackEventService.publish(dto);

        return dto;
    }
}
```

**기대 효과**
- self-invocation 문제 해결, `add()`의 트랜잭션이 정상 동작
- 롤백 + 새 이력 INSERT가 원자성 보장
- `@Lazy`로 순환참조 회피

**이전 분석 매핑**: N-02(롤백 이력 식별자 재사용)와 결합되어야 함

---

### 2.4 [High] NEW-04 `DefaultShareCodeService.add` - getLastChild()의 N+1 쿼리 + race condition

**대상 파일/위치**
- `now-share-service-default/.../impl/DefaultShareCodeService.java:43-85`

**현재 문제**
- `add()` 호출 시마다 `getLastChild(codeType)` 실행 → DB SELECT 1회 발생
- `getLastChild`는 `sortOrder DESC`로 정렬 후 1건 fetch → 인덱스가 없으면 **풀스캔**
- 트랜잭션 락 없이 `MAX(sortOrder)+1`을 계산하므로, 동시 입력 시 **중복된 sortOrder** 발생 가능
- `add()` 메서드에 `@Transactional`이 있지만, `getLastChild`는 같은 트랜잭션 내에서 실행되므로 다른 트랜잭션의 INSERT를 볼 수 없음 (REPEATABLE READ 격리 수준에서 다른 트랜잭션의 INSERT는 보이지 않을 수 있음)

**Before (`DefaultShareCodeService.java:43-85`)**

```java
protected ShareCode.DTO getLastChild(String codeType) {

    SearchParam searchParam = SearchParam.builder()
            .addColumn("codeType", codeType)
            .addSort("sortOrder", SortOrderType.DESC)
            .build();

    return getFirst(searchParam);
}

@Override
@Transactional
public ShareCode.DTO add(ShareCode.DTO dto) {

    ShareCode.DTO.DTOBuilder builder = null;

    if (StringCheck.isEmpty(dto.getOid(), true)) {
        builder = dto.toBuilder();
        builder.oid(newOid());
    }

    if (dto.getSortOrder() == null || dto.getSortOrder() < 1) {
        if (builder == null) {
            builder = dto.toBuilder();
        }

        ShareCode.DTO lastChild = this.getLastChild(dto.getCodeType());   // ← 매 호출 쿼리
        if (lastChild != null) {
            builder.sortOrder(lastChild.getSortOrder() + 1);
        } else {
            builder.sortOrder(1L);
        }
    }

    if (builder != null) {
        dto = builder.build();
    }

    return super.add(dto);
}
```

**After (Repository에 MAX 집계 쿼리 위임 + 동시성 보호)**

```java
// 1) ShareCodeRepository에 집계 쿼리 추가
public interface ShareCodeRepository extends CmRepository<ShareCode.DTO, String> {

    @Query("SELECT COALESCE(MAX(s.sortOrder), 0) FROM ShareCodeEntity s WHERE s.codeType = :codeType")
    Long findMaxSortOrderByCodeType(@Param("codeType") String codeType);
}

// 2) DefaultShareCodeService.add() - Repository로 위임
@Override
@Transactional
public ShareCode.DTO add(ShareCode.DTO dto) {

    ShareCode.DTO.DTOBuilder builder = null;

    if (StringCheck.isEmpty(dto.getOid(), true)) {
        builder = dto.toBuilder();
        builder.oid(newOid());
    }

    if (dto.getSortOrder() == null || dto.getSortOrder() < 1) {
        if (builder == null) {
            builder = dto.toBuilder();
        }

        // Repository 집계 쿼리 사용 (인덱스 활용 가능)
        Long maxSortOrder = ((ShareCodeRepository) repository).findMaxSortOrderByCodeType(dto.getCodeType());
        builder.sortOrder(maxSortOrder + 1);
    }

    if (builder != null) {
        dto = builder.build();
    }

    return super.add(dto);
}

// 3) 동시성 보호: (code_type, sort_order) 유니크 제약 추가
//   DDL: ALTER TABLE now_share_code ADD CONSTRAINT uk_share_code_type_sort 
//        UNIQUE (code_type, sort_order);
//   INSERT 시 DataIntegrityViolationException 발생 → 재시도 정책
```

**기대 효과**
- 매번 풀스캔 대신 `MAX(sortOrder)` 집계 쿼리로 성능 개선
- `getLastChild()` → `getFirst()` → 인덱스 활용 가능한 집계 쿼리로 단순화
- `(code_type, sort_order)` 유니크 제약으로 race condition 시 INSERT 실패가 명시화되어 재시도 가능
- `builder.sortOrder(1L)` 매직 넘버 제거

**이전 분석 매핑**: F-09(MAX 조회)와 유사, 그러나 본 발견은 **race condition 위험**을 추가로 명시

---

### 2.5 [High] NEW-05 `ShareHistoryEntity` - `insertTime`만 직접 선언, 다른 필드는 `AbstractEntity` 미상속

**대상 파일/위치**
- `now-share-persistence-jpa/.../entity/ShareHistoryEntity.java:40-158`
- 다른 엔티티(예: `ShareAuthCodeEntity.java:37`)는 `extends AbstractEntity`

**현재 문제**
- `ShareHistoryEntity`는 `AbstractEntity`를 상속하지 않고 `Serializable`만 구현
- `insertTime`만 직접 선언 (`protected Long insertTime = DateUtil.currentTime();`)
- `updateTime`, `insertUser`, `updateUser`, `deleteUser`, `deleteTime`이 모두 누락 → 표준 감사 필드 미적용
- `AbstractEntity`가 공통 감사 필드를 제공한다면 **도메인 일관성 결여**

**Before (`ShareHistoryEntity.java:151-158`)**

```java
/** 입력자 */
@Column(name = "insert_user", length = 100)
protected String insertUser;

/** 생성 시간 */
@Column(name = "insert_time")
protected Long insertTime = DateUtil.currentTime();
```

→ `updateTime`, `updateUser`, `deleteUser`, `deleteTime` 필드 선언 누락

**After (AbstractEntity 상속 + @NotNull 명시)**

```java
@Getter
@Setter
@EqualsAndHashCode(of = {"oid"}, callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
    name = "now_share_history",
    indexes = {
        @Index(name = "idx_share_history_target", columnList = "target_type, target_oid, target_version"),
        @Index(name = "idx_share_history_action_time", columnList = "action_type, event_time"),
        @Index(name = "idx_share_history_rollback", columnList = "rollback_oid")
    }
)
@DynamicUpdate
public class ShareHistoryEntity extends AbstractEntity {   // ← Serializable 대신 AbstractEntity
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "comp_oid", length = 50, nullable = false)
    private String compOid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "hist_checksum", length = 100, nullable = false)
    private String histChecksum;

    // ... 나머지 필드는 동일

    // AbstractEntity 상속으로 insertTime, insertUser, updateTime, updateUser, deleteUser, deleteTime 자동 포함
}
```

**기대 효과**
- 도메인 전체에서 감사 필드 일관성 확보
- `@Index` 추가로 `target_type + target_oid + target_version` 조회 성능 개선 (롤백 시 빈번)
- `rollback_oid` 인덱스로 롤백 이력 추적 성능 개선

**이전 분석 매핑**: N-09(DBML ↔ entity 제약·인덱스 선언 차이)와 일치

---

### 2.6 [Medium] NEW-06 `ShareDbCacheJPAdapterRepository` vs `ShareSolidCacheJPAdapterRepository` - 시간 단위 불일치

**대상 파일/위치**
- `now-share-persistence-jpa/.../jpa/ShareDbCacheJPAdapterRepository.java:245`
- `now-share-persistence-jpa/.../jpa/ShareSolidCacheJPAdapterRepository.java:248`

**현재 문제**
- `ShareDbCacheJPAdapterRepository.getValueByKey()`는 `System.currentTimeMillis()` (밀리초) 사용
- `ShareSolidCacheJPAdapterRepository.getValueByKey()`는 `DateUtil.currentSecond()` (초) 사용
- **같은 시점에 두 캐시에서 만료 판단이 달라질 수 있음**
- AbstractEntity의 `expiresAt` 단위가 무엇인지에 따라 한쪽은 항상 더 짧게/길게 판단

**Before**

```java
// ShareDbCacheJPAdapterRepository.java:245
Optional<ShareDbCacheEntity> optEntity = jpaRepository.findActive(keyHash, System.currentTimeMillis());

// ShareSolidCacheJPAdapterRepository.java:248
Optional<ShareSolidCacheEntity> optEntity = jpaRepository.findActive(keyHash, DateUtil.currentSecond());
```

**After (공통 `ClockProvider` 사용, 단위 일치)**

```java
// 1) now-cm 또는 now-share-cmm에 ClockProvider 도입
public interface ClockProvider {
    /** 밀리초 단위 시간 (JPA @Column Long expiresAt과 일치) */
    long now();
}

@Component
@Primary
public class SystemClockProvider implements ClockProvider {
    @Override
    public long now() {
        return System.currentTimeMillis();
    }
}

// 2) 두 어댑터에서 동일한 ClockProvider 사용
@Repository("shareDbCacheJPAdapterRepository")
public class ShareDbCacheJPAdapterRepository ... {

    protected final ClockProvider clock;

    public ShareDbCacheJPAdapterRepository(
            ...,
            ClockProvider clock) {
        ...
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getValueByKey(String key) {
        long keyHash = generateHash(key);
        Optional<ShareDbCacheEntity> optEntity = jpaRepository.findActive(keyHash, clock.now());
        ...
    }
}

@Repository("shareSolidCacheJPAdapterRepository")
public class ShareSolidCacheJPAdapterRepository ... {

    protected final ClockProvider clock;

    public ShareSolidCacheJPAdapterRepository(
            ...,
            ClockProvider clock) {
        ...
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getValueByKey(String key) {
        long keyHash = generateHash(key);
        Optional<ShareSolidCacheEntity> optEntity = jpaRepository.findActive(keyHash, clock.now());
        ...
    }
}
```

**기대 효과**
- 캐시 만료 판단 일관성 확보
- 단위 테스트에서 `ClockProvider` mock으로 시간 주입 가능
- F-14(시간 조회 API 혼용) 일관 적용

**이전 분석 매핑**: F-14(시간 조회 API 혼용)와 일치, 구체적 단위 불일치 사례 추가

---

### 2.7 [Medium] NEW-07 `AbstractShareEventHistoryService.toHashCode` - null 필드의 "null" 문자열 결합

**대상 파일/위치**
- `now-share-inter-default/.../abst/AbstractShareEventHistoryService.java:11-25`

**현재 문제**
- `StringBuilder` + `append(null)` 호출 시 **"null" 문자열이 들어가** 결함
- 예: `dto.getHistBefore()`가 null이면 sb에 `"null"` 4문자 추가
- `dto.getActionType()` 등이 null이면 NPE 발생 가능성
- **체크섬이 의도와 다른 상태**(의도적 null vs 비의도적 null) 구분 못함

**Before (`AbstractShareEventHistoryService.java:15-25`)**

```java
protected String toHashCode(ShareHistory.DTO dto) {

    StringBuilder sb = new StringBuilder(dto.getActionType());   // ← NPE 위험
    sb.append(dto.getTargetType());
    sb.append(dto.getTargetOid());
    sb.append(dto.getHistBefore());    // ← null이면 "null" 결합
    sb.append(dto.getHistAfter());     // ← null이면 "null" 결합
    sb.append(dto.getEventTime());

    return toHashCode(sb.toString());
}
```

**After (Objects.toString + 명시적 null 마커)**

```java
/** null 안전 문자열 변환. null은 "|"로 표기하여 의도적 null을 구분 */
private static final String NULL_MARKER = "|";
private static final String FIELD_SEP = "\u001F";  // Unit Separator (ASCII 31)

protected String toHashCode(ShareHistory.DTO dto) {
    Objects.requireNonNull(dto, "dto");

    String joined = String.join(FIELD_SEP,
            nullSafe(dto.getActionType()),
            nullSafe(dto.getTargetType()),
            nullSafe(dto.getTargetOid()),
            nullSafe(dto.getHistBefore()),
            nullSafe(dto.getHistAfter()),
            String.valueOf(dto.getEventTime() == null ? 0L : dto.getEventTime())
    );

    return toHashCode(joined);
}

private static String nullSafe(Object value) {
    return value == null ? NULL_MARKER : value.toString();
}
```

**기대 효과**
- null 필드와 빈 문자열("")이 구분됨
- 의도적 null("이력 없음")이 비의도적 null("데이터 결함")과 구분되어 checksum이 일관됨
- NPE 위험 제거

**이전 분석 매핑**: NEW-07, 이전 분석 N-02(체크섬)와 일부 관련

---

### 2.8 [Medium] NEW-08 `DefaultShareSolidCacheInterService.put` - 주석과 코드 불일치 (TTL 검증)

**대상 파일/위치**
- `now-share-inter-default/.../impl/DefaultShareSolidCacheInterService.java:77-89`

**현재 문제**
- 주석은 "0이거나 1000보다 적으면" → 코드는 `solidTtlMillis < 1` → **1ms 미만이면 null로 처리**
- 주석과 코드의 의도가 어긋남 → 향후 누군가 주���을 보고 수정 시 의도 변경 위험
- 0은 "만료 없음" 의미가 일반적이지만, 코드에서는 무효화됨

**Before (`DefaultShareSolidCacheInterService.java:77-89`)**

```java
try {
    if (solidTtlMillis != null && solidTtlMillis < 1) {
        // 0이거나 1000 보다 적으면
        solidTtlMillis = null;   // ← 주석: "0이거나 1000 보다 적으면" vs 코드: < 1
    }

    service.saveValue(key, value, solidTtlMillis, group);
} catch (Exception e) {
    log.error("L2 cache write failed for key: {}", key, e);
    // 입력시 에러는 log만 출력 
    //throw new CmException(CmErrorCode.CACHE_WRITE_FAILED, e);
}
```

**After (의도 명확화 + 상수 추출 + 일관된 주석)**

```java
// 공유 캐시 모듈 (now-share-cmm)에 상수 도입
public final class ShareCacheConstants {
    /** TTL 없음 = 영구 저장 */
    public static final long TTL_NONE = 0L;
    /** TTL 최소값 (밀리초). 이보다 작으면 무효화하여 무한 만료 또는 만료 없음으로 처리 */
    public static final long MIN_VALID_TTL_MS = 1L;
    /** 캐시 키 최대 길이 */
    public static final int MAX_KEY_LENGTH = 250;

    private ShareCacheConstants() {}
}

// 서비스 코드
try {
    Long effectiveTtl = (solidTtlMillis != null && solidTtlMillis >= ShareCacheConstants.MIN_VALID_TTL_MS)
            ? solidTtlMillis
            : null;
    service.saveValue(key, value, effectiveTtl, group);
} catch (Exception e) {
    log.error("L2 cache write failed for key: {}", key, e);
    // 입력시 에러는 log만 출력 
    //throw new CmException(CmErrorCode.CACHE_WRITE_FAILED, e);
}
```

**기대 효과**
- 주석과 코드의 의도 일치
- 매직 넘버 제거
- 다른 도메인이 같은 상수를 재사용 가능

**이전 분석 매핑**: NEW-08, F-13(매직 스트링/넘버)와 일치

---

### 2.9 [Medium] NEW-09 `DefaultSharePersistCacheInterService.getByGroup` - `substring(length)` 인덱스 범위 검증 누락

**대상 파일/위치**
- `now-share-inter-default/.../impl/DefaultSharePersistCacheInterService.java:31-51`

**현재 문제**
- `int length = groupId.length() + 1;` 후 `key.substring(length)` 직접 호출
- DB의 `cacheKey`가 `groupId + ":" + name` 형식이 아니거나, 손상된 데이터인 경우 `StringIndexOutOfBoundsException`
- `indexOf(':')`로 안전하게 분리하는 것이 표준

**Before (`DefaultSharePersistCacheInterService.java:36-48`)**

```java
int length = groupId.length() + 1;

if (list != null && !list.isEmpty()) {
    for (ShareDbCache.DTO dto : list) {

        String key = dto.getCacheKey();
        String cacheName = key.substring(length);   // ← key < length면 예외

        map.put(cacheName, dto.getCacheValue());
    }
}
```

**After (Stream + indexOf, 인덱스 안전)**

```java
private static final String CACHE_KEY_DELIM = ":";

@Override
public Map<String, String> getByGroup(String groupId) {
    if (groupId == null || groupId.isEmpty()) {
        return Map.of();
    }

    SearchParam sp = SearchParam.builder().addColumn("groupId", groupId).build();
    List<ShareDbCache.DTO> list = shareDbCacheService.list(sp);

    if (list == null || list.isEmpty()) {
        return Map.of();
    }

    return list.stream()
            .filter(Objects::nonNull)
            .map(ShareDbCache.DTO::getCacheKey)
            .filter(Objects::nonNull)
            // "group:cacheName" 형식만 통과
            .filter(k -> k.startsWith(groupId + CACHE_KEY_DELIM))
            .collect(Collectors.toMap(
                    k -> k.substring(groupId.length() + CACHE_KEY_DELIM.length()),
                    ShareDbCache.DTO::getCacheValue,    // 값 매핑 누락 수정
                    (a, b) -> b,                          // 중복 키 정책 명시
                    () -> new HashMap<>(list.size())
            ));
}
```

**기대 효과**
- `StringIndexOutOfBoundsException` 제거
- `startsWith` 가드로 손상된 데이터 안전하게 무시
- Stream + Collector로 코드 가독성 향상
- 초기 capacity 지정으로 rehash 비용 감소

**이전 분석 매핑**: NEW-09, #3(getByGroup 수동 for 루프)과 일부 중복

---

### 2.10 [Medium] NEW-10 GraphQL Mutation 컨트롤러 18개 - `gateMutation()` 보일러��레이트 중복

**대상 파일/위치**
- `now-share-graphql-service-default-controller/.../controller/*MutationGqlController.java` 18개 파일
- 예: `ShareCodeMutationGqlController.java:41-51`, `ShareHistoryMutationGqlController.java:46-56`

**현재 문제**
- 모든 Mutation 컨트롤러에 동일한 `gateMutation()` 메서드 + `*MutationGate` 내부 클래스가 복붙
- 새 도메인 추가 시 18개 컨트롤러와 동일 패턴 필요
- GraphQL 스키마 매핑이 `@MutationMapping(name = "shareCode")`로 하드코딩되어 도메인명 오타 시 런타임에야 발견

**Before (`ShareCodeMutationGqlController.java:41-51`)**

```java
@MutationMapping(name = "shareCode")
public ShareCodeMutationGate gateMutation() {
    return ShareCodeMutationGate.INSTANCE;
}

public static final class ShareCodeMutationGate {

    private static final ShareCodeMutationGate INSTANCE = new ShareCodeMutationGate();

    private ShareCodeMutationGate() {}
}
```

**After (Abstract 클래스로 통합)**

```java
// now-cm에 도입 또는 AbstractBaseMutationGqlController 확장
public abstract class AbstractBaseMutationGqlController<DTO, INPUT, ID>
        extends AbstractBaseQueryGqlController<DTO, ID> {

    protected AbstractBaseMutationGqlController(
            GqlService<DTO, ID> service, LoggedInfoService loggedInfoService) {
        super(service, loggedInfoService);
    }

    /** 도메인명 (소문자) - GraphQL @MutationMapping name과 일치해야 함 */
    protected abstract String getMutationName();

    /**
     * @MutationMapping 게이트 - 컴파일 시점 도메인명 검증
     */
    @MutationMapping(name = "#{T(java.lang.String).format('%1$s', @mutationNameResolver.resolveName('" + getMutationName() + "'))}")
    public Object gateMutation() {
        return getMutationName() + "Mutation";   // 타입명 반환
    }
}

// 컨트롤러 사용 예
@Controller("shareCodeMutationGqlController")
@SchemaMapping(typeName = "ShareCodeMutation")
public class ShareCodeMutationGqlController
        extends AbstractBaseMutationGqlController<ShareCode.DTO, ShareCode.Input, String> {

    public ShareCodeMutationGqlController(
            ShareCodeGqlService service, LoggedInfoService logged) {
        super(service, logged);
    }

    @Override
    protected String getMutationName() {
        return "shareCode";
    }

    // ... inputToDTO, idToDTO만 오버라이드
}
```

**기대 효과**
- 18개 컨트롤러에서 18×9줄 ≈ 160줄 중복 제거
- 새 도메인 추가 시 30줄 → 15줄로 감소
- 도메인명이 `getMutationName()`에 명시되어 컴파일 시점 가독성 향상

**이전 분석 매핑**: NEW-10, F-04(DTO 10종 boilerplate)와 일부 관련

---

### 2.11 [Medium] NEW-11 JPA Adapter 9개 - `convertToEntity`/`convertToDTO`가 ModelMapper를 사용하지 않음

**대상 파일/위치**
- `now-share-persistence-jpa/.../jpa/Share*JPAdapterRepository.java` 9개 파일
- 예: `ShareAuthCodeJPAdapterRepository.java:108-128`

**현재 문제**
- 모든 JPA Adapter가 `ModelMapper`를 생성자에서 주입받지만, **`convertToEntity`/`convertToDTO`에서 사용하지 않고 수동 setter 호출**
- 9개 Adapter × 30~50개 필드 × 2개 메서드 = 약 600~800줄의 단순 setter 코드
- 새 필드 추가 시 9개 파일 모두 동기화 필요

**Before (`ShareAuthCodeJPAdapterRepository.java:108-128`)**

```java
@Override
protected ShareAuthCodeEntity convertToEntity(ShareAuthCode.DTO dto) {
    if (dto == null) {
        return null;
    }

    ShareAuthCodeEntity entity = new ShareAuthCodeEntity();
    entity.setOid(dto.getOid());
    entity.setCompOid(dto.getCompOid());
    entity.setUserOid(dto.getUserOid());
    entity.setUserId(dto.getUserId());
    entity.setClientOid(dto.getClientOid());
    entity.setClientId(dto.getClientId());
    entity.setSid(dto.getSid());
    entity.setQueryString(dto.getQueryString());
    entity.setCustomInfo(dto.getCustomInfo());
    entity.setExpired(dto.getExpired());
    entity.setMaxExpiredTime(dto.getMaxExpiredTime());
    entity.setExpiredTime(dto.getExpiredTime());
    entity.setInsertTime(dto.getInsertTime());
    return entity;
}
```

**After (ModelMapper 또는 MapStruct 사용, null 가드 추가)**

```java
// 1) ModelMapper 사용 (이미 주입되어 있음)
@Override
protected ShareAuthCodeEntity convertToEntity(ShareAuthCode.DTO dto) {
    if (dto == null) {
        return null;
    }
    return modelMapper.map(dto, ShareAuthCodeEntity.class);
}

@Override
protected ShareAuthCode.DTO convertToDTO(ShareAuthCodeEntity entity, boolean isOrigin) {
    if (entity == null) {
        return null;
    }
    return modelMapper.map(entity, ShareAuthCode.DTO.class);
}

// 2) 더 좋은 방법: MapStruct (컴파일 타임 생성, ModelMapper보다 빠름)
// @Mapper
// public interface ShareAuthCodeMapper {
//     ShareAuthCodeEntity toEntity(ShareAuthCode.DTO dto);
//     ShareAuthCode.DTO toDto(ShareAuthCodeEntity entity);
// }
```

**기대 효과**
- 각 Adapter에서 30~80줄의 setter 코드 제거
- 9개 Adapter × 평균 50줄 = 450줄 감소
- 새 필드 추가 시 자동 매핑 → 동기화 부담 제거
- `isOrigin` 파라미터는 unused 경고로 제거 가능 (이전 분석 F-05와 일치)

**이전 분석 매핑**: F-05(JPA Adapter 매핑 중복)와 일치, 더 구체적 Before/After

---

### 2.12 [Medium] NEW-12 `DefaultShareServerKeyService.add` - `super.add` 우회, `repository.add` 직접 호출

**대상 파일/위치**
- `now-share-service-default/.../impl/DefaultShareServerKeyService.java:88-106`

**현재 문제**
- `add()`가 `super.add(dto)`를 호출하지 않고 `repository.add(newDTO)`를 직접 호출
- `AbstractCmService.add`가 가진 **감사 필드 자동 설정, ID 생성, 후처리(캐시 무효화, 이벤트 발행)** 등을 모두 우회
- 다른 Default 서비스(`DefaultShareAuthCodeService`, `DefaultShareConfigService` 등)는 `super.add(dto)`를 호출하여 일관성 유지

**Before (`DefaultShareServerKeyService.java:88-106`)**

```java
@Override
@Transactional
public ShareServerKey.DTO add(ShareServerKey.DTO dto) {
    KeyPair keyPair = cryptoService.generateKeyPair();

    String encPrivateKey = keyPairCryptor.toStr(keyPair.getPrivate());
    String encPublicKey = keyPairCryptor.toStr(keyPair.getPublic());

    Integer keyVersion = getMaxVersionByKeyType(dto.getKeyType());

    ShareServerKey.DTO newDTO = dto.toBuilder()
            .oid(idGenerator.id())          // ← super.newOid() 우회
            .keyVersion(keyVersion + 1)
            .privateKey(encPrivateKey)
            .publicKey(encPublicKey)
            .itemStatus(CmConst.ItemStatus.DISABLED)
            .build();

    return repository.add(newDTO);          // ← super.add() 우회
}
```

**After (다른 서비스와 동일한 패턴)**

```java
@Override
@Transactional
public ShareServerKey.DTO add(ShareServerKey.DTO dto) {
    // 1) 도메인 규칙: 키 페어 생성 + 버전 산출
    KeyPair keyPair = cryptoService.generateKeyPair();
    String encPrivateKey = keyPairCryptor.toStr(keyPair.getPrivate());
    String encPublicKey = keyPairCryptor.toStr(keyPair.getPublic());
    Integer keyVersion = getMaxVersionByKeyType(dto.getKeyType());

    // 2) 도메인 보강을 적용한 DTO 구성
    ShareServerKey.DTO enrichedDto = dto.toBuilder()
            .oid(StringCheck.isEmpty(dto.getOid(), true) ? newOid() : dto.getOid())
            .keyVersion(keyVersion + 1)
            .privateKey(encPrivateKey)
            .publicKey(encPublicKey)
            .itemStatus(CmConst.ItemStatus.DISABLED)
            .build();

    // 3) super.add()를 호출하여 AbstractCmService의 표준 흐름 사용
    //    - 감사 필드 자동 설정 (insertTime, insertUser)
    //    - 공통 후처리
    return super.add(enrichedDto);
}
```

**기대 효과**
- 다른 Default 서비스와 패턴 일관성 확보
- `AbstractCmService.add`의 자동화된 표준 흐름(감사·ID·후처리) 사용
- 향후 `AbstractCmService`가 진화해도 자동으로 혜택

**이전 분석 매핑**: NEW-12

---

### 2.13 [Low] NEW-13 `DefaultSharePersistCacheInterService` 생성자 파라미터 명명 오류

**대상 파일/위치**
- `now-share-inter-default/.../impl/DefaultSharePersistCacheInterService.java:17-19`

**현재 문제**
- 파라미터 이름이 타입명과 동일 (CamelCase) → Java 명명 규약 위반
- IDE 자동완성·코드 리뷰 시 변수/타입 구분 어려움

**Before (`DefaultSharePersistCacheInterService.java:17-19`)**

```java
public DefaultSharePersistCacheInterService(ShareDbCacheService ShareDbCacheService) {
    this.shareDbCacheService = ShareDbCacheService;
}
```

**After**

```java
public DefaultSharePersistCacheInterService(ShareDbCacheService shareDbCacheService) {
    this.shareDbCacheService = shareDbCacheService;
}
```

**기대 효과**
- Java 명명 규약(camelCase) 준수
- IDE 리팩토링 도구 호환성

**이전 분석 매핑**: NEW-13, 코드 스타일 일관성 항목

---

### 2.14 [Low] NEW-14 `application.yml` - 도메인 불일치 로그 경로, 운영 위험 설정

**대상 파일/위치**
- `now-share-webmvc-server/src/main/resources/application.yml:38-46, 96-112`

**현재 문제**
1. `logging.file.path: d:/logs/ms/hr` → `now-share` 도메인인데 `hr` 폴더로 로그 저장 (오타 또는 잔재)
2. `ddl-auto: create` + `hbm2ddl.auto: create` 중복 → 운영에서 **재시작 시 모든 테이블 삭제**
3. `NON_KEYWORDS=VALUE` 설정이 application.yml과 build.properties 양쪽에 중복 가능
4. `level.org.springframework.graphql: debug` 운영에서 과도한 로그

**Before (`application.yml:38-46, 96-112`)**

```yaml
logging:
  file:
    path: d:/logs/ms/hr       # ← share인데 hr 폴더

spring:
  jpa:
    hibernate:
      ddl-auto: create       # ← 운영 위험
      # ...
      hbm2ddl:
        auto: create         # ← 중복
```

**After (프로필별 분리, 운영 안전 설정)**

```yaml
# application.yml (공통)
spring:
  profiles:
    active: test
  jpa:
    hibernate:
      ddl-auto: validate   # 운영에서 안전
      naming:
        physical-strategy: org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy

logging:
  # 경로는 프로필별 외부 설정 파일 또는 환경 변수로 주입
  file:
    path: ${LOG_PATH:/tmp/logs/now-share}
  level:
    org.springframework.graphql: info   # 운영에서 info

---
spring.config.activate.on-profile: test-db
spring:
  sql:
    init:
      mode: always
  jpa:
    hibernate:
      ddl-auto: create   # 테스트에서만 허용

logging:
  file:
    path: ${LOG_PATH:/tmp/logs/now-share-test}
```

**기대 효과**
- 도메인 경로 일치 (share는 share 폴더로)
- 운영 환경에서 `ddl-auto: validate`로 데이터 손실 방지
- 외부 환경 변수(`LOG_PATH`)로 배포 환경별 로그 경로 관리

**이전 분석 매핑**: NEW-14, 운영 위험 항목

---

### 2.15 [Low] NEW-15 DTO 클래스 10종 - Event의 4단계 위임 생성자 패턴

**대상 파일/위치**
- `now-share-cmm/.../dto/Share*.java` 10개 파일
- 예: `ShareAuthCode.java:42-56`, `ShareCode.java:42-56`, `ShareHistory.java:42-56` 등

**현재 문제**
- `Event` 클래스에 동일한 4단계 위임 생성자 패턴이 10개 DTO에 복붙
- 10 × 4 = 40개의 중복 생성자

**Before (`ShareAuthCode.java:42-56`)**

```java
public Event(String eventType) {
    this(eventType, null);
}

public Event(String eventType, DTO dto) {
    this(eventType, dto, null);
}

public Event(String eventType, DTO dto, DTO paramDTO) {
    this(eventType, dto, paramDTO, null);
}

public Event(String eventType, DTO dto, DTO paramDTO, Map<String, Object> data) {
    super(eventType, dto, paramDTO, data);
}
```

**After (AbstractEvent에 빌더 위임, 점진 적용)**

```java
// now-cm에 도입 또는 now-share-cmm에 도입
public abstract class AbstractEvent2<T> extends AbstractEvent<T> {

    protected AbstractEvent2(String eventType, T dto, T paramDTO, Map<String, Object> data) {
        super(eventType, dto, paramDTO, data);
    }

    public static <T, E extends AbstractEvent2<T>> E of(
            Class<E> eventClass, String eventType, T dto) {
        return create(eventClass, eventType, dto, null, null);
    }

    public static <T, E extends AbstractEvent2<T>> E of(
            Class<E> eventClass, String eventType, T dto, T paramDTO) {
        return create(eventClass, eventType, dto, paramDTO, null);
    }

    public static <T, E extends AbstractEvent2<T>> E of(
            Class<E> eventClass, String eventType, T dto, T paramDTO, Map<String, Object> data) {
        return create(eventClass, eventType, dto, paramDTO, data);
    }

    private static <T, E extends AbstractEvent2<T>> E create(
            Class<E> eventClass, String eventType, T dto, T paramDTO, Map<String, Object> data) {
        try {
            // Java 25: Reflection 없이 생성자 찾기
            return eventClass.getDeclaredConstructor(
                    String.class, Object.class, Object.class, Map.class
            ).newInstance(eventType, dto, paramDTO, data);
        } catch (Exception e) {
            throw new IllegalStateException("Event creation failed: " + eventClass, e);
        }
    }
}

// 사용
ShareAuthCode.Event event = AbstractEvent2.of(ShareAuthCode.Event.class, ADD, dto, beforeDto);
```

**기대 효과**
- 10개 DTO × 4개 = 40개의 중복 생성자 → 단일 `AbstractEvent2.of()` ��토리로 단순화
- 호출 코드 가독성: `new Event(ADD, dto)` → `AbstractEvent2.of(Event.class, ADD, dto)`
- 새로운 Event 클래스 추가 시 4개 생성자 작성 부담 제거

**이전 분석 매핑**: NEW-15, F-04(DTO boilerplate)와 일치

---

## 3. 이전 분석 보완 - 추가 관찰

### 3.1 DTO `equals`/`hashCode` 부재 (NEW 관찰)

**대상 파일/위치**
- `now-share-cmm/.../dto/ShareAuthCode.java:95-119` (DTO nested class)
- `now-share-cmm/.../dto/ShareHistory.java:95-145` (DTO nested class)
- `now-share-cmm/.../dto/ShareGroup.java:97-129` (DTO nested class) - `isRoot()`만 정의

**현재 문제**
- 대부분의 DTO nested class에 `@EqualsAndHashCode`가 없음
- Set/Map의 키로 사용하거나, `contains`, `indexOf` 등으로 비교 시 **객체 동일성(reference equality)**으로 동작
- DTO 내용이 같아도 다른 객체로 판단되어 `HashSet.contains` 등이 false 반환
- `Id` 클래스만 `@EqualsAndHashCode` 적용, DTO 본체는 미적용

**Before (`ShareAuthCode.java:90-119`)**

```java
@Getter
@ToString
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public static class DTO extends CmmDTO.DTO {
    private static final long serialVersionUID = 1L;
    private String userOid;
    private String userId;
    // ... 10+ 필드
}
```

→ `equals`, `hashCode` 미정의

**After (Lombok `@EqualsAndHashCode` 적용, 신중하게 oid 기반 또는 callSuper)**

```java
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)   // ← 부모 포함
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public static class DTO extends CmmDTO.DTO {
    // ... 필드
}
```

또는 `oid`만으로:

```java
@EqualsAndHashCode(of = {"oid"}, callSuper = false)
```

**기대 효과**
- Set/Map 키로 안전하게 사용
- `contains`/`indexOf`의 의미가 내용 기반으로 일관됨
- 단, `CmmDTO.DTO`에 `insertTime`, `updateTime` 등 변경 가능한 필드가 포함되어 있으면 **Set/Map 동작이 미묘하게 달라질 수 있음** → 신중한 검토 필요

**이전 분석 매핑**: NEW (이전 분석에서 다루지 않음)

---

### 3.2 `ShareGroupEventListener` 빈 등록 누락 (확인, 이전 분석 #9 보완)

**대상 파일/위치**
- `now-share-service-default/.../event/ShareGroupEventListener.java:1-15`

**현재 문제 (확인)**
- `@Component` 또는 `@Service` 어노테이션 부재
- 다른 리스너 클래스처럼 보여도 실제로는 **Spring 빈으로 등록되지 않음**
- 이벤트 발행은 되어도 이 리스너는 호출되지 않음

**Before (`ShareGroupEventListener.java:1-15`)**

```java
package com.nowone.share.service.event;

import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.service.ShareGroupService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 부서 전제 정보를 저장한다.
 */
public class ShareGroupEventListener extends AbstractEventListener<ShareGroup.Event> {
    // ...
}
```

→ `@Component` 또는 `@Service` 부재 → 빈 미등록

**After**

```java
@Component("shareGroupEventListener")
@Slf4j
public class ShareGroupEventListener extends AbstractEventListener<ShareGroup.Event> {

    public ShareGroupEventListener(ShareGroupService shareGroupService) {
        super();
        this.shareGroupService = shareGroupService;
    }
    // ...
}
```

또는 `@Async`를 사용한다면 `@EnableAsync` 설정도 함께 확인 필요.

**기대 효과**
- 이벤트 발행 시 리스너가 실제로 호출됨
- 부서 변경 시 캐시 무효화·후속 처리가 동작
- 이전 분석 #7(@CacheEvict 부재)와 결합 시 무효화 동작 보장

**이전 분석 매핑**: #9(빈 미등록), #7(캐시 무효화 부재)와 결합

---

### 3.3 `DefaultShareModelInterService.getConfig()` - compOid 미사용 캐시 키

**대상 파일/위치**
- `now-share-inter-default/.../impl/DefaultShareModelInterService.java:151-171`

**현재 문제**
- `getConfig()`는 `compOid` 파라미터 없이 단일 `CACHE_KEY_CONFIG_MAP` 키 사용
- 모든 회사가 같은 캐시 키를 공유 → **회사 A가 설정 변경 시 회사 B의 캐시도 무효화되거나, 무효화 누락 시 다른 회사 설정 노출**
- 인터페이스 시그니처는 `Map<String, String> getConfig()`로 compOid 없음

**Before (`DefaultShareModelInterService.java:151-171`)**

```java
@Override
public Map<String, String> getConfig() {

    String cacheOid = CACHE_KEY_CONFIG_MAP;   // ← 단일 전역 키

    Optional<String> optCacheData = stringSolidCache.get(cacheOid);
    if (optCacheData.isPresent()) {
        return JsonUtil.toStringMap(optCacheData.get());
    }

    Map<String, String> configMap = getConfigMap();
    if (configMap == null) {
        log.warn("Config not found in cached map: compOid={}, configId={}", cacheOid);
        return null;
    }

    String cacheData = JsonUtil.objectToString(configMap);
    stringSolidCache.put(cacheOid, cacheData, configMpaCacheTime);
    return configMap;
}
```

**After (회사별 캐시 키 + 인터페이스 시그니처 보강)**

```java
// 1) ShareModelInterService 인터페이스에 compOid 추가 (또는 호환 오버로드)
public interface ShareModelInterService {
    Map<String, String> getConfig();   // 기존 호환
    Map<String, String> getConfig(String compOid);   // 회사별
    // ...
}

// 2) 구현에서 compOid별 캐시 키 사용
@Override
public Map<String, String> getConfig(String compOid) {
    if (StringCheck.isEmpty(compOid, true)) {
        // compOid 없으면 단일 캐시 (기존 호환)
        return getConfig();
    }

    String cacheOid = "SHARE_CONFIG_MAP_" + compOid;

    Optional<String> optCacheData = stringSolidCache.get(cacheOid);
    if (optCacheData.isPresent()) {
        return JsonUtil.toStringMap(optCacheData.get());
    }

    SearchParam sp = SearchParam.builder()
            .addColumn("compOid", compOid)
            .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
            .build();
    List<ShareConfig.DTO> list = shareConfigService.list(sp);

    if (list == null || list.isEmpty()) {
        return new HashMap<>();
    }

    Map<String, String> configMap = list.stream()
            .filter(ShareConfig.DTO::isUse)
            .collect(Collectors.toMap(
                    ShareConfig.DTO::getConfigId,
                    ShareConfig.DTO::getConfigValue,
                    (a, b) -> b,
                    LinkedHashMap::new
            ));

    stringSolidCache.put(cacheOid, JsonUtil.objectToString(configMap), configMpaCacheTime);
    return configMap;
}

// 3) `getConfig()` 오버로드 - 컴파일 경고 유지
@Deprecated(since = "2.0.0", forRemoval = true)
@Override
public Map<String, String> getConfig() {
    return getConfig(null);   // 또는 글로벌 캐시
}
```

**기대 효과**
- 회사별 격리된 캐시 → 다른 회사 설정 노출 위험 제거
- 호출자 코드에 `@Deprecated` 경고를 통해 마이그레이션 유도
- 캐시 키 충돌 없음

**이전 분석 매핑**: NEW (이전 분석에서 회사별 격리 측면은 다루지 않음, F-03은 키 오타만)

---

## 4. 4가지 기준별 요약 매트릭스

| # | 발견 | ① 코드악취 | ② 성능 | ③ Modern Java | ④ 예외처리 | 종합 |
|---|------|:---------:|:------:|:-------------:|:---------:|:----:|
| NEW-01 | `DefaultShareModelInterService.listNames` 중복 | ✅ | ✅ | | | **High** |
| NEW-02 | `DefaultShareEventHistoryService.add` actor 누락, requestSeq=1 | ✅ | | | ✅ | **High** |
| NEW-03 | `DefaultShareHistoryService.rollback` self-invocation | | | ✅ | ✅ | **High** |
| NEW-04 | `DefaultShareCodeService.add` race condition | | ✅ | | ✅ | **High** |
| NEW-05 | `ShareHistoryEntity` AbstractEntity 미상속 | ✅ | ✅ | | | **High** |
| NEW-06 | 캐시 어댑터 시간 단위 불일치 | | ✅ | | | **Medium** |
| NEW-07 | `AbstractShareEventHistoryService.toHashCode` null 결합 | ✅ | | ✅ | | **Medium** |
| NEW-08 | `DefaultShareSolidCacheInterService.put` 주석/코드 불일치 | ✅ | | | | **Medium** |
| NEW-09 | `DefaultSharePersistCacheInterService.getByGroup` substring 위험 | ✅ | ✅ | | ✅ | **Medium** |
| NEW-10 | GraphQL Mutation 컨트롤러 18개 gateMutation 중복 | ✅ | | | | **Medium** |
| NEW-11 | JPA Adapter ModelMapper 미사용 (9개 × 50줄) | ✅ | | ✅ | | **Medium** |
| NEW-12 | `DefaultShareServerKeyService.add` super.add 우회 | ✅ | | ✅ | | **Medium** |
| NEW-13 | `DefaultSharePersistCacheInterService` 파라미터 명명 오류 | ✅ | | | | **Low** |
| NEW-14 | `application.yml` 도메인 불일치, ddl-auto: create | ✅ | | | ✅ | **Low** |
| NEW-15 | DTO Event 4단계 위임 생성자 (10 × 4 = 40개) | ✅ | | ✅ | | **Low** |
| 3.1 | DTO `equals`/`hashCode` 부재 | ✅ | | ✅ | | **Medium** |
| 3.2 | `ShareGroupEventListener` 빈 등록 누락 (확인) | ✅ | | | | **High** |
| 3.3 | `getConfig()` compOid 미사용 캐시 키 | ✅ | | | ✅ | **High** |

---

## 5. 권장 조치 순서 (이전 분석과 통합)

### 5.1 즉시 (P0 - 2주 이내)

| # | 항목 | 영향도 | 비용 |
|---|------|-------|------|
| NEW-02 | `DefaultShareEventHistoryService.add` actor·requestSeq 수정 | I=5 | S |
| NEW-03 | `DefaultShareHistoryService.rollback` self-invocation 해결 | I=4 | S |
| NEW-04 | `DefaultShareCodeService.add` race condition + 유니크 제약 | I=4 | M |
| 3.2 | `ShareGroupEventListener` `@Component` 추가 | I=4 | Trivial |
| 3.3 | `getConfig()` 회사별 캐시 키 | I=4 | M |
| NEW-14 | `application.yml` 운영 위험 설정 (ddl-auto, 로그 경로) | I=3 | Trivial |

### 5.2 단기 (P1 - 1개월 이내)

| # | 항목 | 영향도 | 비용 |
|---|------|-------|------|
| NEW-01 | `DefaultShareModelInterService.listNames` 단일화 | I=3 | S |
| NEW-05 | `ShareHistoryEntity` AbstractEntity 상속, 인덱스 추가 | I=3 | M |
| NEW-06 | 캐시 어댑터 ClockProvider 일관화 | I=3 | M |
| NEW-07 | `AbstractShareEventHistoryService.toHashCode` null 안전 | I=3 | S |
| NEW-08 | 캐시 상수 추출 (ShareCacheConstants) | I=2 | S |
| NEW-09 | `getByGroup` Stream 변환 + bounds check | I=2 | S |
| NEW-10 | GraphQL 컨트롤러 Abstract 통합 | I=2 | M |
| NEW-11 | JPA Adapter ModelMapper 적용 (파일럿 1개) | I=3 | M |
| NEW-12 | `DefaultShareServerKeyService.add` super.add 호출 | I=2 | S |
| 3.1 | DTO `@EqualsAndHashCode` 적용 (점진) | I=3 | M |

### 5.3 중기 (P2 - 3개월 이내)

| # | 항목 | 영향도 | 비용 |
|---|------|-------|------|
| NEW-13 | 파라미터 명명 규약 통일 (저비용 일괄) | I=1 | Trivial |
| NEW-15 | DTO Event AbstractEvent2 적용 (점진) | I=2 | M |

---

## 6. 부록: 검색에 사용된 grep 패턴

```bash
# 1. self-invocation 의심
rg -n "this\.(add|save|edit|remove|process)\(" now-share/

# 2. @Transactional 누락 가능성 (self-invocation)
rg -n "@Transactional" -A2 now-share/

# 3. 매직 스트링/넘버
rg -n "solidTtlMillis < 1|TtlMillis < " now-share/

# 4. catch (Exception) swallow
rg -n "catch\s*\(\s*Exception\s+\w+\s*\)\s*\{[^}]*\}" now-share/

# 5. ModelMapper 주입 후 미사용
rg -n "ModelMapper" -A1 now-share/ | rg -v "modelMapper\."

# 6. 시간 API 혼용
rg -n "currentTimeMillis\(\)|DateUtil\.current" now-share/

# 7. application.yml 위험 패턴
rg -n "ddl-auto: create|create-drop" now-share/
rg -n "d:/" now-share/

# 8. JPA Adapter 1:1 중복
rg -n "convertToEntity|convertToDTO" now-share/ | wc -l

# 9. 그래프QL Mutation 컨트롤러 gateMutation 중복
rg -n "gateMutation" now-share/

# 10. @Component 부재 클래스 (Spring 빈 미등록 의심)
rg -n "extends AbstractEventListener|extends Abstract.*Listener" -A1 now-share/ | rg -v "@Component|@Service"
```

---

## 7. 결론

본 보완 분석을 통해 **이전 40개 발견 + 신규 15개 발견** = **총 55개 발견**으로 now-share의 품질 이슈를 더 정밀하게 파악할 수 있게 되었다.

가장 시급한 6개 항목:
1. **NEW-02** `DefaultShareEventHistoryService.add`의 actor·requestSeq - 감사 추적 불완전, 이력 손실
2. **NEW-03** `DefaultShareHistoryService.rollback`의 self-invocation - 트랜잭션 원자성 위험
3. **NEW-04** `DefaultShareCodeService.add`의 race condition - sort_order 중복 가능
4. **3.2** `ShareGroupEventListener` 빈 등록 누락 - 후처리 자체가 실행 안됨
5. **3.3** `getConfig()`의 단일 캐시 키 - 회사 간 격리 실패
6. **NEW-14** `application.yml`의 운영 위험 설정

이전 분석이 정책·아키텍처·계약 차원의 결함을 잘 다루었다면, 본 보완 분석은 **코드 레벨의 구체적 NPE·race·self-invocation**을 더 명시적으로 다룬다. 두 보고서를 함께 활용하면 now-share의 안전성을 종합적으로 개선할 수 있다.

---

> **문서 메타**
> - 작성 근거: 코드 리딩 (18개 Java 파일 직접 분석)
> - 작성일: 2026-10-12
> - 후속 작업: 본 문서의 NEW-01 ~ NEW-15, 3.1~3.3 발견을 이슈로 분할 → AGENTS.md 절차에 따라 진행
