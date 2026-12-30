# Stage 3 완료보고서 — 관리자 서버 E2E (동적 UI·검증 최종 검증)

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#124](https://github.com/NowOne/now-msa/issues/124) (OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task124` |
| 통합 계획서 | `aiworks/plans/2026_11/task_m100_124.md` v1 §4 Stage 3 |
| Stage | 3 / 3 |
| 검증 환경 | `now-admin-mvc-server` · `http://localhost:8021` · 프로필 `test`(H2 `nowone_db`) · 로그인 `test`/`12345` · 브라우저 실기동 |
| 작성일 | 2026-11-26 |

## 1. E2E 결과

| # | 항목 | 결과 | 근거 |
|---|---|---|---|
| E1 | `useYn` → select | **PASS** | `configInfo` = `{"inputUi":"useYn","valid":{...}}` → 수정 폼의 `configValue` 가 `SELECT`(옵션 `true`/`false`, 현재값 `true` 선택) — **변경 직후**·**저장 후 재오픈** 모두 동일 |
| E2 | `textarea` → textarea | **PASS** | `{"inputUi":"textarea","valid":{"required":true,"maxlength":50}}` → `TEXTAREA`, `maxlength=50` 반영(valid 값) |
| E3 | `digit` / `number` → input + 검증 | **PASS** | `digit` → `INPUT` + `digits` 규칙 → "Please enter only digits." / `number` → `INPUT` + `number` 규칙 → "Please enter a valid number." (영문 로케일 메시지) |
| E4 | `valid.required` 반영 | **PASS** | 값 공백 + 저장 시도 → `is-invalid=true` + "This field is required."(= `validate.message.required` 의 영문 문구) |
| E5 | 미지원/파싱 실패 fallback | **PASS** | `configInfo` = `{oops` → `configValue` 는 기존 `TEXTAREA` 유지 + toast "configInfo JSON is invalid. Fallback to the default input." 표시 확인 |
| E6 | 저장 반영 | **PASS** | 저장 후 GraphQL `shareConfig.list` 에 `configInfo` JSON 저장 확인, 목록 7건 정상 |
| E7 | 회귀(#123 트리\|목록) | **PASS** | CONFIG 트리 7노드 · 노드 선택 시 7건 · 등록 폼 `groupOid` 자동 입력 · 수정/삭제 정상 |
| E8 | 콘솔 오류 | **PASS** | 신규 오류 0건 |

## 2. E2E 중 발견한 결함 2건과 수정 (커밋 `6a332f632`)

| # | 결함 | 원인 | 수정 |
|---|---|---|---|
| B1 | **수정 폼 open 시 동적 컴포넌트가 적용되지 않음** (화면 재접속 후 TEXTAREA) | `CmTreeNaviGrid.init()` → `bindGridActionHandlers()` 가 `grid.onEditItem` 을 **재정의** → Stage 1 에서 init **전에** 설치한 오버라이드가 무력화됨 | 오버라이드 설치 위치를 `init()` **이후**로 이동, compound 가 설치한 핸들러를 래핑 |
| B2 | **등록 폼에 직전 수정 값이 잔존** | 동적 컴포넌트로 교체된 input 의 기본값(= 속성/기본 content) 이 남아 `form.reset()` 후에도 값이 복원됨 | `grid.onAddItem` 을 init 이후에 래핑하여 등록 폼 open 시 `configValue` 를 빈 값으로 초기화 |

> 두 결함 모두 E2E 로 검출 후 **같은 Stage 에서 수정·재검증**했다(재검증 환경: 서버 재기동 후 클린 런).

## 3. 검증 절차상 주의(보고)

- H2 인메모리 DB 는 **서버 재기동 시 시드로 초기화**된다. 따라서 E2E 중 저장한 `configInfo` JSON 은 재기동 후 사라진다(재검증 시 재저장하여 확인).
- 검증 중 `cache.use.cm.config` 행의 `configInfo` 에 JSON 을 저장했으나, H2 초기화로 원복된다(운영 DB 무영향).

## 4. 수락 조건 대비

| 수락 조건 | 결과 |
|---|---|
| `useYn` select / `textarea` / `digit`·`number` 컴포넌트 | 충족 (E1~E3) |
| `valid` 규칙 실제 검증 반영 | 충족 (E3, E4) |
| 미지원·JSON 오류 fallback | 충족 (E5) |
| 저장·목록 반영·콘솔 0건 | 충족 (E6, E8) |
| 회귀(#123 화면 동작 유지) | 충족 (E7) |

## 5. 최종 구현 요약 (`admin.share.config.js`)

```javascript
shareConfigTreeNaviGrid.init();          /* compound 의 onEditItem 재정의 이후에 오버라이드 */

/* 수정 폼 open → 저장된 configInfo 로 컴포넌트·검증 동적 적용 */
const shareConfigOriginOnEditItem = shareConfigGrid.onEditItem;
shareConfigGrid.onEditItem = function(item, type) {
    const result = shareConfigOriginOnEditItem.apply(this, arguments);
    this.applyConfigValueInput(item);
    return result;
};

/* 등록 폼 open → configValue 잔존 값 제거 */
const shareConfigOriginOnAddItem = shareConfigGrid.onAddItem;
shareConfigGrid.onAddItem = function() {
    const result = shareConfigOriginOnAddItem.apply(this, arguments);
    $('#' + this.getEditId('configValue')).val('');
    return result;
};

/* configInfo 변경 → 즉시 재적용 */
$('#' + shareConfigGrid.getEditId('configInfo')).on('change', function() {
    shareConfigGrid.applyConfigValueInput(null);
});
```

## 6. 승인 요청

- Stage 3(E2E 8항목 PASS, 결함 2건 수정 포함) 승인 → 최종 결과보고서 작성 → 최종 승인 → Issue #124 종료
