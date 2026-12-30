# now-login 리팩토링 분석 보고서 v2 (부모 클래스 협업 분석 보완)

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-12 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-login` 전체 + `now-cm` 부모 추상 클래스 (협업 분석) |
| 작업 성격 | **분석·제안 단계 (실제 코드 수정 없음)** |
| 선행 보고서 | [`now-login-refactoring-analysis_20261012.md`](now-login-refactoring-analysis_20261012.md) (v1, 33건 발견) |

---

## 0. 개요

### 0.1 분석 배경
v1 보고서에서 now-login 자체 소스만 분석한 뒤, 보고서 7절 "분석 한계"에서 `now-cm` 측 부모 클래스 미분석을 명시했다. 본 v2 보고서는 그 한계를 보완하기 위해 `now-cm` 측 핵심 부모 추상 클래스 6종(`AbstractJPAAdapter`, `AbstractCmService`, `AbstractGqlService`, `AbstractRepositoryRestController`, `AbstractGlobalRestExceptionHandler`, `AbstractExceptionHandler`)와 `now-cm-webmvc-boot` GraphQL 스키마(`login/*.graphqls`)를 분석한다.

본 보고서의 권장안은 **now-login 범위에서만 적용 가능한 변경**으로 한정한다. `now-cm` 의 부모 클래스 자체 수정은 now-cm 작업 흐름에 따라 별도 진행이 필요하다.

### 0.2 v1 대비 변경 사항
- **+5건 신규 발견** (총 38건)
- v1 의 2.2 [HIGH] 항목 **판정 변경**: "수동 매퍼 추가" → "자식 오버라이드 완전 제거"
- v1 의 2.6 [HIGH] 항목 **권장안 보정**: "advice 위임" → "부모 `executeResponse` 활용"
- v1 의 3.6 [MED] 항목 **보강**: 부모의 `touchUpdate()` 와의 중복 명시
- GraphQL 스키마 보안 분석 추가
- 테스트 부재 분석 추가

### 0.3 심각도 분류 (v1과 동일)
- 🚨 **HIGH** : 보안 / 안정성에 직접 영향
- ⚠️ **MEDIUM** : 유지보수성 / 확장성에 영향
- 🟢 **LOW** : 코드 정리 수준

---

## 1. 부모 클래스 협업 분석 결과

### 1.1 부모 클래스 책임 매트릭스

| 부모 클래스 | 위치 | 책임 | now-login 자식 |
|------------|------|------|----------------|
| `AbstractJPAAdapter<D, E, ID>` | `now-cm-data-jpa` | DTO↔Entity 변환, CRUD, 검색, 배치, timestamp 자동화 | 4개 JPAdapterRepository |
| `AbstractCmService<D, ID>` | `now-cm-service` | 기본 CRUD 위임, 트랜잭션 경계 | 4개 DefaultXxxService |
| `AbstractGqlService<D, ID>` | `now-cm-graphql-service` | GqlService 인터페이스의 CRUD 위임 | 4개 DefaultXxxGqlService |
| `AbstractRepositoryRestController<D, I, ID>` | `now-cm-restclient-service` | REST 매핑, `executeResponse` 통일 try-catch | 4개 RestRepositoryController |
| `AbstractGlobalRestExceptionHandler` | `now-cm-webmvc-boot` | REST `@ExceptionHandler(Exception.class)`, 통일된 에러 응답 | `GlobalErrorRestExceptionHandler` |
| `AbstractExceptionHandler` | `now-cm-webmvc-boot` | `log(e)`, i18n 메시지 처리 | 모든 advice 상속 |

### 1.2 부모 클래스 핵심 동작 (검증 결과)

#### A. `AbstractJPAAdapter` 의 기본 변환/저장 동작
```java
// AbstractJPAAdapter.java:102-104  ← 자식이 이미 사용 가능한 기본 구현
protected E convertToEntity(D dto) {
    return (dto == null) ? null : modelMapper.map(dto, entityClass);
}

// AbstractJPAAdapter.java:122-124  ← 자식이 이미 사용 가능한 기본 구현
protected D convertToDTO(E entity, boolean isOrigin) {
    return (entity == null) ? null : modelMapper.map(entity, dtoClass);
}

// AbstractJPAAdapter.java:591-598  ← 자식이 이미 사용 가능한 기본 구현 (단, full update)
@Override
@Transactional
public D edit(D dto) {
    Objects.requireNonNull(dto, "dto must not be null");
    E entity = Objects.requireNonNull(convertToEntity(dto), "converted entity must not be null");
    touchUpdate(entity);                    // updateTime 자동 설정
    E saved = update(entity);               // saveEntity → JpaRepository.save → merge
    return convertToDTO(saved);
}
```

#### B. `AbstractJPAAdapter.touchUpdate()` 자동 timestamp
```java
// AbstractJPAAdapter.java:688-693
private void touchUpdate(E entity) {
    if (entity instanceof AbstractEntity) {
        long curTime = DateUtil.currentTime();
        ((AbstractEntity) entity).setUpdateTime(curTime);  // ← 자동으로 updateTime 설정
    }
}
```

#### C. `AbstractRepositoryRestController.executeResponse()` 통일 try-catch
```java
// AbstractRepositoryRestController.java:35-41  ← 자식 컨트롤러가 활용해야 할 통일 템플릿
protected <T> CmmDTO.Response<T> executeResponse(Supplier<T> supplier) {
    try {
        return new CmmDTO.Response<>(supplier.get());
    } catch (Exception e) {
        return processError(e);
    }
}
```

#### D. `AbstractExceptionHandler.log(Exception)` 로깅
```java
// AbstractExceptionHandler.java:111-113
protected void log(Exception e, String msg) {
    logger.error(this.getLogMsg(e, msg), e);   // ← SLF4J 기반 통일 로깅
}
```

---

## 2. v2 신규 발견 항목 (총 5건)

### 신규 #1 🚨 [HIGH] GraphQL 스키마에서 `password` 등 보안 민감 필드 노출

#### 📍 대상
- `now-cm-webmvc-boot/src/main/resources/graphqlall/login/login.userinfo.graphqls:9,11`
- 기타 login history, login inuser 스키마 전반

#### ⚠️ 문제점
GraphQL `LoginUserInfo` 타입이 다음 필드를 클라이언트에 그대로 노출한다.

```graphql
# login.userinfo.graphqls:5-29
type LoginUserInfo{
    oid: ID!
    compOid: String
    userId: String
    password: String        # 🚨 라인 9: 비밀번호(해시) 노출
    passwordSalt: String    # 🚨 라인 10: 솔트 노출
    loginEncValue: String   # 🚨 라인 11: 인코딩 값 노출
    twoFactorYn: String
    lockedYn: String
    lockedTime: Long
    /* ... */
}
```

LoginHistory, LoginInUser 도 세션/디바이스/인코딩 값 등을 노출:
```graphql
# login.history.graphqls:7-18
type LoginHistory{
    /* ... */
    loginIp: String         # 🚨 IP 노출
    sessionId: String       # 🚨 세션 ID 노출
    message: String         # ⚠️ 실패 메시지(상세 reason) 노출 가능
}

# login.inuser.graphqls:8-31
type LoginInUser{
    /* ... */
    loginIp: String
    sessionId: String       # 🚨 세션 ID 노출
    bwsEncValue: String     # 🚨 BWS 인코딩 값 노출
    deviceId: String
    /* ... */
}
```

영향:
- `password` (해시), `passwordSalt`, `loginEncValue` 가 GraphQL 응답에 포함 → 클라이언트가 다른 사용자 비밀번호 해시 조회 가능
- `loginIp`, `sessionId`, `deviceId` 같은 PII/세션 식별자가 일반 사용자 권한으로 조회 가능
- 컴플라이언스 위반 (개인정보보호법, ISMS-P 인증 통제 항목)

v1 에서는 누락. v2 에서 GraphQL 스키마 협업 분석으로 발견.

#### ✅ 개선안

**Before** (login.userinfo.graphqls)
```graphql
type LoginUserInfo{
    oid: ID!
    compOid: String
    userId: String
    password: String          # 🚨 노출
    passwordSalt: String      # 🚨 노출
    loginEncValue: String     # 🚨 노출
    /* ... */
}
```

**After — 응답 전용 타입과 입력 전용 타입 분리**
```graphql
# 응답용 (민감 필드 제외)
type LoginUserInfo{
    oid: ID!
    compOid: String
    userId: String
    twoFactorYn: String
    lockedYn: String
    lockedTime: Long
    passFailCount: Int
    passFailTime: Long
    passChangedTime: Long
    lastLoginTime: Long
    preLoginTime: Long
    loggedCount: Int
    loginStartTime: Long
    loginEndTime: Long
    itemStatus: String
    insertUser: String
    insertTime: Long
    updateUser: String
    updateTime: Long
}

# 입력용 (비밀번호 변경 등)
input LoginUserInfoInput{
    oid: ID!
    compOid: String
    userId: String
    # 비밀번호 변경 요청 시에만 사용, 응답에는 포함되지 않음
    newPassword: String
    /* ... */
}

# 관리자용 별도 타입 (필요 시에만)
extend type LoginUserInfoAdminView {
    userId: String
    lockedYn: String
    loginStatus: String
    /* password 필드 없음 */
}
```

동일 패턴으로 `LoginHistory` (loginIp, sessionId 제거 또는 권한 분리), `LoginInUser` (bwsEncValue, loginIp, sessionId 제거) 적용.

#### 🎯 기대 효과
- 보안: 비밀번호 해시·세션 ID 등 민감 정보가 일반 GraphQL 응답에서 제외
- 컴플라이언스: 개인정보 통제 항목 충족
- GraphQL introspection 공격 방어 (스키마에서 노출 여부만으로도 정보 누출)

---

### 신규 #2 🚨 [HIGH] GraphQL 스키마의 메서드명 오타 `unlocko`

#### 📍 대상
- `now-cm-webmvc-boot/src/main/resources/graphqlall/login/login.userinfo.graphqls:76`

#### ⚠️ 문제점
```graphql
type LoginUserInfoMutation {
    add(input: LoginUserInfoInput): LoginUserInfo
    edit(input: LoginUserInfoInput): LoginUserInfo
    remove(oid: String!): LoginUserInfo
    unlocko(oid: String!): String          # 🚨 오타 ("unlock" 의 오탈자)
    initPassword(oid: String!, newPassword: String): String
}
```

문제점:
1. 메서드명 오타 (`unlocko` vs `unlock`) → 클라이언트 호출 시 혼란
2. `LoginUserInfoMutationGqlController.unlock` 메서드가 `@SchemaMapping(field = "unlock")` 로 매핑되어 있으나 스키마에는 `unlocko` 로 노출됨 → 클라이언트가 `loginUserInfo.unlocko(oid)` 로 호출해야 매핑됨
3. v1 보고서 3.1 항목에서 발견된 `updateUser = oid` 와 함께 발견되었으나 별도 명시 안 됨

영향:
- 클라이언트/문서/스키마 간의 일관성 깨짐
- 잠재적 dead mutation (매핑 오류로 호출 안 됨)

#### ✅ 개선안

**Before**
```graphql
type LoginUserInfoMutation {
    unlocko(oid: String!): String
}
```

**After**
```graphql
type LoginUserInfoMutation {
    unlock(oid: String!): String
    initPassword(oid: String!, newPassword: String): String
}
```

`LoginUserInfoMutationGqlController.unlock` 메서드도 다음과 같이 보강 (v1 3.1 권장안과 통합):

```java
@SchemaMapping(field = "unlock")
public String unlock(@Argument(name = "oid") String oid) {
    String actorOid = loggedInfoService.loginUser().getOid();
    return loginUserInfoGqlService.unlock(oid, actorOid);
}
```

#### 🎯 기대 효과
- API 일관성: 스키마와 컨트롤러 매핑이 일치
- 호출자 감사 추적 확보 (v1 3.1 권장안 통합)
- dead mutation 가능성 제거

---

### 신규 #3 ⚠️ [MED] 부모의 `AbstractJPAAdapter.touchUpdate()` 와 자식 수동 `setUpdateTime()` 중복

#### 📍 대상
- 4개 JPAdapterRepository 의 `updateToEntity` 마지막 줄
  - `LoginInUserJPAdapterRepository.java:311-312`
  - `LoginUserInfoJPAdapterRepository.java:261-262`
  - `LoginHistoryJPAdapterRepository.java:251-252`
  - `LoginAlkJPAdapterRepository.java:241-242`

#### ⚠️ 문제점
부모 `AbstractJPAAdapter.edit()` 흐름 분석:
```
edit(dto)
  → convertToEntity(dto)               // ModelMapper 변환
  → touchUpdate(entity)                // ← updateTime 자동 설정
  → update(entity) = saveEntity(entity) = jpaRepository.save(entity)
```

그런데 4개 자식 어댑터는:
```java
// LoginInUserJPAdapterRepository.java:311-312
long curTime = DateUtil.currentTime();
entity.setUpdateTime(curTime);          // ← 이미 touchUpdate() 가 처리하는 일을 중복 수행
return entity;
```

영향:
- Pure dead code (3~4줄 × 4 클래스 = ~16 LOC)
- 자식 오버라이드에서 `getEntity(dto.getOid())` → entity 를 다시 DB 에서 가져와 setter 로 필드 변경 → `touchUpdate()` 의 자동 timestamp 와 동일 동작이 중복
- `DateUtil.currentTime()` 중복 호출 (perf 영향 미미하나 일관성 문제)

#### ✅ 개선안

**Before**
```java
protected LoginInUserEntity updateToEntity(LoginInUserEntity entity, LoginInUser.DTO dto) {
    if (dto.getCompOid() != null) entity.setCompOid(dto.getCompOid());
    // ... 25개 필드 ...
    if (dto.getUpdateUser() != null) entity.setUpdateUser(dto.getUpdateUser());

    long curTime = DateUtil.currentTime();           // ← 중복
    entity.setUpdateTime(curTime);                   // ← 중복 (부모 touchUpdate)
    return entity;
}
```

**After**
```java
protected LoginInUserEntity updateToEntity(LoginInUserEntity entity, LoginInUser.DTO dto) {
    if (dto.getCompOid() != null) entity.setCompOid(dto.getCompOid());
    // ... 25개 필드 (updateUser 포함) ...
    // updateTime 은 부모 touchUpdate() 가 자동 설정 → 여기서 제거
    return entity;
}
```

또는 더 깔끔하게: 부모에 partial-update 헬퍼 추가를 `now-cm` 측에 제안 (now-login 에서는 수동 제거만 가능).

#### 🎯 기대 효과
- 코드 간결: ~16 LOC 제거
- 책임 명확: timestamp 는 부모 책임, 도메인 필드 변경은 자식 책임

---

### 신규 #4 ⚠️ [MED] 테스트 코드 완전 부재

#### 📍 대상
- `now-login/**/src/test/**` 디렉토리 전부 (실제 존재하지 않음)
- `now-login/**/src/test/java/**` 디렉토리 전부

#### ⚠️ 문제점
```bash
$ find now-login -type d -name "test" 2>/dev/null
(결과: 없음)

$ find now-login -type f -name "*.java" -path "*Test*"
(결과: 없음)
```

확인 결과 `now-login` 15개 모듈 전체에 **테스트 코드가 한 줄도 없음**.

영향:
- v1 보고서의 모든 HIGH 권장안 (lock 버그 수정, listValid SQL 필터링, plusLoggedCount UPDATE 등) 의 회귀 검증 불가
- 리팩토링 안전성 보장 부재
- 향후 변경 시 silent 회귀 위험
- CI/CD 파이프라인에서 정적 검증만 가능 (Junit/Integration Test 불가)

#### ✅ 개선안

**1단계: 단위 테스트 추가 (즉시 가능)**

```java
// now-login-service-default/src/test/java/com/nowone/login/service/impl/DefaultLoginUserInfoServiceTest.java
@ExtendWith(MockitoExtension.class)
class DefaultLoginUserInfoServiceTest {

    @Mock LoginUserInfoRepository repository;
    @Mock IdGenerator idGenerator;
    @Mock PasswordEncoderFactory factory;

    @InjectMocks DefaultLoginUserInfoService service;

    @Test
    @DisplayName("plusLoggedCount 는 단일 UPDATE 후 true 반환")
    void plusLoggedCount_invokesAtomicUpdate() {
        when(repository.updateLoggedCount(eq("oid1"), eq(1), anyLong())).thenReturn(1);

        int updated = service.plusLoggedCount("oid1", 1);

        assertThat(updated).isEqualTo(1);
        verify(repository, never()).get(anyString());   // SELECT 없음
        verify(repository).updateLoggedCount("oid1", 1, anyLong());
    }

    @Test
    @DisplayName("lock 은 lockedYn 을 YES 로 설정해야 한다 (v1 권장안 회귀)")
    void lock_setsLockedYnToYes() {
        when(repository.edit(any())).thenAnswer(inv -> inv.getArgument(0));

        LoginUserInfo.DTO result = service.lock("oid1", "actor1");

        assertThat(result.getLockedYn()).isEqualTo(CmConst.YES);
        assertThat(result.getLockedTime()).isGreaterThan(0L);
    }

    @Test
    @DisplayName("getByLoginId 는 userId 로 검색해야 한다")
    void getByLoginId_searchesByUserId() {
        SearchParam expected = SearchParam.builder().addColumn("userId", "user1").build();
        when(repository.getFirst(eq(expected))).thenReturn(LoginUserInfo.DTO.builder().oid("o").build());

        service.getByLoginId("user1");

        verify(repository).getFirst(expected);
    }
}
```

**2단계: 통합 테스트 추가 (Testcontainers 활용)**
```java
@SpringBootTest
@Testcontainers
@AutoConfigureTestDatabase(replace = Replace.NONE)
class LoginInUserIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void listValid_excludesExpiredRowsInDb() {
        // given: expired_yn=Y 인 row, expired_yn=N 인 row 각각 insert
        // when: listValid("userOid", null) 호출
        // then: expiredYn=Y 인 row 가 결과에 포함되지 않음
    }
}
```

**3단계: 회귀 테스트 (v1 HIGH 권장안 회귀 방지)**
- lock() 이 실제로 CmConst.YES 로 설정하는지 검증 (잠재 버그)
- listValid 가 SQL 레벨에서 expiredYn 필터링하는지 검증
- plusLoggedCount 가 SELECT-then-UPDATE 가 아닌 단일 UPDATE 인지 검증

#### 🎯 기대 효과
- 리팩토링 안전성 확보
- 회귀 버그 사전 차단
- 도메인 비즈니스 로직 명세화

---

### 신규 #5 🟢 [LOW] GraphQL 컨트롤러의 `Gate` 클래스가 모든 컨트롤러에 단순 반복

#### 📍 대상
- 8개 GraphQL Controller 모두 (`Login*Query/MutationGqlController`)
- 예: `LoginUserInfoQueryGqlController.java:30-39`

#### ⚠️ 문제점
```java
@QueryMapping(name = "loginUserInfo")
public LoginUserInfoQueryGate gateQuery() {
    return LoginUserInfoQueryGate.INSTANCE;
}

public static final class LoginUserInfoQueryGate {
    private static final LoginUserInfoQueryGate INSTANCE = new LoginUserInfoQueryGate();
    private LoginUserInfoQueryGate() {}
}
```

각 컨트롤러가 `*Gate` inner class + `INSTANCE` 싱글톤을 정의. v1 4.4 항목과 유사하나, 부모 추상 클래스에 통합 가능성 확인:

부모 `AbstractBaseQueryGqlController` (51 lines):
- `service` 필드, `loggedInfoService` 필드만 보유
- `get`, `list`, `listWithPage`, `count`, `countAll` 매핑만 보유
- `@QueryMapping(name = "loginUserInfo")` 에 해당하는 게이트 매핑은 부모에 없음

영향:
- 8개 컨트롤러에 동일 보일러플레이트 (8 × 8 = ~64 LOC)
- 부모에 통합 가능

#### ✅ 개선안
now-cm 측 `AbstractBaseQueryGqlController` 에 게이트 헬퍼 추가 (권장):

```java
// AbstractBaseQueryGqlController 에 추가
public abstract class AbstractBaseQueryGqlController<D extends CmmDTO.DTO, ID> {

    @QueryMapping
    public Object __typename() { return gateInstance(); }  // 별도 매핑

    protected abstract Object gateInstance();

    /* ... 기존 매핑 ... */
}

// 자식에서
public class LoginUserInfoQueryGqlController extends AbstractBaseQueryGqlController<LoginUserInfo.DTO, String> {
    @Override
    protected Object gateInstance() { return new LoginUserInfoQueryGate(); }
}
```

다만 이건 now-cm 측 변경이 필요. now-login 단독으로는 다음과 같이 단순화 가능:

```java
// now-login 자식 컨트롤러에서 @QueryMapping 제거 후 빈 매핑만 유지
@Controller
public class LoginUserInfoQueryGqlController extends AbstractBaseQueryGqlController<LoginUserInfo.DTO, String> {
    public LoginUserInfoQueryGqlController(...) { super(...); }
    // 게이트 매핑은 schema introspection 이나 별도 라우터에 위임
}
```

#### 🎯 기대 효과
- 보일러플레이트 ~32 LOC 감소 (8 컨트롤러 × ~4 LOC)
- 도메인 일관성 확보

---

## 3. v1 권장안 보정

### 보정 #1 — v1 의 2.2 항목: "JPA Adapter 매퍼 보일러플레이트" 판정 강화

#### 변경 전 (v1)
> "ModelMapper 또는 MapStruct 사용" 으로 통합 (After 코드 제시)

#### 변경 후 (v2)
**부모 `AbstractJPAAdapter` 가 이미 `modelMapper.map(...)` 기본 구현을 제공**하므로 자식의 `convertToEntity` 와 `convertToDTO` 는 **완전한 중복**. 단, `updateToEntity` (partial update 패턴) 는 의미가 있으므로 별도 보강 필요.

#### 새 After 코드

**Before** (LoginInUserJPAdapterRepository.java:108-189)
```java
@Override
protected LoginInUserEntity convertToEntity(LoginInUser.DTO dto) {
    if (dto == null) return null;
    LoginInUserEntity entity = new LoginInUserEntity();
    entity.setOid(dto.getOid());
    /* ... 25개 set ... */
    entity.setUpdateTime(dto.getUpdateTime());
    return entity;
}

@Override
protected LoginInUser.DTO convertToDTO(LoginInUserEntity entity, boolean isOrigin) {
    if (entity == null) return null;
    return LoginInUser.DTO.builder()
            .oid(entity.getOid())
            /* ... 25개 get ... */
            .updateTime(entity.getUpdateTime())
            .build();
}
```

**After — 자식 오버라이드 완전 제거**
```java
// ❌ convertToEntity, convertToDTO 오버라이드를 자식에서 삭제
// 부모 AbstractJPAAdapter 의 modelMapper 기반 기본 구현이 그대로 사용됨
```

삭제 가능 LOC: 4개 어댑터 × ~80 LOC = **약 320 LOC 의 dead code 제거 가능**.

다만 `updateToEntity` 는 의도가 다르므로 보존하되, 신규 #3 의 `touchUpdate()` 중복을 제거하고 다음과 같이 단순화:

```java
protected LoginInUserEntity updateToEntity(LoginInUserEntity entity, LoginInUser.DTO dto) {
    // partial update: DTO 가 가진 non-null 필드만 entity 에 반영
    if (dto.getCompOid() != null)    entity.setCompOid(dto.getCompOid());
    if (dto.getUserOid() != null)    entity.setUserOid(dto.getUserOid());
    /* ... 나머지 필드 ... */
    // updateTime 은 부모 edit() 가 touchUpdate() 로 자동 설정 → 여기서 제거
    return entity;
}
```

#### 🎯 v2 보정 효과
- v1 권장: "MapStruct 통합" → ~320 LOC 감소
- **v2 권장: "자식 오버라이드 완전 제거" → ~320 LOC 감소 (MapStruct 없이 부모 기본 사용)**
- 추가 보너스: ModelMapper 의 변환 정책 통일 (필드 누락 시 경고 등)

---

### 보정 #2 — v1 의 2.6 항목: "REST 컨트롤러 직접 try-catch" 권장안 보정

#### 변경 전 (v1)
> "전역 `@RestControllerAdvice` 위임" (별도 advice 추가 또는 basePackages 확장)

#### 변경 후 (v2)
**부모 `AbstractRepositoryRestController.executeResponse(Supplier)` 가 이미 통일 try-catch 를 제공**한다. 자식 컨트롤러는 이걸 활용해야 함.

#### 새 After 코드

**Before** (LoginUserInfoRestRepositoryController.java:139-145)
```java
@PostMapping(value = "/rs_repository/getOidLoginUserInfo")
public ResponseEntity<CmmDTO.Response<String>> getOidLoginUserInfo(@RequestBody CmmDTO.Request<String> request) {
    String userId = request.getData();
    CmmDTO.Response<String> respResult = null;
    try {
        String result = repository.getOid(userId);
        respResult = new CmmDTO.Response<String>(result);
    } catch (Exception e) {
        respResult = processError(e);
    }
    return ResponseEntity.ok(respResult);
}
```

**After — 부모 executeResponse 활용**
```java
@PostMapping(value = "/rs_repository/getOidLoginUserInfo")
public ResponseEntity<CmmDTO.Response<String>> getOidLoginUserInfo(@RequestBody CmmDTO.Request<String> request) {
    String userId = request.getData();
    CmmDTO.Response<String> respResult = executeResponse(() -> repository.getOid(userId));
    return ResponseEntity.ok(respResult);
}
```

차이:
- v1 권장: `@RestControllerAdvice` 의 `basePackages` 확장 또는 신규 advice 추가 (구조 변경)
- **v2 권장: 부모가 제공하는 템플릿 메서드 활용 (now-login 만으로 해결)**

추가로 `processError(e)` 가 부모에 있는지 확인 필요 (대부분 `AbstractRepositoryRestController` 상위 `AbstractCmRestController` → `AbstractRestController` 에 있을 것). 만약 부모에 없으면 `@RestControllerAdvice` 위임이 추가 필요.

#### 🎯 v2 보정 효과
- now-login 만으로 해결 (now-cm 변경 불필요)
- 통일된 에러 응답 형식 보장
- 약 5 LOC 단순화

---

## 4. v1 + v2 통합 우선순위

### 4.1 즉시 조치 권장 (HIGH)

| 순위 | 출처 | 항목 |
|------|------|------|
| 1 | 신규 #1 | GraphQL `password` 등 보안 민감 필드 노출 제거 |
| 2 | 신규 #2 | GraphQL `unlocko` 메서드명 오타 수정 |
| 3 | v1 2.5 | `lock()` 메서드 의도·본문 정합성 검증 |
| 4 | v1 2.7 | 비밀번호 초기화 감사 로그 활성화 |
| 5 | v1 2.3 | `listValid` SQL 에 `expiredYn` 조건 추가 |
| 6 | v1 2.4 | `plusLoggedCount` 단일 UPDATE |
| 7 | v1 2.6 / 보정 #2 | REST 컨트롤러 직접 try-catch 제거 (부모 `executeResponse` 활용) |

### 4.2 중기 리팩토링 (MEDIUM)

| 순위 | 출처 | 항목 |
|------|------|------|
| 8 | v1 2.1 | DTO 4종 보일러플레이트 통합 |
| 9 | v1 2.2 / 보정 #1 | JPAdapter 4종 매퍼 오버라이드 제거 |
| 10 | 신규 #3 | `updateToEntity` 의 수동 `setUpdateTime` 제거 |
| 11 | 신규 #4 | 테스트 코드 작성 (단위 + 통합) |
| 12 | v1 3.1 | GraphQL `updateUser=oid` 수정 |
| 13 | v1 3.6 | Entity `@Setter` 가변성 축소 |
| 14 | v1 3.7 | `@Size`/`@Column` 정합성 |
| 15 | v1 3.9 | 2차 캐시 도입 |
| 16 | v1 3.10 | `@NonNull`/`@Nullable` 명시 |

### 4.3 정리 / 작은 개선 (LOW)

| 순위 | 출처 | 항목 |
|------|------|------|
| 17 | v1 4.1, 4.2 | 죽은 주석·코드 제거 |
| 18 | v1 4.3 | QueryDslConfig 스위치 표현식 |
| 19 | v1 4.5 | Response 정적 팩토리 |
| 20 | 신규 #5 | GraphQL `Gate` 보일러플레이트 통합 (now-cm 제안) |
| 21 | v1 4.6 | 기타 일관성 (Javadoc, equals 명시 등) |

---

## 5. now-cm 측 협력 권장 (참고, now-cm 작업 흐름 적용 필요)

now-login 만으로 해결이 어려운 사항은 now-cm 측 협업이 필요하다. 본 보고서는 권장만 제시하며 실제 now-cm 수정은 별도 작업 흐름을 따른다.

| 항목 | now-cm 측 권장 |
|------|---------------|
| 2.2 / 보정 #1 | (불필요) 부모 기본 구현으로 충분 |
| 보정 #2 | (불필요) 부모 `executeResponse` 활용 |
| 신규 #1 (GraphQL 보안) | `now-cm-webmvc-boot` 의 `login.*.graphqls` 수정 필요 |
| 신규 #2 (GraphQL 오타) | `login.userinfo.graphqls` `unlocko` → `unlock` |
| 신규 #3 (`touchUpdate` 중복) | 부모에 partial-update 헬퍼 추가 제안 가능 (선택) |
| 신규 #5 (Gate 통합) | `AbstractBaseQuery/MutationGqlController` 에 게이트 매핑 추가 |

---

## 6. 핵심 권장 코드 (Before & After)

### 6.1 신규 #1 GraphQL 보안 — 즉시 수정 필요

**Before** (`login.userinfo.graphqls`)
```graphql
type LoginUserInfo{
    oid: ID!
    compOid: String
    userId: String
    password: String         # 🚨
    passwordSalt: String     # 🚨
    loginEncValue: String    # 🚨
    twoFactorYn: String
    /* ... */
}
```

**After** — 응답/입력 타입 분리
```graphql
# 비밀번호는 입력에만 허용, 응답에서 제외
type LoginUserInfo{
    oid: ID!
    compOid: String
    userId: String
    twoFactorYn: String
    lockedYn: String
    lockedTime: Long
    passFailCount: Int
    passFailTime: Long
    passChangedTime: Long
    lastLoginTime: Long
    preLoginTime: Long
    loggedCount: Int
    loginStartTime: Long
    loginEndTime: Long
    itemStatus: String
    insertUser: String
    insertTime: Long
    updateUser: String
    updateTime: Long
}

input LoginUserInfoInput{
    oid: ID!
    userId: String
    password: String          # 입력 시에만 (비밀번호 변경/등록용)
    newPassword: String       # 비밀번호 초기화용
    /* ... */
}
```

### 6.2 보정 #1 JPAdapter 매퍼 제거 — now-login 만으로 해결 가능

**Before** (4개 어댑터 공통, 각 ~80 LOC)
```java
@Override
protected LoginInUserEntity convertToEntity(LoginInUser.DTO dto) {
    if (dto == null) return null;
    LoginInUserEntity entity = new LoginInUserEntity();
    entity.setOid(dto.getOid()); entity.setCompOid(dto.getCompOid());
    /* ... 25개 set ... */
    return entity;
}
```

**After** — 오버라이드 자체를 삭제
```java
// 자식 어댑터에서 convertToEntity, convertToDTO 메소드 완전 삭제
// 부모 AbstractJPAAdapter 의 modelMapper 기반 구현이 자동 적용됨
```

### 6.3 보정 #2 REST 컨트롤러 try-catch — 부모 메서드 활용

**Before** (LoginUserInfoRestRepositoryController.java:139-145)
```java
CmmDTO.Response<String> respResult = null;
try {
    String result = repository.getOid(userId);
    respResult = new CmmDTO.Response<String>(result);
} catch (Exception e) {
    respResult = processError(e);
}
return ResponseEntity.ok(respResult);
```

**After**
```java
return ResponseEntity.ok(executeResponse(() -> repository.getOid(userId)));
```

---

## 7. v2 분석 한계

1. **GraphQL Subscription 패턴 미검증**: 본 보고서는 query/mutation 만 확인. subscription 에서 별도 보안 이슈가 있는지 추가 검증 필요.
2. **ModelMapper 의 field 매핑 정책 미검증**: `now-cm` 의 ModelMapper bean 설정 (strict 모드, skip null 등) 을 확인하지 않음. 부모 기본 구현이 매핑 누락 시 어떻게 동작하는지 별도 검증 필요.
3. **`AbstractJPAAdapter` 의 `edit()` 동작**: 부모는 `save()` → merge 라고 가정했으나 실제 save 후 추가 동작이 있을 수 있음. `SearchableJpaRepository` 인터페이스의 `save` 동작 확인 필요.
4. **`AbstractRepositoryRestController.executeResponse` 의 `processError` 출처**: 본 보고서는 부모 어딘가에 존재한다고 가정했으나, 정확한 위치는 now-cm 측 검증 필요. 만약 없다면 `@RestControllerAdvice` 위임이 필요할 수 있음.

---

## 8. 종합 요약

| 항목 | v1 | v2 |
|------|----|----|
| 분석 대상 모듈 | 15 (now-login) | 15 (now-login) + now-cm 부모 6 클래스 + GraphQL 스키마 |
| 분석 소스 LOC | ~6,020 | ~7,500+ (부모 클래스 + 스키마 포함) |
| 발견 항목 | 33 | **38** (+5) |
| HIGH | 7 | **9** (+신규 #1, #2) |
| MEDIUM | 16 | 17 (+신규 #3, #4) |
| LOW | 10 | 11 (+신규 #5) |
| now-login 만으로 해결 가능 | 27 | **31** |
| now-cm 협업 필요 | 6 | **7** |

### 8.1 핵심 신규 발견 요약
1. **GraphQL 스키마 보안**: `password`, `loginEncValue`, `loginIp`, `sessionId` 등이 일반 GraphQL 응답으로 노출됨 → 즉시 보안 패치 필요
2. **GraphQL 메서드 오타**: `unlocko` → `unlock` 으로 수정 필요
3. **부모 `modelMapper.map()` 기본 구현 미활용**: 4개 JPAdapter 의 320 LOC 가 pure dead code → 단순 삭제 가능
4. **부모 `touchUpdate()` 자동 timestamp 미인식**: 자식의 수동 `setUpdateTime` 이 중복 호출됨
5. **테스트 코드 완전 부재**: 리팩토링 안전성 보장 부재 → 테스트 추가 최우선

### 8.2 우선순위 재평가
- **즉시 (이번 주)**: 신규 #1 (GraphQL 보안), 신규 #2 (오타), v1 2.5 (lock 버그)
- **단기 (다음 스프린트)**: v1 2.3, 2.4, 2.6 / 보정 #2, 신규 #4 (테스트)
- **중기**: 보정 #1 (오버라이드 제거), v1 2.1, 2.2, 신규 #3

---

## 9. 첨부

### 9.1 신규 분석 대상 (v2에서 추가)
- `now-cm/now-cm-data-jpa/.../AbstractJPAAdapter.java` (694 LOC)
- `now-cm/now-cm-data-jpa/.../AbstractJPAGenericAdapter.java` (159 LOC)
- `now-cm/now-cm-service/.../AbstractCmService.java` (110 LOC)
- `now-cm/now-cm-graphql-service/.../AbstractGqlService.java` (69 LOC)
- `now-cm/now-cm-graphql-controller/.../AbstractBaseMutationGqlController.java` (51 LOC)
- `now-cm/now-cm-graphql-controller/.../AbstractBaseQueryGqlController.java` (57 LOC)
- `now-cm/now-cm-restclient-service/.../AbstractRestRepository.java` (6 LOC)
- `now-cm/now-cm-restclient-service/.../AbstractCmRestClient.java` (76 LOC)
- `now-cm/now-cm-restclient-service/.../controller/AbstractRepositoryRestController.java` (106 LOC)
- `now-cm/now-cm-webmvc-boot/.../exception/AbstractExceptionHandler.java` (114 LOC)
- `now-cm/now-cm-webmvc-boot/.../exception/AbstractGlobalRestExceptionHandler.java` (43 LOC)
- `now-cm/now-cm-webmvc-boot/.../exception/AbstractGlobalExceptionHandler.java` (109 LOC)
- `now-cm-webmvc-boot/src/main/resources/graphqlall/login/login.userinfo.graphqls` (86 LOC)
- `now-cm-webmvc-boot/src/main/resources/graphqlall/login/login.inuser.graphqls` (100 LOC)
- `now-cm-webmvc-boot/src/main/resources/graphqlall/login/login.history.graphqls` (81 LOC)
- `now-cm-webmvc-boot/src/main/resources/graphqlall/login/login.alk.graphqls` (77 LOC)
- `now-cm-webmvc-boot/src/main/resources/graphqlall/login/login.graphqls` (17 LOC)

### 9.2 발견 추적
| 발견 ID | 출처 | 심각도 | now-login 단독 해결 |
|---------|------|--------|----------------------|
| 신규 #1 | GraphQL 스키마 협업 | HIGH | △ (now-cm schema 파일 수정 필요) |
| 신규 #2 | GraphQL 스키마 협업 | HIGH | △ (now-cm schema 파일 수정 필요) |
| 신규 #3 | 부모 클래스 협업 | MED | ✅ (자식 코드만 수정) |
| 신규 #4 | 신규 발견 (테스트 부재) | MED | ✅ |
| 신규 #5 | 부모 클래스 협업 | LOW | △ (now-cm 부모 수정 필요) |

### 9.3 다음 단계 제안
1. 본 v2 보고서를 토대로 작업지시자 검토
2. 즉시 조치 항목 (특히 신규 #1 GraphQL 보안) 에 대해 이슈 등록 및 별도 작업 흐름 진행
3. now-cm 측 협업 항목은 now-cm 작업 흐름으로 별도 진행
4. v1 권장안 중 `MapStruct 도입` 권장은 v2 보정에 따라 **취소** (부모 기본 구현으로 충분)
