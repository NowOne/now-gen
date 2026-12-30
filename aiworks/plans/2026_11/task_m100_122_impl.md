---
mode: INTERACTIVE
---

# [HR] 로그인 사용자의 비밀번호를 관리자가 변경 — 구현계획서

> 상위 문서: `aiworks/plans/2026_11/task_m100_122.md` v1 (2026-11-23, 작업지시자 승인)
> 본 구현계획서는 상위 수행계획서의 D1~D6 결정과 §5 허용 파일 목록을 따른다. 범위 밖 변경이 필요하면 `CHANGE_PENDING` 로 전환하고 재승인을 요청한다.

## 1. 작업 식별

- Issue / 마일스톤 / 브랜치: github / NowOne/now-msa / **#122** / m100 (V1.0.0) / `local/task122`
- 수행계획: `aiworks/plans/2026_11/task_m100_122.md` v1 — **승인 완료 (2026-11-23)**
- 구현 단계 수: **3단계** (Full Task 기준 3~6 범위)
- 위험도: `HIGH` / 실행 모드: `INTERACTIVE` / Stage별 승인 게이트
- 변경 성격: **UI 전용.** 서버(`now-login`)·GraphQL 스키마·DBML 변경 없음. 기존 `initPassword` mutation 재사용.

---

## 2. 단계별 설계

### Stage 1 — 공통 UI: 2-input 비밀번호 다이얼로그 + 로케일

**목적**: 새 비밀번호/확인 2개 입력 + 취소/확인 버튼을 갖춘 공통 모달과 헬퍼를 추가한다.

**대상 파일 (허용 목록 #1~#4)**

| 파일 | 변경 내용 |
|---|---|
| `now-cm/now-cm-webui/src/main/resources/templates/ui/cmTpl.html` | `#common-ui-changepw` 모달 추가 |
| `.../webjars/nowjs/2.0.0/base/ui/cm/cm.ui.common.js` | `innerJS.web.promptPass(msg, callback)` · `innerJS.web.closePromptPass()` 추가 |
| `.../base/locales/message_ko.js` | `common.title.newpw` · `common.title.confirmpw` · `common.dialog.pwNotMatch` 추가 |
| `.../base/locales/message_en.js` | 동일 3개 키 추가 (ko/en 동시) |

**설계**

1. **모달 마크업** (`cmTpl.html`, 기존 `#common-ui-prompt` 블록(:57-82) 직후에 추가)
   - id `common-ui-changepw`, `data-bs-backdrop="static"`, `data-bs-keyboard="false"` (기존 prompt 모달과 동일)
   - 헤더: 제목 `common.title.changepw`(기존 키 "비밀번호 변경"/"Change Password")
   - 본문: input 2개 — `class="form-control changepw-input"`(type=password, 라벨 `common.title.newpw`),
     `class="form-control changepw-confirm-input"`(type=password, 라벨 `common.title.confirmpw`)
   - 푸터: 취소 버튼 `class="btn btn-secondary changepw-btn-close"`(`data-bs-dismiss="modal"`, 라벨 `common.button.cancel`) /
     확인 버튼 `class="btn btn-primary changepw-btn-ok prevent-repeated-clicks"`(라벨 `common.button.ok`)
   - **기존 `#common-ui-prompt` 블록은 수정하지 않는다**(회귀 방지). 신규 id·클래스만 사용.

2. **헬퍼** (`cm.ui.common.js`, 기존 `innerJS.web.prompt`(:108-132) 바로 뒤에 추가)
   - `innerJS.web.promptPass = function(msg, callback)`
     - `$('#common-ui-changepw .changepw-title')` 에 제목 텍스트 설정
     - 입력 2개 초기화(`val('')`), `type=password` 유지
     - `$('#common-ui-changepw').modal('show')`
     - 확인 클릭 바인딩: `off('click')` 후 `on('click')` → 두 입력값을 읽어 `callback(newPassword, confirmPassword)` 호출
     - 취소/닫기 시 바인딩 해제 및 입력 초기화 (`hide.bs.modal` 또는 닫기 버튼 바인딩)
   - `innerJS.web.closePromptPass = function() { $('#common-ui-changepw').modal('hide'); ... }`
   - `innerJS.web.alert`(같은 파일 :59)·`innerJS.web.toast`(:39)와 동일한 스타일로 작성. `var` 선언, 세미콜론, `let/const` 혼용 금지 등 기존 파일 스타일 준수.

3. **로케일 키** (i18n 규칙: ko/en 반드시 동시 추가)

   | 키 | ko | en |
   |---|---|---|
   | `common.title.newpw` | 새 비밀번호 | New Password |
   | `common.title.confirmpw` | 비밀번호 확인 | Confirm Password |
   | `common.dialog.pwNotMatch` | 비밀번호가 일치하지 않습니다. | Passwords do not match. |

   - `common.title.changepw`(버튼/모달 제목)는 기존 키 재사용 — 신규 추가 불필요.

**검증 (Stage 1 종료 시)**
- `node --check` : `cm.ui.common.js`, `message_ko.js`, `message_en.js` → 오류 0
- ko/en 키 1:1 비교 (아래 명령) → 불일치 0
- `./gradlew :now-cm:now-cm-webui:minifyJS` → BUILD SUCCESSFUL
- `git status --short` 에 `dist/` 산출물이 보이면 **커밋 대상에서 제외**(D5)

**커밋**: Stage 1 완료 시 변경 소스 + `aiworks/working/2026_11/task_m100_122_stage1.md` 를 `local/task122` 에 커밋. 메시지 형식 `feat(login): #122 비밀번호 변경 공통 다이얼로그 추가`

---

### Stage 2 — 로그인 사용자 정보 화면: "비밀번호 변경" 메뉴 + 핸들러 (+ D3 결함 수정)

**목적**: 작업(액션) 메뉴에 "비밀번호 변경" 버튼을 추가하고, 선택 시 2-input 다이얼로그를 띄워 기존 `initPassword` mutation 으로 전달한다.

**대상 파일 (허용 목록 #5~#6)**

| 파일 | 변경 내용 |
|---|---|
| `.../base/info/login/login.userinfo.ui.info.js` | 액션 버튼 목록에 "비밀번호 변경" 버튼 추가 + D3 클래스 결함 수정 |
| `.../base/pagejs/login/admin.login.userinfo.js` | `changePassword(altId)` 핸들러 및 클릭 바인딩 추가 |

**설계**

1. **`login.userinfo.ui.info.js` (:141-148 액션 렌더러 목록)**
   - 기존 목록 뒤에 추가:
     `{ type: 'button', class: 'row-changepw-btn', icon: 'fa-solid fa-key text-warning', msgKey: 'common.title.changepw' }`
   - D3 결함 수정: 기존 비번 초기화 버튼의 class `row-pass-btn` → 핸들러 셀렉터와 일치시킨다.
     - **선택: pagejs 핸들러 셀렉터를 `.init-pass-btn` → `.row-pass-btn` 로 변경**(1줄).
       sibling 버튼(row-view/edit/remove/ip) 모두 `row-*` 규약이므로 config 쪽 이름(`row-pass-btn`)을 유지한다.
       CSS/HTML 에 두 클래스 의존 없음을 확인함(grep 0건).
     - 부수 효과: 현재 죽어 있는 "비번 초기화" 버튼이 살아난다. Stage 2 보고서에 명시하고 작업지시자 화면 확인 항목에 포함.

2. **`admin.login.userinfo.js`**
   - `loginUserInfoGrid.changePassword = function(altId)` 추가 (기존 `initPassword`(:65-94) 바로 아래 배치, 동일 스타일)
     1. `innerJS.web.promptPass(innerJS.msg('common.title.changepw'), function(newPassword, confirmPassword) { ... }.bind(this))`
     2. 검증 — 두 값 `trim()` 후 (a) 새 비밀번호 비어 있음 → `innerJS.web.alert(innerJS.msg('common.dialog.pwNotMatch'))` 후 종료.
        (b) 두 값 불일치 → 동일 alert 후 종료. **서버 호출 없음** (AC3).
     3. `var variables = this.newInputWithId(altId);` → `variables.oid` 포함(그리드 key = `oid`, `login.userinfo.ui.info.js` `key:true`)
     4. `var curTime = new Date().getTime(); var encResult = innerJS.encryptPKI(newPassword.trim() + ',' + curTime);`
        → `variables['newPassword'] = encResult;` (기존 `initPassword`(:77-80)와 **동일한 암호화 형식** — 서버 `decryptWebPki` 호환)
     5. `var gqlQuery = this.getGqlQuery('initPassword');` → `gqlQuery.variables = variables;` → `this.callGql(gqlQuery, info);`
        (기존 `getExtGqlQuery`(:53-60)의 `initPasswordUserInfo` 쿼리 경로 재사용 — **신규 GQL 쿼리 정의 없음**)
     6. `innerJS.web.closePromptPass();`
   - `loginUserInfoGrid.initExt`(:96-167) 안에 클릭 바인딩 추가:
     `$(this.getSelector()).on('click', '.row-changepw-btn', (event) => { var altId = $(event.currentTarget).data('altid'); this.changePassword(altId); });`
     (`data-altid` 는 `innerJS.info.getDrowdown`(now.web.lib.js:1102-1130)이 렌더링 시 부여 — 기존 IP 버튼과 동일 패턴)
   - **서버/스키마 변경 없음**, 신규 GraphQL operation 없음.

**검증 (Stage 2 종료 시)**
- `node --check` : `login.userinfo.ui.info.js`, `admin.login.userinfo.js` → 오류 0
- `git diff --stat` 로 서버 경로(`now-login` 등) 변경 0 확인
- `./gradlew :now-cm:now-cm-webui:minifyJS` → BUILD SUCCESSFUL
- `dist/` 커밋 제외 확인

**커밋**: Stage 2 완료 시 변경 소스 + `aiworks/working/2026_11/task_m100_122_stage2.md` 커밋. 메시지 `feat(login): #122 관리자 비밀번호 변경 메뉴·화면 구현`

---

### Stage 3 — 통합 검증 및 최종 보고

**목적**: 전 단계 산출물의 정합성 검증과 최종 결과보고.

**검증 항목**

| # | 검증 | 명령/방법 | 판정 |
|---|---|---|---|
| V1 | JS 문법 | `node --check` on 변경 JS 5종(`cm.ui.common.js`, `message_ko.js`, `message_en.js`, `login.userinfo.ui.info.js`, `admin.login.userinfo.js`) | 오류 0 |
| V2 | ko/en 키 정합 | 아래 비교 스크립트 | 불일치 0 |
| V3 | 번들 | `./gradlew :now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL |
| V4 | 허용 범위 준수 | `git diff --stat <기준 commit>..HEAD` | 허용 파일 6종 + docs 산출물만 |
| V5 | 서버 무영향 | 동일 diff 에 `now-login`/`now-am` 등 서버 경로 0건 | 0건 |
| V6 | 화면 동작 (작업지시자 확인) | 관리자 서버 기동 → 로그인 사용자 정보 화면의 작업 메뉴에서 "비밀번호 변경" 선택 → 2개 입력 노출 → 불일치 시 오류 → 일치 시 비밀번호 변경 성공 → 대상 사용자 로그인 확인 / 취소 시 요청 없음 / "비번 초기화"(D3 복구) 동작 확인 | 작업지시자 확인 |

V2 비교 스크립트(Stage 3 실행):
```bash
node -e "
const fs=require('fs');
const dir='now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/locales/';
const flat=(o,p='')=>Object.entries(o).flatMap(([k,v])=>v&&typeof v==='object'&&!Array.isArray(v)?flat(v,p+k+'.'):[p+k]);
const keys=f=>new Set(flat(JSON.parse(fs.readFileSync(dir+f,'utf8'))));
const ko=keys('message_ko.js'), en=keys('message_en.js');
const missKo=[...en].filter(k=>!ko.has(k)), missEn=[...ko].filter(k=>!en.has(k));
console.log('ko-only:',missKo,'en-only:',missEn);
process.exit(missKo.length||missEn.length?1:0);
"
```

**산출물**
- `aiworks/report/2026_11/task_m100_122_report.md` (최종 결과보고서)
- `aiworks/todos/2026_11/todo_20261123.md` 갱신
- Stage 3 보고서(`aiworks/working/2026_11/task_m100_122_stage3.md`)

---

## 3. 허용 파일 목록 (본 계획서 기준 — 수행계획서 §5와 동일)

1. `now-cm/now-cm-webui/src/main/resources/templates/ui/cmTpl.html`
2. `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/ui/cm/cm.ui.common.js`
3. `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/locales/message_ko.js`
4. `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/locales/message_en.js`
5. `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/info/login/login.userinfo.ui.info.js`
6. `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/pagejs/login/admin.login.userinfo.js`

문서 산출물(`aiworks/plans`, `aiworks/working`, `aiworks/report`, `aiworks/todos`)은 문서 정책에 따라 별도 허용.
이 외 파일(서버 소스, GraphQL 스키마, DBML, `dist/`) 변경이 필요해지면 **Stage 커밋 없이** `CHANGE_PENDING` 로 전환하고 재승인을 요청한다.

## 4. 롤백

- Stage 단위 롤백: 각 Stage 커밋은 `git revert <commit>` 로 개별 되돌린다(커밋 단위 롤백 가능).
- 전체 롤백: `local/task122` 브랜치 삭제 + `local/devel` 은 변경 없음(브랜치 기반 작업).
- `dist/` 는 미커밋이므로 빌드 시 자동 재생성됨.

## 5. 검증 명령 요약 (실행 기록 대상)

```bash
node --check <변경 JS 파일>
./gradlew :now-cm:now-cm-webui:minifyJS
git diff --stat <기준>..HEAD
```

**금지**: `:now-cm:now-cm-gen:test` 전체 실행 · 루트 `build`/`test` · GenTest 재실행 · 운영 DDL · `git push`/`merge`/Issue 조작.

## 6. 승인 요청

**구현계획서(`task_m100_122_impl.md`, 3단계) 승인**을 요청합니다. 승인 시 Stage 1부터 순차 구현하며, 각 Stage 완료 시 보고서를 작성하고 재승인을 요청합니다.

확인이 필요한 사항:
1. Stage 2의 D3 수정 방향 — 핸들러 셀렉터를 `.row-pass-btn` 로 바꾸는 방식(계획서 채택) OK?
2. Stage 1 모달 id `#common-ui-changepw` · 클래스 `changepw-*` 명명 OK?
