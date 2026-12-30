# Stage 5 완료보고서 — 비밀번호 변경 성공/실패 처리 (개발자 수정분 반영)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| 마일스톤 | m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7`) |
| Stage | 5 / 5 — `changePassword` 성공/실패 처리 + 개발자 수정분 반영 |
| 작성일 | 2026-11-24 |
| 위험도 | HIGH (Full Task) |

## 2. 작업지시자 지시 (원문)

> "개발자가 수정한 코드 그대로 적용해서 아래 부분 수정
> ###loginUserInfoGrid.changePassword 에서 성공시 창을 닫고 실패시 에러 메시지 출력
>  - this.callGql의 info에 성공시: successCallback 실패시: errorCallback 이용
>  - 에러메세지 : changepw-error-msg.changepw-error-text 에 표시"

## 3. 반영 내용

### 3.1 개발자 수정분 (그대로 적용 — 수정 없음)

작업 트리에 미커밋 상태로 존재하던 개발자 수정분 24개 파일을 **변경 없이 그대로 유지**했다.

| 영역 | 내용 |
|---|---|
| `now-cm-validator` (11개 파일) | `AbstractValidator.checkNull` 추가, `ValidParam.nameMsgId` 추가, 각 Validator 의 메시지 인자 구성 변경 |
| `now-cm-graphql` / `now-cm-webmvc` | `AbstractDataFetcherExceptionResolver` · `CmMessageService` 의 메시지 ID 치환 로직 변경 (`"[id]"` → `"id"`) |
| `message-error*.properties` | 검증 에러 메시지 인자 문구 보완 |
| `message_ko.js` / `message_en.js` | `common.confirm.initpw` 추가 ("비밀번호를 초기화하시겠습니까?" / "Do you want to reset your password?") |
| `admin.login.userinfo.js` | confirm 메시지를 `common.confirm.initpw` 로 변경 |
| `DefaultLoginUserInfoGqlService` | `passwordService.initPassword(..., isValidCheck)` 의 `false` → **`true`** (비밀번호 정책 검증 활성화) |

> 개발자 수정분은 **커밋하지 않았다**(개발자 작업 범위로 판단). 워킹 트리에 원본 상태로 남아 있으며, 커밋 대상 여부는 작업지시자 지시를 따른다.

### 3.2 본 Stage 구현 (허용 파일 #2 · #6 · 템플릿 1)

| # | 파일 | 변경 내용 |
|---|---|---|
| 1 | `.../base/pagejs/login/admin.login.userinfo.js` | `changePassword()` 의 `info` 에 `successCallback`(성공 시 입력창 닫기) / `errorCallback`(실패 시 에러 표시) 추가. 기존 즉시 `closePromptPass()` 호출 제거. 입력창 오픈 전 에러 초기화 |
| 2 | `.../base/ui/cm/cm.ui.common.js` | `innerJS.web.showChangePasswordError(msg)` · `innerJS.web.clearChangePasswordError()` 추가, `closePromptPass()` 에서 에러 초기화 연동 |
| 3 | `.../templates/ui/cmTpl.html` | `#common-ui-changepw` 모달 본문에 `changepw-error-msg` 컨테이너 + `changepw-error-text` 요소 추가 (초기 `d-none`) |

**에러 표시 위치**: `.changepw-error-msg` > `.changepw-error-text` (요청된 경로 그대로)

## 4. 검증 결과 (관리자 서버 실기동, 포트 8021 · jar 재빌드 후 재기동)

| # | 항목 | 결과 | 근거 |
|---|---|---|---|
| V1 | JS 문법 | **PASS** | `node --check` 2/2 OK |
| V2 | 번들·jar | **PASS** | `minifyJS` + `jar` BUILD SUCCESSFUL · 서빙본 반영 확인 |
| V3 | **실패 경로** | **PASS** | 정책 위반 비밀번호(`abcdefghij` — 숫자·특수문자 없음) → `.changepw-error-msg` 표시 · `.changepw-error-text` = **"(비밀번호)는 숫자는 반드시 1개 이상 포함 되어야 합니다."** · 입력창 유지 · 일반 알림 없음 |
| V4 | **성공 경로** | **PASS** | 정책 만족 비밀번호(`PwTest!2026`) → 입력창 자동 닫힘 · 에러 표시 없음 · 일반 알림 없음 |
| V5 | DB 반영 | **PASS** | `bandisso.passChangedTime` 갱신(1795487799324) |
| V6 | 개발자 i18n 연동 | **PASS** | 서버 검증 메시지가 i18n 으로 정확히 해석되어 화면에 표시됨 |
| V7 | 콘솔 | **PASS** | 신규 오류 0건 |

## 5. ⚠️ 발견 사항 — "비번 초기화"(임시 비밀번호 발급) 경로 breakage

개발자 수정분(`isValidCheck=true`) 적용으로 **Stage 4 에서 만든 "비번 초기화" 기능이 동작하지 않는다.**

| 항목 | 내용 |
|---|---|
| 증상 | `row-initpw-btn` 클릭 → confirm("Do you want to reset your password?") → 확인 시 `[gql error] (비밀번호)는 특수 문자는 1개 이상 포함 되어야 합니다.` · **비밀번호가 변경되지 않음**(`passChangedTime` 무변경) |
| 원인 | 서버 `DefaultLoginUserInfoGqlService.initPassword` 는 `newPassword` 가 비면 `passwordService.newPassword(20)` 으로 임시 비밀번호를 생성하는데, 이 생성기는 `cryptoService.getRandomAlphaNum(20)` → **영문/숫자만(특수문자 없음)**. 반면 현재 정책(`password.special.characters.count=1`, `password.min.length=10`, `password.number.count=1`)을 만족하지 못함 |
| 영향 | Stage 4 요구사항 "비번 초기화 = confirm + 비밀번호 입력 없음" 이 서버 검증 활성화로 차단됨 |
| 대안 (택 1) | (a) 임시 비밀번호 생성기를 정책 만족하도록 개선(특수문자 포함) — `AbstractPasswordInterService.newPassword` / `CryptoService` |
| | (b) 서버가 생성한 임시 비밀번호에는 정책 검증 미적용(`isValidCheck` 를 사용자 입력 경로에만 적용) — `DefaultLoginUserInfoGqlService.initPassword` 분기 분리 |
| | (c) 정책에서 특수문자 요구를 해제 — 운영 정책 변경이라 부적합 |
| 판단 | **개발자 수정 영역(서버)** 이므로 임의 수정하지 않고 보고한다. 작업지시자 지시가 필요하다 |

## 6. 남은 사항

| 항목 | 상태 |
|---|---|
| 개발자 수정분 24개 파일 커밋 여부 | **작업지시자 지시 필요** (현재 워킹 트리에 미커밋 상태로 유지) |
| §5 비번 초기화 breakage | **작업지시자 결정 필요** |
| 통합(병합·push)·Issue #122 종료 | 별도 승인 대상 |
