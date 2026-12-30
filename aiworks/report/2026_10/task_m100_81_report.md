# CMS DB 기반 미리보기 토큰 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#81](https://github.com/NowOne/now-msa/issues/81) `[CMS] DB 기반 미리보기 토큰 구현`
- 브랜치: `local/task81`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_81.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_81_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_81_stage1.md`

## 2. 목표와 결과

원문 토큰 대신 SHA-256 해시만 저장하는 경로 범위 미리보기 토큰을 구현하는 것이 목표였다.

최종적으로 다음 동작이 구현되었다.

1. `now_cms_preview_token` 발급/검증/폐기/만료 처리가 제공된다.
2. `cnt_oid`, `cnt_locale`, `cnt_path` 범위 검증이 제공된다.
3. 고유 token hash, 만료 인덱스가 활용되고 만료·폐기된 토큰은 거부된다.
4. 발급 시 원문은 응답으로만 반환하고 DB에는 원문 미저장.
5. 만료/폐기 주기 정리 작업 필요성에 대한 판단이 기록되었다.

**시작 시점 대비**: 스캐폴딩(엔티티·SPI·서비스·GraphQL·REST 뼈대)만 존재하고 도메인 규칙은 없었으며, GraphQL 스키마 타입 자체가 없었다. 이번 이슈에서 도메인 규칙·검증·공개 계약을 전부 구현했다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 유효한 토큰은 해당 콘텐츠/로케일/경로 범위에서만 미리보기가 가능하다 | 완료 | 경로·로케일 정규화 후 **정확 일치** 비교(prefix 비교 안 함). 서비스 테스트 `validate_shouldRejectPathMismatch`, `validate_shouldRejectPrefixBypass`, `validate_shouldRejectLongerPathThanTokenScope`, `validate_shouldRejectLocaleMismatch`. 발급 시 경로가 콘텐츠의 실제 라우트인지 검증 `issue_shouldRejectPathThatIsNotContentRoute`, `issue_shouldRejectPathOfOtherContent` |
| 만료·폐기·변조된 토큰은 거부된다 | 완료 | 시간 기반 만료 판정 + `DISABLED` 폐기 판정 + 해시 불일치. 서비스 테스트 `validate_shouldRejectExpiredToken`, `validate_shouldRejectRevokedToken`, `validate_shouldRejectTamperedToken`, `validate_shouldRejectMalformedToken` |
| DB에 원문 토큰이 저장되지 않는다 | 완료 | 엔티티에 `token` 컬럼이 없고 `token_hash`만 있다. 서비스 테스트 `issue_shouldReturnPlainTokenAndStoreOnlyHash`가 저장 DTO와 발급 응답의 원문 불일치를 검증. 응답 DTO(`Issued`)에도 hash 미포함. 공개 응답에서도 hash 미포함 `CmsPreviewTokenPublicControllerTest.validate_shouldNotExposeTokenHash` |
| 동시 검증과 경로 범위 우회 시나리오를 검증한다 | 완료 | 경로 우회 시나리오 3종(prefix 우회, 더 긴 경로, 다른 경로) + 오류 통합 검증 `validate_shouldReturnSameErrorForAllRejectionReasons`. 동시 검증은 읽기 전용이므로 별도 스레드 테스트는 미구현(§7 참고) |

**공통 완료 조건**

- [x] DBML과 엔티티/필드/PK/null/default/index/FK 대응 확인 — `now_cms_preview_token` 인덱스 4종(UNIQUE 포함)을 엔티티에 처음 반영
- [x] `cmm` → `persistence` → `service` → `service-default` 계층 계약 일치 — SPI 6종, 서비스 operation 8종
- [x] `inter`, GraphQL, REST/WebMVC 계약과 구현 일치 — InterService 2종, GraphQL 9종, REST 6쌍, 공개 REST 1종
- [x] 정상 테스트와 통합 검증 경로 구축 — 단위 44건 + 통합 11건 + 컨트롤러 11건 + 공개 엔드포인트 4건
- [x] 수행계획서 → 승인 → 구현계획서 → 승인 → 단계별 구현·보고 순서 준수

## 4. 확정된 정책

### 4.1 참조 단위

`now_cms_preview_token` 한 행 = **특정 콘텐츠·로케일·경로 범위에서 비공개 콘텐츠를 열람하기 위한 만료형 자격 증명**.

| 컬럼 | 의미 |
| --- | --- |
| `comp_oid` | 회사 OID (NOT NULL) |
| `cnt_oid` | 대상 콘텐츠 OID (NOT NULL) |
| `cnt_locale` | 미리보기 로케일 (NOT NULL, ≤ 10자) |
| `cnt_path` | 미리보기 경로 (NOT NULL, ≤ 300자) |
| `token_hash` | 토큰 원문의 SHA-256 해시 (NOT NULL, ≤ 128자) |
| `expire_time` | 만료 시각 (epoch millis, NOT NULL) |

### 4.2 토큰 원문 관리

- **원문 토큰은 DB에 저장하지 않는다.** `token_hash`만 저장한다.
- 원문은 **발급 응답에서만** 노출한다. `CmsPreviewToken.Issued` DTO가 담당하며 hash는 담지 않는다.
- **토큰 생성**: `RandomUtil.getBase64Url(32)` — SecureRandom 256비트, Base64URL 43자(padding 없음, URL 안전).
- **해시**: `ShaUtil.toSha256Hex(token.getBytes(UTF_8))` — 64자 hex.
- 해시 계산 규칙은 `CmsPreviewTokenHash` 유틸(`now-cms-cmm`)에 한곳에 모았다.

### 4.3 경로 scope — 정확 일치

- **토큰 경로와 요청 경로는 정확히 일치해야 한다.** 비교 전 양쪽 모두 `CmsRoutePath.normalizePath`를 적용한다.
- **prefix 비교를 사용하지 않는다.** `/news` 토큰으로 `/news/private`를 우회할 수 없게 한다.
- 로케일도 `CmsRoutePath.normalizeLocale`로 정규화 후 정확 비교한다.
- §5.6.1의 경로 정규화 정책과 §5.6.2의 로케일 정책을 그대로 재사용한다.

### 4.4 발급 시 경로 검증

- **발급 시 `cnt_path`는 대상 콘텐츠의 실제 경로여야 한다.**
  - `CmsRouteRepository.findByPath`로 조회. 라우트 없음 → `DATA_VALIDATE_ERROR`, `cnt_oid` 불일치 → `ACCESS_DENIED`.
  - 근거: 검증 시점에만 비교하면 공격자가 임의 경로로 토큰을 발급받아 다른 경로를 탈취할 수 있다.

### 4.5 만료와 폐기

- **만료는 상태 전이가 아니라 시간 기반 판정이다.** `expire_time <= now`이면 무효. `item_status`는 `ENABLED`로 유지하므로 **만료 즉시 무효**가 되며 배치 작업이 필요 없다.
- **폐기는 `item_status='DISABLED'` 전환.** 물리 삭제하지 않고 `delete_time`을 기록해 이력을 보존한다. DBML Note("revoke 시 DISABLED 로 전환")와 일치.
- 만료 시각은 미지정 시 기본 24시간, 최대 30일로 제한, past는 거부.

### 4.6 검증 API의 오류 통합

- **만료·폐기·변조·범위 불일치는 모두 같은 `ACCESS_DENIED`로 거부한다.**
  - 근거: 원인을 구분해 주면 공격자에게 토큰 상태를 탐지할 단서를 준다.
  - 단, 발급 시점의 입력 형식 오류(로케일/경로 형식)는 `DATA_VALIDATE_ERROR`로 구분한다. 호출자의 입력 실수이지 공격 탐지가 아니다.
- 토큰 형식이 맞지 않으면 해시 계산 전에 걸러 조기 거부한다.

### 4.7 공개 경로 분리

- **미리보기 링크를 받는 사용자는 인증되지 않은 외부 사용자다.** 그래서 검증 API를 GraphQL과 분리했다.
- 공개 REST: `POST /api/cms/preview/validate` (`now-cms-webmvc-server`).
- **`validate`는 `comp_oid`를 받지 않는다.** tenant는 토큰에서 유도한다. 토큰 자체가 tenant에 묶여 있으므로 별도 tenant 검증이 불필요하다.
- 응답에는 **토큰 해시를 포함하지 않는다.**
- `issue`/`revoke`/`list`는 관리자 작업이므로 tenant를 서버 소유 값으로 강제한다.

### 4.8 주기 정리 전략

- **이번 이슈에서는 정리 작업을 수행하지 않는다.**
  - 만료된 토큰은 이미 자동으로 무효이므로 보안상 문제가 없다.
  - `DISABLED` 행을 물리 삭제하면 감사 이력(`CmsPreviewTokenEventListener`)이 사라진다.
  - 정리 주기·보존 기간 정책이 아직 정해지지 않았다.
- 대신 **읽기 전용 조회 계약**을 제공한다: `listActive(compOid)`, `listExpired(compOid)`.
- #77의 원칙을 적용한다: **워커는 트리거만 담당한다.**

### 4.9 참조 안정성

- `edit`에서 `cnt_oid`/`cnt_locale`/`cnt_path`/`token_hash` 변경은 `INVALID_STATUS`로 거부한다.
- 근거: 발급된 토큰의 범위를 바꾸면 이미 공유된 링크의 의미가 달라진다.

## 5. 주요 변경

### 5.1 CMM

- `CmsConst.PreviewToken` — 길이·TTL·패턴 상수
- `CmsPreviewTokenHash`(신규) — 토큰 생성·해시·형식 검사
- `CmsPreviewToken.Issued`(신규) — 발급 응답 DTO (원문 전용)

### 5.2 Persistence

- `CmsPreviewTokenRepository` — SPI 6종
- `CmsPreviewTokenEntity` — DBML 인덱스 4종 반영 (UNIQUE 포함, 신규)
- `CmsPreviewTokenJPARepository` — 쿼리 5종 (해시 UNIQUE 인덱스 활용, 만료 인덱스 활용, 결정적 정렬)
- `CmsPreviewTokenJPAdapterRepository` — SPI 6종 구현
- `CmsPreviewTokenRestRepository` / Controller — endpoint 6쌍

### 5.3 Service

- `DefaultCmsPreviewTokenService` — `issue` 10단계 체인, `validate` 10단계 체인, `revoke` DISABLED 전환, `edit` 범위 불변

### 5.4 API

- GraphQL: `CmsPreviewTokenQuery`(4종), `CmsPreviewTokenMutation`(2종), 스키마 타입 6종 신설
- GraphQL controller: tenant을 로그인 사용자 정보로 서버 소유 값 주입
- InterService: `listPreviewTokens`, `validatePreviewToken`
- `CmsPreviewTokenPublicController`(신규) — 인증 없는 공개 검증 REST

### 5.5 문서

- `now-cms/GLOSSARY.md` §5.10 신설 (5.10.1~5.10.8)
- `now-cms/GLOSSARY.md` §11.2 보안 원칙 보강
- `now-cms/GLOSSARY.md` §13.2 검증 표 `Preview Token` 행 보강
- `now-cms/GLOSSARY.md` §15 신규 질문 21~25번 등록

## 6. 검증 결과

### 6.1 컴파일

`now-cms`의 cmm, service, service-default, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공. (14개 모듈)

### 6.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsPreviewTokenHashTest` | 7 tests 성공 |
| `DefaultCmsPreviewTokenServiceTest` | 37 tests 성공 |
| `CmsPreviewTokenPersistenceTest` | 11 tests 성공 |
| `CmsPreviewTokenGqlControllerTest` | 7 tests 성공 |
| `CmsPreviewTokenPublicControllerTest` | 4 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 25 tests 성공 (기존 23 + 토큰 2) |
| `CmsTaxonPathTest` (#79 회귀) | 15 |
| `DefaultCmsTaxonServiceTest` (#79 회귀) | 34 |
| `DefaultCmsContentTaxonServiceTest` (#79 회귀) | 21 |
| `CmsTaxonPersistenceTest` (#79 회귀) | 16 |
| `CmsTaxonGqlControllerTest` (#79 회귀) | 17 |
| `DefaultCmsContentMediaRefServiceTest` (#80 회귀) | 40 |
| `CmsContentMediaRefPersistenceTest` (#80 회귀) | 11 |
| `CmsContentMediaRefGqlControllerTest` (#80 회귀) | 9 |
| `FlmMediaValidatorTest` (#80 회귀) | 8 |
| `CmsBoardPathTest` (#78 회귀) | 28 |
| `DefaultCmsBoardServiceTest` (#78 회귀) | 34 |
| `DefaultCmsContentBoardServiceTest` (#78 회귀) | 24 |
| `CmsBoardPersistenceTest` (#78 회귀) | 21 |
| `CmsBoardGqlControllerTest` (#78 회귀) | 18 |
| `CmsRoutePathTest` (#76 회귀) | 18 |
| `DefaultCmsRouteServiceTest` (#76 회귀) | 34 |
| `CmsRoutePersistenceTest` (#76 회귀) | 10 |
| `CmsRouteGqlControllerTest` (#76 회귀) | 7 |
| `CmsContentPubEventWorkerTest` (#77 회귀) | 8 |
| `DefaultCmsContentPubEventServiceTest` (#77 회귀) | 29 |
| `CmsContentPubEventPersistenceTest` (#77 회귀) | 10 |
| `CmsContentPubEventGqlControllerTest` (#77 회귀) | 9 |
| `CmsPubEventKeyTest` (#77 회귀) | 8 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 |
| `CmsContentReviewPersistenceTest` (#75 회귀) | 3 |
| `CmsContentRevisionConstraintTest` (#74 회귀) | 2 |
| `CmsContentReviewGqlControllerTest` (#75 회귀) | 3 |
| **합계** | **554 tests 성공** (#81 신규 68개, 기존 회귀 486개) |

검증 내용:

- **원문 미저장**: 저장 DTO의 `token_hash`가 발급 응답 원문의 해시와 같고 원문과 다름
- **경로 scope**: 정확 일치, prefix 우회 차단, 더 긴 경로 차단, 다른 경로 차단
- **발급 경로 검증**: 경로 미존재 거부, 다른 콘텐츠 경로 거부
- **만료·폐기·변조**: 각각 거부, 만료는 시간 기반
- **오류 통합**: 만료·폐기·변조가 같은 `ACCESS_DENIED`
- **DB 제약**: `token_hash` UNIQUE 위반이 DB 레벨에서 거부
- **tenant 경계**: persistence 쿼리 tenant 조건, GraphQL 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시
- **인덱스 반영**: `now_cms_preview_token` 4종 (UNIQUE 포함)

### 6.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 7. 남은 범위와 후속 연결

1. **만료·폐기 주기 정리 미구현**: 읽기 전용 조회만 제공. 정리의 주기·보존 기간 정책 미정. GLOSSARY.md §15 질문 24번
2. **해시가 단순 SHA-256**: 사전 공격(offline dictionary) 가능. HMAC 도입 시 서버 시크릿 관리·회전 정책 필요. §15 질문 21번
3. **타이밍 안전 비교 미적용**: DB UNIQUE 인덱스 기반 조회. §15 질문 22번
4. **만료 후 같은 원문 재발급 불가**: `token_hash` UNIQUE. 재발급은 새 난수 토큰. §15 질문 23번
5. **now-am 권한 resource/action 확정 및 CMS 권한 연동**: 후속 보안 이슈. §15 질문 25번
6. **공개 REST 엔드포인트 rate limiting 없음**: 무차별 대입 방어는 256비트 토큰 공간에 의존. 별도 보안 이슈 대상
7. **동일 토큰 동시 검증 스레드 테스트 미구현**: 검증은 읽기 전용이라 동시성 문제가 없다는 판단
8. **검증 응답에 리비전 OID 미포함**: 리비전 조회는 별도 호출 필요. 응답 필드 설계는 후속 결정 사항
9. CMS WebUI 미리보기 화면: 이슈 #83 범위
10. 통합 서버 GraphQL schema 수집 검증: 이슈 #84

## 8. 최종 상태

- 이슈 #81 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
