# Stage 3 완료보고서 — [#105] [CMS] DB 기반 미리보기 토큰 구현

- Issue: https://github.com/NowOne/now-msa/issues/105
- Milestone: `m100`
- 브랜치: `local/task105`
- Stage: 3 / 5 — 공개 계약(GraphQL + 공개 REST)
- 작성일: 2026-11-09
- 대응 계획: `aiworks/plans/2026_11/task_m100_105.md` v1 (승인) · `aiworks/plans/2026_11/task_m100_105_impl.md` v1 (승인)

---

## 1. 목표

관리자용 도메인 조작 GraphQL 4종과 **비인증 공개 검증 REST** 경로를 구현하고, 이미 존재하는
관리자 UI(`cm.cms.js`)가 기대하던 UI 쿼리 문서를 등록한다.

## 2. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-cms/now-cms-graphql-service/.../CmsPreviewTokenGqlService.java` | `issue`/`revoke`/`listActive`/`listExpired` 계약 추가 |
| `now-cms/now-cms-graphql-service-default/.../DefaultCmsPreviewTokenGqlService.java` | 업무 서비스 위임 구현 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsPreviewTokenMutationGqlController.java` | `issue`·`revoke` 매핑 + 서버 결정 회사·사용자 주입 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsPreviewTokenQueryGqlController.java` | `listActive`·`listExpired` 매핑 |
| `now-mvc-server/now-admin-mvc-server/.../graphqlall/cms/cms.previewtoken.graphqls` | `CmsPreviewTokenIssued` 타입 + `issue`/`revoke` Mutation + `listActive`/`listExpired` Query 추가 |
| `now-cms/now-cms-webmvc-server/.../web/api/cms/CmsPreviewTokenValidateController.java` | **신규** 공개 REST `POST /api/cms/preview/validate` |
| `now-cm/now-cm-webui/.../base/info/cms/cms.previewtoken.gql.query.js` | `issueCmsPreviewToken`·`revokeCmsPreviewToken` UI 쿼리 등록 (소스 JS 한정) |
| `now-cms/now-cms-graphql-service-default-controller/src/test/.../CmsPreviewTokenGqlControllerTest.java` | **신규** 7건 |
| `now-cms/now-cms-webmvc-server/src/test/.../web/api/cms/CmsPreviewTokenValidateControllerTest.java` | **신규** 4건 |

## 3. 계약 상세

### 3.1 관리자 GraphQL (인증 필요, 서버 결정 tenant)

- `issue(cntOid: String!, cntLocale: String!, cntPath: String!, expireTime: Long): CmsPreviewTokenIssued`
  - 회사·사용자는 **요청이 아니라** `CmRequestContext`·로그인 컨텍스트에서 주입한다.
  - 반환 타입 `CmsPreviewTokenIssued` 는 **원문 `token` 만** 담고 `tokenHash` 는 없다.
- `revoke(oid: String!): CmsPreviewToken` — 물리 삭제 없이 `DISABLED` 전환.
- `listActive: [CmsPreviewToken]` · `listExpired: [CmsPreviewToken]` — 서버 결정 회사 기준.
- 컨텍스트에 회사가 없으면 공통 베이스의 NPE 대신 **명시적 `NULL_ERROR`** 로 거부한다(공통 베이스 메서드 override).

### 3.2 공개 REST (비인증)

- `POST /api/cms/preview/validate` · 요청 `{ token, cntLocale, cntPath }` · 응답 `{ cntOid, cntLocale, cntPath, expireTime }`
- **회사(`comp_oid`)를 요청에서 받지 않는다.** 검증 대상은 현재 선택된 스키마 안에서 토큰 해시로 찾은 행이 유일한 권위다.
- 응답에 **토큰 해시·원문 모두 포함하지 않는다**(테스트로 검증).
- 패키지를 `com.nowone.web.api.cms` 에 두어 `GlobalErrorRestExceptionHandler`(대상 `com.nowone.web.api`)의 오류 응답 규약을 따른다.
- 이 서버에는 Spring Security 의존이 없어 **자동 인가가 없다.** 인가는 토큰 해시·경로 scope·만료 규칙 자체가 담당한다(§5.10.7).

### 3.3 UI 쿼리 등록

`cm.cms.js` 가 기대하던 `issueCmsPreviewToken`(평면 인자)·`revokeCmsPreviewToken`(`oid`)을 등록했다.
응답 별칭은 공통 패턴(`item:`)을 따른다. **`now-cm-webui` `dist/` 는 재생성하지 않았다.**

## 4. 검증 결과

| 명령 | 결과 | 근거 |
|---|---|---|
| CMS 모듈 5개 `compileJava` + 관리자 서버 `compileJava` | PASS | `BUILD SUCCESSFUL` |
| `:now-cms:now-cms-graphql-service-default-controller:test --tests *CmsPreviewTokenGqlControllerTest*` | PASS | 7건 / 실패 0 |
| `:now-cms:now-cms-webmvc-server:test --tests *CmsPreviewTokenValidateControllerTest*` | PASS | 4건 / 실패 0 |
| CMS 7개 모듈 회귀 | PASS | **393건 / 실패 0** (기준선 382 + 신규 11) |
| `:now-mvc-server:now-admin-mvc-server:test --tests *CmsGraphqlSchemaTest*` | FAIL(잔존 1건) | 4건 중 1건. **실패 지점이 `'issue' operation 부재` → `'retry' operation 부재` 로 이동했다.** `#105` 범위(`issue`/`revoke`)는 **해소**되었고, 남은 `retry` 는 **#106(웹훅 전달 워커) 범위** |
| `webuiQueries_shouldValidateAgainstCmsSchema` | PASS | 신규 UI 쿼리 문서가 실제 SDL 에 대해 유효 |
| `spotlessApply` | PASS | `BUILD SUCCESSFUL` |

- `now-cm-webui` `dist/` 는 빌드 부작용으로 변경되었으나 `git checkout --` 로 복원했다(#103 선례 동일).
- 금지 항목 준수: `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · 운영 DDL 없음.

## 5. 잔여 위험·미해결

- **미실행**: 실제 H2 통합 검증(Stage 4) · GraphQL **실제 요청** 실행 E2E · 공개 REST 실제 기동 E2E(Stage 4 는 MockMvc 단위 검증까지) · 브라우저 세션 E2E(#107) · `graphify update .`(Stage 5).
- 관리자 서버 `CmsGraphqlSchemaTest` 잔존 실패 1건은 **`retry` operation 부재**이며 **#106 범위**다. #105 완료 조건이 아니므로 Stage 5 보고서·§14 에 잔여 항목으로 기록한다.
- 공개 REST 오류 응답은 공통 규약대로 HTTP 500 + `CmmDTO.Response`(errorId 포함)다. HTTP 403 등语义적 상태 코드 분리는 운영(#108) 범위로 남긴다.
- `CmsPreviewTokenEventListener` Spring 빈 미등록(이력 미기록) — §14 기록 대상.
- 발급 권한의 now-am resource/action 미정(§15-25).

## 6. 다음 단계

Stage 4 — 통합·경계 검증(실제 H2 + 실제 JPA 어댑터로 Issue 수락 조건 4종·동시 발급/검증·경로 우회 차단 검증).
