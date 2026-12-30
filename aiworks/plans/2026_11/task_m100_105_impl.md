# 구현계획서 — [#105] [CMS] DB 기반 미리보기 토큰 구현

- Issue: https://github.com/NowOne/now-msa/issues/105
- Milestone: `V1.0.0` → `m100`
- 브랜치: `local/task105` (기준 `59da71cd2`)
- 작성일: 2026-11-09
- 대응 수행계획서: `aiworks/plans/2026_11/task_m100_105.md` v1 (**승인 완료** — D1~D13 확정, D11 은 **(a) 관리자 `tokenHash` 유지** 로 확정)
- 실행 모드: **Interactive** (Stage마다 승인 요청)
- 총 단계: **5단계**

---

## 0. 확정된 설계 결정 (승인본)

| ID | 결정 |
|---|---|
| D1 | 관리자 조작은 GraphQL(`issue`/`revoke`/`listActive`/`listExpired`), 공개 검증은 별도 비인증 REST `POST /api/cms/preview/validate`. 클라이언트 `comp_oid` 미수신 |
| D2 | 공개 검증은 **현재 선택된 스키마** 안에서 `token_hash` UNIQUE 로 행 탐색. 토큰 해시로 Schema 추정 금지. 응답은 `cnt_oid`·`cnt_locale`·`cnt_path`·`expire_time` 만 |
| D3 | `CmsRouteService` 에 “상태 무관 exact 경로 조회” 공개 operation 1건 추가. `resolve(...)` 는 폴백·콘텐츠 해석 예외가 있어 **재사용하지 않는다** |
| D4 | DBML 인덱스 4종을 `CmsPreviewTokenEntity` 에 `@Index` 로 반영. **DBML 스키마 변경 없음** |
| D5 | 만료는 시간 판정(`expire_time <= now`). 상태 전이 아님. 배치 워커 없음 |
| D6 | TTL 기본 24h · 최대 30d · 과거 시각 거부(`DATA_VALIDATE_ERROR`) |
| D7 | 검증 요청이 로케일·경로를 함께 받고, 양쪽 정규화 후 **정확 일치** 비교. prefix 비교 금지 |
| D8 | 폐기는 `item_status='DISABLED'` + `delete_user`/`delete_time` 기록. 물리 삭제 없음 |
| D9 | `token_hash` UNIQUE 위반 시 새 난수 **1회 재시도** 후 실패 시 명시적 오류 |
| D10 | 만료·폐기 행 정리 작업 없음. `listActive`/`listExpired` 조회 계약만 제공 |
| D11 | **(a) 확정** — 관리자 `CmsPreviewToken` 타입의 `tokenHash` 노출 유지(현행 Grid 계약 불변). **공개 검증 응답에만 해시 미노출** |
| D12 | InterService 미추가 |
| D13 | `issueCmsPreviewToken`/`revokeCmsPreviewToken` UI 쿼리 문서를 `now-cm-webui` **소스 JS** 에 등록. `dist/` 재생성 금지 |

---

## 1. 단계 구성

### Stage 1 — 계약·모델·규칙 계층

**목표**: DTO·상수·규칙(Guard)·엔티티 인덱스·서비스 인터페이스 시그니처를 확정한다. 서비스 구현은 포함하지 않는다.

**변경 파일(허용)**
- `now-cms/now-cms-cmm/.../dto/CmsPreviewToken.java` — `Issued`(원문·대상 식별자·만료, **해시 미포함**) / `Validated`(검증 결과: `cntOid`·`cntLocale`·`cntPath`·`expireTime`) DTO 추가
- `now-cms/now-cms-cmm/.../constant/CmsConst.java` — `PreviewToken` 에 `MAX_CNT_OID_LENGTH(50)` · `MAX_CNT_LOCALE_LENGTH(10)` · `MAX_CNT_PATH_LENGTH(300)` 보강
- `now-cms/now-cms-persistence-jpa/.../entity/CmsPreviewTokenEntity.java` — `@Table(indexes = ...)` 4종 (D4)
- `now-cms/now-cms-service/.../service/CmsPreviewTokenService.java` — 시그니처 선언
- `now-cms/now-cms-service-default/.../util/CmsPreviewTokenGuard.java` — **신규** 규칙 계층
- `now-cms/now-cms-service-default/src/test/.../CmsPreviewTokenGuardTest.java` — **신규**

**구현 상세**
1. `Issued` DTO: `token`(원문) · `cntOid` · `cntLocale` · `cntPath` · `expireTime`. `tokenHash` 필드 **없음**(§5.10.2).
2. `Validated` DTO: `cntOid` · `cntLocale` · `cntPath` · `expireTime`. 해시 없음(§5.10.7).
3. `CmsPreviewTokenGuard`(서비스 계층 규칙):
   - `assertIssueInput(...)` — `cntOid` 필수·길이, 로케일/경로 **정규화 후** 형식 검증(`CmsRoutePath.normalizeLocale`/`normalizePath` + `isValidLocale`/`isValidPath`), `expireTime` 범위(D6)
   - `assertTokenFormat(String)` — `CmsPreviewTokenHash.isValidTokenFormat` 기반 조기 거부(§5.10.6)
   - `assertScopeMatch(...)` — 정규화 후 로케일·경로 **정확 일치**(prefix 금지)(§5.10.3)
   - 오류 코드: 입력 형식/범위 → `DATA_VALIDATE_ERROR`, 범위 불일치(검증 시점) → `ACCESS_DENIED`(§5.10.6)
4. `CmsPreviewTokenService` 시그니처:
   ```java
   CmsPreviewToken.Issued issue(String cntOid, String cntLocale, String cntPath, Long expireTime);
   CmsPreviewToken.Validated validate(String token, String cntLocale, String cntPath);
   CmsPreviewToken.DTO revoke(String oid);
   List<CmsPreviewToken.DTO> listActive();
   List<CmsPreviewToken.DTO> listExpired();
   ```
   - 컴포넌트 소유 회사(`compOid`)는 **서버 결정값**으로 주입한다(§9.2: 클라이언트 `compOid` 를 신뢰하지 않음). 서비스 시그니처에는 두지 않고, 서비스 구현이 서버 컨텍스트에서 결정한다.
   - **서버 결정 `compOid` 의 출처(Stage 3 에서 확정, Stage 2 에서 확정)**:
     - 관리자 GraphQL 경로 → `AbstractBaseMutationGqlController.currentCompOid()`(= `CmRequestContext.getCompOid()`, 신뢰된 tenant 컨텍스트). 공통 베이스의 `isCompOid()` 기본값(false)과 무관하게 **도메인 operation 에서 명시적으로** 주입한다.
     - 공개 REST 경로 → **클라이언트 입력 없음**. 토큰 row 의 `comp_oid` 가 유일한 권위이며, 콘텐츠·라우트 소유公司与 일치하는지 서비스가 검증한다.

**검증**
```bash
./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence-jpa:compileJava \
          :now-cms:now-cms-service:compileJava :now-cms:now-cms-service-default:compileJava
./gradlew :now-cms:now-cms-service-default:test --tests "*CmsPreviewTokenGuardTest*"
```
**완료 기준**: 컴파일 통과 · Guard 테스트 통과 · DTO 에 원문/해시 경계가 리플렉션으로 검증됨 · 인덱스 4종이 JPA `@Index` 로 존재.

---

### Stage 2 — 서비스 구현

**목표**: `DefaultCmsPreviewTokenService` 에 발급·검증·폐기·목록을 구현한다. 조회는 전부 서비스 계층 `SearchParam`(§10, 파생 쿼리 금지).

**변경 파일(허용)**
- `now-cms/now-cms-service-default/.../impl/DefaultCmsPreviewTokenService.java`
- `now-cms/now-cms-service-default/.../impl/DefaultCmsRouteService.java` — D3 경로 조회 operation 구현
- `now-cms/now-cms-service/.../service/CmsRouteService.java` — D3 시그니처 추가
- `now-cms/now-cms-service-default/src/test/.../DefaultCmsPreviewTokenServiceTest.java` — **신규**
- `now-cms/now-cms-service-default/src/test/.../DefaultCmsRouteServiceTest.java` — 조회 operation 테스트 추가

**구현 상세**
1. **issuance(`issue`)** — 순서: ① 입력 검증(Guard) ② 경로 조회(D3) → 없으면 `DATA_VALIDATE_ERROR` ③ 라우트 `cnt_oid` ≠ 요청 `cnt_oid` → `ACCESS_DENIED` ④ 토큰 생성(`CmsPreviewTokenHash.generateToken`) ⑤ 해시 계산 ⑥ `expireTime` 결정(미지정 → 기본 24h, 최대 30d 클램프 후 과거 시각 거부) ⑦ row 저장(**해시만**) ⑧ `Issued` 반환(원문 포함).
   - 저장 시 `token_hash` UNIQUE 위반(`DataIntegrityViolationException`) → **1회 재시도**(새 난수) → 재실패 시 `CmException`(D9).
2. **검증(`validate`)** — ① 토큰 형식 조기 거부(형식 오류는 `DATA_VALIDATE_ERROR`) ② 해시 계산 ③ `SearchParam(token_hash)` 로 행 조회 — 없으면 `ACCESS_DENIED` ④ `item_status != 'ENABLED'` → `ACCESS_DENIED`(폐기) ⑤ `expire_time <= now` → `ACCESS_DENIED`(만료) ⑥ 요청 로케일·경로 정규화 후 row 와 정확 일치 → 불일치 `ACCESS_DENIED` ⑦ `Validated` 반환.
   - **만료·폐기·변조·범위 불일치 오류가 모두 동일**해야 한다(§5.10.6) → 테스트로 고정.
3. **폐기(`revoke`)** — `oid` 기준 `item_status='DISABLED'` + `delete_user`(현재 사용자)·`delete_time`(현재 시각) 기록. 물리 삭제 없음(D8). `CmsPreviewToken.Event.EDIT` 발행.
4. **목록(`listActive`/`listExpired`)** — `SearchParam` + 정렬(`expireTime` ASC → `oid` ASC). `listExpired` 는 `expire_time <= now` 조건.
   - `SearchParam` 의 `OpType` 지원 여부를 Stage 2 착수 시 확인하고, 미지원이면 저장소 `@Query` 로 되돌리지 않고 **서비스 계층 필터**(조회 후 메모리 필터)로 처리한다. 판단 근거를 Stage 보고서에 기록한다.
5. **D3 경로 조회 operation** — `CmsRouteService.findOccupiedPath(String compOid, String locale, String path)` → 상태와 무관한 exact 1건(`SearchParam` 3조건). `DefaultCmsRouteService` 의 기존 private `findPath` 를 그대로 재사용한다.

**검증**
```bash
./gradlew :now-cms:now-cms-service-default:test
```
**완료 기준**: 서비스 테스트 통과(발급·검증 성공/실패 4종·폐기·목록 2종·동시 발급 재시도) · `now-cms-service-default` 전체 회귀 실패 0.

---

### Stage 3 — 공개 계약(GraphQL + 공개 REST)

**목표**: 관리자 GraphQL 조작 4종과 비인증 공개 REST 검증 엔드포인트를 구현한다.

**변경 파일(허용)**
- `now-cms/now-cms-graphql-service/.../CmsPreviewTokenGqlService.java`
- `now-cms/now-cms-graphql-service-default/.../impl/DefaultCmsPreviewTokenGqlService.java`
- `now-cms/now-cms-graphql-service-default-controller/.../CmsPreviewTokenMutationGqlController.java` · `CmsPreviewTokenQueryGqlController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.previewtoken.graphqls`
- `now-cms/now-cms-webmvc-server/src/main/java/com/nowone/web/mvc/spring/api/cms/CmsPreviewTokenValidateController.java` — **신규**(패키지 `com.nowone.web.api` — `GlobalErrorRestExceptionHandler` 대상)
- `now-cm/now-cm-webui/.../base/info/cms/cms.previewtoken.gql.query.js` — UI 쿼리 등록(D13)
- 해당 모듈 테스트

**구현 상세**
1. **SDL** — `CmsPreviewTokenIssued` 타입(원문 `token` + 대상 식별자 + `expireTime`) 추가. Mutation `issue(cntOid: String!, cntLocale: String!, cntPath: String!, expireTime: Long): CmsPreviewTokenIssued` · `revoke(oid: String!): CmsPreviewToken`. Query `listActive: [CmsPreviewToken]` · `listExpired: [CmsPreviewToken]`. **기존 `CmsPreviewToken.tokenHash` 는 유지(D11-a)**.
2. **GraphQL 컨트롤러** — `issue` 는 로그인 사용자·서버 결정 회사·감사 값을 서버에서 주입하고 클라이언트 값을 신뢰하지 않는다. `revoke` 는 소유권 확인 후 폐기. `listActive`/`listExpired` 는 서버 결정 회사 기준.
3. **공개 REST** — `POST /api/cms/preview/validate`, body `{ token, cntLocale, cntPath }`, 응답 `{ cntOid, cntLocale, cntPath, expireTime }`.
   - **인증 요구 없음**(비인증 외부 사용자용). `comp_oid` 를 요청에서 받지 않는다(D1).
   - 응답에 해시 미노출(D2·D11). 오류는 `ACCESS_DENIED` 로 통일.
   - 서버 결정 회사: 서비스가 토큰 row 의 소유 회사를 기준으로 검증하고, 공개 경로에서는 클라이언트가 회사를 지정할 수 없다.
4. **UI 쿼리 등록** — `issueCmsPreviewToken`(variables: 평면 `cntOid`/`cntLocale`/`cntPath`/`expireTime`, 응답 `item`) · `revokeCmsPreviewToken`(variables: `oid`). `cm.cms.js` 의 기대 동작과 일치시킨다. `dist/` 재생성 금지.

**검증**
```bash
./gradlew :now-cms:now-cms-graphql-service-default:compileJava \
          :now-cms:now-cms-graphql-service-default-controller:compileJava \
          :now-cms:now-cms-webmvc-server:compileJava \
          :now-mvc-server:now-admin-mvc-server:compileJava
./gradlew :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test
```
**완료 기준**: SDL↔컨트롤러 매핑 1:1 검증 테스트 통과 · 관리자 서버 `CmsGraphqlSchemaTest` 의 실패가 **baseline 동일**(선기존 `issue` operation 부재 1건은 이번 Stage 에서 해소될 수 있으므로 기준선과 비교해 기록) · UI 쿼리 문서가 유효한 GraphQL 문서.

---

### Stage 4 — 통합·경계 검증

**목표**: 실제 H2 + 실제 JPA 어댑터로 Issue 수락 조건 4개를 검증한다.

**변경 파일(허용)**
- `now-cms/now-cms-persistence-jpa/src/test/.../CmsPreviewTokenIntegrationTest.java` — **신규**(H2 통합)
- `now-cms/now-cms-webmvc-server/src/test/.../CmsPreviewTokenValidateControllerTest.java` — **신규**(공개 REST)
- 필요 시 서비스 테스트 보강

**검증 시나리오**
1. **해시 저장·원문 미저장** — 발급 후 DB row 의 `token_hash` 값이 원문과 다르고, 저장 DTO·엔티티·조회 응답에 원문 필드가 없음을 검증.
2. **만료 거부** — `expire_time` 을 과거로 세팅한 row → `ACCESS_DENIED`.
3. **폐기 거부** — `item_status='DISABLED'` → `ACCESS_DENIED`.
4. **변조 거부** — 원문 1글자 변경 → `ACCESS_DENIED`.
5. **오류 통합** — 2·3·4 가 **동일 오류 코드**임을 검증.
6. **경로 scope 정확 일치·prefix 우회 차단** — `/news` 토큰으로 `/news/private` 요청 → `ACCESS_DENIED`. `/news` 요청 → 성공.
7. **발급 시 경로 검증** — 존재하지 않는 경로 → `DATA_VALIDATE_ERROR`. 다른 콘텐츠의 경로 → `ACCESS_DENIED`.
8. **동시 발급** — 동일 토큰 해시 충돌 시 재발급 동작(1회 재시도) 확인.
9. **동시 검증** — 여러 스레드가 같은 토큰을 동시에 검증해도 모두 일관된 결과(무결성) 를 얻는지 확인.
10. **공개 REST** — `POST /api/cms/preview/validate` 성공/실패 응답 형태와 해시 미노출 검증.

**검증 명령**
```bash
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test \
          :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default:test \
          :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test
```
**완료 기준**: 위 10개 시나리오 통과 · CMS 모듈 전체 회귀 실패 0(신규 실패 0) · `spotlessCheck` 통과.

---

### Stage 5 — 문서 현행화·최종 보고

**목표**: 도메인 SSOT 를 현행화하고 최종 결과를 보고한다.

**변경 파일(허용)**
- `now-cms/GLOSSARY.md`
  - §5.10.2 : `Issued` DTO 계약 반영
  - §5.10.4 : **참조 계약 정정** — 삭제된 `CmsRouteRepository.findByPath(...)` 대신 D3 서비스 operation 으로 서술
  - §5.10.7 : 실제 공개 REST 경로·요청/응답 필드 반영
  - §13.2 : #105 검증 범위 기록
  - §14 : 신규 계약 공백 추가(관리자 `tokenHash` 노출, 구형 `cms.contentpreview.gql.query.js` 잔재, `now-cms-webmvc-server` 부팅 결함 등)
  - §15 : 미결 질문 갱신(Q21~Q24 — HMAC·타이밍 안전 비교·재발급·정리 주기는 **현행 정책과 함께 현행화**)
- `aiworks/working/2026_11/task_m100_105_stage{1..5}.md`
- `aiworks/report/2026_11/task_m100_105_report.md`
- `aiworks/todos/2026_11/todo_20261109.md`

**검증**
```bash
./gradlew :now-cms:now-cms-cmm:spotlessCheck :now-cms:now-cms-persistence-jpa:spotlessCheck \
          :now-cms:now-cms-service-default:spotlessCheck :now-cms:now-cms-webmvc-server:spotlessCheck
```
**완료 기준**: 문서 현행화 완료 · 최종 보고서 작성 · 최종 승인 요청.

---

## 2. 단계별 승인 게이트

| 시점 | 요청 승인 |
|---|---|
| 지금 | **구현계획서 v1** (Stage 1~5 범위·허용 파일 목록) |
| Stage 1 완료 후 | Stage 1 산출물·검증 결과 |
| Stage 2 완료 후 | Stage 2 산출물·검증 결과 |
| Stage 3 완료 후 | Stage 3 산출물·검증 결과 |
| Stage 4 완료 후 | Stage 4 산출물·검증 결과 |
| Stage 5 완료 후 | **최종 보고서** + 통합(merge·push)·Issue 종료 |

## 3. 금지 사항 (작업 전체)

- `:now-cm:now-cm-gen:test` 전체 실행 · GenTest 재실행
- 루트 `build`/`test` 전체 실행
- `now-cm-webui` `dist/` 재생성
- 운영 DDL · 운영 DB 접근
- 승인 없는 Issue 코멘트·종료, push·merge
- 허용 파일 목록 밖 파일 수정(필요 시 **재승인** 요청)
