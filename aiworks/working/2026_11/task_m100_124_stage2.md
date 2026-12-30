# Stage 2 완료보고서 — 번들 재생성(멱등) + 정적 검증

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#124](https://github.com/NowOne/now-msa/issues/124) (OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task124` |
| 통합 계획서 | `aiworks/plans/2026_11/task_m100_124.md` v1 §4 Stage 2 |
| Stage | 2 / 3 |
| 작성일 | 2026-11-26 |

## 1. Stage 2 목표

로케일 변경분이 **번들(`dist/js`)에 실제 반영**되었는지, 번들이 **소스와 멱등(reproducible)** 한지, 변경 JS 의 **정적 오류가 없는지** 확인한다.

## 2. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `./gradlew :now-cm:now-cm-webui:minifyJS` 재실행 | **PASS** | `minifyJsBase`·`minifyJsInfos`·`minifyJsLocales`·`minifyJsUI` **전부 UP-TO-DATE** · BUILD SUCCESSFUL in 867ms |
| V2 | 재생성 후 `git status` | **PASS** | **clean** (0 변경) — 커밋된 번들이 소스와 일치, 재생성 시 동일 산출물(멱등) |
| V3 | `node --check` (변경 JS 3종 + min 번들 2종) | **PASS** | 오류 0 (5/5 OK) |
| V4 | 번들 반영 확인 | **PASS** | `dist/js/nowjs.locales.min.js` 에 `configInfoInvalid` 2건 (ko/en) |
| V5 | ko/en 로케일 키 1:1 비교 | **PASS** | ko 147 / en 147 — 신규 불일치 0건(기존 `itemStatus`/`useYn` 5쌍은 기준선 동일) |
| V6 | 페이지 JS 제공 경로 확인 | **PASS** | `cfg.template.mappings.xml` → `/webjars/nowjs/${version}/base/pagejs/share/admin.share.config.js` — **페이지 JS 는 `base` 에서 직접 제공**되므로 번들 재생성 대상이 아님(로케일만 번들 대상) |
| V7 | E2E | **NOT_RUN** | Stage 3 예정 |

## 3. 변경 파일

소스 변경 **0건** (Stage 1 커밋 `736328620` 의 번들이 그대로 유효).
본 Stage 산출물: `aiworks/working/2026_11/task_m100_124_stage2.md` (보고서) 만 추가.

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 근거 |
|---|---|---|
| 번들 반영·멱등 | **충족** | V1~V4 |
| 정적 오류 0건 | **충족** | V3, V5 |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 번들 반영 시점 | 확인 완료 | 로케일 번들만 변경 대상. 페이지 JS 는 즉시 반영(직접 제공) |
| E2E | Stage 3 | 컴포넌트 4종·검증 반영·fallback·회귀·콘솔 확인 필요 |

## 6. 작업지시자 승인 요청

- Stage 2(소스 변경 0건, 번들 멱등·정적 검증 PASS) 승인 → Stage 3(관리자 서버 8021 E2E) 착수
