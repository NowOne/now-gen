# Stage 4 완료보고서 — "비번 초기화" 버튼 변경 (confirm + 무입력)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| 마일스톤 | m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7`) |
| Stage | 4 / 4 — 작업지시자 변경 지시 반영 (D8~D11) |
| 위험도 | HIGH (Full Task) |

## 2. 변경 사유 (작업지시자 지시 원문, 2026-11-23)

> "row-pass-btn을 row-initpw-btn으로 수정하고 이 버튼을 누를 경우 confirm을 사용. 비밀번호 초기화 요청. 비밀번호는 입력 없음. 기능으로 변경 ."

- 대응 계획 문서: `aiworks/plans/2026_11/task_m100_122_v2.md` (수행계획 v2) · `aiworks/plans/2026_11/task_m100_122_impl_v2.md` (구현계획 v2, Stage 4)

## 3. 변경 파일 (허용 목록 #5~#6)

| # | 파일 | 변경 내용 |
|---|---|---|
| 5 | `.../base/info/login/login.userinfo.ui.info.js` | 버튼 클래스 `row-pass-btn` → **`row-initpw-btn`** (1줄) |
| 6 | `.../base/pagejs/login/admin.login.userinfo.js` | 클릭 바인딩 셀렉터 → **`.row-initpw-btn`** · `initPassword()` 를 **`innerJS.web.confirm`** 기반으로 변경, **`newPassword` 미전달** (비밀번호 입력 없음 → 서버가 임시 비밀번호 발급) |

- 서버(`now-login`) · GraphQL 스키마 · DBML · 로케일 · 공통 UI(`cmTpl.html`·`cm.ui.common.js`) 변경 **0건**.
- `changePassword()`(신규 "비밀번호 변경") 는 **변경 없음**(D11).

## 4. 검증 결과

### 4.1 정적 검증

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (변경 JS 2종) | **PASS** | 오류 0 (2/2 OK) |
| V2 | `./gradlew :now-cm:now-cm-webui:minifyJS` + `:jar` | **PASS** | BUILD SUCCESSFUL · jar 내 `row-initpw-btn` 반영 확인 |
| V3 | 허용 범위 | **PASS** | 소스 2종 + docs. 서버 경로 변경 0건 |

### 4.2 E2E 검증 (관리자 서버 실기동, 포트 8021 · jar 재빌드 후 재기동)

| # | 항목 | 결과 | 근거 |
|---|---|---|---|
| V4 | 버튼 클래스 | **PASS** | `row-initpw-btn` 10개 생성 · `row-pass-btn` **0개**(미노출) · `row-changepw-btn` 10개 유지 |
| V5 | confirm 표시 | **PASS** | 클릭 → Confirm 모달 "Reset password" · **비밀번호 input 없음**(`input[type=password]` 0개) · Cancel/OK 버튼 · 기존 prompt 모달 미표시 |
| V6 | 취소 동작 | **PASS** | Cancel 클릭 → **GraphQL 요청 0건** · 모달 닫힘 (AC10) |
| V7 | 확인 동작 | **PASS** | `POST /graphql` `operationName=initPasswordLoginUserInfo` · `variables={"oid":"sysuseroid"}` — **`newPassword` 없음** (AC9) |
| V8 | DB 반영 | **PASS** | `bandisso.passChangedTime` 1795423858210 갱신(발급 시각) — 서버가 임시 비밀번호 발급 |
| V9 | 회귀(비밀번호 변경) | **PASS** | `changePassword` 정상 동작 — `variables={oid, newPassword:"YoYDSQiQuIfLOYOKrsMgeLJ6n2dJx9o"}` 전송 · `kimbs.passChangedTime` 갱신 |
| — | 콘솔 | **PASS** | 신규 오류 0건 (사전 존재 i18n 경고 2건만) |

### 4.3 수락 조건 충족

| 수락 조건 | 결과 |
|---|---|
| AC7 `row-initpw-btn` 클래스로 노출 | 충족 (V4) |
| AC8 confirm 만 표시(비밀번호 입력 없음) | 충족 (V5) |
| AC9 `newPassword` 없이 mutation 호출 → 임시 비밀번호 발급 | 충족 (V7, V8) |
| AC10 취소 시 요청 0건 | 충족 (V6) |
| AC1~AC6 (기존 기능) | 유지 (V9 회귀 확인 + Stage 3 결과 유지) |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 발급된 임시 비밀번호가 화면에 노출되지 않음 | **보고 필요** | 서버 `initPassword` 는 oid 만 반환하고 임시 비밀번호를 반환하지 않는다(`sendMessage` 주석 처리). 사용자에게 임시 비밀번호가 전달되는 경로가 아직 없음 → **후속 이슈 후보** |
| 임시 비밀번호 강도 정책 | 유지 | 서버 `isValidCheck=false` (기존 동작) |
| H2 시드 데이터 변경 | 테스트 서버 한정 | 서버 재기동 시 초기화 |

## 6. 작업지시자 승인 요청

1. **Stage 4 완료 및 최종 승인** — 최종 결과보고서 v2(`aiworks/report/2026_11/task_m100_122_report_v2.md`) 확인 후 승인 요청.
2. 통합(병합·push)·Issue #122 종료는 별도 승인 대상입니다.
