# Stage 4 완료보고서 — 정합성 검증 · 문서 · 최종 보고

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | #118 (github / NowOne/now-msa) |
| Milestone | m100 (V1.0.0) |
| 작업 브랜치 | `local/task118` |
| 작업 유형 / 위험도 | `NEW_FEATURE` / `MEDIUM` |

## 2. 현재 단계와 승인 상태

- Hyper-Waterfall 단계: `STAGE_IMPLEMENTING` → `STAGE_REVIEW_PENDING` → `FINAL_REPORT_DRAFTED` → `FINAL_APPROVED` 대기
- 승인 상태: 수행·구현계획서 v1 승인 완료. Stage 1~3 한 번 구현 지시(작업지시자). **최종 승인 대기**.
- 실행 모드: Interactive

## 3. 선택한 Skill

| Skill | 선택 이유 | 실행 여부 |
|---|---|---|
| `verification-planning` | 검증 경로 정의·실행 | 실행 |
| `graphify` | 소스 변경 후 지식 그래프 갱신 | 실행 완료(`graphify update .` → 47959 nodes / 116253 edges) |
| `java-coding-standards` | 서버 소스 무변경 | 미실행(대상 없음) |
| `code-review` | 별도 리뷰 단계는 미지정(작업지시자 확인 단계로 대체) | 미실행 |

저장소 `.agents/skills/hyper-waterfall` · `skill-router` 는 설치되어 있지 않아 일반 절차로 수행했다.

## 4. 최종 변경 파일 (허용 목록 대비)

| 파일 | 상태 | 비고 |
|---|---|---|
| `now-cm/now-cm-webui/src/main/resources/templates/admin/adminCmsContentTaxon.html` | 변경 | 트리+목록+모달 골격 |
| `.../base/pagejs/cms/admin.cms.contenttaxon.js` | 변경 | 페이지 로직 전체(D8) |
| `.../base/locales/cms_message_ko.js` | 변경 | `cmsContentTaxon` 문구 17개 |
| `.../base/locales/cms_message_en.js` | 변경 | `cmsContentTaxon` 문구 17개 |
| `.../dist/js/nowjs.locales.min.js` · `.map` | 변경 | **minifyJS 산출물 재생성** (아래 4.1 참조) |
| `aiworks/plans/2026_11/task_m100_118.md` | 변경(승인 기록) | — |
| `aiworks/working/2026_11/task_m100_118_stage{1..4}.md` · `aiworks/report/2026_11/task_m100_118_report.md` · `aiworks/todos/2026_11/todo_20261119.md` | 신규·갱신 | 문서 |

### 4.1 계획서 대비 이탈 사항 (작업지시자 확인 필요)

- 계획서 §4.2 는 `dist/**` 를 "번들은 커밋하지 않음" 으로 적었다. 그러나 **관리자 화면은 locale 을 `dist/js/nowjs.locales.min.js` 로만 로드한다**
  (`templates/fragments/adminlayout.html:88` — 개별 locale script 는 주석 처리됨).
  → locale 원본(`base/locales/cms_message_*.js`)만 반영하면 신규 문구가 서버에서 제공되지 않아 화면에 키 문자열이 노출된다.
- 저장소 선례도 동일하다: #109·#110 에서 `chore(cms-ui): ... dist 번들 재생성 (minifyJS)` 커밋이 존재한다.
- **조치**: `minifyJS` 로 dist 번체를 재생성하고 **별도 chore 커밋**으로 분리했다. 작업지시자 승인 없이 통합·push 하지 않는다.

## 5. 검증 결과(최종 상태)

| 항목 | 명령 | 결과 |
|---|---|---|
| 문법 | `node --check admin.cms.contenttaxon.js` | 통과(오류 0) |
| i18n | ko/en `cmsContentTaxon` 키 비교 | 17 vs 17 · 불일치 0 |
| 번들 | `./gradlew :now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL (8s) |
| 정합성 | `scripts/verify-cms-webui.sh` | **PASS 14 / FAIL 0** (기준선 회귀 없음) |
| 회귀 | `./gradlew :now-cms:now-cms-service-default:test` | BUILD SUCCESSFUL (16s, 서버 무변경) |
| 그래프 | `graphify update .` | 완료 (47959 nodes · 116253 edges · 3738 communities) |
| 화면 | 관리자 서버 기동 후 수동 확인 | **작업지시자 확인 대기** |

금지 항목 준수: `:now-cm:now-cm-gen:test` 전체 실행 없음 · 루트 `build`/`test` 없음 · GenTest 재실행 없음 · 운영 DDL 없음 · Issue·push·merge 없음.

## 6. 위험·미해결

| ID | 내용 | 상태 |
|---|---|---|
| R1 | 대량 `oid IN` 요청·카운트 비용 | 잔여(별도 이슈 분리) |
| R3 | `admin.cms.content.js` 와 목록 로직 중복 | D8 의도된 선택 |
| R4 | taxon 트리 조회 경로·정렬 | 기존 `adminCmsTaxon` 트리와 동일 경로. 화면 확인 시 검증 |
| R5 | `revOid` = `draftRevOid` | 확정 동작 |
| R8 | 활성 중복 connect 는 서버가 거절 | 확정 동작 |
| R10 | dist 번들 포함 여부 | §4.1 — 승인 대기 |
| R11 | 화면 동작(필터·리뷰·미리보기·이력·매핑)은 브라우저 확인 필요 | 작업지시자 확인 대기 |

## 7. 요청 승인 항목

1. **최종 승인** — Stage 1~4 결과 및 문서
2. **dist 번들 재생분 포함 여부** 결정(포함 권장: 미포함 시 신규 문구가 화면에 키 문자열로 노출)
3. 통합(merge `local/devel` → `devel`)·push·Issue 종료는 **본 승인 뒤 별도 승인**
