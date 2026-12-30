# CMS DB 기반 미리보기 토큰 구현 계획서

- GitHub 이슈: [#81](https://github.com/NowOne/now-msa/issues/81)
- 브랜치: `local/task81`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_81.md` (승인 완료)
- 단계 수: 5단계

## 단계 요약

| 단계 | 내용 | 산출물 |
| --- | --- | --- |
| 1 | 계약·상수 및 persistence 기반 | `CmsConst.PreviewToken`, `CmsPreviewTokenHash`, `CmsPreviewToken.Issued`, SPI/Entity/Repository/Adapter |
| 2 | 서비스 도메인 규칙 | `CmsPreviewTokenService` operation, `DefaultCmsPreviewTokenService` |
| 3 | GraphQL·InterService·REST 계약 연결 + 공개 검증 REST | graphql service/controller, inter, persistence-rest, `cms.graphqls`, 공개 검증 controller |
| 4 | 테스트 및 검증 | 단위·통합·컨트롤러 테스트 + 회귀 |
| 5 | 단계별·최종 보고서 및 문서 반영 | `GLOSSARY.md`, 보고서, todo 갱신 |

---

## 단계 1: 계약·상수 및 persistence 기반

### 1.1 `now-cms-cmm` — `CmsConst.PreviewToken`

```java
public static final class PreviewToken {
    /** DBML `token_hash VARCHAR(128)`과 일치하는 최대 길이. */
    public static final int MAX_TOKEN_HASH_LENGTH = 128;

    /** 원문 토큰 최대 길이. Base64URL(32바이트) = 43자. 여유를 두어 64자. */
    public static final int MAX_TOKEN_LENGTH = 64;

    /** 토큰 원문 생성에 사용하는 난수 바이트 수. 32바이트 = 256비트. */
    public static final int TOKEN_RANDOM_BYTES = 32;

    /** 기본 만료 시간. 24시간. */
    public static final long DEFAULT_TTL_MILLIS = 24L * 60L * 60L * 1000L;

    /** 최대 만료 시간. 30일. */
    public static final long MAX_TTL_MILLIS = 30L * 24L * 60L * 60L * 1000L;

    private PreviewToken() {}
}
```

### 1.2 `now-cms-cmm` — `CmsPreviewTokenHash` 유틸 (신규)

해시 계산 규칙은 여러 계층에서 쓰이므로 `cmm`에 한곳에 둔다.

```java
public final class CmsPreviewTokenHash {
    /** 256비트 난수 토큰을 생성한다. */
    public static String generateToken();

    /** 토큰 원문을 SHA-256 hex로 해시한다. */
    public static String hash(String token);

    /** Base64URL 형식인지 검사한다. */
    public static boolean isValidTokenFormat(String token);
}
```

- `generateToken()` → `RandomUtil.getBase64Url(CmsConst.PreviewToken.TOKEN_RANDOM_BYTES)` (SecureRandom 기반)
- `hash(token)` → `ShaUtil.toSha256Hex(token.getBytes(StandardCharsets.UTF_8))` → 64자 hex
- `isValidTokenFormat(token)` → `^[A-Za-z0-9_-]{16,64}$` 정규식. 형식 불일치 토큰은 해시 계산 전에 걸러 CPU 낭비를 막고 조기 거부한다.

### 1.3 `now-cms-cmm` — `CmsPreviewToken.Issued` DTO (신규)

발급 응답은 원문 토큰을 담아야 하므로 DTO가 분리된다.

```java
@Getter
@ToString
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public static class Issued extends CmmDTO.DTO {
    /** 발급된 토큰 원문. 응답으로만 전달되고 DB에는 저장되지 않는다. */
    private String token;

    /** 대상 콘텐츠 OID. */
    private String cntOid;

    /** 미리보기 로케일. */
    private String cntLocale;

    /** 미리보기 경로. */
    private String cntPath;

    /** 만료 시각 (epoch millis). */
    private Long expireTime;
}
```

- `token_hash`는 `Issued`에 **넣지 않는다.** (응답에 hash를 노출할 이유가 없다)

### 1.4 `now-cms-persistence` — `CmsPreviewTokenRepository` SPI 추가

| method | 설명 |
| --- | --- |
| `get(String compOid, String oid)` | tenant 범위 단건 조회 |
| `getByHash(String tokenHash)` | 해시로 행 조회. UNIQUE 인덱스 활용. tenant 무관 |
| `listByContent(String compOid, String cntOid)` | 콘텐츠 범위 목록 |
| `listActive(String compOid)` | 활성(`ENABLED`) 토큰 목록, 만료순 |
| `listExpired(String compOid, Long nowMillis)` | 만료 또는 폐기(`DISABLED`)된 토큰 목록 |
| `existsByHash(String tokenHash)` | 해시 중복 사전 검사 |

- `getByHash`는 tenant를 받지 않는다. 공개 검증 경로에서 tenant를 토큰으로부터 유도하기 때문이다.

### 1.5 `now-cms-persistence-jpa`

**엔티티 인덱스** (`CmsPreviewTokenEntity`에 신규 반영)

```java
@Table(name="now_cms_preview_token",
    indexes = {
        @Index(name = "uq_now_cms_preview_token_hash",
            columnList = "token_hash", unique = true),
        @Index(name = "idx_now_cms_preview_token_comp_scope_active",
            columnList = "comp_oid,cnt_oid,cnt_locale,cnt_path,item_status"),
        @Index(name = "idx_now_cms_preview_token_expire_time",
            columnList = "expire_time"),
        @Index(name = "idx_now_cms_preview_token_status_update_time",
            columnList = "item_status,update_time")
    })
```

**Repository 쿼리**

| method | 비고 |
| --- | --- |
| `findByTokenHash` | `token_hash` UNIQUE 인덱스 활용 |
| `findAllByCompOidAndCntOid` | `insert_time asc, oid asc` |
| `findAllActiveByCompOid` | `item_status='ENABLED'` AND `expire_time > :now`, `expire_time asc` |
| `findAllExpiredByCompOid` | `expire_time <= :now` OR `item_status <> 'ENABLED'`, `expire_time asc` |
| `countByTokenHash` | 중복 사전 검사 |

**어댑터** — SPI 6종 구현.

### 1.6 검증

- `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava`
- 엔티티 인덱스와 DBML 대조
- 모든 쿼리의 tenant 조건 포함 여부 검토 (`getByHash`/`existsByHash`만 예외적으로 tenant 무관)

---

## 단계 2: 서비스 도메인 규칙

### 2.1 `now-cms-service` — `CmsPreviewTokenService` operation 추가

| method | 설명 |
| --- | --- |
| `get(String compOid, String oid)` | tenant 범위 단건 조회 |
| `listByContent(String compOid, String cntOid)` | 콘텐츠 범위 목록 |
| `listActive(String compOid)` | 활성 토큰 목록 |
| `listExpired(String compOid)` | 만료·폐기된 토큰 목록 |
| `CmsPreviewToken.Issued issue(String compOid, String cntOid, String cntLocale, String cntPath, Long expireTime)` | 발급. 원문 토큰 반환 |
| `CmsPreviewToken.DTO revoke(String compOid, String oid)` | 폐기 |
| `CmsPreviewToken.DTO validate(String token, String cntLocale, String cntPath)` | 공개 검증 |

### 2.2 `now-cms-service-default` — `DefaultCmsPreviewTokenService`

**생성자**

```java
public DefaultCmsPreviewTokenService(
    IdGenerator idGenerator,
    CmsPreviewTokenRepository repository,
    CmsContentRepository contentRepository,
    CmsRouteRepository routeRepository,
    EventPublisher eventPublisher)
```

**`issue(...)` 순서**

1. 필수값 검증 (`compOid`, `cntOid`, `cntLocale`, `cntPath`) → `REQUIRED_ERROR`
2. `cntLocale` 정규화 (`CmsRoutePath.normalizeLocale`) 실패 또는 길이 초과 → `DATA_VALIDATE_ERROR`
3. `cntPath` 정규화 (`CmsRoutePath.normalizePath`) 실패 또는 길이 초과 → `DATA_VALIDATE_ERROR`
4. 만료 시각 검증: `expireTime`이 없으면 `DEFAULT_TTL_MILLIS` 적용. past이면 `DATA_VALIDATE_ERROR`. `MAX_TTL_MILLIS` 초과 시 상한으로 제한.
5. 콘텐츠 조회 → 미존재 `DATA_NOT_FOUND`, tenant 불일치 `ACCESS_DENIED`
6. **경로 검증**: `routeRepository.findByPath(compOid, locale, path)` 조회
   - 라우트 없음 → `DATA_VALIDATE_ERROR`
   - 라우트의 `cnt_oid`가 대상과 다름 → `ACCESS_DENIED`
7. 토큰 원문 생성 → 해시 계산
8. 해시 중복 검사 (`existsByHash`) → `ALREADY_REGISTERED_VALUE`
9. 저장 (`item_status='ENABLED'`)
10. **원문 토큰은 `Issued`로 감싸서 반환.** DTO에는 `tokenHash`만 저장된다.

**`validate(token, cntLocale, cntPath)` 순서**

1. 토큰 형식 검사 (`CmsPreviewTokenHash.isValidTokenFormat`) → 불일치 `ACCESS_DENIED`
2. 해시 계산 → `repository.getByHash(hash)`
3. 행 없음 → `ACCESS_DENIED`
4. `item_status != 'ENABLED'` → `ACCESS_DENIED`
5. `expireTime <= now` → `ACCESS_DENIED`
6. `cntLocale` 정규화 후 비교 → 불일치 `ACCESS_DENIED`
7. `cntPath` 정규화 후 **정확 비교** → 불일치 `ACCESS_DENIED`
8. 콘텐츠 조회 → 미존재 `DATA_NOT_FOUND`, tenant 불일치 `ACCESS_DENIED`
9. 콘텐츠 `item_status='DELETED'` → `ACCESS_DENIED`
10. 유효한 토큰 DTO 반환

- 만료·폐기·변조·범위불일치는 **모두 `ACCESS_DENIED`**. (토큰 상태 탐지 오라클 방지)

**`revoke(compOid, oid)`**

- tenant 범위 조회 → 미존재 `DATA_NOT_FOUND`
- `item_status='DISABLED'` 전환 + `delete_user`/`delete_time` 기록
- 이벤트 발행

**`remove(dto)`** — 유지하되 tenant 범위 검증 추가.

### 2.3 검증

- `./gradlew :now-cms:now-cms-service-default:compileJava`
- 서비스 단위 테스트:
  - 필수값 4종 누락
  - 로케일 형식 오류 / 길이 초과
  - 경로 형식 오류 / 길이 초과
  - 경로가 콘텐츠의 실제 경로가 아님 → `DATA_VALIDATE_ERROR`
  - 경로가 다른 콘텐츠의 경로 → `ACCESS_DENIED`
  - 콘텐츠 미존재 / tenant 불일치
  - 만료 시각이 past
  - 해시 중복
  - 발급 결과에 원문 토큰이 있고 DB 저장 DTO에는 hash만 존재
  - `validate`: 정상 토큰 성공
  - `validate`: 만료 토큰 거부
  - `validate`: 폐기(DISABLED) 토큰 거부
  - `validate`: 변조 토큰(해시 불일치) 거부
  - `validate`: 형식 오류 토큰 거부
  - `validate`: locale 불일치 거부
  - `validate`: path 불일치 거부
  - `validate`: **prefix 우회 시도 거부** (`/news` 토큰으로 `/news/private` 요청)
  - `validate`: 삭제된 콘텐츠 거부

---

## 단계 3: GraphQL·InterService·REST 계약 연결

### 3.1 GraphQL

- `CmsPreviewTokenGqlService`에 operation 추가 (get/listByContent/listActive/listExpired/issue/revoke).
- `DefaultCmsPreviewTokenGqlService`에 서비스 위임 구현.
- `CmsPreviewTokenQueryGqlController` / `CmsPreviewTokenMutationGqlController`에 필드 매핑.
  - tenant은 `LoggedInfoService.loginUser()`로 서버 소유 값 주입. `inputToDTO`에서 클라이언트 `comp_oid` 무시.
- `cms.graphqls`에 타입 신설:
  - `CmsPreviewToken`, `CmsPreviewTokenInput`, `CmsPreviewTokenIssued`, `CmsPreviewTokenPageResult`, `CmsPreviewTokenQuery`, `CmsPreviewTokenMutation`
  - `Query`/`Mutation` 연결 추가.
- **`validate`는 GraphQL에 노출하지 않는다.** (공개 경로는 별도 REST)

### 3.2 InterService

`CmsContentInterService`에 추가:

- `listPreviewTokens(String compOid, String cntOid)`
- `validatePreviewToken(String compOid, String token, String cntLocale, String cntPath)`

`DefaultCmsContentInterService`에 구현.

### 3.3 persistence REST

- `CmsPreviewTokenRestRepository`에 SPI 구현 6종, Controller에 대응 endpoint 6쌍 추가.

### 3.4 공개 검증 REST 엔드포인트 (`now-cms-webmvc-server`)

- `CmsPreviewTokenPublicController` — 인증 없는 공개 경로.
  - `POST /api/cms/preview/validate`
  - body: `token`, `cntLocale`, `cntPath`
  - 응답: 유효하면 `cnt_oid`, `rev_oid`(draft 우선), `cnt_locale`, `cnt_path`, `expire_time`. **토큰 hash는 포함하지 않는다.**
  - 무효면 403 응답 (토큰 원인이 구분되지 않도록)
- `now-cms-webmvc-server`는 `now-cms-service`에 이미 의존한다. 추가 의존은 없다.

### 3.5 검증

- controller/inter delegation 테스트
- `./gradlew :now-cms:now-cms-graphql-service:compileJava :now-cms:now-cms-graphql-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava :now-cms:now-cms-webmvc-server:compileJava`

---

## 단계 4: 테스트 및 검증

### 4.1 테스트 작성

- `CmsPreviewTokenHashTest` (`now-cms-cmm`) — 토큰 생성 유일성·길이·형식, 해시 결정성·길이 64, 서로 다른 토큰의 해시 차이.
- `DefaultCmsPreviewTokenServiceTest` (`now-cms-service-default`) — §2.3의 전 항목.
- `CmsPreviewTokenPersistenceTest` (`now-cms-persistence-jpa`) — 해시 UNIQUE 위반, tenant 범위 조회, 만료 인덱스 활용 쿼리, 활성/만료 분리, 인덱스 반영.
- `CmsPreviewTokenGqlControllerTest` (`now-cms-graphql-service-default-controller`) — 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시.
- `DefaultCmsContentInterServiceTest` (`now-cms-inter-default`) — 토큰 capability 2종 위임 추가.
- 공개 검증 REST 테스트 (`now-cms-webmvc-server`) — 유효/만료/변조 응답, 응답에 hash 미포함.

### 4.2 회귀 검증

- 기존 CMS 테스트 전체 수행(#74~#80 회귀 확인).
- `git diff --check`
- `graphify update .`

### 4.3 명령

- 13개 모듈 `compileJava`
- `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test :now-cms:now-cms-webmvc-server:test`

`:now-cm:now-cm-gen:test` 전체 실행 금지.

---

## 단계 5: 보고서 및 문서 반영

- `now-cms/GLOSSARY.md` 갱신.
  - §5.10 미리보기 토큰 신설 (참조 단위·토큰 생성·경로 scope·만료·폐기·검증·정리 전략·공개 경로).
  - §11.2 보안 원칙 보강 (토큰 hash 노출 금지, 공개 검증 경로 분리).
  - §13.2 검증 표 `Preview Token` 행 보강.
  - §15 신규 질문 등록(HMAC 도입, 타이밍 안전 비교, 만료 후 재발급, 정리 주기·보존기간 정책, 만료 인덱스 활용 형태).
- `aiworks/working/2026_10/task_m100_81_stage1.md` 단계별 완료보고서 작성 → 승인 요청.
- `aiworks/report/2026_10/task_m100_81_report.md` 최종 결과보고서 작성.
- `aiworks/todos/2026_10/todo_20261026.md` #81 상태 갱신.
- `git commit`과 `gh issue close 81`은 각각 작업지시자 승인 후 수행한다.
