# 최종 결과보고서 — [SHARE] ShareConfig configInfo 기반 configValue 동적 UI·검증 구현 (Issue #124)

| 항목 | 값 |
|---|---|
| Provider / Project / Issue | github / NowOne/now-msa / [#124](https://github.com/NowOne/now-msa/issues/124) (OPEN) |
| 마일스톤 / 브랜치 | m100 (V1.0.0) / `local/task124` (기준 `ddb87c2ac`) |
| 모드 / 위험도 / 유형 | Interactive / MEDIUM / NEW_FEATURE — Standard Task (통합 계획 1부, 3단계) |
| 통합 계획서 | `aiworks/plans/2026_11/task_m100_124.md` v1 (D1~D6 기본안 승인) |
| 작성일 | 2026-11-26 |

---

## 1. 목표 및 결과

작업지시자 지시(2026-11-26): *"`ShareConfig` 의 `configInfo` 에 들어있는 json 형식을 이용해서 `configValue` 의 UI 컴포넌트와 validate 를 동적으로 바꾸는 기능 구현 (admin.share.config.js 에서 구현)"*

`configInfo` JSON 의 `inputUi`/`valid` 를 근거로 **수정 폼의 `configValue` 입력 컴포넌트와 검증 규칙을 동적으로 교체**하도록 구현했다.
공용 UI 클래스(`base/ui/cm/**`)·서버·DB·스키마는 **변경 0건**이다.

```json
{ "inputUi":"useYn", "valid":{ "required":true, "minlength":1, "maxlength":999 } }
```

| 수락 조건 | 결과 | 근거 |
|---|---|---|
| `useYn` → true/false select | **충족** | E1 — 변경 직후·저장 후 재오픈 모두 select |
| `textarea` → textarea, `digit`/`number` → input + 검증 | **충족** | E2, E3 |
| `valid` 규칙 실제 검증 반영 | **충족** | E3(`digits`/`number`)·E4(`required`) |
| 미지원/JSON 파싱 실패 → 기본 동작 + 안내 | **충족** | E5 — textarea 유지 + toast |
| 저장·목록 반영·콘솔 0건 | **충족** | E6, E8 |
| 회귀(#123 트리\|목록 화면) | **충족** | E7 |

## 2. 변경 파일 총괄 (커밋별)

| 커밋 | Stage | 파일 |
|---|---|---|
| `8b3847ed1` | 계획 | `aiworks/plans/2026_11/task_m100_124.md` · `aiworks/todos/2026_11/todo_20261126.md` |
| `736328620` | 1 | `base/pagejs/share/admin.share.config.js` · `base/locales/share_message_ko.js` · `share_message_en.js` · `dist/js/nowjs.locales.min.js(.map)` |
| `aade1487b` | 2 | (소스 변경 0건) 번들 멱등·정적 검증 보고서 |
| `6a332f632` | 3 | `base/pagejs/share/admin.share.config.js` — 결함 B1(init 순서)·B2(등록폼 잔존값) 수정 + E2E |

단계 보고서: `aiworks/working/2026_11/task_m100_124_stage1~3.md`

## 3. 최종 구현 요약

| 구분 | 내용 |
|---|---|
| `getConfigInfoObj(configInfo)` | JSON 파싱. 빈 값 → `{obj:null, invalid:false}`, 파싱 실패 → `{obj:null, invalid:true}` |
| `applyConfigValueInput(item)` | `inputUi` 별 `tplInfo` 구성 → `cmHtmlUiTpl.formControl()` → `.input-col` wrapper 교체 → `rules('remove')` → `rules('add', valid)` |
| `inputUi` 매핑 | `text`/`digit`/`number` → `input-text-tpl`, `textarea` → `input-textarea-tpl`, `useYn` → `input-select-tpl`(type `select`, 옵션 true/false·`condition.useYn.*`) |
| `onEditItem` 래핑 | 수정 폼 open 시 **저장된** `configInfo` 로 적용(재접속 후에도 동작) |
| `onAddItem` 래핑 | 등록 폼 open 시 `configValue` 잔존 값 제거 |
| `configInfo` change 이벤트 | 입력 변경 시 즉시 재적용(등록 폼 포함) |
| 신규 i18n | `domain.shareConfig.configInfoInvalid` (ko/en) — JSON 파싱 실패 toast |

## 4. 검증 결과 요약

| 분류 | 항목 | 결과 |
|---|---|---|
| 정적 | `node --check` (변경 JS 3종 + 번들 2종) | PASS (0 오류) |
| 정적 | ko/en 로케일 키 1:1 | PASS (147/147, 신규 불일치 0건) |
| 빌드 | `:now-cm:now-cm-webui:minifyJS` (멱등) | PASS — 4개 태스크 UP-TO-DATE, 재생성 후 `git status` clean |
| E2E | useYn/textarea/digit/number 컴포넌트 | PASS |
| E2E | valid 규칙(required/digits/number) | PASS |
| E2E | invalid JSON fallback + toast | PASS |
| E2E | 저장 반영·회귀·콘솔 | PASS (오류 0건) |

## 5. E2E 중 발견·수정한 결함

| # | 결함 | 수정 |
|---|---|---|
| B1 | `CmTreeNaviGrid.init()` 이 `grid.onEditItem` 을 재정의하여 오버라이드 무력화 → 수정 폼 open 시 동적 적용 실패 | 오버라이드 설치 위치를 init 이후로 이동 |
| B2 | 동적 교체된 input 의 기본값 잔존 → 등록 폼에 직전 수정 값 표시 | `onAddItem` 래핑으로 등록 폼 open 시 초기화 |

## 6. 잔여 사항 (보고)

| 항목 | 내용 | 처리 |
|---|---|---|
| `configInfo` 반영 시점 | 입력 중이 아닌 blur(change) 시점 | 저장 클릭 시에도 change 가 먼저 발생하여 반영됨 |
| `valid` 의 미지원 규칙명 | jquery-validation 미지원 규칙명 사용 시 검증 시 예외 | `required`/`minlength`/`maxlength`/`digits`/`number`/`min`/`max` 사용 권장(관리자 입력 JSON 책임) |
| `configValue` 화면 표시 | 목록/상세 표시(`view`)는 기존 `createTextView` 유지 | 동적 컴포넌트는 **입력 폼** 한정 |
| 서버·DB·스키마 | 변경 0건 | `configInfo` 는 이미 존재 |

## 7. 롤백

- Stage 커밋 1개 = 롤백 단위(revert). DB 변경 0건.
- 롤백 커밋 순서: `6a332f632` ← `aade1487b` ← `736328620` ← `8b3847ed1`

## 8. 다음 단계

1. **최종 승인** (본 보고서) → 2. Issue #124 본문 갱신·종료 → 3. 통합(병합·push)은 작업지시자 별도 승인 시에만
