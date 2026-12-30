# 최종 결과보고서 — [#104] [CMS] 콘텐츠 미디어 참조 구현

- Issue: https://github.com/NowOne/now-msa/issues/104 · Milestone `V1.0.0`(`m100`)
- Provider / Project: github / NowOne/now-msa
- 브랜치: `local/task104` (기준 `5bf1f5171`)
- 수행계획서: `aiworks/plans/2026_11/task_m100_104.md` v1 · 구현계획서: `aiworks/plans/2026_11/task_m100_104_impl.md` v1
- 실행 모드: Interactive (Stage별 승인)
- 완료일: 2026-11-09

---

## 1. 목표와 결과

본문 리비전에 포함된 외부 미디어(`now-flm`) 참조를 `now_cms_cnt_media_ref` 로 구조화해 저장하고, 참조 안정성(리비전 귀속·소유권) 과 정렬 순서 보존을 보장한다.

| # | Issue 수락 조건 | 판정 |
|---|---|---|
| 1 | 미디어 참조가 특정 콘텐츠 리비전에 귀속된다 | **충족** |
| 2 | 정렬 순서와 필드 위치가 보존된다 | **충족** |
| 3 | 존재하지 않는/다른 tenant 미디어 참조가 거부된다 | **부분 충족** — CMS 단독 서버는 강제, 관리자 서버 조합에는 어댑터 미조립(§5 잔여 위험 1) |
| 4 | GraphQL/InterService 조회 계약이 구현된다 | **충족** |

---

## 2. 시작 상태와 핵심 발견

- **골격은 이미 존재했다.** `CmsContentMediaRefEntity`·DTO·Repository·Service·GraphQL 컨트롤러·SDL·WebUI·`CmsContentMediaRefGenTest` 가 2026-11-03 에 생성되어 있었고 **기능만 미구현** 상태였다. → `source-generation-workflow.md` §5 에 따라 **기존 엔티티 기능 개발** 로 처리했고 **GenTest 는 실행하지 않았다**(`:now-cm:now-cm-gen:test` 금지 준수).
- **설계 기저는 이미 확정되어 있었다.** `now-cms/GLOSSARY.md` §5.9.1~§5.9.8 이 이 도메인의 현행 SSOT 였다. 본 작업은 새 설계를 발산시키지 않고 그 결정을 구현했다.
- **`#104` 는 `#80` 의 재등록**이며, 과거 구현은 `local/task80` 브랜치에 남아 있으나 `aiworks/tech/cms_previous_design_decisions.md` 스스로가 "구현 근거로 인용 금지" 라고 명시한다. → 과거 코드는 구조·네이밍 참고로만 사용했다.

---

## 3. 구현 내역 (커밋별)

| 커밋 | Stage | 내용 |
|---|---|---|
| `eee35e5de` | 계획 | 수행계획서 v1 · 구현계획서 v1 작성 |
| `cf9be740a` | 1 | DBML 현행화(헤더·절 주석·Note) · DBML 인덱스 3종 `@Index` 선언 · `CmsMediaValidator` 포트 · 서비스 계약 7종 · `CmsConst.MediaRef` 보강 · persistence SPI 조회 메서드 없음 · 규칙 없는 경로 `UNSUPPORTED_OPERATION` 봉쇄 |
| `a4d93ea52` | 2 | `CmsContentMediaRefGuard` · `DefaultCmsContentMediaRefService` 실구현(리비전 귀속·소유권·`og_image` 일치·중복·불변성·비활성화·`SearchParam` 조회 4종) · 테스트 13건 |
| `4d0a10639` | 3 | `FlmMediaValidator` 어댑터 · `CmsMediaValidatorConfig` · 어댑터 테스트 5건 |
| `ec5b7d671` | 4 | `CmsContentMediaRefInterService`(읽기 3종) + 구현 · GraphQL `connect`·`unlink`·`listByRevision`·`listByMedia` + SDL 등록 · inter 테스트 6건 · 컨트롤러 테스트 6건 |
| `0bb10275b` | 3 보완 | 작업지시자 결정 반영 — CMS 단독 서버에 `now-flm` 전체 스택 조립, 검증 포트 무조건 등록, 포트 조립 테스트 1건 |

---

## 4. 구현된 규칙 요약 (GLOSSARY §5.9 준수)

| 규칙 | 구현 | 오류 |
|---|---|---|
| 리비전 귀속 | `CmsContentGuard.assertRevisionBelongsTo` **재사용** + 콘텐츠 행 잠금 | 미존재 `DATA_NOT_FOUND`, 타 콘텐츠·타 회사 `ACCESS_DENIED` |
| 미디어 소유권 | `CmsMediaValidator` 포트 — 존재만으로 통과시키지 않고 소유 회사를 비교 | 미존재 `DATA_NOT_FOUND`, 타 회사 `ACCESS_DENIED` |
| `og_image` 일치 | 리비전 `og_image_media_oid` 스냅샷과 일치 필수 | 불일치·스냅샷 없음 `DATA_VALIDATE_ERROR` |
| 중복 | `(comp_oid, cnt_oid, rev_oid, field_key, media_oid)` 사전 검사 (`sort_order` 제외) | `ALREADY_REGISTERED_VALUE` |
| 불변성 | `edit` 에서 `cnt_oid`/`rev_oid` 변경 금지 | `INVALID_STATUS` |
| 비활성화 | `item_status=DISABLED` 전환(물리 삭제 없음), 재연결은 `insert_time` 최신 1건만 재활성화 | — |
| 정렬 | `sort_order` → `insert_time` → `oid` (콘텐츠 범위는 `rev_oid` → `field_key` 선행) | — |
| 이벤트 | 신규 `ADD`, 복구·수정·비활성화·정렬 변경 `EDIT`, `REMOVE` 없음 | — |

**조회**: 파생 쿼리 0건. 전부 `SearchParam` (`persistence-jpa-guide.md` §4 Step 1 · `AGENTS.md` §5 규칙 7번).

---

## 5. 검증 결과

| 검증 | 결과 |
|---|---|
| `now-cm` 7개 모듈 테스트 | **346건 / 실패 0** (기준선 305 + 신규 41) |
| `:now-cm:now-cm-gen:compileTestJava` | PASS (실행 금지 준수) |
| `spotlessApply` | PASS |
| 관리자 서버 `CmsGraphqlSchemaTest` | 4건 중 1건 실패 — **baseline 동일**(`issue` operation 부재, #106 범위 밖), 신규 실패 아님 |
| `now-cms-webmvc-server` 전체 컨텍스트 부팅 | **FAIL** — 선기존 결함. flm 스택 조립으로 `FlmFileService` 빈 부재는 해소, `CryptoService` 빈 부재 1건 잔존(`now-cm` 공통 모듈 문제) |
| `graphify update .` | 실행 완료 (46084 노드 / 111758 엣지) |

**미실행(금지)**: `:now-cm:now-cm-gen:test` 전체, 루트 `build`/`test`, `now-cm-webui` `dist/` 재생성(관리자 서버 테스트 부작용은 `git checkout` 으로 복원), 운영 DDL, Issue 조작.
**미실행(범위 밖)**: GraphQL 실행 E2E · 브라우저 E2E(#107·#108), 다중 스키마 운영 검증(#108).

---

## 6. 잔여 위험

1. **관리자 서버 조합에 미디어 검증 어댑터가 없다.** `now-admin-mvc-server` 는 `now-cms-webmvc-server` 를 포함하지 않아 운영 조합에서 소유권 검증이 적용되지 않는다(#108 조립 검증 대상).
2. `now-cms-webmvc-server` 컨텍스트 부팅 실패 — `CryptoService` 빈 부재(`now-cm` 공통 모듈, #108 대상).
3. DB UNIQUE 부재 → 동시 요청 중복 가능(서비스 사전 검사만 방어선).
4. GraphQL 실행 E2E·브라우저 E2E 미수행.
5. `now-cm-webui` `dist/` 번들 미반영.
6. 비활성 참조 행이 여러 개일 때 재활성화되지 않은 행이 잔존할 수 있다(정리 정책 없음 — §5.9.8 에 따라 정리는 `now-flm` 소유 영역).

---

## 7. 문서 반영

- `now-cms/GLOSSARY.md` §5.9.9 신설(구현 기준) · §9.1(InterService 공개 능력) · §9.2(GraphQL 조작) · §14-22~25번(계약 공백 4건) · §15 Q16~Q20 결과 반영.
- `aiworks/plans/2026_11/task_m100_104{,_impl}.md` · `aiworks/working/2026_11/task_m100_104_stage{1..5}.md` · `aiworks/todos/2026_11/todo_20261109.md`.

---

## 8. 다음 단계 (승인 대기)

1. 최종 승인 → `local/devel` → `devel` merge 및 `origin/devel` push
2. Issue #104 종료(별도 승인)
