---
mode: INTERACTIVE
---

# [HR] 로그인 사용자의 비밀번호를 관리자가 변경 — 구현계획서 v2 (변경분)

> 원본: `aiworks/plans/2026_11/task_m100_122_impl.md` v1 (2026-11-23 승인) · 상위 변경: `aiworks/plans/2026_11/task_m100_122_v2.md`
> 본 v2 는 v1 의 Stage 1~3 결과를 대체하지 않고 **추가 Stage 4** 만 정의한다.

## 1. 추가 Stage

### Stage 4 — "비번 초기화" 버튼 변경 (confirm + 무입력) — 작업지시자 변경 지시 (2026-11-23)

**대상 파일 (허용 목록 #5~#6)**

| 파일 | 변경 내용 |
|---|---|
| `.../base/info/login/login.userinfo.ui.info.js` | `{ class: 'row-pass-btn', ... msgKey: 'common.title.initpw' }` → `{ class: 'row-initpw-btn', ... }` |
| `.../base/pagejs/login/admin.login.userinfo.js` | (1) 클릭 바인딩 셀렉터 `.row-pass-btn` → `.row-initpw-btn`  (2) `initPassword()` 를 confirm 기반 + `newPassword` 미전달로 변경 |

**`initPassword()` 변경 설계**

```js
/**
 * 비밀번호 초기화 - 임시 비밀번호 자동 발급(비밀번호 입력 없음)
 */
loginUserInfoGrid.initPassword = function(altId) {

    var confirmTitle = innerJS.msg('common.title.initpw');

    innerJS.web.confirm(confirmTitle, function(confirmed) {

        if(!confirmed) {
            return;
        }

        var variables = this.newInputWithId(altId);   // {oid: ...} 만 포함

        // 비밀번호 입력 없음 → 서버가 임시 비밀번호를 자동 발급한다.
        var info = {};

        var gqlQuery = this.getGqlQuery('initPassword');

        gqlQuery.variables = variables;

        this.callGql(gqlQuery, info);

    }.bind(this));
}
```

- `newInputWithId(altId)` 는 키 컬럼만 담기므로 `variables` 에 `newPassword` 가 없다 → GraphQL `$newPassword: String` 은 **null** 로 전송되고
  서버 `DefaultLoginUserInfoGqlService.initPassword` 는 `StringCheck.isEmpty(newPassword)` 분기로 `passwordService.newPassword(20)` 임시 비밀번호를 발급한다.
- `innerJS.web.confirm(msg, callback)` 의 콜백은 확인 시 `true`, 취소 버튼 시 `false` 를 전달한다(`cm.ui.common.js:81-98`).
  닫기(X) 버튼은 어느 콜백도 호출하지 않으므로 요청 0건.
- `common.title.changepw`(신규 비밀번호 변경) 경로와 `changePassword()` 는 **변경 없음**(D11).

**검증 (Stage 4 종료 시)**

| # | 검증 | 방법 | 판정 |
|---|---|---|---|
| V1 | JS 문법 | `node --check` (변경 JS 2종) | 오류 0 |
| V2 | 번들 | `./gradlew :now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL |
| V3 | 허용 범위 | `git diff --stat` | 허용 파일 2종 + docs only |
| V4 | E2E — 버튼 클래스 | 관리자 서버 기동 후 액션 메뉴 | `row-initpw-btn` 노출, `row-pass-btn` 미노출 |
| V5 | E2E — confirm | 버튼 클릭 | confirm 모달 표시, 비밀번호 input **없음**, 확인/취소 버튼 |
| V6 | E2E — 취소 | 취소 클릭 | GraphQL 요청 0건 |
| V7 | E2E — 확인 | 확인 클릭 | `POST /graphql` `initPasswordLoginUserInfo`, variables `{oid}` (**newPassword 없음**) |
| V8 | E2E — DB 반영 | GraphQL `passChangedTime` 조회 | 대상 사용자 `passChangedTime` 갱신 |
| V9 | E2E — 신규 비밀번호 변경 회귀 | `changePassword` 재실행 | 기존 Stage 3 동작 유지 |

**산출물**: `aiworks/working/2026_11/task_m100_122_stage4.md` · 최종 보고서 v2 갱신

## 2. 롤백

- Stage 4 커밋 `git revert` 로 개별 롤백 가능(커밋 1건).
