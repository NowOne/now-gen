# Stage 2 완료보고서 — [HR] 로그인 사용자의 비밀번호를 관리자가 변경 (화면 구현)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| 마일스톤 | m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7`) |
| Stage | 2 / 3 — 로그인 사용자 정보 화면: "비밀번호 변경" 메뉴 + 핸들러 (+ D3 결함 수정) |
| 위험도 | HIGH (Full Task) |

## 2. 현재 상태 및 승인 근거

- Hyper-Waterfall 상태: **STAGE_IMPLEMENTING → STAGE_REVIEW_PENDING** (Stage 2 구현 완료, 승인 대기)
- 승인 이력:
  - 수행계획서 v1 — 작업지시자 승인 (2026-11-23)
  - 구현계획서 v1 — 작업지시자 승인 (2026-11-23)
  - **Stage 1 완료 — 작업지시자 승인 (2026-11-23)**
- Stage 2 구현 범위: 구현계획서 §2 Stage 2 (허용 파일 #5~#6)

## 3. 선택된 Skill

| Skill | 이유 | 실행 여부 |
|---|---|---|
| (코드 변경 단계 — 별도 Skill 미선택) | 프론트 화면 변경으로 자동화 테스트 대상이 아니며, 검증은 구현계획서 §2 Stage 2 검증 절차로 수행 | - |

## 4. 변경 파일 및 영향 범위

| # | 파일 | 변경 내용 |
|---|---|---|
| 5 | `.../base/info/login/login.userinfo.ui.info.js` | 액션 버튼 목록에 `{ class: 'row-changepw-btn', icon: 'fa-solid fa-key text-warning', msgKey: 'common.title.changepw' }` 추가 (기존 `row-pass-btn` 옆에 배치) |
| 6 | `.../base/pagejs/login/admin.login.userinfo.js` | `loginUserInfoGrid.changePassword(altId)` 추가 · `.row-changepw-btn` 클릭 바인딩 추가 · **D3 결함 수정**: 핸들러 셀렉터 `.init-pass-btn` → `.row-pass-btn` |

### 4.1 `changePassword` 동작 (구현계획서 §2 Stage 2 준수)

1. `innerJS.web.promptPass(innerJS.msg('common.title.changepw'), cb)` → Stage 1 모달(2 input) 오픈
2. 두 입력 `trim()` 후 **비어있거나 불일치 시** `innerJS.web.alert(innerJS.msg('common.dialog.pwNotMatch'))` 로 중단 — **서버 호출 0건** (AC3)
3. `this.newInputWithId(altId)` → `variables` (그리드 key `oid` 포함, `login.userinfo.ui.info.js` `key:true`)
4. `innerJS.encryptPKI(newPassword + ',' + curTime)` → `variables['newPassword']` (기존 `initPassword` 핸들러와 **동일한 암호화 형식** → 서버 `decryptWebPki` 호환)
5. `this.getGqlQuery('initPassword')` → `getExtGqlQuery` 경유로 **기존 `initPasswordUserInfo` 쿼리** 재사용 → `this.callGql(gqlQuery, info)`
6. `innerJS.web.closePromptPass()`

- 서버(`now-login`) · GraphQL 스키마 · DBML 변경 **0건**. 신규 GraphQL operation **0건**.
- D3 수정 부수 효과: 기존에 죽어 있던 "비번 초기화" 버튼(`row-pass-btn`)이 정상 동작하게 된다.

## 5. 검증 실행 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (`login.userinfo.ui.info.js`, `admin.login.userinfo.js`) | **PASS** | 오류 0 (2/2 OK) |
| V2 | `./gradlew :now-cm:now-cm-webui:minifyJS` | **PASS** | `BUILD SUCCESSFUL in 3s` |
| V3 | 번들 반영 확인 | **PASS** | `dist/js/nowjs.infos.min.js` 에 `row-changepw-btn` 1건, `dist/js/nowjs.ui.min.js` 에 `promptPass` 반영 확인 |
| V4 | 허용 범위 준수 | **PASS** | 소스 변경 2건(`+44 / -1`) + `dist/` 산출물(미커밋) |
| V5 | 서버 무영향 | **PASS** | `git diff --stat` 에 `now-login` 등 서버 경로 0건 |
| V6 | `getGqlQuery('initPassword')` 경로 확인 | **PASS** | `cm.ui.common.js:920` `getGqlQuery` → `getExtGqlQuery` → `initPasswordUserInfo` 쿼리 재사용 확인 (코드 확인) |

- **미실행**: 관리자 서버 기동 화면 동작 확인(Stage 3 V6, 작업지시자 확인 필요).

## 5.1 E2E 검증 단계에서 발견·수정한 기존 결함 (2026-11-23)

Stage 3 E2E(관리자 서버 실기동) 검증 중 **기존 코드 결함**이 발견되어 수정했다.

| 항목 | 내용 |
|---|---|
| 증상 | `initPassword` 경로 호출 시 콘솔 `TypeError: Cannot read properties of undefined (reading 'operationName')` → `gql.cm.js:205 getQuery` 에서 미등록 쿼리명 조회 실패 |
| 원인 | `admin.login.userinfo.js:getExtGqlQuery` 가 `innerJS.gql.getQuery('initPasswordUserInfo')` 를 호출하나, 실제 등록명은 `initPasswordLoginUserInfo` (`base/info/login/login.userinfo.gql.query.js:72`) |
| 영향 | 기존 "비번 초기화" 버튼과 신규 "비밀번호 변경" 버튼 **양쪽 모두** 비밀번호 변경이 동작하지 않음 |
| 수정 | `getExtGqlQuery` 의 조회명만 실제 등록명 `initPasswordLoginUserInfo` 로 1줄 수정 (`bbd027c8d`) |
| 범위 | 허용 파일 #6 내부 · 서버·스키마·DBML 변경 없음 · 신규 API 없음 (기존 mutation 재사용) |
| 재검증 | 수정 후 동일 시나리오 E2E 재수행 → 통과 (Stage 3 보고서 §5) |

> 계획서 §2 Stage 2 는 쿼리명을 `initPasswordUserInfo` 로 기술했으나 실제 등록명이 달랐다.
> 이는 승인된 AC4(기존 `initPassword` mutation 경로로 비밀번호 변경)를 충족하기 위해 필요한 최소 수정이며, 승인 범위(허용 파일 #6) 내이다.

## 6. 위험 · 미해결 사항 및 다음 단계 진입 조건

| 항목 | 상태 | 비고 |
|---|---|---|
| 모달 위 alert 표시 (입력 불일치) | 낮음 | 동일 패턴 선례 존재(`cm.ui.crud.js:1076` — 모달 열린 상태에서 `innerJS.web.alert` 호출). Stage 3 화면 확인 항목에 포함 |
| D3 부수 효과 ("비번 초기화" 버튼 복구) | 확인 필요 | Stage 3 화면 확인에서 "비번 초기화" 동작 포함 검증 |
| Stage 3 진행 조건 | 충족 | Stage 2 승인 필요 |

## 7. 작업지시자 승인 요청

1. **Stage 2 완료 승인** — 승인 시 Stage 3(통합 검증 V1~V6 + 최종 결과보고서 작성) 진입.
2. Stage 2 산출물(커밋 2건: 소스 / 보고서+todo)을 확인해 주세요.
