# Stage 1 완료보고서 — configInfo 기반 configValue 동적 UI·검증 구현

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#124](https://github.com/NowOne/now-msa/issues/124) (OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task124` (기준 `ddb87c2ac`) |
| 통합 계획서 | `aiworks/plans/2026_11/task_m100_124.md` v1 §4 Stage 1 |
| Stage | 1 / 3 |
| 작성일 | 2026-11-26 |

## 1. Stage 1 목표

`ShareConfig.configInfo` 의 JSON(`inputUi`/`valid`)을 근거로 **수정 폼의 `configValue` 입력 컴포넌트와 검증 규칙을 동적으로 교체**한다.
공용 UI 클래스(`base/ui/cm/**`)는 수정하지 않고 페이지 JS(`admin.share.config.js`)에서만 구현한다.

## 2. 변경 파일 (허용 목록 #1~#2)

| # | 파일 | 변경 내용 |
|---|---|---|
| 1 | `base/pagejs/share/admin.share.config.js` | ① `getConfigInfoObj(configInfo)` — JSON 파싱(빈 값/파싱 실패 구분)<br>② `applyConfigValueInput(item)` — `inputUi` 별 컴포넌트 생성(`formControl`) → `.input-col` wrapper 교체 → `rules('remove')` 후 `rules('add', valid)`<br>③ `onEditItem` 오버라이드 — 수정 폼 open 직후 동적 적용<br>④ `configInfo` 입력 `change` 이벤트 — 즉시 재적용(등록 폼 포함) |
| 2 | `base/locales/share_message_ko.js` · `share_message_en.js` | `domain.shareConfig.configInfoInvalid` 추가 (JSON 파싱 실패 toast 문구) |

## 3. 구현 요점

```javascript
/* inputUi 별 컴포넌트 */
text | digit | number → 'input-text-tpl'
textarea             → 'input-textarea-tpl'
useYn                → 'input-select-tpl' + type:'select' + options(true/false, condition.useYn.*)

/* 교체 */
const html = this.cmHtmlUiTpl.formControl(tplInfo);      /* label·id·name 유지 */
currentInput.closest('.input-col').replaceWith(html);     /* paste 의 closest('.config-value') 에 대응 */

/* 검증 */
newInput.rules('remove');                                 /* 기존 ShareConfigValidate 규칙 제거 */
valid ? newInput.rules('add', valid) : newInput.rules('add', {required: true});
```

### 3.1 설계 검증(사전 확인, 구현에 반영)

| 확인 항목 | 결과 |
|---|---|
| jquery-validation 버전 | webjar `jquery-validation 1.21.0` (관리자 레이아웃에서 로드) — `rules('add'/'remove')` API 동일 ✓ |
| **규칙 저장 위치** | `rules('add')` 는 `validator.settings.rules[element.name]` 에 **이름 기준**으로 저장되고 검증 시점(elements 재수집)에 조회됨 → **DOM 요소를 교체해도 규칙이 유지됨** ✓ |
| `formControl` 렌더 결과 | 컨트롤 템플릿이 `<div class="{{contClass}} input-col">` 로 감싸고 `id`/`name` 을 `tplInfo` 에서 받음 → 교체 후에도 같은 id/name ✓ |
| i18n 키 | i18next 의 keySeparator 가 `.` 이므로 **점(.)이 포함된 키는 해석 불가** → `configInfoInvalid` 로 명명(구현 중 조정, `configInfo.invalid` → `configInfoInvalid`) |
| 서버·DB·스키마 | `configInfo` 는 이미 GraphQL·DTO·엔티티·DBML에 존재 → **변경 0건** ✓ |

## 4. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (변경 JS 3종) | **PASS** | 오류 0 (3/3 OK) |
| V2 | `./gradlew :now-cm:now-cm-webui:minifyJS` | **PASS** | BUILD SUCCESSFUL in 2s · locales 28개 파일 압축 완료 |
| V3 | 번들 반영 확인 | **PASS** | `nowjs.locales.min.js` 에 `configInfoInvalid` 2건 |
| V4 | ko/en 로케일 키 1:1 비교 | **PASS** | ko 147 / en 147 — 신규 불일치 0건(기존 `itemStatus`/`useYn` 5쌍은 기준선 동일) |
| V5 | 신규 키 값 확인 | **PASS** | ko "configInfo 의 JSON 형식이 올바르지 않아 기본 입력으로 처리합니다." / en "configInfo JSON is invalid. Fallback to the default input." |
| V6 | `configInfo.invalid` 잔존 grep | **PASS** | 0건 (점 포함 키 제거 완료) |
| V7 | E2E | **NOT_RUN** | Stage 3 예정 (Stage 2 는 번들 재생성·정적 검증) |

## 5. 수락 조건 대비

| 수락 조건 | 상태 | 근거 |
|---|---|---|
| `useYn` → true/false select | 구현 완료 / E2E는 Stage 3 | §3 코드 |
| `textarea`/`digit`/`number` 컴포넌트·검증 | 구현 완료 / E2E는 Stage 3 | §3 코드 (`digit`→`digits`, `number`→`number` 규칙은 `valid` JSON 으로 주입) |
| `valid` 규칙 실제 반영 | 구현 완료 / E2E는 Stage 3 | `rules('add', valid)` |
| 미지원/파싱 실패 fallback | 구현 완료 / E2E는 Stage 3 | 기존 textarea 유지 + toast |
| 저장·목록 반영·콘솔 0건 | Stage 3 | - |

## 6. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| `valid` 에 미지원 jquery-validation 규칙명이 있으면 검증 시 예외 | 수용 | 관리자 입력 JSON 의 책임. `required`/`minlength`/`maxlength`/`digits`/`number`/`min`/`max` 사용 권장 |
| `configInfo` 변경 즉시 반영(change 이벤트) | 적용 | 입력 중(키 입력)에는反映되지 않고 blur(change) 시 반영. 저장 클릭 시에도 change 가 먼저 발생함 |
| `configValue` 화면 표시 | textarea 유지 | `configValue` 항목의 `view` 는 기존 `createTextView` 유지 — 목록/상세 표시 변경 없음 |

## 7. 작업지시자 승인 요청

- Stage 1(2개 파일 + 검증 PASS) 승인 → Stage 2(번들 재생성·정적 검증) 착수
