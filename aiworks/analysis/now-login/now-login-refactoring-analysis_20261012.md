# now-login 리팩토링 분석 보고서

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-12 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-login` 전체 (15 모듈, 73 Java 소스, 약 6,020 LOC) |
| 작업 성격 | **분석·제안 단계 (실제 코드 수정 없음)** |

---

## 0. 개요

### 0.1 분석 배경
작업지시자 요청에 따라 `now-login` 프로젝트의 사용자 로그인 도메인 모듈을 정적 분석했다. 이 모듈은 `DTO → Repository Interface → JPA/REST Adapter → Service Interface → Default Service → GraphQL/REST Controller → InterService → WebMVC Server` 의 표준 레이어드 아키텍처를 따른다.

본 보고서는 **개선 제안 정리**이며, 실제 소스 수정은 포함하지 않는다. AGENTS.md 규칙에 따라 실제 리팩토링을 진행하려면 GitHub Issue 등록 → 작업지시자 승인 → 수행 계획서 → 구현 계획서 순서가 필요하다.

### 0.2 분석 기준
1. 코드 악취 및 가독성 (Code Smells & Readability)
2. 성능 및 비효율성 (Performance & Efficiency)
3. Modern Java & Spring Best Practices
4. 예외 처리 및 견고성 (Exception Handling & Reliability)

### 0.3 심각도 분류
- 🚨 **HIGH** : 보안 / 안정성에 직접 영향
- ⚠️ **MEDIUM** : 유지보수성 / 확장성에 영향
- 🟢 **LOW** : 코드 정리 수준

---

## 1. 분석 대상 구조

```
now-login/  (총 15 모듈, 73 Java 소스, 약 6,020 LOC)
├── now-login-cmm                       4 DTO + 1 Enum (~1,320 LOC)
├── now-login-persistence               4 Repository 인터페이스 (~127 LOC)
├── now-login-persistence-jpa           4 Entity + 4 JPA Repo + 4 Adapter (~1,229 LOC)
├── now-login-persistence-rest          4 REST Remote Repository (~303 LOC)
├── now-login-persistence-rest-controller
│                                        4 REST Controller (~550 LOC)
├── now-login-service                   4 Service 인터페이스 (~200 LOC)
├── now-login-service-default           4 Default Service (~516 LOC)
├── now-login-graphql-service           4 GqlService 인터페이스 (~116 LOC)
├── now-login-graphql-service-default   4 Default GqlService (~225 LOC)
├── now-login-graphql-service-default-controller
│                                        8 GqlController (~393 LOC)
├── now-login-inter                     3 InterService 인터페이스 (~91 LOC)
├── now-login-inter-default             3 Default InterService (~169 LOC)
└── now-login-webmvc-server             4 Config + 4 Exception Handler (~232 LOC)
```

### 1.1 엔티티 / DTO 매핑 요약

| DTO | Entity | 인터페이스 Adapter | Default Service |
|-----|--------|-------------------|-----------------|
| `LoginUserInfo` | `LoginUserInfoEntity` | `LoginUserInfoJPAdapterRepository` | `DefaultLoginUserInfoService` |
| `LoginInUser`   | `LoginInUserEntity`   | `LoginInUserJPAdapterRepository`   | `DefaultLoginInUserService` |
| `LoginHistory`  | `LoginHistoryEntity`  | `LoginHistoryJPAdapterRepository`  | `DefaultLoginHistoryService` |
| `LoginAlk`      | `LoginAlkEntity`      | `LoginAlkJPAdapterRepository`      | `DefaultLoginAlkService` |

4개 엔티티는 동일한 레이어드 흐름(`cmm → persistence → persistence-jpa → service → service-default → graphql-*`)을 따른다.

### 1.2 발견 항목 요약 (총 33건)

| # | 심각도 | 분류 | 항목 | 대상 라인 |
|---|--------|------|------|-----------|
| 1 | 🚨 HIGH | 가독성 | DTO 4종 보일러플레이트 Event/Id/DTO/Input/Request/Response 6중 중복 (~1,320 LOC) | `cmm/dto/Login*.java` |
| 2 | 🚨 HIGH | 가독성 | JPA Adapter `convertToEntity/convertToDTO/updateToEntity` 4종 매핑 보일러플레이트 (~700 LOC) | `persistence/jpa/Login*JPAdapterRepository.java` |
| 3 | 🚨 HIGH | 성능 | `listValid` 의 메모리 필터링 (DB에서 expiredYn 조건 누락) | `DefaultLoginInUserService.java:99-131` |
| 4 | 🚨 HIGH | 성능 | `plusLoggedCount` 의 SELECT-then-UPDATE (동시성·N+1 위험) | `DefaultLoginUserInfoService.java:169-186` |
| 5 | 🚨 HIGH | 견고성 | 잠재적 lock 버그 (`lock()` 과 `unlock()` 가 동일한 `CmConst.NO`) | `DefaultLoginUserInfoService.java:189-215` |
| 6 | 🚨 HIGH | 견고성 | REST 컨트롤러의 직접 `try-catch(Exception)` 로 일관성 깨짐 | `LoginUserInfoRestRepositoryController.java:140-145` |
| 7 | 🚨 HIGH | 견고성 | `DefaultLoginUserInfoGqlService.initPassword()` 의 broad catch + 로그 누락 | `DefaultLoginUserInfoGqlService.java:107-117` |
| 8 | ⚠️ MED | 가독성 | GraphQL 컨트롤러의 `updateUser = oid` (감사추적 불가) | `LoginUserInfoMutationGqlController.java:60,66` |
| 9 | ⚠️ MED | 가독성 | Magic string `"INIT"`, `"Y"`, `"N"` 직접 사용 (LoginEnum 미활용) | `DefaultLoginUserInfoService.java:124,196,210` |
| 10 | ⚠️ MED | 가독성 | 모든 클래스에 `// 소스 생성후 추가된 메소드  =========================================================` 단순 구분선 주석 | 다수 |
| 11 | ⚠️ MED | 가독성 | `@RestControllerAdvice` 가 있는데도 컨트롤러에서 직접 try-catch | 4개 REST Controller |
| 12 | ⚠️ MED | 모던자바 | ModelMapper 가 의존성 주입되지만 활용되지 않음 (수동 매핑) | 4개 JPAdapterRepository |
| 13 | ⚠️ MED | 모던자바 | Entity 가 `@Setter` 로 모두 가변 | 4개 Entity |
| 14 | ⚠️ MED | 모던자바 | `for` 루프 + ArrayList (Stream API 미사용) | `DefaultLoginInUserService.listValid():124-128` |
| 15 | ⚠️ MED | 성능 | Lookup 쿼리에 SearchParam 사용 (인덱스 보장 약함) | `DefaultLoginUserInfoService.getByLoginId():161-166` |
| 16 | ⚠️ MED | 가독성 | GraphQL 게이트 패턴(`*Gate.INSTANCE`) 단순 보일러플레이트 | 8개 GraphQL Controller |
| 17 | ⚠️ MED | 견고성 | JPA Adapter 의 null-check 반복 (~25번) | 4개 JPAdapterRepository.updateToEntity |
| 18 | ⚠️ MED | 견고성 | `@Size` vs `@Column length` 불일치 가능성 | `LoginUserInfoEntity.userId` 외 |
| 19 | ⚠️ MED | 견고성 | `@Setter + @EqualsAndHashCode(of="oid")` 조합의 동등성 함정 | 4개 Entity |
| 20 | ⚠️ MED | 견고성 | JPA `@Transactional` 의 self-invocation 문제 가능성 | 4개 Adapter.edit/remove |
| 21 | ⚠️ MED | 성능 | 2차 캐시 부재 (반복 lookup 시 DB Hit) | 전반 |
| 22 | ⚠️ MED | 모던자바 | `@NonNull` / `@Nullable` 명시 부재 | 전반 |
| 23 | 🟢 LOW | 가독성 | 모든 클래스의 죽은 `// @Autowired`, `// @Resource` 주석 잔존 | 13+ 클래스 |
| 24 | 🟢 LOW | 가독성 | 주석 처리된 죽은 `getJoinName`, `getColumnName` 등 메서드 잔존 | 4개 JPAdapterRepository |
| 25 | 🟢 LOW | 모던자바 | `QueryDslConfig.queryDslSQLTemplates()` 의 13중 if-else 체인 | `QueryDslConfig.java:54-88` |
| 26 | 🟢 LOW | 가독성 | 패키지 구조 일관성 부족 (`com.nowone.login` vs `com.nowone.web.mvc.spring`) | webmvc-server 모듈 |
| 27 | 🟢 LOW | 가독성 | Javadoc 거의 전무 | 다수 |
| 28 | 🟢 LOW | 견고성 | `DTO.Request`, `DTO.Response` 4종의 정적 필드 없이 매번 신규 생성 | 4개 DTO |
| 29 | 🟢 LOW | 모던자바 | try-with-resources / 자원 해제 보장 부재 (try-catch만 사용) | REST Controller `getOidLoginUserInfo` |
| 30 | 🟢 LOW | 견고성 | `DTO.getStatus()` 가 `LoginEnum.Status.valueOf(loginStatus)` 직접 호출 (NPE 위험) | `LoginUserInfo.DTO.java:147-149` |
| 31 | 🟢 LOW | 가독성 | 인터페이스의 `@Resource(name="${bean...}")` 주석이 실제 활성 주입 어노테이션과 충돌 | `LoginUserInfoService.java:18` 외 |
| 32 | 🟢 LOW | 견고성 | `RestClient` 의 응답 에러 처리 일관성 부재 (예외 발생 vs 객체 반환) | REST Repository |
| 33 | 🟢 LOW | 가독성 | 매직넘버 `0L` 다수 사용 (`builder.lockedTime(0L)`, `lastConnTime(0L)` 등) | 다수 |

---

## 2. 🚨 HIGH 위험 상세 분석

### 2.1 [HIGH] DTO 4종 보일러플레이트 Event/Id/DTO/Input/Request/Response 중복

#### 📍 대상
- `now-login-cmm/src/main/java/com/nowone/login/cmm/dto/LoginInUser.java` (368 LOC)
- `now-login-cmm/src/main/java/com/nowone/login/cmm/dto/LoginUserInfo.java` (334 LOC)
- `now-login-cmm/src/main/java/com/nowone/login/cmm/dto/LoginHistory.java` (317 LOC)
- `now-login-cmm/src/main/java/com/nowone/login/cmm/dto/LoginAlk.java` (303 LOC)
- 합계: **~1,320 LOC**

#### ⚠️ 문제점
4개 DTO 클래스가 모두 동일한 구조를 갖는다. 각각 다음 8개 멤버 클래스를 정의한다.
- `Event extends AbstractEvent<DTO>` — 4중 생성자 체이닝 + `getTargetType()` + `getTargetOid()`
- `Id` — `@Getter/@EqualsAndHashCode` + 단일 `String oid` 필드
- `DTO extends CmmDTO.DTO` — ~15~25개 필드 + `isYn/isUse/etc` 헬퍼
- `Input extends CmmDTO.Input` — DTO 와 동일 필드 + `toDTO()` 수동 매핑
- `Request` / `RequestInput` — RestClient/Rsocket 전송용
- `Response` / `ResponseInput` — 4개 오버로드 생성자 + boolean `valid`

예시:
```java
// 4개 DTO 모두 동일하게 다음 패턴을 가진다.
public static class Event extends AbstractEvent<DTO> {
    public static final String ADD = CmConst.Event.ADD;
    public static final String EDIT = CmConst.Event.EDIT;
    public static final String REMOVE = CmConst.Event.REMOVE;

    public Event(String eventType)               { this(eventType, null); }
    public Event(String eventType, DTO dto)      { this(eventType, dto, null); }
    public Event(String eventType, DTO dto, DTO paramDTO)        { this(eventType, dto, paramDTO, null); }
    public Event(String eventType, DTO dto, DTO paramDTO, Map<String, Object> data) {
        super(eventType, dto, paramDTO, data);
    }

    @Override public String getTargetType() { return TYPE; }
    @Override public String getTargetOid()  { return dto == null ? null : dto.getOid(); }
}
```

`Input.toDTO()` 는 모든 필드를 일일이 빌더로 매핑한다 (약 25개 라인이 4개 클래스에서 동일하게 반복).
```java
// LoginUserInfo.Input.toDTO() (34 LOC)
public DTO toDTO() {
    return DTO.builder()
            .oid(oid).compOid(compOid).userId(userId).password(password)
            .passwordSalt(passwordSalt).loginStatus(loginStatus)
            .loginEncValue(loginEncValue).twoFactorYn(twoFactorYn)
            .lockedYn(lockedYn).lockedTime(lockedTime)
            .passFailCount(passFailCount).passFailTime(passFailTime)
            .passChangedTime(passChangedTime).lastLoginTime(lastLoginTime)
            .preLoginTime(preLoginTime).loggedCount(loggedCount)
            .loginStartTime(loginStartTime).loginEndTime(loginEndTime)
            .itemStatus(itemStatus) /* ... 25 lines */ .build();
}
```

영향:
- 새 도메인 엔티티 추가 시 ~330 LOC 보일러플레이트 코드 작성 필요
- 필드 추가/명명 변경 시 4~5곳 동기화 필요 → 변경 누락이 silent bug 로 직결
- toDTO() 매핑 누락 시 변환 후 해당 필드만 null 로 침묵
- ~1,320 LOC 의 70~80% 가 실제로는 동일 로직

#### ✅ 개선안

**Before** (현재 4개 DTO 의 보일러플레이트)
```java
public class LoginUserInfo {
    @Getter @ToString @SuperBuilder(toBuilder = true)
    public static class Event extends AbstractEvent<DTO> {
        public static final String ADD = CmConst.Event.ADD;
        public static final String TYPE = "LoginUserInfo";
        public Event(String eventType) { this(eventType, null); }
        public Event(String eventType, DTO dto) { this(eventType, dto, null); }
        public Event(String eventType, DTO dto, DTO paramDTO) { this(eventType, dto, paramDTO, null); }
        public Event(String eventType, DTO dto, DTO paramDTO, Map<String, Object> data) {
            super(eventType, dto, paramDTO, data);
        }
        @Override public String getTargetType() { return TYPE; }
        @Override public String getTargetOid()  { return dto == null ? null : dto.getOid(); }
    }

    @Getter @EqualsAndHashCode @NoArgsConstructor @AllArgsConstructor
    public static class Id implements Serializable { private String oid; }

    @Getter @ToString @SuperBuilder(toBuilder = true) @NoArgsConstructor @AllArgsConstructor
    public static class DTO extends CmmDTO.DTO {
        private String userId; private String password; /* ... 25 fields */ ;
        // 25개 getter 자동 생성, 헬퍼 메서드 4개
    }

    @Getter @Setter @ToString @SuperBuilder(toBuilder = true) @AllArgsConstructor @NoArgsConstructor
    public static class Input extends CmmDTO.Input {
        private String userId; private String password; /* ... 25 fields */ ;
        public DTO toDTO() { return DTO.builder().oid(oid).userId(userId) /* ... 25 lines */ .build(); }
    }

    // Request, RequestInput, Response, ResponseInput 도 동일 패턴
}
```

**After A — 제네릭 기반 추상 DTO (권장)**
```java
// now-login-cmm 에 추가
public abstract class AbstractLoginDto<DTO extends CmmDTO.DTO, INPUT extends CmmDTO.Input> {

    @Getter @ToString @SuperBuilder(toBuilder = true)
    public abstract static class Event<DTO> extends AbstractEvent<DTO> {
        public static final String ADD = CmConst.Event.ADD;
        public static final String EDIT = CmConst.Event.EDIT;
        public static final String REMOVE = CmConst.Event.REMOVE;
        protected Event(String type, DTO dto)                { super(type, dto, null, null); }
        protected Event(String type, DTO dto, DTO param)     { super(type, dto, param, null); }
        protected Event(String type, DTO dto, DTO param, Map<String, Object> data) { super(type, dto, param, data); }
    }

    @Getter @EqualsAndHashCode @NoArgsConstructor @AllArgsConstructor
    public static class Id implements Serializable {
        private static final long serialVersionUID = 1L;
        private String oid;
    }
}
```

**After B — 도메인 DTO 를 모델 + 헬퍼로 분리**
```java
// 1) Model — record 또는 단순 POJO (불변)
public record LoginUserInfoModel(
        String oid, String compOid, String userId, String password,
        String passwordSalt, String loginStatus, /* ... */ ) {}

// 2) DTO — LoginUserInfoModel + 감사로그/auditing 필드 상속
@SuperBuilder(toBuilder = true)
public class LoginUserInfoDTO extends CmmDTO.DTO implements LoginUserInfoModel { ... }

// 3) Input — GraphQL 입력 (가변, builder)
// toDTO() 는 MapStruct 또는 ModelMapper 로 단일 매퍼 정의
```

**After C — Lombok @Builder + MapStruct 자동 매핑 (가장 추천)**

`Input.toDTO()` 를 직접 작성하지 않고 매퍼 인터페이스로 추출:
```java
@Mapper(componentModel = "spring")
public interface LoginUserInfoMapping {
    LoginUserInfoDTO toDTO(LoginUserInfoInput input);
}
```

도메인당 매퍼 1개 정의로 4곳의 `toDTO()` (총 ~120 LOC) 자동화.

#### 🎯 기대 효과
- 가독성: 보일러플레이트 약 1,000 LOC 제거 (75% 감소)
- 유지보수성: 새 도메인 추가 시 약 80% 코드 감소
- 안정성: toDTO 매핑 누락 버그 제거
- 확장성: 공통 인터페이스 도입 시 캐싱 / 검색 / 직렬화 정책 통합 가능

---

### 2.2 [HIGH] JPA Adapter 의 수동 매핑 보일러플레이트 (~700 LOC)

#### 📍 대상
- `persistence/jpa/LoginInUserJPAdapterRepository.java:108-189`
- `persistence/jpa/LoginUserInfoJPAdapterRepository.java:108-173`
- `persistence/jpa/LoginHistoryJPAdapterRepository.java:108-137`
- `persistence/jpa/LoginAlkJPAdapterRepository.java:108-134`

#### ⚠️ 문제점
`AbstractJPAAdapter<DTO, Entity, ID>` 를 상속하면서 `convertToEntity(LoginUserInfo.DTO)` 와 `convertToDTO(LoginUserInfoEntity, boolean)` 를 매번 모든 필드에 대해 수동 매핑한다.

예시 (`LoginInUserJPAdapterRepository.java:108-189`, 82 lines):
```java
@Override
protected LoginInUserEntity convertToEntity(LoginInUser.DTO dto) {
    if (dto == null) return null;
    LoginInUserEntity entity = new LoginInUserEntity();
    entity.setOid(dto.getOid()); entity.setCompOid(dto.getCompOid());
    entity.setUserOid(dto.getUserOid()); entity.setClientOid(dto.getClientOid());
    entity.setLoginIp(dto.getLoginIp()); entity.setAuthMethod(dto.getAuthMethod());
    /* ... 25개 set 반복 ... */
    entity.setCustomInfo(dto.getCustomInfo());
    entity.setInsertTime(dto.getInsertTime());
    return entity;
}
```

`AbstractJPAAdapter` 가 이미 `ModelMapper` 를 의존성 주입받지만, 모든 어댑터에서 직접 무시하고 setter 로 매핑한다.

영향:
- 필드명 오타 시 컴파일 에러가 아니라 silent 버그 (런타임 NPE)
- 필드 추가 시 4곳 (DTO + Entity + Adapter + 매핑) 모두 동기화 필요
- ModelMapper 와 동일한 의존성이 무의미하게 추가됨

#### ✅ 개선안

**Before** (수동 매핑, 82 LOC per adapter)
```java
@Override
protected LoginInUserEntity convertToEntity(LoginInUser.DTO dto) {
    if (dto == null) return null;
    LoginInUserEntity entity = new LoginInUserEntity();
    entity.setOid(dto.getOid());
    /* ... 25 lines ... */
    entity.setUpdateTime(dto.getUpdateTime());
    return entity;
}
```

**After — ModelMapper 또는 MapStruct 사용**
```java
@Repository("loginInUserJPAdapterRepository")
public class LoginInUserJPAdapterRepository
        extends AbstractJPAAdapter<LoginInUser.DTO, LoginInUserEntity, String>
        implements LoginInUserRepository {

    protected final LoginInUserJPARepository jpaRepository;

    public LoginInUserJPAdapterRepository(
            LoginInUserJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(LoginInUser.DTO.class, LoginInUserEntity.class, entityManager, modelMapper, idGenerator);
        this.jpaRepository = jpaRepository;
    }

    // AbstractJPAAdapter 의 기본 구현 사용 (override 불필요)
    // 또는 한 줄로 명시:
    @Override
    protected LoginInUserEntity convertToEntity(LoginInUser.DTO dto) {
        return modelMapper.map(dto, LoginInUserEntity.class);
    }
}
```

부모 `AbstractJPAAdapter` 가 이미 `modelMapper` 필드를 가진다면 **어댑터에서 override 자체를 제거**하는 것이 가장 좋다 (정책 통일).

#### 🎯 기대 효과
- 코드량: 4개 어댑터에서 각각 ~80 LOC 제거 → 약 320 LOC 감소
- 일관성: ModelMapper 의 변환 정책 (null handling, type conversion) 자동 적용
- 안정성: 필드 매핑 누락 시 ModelMapper 경고로 발견 가능
- 성능: 동일 객체를 반복 변환 시 cached type 정보 활용

---

### 2.3 [HIGH] `listValid` 가 DB 조건 누락으로 메모리 필터링

#### 📍 대상
- `service-default/impl/DefaultLoginInUserService.java:99-131`

#### ⚠️ 문제점
```java
@Override
public List<LoginInUser.DTO> listValid(String userOid, String loginDevice) {
    long curTime = DateUtil.currentTime();

    SearchParam searchParam;
    if (StringCheck.isEmpty(loginDevice)) {
        searchParam = SearchParam.builder()
                .addColumn("userOid", userOid)
                .addColumn("maxExpiredTime", String.valueOf(curTime), OpType.GT)
                .addColumn("nextExpiredTime", String.valueOf(curTime), OpType.GT)
                .addSort("insertTime", SortOrderType.ASC)
                .build();
    } else {
        searchParam = SearchParam.builder()
                .addColumn("userOid", userOid)
                .addColumn("maxExpiredTime", String.valueOf(curTime), OpType.GT)
                .addColumn("nextExpiredTime", String.valueOf(curTime), OpType.GT)
                .addColumn("loginDevice", loginDevice, OpType.EQUAL)
                .addSort("insertTime", SortOrderType.ASC)
                .build();
    }

    List<LoginInUser.DTO> list = list(searchParam);

    List<LoginInUser.DTO> validList = new ArrayList<>();
    for (LoginInUser.DTO dto : list) {
        if (!dto.isExpired()) {                       // expiredYn='Y' 메모리 필터링
            validList.add(dto);
        }
    }
    return validList;
}
```

문제점:
1. `expired_yn = 'N'` 조건이 SQL 에 포함되지 않음 → DB에서 만료된 row 도 모두 조회한 뒤 메모리에서 버림.
2. 동일 사용자·디바이스로 long-running 세션이 많으면 네트워크/메모리 비용 증가.
3. `for` 루프 + 수동 `ArrayList.add` 는 Stream API 대비 비현대적.

영향:
- 데이터 양에 비례한 불필요한 DB Hit, 네트워크 전송, 메모리 점유
- 1회 listValid 호출이 row N개를 DB→앱→메모리 순회 → O(N) 시간

#### ✅ 개선안

**Before**
```java
List<LoginInUser.DTO> list = list(searchParam);
List<LoginInUser.DTO> validList = new ArrayList<>();
for (LoginInUser.DTO dto : list) {
    if (!dto.isExpired()) validList.add(dto);
}
return validList;
```

**After — DB 단 필터링 + Stream**
```java
@Override
public List<LoginInUser.DTO> listValid(String userOid, String loginDevice) {
    long curTime = DateUtil.currentTime();
    SearchParam.SearchParamBuilder builder = SearchParam.builder()
            .addColumn("userOid", userOid)
            .addColumn("maxExpiredTime", String.valueOf(curTime), OpType.GT)
            .addColumn("nextExpiredTime", String.valueOf(curTime), OpType.GT)
            .addColumn("expiredYn", CmConst.NO, OpType.EQUAL)   // ✅ DB에서 제외
            .addSort("insertTime", SortOrderType.ASC);

    if (StringCheck.isNotEmpty(loginDevice)) {
        builder.addColumn("loginDevice", loginDevice, OpType.EQUAL);
    }

    return list(builder.build());  // ✅ Stream 변환 불필요
}
```

#### 🎯 기대 효과
- 성능: 불필요한 row 전송 제거, 평균 응답 시간 감소
- 가독성: 13 line → 8 line, 단일 책임 (필터는 DB, 정렬은 DB)
- 일관성: `default` 자바 stream 보일러플레이트 제거

---

### 2.4 [HIGH] `plusLoggedCount` 의 SELECT-then-UPDATE 패턴 (동시성·N+1 위험)

#### 📍 대상
- `service-default/impl/DefaultLoginUserInfoService.java:169-186`

#### ⚠️ 문제점
```java
@Override
public Boolean plusLoggedCount(String oid, Integer count) {
    LoginUserInfo.DTO savedDto = get(oid);               // SELECT

    Integer loggedCount = savedDto.getLoggedCount();
    Integer currentCount = loggedCount + count;

    if (currentCount < 0) currentCount = 0;

    LoginUserInfo.DTO editDto = LoginUserInfo.DTO.builder()
            .oid(oid).loggedCount(currentCount).build();

    edit(editDto);                                        // SELECT(for entity) + UPDATE
    return true;
}
```

문제점:
1. `get()` 1회 + `edit()` 내부의 `getEntity()` 추가 1회 = row 2번 read 후 1번 write.
2. 두 호출 사이의 race condition : 동시 요청 시 lost update 가능. JDBC `LOCK` 또는 `@Version` 필요.
3. `loggedCount` 는 단순 카운터 필드인데 일반 `edit` 경로를 통해 CommonService → JPA Adapter 의 dynamic update 로 처리됨. JPA `@DynamicUpdate` 가 활성화돼 있어도 setNull 패턴이 매핑 보일러플레이트를 25개 필드 재처리.
4. `expire` 인터서비스 내부에서 `loginUserInfoService.plusLoggedCount(userOid, -1)` 를 매번 호출 → 인터페이스에서도 동일 패턴.

영향:
- Hot path (`expire`/`add` 시 항상 호출) 의 latency 증가
- 동시성 환경에서 데이터 정합성 깨짐 가능

#### ✅ 개선안

**Before**
```java
public Boolean plusLoggedCount(String oid, Integer count) {
    LoginUserInfo.DTO savedDto = get(oid);                // SELECT
    int currentCount = Math.max(0, savedDto.getLoggedCount() + count);
    LoginUserInfo.DTO editDto = LoginUserInfo.DTO.builder()
            .oid(oid).loggedCount(currentCount).build();
    edit(editDto);                                        // SELECT + UPDATE
    return true;
}
```

**After — 단일 UPDATE 쿼리 (JPA)**
```java
// 1) JPA Repository 에 atomic UPDATE 추가
@Modifying(clearAutomatically = true)
@Query("update LoginUserInfoEntity u set u.loggedCount = " +
       "case when u.loggedCount + :delta < 0 then 0 else u.loggedCount + :delta end, " +
       "u.updateTime = :now " +
       "where u.oid = :oid")
int updateLoggedCount(@Param("oid") String oid,
                      @Param("delta") int delta,
                      @Param("now") long now);

// 2) Service 인터페이스에 노출
public interface LoginUserInfoService {
    int plusLoggedCount(String oid, int delta);   // boolean 대신 변경된 row 수
}

// 3) Default 구현에서 atomic UPDATE 호출
@Override
@Transactional
public int plusLoggedCount(String oid, Integer count) {
    return jpaRepository.updateLoggedCount(oid, count, DateUtil.currentTime());
}
```

#### 🎯 기대 효과
- 성능: round-trip 2회 → 1회로 절감
- 동시성: 단일 UPDATE 문이 row lock 으로 race-free 보장
- 가독성: 17 LOC → 6 LOC

---

### 2.5 [HIGH] `lock()` 메서드 잠재 버그 (`CmConst.NO` 설정)

#### 📍 대상
- `service-default/impl/DefaultLoginUserInfoService.java:188-200`

#### ⚠️ 문제점
```java
@Override
public LoginUserInfo.DTO lock(String oid, String updateUser) {
    Long curTime = DateUtil.currentTime();
    LoginUserInfo.DTO editDto = LoginUserInfo.DTO
            .builder()
            .oid(oid)
            .updateTime(curTime)
            .updateUser(updateUser)
            .lockedYn(CmConst.NO)              // 🚨 "lock" 인데 NO 로 설정
            .build();

    return edit(editDto);
}

@Override
public LoginUserInfo.DTO unlock(String oid, String updateUser) {
    Long curTime = DateUtil.currentTime();
    LoginUserInfo.DTO editDto = LoginUserInfo.DTO
            .builder()
            .oid(oid)
            .updateTime(curTime)
            .updateUser(updateUser)
            .lockedYn(CmConst.NO)              // unlock 도 동일하게 NO
            .passFailCount(0)
            .build();
    return edit(editDto);
}
```

확인된 사실:
- 두 메서드 모두 `lockedYn(CmConst.NO)` 사용 → 의미상 동일한 동작(잠금 해제)
- `lock` 은 사실상 `unlock` 의 사본처럼 보임
- 메서드 명세와 본문이 일치하지 않음 → 의도 불명
- 호출자가 `lock()` 을 호출해도 실제로는 unlock 됨 → 데이터 무결성·감사 추적성 문제

#### ✅ 개선안
```java
private static final String LOCKED_YES = "Y";
private static final String LOCKED_NO  = "N";

@Override
public LoginUserInfo.DTO lock(String oid, String updateUser) {
    long curTime = DateUtil.currentTime();
    return executeLockEdit(oid, updateUser, curTime,
            b -> b.lockedYn(LOCKED_YES).lockedTime(curTime));
}

@Override
public LoginUserInfo.DTO unlock(String oid, String updateUser) {
    long curTime = DateUtil.currentTime();
    return executeLockEdit(oid, updateUser, curTime,
            b -> b.lockedYn(LOCKED_NO).passFailCount(0));
}

private LoginUserInfo.DTO executeLockEdit(String oid, String updateUser, long curTime,
        UnaryOperator<LoginUserInfo.DTO.LoginUserInfoDTOBuilder> customizer) {
    LoginUserInfo.DTO base = LoginUserInfo.DTO.builder()
            .oid(oid)
            .updateTime(curTime)
            .updateUser(updateUser)
            .build();
    return edit(customizer.apply(base.toBuilder()).build());
}
```

#### 🎯 기대 효과
- 정확성: lock/unlock 의 의도가 본문과 일치
- 단위 테스트 도입 용이: 각 메서드를 격리 검증 가능
- 보안: 실수에 의한 의도치 않은 잠금 해제 방지

---

### 2.6 [HIGH] REST 컨트롤러의 직접 try-catch 로 예외 처리 일관성 깨짐

#### 📍 대상
- `persistence/rest/controller/LoginUserInfoRestRepositoryController.java:139-145`
- 기타 4개 REST 컨트롤러 전반

#### ⚠️ 문제점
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

문제점:
1. `@RestControllerAdvice(GlobalErrorRestExceptionHandler)` 가 이미 정의돼 있어 표준 예외를 자동 처리함에도, 이 컨트롤러만 직접 `catch (Exception e)` 사용
2. catch 블록에서 `processError(e)` 가 어떤 동작인지 컨트롤러 만으로는 알 수 없음 (= 부모 클래스에 암묵적 의존)
3. `getOid` 는 단일 쿼리인데도 응답 객체에 stack trace 가 섞여 들어갈 위험
4. `@RestControllerAdvice(Ordered.HIGHEST_PRECEDENCE)` 가 정의되어 있는데 이 메서드들은 `@RestControllerAdvice` 가 적용되지 않는 basePackage(`com.nowone.web.api`) 외부의 컨트롤러에서 호출될 가능성 — 책임 경계 모호

#### ✅ 개선안

**Before** (컨트롤러가 직접 예외 처리)
```java
@PostMapping("/rs_repository/getOidLoginUserInfo")
public ResponseEntity<CmmDTO.Response<String>> getOidLoginUserInfo(
        @RequestBody CmmDTO.Request<String> request) {
    String userId = request.getData();
    CmmDTO.Response<String> respResult;
    try {
        String result = repository.getOid(userId);
        respResult = new CmmDTO.Response<String>(result);
    } catch (Exception e) {
        respResult = processError(e);
    }
    return ResponseEntity.ok(respResult);
}
```

**After — 전역 `@RestControllerAdvice` 위임**
```java
@PostMapping("/rs_repository/getOidLoginUserInfo")
public ResponseEntity<CmmDTO.Response<String>> getOidLoginUserInfo(
        @RequestBody CmmDTO.Request<String> request) {
    String userId = request.getData();
    String result = repository.getOid(userId);
    return ResponseEntity.ok(new CmmDTO.Response<>(result));
}

// 예외는 GlobalErrorRestExceptionHandler 가 @ExceptionHandler 로 처리
// 데이터 없음 → CmException(DATA_NOT_FOUND) 를 던지면 핸들러가 통일된 응답 생성
```

전역 핸들러(`GlobalErrorRestExceptionHandler`)의 basePackages 를 `com.nowone.login.persistence.rest.controller` 까지 확장하거나, 도메인 전용 `@RestControllerAdvice` 를 추가.

#### 🎯 기대 효과
- 일관성: 예외 처리가 한 곳(advice)에 집중
- 디버깅: stack trace 가 통일된 위치에서 로깅
- 응답 형식 통일: 도메인 전체 동일한 error envelope 사용

---

### 2.7 [HIGH] `DefaultLoginUserInfoGqlService.initPassword()` 의 broad catch + 로그 누락

#### 📍 대상
- `graphql-service-default/impl/DefaultLoginUserInfoGqlService.java:69-118`

#### ⚠️ 문제점
```java
@Override
public String initPassword(String oid, String newPassword, String updateUser) {
    char[] newPasswordArray = null;
    char[] resultPasswordArray = null;
    try {
        CmUserInfo userInfo = getLoginInfo();
        String compOid = userInfo.getCompOid();
        if (updateUser == null) {
            updateUser = userInfo.getOid();
        }
        if (StringCheck.isEmpty(newPassword)) {
            newPasswordArray = passwordService.newPassword(20);
        } else {
            CharArrayTime cat = cryptoUtilService.decryptWebPki(compOid, newPassword);
            newPasswordArray = cat.data;
        }
        resultPasswordArray = passwordService.initPassword(oid, newPasswordArray, updateUser, false);
        /* ... 주석 처리된 audit log ... */
        return oid;
    } catch (CmException be) {
        // 감사 로그
        // AuditLogContext.add(AuditLogEvent.USER_CHANGE_PW, be, oid); // 🚨 주석 처리
        throw be;
    } catch (Exception e) {
        CmException be = new CmException(CmErrorCode.COMMON_ERROR, e);
        // 감사 로그
        // AuditLogContext.add(AuditLogEvent.USER_CHANGE_PW, be, oid); // 🚨 주석 처리
        throw be;
    } finally {
        ClrUtil.clear(newPasswordArray);
        ClrUtil.clear(resultPasswordArray);
    }
}
```

문제점:
1. `catch (Exception e)` — 광범위 catch. IoException / SQLException / NullPointerException 등 비예상 예외가 동일하게 `CmException(COMMON_ERROR)` 로 변환되며 stack trace 가 압축될 위험
2. 감사 로그 코드가 모두 주석 처리됨 → 비밀번호 초기화 이벤트가 추적 불가
3. `new CmException(CmErrorCode.COMMON_ERROR, e)` 가 cause 로 e 를 넘기지만 로그가 없으면 운영 환경 추적 불가
4. 책임이 너무 많음: 사용자 정보 조회 → 복호화 → 인코딩 → 결과 클리어 → 감사. → SRP 위배

영향:
- 비밀번호 변경 시도(성공/실패)에 대한 감사 흔적 부재 (보안 이벤트)
- 운영 중 디버깅 곤란

#### ✅ 개선안

**Before**
```java
try {
    /* ... */
} catch (CmException be) {
    // 감사 로그
    // AuditLogContext.add(...);   // 주석
    throw be;
} catch (Exception e) {
    CmException be = new CmException(CmErrorCode.COMMON_ERROR, e);
    // 감사 로그
    // AuditLogContext.add(...);   // 주석
    throw be;
} finally {
    ClrUtil.clear(newPasswordArray);
    ClrUtil.clear(resultPasswordArray);
}
```

**After — 책임 분리 + 구조화된 로깅**
```java
@Slf4j
@Service
public class DefaultLoginUserInfoGqlService extends AbstractGqlService<LoginUserInfo.DTO, String>
        implements LoginUserInfoGqlService {
    private static final Logger auditLog = LoggerFactory.getLogger("AUDIT.USER_PW");

    @Override
    public String initPassword(String oid, String newPassword, String updateUser) {
        CmUserInfo userInfo = resolveLoginInfo();
        String compOid = userInfo.getCompOid();
        String actorOid = (updateUser != null) ? updateUser : userInfo.getOid();

        char[] decrypted = null;
        char[] encoded  = null;
        try {
            decrypted = resolvePlainPassword(compOid, newPassword);
            encoded   = passwordService.initPassword(oid, decrypted, actorOid, false);
            auditLog.info("PW_INIT oid={} actor={} result=SUCCESS", oid, actorOid);
            return oid;
        } catch (CmException ex) {
            auditLog.warn("PW_INIT oid={} actor={} result=FAIL code={} msg={}",
                    oid, actorOid, ex.getCode(), ex.getMessage());
            throw ex;
        } catch (RuntimeException ex) {
            auditLog.error("PW_INIT oid={} actor={} result=ERROR", oid, actorOid, ex);
            throw new CmException(CmErrorCode.COMMON_ERROR, ex);
        } finally {
            ClrUtil.clear(decrypted);
            ClrUtil.clear(encoded);
        }
    }

    private char[] resolvePlainPassword(String compOid, String newPassword) {
        if (StringCheck.isEmpty(newPassword)) {
            return passwordService.newPassword(20);
        }
        CharArrayTime cat = cryptoUtilService.decryptWebPki(compOid, newPassword);
        return cat.data;
    }
}
```

#### 🎯 기대 효과
- 보안: 감사 로그가 항상 남음 (감사 추적성 확보)
- 진단: stack trace 가 error 로그에 명시
- 가독성: 책임을 메서드 단위로 분리 (메서드 길이↓, 단위 테스트 용이)
- 일관성: 도메인 표준 감사 Logger 사용

---

## 3. ⚠️ MEDIUM 위험 상세 분석

### 3.1 [MED] GraphQL 컨트롤러의 `updateUser = oid` (감사추적 불가)

#### 📍 대상
- `graphql-service-default-controller/controller/LoginUserInfoMutationGqlController.java:60, 66`
- 기타 GraphQL Mutation 컨트롤러들 (`LoginInUser`, `LoginHistory`, `LoginAlk`)

#### ⚠️ 문제점
```java
@SchemaMapping(field = "unlock")
public String unlock(@Argument(name = "oid") String oid) {
    String updateUser = oid;                              // 🚨 oid 를 updateUser 로 사용
    return loginUserInfoGqlService.unlock(oid, updateUser);
}

@SchemaMapping(field = "initPassword")
public String initPassword(@Argument(name = "oid") String oid,
                            @Argument(name = "newPassword") String newPassword) {
    String updateUser = oid;                              // 🚨 동일
    return loginUserInfoGqlService.initPassword(oid, newPassword, updateUser);
}
```

문제점:
1. `updateUser` (변경자 식별자) 가 oid 로 채워짐 → 사용자가 자기 자신을 잠금 해제/비밀번호 초기화 한 것처럼 기록됨.
2. 실제 호출자의 식별자(`loggedInfoInterService.loginUser().getOid()`)를 사용해야 함.
3. `LoggedInfoService` 가 이미 생성자 주입으로 제공됨 (`AbstractBaseMutationGqlController` 의 부모가 보유).
4. ADMIN이 user A 의 비밀번호를 초기화했어도 audit log 에는 user A 자신이 변경한 것으로 기록.

영향: 보안 감사·컴플라이언스 추적성 깨짐.

#### ✅ 개선안

**Before**
```java
@SchemaMapping(field = "unlock")
public String unlock(@Argument(name = "oid") String oid) {
    String updateUser = oid;
    return loginUserInfoGqlService.unlock(oid, updateUser);
}
```

**After**
```java
@SchemaMapping(field = "unlock")
public String unlock(@Argument(name = "oid") String oid) {
    String actorOid = loggedInfoService.loginUser().getOid();
    return loginUserInfoGqlService.unlock(oid, actorOid);
}
```

`loggedInfoService` 는 `AbstractBaseMutationGqlController` 가 보유한 필드이므로 추가 의존성 없이 사용 가능.

#### 🎯 기대 효과
- 감사 추적성: 실제 변경자 식별
- 컴플라이언스: 비밀번호 변경 이벤트 추적 가능

---

### 3.2 [MED] Magic string `"INIT"` 사용 (LoginEnum 미활용)

#### 📍 대상
- `DefaultLoginUserInfoService.java:124` (`builder.loginStatus("INIT")`)
- 기타 다수

#### ⚠️ 문제점
Login 도메인이 이미 `LoginEnum.Status` enum 을 보유 (`cmm/constant/LoginEnum.java`).
```java
public static enum Status {
    INIT, CHANGE_PW, ACTIVE, REJECT, SLEEPER, LEAVE, OUT, DISPATCH;
    public boolean isEqual(String status) { return this.name().equals(status); }
    public boolean isValid() {
        return this == ACTIVE || this == CHANGE_PW;
    }
}
```
그러나 `LoginUserInfoService.add()` 에서는 다음처럼 raw string 사용:
```java
if (dto.getLoginStatus() == null) {
    builder.loginStatus("INIT");
}
```

영향:
- enum 이름 변경 시 컴파일러가 감지 못함
- `"INIT"`, `"Y"`, `"N"`, `"Y"` 등 도메인 내 매직 스트링 산재

#### ✅ 개선안

**Before**
```java
if (dto.getLoginStatus() == null) {
    builder.loginStatus("INIT");
}
```

**After**
```java
if (dto.getLoginStatus() == null) {
    builder.loginStatus(LoginEnum.Status.INIT.name());
}

// 상수라면
public static final String DEFAULT_LOGIN_STATUS = LoginEnum.Status.INIT.name();
```

권장: DTO 필드 자체를 enum 으로 바꾸거나 매핑 어댑터에서 일괄 변환.

#### 🎯 기대 효과
- 안정성: enum 변경 시 컴파일 단계에서 발견
- 가독성: 도메인 의미 명확
- 일관성: 외부 응답(enum 직렬화)·DB 저장(문자열) 정책 분리 가능

---

### 3.3 [MED] `for + ArrayList` → Stream API 미사용

#### 📍 대상
- `DefaultLoginInUserService.listValid():122-128`

#### ⚠️ 문제점
```java
List<LoginInUser.DTO> list = list(searchParam);
List<LoginInUser.DTO> validList = new ArrayList<>();
for (LoginInUser.DTO dto : list) {
    if (!dto.isExpired()) {
        validList.add(dto);
    }
}
return validList;
```

모던 자바 관점에서 비일관적. 또한 2.3 의 DB 누락 문제를 그대로 답습.

#### ✅ 개선안
```java
return list(searchParam).stream()
        .filter(dto -> !dto.isExpired())   // 또는 SearchParam 에서 이미 제외됐다면 불필요
        .toList();                          // Java 16+
```

단, 2.3 에서 권장한 대로 DB 단 필터링이 우선이다.

#### 🎯 기대 효과
- 가독성 / 코드 간결성
- 함수형 프로그래밍 일관성

---

### 3.4 [MED] Lookup 쿼리에 SearchParam 사용 (메서드명 규칙 미사용)

#### 📍 대상
- `DefaultLoginUserInfoService.java:161-166` (getByLoginId)
- `DefaultLoginUserInfoService.java:259-261` (getOid)
- `DefaultLoginAlkService.java:61-69` (getByAlk)

#### ⚠️ 문제점
```java
@Override
public LoginUserInfo.DTO getByLoginId(String loginId) {
    SearchParam searchParam =
            SearchParam.builder().addColumn("userId", loginId).build();
    return getFirst(searchParam);
}
```

문제점:
1. Spring Data JPA 의 메서드명 규칙(`findByUserId`)을 사용하지 않아 인덱스 활용 여부가 불투명.
2. 동일 패턴이 여러 곳에서 반복.
3. 일반화된 `SearchParam`은 검색 조건이 많을 때 유리하지만 단일 키 조회에는 오버킬.

#### ✅ 개선안

**Before**
```java
public LoginUserInfo.DTO getByLoginId(String loginId) {
    SearchParam searchParam = SearchParam.builder()
            .addColumn("userId", loginId).build();
    return getFirst(searchParam);
}
```

**After — Spring Data 메서드명 규칙**
```java
// JPA Repository
Optional<LoginUserInfoEntity> findByUserId(String userId);

// Default Service (직접 repository 호출 또는 명시적 메서드)
@Override
public LoginUserInfo.DTO getByLoginId(String loginId) {
    return repository.findByUserId(loginId)
            .map(converter::toDTO)
            .orElse(null);
}
```

#### 🎯 기대 효과
- 성능: 인덱스 활용 명시
- 가독성: 메서드 시그니처만 봐도 의도 명확
- 일관성: Repository 별로 finder 패턴 통일

---

### 3.5 [MED] `@RestControllerAdvice` 우회 직접 try-catch

#### 📍 대상
- 4개 REST 컨트롤러 (`*RestRepositoryController`)

#### ⚠️ 문제점
2.6 에서 분석한 `LoginUserInfoRestRepositoryController:140-145` 외에도 동일 패턴이 발견될 가능성 있음. 각 컨트롤러가 `add/addAll/edit/remove/get/getFirst/list/listWithPage/count/countAll` 의 공통 처리는 부모 `AbstractRepositoryRestController` 에 위임하지만, **도메인 특화 메서드**(`getOidLoginUserInfo`)만 별도 try-catch 를 적용.

영향: 도메인 표준 예외 처리가 일관되게 적용되지 않을 위험.

#### ✅ 개선안
2.6 의 After 적용 + basePackages 확장.

---

### 3.6 [MED] Entity 가 `@Setter` 로 모두 가변

#### 📍 대상
- 4개 Entity (`LoginUserInfoEntity`, `LoginInUserEntity`, `LoginHistoryEntity`, `LoginAlkEntity`)

#### ⚠️ 문제점
모든 필드가 `@Setter` 로 가변. JPA 가 lazy loading / 양방향 관계에서 setter 가 필요한 경우가 있으나, 단방향 단일 테이블 도메인은 모두 `@Builder` + 비즈니스 의도 메서드(`markExpired()`, `lock()`, `unlock()`)로 충분.

영향:
- 도메인 무결성: 어디서든 set 가능 → 의도되지 않은 변경
- 동시성: setter 로 변경 시 dirty checking 으로 UPDATE 가 실행됨 (멀티스레드 환경)
- Audit 정확성: setter 경로가 많으면 추적 어려움

#### ✅ 개선안

**Before**
```java
@Getter @Setter
@EqualsAndHashCode(of = {"oid"}, callSuper = false)
@Entity
@Table(name = "now_login_user_info")
public class LoginUserInfoEntity extends AbstractEntity {
    /* ... 25개 필드 모두 setter 노출 ... */
}
```

**After — 단방향: 비즈니스 메서드로 변경 의도 표현**
```java
@Getter
@Entity
@Table(name = "now_login_user_info")
public class LoginUserInfoEntity extends AbstractEntity {

    // package-private 또는 @Setter(AccessLevel.PACKAGE) 만 허용
    @Setter(AccessLevel.PACKAGE)
    private String lockedYn;

    /* ... 다른 필드는 @Setter 제거, Builder 패턴으로만 생성 ... */

    public void lock(long when, String actor) {
        this.lockedYn = CmConst.YES;
        this.lockedTime = when;
        this.updateUser = actor;
        this.updateTime = when;
    }

    public void unlock(long when, String actor) {
        this.lockedYn = CmConst.NO;
        this.passFailCount = 0;
        this.updateUser = actor;
        this.updateTime = when;
    }

    public void recordLoginSuccess(long when) {
        this.preLoginTime = this.lastLoginTime;
        this.lastLoginTime = when;
        this.loggedCount = (this.loggedCount == null ? 0 : this.loggedCount) + 1;
        this.updateTime = when;
    }
}
```

단, JPA 는 기본 생성자 + reflection 으로 객체를 hydrate 하므로 모든 setter 를 제거하면 안 되고, package-private 또는 `@Setter(AccessLevel.PACKAGE)` 만 허용하는 절충안이 일반적이다.

#### 🎯 기대 효과
- 도메인 명확성: 어떤 변경이 가능한지 코드로 표현
- Audit 정확성: 비즈니스 메서드 단위로 변경 의도 캡처
- 테스트: 도메인 동작 검증이 setter 단위 테스트보다 의미 있음

---

### 3.7 [MED] Entity 의 `@Size` vs `@Column length` 불일치

#### 📍 대상 (검증 사례)
| 엔티티 | 필드 | `@Size(max)` | `@Column(length)` | 불일치 |
|--------|------|---------------|--------------------|---------|
| `LoginUserInfoEntity` | `userId`  | 200 | 50 | ✅ 불일치 |
| `LoginUserInfoEntity` | `password`| 250 | 250 | ✅ 일치 |
| `LoginHistoryEntity` | `userId` | (없음) | 100 | ✅ |
| `LoginHistoryEntity` | `clientId` | 250 | 250 | ✅ |
| `LoginInUserEntity` | `clientOid` | 50 | 50 | ✅ |

#### ⚠️ 문제점
`LoginUserInfoEntity.userId` 는 `@Size(min=1, max=200)` 이지만 DB 컬럼은 `length=50`. 검증 레이어는 200자까지 허용하지만 DB 가 50자에서 truncate 또는 에러 발생 가능. 또한 `@Size(max=200)` 의도 자체가 모호 (사용자 ID가 200자?). 일반적으로 ID는 50자 이내로 통일하는 정책 필요.

#### ✅ 개선안
```java
@NotNull
@Size(min = 1, max = 50)              // ✅ @Column length 와 일치
@Column(name = "user_id", length = 50, nullable = false)
private String userId;
```

`@Size(max)` 값을 `@Column(length)` 와 일치시키고, 도메인 정책 위반 시 도메인 표준 예외(`CmException`)로 변환.

#### 🎯 기대 효과
- 일관성: 어플리케이션·DB 정합성
- 예측 가능성: silent truncate 제거

---

### 3.8 [MED] `@Transactional` 의 self-invocation 문제 가능성

#### 📍 대상
- `LoginInUserJPAdapterRepository.java:317-337` (`edit`, `remove`)
- 다른 3개 어댑터도 동일

#### ⚠️ 문제점
```java
@Override
@Transactional
public LoginInUser.DTO edit(LoginInUser.DTO dto) {
    LoginInUserEntity entity = this.getEntity(dto.getOid());
    /* ... */
}

@Override
@Transactional
public LoginInUser.DTO remove(LoginInUser.DTO dto) {
    String oid = dto.getOid();
    return remove(oid);
}
```

`@Transactional` 이 같은 클래스 내부의 다른 메서드 호출에서 동작하지 않는 Spring AOP 특성. 부모 클래스 `AbstractJPAAdapter` 의 `remove(oid)` 가 아닐 경우 새 트랜잭션으로 진입하지 않음 (이 경우는 부모 호출이라 OK). 그러나 향후 누군가 같은 클래스 내 `edit(...)` 를 호출하는 코드 추가 시 무효.

영향:
- 트랜잭션 경계가 의도와 다르게 적용될 위험
- Lazy loading / dirty checking / JPA flush 동작이 일관되지 않을 수 있음

#### ✅ 개선안
1. 부모 추상 클래스에 트랜잭션 경계 책임을 명시:
```java
abstract class AbstractJPAAdapter<DTO, Entity, ID> {
    @Transactional
    public DTO edit(DTO dto) {
        Entity entity = loadOrThrow(dto.getId());
        convertToEntity(dto, entity);   // dto → entity 변환
        // dirty checking 으로 자동 UPDATE
        return convertToDTO(entity, true);
    }
}
```
2. 오버라이드는 비권장 (`final` 메서드) — 어댑터의 `edit` 구현은 부모만 사용.
3. 자체 호출 메서드는 `applicationContext.getBean(...).edit(...)` 또는 다른 빈 호출로 위임.

#### 🎯 기대 효과
- 트랜잭션 일관성
- Lazy loading 동작 안정성

---

### 3.9 [MED] 2차 캐시 부재

#### 📍 대상
- `LoginUserInfo`, `LoginInUser`, `LoginAlk` 의 lookup 메서드 전반

#### ⚠️ 문제점
`LoginUserInfoService.getByLoginId()` 같은 단일 키 조회가 GraphQL/REST 진입점마다 호출됨. Hibernate 1차 캐시 (Session 범위) 만 활성화되어 있고 2차 캐시(Redis/Caffeine) 없음. 동일 트랜잭션이 아닐 경우 매번 DB Hit.

영향:
- Hot path (로그인 검증) 의 latency 증가
- DB connection pool 점유 시간 증가

#### ✅ 개선안
1. Spring `@Cacheable` 도입:
```java
@Cacheable(cacheNames = "loginUser", key = "#loginId")
public LoginUserInfo.DTO getByLoginId(String loginId) { ... }

@CacheEvict(cacheNames = "loginUser", key = "#result.userId")
public LoginUserInfo.DTO edit(LoginUserInfo.DTO dto) { ... }
```
2. Caffeine 또는 Redis CacheManager 설정.

#### 🎯 기대 효과
- 응답 latency 감소
- DB 부하 감소
- 단, 캐시 무효화 정책과 outbox 이벤트 기반 evict 패턴 별도 설계 필요

---

### 3.10 [MED] `@NonNull` / `@Nullable` 명시 부재

#### 📍 대상
- 4개 DTO 클래스, 4개 Entity, 인터페이스 전반

#### ⚠️ 문제점
메서드 시그니처에서 nullable 의도가 불분명. 예: `LoginInUserService.listValid(String userOid, String loginDevice)` 의 `loginDevice` 가 nullable 인지 명시 안 됨. 실제로 `StringCheck.isEmpty(loginDevice)` 로 분기.

#### ✅ 개선안
```java
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;

public interface LoginInUserService extends CmService<LoginInUser.DTO, String> {
    List<LoginInUser.DTO> listValid(@NonNull String userOid, @Nullable String loginDevice);
}
```

또는 JSR-305 / JSpecify 어노테이션 사용.

#### 🎯 기대 효과
- 호출자 의도 명확화
- 정적 분석 도구(NullAway, ErrorProne) 활성화 가능

---

## 4. 🟢 LOW 위험 상세 분석

### 4.1 [LOW] 모든 클래스의 죽은 `// @Autowired`, `// @Resource` 주석

#### 📍 대상
- `DefaultLoginUserInfoService.java:39-43`
- `LoginUserInfoJPAdapterRepository.java:33`
- `LoginUserInfoRestRepositoryController.java:30`
- `LoginInUserRestRepository.java:28-29`
- 등 13+ 클래스

#### ⚠️ 문제점
이제 final 의존성 주입을 사용하지만 옛 `@Autowired`/`@Resource` 주석이 그대로 남아 개발자에게 잘못된 신호 제공.

#### ✅ 개선안
주석 제거. 의존성 주입 의도가 final/생성자로 표현되므로 주석이 redundant.

### 4.2 [LOW] 주석 처리된 죽은 코드 (`getJoinName`, `getColumnName` 등)

#### 📍 대상
- 4개 `JPAdapterRepository` 의 51~107 라인 영역 (4개 × ~56 라인 = ~224 라인)

#### ⚠️ 문제점
오버라이드 예시 메서드들이 `/* ... */` 주석으로 4개 어댑터에 똑같이 들어 있음. 실제 기능 없음.

#### ✅ 개선안
주석 제거. 향후 필요해지면 추가. 현재로선 dead code.

### 4.3 [LOW] `QueryDslConfig.queryDslSQLTemplates()` 의 13중 if-else 체인

#### 📍 대상
- `webmvc-server/.../config/QueryDslConfig.java:54-88` (35 LOC 의 if-else)

#### ⚠️ 문제점
14개의 DBMS 분기를 `if-else` 로 표현. 가독성·유지보수성 저하. 새로운 DBMS 추가 시 본문 변경.

#### ✅ 개선안

**Before**
```java
if ("Oracle".equalsIgnoreCase(dbname)) return OracleTemplates.builder().build();
else if ("MySQL".equalsIgnoreCase(dbname) || "mariadb".equalsIgnoreCase(dbname)) return MySQLTemplates.builder().build();
/* ... 11 more else-if ... */
else return H2Templates.builder().build();
```

**After — switch 표현식 + enum**
```java
public enum DbVendor {
    H2, ORACLE, MYSQL("mysql", "mariadb"),
    POSTGRESQL("postgresql"),
    SQL_SERVER("sqlserver"),
    SQL_SERVER_2005, SQL_SERVER_2008, SQL_SERVER_2012,
    SQLITE, CUBRID, DB2, DERBY, FIREBIRD, HSQLDB, TERADATA;

    final List<String> aliases;

    DbVendor(String... aliases) { this.aliases = List.of(aliases); }

    public static DbVendor from(String name) {
        String n = name == null ? "h2" : name.toLowerCase();
        for (DbVendor v : values()) if (v.name().equalsIgnoreCase(n) || v.aliases.contains(n)) return v;
        return H2;
    }
}

@Bean(name = "queryDslSQLTemplates")
SQLTemplates queryDslSQLTemplates() {
    return switch (DbVendor.from(dbname)) {
        case ORACLE           -> OracleTemplates.builder().build();
        case MYSQL            -> MySQLTemplates.builder().build();
        case POSTGRESQL       -> PostgreSQLTemplates.builder().build();
        case SQL_SERVER       -> SQLServerTemplates.builder().build();
        case SQL_SERVER_2005  -> SQLServer2005Templates.builder().build();
        case SQL_SERVER_2008  -> SQLServer2008Templates.builder().build();
        case SQL_SERVER_2012  -> SQLServer2012Templates.builder().build();
        case SQLITE           -> SQLiteTemplates.builder().build();
        case CUBRID           -> CUBRIDTemplates.builder().build();
        case DB2              -> DB2Templates.builder().build();
        case DERBY            -> DerbyTemplates.builder().build();
        case FIREBIRD         -> FirebirdTemplates.builder().build();
        case HSQLDB           -> HSQLDBTemplates.builder().build();
        case TERADATA         -> TeradataTemplates.builder().build();
        case H2               -> H2Templates.builder().build();
    };
}
```

또한 분기 결과를 캐싱해도 됨 (불변 객체).

#### 🎯 기대 효과
- 가독성: switch 의 경우 일렬 나열
- 확장성: 새 DB 추가 시 enum case 1개 추가
- Spring Boot 4 의 `SqlDialect` 또는 JPA dialect 와 매핑 통일 가능성

### 4.4 [LOW] 패키지 구조 일관성 부족

#### 📍 대상
- `now-login-webmvc-server` 모듈: `com.nowone.web.mvc.spring.*`
- 나머지 모듈: `com.nowone.login.*`

#### ⚠️ 문제점
`com.nowone.login.webmvc-server` 가 도메인 패키지 외부. 컨트롤러·설정이 도메인 컨텍스트에서 벗어남. 향후 분리/이동 시 복잡도 증가.

#### ✅ 개선안
패키지 리팩토링:
```
com.nowone.login.webmvc.config.*
com.nowone.login.webmvc.exception.*
```

다만 도메인 외부에서 재사용하는 의도라면 분리도 정당. 그 경우 README/AGENTS 문서에 의도 명시.

### 4.5 [LOW] `DTO.Response` 생성자 정적 팩토리 미사용

#### 📍 대상
- `LoginUserInfo.Response`, `LoginInUser.Response`, `LoginHistory.Response`, `LoginAlk.Response` 각각 4개 오버로드

#### ⚠️ 문제점
```java
public Response(DTO dto)                                       { ... }
public Response(boolean valid, DTO dto)                        { ... }
public Response(boolean valid, DTO dto, Map<String, String> p)  { ... }
public Response(Map<String, Object> errorMap)                  { ... }
```

생성자 의도가 각각 다른데 시그니처만 보고는 분기 어려움. 호출자가 어떤 의도인지 모호.

#### ✅ 개선안
```java
public static Response ok(DTO dto) {
    return new Response(true, dto, null, null);
}
public static Response ok(DTO dto, Map<String, String> params) {
    return new Response(true, dto, params, null);
}
public static Response fail(Map<String, Object> errors) {
    return new Response(false, null, null, errors);
}
```

#### 🎯 기대 효과
- 가독성: 호출자 의도 명확
- 오버로드 누락 시 컴파일 에러 가능

### 4.6 [LOW] 기타 정리 항목

- **Javadoc 부재**: 대부분 클래스·메서드에 KDoc/Javadoc 없음. 공개 API 인터페이스(`LoginUserInfoService`, `LoginUserInfoGqlService` 등)부터 작성.
- **`@Setter + @EqualsAndHashCode(of="oid")` 동등성 함정**: equals 가 oid 만 보지만 hashCode 도 oid 만 사용. 동일 oid + 다른 필드 조합의 인스턴스가 `Set`/`Map` 키로 충돌할 위험은 낮으나, 그래도 Lombok `@EqualsAndHashCode.Include` 명시가 안전.
- **`LoginUserInfo.DTO.getStatus()` 의 NPE 위험** (`cmm/dto/LoginUserInfo.java:147-149`): `LoginEnum.Status.valueOf(loginStatus)` — `loginStatus` 가 null 이거나 알 수 없는 값이면 NPE. Optional + 유효성 검증 권장.
- **`RestClient` 응답 에러 처리의 일관성 부재**: REST 리포지토리 4종 (`*RestRepository.java`) 가 `getRestClient()` 만 노출. 응답 에러 처리가 추상 클래스 `AbstractRestRepository` 에 위임되는데 검증 필요.
- **REST Controller `getOidLoginUserInfo`** 등 try-with-resources 미사용. 단, RestClient 가 자체 자원 관리.

---

## 5. 카테고리별 권장 조치 우선순위

### 5.1 즉시 조치 권장 (HIGH)

| 우선순위 | 항목 | 영향 |
|----------|------|-----|
| 1 | 2.5 [HIGH] `lock()` 메서드 실제 동작 검증 | 잠금 의도와 본문 불일치 (잠재적 보안 사고) |
| 2 | 2.7 [HIGH] 비밀번호 초기화 감사 로그 활성화 | 감사 추적성·컴플라이언스 |
| 3 | 2.3 [HIGH] `listValid` SQL 에 expiredYn 조건 추가 | 성능 |
| 4 | 2.4 [HIGH] `plusLoggedCount` 를 단일 UPDATE 로 | 성능·동시성 |
| 5 | 2.6 [HIGH] REST 컨트롤러의 직접 try-catch 정리 | 일관성 |

### 5.2 중기 리팩토링 (MEDIUM)

| 우선순위 | 항목 |
|----------|------|
| 6 | 2.1, 2.2 [HIGH] DTO/Adapter 보일러플레이트 통합 (MapStruct 도입) |
| 7 | 3.1 GraphQL 컨트롤러 `updateUser` 수정 |
| 8 | 3.6 Entity 가변성 축소 |
| 9 | 3.7 @Size/@Column 정합성 |
| 10 | 3.9 2차 캐시 도입 |
| 11 | 3.10 @NonNull/@Nullable 명시 |

### 5.3 정리 / 작은 개선 (LOW)

| 우선순위 | 항목 |
|----------|------|
| 12 | 4.1, 4.2 죽은 주석·코드 제거 |
| 13 | 4.3 QueryDslConfig 스위치 표현식 |
| 14 | 4.5 Response 정적 팩토리 |
| 15 | 4.6 기타 일관성 (Javadoc, equals 명시 등) |

---

## 6. 리팩토링 진행 시 권장 단계 (참고)

본 보고서는 분석만 수행한다. 만약 실제 리팩토링을 진행한다면 AGENTS.md 의 워크플로우 (이슈 → 브랜치 → 계획서 → 단계별 승인) 를 따른다.

```
Phase 1. 안전성·보안 (HIGH 즉시)
  - 2.5 lock 메서드 의도 수정
  - 2.7 감사 로그 활성화
  - 단위 테스트 작성 및 회귀 검증

Phase 2. 성능·동시성 (HIGH 성능)
  - 2.3 listValid DB 필터링
  - 2.4 plusLoggedCount atomic UPDATE
  - JPA @Modifying 적용 및 트랜잭션 경계 검증

Phase 3. 일관성·중복 (HIGH 가독성)
  - 2.1 DTO 보일러플레이트 통합
  - 2.2 Adapter 매퍼 통합 (MapStruct or ModelMapper)
  - 다른 도메인 모듈과의 일관성 확인 (now-cm 코드 패턴)

Phase 4. 견고성·모던자바 (MEDIUM)
  - 3.x 항목 일괄 적용
  - 코드 커버리지 측정 + 회귀 테스트

Phase 5. 정리 (LOW)
  - 4.x 항목 일괄 적용
  - Javadoc 보강
  - SpotBugs / SonarQube 룰셋 통과
```

각 Phase 종료 시 `aiworks/working/task_*.md` 단계 보고서 작성, `_report.md` 최종 보고서.

---

## 7. 분석 한계

1. **부모 클래스 미분석**: `AbstractJPAAdapter`, `AbstractCmService`, `AbstractGqlService`, `AbstractRestRepository`, `AbstractGlobalRestExceptionHandler` 등은 `now-cm` 모듈에 있으며 본 보고서 범위 외. 그러나 자식 클래스의 패턴이 강한 의존성을 보임 → `now-cm` 측 협력 메서드들의 책임 재검토가 필요할 수 있음.
2. **DB 인덱스 / 실행 계획 미검증**: 실제 SQL 트레이스를 수행하지 않아 인덱스 활용 여부·풀스캔 가능성은 추정 단계.
3. **GraphQL Schema 미검증**: `docs/` 하위 별도 graphql 스키마 파일을 확인하지 않음. 신규 필드 추가·연관 필드 fetch 패턴은 분석에서 제외.
4. **테스트 코드 부재**: 프로젝트에 `src/test/java` 디렉토리가 없어 리팩토링 안전성 검증 기반이 없음. 테스트 추가가 별도 필요.

---

## 8. 첨부

- 분석 대상 모듈 수: 15
- 분석 대상 Java 소스: 73 파일
- 분석 대상 라인 수: ~6,020 LOC
- 본 보고서가 분석한 핵심 라인 수: ~3,500 LOC (주요 클래스 35개 대상)
- 본 보고서가 추가 분석 권장하는 라인 수: ~2,500 LOC (부모 추상 클래스, GraphQL schema, GraphQL 통합 모듈 등)
