# #103 Stage 4 완료보고서 — 문서 현행화 + 최종 회귀 + 최종 결과보고서

- Issue: [#103](https://github.com/NowOne/now-msa/issues/103) / 마일스톤 `V1.0.0` (= `m100`)
- 브랜치: `local/task103` (기준 `8ddbe9e26` = `local/devel`)
- 수행계획서: [task_m100_103.md](../../plans/2026_11/task_m100_103.md) v1 (승인 완료 2026-11-09)
- 구현계획서: [task_m100_103_impl.md](../../plans/2026_11/task_m100_103_impl.md) v1 (승인 완료 2026-11-09)
- 단계: Stage 4 / 4 (최종)
- 상태: **구현·검증 완료 · 최종 승인 대기**

## 1. 이번 단계의 결과

**현행 불일치 3건(U1·U2·U3)을 해소**하고 전체 회귀를 통과했다.

| # | 해소 내용 |
| --- | --- |
| U1 | GLOSSARY §5.8.1 의 "`now_cms_taxon` 에는 경로·깊이·정렬 컬럼이 없다·조회 시 계산" 서술을 **저장형 기준**으로 전면 현행화 |
| U2 | `CmsConst.Taxon` 클래스 주석을 저장형 기준으로 정정 (코드 변경은 Stage 1 에서 완료, Stage 4 에서 문서 정합 확인) |
| U3 | `node_depth` DBML `INT` · `full_path` DBML `VARCHAR(500)` 정합 (작업지시자 변경분 승계, Stage 1) |

## 2. 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/GLOSSARY.md` §5.8.1 | 「게시판 트리와 다른 구조적 제약」 → 「게시판 트리와 같은 저장형 구조」. 비교표 개편 — 경로/깊이·정렬·자손 조회·순환 판정·형제 정렬·경로 의미·slug 유일성 항목이 게시판과 동일함을 명시. DBML v1.5 정의와 정합. 최대 깊이 16·경로 500 |
| `now-cms/GLOSSARY.md` §5.8.2 | 경로·깊이 계산을 **OID 구조 경로**로 정정 (슬러그 경로 아님). `CmsTaxonTreePath` 검증 책임 명시. 최대 길이 산정 근거(480자) 기록 |
| `now-cms/GLOSSARY.md` §5.8.3 | 순환 방지를 경로 prefix 비교 O(1) 로 정정. `TreeUtil` 조립 재작성 서술 제거. 자손 깊이 사전 검증·row lock 명시 |
| `now-cms/GLOSSARY.md` §5.8.4 | slug 유일성 판정 기준을 `taxon_type` + `taxon_slug` 로 명시. null 스킵·자기 수정 허용·단일 tenant 후속 절 명시 |
| `now-cms/GLOSSARY.md` §5.8.5 | 변경 없음 (타입 화이트리스트 없음 — 현행 유지) |
| `now-cms/GLOSSARY.md` §5.8.6 | 매핑 규칙 상세화 — 검증 순서·대상 분류 검증(부재/비활성)·결정적 정렬 기준 명시 |
| `now-cms/GLOSSARY.md` §5.8.7 | 변경 없음 (재작성 비발생 — 현행 유지) |
| `now-cms/GLOSSARY.md` §5.8.8 | 트리 조회를 저장형 prefix + DFS 전위 순회로 정정 |
| `now-cms/GLOSSARY.md` §5.8.9 | **신규** — 공개 operation 목록(분류 7종·매핑 7종) + 단일 tenant 처리 명시 |
| `now-cms/GLOSSARY.md` §5.7.8 | 게시판 `node_depth` DBML `INT` 정정 기록 1줄 추가 |
| `now-cms/GLOSSARY.md` §13 | #103 검증 범위 8항목 추가 + 최소 검증 표의 Taxon 행 현행화 |
| `now-cms/GLOSSARY.md` §14 | 공백 19~21 추가 — GraphQL E2E 미실행, slug·매핑 DB UNIQUE 부재, `dist/` 번들 미반영. 8번 항목에 #103 부분 결정 기록 |
| `now-cms/GLOSSARY.md` §15 | Q15(경로·깊이 컬럼 추가 여부)를 **해결됨(§5.8.1·§5.8.2)** 으로 처리 |
| `aiworks/report/2026_11/task_m100_103_report.md` | **신규** — 최종 결과보고서 |
| `aiworks/working/2026_11/task_m100_103_stage4.md` | **신규** — 본 문서 |
| `aiworks/todos/2026_11/todo_20261109.md` | #103 행 최종 상태로 갱신 |

## 3. 최종 회귀 검증

| 명령 | 결과 |
| --- | --- |
| `:now-cms:now-cms-cmm:test` | **28건 / 실패 0** (기존 21 + 신규 7) |
| `:now-cms:now-cms-persistence-jpa:test` | **33건 / 실패 0** (기존 31 + 신규 2) |
| `:now-cms:now-cms-service-default:test` | **172건 / 실패 0** (기존 148 + 신규 24) |
| `:now-cms:now-cms-graphql-service-default:test` | **3건 / 실패 0** |
| `:now-cms:now-cms-graphql-service-default-controller:test` | **63건 / 실패 0** (기존 58 + 신규 5) |
| **now-cms 합계** | **299건 / 실패 0** (기준선 261 + 신규 38) |
| `spotlessCheck` (cmm·persistence·persistence-jpa·service·service-default·graphql 3모듈) | **통과** |
| `graphify update .` | **실행 완료** — 45841 노드 / 110885 엣지 / 3714 커뮤니티. `graphify-out/` 은 gitignore 대상이라 커밋 대상 아님 |
| `git status --short` | `now-cm-webui` 변경은 **소스 JS 2개뿐**. `dist/js` 8개는 복원 완료 |

**회귀 기준선**: 작업 착수 시점 now-cms 261건 → 최종 299건 (신규 38건). **신규 실패 0건.**

## 4. 미실행 · 잔여 위험

미실행 항목과 잔여 위험은 [최종 결과보고서 §6](../../report/2026_11/task_m100_103_report.md) 에 정리했다. 요약:

1. slug 동시 중복 — DB UNIQUE 부재
2. 매핑 동시 중복 — DB UNIQUE 부재
3. `comp_oid` 스코핑 미사용 (단일 tenant 처리)
4. `full_path` 500자 한계 (현재 최대 480자)
5. GraphQL 실행 E2E · 브라우저 E2E 미실행
6. `now-cm-webui` `dist/` 번들 미반영
7. `CmsTaxonTreePath` 세그먼트 단위 규칙 제거

## 5. Stage 4 → 최종 게이트

- [x] Stage 4 승인 범위의 파일만 변경했다
- [x] now-cms 전체 회귀 299건 통과 · 실패 0
- [x] `spotlessCheck` 통과
- [x] `graphify update .` 실행
- [x] 금지 명령 미실행 (`:now-cm:now-cm-gen:test` 전체 실행 없음, 루트 `build`/`test` 없음, `dist/` 재생성 없음)
- [x] 최종 결과보고서 작성
- [ ] **작업지시자의 최종 승인** ← 현재 대기 중

통합(merge·push)과 Issue 종료는 최종 승인 이후 **별도 승인 항목**으로 요청한다.

## 6. 이번 단계 커밋

- (커밋은 최종 승인 후 수행한다)
