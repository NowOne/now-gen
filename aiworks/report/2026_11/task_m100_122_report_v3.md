# 최종 결과보고서 v3 — [HR] 로그인 사용자의 비밀번호를 관리자가 변경

> v1: `aiworks/report/2026_11/task_m100_122_report.md` · v2: `aiworks/report/2026_11/task_m100_122_report_v2.md`
> 본 v3 는 **Stage 5(성공/실패 처리 + 개발자 수정분 반영)** 를 추가한다. v1·v2 의 내용은 그대로 유효하다.

## 1. 작업 개요

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| Provider / 프로젝트 / 마일스톤 | github / NowOne/now-msa / m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7`) |
| Task Tiering / 위험도 | Full Task / `HIGH` |
| 실행 모드 | Interactive (단계별 승인) |
| 완료 상태 | **구현·검증 완료 / 최종 승인 대기** |

## 2. 최종 기능 요약 (2가지 비밀번호 작업)

| 버튼 | 화면 동작 | 서버 전달 | 서버 동작 |
|---|---|---|---|
| **비밀번호 변경** (`row-changepw-btn`) | 2개 input(새 비밀번호/확인) → 불일치 시 오류 후 중단 → **성공 시 입력창 닫힘 / 실패 시 입력창 안에 에러 메시지 표시** | `newPassword` = WebPKI 암호화값 | 비밀번호 정책 검증 후 지정한 값으로 설정 |
| **비번 초기화** (`row-initpw-btn`) | confirm(확인/취소)만, 비밀번호 입력 없음 | `newPassword` 미전달 | 임시 비밀번호 자동 발급 — **현재 서버 검증 활성화로 실패(§6 참조)** |

에러 표시 위치: `.changepw-error-msg` > `.changepw-error-text`

## 3. 변경 파일 (소스 6종 + 템플릿 1)

| # | 파일 | 내용 |
|---|---|---|
| 1 | `now-cm/now-cm-webui/src/main/resources/templates/ui/cmTpl.html` | `#common-ui-changepw` 모달 · `changepw-error-msg`/`changepw-error-text` 에러 영역 |
| 2 | `.../base/ui/cm/cm.ui.common.js` | `promptPass()` · `closePromptPass()` · `showChangePasswordError()` · `clearChangePasswordError()` |
| 3 | `.../base/locales/message_ko.js` | 로케일 3키 추가 (+ 개발자분 `common.confirm.initpw`) |
| 4 | `.../base/locales/message_en.js` | 동일 |
| 5 | `.../base/info/login/login.userinfo.ui.info.js` | `row-changepw-btn` 추가 · `row-initpw-btn` 으로 변경 |
| 6 | `.../base/pagejs/login/admin.login.userinfo.js` | `changePassword()`(성공/실패 콜백) · `initPassword()`(confirm) · 클릭 바인딩 · D3·D7 결함 수정 |

## 4. 검증 요약

| 구분 | 결과 |
|---|---|
| 정적 검증 | `node --check` 전수 OK · ko/en 키 비교 기준선 대비 증가 0 · `minifyJS` BUILD SUCCESSFUL · 서버 경로(제외: 개발자 수정분) 변경 0건 |
| E2E — 비밀번호 변경(성공) | 정책 만족 비밀번호 → 입력창 자동 닫힘 · `passChangedTime` 갱신 |
| E2E — 비밀번호 변경(실패) | 정책 위반 비밀번호 → `changepw-error-text` 에 서버 i18n 메시지 표시("(비밀번호)는 숫자는 반드시 1개 이상 포함 되어야 합니다.") · 입력창 유지 · 일반 알림 없음 |
| E2E — 비번 초기화 | confirm 표시 · 취소 시 요청 0건 · **확인 시 정책 위반으로 실패**(§6) |
| E2E — 인증 | 변경된 비밀번호로 대상 계정 로그인 성공 · 오답 로그인 실패(부정 대조) |
| 콘솔 | 신규 오류 0건 |

## 5. 개발자 수정분 (미커밋 · 워킹 트리 유지)

24개 파일이 미커밋 상태로 남아 있다(커밋하지 않음).

- `now-cm-validator` 11개 · `now-cm-graphql` 1개 · `now-cm-webmvc` 2개 · `message-error*.properties` 3개 · `now-cm-webui` locales 2개 · `admin.login.userinfo.js` 1개 · `DefaultLoginUserInfoGqlService` 1개
- 핵심: 비밀번호 정책 검증 활성화(`isValidCheck=true`) · 검증 메시지 i18n 개선 · `common.confirm.initpw` 추가

## 6. ⚠️ 미해결 — "비번 초기화" 임시 비밀번호 발급 실패

개발자 변경(`isValidCheck=true`)으로 임시 비밀번호(영문/숫자 20자)가 현재 정책(특수문자 1개 이상 등)을 미달해 초기화가 실패한다.

- 대안 (a) 임시 비밀번호 생성기를 정책 만족하도록 개선
- 대안 (b) 서버 생성 임시 비밀번호에는 정책 검증 미적용(사용자 입력 경로에만 적용)
- **개발자 수정 영역(서버)이라 임의 수정하지 않음 — 작업지시자 결정 필요**

## 7. 커밋 이력 (local/task122)

`fd43190b8` → `c80047dac` → `a51a49a84` → `1a57c4733` → `71ea642c0` → `bbd027c8d` → `51b42449d` → `cf07a086a` → `b96e5cfcc` → `5ed3dff83`

## 8. 산출물 문서

수행계획 v1·v2 · 구현계획 v1·v2 · Stage 1~5 보고서(`aiworks/working/2026_11/`) · 최종 보고서 v1~v3(`aiworks/report/2026_11/`) · todo(`todo_20261123.md`, `todo_20261124.md`)

## 9. 남은 사항 · 승인 요청

| 항목 | 구분 |
|---|---|
| 개발자 수정분 24개 파일 커밋 여부 | **작업지시자 지시 필요** |
| §6 "비번 초기화" breakage | **작업지시자 결정 필요** |
| `local/devel` 병합 · `devel` push · Issue #122 종료 | **별도 승인 필요** |

1. **최종 승인**을 요청합니다.
2. §9 의 2건(개발자 수정분 커밋 / 비번 초기화 breakage)에 대한 지시를 부탁드립니다.
