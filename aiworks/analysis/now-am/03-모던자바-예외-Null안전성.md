# 03. 모던 자바 / 예외 처리 / Null 안전성 (Modern Java & Reliability)

> **대상**: `now-am` 13개 하위 모듈, 180 Java 파일
> **발견**: 총 **16건** (High 3 / Medium 8 / Low 5)

---

## A. Deprecated API 사용 → ✅ Clean (0건)

전체 180개 파일에서 다음 사항을 모두 검증:

| 항목 | 결과 |
|---|---|
| `@Deprecated` 메서드 호출/선언 | **0건** |
| `javax.*` 사용 | **0건** (전부 `jakarta.*` 마이그레이션 완료) |
| `WebSecurityConfigurerAdapter` | **0건** |
| `RestTemplate` | **0건** |
| `printStackTrace()` | **0건** |
| GraphQL 구 `@GraphQLQuery` | **0건** (최신 `@QueryMapping`/`@MutationMapping` 사용) |

> 참고: `QueryDslConfig.java:107`의 `System.out.println`은 주석 처리된 블록(`/* ... */`) 내부 — false positive.

---

## HIGH

### H-1. NPE 위험 — `DefaultAmEntityHashService.save()` 라인 123

| 항목 | 내용 |
|---|---|
| 파일 | `now-am-service-default/src/main/java/com/nowone\am/service/impl/DefaultAmEntityHashService.java:123` |
| 검증 | ✅ 직접 확인: line 122–124 `AmEntityHash.DTO savedDTO = get(dto.getOid()); if (savedDTO != null && !savedDTO.getPermHashOid().equals(dto.getPermHashOid()))` |
| 문제 | `permHashOid`는 `AmEntityHashEntity:61`에서 `nullable=true` → **NPE 발생 가능** |

**Before**

```java
@Transactional
public AmEntityHash.DTO save(AmEntityHash.DTO dto) {
    AmEntityHash.DTO savedDTO = get(dto.getOid());
    if (savedDTO != null && !savedDTO.getPermHashOid().equals(dto.getPermHashOid())) {  // ← NPE
        return edit(dto);
    }
    return add(dto);
}
```

**영향**: `savedDTO.getPermHashOid()`가 `null`이면 `dto.getPermHashOid()`가 뭐든 `NullPointerException` 던짐 → 500 에러.

**After (`Objects.equals`)**

```java
import java.util.Objects;

@Transactional
public AmEntityHash.DTO save(AmEntityHash.DTO dto) {
    AmEntityHash.DTO savedDTO = get(dto.getOid());
    if (savedDTO != null && !Objects.equals(savedDTO.getPermHashOid(), dto.getPermHashOid())) {
        return edit(dto);
    }
    return add(dto);
}
```

**기대 효과**: NPE 제거, 양쪽 null 케이스(둘 다 null이면 동일로 처리) 안전.

---

### H-2. NPE 위험 — `DefaultAmPermService.edit()` 라인 80–84

| 항목 | 내용 |
|---|---|
| 파일 | `now-am-service-default/.../impl/DefaultAmPermService.java:80–84` |
| 검증 | ✅ 직접 확인: line 78 `AmPerm.DTO preDTO = get(dto.getOid());` 후 null 체크 없이 `preDTO.getResType()` 접근 |
| 문제 | 존재하지 않는 oid로 edit 시 `preDTO == null`이면 NPE. `remove()`는 null 체크(line 103)하나 `edit()`는 누락 |

**Before**

```java
@Transactional
public AmPerm.DTO edit(AmPerm.DTO dto) {
    AmPerm.DTO preDTO = get(dto.getOid());

    String permCode = StringCheck.isNotEmpty(dto.getResType()) ? dto.getResType() : preDTO.getResType();   // ← NPE
    permCode += ":" + (StringCheck.isNotEmpty(dto.getPermAction()) ? dto.getPermAction() : preDTO.getPermAction());
    permCode += ":" + (StringCheck.isNotEmpty(dto.getPermScope()) ? dto.getPermScope() : preDTO.getPermScope());

    if (!permCode.equals(preDTO.getPermCode())) {
        dto = dto.toBuilder().permCode(permCode).build();
    }
    // ...
}
```

**After (null 가드 + 명시적 도메인 예외)**

```java
@Transactional
public AmPerm.DTO edit(AmPerm.DTO dto) {
    AmPerm.DTO preDTO = get(dto.getOid());
    if (preDTO == null) {
        throw new CmException(CmErrorCode.DATA_NOT_FOUND, "AmPerm not found: " + dto.getOid());
    }

    String permCode = StringCheck.isNotEmpty(dto.getResType()) ? dto.getResType() : preDTO.getResType();
    permCode += ":" + (StringCheck.isNotEmpty(dto.getPermAction()) ? dto.getPermAction() : preDTO.getPermAction());
    permCode += ":" + (StringCheck.isNotEmpty(dto.getPermScope()) ? dto.getPermScope() : preDTO.getPermScope());

    if (!permCode.equals(preDTO.getPermCode())) {
        dto = dto.toBuilder().permCode(permCode).build();
    }
    // ...
}
```

**기대 효과**: 500(NPE) → 404(도메인 예외), 클라이언트 오류 처리 개선.

---

### H-3. `catch (Exception e)` 무로깅 swallow — 장애 원인 은폐

| 파일 | 라인 |
|---|---|
| `now-am-service-default/.../event/AmRolePermEventListener.java` | 89–93 |
| `now-am-service-default/.../event/AmRoleSbujectEventListener.java` | 91–96 |

검증 ✅: `AmRoleSbujectEventListener.java:91–96` 직접 확인.

**Before**

```java
} catch (Exception e) {
    // 역산 실패 시 전체 삭제 fallback
    amCacheInvalidationService.invalidateRoleListCache();
    amCacheInvalidationService.invalidatePermListCache();
    amCacheInvalidationService.invalidateMenuListCache();
}
```

**영향**: 캐시 역산 실패 원인이 **완전히 은폐**. 운영 중 "왜 캐시가 자주 전체 clear 되지?"를 알 수 없음.

**After (`@Slf4j` + `log.warn`)**

```java
@Slf4j  // 클래스 레벨 추가
public class AmRolePermEventListener extends AbstractEventListener<AmRolePerm.Event> {
    // ...
    protected void invalidateCache(AmRolePerm.Event event) {
        try {
            List<String> affectedUserOids = resolveAffectedUserOids(event);
            if (affectedUserOids != null && !affectedUserOids.isEmpty()) {
                amCacheInvalidationService.invalidateAllAuthorityCachesByUserOids(affectedUserOids);
            } else {
                amCacheInvalidationService.invalidateAllAuthorityCaches();   // fallback
            }
        } catch (Exception e) {
            log.warn("cache resolution failed, fallback to full clear. event={}", event, e);   // ← 로깅
            amCacheInvalidationService.invalidateAllAuthorityCaches();
        }
    }
}
```

**기대 효과**: 캐시 미스 폭발 시 원인 추적 가능, SRE 알람 연계 가능.

---

## MEDIUM

### B-1. 불변성 깨짐 — `AmPermSubjectCond` DTO setter 노출

| 파일 | 라인 |
|---|---|
| `now-am-cmm/.../dto/AmPermSubjectCond.java` | 106 |

**문제**: JavaDoc에 "변경 불가능한 DTO"라 명시된 `DTO`에 `public void setCondName(String)` 노출. `@SuperBuilder` 빌더 + setter 혼용으로 상태 변경 가능.

**Before**

```java
/** 변경 불가능한 DTO */
@SuperBuilder
@Getter
@NoArgsConstructor
@AllArgsConstructor
public static class DTO {
    private String oid;
    // ...
    public void setCondName(String condName) { this.condName = condName; }   // ← setter 노출
}
```

**After (setter 제거, 빌더로만 변경)**

```java
/** 변경 불가능한 DTO. 변경 시 toBuilder() 사용. */
@SuperBuilder(toBuilder = true)
@Getter
@NoArgsConstructor
@AllArgsConstructor
public static class DTO {
    private String oid;
    // ... setter 없음
}

// 사용처
dto = dto.toBuilder().condName(newName).build();
```

**기대 효과**: 불변 계약 회복, 동시성 안전.

---

### B-2. 싱글톤 non-final 필드 — `DefaultAmModelInterService`

| 파일 | 라인 |
|---|---|
| `now-am-inter-default/.../impl/DefaultAmModelInterService.java` | 36 |

**Before**

```java
@Service
public class DefaultAmModelInterService implements AmModelInterService {
    private Type cmNodeListType = ...;    // ← non-final (사실상 상수)
}
```

**After**

```java
private static final Type CM_NODE_LIST_TYPE = ...;
```

**효과**: 의도 명확화, 스레드 안전.

---

### C-1. 광범위 `catch (Exception)` 무로깅 — REST 컨트롤러 5건

| 파일 | 라인 |
|---|---|
| `AmRoleRestRepositoryController.java` | 141, 160 |
| `AmPermRestRepositoryController.java` | 141, 161 |
| `AmResourceRestRepositoryController.java` | 198 |

**문제**: `catch (Exception e)` 후 `processError(e)`만 호출. 로깅 여부가 부모(`AbstractRepositoryRestController`)에 의존하여 여기선 `e` 컨텍스트 없음.

**개선**: 최소 로깅 + 도메인 예외 래핑 시 cause 보존.

```java
} catch (Exception e) {
    log.error("REST call failed: {}", endpoint, e);    // ← 명시적 로깅
    return processError(e);
}
```

---

### C-2. 도메인 검증에 `IllegalArgumentException` 사용 — 예외 규약 모호

| 파일 | 라인 |
|---|---|
| `DefaultAmRoleSubjectService.java` | 80, 90, 93 |

비즈니스 검증에 표준 `IllegalArgumentException` 사용. `CmException(CmErrorCode.DATA_NOT_FOUND)` 같은 공유 예외와 표준 예외가 혼재.

**개선**: `CmException` + `CmErrorCode` 통일 검토. `Am*Exception` 계층 신설 여부는 도메인 정책 결정 사항.

```java
// Before
if (!isValid) throw new IllegalArgumentException("invalid subjectType");

// After
if (!isValid) throw new CmException(CmErrorCode.INVALID_INPUT, "subjectType=" + subjectType);
```

---

### D-1. NPE 위험 — `AmPermSubjectCondJPAdapterRepository.remove` 라인 243

| 파일 | 라인 |
|---|---|
| `now-am-persistence-jpa/.../AmPermSubjectCondJPAdapterRepository.java` | 241–243 |

**Before**

```java
String removeName = savedDTO.getCondName();
if (removeName.equals(permSubjectEntity.getSubjectName())) { ... }   // ← NPE if condName null
```

**After**

```java
if (Objects.equals(removeName, permSubjectEntity.getSubjectName())) { ... }
```

---

### D-2. NPE 위험 — `DefaultAmResourceService.edit`/`remove` 다수

| 파일 | 라인 | 문제 |
|---|---|---|
| `DefaultAmResourceService.java` | 102, 108 | `beforeDTO = get(...)` null 체크 없이 `beforeDTO.getParentOid()` |
| `DefaultAmResourceService.java` | 111 | `savedDTO.getNodeDepth() - beforeDTO.getNodeDepth()` (Integer 언박싱) |
| `DefaultAmResourceService.java` | 205–207 | `dto = get(oid)` null 체크 없이 `dto.getOid()` 호출 (`removePerm`) |

**After (공통 패턴)**

```java
AmResource.DTO beforeDTO = get(dto.getOid());
if (beforeDTO == null) {
    throw new CmException(CmErrorCode.DATA_NOT_FOUND, "AmResource not found: " + dto.getOid());
}
// null-safe Integer 연산
Integer depthDelta = Integer.valueOf(
    Optional.ofNullable(savedDTO.getNodeDepth()).orElse(0)
    - Optional.ofNullable(beforeDTO.getNodeDepth()).orElse(0));
```

---

### D-3. `@Column` `nullable=` 미지정 — 일관성 결여

| 파일 | 라인 | 컬럼 |
|---|---|---|
| `AmRoleSubjectEntity.java` | 83, 86 | `startTime`, `endTime` |
| `AmRoleEntity.java` | 77 | 동일 |
| `AmPermSubjectEntity.java` | 80, 83, 86 | 동일 |

**문제**: 파일 내 다른 컬럼은 전부 `nullable=false/true` 명시 → 일관성 결여.

**After**

```java
@Column(name = "start_time", nullable = false)
private Long startTime;
```

**효과**: DDL 생성 일관성, `@NotNull` 검증을 통한 런타임 안전.

---

## LOW

### B-3. 필드 주입 — `QueryDslConfig`

| 파일 | 라인 |
|---|---|
| `now-am-webmvc-server/.../config/QueryDslConfig.java` | 26–27 |

`@Value(...) private String dbname` 필드 주입.

**After (생성자 주입)**

```java
@Configuration
public class QueryDslConfig extends AbstractQueryDslConfig {
    public QueryDslConfig(@Value("${nowone.am.dbname:now_am}") String dbname) {
        super(dbname);
    }
}
```

다른 파일(`DefaultAmAccessChecker:32`, `GlobalErrorExceptionHandler:27-30`)은 이미 생성자 주입 → 통일.

---

### B-4. 불필요한 `@Autowired`

| 파일 | 라인 |
|---|---|
| `DefaultAmCacheInvalidationService.java` | 33 |

단일 생성자에 `@Autowired` 명시 (다른 adapter repo들은 주석 처리). 동작 문제 없음, 스타일 불일치.

**개선**: 어노테이션 제거.

---

### C-3. dead code의 예외

| 파일 | 라인 |
|---|---|
| `AmRoleSubjectJPAdapterRepository.java` | 176 |

```java
throw new IllegalArgumentException("Unsupported subjectType...");
```

→ **주석 처리된 dead code 내부**에 있어 실제 미사용. 삭제.

---

### C-4. `e.getMessage()` 단언 — 테스트 외 프로덕션 사용 없음

`e.getMessage()`만 사용한 프로덕션 코드 **0건**. 테스트 단언 목적으로만 사용 → 이슈 아님.

---

### D-4. `@NonNull` / `@Nullable` 어노테이션 부재

전역에서 Spring `@Nullable` / JSpecify 사용 없음, jakarta validation의 `@NotNull` / `@Size`만 존재.

**개선 (선택)**: Spring `@Nullable` 또는 JSpecify `@Nullable` 도입하여 파라미터/반환 null 계약 명시.

---

## 카테고리별 통계

| 카테고리 | High | Medium | Low | 합계 |
|---|---|---|---|---|
| A Deprecated API | 0 | 0 | 0 | **0 (Clean)** |
| B 불변성/생성자 주입 | 0 | 2 | 2 | **4** |
| C 예외 처리 | 1 | 3 | 1 | **5** |
| D Null 안전성 | 2 | 3 | 2 | **7** |
| **합계** | **3** | **8** | **5** | **16** |

---

## 모듈별 요약

| 모듈 | 발견 | 비고 |
|---|---|---|
| now-am-service-default | C(silent catch ×2), D(NPE ×3: EntityHash, Perm, Resource) — **최다** | 즉시 조치 권장 |
| now-am-persistence-jpa | D(NPE Cond), D(엔티티 `@Column` nullable 누락), C(dead 예외) | H-2 lazy-init 가드는 02-H-2 참조 |
| now-am-cmm | B(가변 DTO setter) | |
| now-am-inter-default | B(싱글톤 non-final 필드), C(checker N+1 — 02-H-3 참조) | |
| now-am-webmvc-server | A/C 없음, B(QueryDslConfig 필드 주입)만 | |
| now-am-persistence-rest-controller | C(broad catch ×5) | |
| now-am-graphql-*, now-am-inter, now-am-persistence | 유의미 이슈 없음 | |

---

## 우선순위 Top 3

1. **`DefaultAmEntityHashService.java:123`** — `permHashOid` NPE (nullable 컬럼)
2. **`DefaultAmPermService.java:80-84`** — `preDTO` null 미검사
3. **`AmRolePermEventListener.java:89` / `AmRoleSbujectEventListener.java:91`** — 예외 은폐(무로깅)
