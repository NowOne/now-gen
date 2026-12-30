# CMS DB 기반 미리보기 토큰 구현 단계 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#81](https://github.com/NowOne/now-msa/issues/81) `[CMS] DB 기반 미리보기 토큰 구현`
- 브랜치: `local/task81`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_81.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_81_impl.md`
- 단계: 1~4 완료

## 2. 구현 내용

### 단계 1: 계약·상수 및 persistence 기반

**`now-cms-cmm` — `CmsConst.PreviewToken` 신규**

- `MAX_TOKEN_HASH_LENGTH = 128` (DBML `token_hash VARCHAR(128)`)
- `MAX_TOKEN_LENGTH = 64` / `TOKEN_RANDOM_BYTES = 32` (256비트)
- `DEFAULT_TTL_MILLIS` (24시간) / `MAX_TTL_MILLIS` (30일)
- `TOKEN_PATTERN = "^[A-Za-z0-9_-]{16,64}$"`

**`now-cms-cmm` — `CmsPreviewTokenHash` 유틸 신규**

- `generateToken()` → `RandomUtil.getBase64Url(32)` (SecureRandom 256비트, Base64URL 43자, padding 없음)
- `hash(token)` → `ShaUtil.toSha256Hex(token.getBytes(UTF_8))` → 64자 hex
- `isValidTokenFormat(token)` → Base64URL 패턴 검사

해시 계산 규칙은 여러 계층에서 쓰이므로 `cmm`에 한곳에 모았다.

**`now-cms-cmm` — `CmsPreviewToken.Issued` DTO 신규**

- 발급 응답 전용 DTO. `token` 원문만 담고 `token_hash`는 담지 않는다.

**`now-cms-persistence` — `CmsPreviewTokenRepository` SPI 확장 (6종 추가)**

`get`, `getByHash`, `listByContent`, `listActive`, `listExpired`, `existsByHash`.

- `getByHash`/`existsByHash`만 tenant를 받지 않는다. 공개 검증 경로에서 tenant를 토큰으로부터 유도하기 때문이다.

**`now-cms-persistence-jpa`**

- `CmsPreviewTokenEntity`에 DBML 인덱스 4종 반영 (신규). UNIQUE 포함.
  - `uq_now_cms_preview_token_hash` (`token_hash`, **UNIQUE**)
  - `idx_now_cms_preview_token_comp_scope_active` (`comp_oid,cnt_oid,cnt_locale,cnt_path,item_status`)
  - `idx_now_cms_preview_token_expire_time` (`expire_time`)
  - `idx_now_cms_preview_token_status_update_time` (`item_status,update_time`)
- `CmsPreviewTokenJPARepository`에 쿼리 5종 추가. tenant 조건 포함, 정렬 결정적.
  - `findByTokenHash` (UNIQUE 인덱스 활용) / `countByTokenHash`
  - `findAllByCompOidAndCntOid` (`insert_time asc, oid asc`)
  - `findAllActiveByCompOid` (`item_status='ENABLED'` AND `expire_time > :now`, `expire_time asc`)
  - `findAllExpiredByCompOid` (`expire_time <= :now` OR `item_status <> 'ENABLED'`)
- `CmsPreviewTokenJPAdapterRepository`에 SPI 6종 구현.

### 단계 2: 서비스 도메인 규칙

**`now-cms-service` — `CmsPreviewTokenService` operation 8종 추가**

`get`, `listByContent`, `listActive`, `listExpired`, `issue`, `revoke`, `validate`.

**`now-cms-service-default` — `DefaultCmsPreviewTokenService` 전면 재작성**

생성자: `IdGenerator`, `CmsPreviewTokenRepository`, `CmsContentRepository`, `CmsRouteRepository`, `EventPublisher`.

**`issue(compOid, cntOid, cntLocale, cntPath, expireTime)` — 10단계 체인**

1. 필수값 4종 → `REQUIRED_ERROR`
2. `cntLocale` 정규화 (`CmsRoutePath.normalizeLocale`) 실패·길이 초과 → `DATA_VALIDATE_ERROR`
3. `cntPath` 정규화 (`CmsRoutePath.normalizePath`) 실패·길이 초과 → `DATA_VALIDATE_ERROR`
4. 만료 시각 결정 — 미지정 시 기본 24시간, past는 `DATA_VALIDATE_ERROR`, 최대 30일로 제한
5. 콘텐츠 존재·tenant 검증 → `DATA_NOT_FOUND` / `ACCESS_DENIED`
6. **경로 검증** — `routeRepository.findByPath`로 라우트 조회. 없으면 `DATA_VALIDATE_ERROR`, `cnt_oid` 불일치면 `ACCESS_DENIED`
7. 토큰 원문 생성 → SHA-256 해시 계산
8. 해시 중복 검사 → `ALREADY_REGISTERED_VALUE`
9. 저장 (`item_status='ENABLED'`, `token_hash`만)
10. **원문 토큰은 `Issued`로 감싸서 반환**

**`validate(token, cntLocale, cntPath)` — 10단계 체인**

1. 토큰 형식 검사 → 불일치 `ACCESS_DENIED` (해시 계산 전 조기 거부)
2. 해시 계산 → `getByHash` 조회
3. 행 없음 → `ACCESS_DENIED`
4. `item_status != 'ENABLED'` → `ACCESS_DENIED`
5. `expireTime <= now` → `ACCESS_DENIED`
6. 로케일 정규화 후 정확 비교 → 불일치 `ACCESS_DENIED`
7. **경로 정규화 후 정확 비교** → 불일치 `ACCESS_DENIED` (prefix 비교 안 함)
8. 콘텐츠 존재·tenant 검증
9. 콘텐츠 `item_status='DELETED'` → `ACCESS_DENIED`
10. 유효한 토큰 DTO 반환

만료·폐기·변조·범위 불일치는 **모두 같은 `ACCESS_DENIED`**다.

**`revoke(compOid, oid)`** — `item_status='DISABLED'` 전환 + `delete_time` 기록.

**`edit(dto)`** — `cnt_oid`/`cnt_locale`/`cnt_path`/`token_hash` 변경 시 `INVALID_STATUS`로 거부 (참조 안정성).

### 단계 3: GraphQL·InterService·REST 계약 연결

**GraphQL**

- `CmsPreviewTokenGqlService`에 operation 7종, `DefaultCmsPreviewTokenGqlService`에 서비스 위임 구현.
- `CmsPreviewTokenQueryGqlController`: `getByTenant`, `listByContent`, `listActive`, `listExpired`.
- `CmsPreviewTokenMutationGqlController`: `issue`, `revoke`. `inputToDTO`가 클라이언트 `comp_oid`를 로그인 사용자의 tenant OID로 **덮어쓴다**.
- `cms.graphqls`에 `CmsPreviewToken`/`CmsPreviewTokenInput`/`CmsPreviewTokenIssued`/`CmsPreviewTokenPageResult`/`CmsPreviewTokenQuery`/`CmsPreviewTokenMutation` 타입과 `Query`/`Mutation` 연결 추가. (기존에 스키마 타입 자체가 없었다)
- **`validate`는 GraphQL에 노출하지 않는다.** 공개 경로는 별도 REST.

**InterService**

- `CmsContentInterService`에 capability 2종 추가: `listPreviewTokens`, `validatePreviewToken`.
- `DefaultCmsContentInterService` 생성자 시그니처가 11개 인자로 변경 (`CmsPreviewTokenService` 추가).

**persistence REST**

- `CmsPreviewTokenRestRepository`에 SPI 구현 6종, Controller에 대응 endpoint 6쌍 추가.

**공개 검증 REST (`now-cms-webmvc-server`)**

- `CmsPreviewTokenPublicController` — `POST /api/cms/preview/validate`.
- 인증을 요구하지 않는다. `comp_oid`를 받지 않고 tenant를 토큰에서 유도한다.
- 응답에 **토큰 해시를 포함하지 않는다.**

### 단계 4: 테스트 및 검증

- `CmsPreviewTokenHashTest` 신규. **7 tests** — 토큰 생성(URL 안전 문자·43자·유일성 200회), 해시(결정성·64자 hex·상한), 형식 검사.
- `DefaultCmsPreviewTokenServiceTest` 신규. **37 tests**.
  - 조회 6종, 발급 9종(필수값·로케일/경로 형식·경로 미존재·다른 콘텐츠 경로·콘텐츠 미존재/tenant 불일치·past 만료·만료 상한·해시 중복·**원문 미저장 확인**), 검증 13종(정상·형식 오류·**변조**·만료·폐기·locale 불일치·path 불일치·**prefix 우회**·**더 긴 경로 우회**·삭제된 콘텐츠·콘텐츠 미존재·tenant 불일치·**오류 통합**), 폐기 3종, 수정 3종.
- `CmsPreviewTokenPersistenceTest` 신규. **11 tests** — tenant 범위 조회, 해시 조회(tenant 무관), **해시 UNIQUE 제약 위반**, 중복 검사, 콘텐츠 범위, 활성/만료 분리, 만료순 정렬, 다른 tenant 제외.
- `CmsPreviewTokenGqlControllerTest` 신규. **7 tests** — 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시.
- `CmsPreviewTokenPublicControllerTest` 신규. **4 tests** — 유효 토큰 응답, **응답에 해시 미포함**, 무효 토큰 거부, null 요청 거부.
- `DefaultCmsContentInterServiceTest` 수정 — 생성자 변경 반영, 토큰 capability 2종 위임 검증 추가. 23 → **25 tests**.

### 문서 갱신

- `now-cms/GLOSSARY.md`에 §5.10 미리보기 토큰 신설 (5.10.1~5.10.8).
- §11.2 보안 원칙 보강 (경로 정확 일치, 오류 통합, 해시 노출 금지).
- §13.2 검증 표 `Preview Token` 행 보강.
- §15 신규 질문 21~25번 등록 (HMAC 도입, 타이밍 안전 비교, 만료 후 재발급, 정리 주기·보존기간, now-am 권한 연동).

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsPreviewTokenHash.java`(신규), `CmsPreviewToken.java`(`Issued` DTO) |
| service | `CmsPreviewTokenService.java` |
| service-default | `DefaultCmsPreviewTokenService.java` |
| persistence | `CmsPreviewTokenRepository.java` |
| persistence-jpa | `CmsPreviewTokenEntity.java`, `CmsPreviewTokenJPARepository.java`, `CmsPreviewTokenJPAdapterRepository.java` |
| persistence-rest | `CmsPreviewTokenRestRepository.java` |
| persistence-rest-controller | `CmsPreviewTokenRestRepositoryController.java` |
| graphql | `CmsPreviewTokenGqlService.java`, `DefaultCmsPreviewTokenGqlService.java`, query/mutation controller 2종, `cms.graphqls` |
| inter | `CmsContentInterService.java` |
| inter-default | `DefaultCmsContentInterService.java` |
| webmvc-server | `CmsPreviewTokenPublicController.java`(신규) |
| 테스트 | `CmsPreviewTokenHashTest`, `DefaultCmsPreviewTokenServiceTest`, `CmsPreviewTokenPersistenceTest`, `CmsPreviewTokenGqlControllerTest`, `CmsPreviewTokenPublicControllerTest`, `DefaultCmsContentInterServiceTest` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

`now-cms`의 cmm, service, service-default, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공. (14개 모듈)

### 4.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsPreviewTokenHashTest` | 7 tests 성공 |
| `DefaultCmsPreviewTokenServiceTest` | 37 tests 성공 |
| `CmsPreviewTokenPersistenceTest` | 11 tests 성공 |
| `CmsPreviewTokenGqlControllerTest` | 7 tests 성공 |
| `CmsPreviewTokenPublicControllerTest` | 4 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 25 tests 성공 (기존 23 + 토큰 2) |
| **#81 소계** | **68 tests** (신규 클래스 66 + InterService 추가 2) |

### 4.3 회귀 검증

`#80`까지의 기존 CMS 테스트가 모두 통과했다. 주요 회귀 항목:

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsTaxonPathTest` (#79) | 15 |
| `DefaultCmsTaxonServiceTest` (#79) | 34 |
| `DefaultCmsContentTaxonServiceTest` (#79) | 21 |
| `CmsTaxonPersistenceTest` (#79) | 16 |
| `CmsTaxonGqlControllerTest` (#79) | 17 |
| `DefaultCmsContentMediaRefServiceTest` (#80) | 40 |
| `CmsContentMediaRefPersistenceTest` (#80) | 11 |
| `CmsContentMediaRefGqlControllerTest` (#80) | 9 |
| `FlmMediaValidatorTest` (#80) | 8 |
| `CmsBoardPathTest` (#78) | 28 |
| `DefaultCmsBoardServiceTest` (#78) | 34 |
| `DefaultCmsContentBoardServiceTest` (#78) | 24 |
| `CmsBoardPersistenceTest` (#78) | 21 |
| `CmsBoardGqlControllerTest` (#78) | 18 |
| `CmsRoutePathTest` (#76) | 18 |
| `DefaultCmsRouteServiceTest` (#76) | 34 |
| `CmsContentPubEventWorkerTest` (#77) | 8 |
| `DefaultCmsContentPubEventServiceTest` (#77) | 29 |
| `DefaultCmsContentWorkflowTest` (#75) | 19 |

### 4.4 전체 테스트 합계

**554 tests 성공** — #80 완료 시점 486개 + #81 신규 68개.

### 4.5 기타

- `git diff --check` — 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 5. 남은 사항과 제약

- **만료·폐기 주기 정리 작업을 수행하지 않는다.** 만료된 토큰은 이미 자동으로 무효이므로 보안상 문제가 없다. 대신 `listExpired` 조회 계약만 제공한다. 정리 주기·보존 기간 정책은 §15 질문 24번.
- **해시는 단순 SHA-256이다.** HMAC(서버 시크릿)이 아니므로 토큰 해시에 대한 사전 공격이 가능하다. HMAC 도입 시 시크릿 관리·회전 정책이 필요하다. §15 질문 21번.
- **타이밍 안전 비교를 사용하지 않는다.** DB UNIQUE 인덱스 기반 조회로 일치 여부를 판단한다. §15 질문 22번.
- **만료된 토큰은 같은 원문으로 재발급할 수 없다.** `token_hash` UNIQUE 제약 때문이다. 재발급은 새 난수 토큰으로 처리한다. §15 질문 23번.
- **`field_key`/`token_hash` 수정도 `INVALID_STATUS`로 거부한다.** 발급된 토큰의 범위를 바꾸면 이미 공유된 링크의 의미가 달라진다.
- **실제 다중 인스턴스 동시 검증 스레드 테스트는 추가하지 않았다.** 검증은 읽기 전용이라 동시성 문제가 없다는 판단이지만, 같은 토큰을 동시에 검증하는 시나리오의 테스트는 미구현이다.
- **공개 REST 엔드포인트의 rate limiting을 두지 않았다.** 무차별 대입 방어는 토큰 공간 크기(256비트)에 의존한다. 공개 엔드포인트이므로 별도 보안 이슈에서 다룰 필요가 있다.
- **now-am 권한 문자열이 아직 확정되지 않았다**(#75~#80과 동일). 서버 소유 tenant 주입 + tenant 경계 검증으로 대응했고, 권한 문자열 연동은 후속 보안 이슈에서 처리한다. §15 질문 25번.
- **검증 응답에 리비전 OID를 포함하지 않는다.** 서비스가 `CmsPreviewToken.DTO`만 반환하고 리비전 조회는 별도 호출이 필요하다. 응답 필드 설계는 후속 결정 사항이다.

## 6. 승인 요청

단계 1~4의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
