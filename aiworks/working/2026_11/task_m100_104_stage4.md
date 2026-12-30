# Stage 4 완료보고서 — [#104] [CMS] 콘텐츠 미디어 참조 구현

- Issue: https://github.com/NowOne/now-msa/issues/104 · Milestone `m100`
- 브랜치: `local/task104` · Stage 4 / 5
- 실행 모드: Interactive (Stage별 승인)

---

## 1. Stage 4 목표

외부 도메인과 관리자 화면에 필요한 조회·조작 계약(InterService · GraphQL)을 구현한다.

---

## 2. 변경 내용

| # | 작업 | 파일 |
|---|---|---|
| 4.1 | InterService 계약 신설 — 읽기 전용 3종(`listByContent`·`listByRevision`·`listByMedia`), 모든 조회에 `compOid` 전달 | `now-cms/now-cms-inter/.../CmsContentMediaRefInterService.java` (신규) |
| 4.2 | InterService 구현 — 콘텐츠 소유권을 먼저 확인하고, 소유 회사가 다른 참조는 결과에서 제외 | `now-cms/now-cms-inter-default/.../impl/DefaultCmsContentMediaRefInterService.java` (신규) |
| 4.3 | InterService 테스트 6건 | `now-cms/now-cms-inter-default/src/test/.../DefaultCmsContentMediaRefInterServiceTest.java` (신규) |
| 4.4 | GraphQL 서비스 계약 — `connect`·`unlink`·`listByRevision`·`listByMedia` | `now-cms/now-cms-graphql-service/.../CmsContentMediaRefGqlService.java` |
| 4.5 | GraphQL 서비스 구현 | `now-cms/now-cms-graphql-service-default/.../DefaultCmsContentMediaRefGqlService.java` |
| 4.6 | GraphQL 컨트롤러 확장 — Query(`listByRevision`·`listByMedia`) / Mutation(`connect`·`unlink`) | `now-cms/now-cms-graphql-service-default-controller/.../CmsContentMediaRefQueryGqlController.java` · `...MutationGqlController.java` |
| 4.7 | SDL 확장 — 생성된 범용 `add`/`edit`/`remove` 는 **유지**하고 도메인 조작 4종 추가 | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.contentmediaref.graphqls` |
| 4.8 | 컨트롤러 테스트 6건 (위임·매핑·실제 SDL 파싱) | `now-cms/now-cms-graphql-service-default-controller/src/test/.../CmsContentMediaRefGqlControllerTest.java` (신규) |

### 2.1 공개 계약 상세

**InterService (읽기 전용, 쓰기 capability 없음 — §9.1)**

| 메서드 | 소유권 확인 | 반환 |
|---|---|---|
| `listByContent(compOid, cntOid)` | `CmsContentService.getContent(compOid, cntOid)` — 부재 `DATA_NOT_FOUND`, 타 회사 `ACCESS_DENIED` | 소유 회사의 활성 참조 |
| `listByRevision(compOid, cntOid, revOid)` | 동일 | 소유 회사의 활성 참조 |
| `listByMedia(compOid, mediaOid)` | 콘텐츠 대상이 없어 회사 필터만 적용 | 소유 회사의 활성 참조 |

**GraphQL**

| 구분 | operation | 인자 |
|---|---|---|
| Query | `listByRevision` | `cntOid!`, `revOid!` |
| Query | `listByMedia` | `mediaOid!` |
| Mutation | `connect` | `cntOid!`, `revOid!`, `fieldKey!`, `mediaOid!`, `sortOrder` |
| Mutation | `unlink` | `oid!` |

- 도메인 조작은 콘텐츠·리비전 트리(#103)와 동일한 형태(별도 인자, 서버 소유 값은 서버가 결정)로 두었다.
- 미사용 미디어 정리 정책은 `now-flm` 소유 영역이므로 `listByMedia` 는 **읽기 전용**으로만 제공한다(§5.9.8).

---

## 3. 검증 결과

| 시각 | 명령 | 결과 | 근거 |
|---|---|---|---|
| 2026-11-09 | `now-cms` 5개 모듈 회귀 | **PASS** | cmm 28 · persistence-jpa 33 · service-default 191 · graphql-service-default 3 · graphql-service-default-controller 69 = **324건 / 실패 0** (기존 305 + 신규 19) |
| 2026-11-09 | `:now-cms:now-cms-inter-default:test` | **PASS** | 16건 / 실패 0 (기존 9 + 신규 6 + 기존 경로) |
| 2026-11-09 | `:now-cms:now-cms-webmvc-server:test` | **PASS** | 5건 / 실패 0 |
| 2026-11-09 | `now-admin-mvc-server` `CmsGraphqlSchemaTest` | **FAIL(선기존 baseline 동일)** | 4건 중 1건 실패 — `issue` operation 부재(#106 범위 밖). **Stage 4 변경으로 인한 신규 실패 아님** |
| 2026-11-09 | `spotlessApply` (inter·inter-default·graphql 3개 모듈) | **PASS** | BUILD SUCCESSFUL |

**부작용 복원**: 관리자 서버 테스트가 `now-cm-webui` `dist/js/*.min.js` 를 재생성 → `git checkout -- now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/dist/js/` 로 복원. **소스 JS 변경은 없음.**

**미실행**: `:now-cm:now-cm-gen:test`(금지), 루트 `build`/`test`(금지), `now-cm-webui` `dist/` 재생성(금지), 실제 GraphQL 요청 실행 E2E(#107·#108), 운영 DDL.

---

## 4. 미해결 (Stage 3에서 이월)

1. **어댑터 배치 지점** — 운영 조합 `now-admin-mvc-server` 가 `now-cms-webmvc-server` 를 포함하지 않아 `FlmMediaValidator` 가 비활성. Issue 수락조건 3(타 tenant 미디어 거부)이 운영에서 강제되지 않는다. 선택지 4안은 Stage 3 보고서 §4 참조.
2. `now-cms-webmvc-server` 컨텍스트 부팅 실패 — `CryptoService`·`FlmFileService` 빈 부재(선기존).
3. DB UNIQUE 부재로 동시 요청 중복 가능(D1 잔여 위험).

---

## 5. 다음 단계 진입 조건

Stage 5 (회귀 검증 및 문서 현행화):
1. 본 Stage 4 보고서 승인
2. **어댑터 배치 지점 결정** — 미결이면 잔여 위험으로 §14 에 기록하고 Stage 5 를 진행한다
3. Stage 5 승인 범위 = `now-cms/GLOSSARY.md` · `aiworks/report/2026_11/task_m100_104_report.md` · `aiworks/working/2026_11/task_m100_104_stage5.md` · `aiworks/todos/2026_11/todo_20261109.md` · `graphify-out/**` (소스 코드 변경 없음)
