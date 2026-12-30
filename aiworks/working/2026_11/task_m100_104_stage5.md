# Stage 5 완료보고서 — [#104] [CMS] 콘텐츠 미디어 참조 구현

- Issue: https://github.com/NowOne/now-msa/issues/104 · Milestone `m100`
- 브랜치: `local/task104` · Stage 5 / 5 (최종)
- 실행 모드: Interactive (Stage별 승인)

---

## 1. Stage 5 목표

전체 회귀 검증을 수행하고, 구현 결과를 도메인 문서(GLOSSARY)에 현행화하며 최종 결과보고서를 작성한다.

---

## 2. 변경 내용

| # | 작업 | 파일 |
|---|---|---|
| 5.1 | GLOSSARY §5.9.9 신설 — 구현 기준(규칙 위치·조회 정렬·비활성화·불변성·포트 조립·공개 계약) | `now-cms/GLOSSARY.md` |
| 5.2 | GLOSSARY §9.1 에 `CmsContentMediaRefInterService` 공개 능력 추가 | `now-cms/GLOSSARY.md` |
| 5.3 | GLOSSARY §9.2 에 미디어 참조 GraphQL 조작 4종 추가 | `now-cms/GLOSSARY.md` |
| 5.4 | GLOSSARY §14 에 계약 공백 4건 추가(22~25번) | `now-cms/GLOSSARY.md` |
| 5.5 | GLOSSARY §15 Q16~Q20 결과 반영 | `now-cms/GLOSSARY.md` |
| 5.6 | Graphify 그래프 갱신 | `graphify update .` (46084 노드 / 111758 엣지) |

---

## 3. 최종 회귀 검증

| 모듈 | 테스트 수 | 실패 | 오류 |
|---|---|---|---|
| `now-cms-cmm` | 28 | 0 | 0 |
| `now-cms-persistence-jpa` | 33 | 0 | 0 |
| `now-cms-service-default` | 191 | 0 | 0 |
| `now-cms-graphql-service-default` | 3 | 0 | 0 |
| `now-cms-graphql-service-default-controller` | 69 | 0 | 0 |
| `now-cms-inter-default` | 16 | 0 | 0 |
| `now-cms-webmvc-server` | 6 | 0 | 0 |
| **합계** | **346** | **0** | **0** |

- 기존 기준선 305건 → **346건** (신규 41건: 서비스 13 · 어댑터 5 · 포트 조립 1 · inter-default 16 · 컨트롤러 6).
- 관리자 서버 `CmsGraphqlSchemaTest` 4건 중 1건 실패는 **baseline 동일**(`issue` operation 부재, #106 범위 밖). 신규 실패 아님.
- `spotlessApply` 통과, 관련 모듈 `compileJava` 통과.

**미실행(금지 항목)**: `:now-cm:now-cm-gen:test` 전체 실행, 루트 `build`/`test`, `now-cm-webui` `dist/` 번들 재생성(관리자 서버 테스트 부작용은 `git checkout` 으로 복원), 운영 DDL, Issue 조작.

**미실행(범위 밖)**: 실제 GraphQL 요청 실행 E2E·관리자 화면 브라우저 E2E(#107·#108), 다중 스키마 운영 검증(#108).

---

## 4. Issue 수락 조건 대비

| # | 수락 조건 | 판정 | 근거 |
|---|---|---|---|
| 1 | 미디어 참조가 특정 콘텐츠 리비전에 귀속된다 | **충족** | `CmsContentGuard.assertRevisionBelongsTo` 로 콘텐츠·리비전·회사 3중 검증, `cnt_oid`/`rev_oid` 수정 불가. 서비스 테스트 4건 |
| 2 | 정렬 순서와 필드 위치가 보존된다 | **충족** | `sort_order`→`insert_time`→`oid` 결정 정렬, `field_key` 로 필드 위치 구분. `SearchParam` 다중 정렬 |
| 3 | 존재하지 않는/다른 tenant 미디어 참조가 거부된다 | **부분 충족** | CMS 단독 서버는 flm 스택 조립으로 검증 강제. **관리자 서버 조합에는 어댑터가 없어 미적용**(§14-22번) |
| 4 | GraphQL/InterService 조회 계약이 구현된다 | **충족** | `CmsContentMediaRefInterService` 읽기 3종 + GraphQL 조작 4종, SDL 등록·컨트롤러 매핑 검증 |

---

## 5. 잔여 위험 (최종)

1. 관리자 서버 조합에 미디어 검증 어댑터 없음(#108 조립 검증 대상).
2. `now-cms-webmvc-server` 컨텍스트 부팅 실패 — `CryptoService` 빈 부재(`now-cm` 공통 모듈 문제, §14-23번).
3. DB UNIQUE 부재로 동시 요청 중복 가능(§14-25번, D1).
4. GraphQL 실행 E2E·브라우저 E2E 미수행(§14-24번).
5. `now-cm-webui` `dist/` 번들 미반영.
6. 비활성 참조 행이 여러 개일 때 재활성화되지 않은 행이 잔존할 수 있다(무해하지만 정리 정책 없음).

---

## 6. 최종 산출물

| 종류 | 경로 |
|---|---|
| 수행계획서 | `aiworks/plans/2026_11/task_m100_104.md` v1 |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_104_impl.md` v1 |
| 단계 보고 | `aiworks/working/2026_11/task_m100_104_stage1.md` ~ `stage5.md` |
| 최종 보고서 | `aiworks/report/2026_11/task_m100_104_report.md` |
| 도메인 문서 | `now-cms/GLOSSARY.md` §5.9.9 · §9.1 · §9.2 · §14 · §15 |

## 7. 다음 단계

최종 승인 후 `local/devel` → `devel` merge·push, Issue #104 종료는 **별도 승인** 대상이다.
