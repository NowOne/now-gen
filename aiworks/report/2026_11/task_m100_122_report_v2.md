# 최종 결과보고서 v2 — [HR] 로그인 사용자의 비밀번호를 관리자가 변경

> v1: `aiworks/report/2026_11/task_m100_122_report.md` (2026-11-23) · 본 v2 는 v1 을 대체하며, **Stage 4(작업지시자 변경 지시 반영)** 내용을 추가한다.

## 1. 작업 개요

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| Provider / 프로젝트 | github / NowOne/now-msa |
| 마일스톤 | m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7` = `local/devel` HEAD) |
| Task Tiering / 위험도 | Full Task / `HIGH` (보안·인증 + 공통 UI 모듈) |
| 실행 모드 | Interactive (단계별 승인) |
| 계획 문서 | 수행계획 v1·v2 · 구현계획 v1·v2 |
| 완료 상태 | **구현·검증 완료 / 최종 승인 대기** |

## 2. 요구사항 대비 결과

| 요구사항 | 결과 | 구현 위치 |
|---|---|---|
| 로그인 사용자의 비밀번호를 관리자가 변경 | **완료** | `admin.login.userinfo.js` `changePassword()` |
| 작업 메뉴에 비밀번호 변경 메뉴 추가 | **완료** | `login.userinfo.ui.info.js` `row-changepw-btn` |
| 새 비밀번호·비밀번호 확인 input 2개 + 취소·확인 버튼 | **완료** | `cmTpl.html` `#common-ui-changepw` + `cm.ui.common.js` `promptPass()` |
| 확인 시 서버에 값 전달 (LoginUserInfoMutationGqlController 경유) | **완료** | 기존 `loginUserInfo.initPassword(oid, newPassword)` mutation 재사용 (신규 API 없음) |
| **(변경지시)** `row-pass-btn` → `row-initpw-btn` | **완료** | `login.userinfo.ui.info.js` |
| **(변경지시)** 비번 초기화는 confirm 사용, 비밀번호 입력 없음 | **완료** | `admin.login.userinfo.js` `initPassword()` — `innerJS.web.confirm` + `newPassword` 미전달 → 서버가 임시 비밀번호 발급 |

## 3. 화면 동작 요약 (2가지 비밀번호 작업)

| 버튼 | 동작 | 서버 전달 | 서버 동작 |
|---|---|---|---|
| **비밀번호 변경** (`row-changepw-btn`) | 2개 input(새 비밀번호/확인) → 불일치 시 오류 후 중단 | `newPassword` = WebPKI 암호화값 | 지정한 값으로 비밀번호 설정 |
| **비번 초기화** (`row-initpw-btn`) | confirm(확인/취소)만, 비밀번호 입력 없음 | `newPassword` 미전달 | **임시 비밀번호 자동 발급** (`newPassword(20)`) |

두 기능 모두 기존 `initPasswordLoginUserInfo` mutation 을 재사용하며 서버 소스·GraphQL 스키마·DBML 변경은 없다.

## 4. 변경 파일 (소스 6종 — 허용 목록 100% 일치)

| # | 파일 | 내용 |
|---|---|---|
| 1 | `now-cm/now-cm-webui/src/main/resources/templates/ui/cmTpl.html` | `#common-ui-changepw` 모달 추가 |
| 2 | `.../base/ui/cm/cm.ui.common.js` | `promptPass()` · `closePromptPass()` |
| 3 | `.../base/locales/message_ko.js` | 로케일 3키 추가 |
| 4 | `.../base/locales/message_en.js` | 로케일 3키 추가 |
| 5 | `.../base/info/login/login.userinfo.ui.info.js` | `row-changepw-btn` 추가 · `row-pass-btn` → `row-initpw-btn` |
| 6 | `.../base/pagejs/login/admin.login.userinfo.js` | `changePassword()` · `initPassword()`(confirm화) · 클릭 바인딩 · D3·D7 결함 수정 |

**서버(`now-login`) · GraphQL 스키마 · DBML · `dist/` 번들 변경 0건.**

## 5. 검증 요약

| 구분 | 결과 |
|---|---|
| 정적 검증 | `node --check` 전수 OK · ko/en 키 불일치 기준선 대비 증가 0(37→37) · `minifyJS` BUILD SUCCESSFUL · 서버 경로 변경 0건 |
| E2E — 비밀번호 변경 | 버튼 10/10행 · 2-input 다이얼로그 · 불일치 시 요청 0건 · 일치 시 mutation 전송(암호화값) · `passChangedTime` 갱신 · **새 비밀번호 로그인 성공** · 오답 로그인 실패(부정 대조) |
| E2E — 비번 초기화 | `row-initpw-btn` 10개(`row-pass-btn` 0개) · confirm 만 표시(비밀번호 input 없음) · 취소 시 요청 0건 · 확인 시 `variables={oid}`(newPassword 없음) · `passChangedTime` 갱신 |
| 회귀 | 비밀번호 변경 기능 정상 동작 유지 · 콘솔 신규 오류 0건 |

상세: `aiworks/working/2026_11/task_m100_122_stage{1,2,3,4}.md`

## 6. 커밋 이력

| 커밋 | 내용 |
|---|---|
| `fd43190b8` | docs(login): #122 수행계획서·구현계획서·todo 기록 |
| `c80047dac` | feat(login): #122 비밀번호 변경 공통 다이얼로그 추가 |
| `a51a49a84` | docs(login): #122 todo 진행 상황 갱신 — Stage 1 완료 |
| `1a57c4733` | feat(login): #122 관리자 비밀번호 변경 메뉴·화면 구현 |
| `71ea642c0` | docs(login): #122 Stage 2 완료보고서 및 todo 갱신 |
| `bbd027c8d` | fix(login): #122 initPassword GQL 쿼리명 오류 수정 |
| `51b42449d` | docs(login): #122 Stage 3 통합검증·최종 결과보고서 |
| (Stage 4 커밋) | feat(login): #122 비번 초기화 버튼 confirm 기반으로 변경 |

## 7. 산출물 문서

| 종류 | 경로 |
|---|---|
| 수행계획서 | `aiworks/plans/2026_11/task_m100_122.md` · `task_m100_122_v2.md` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_122_impl.md` · `task_m100_122_impl_v2.md` |
| 단계 보고서 | `aiworks/working/2026_11/task_m100_122_stage1.md` ~ `_stage4.md` |
| 최종 보고서 | `aiworks/report/2026_11/task_m100_122_report.md` · `task_m100_122_report_v2.md` (본 문서) |
| todo | `aiworks/todos/2026_11/todo_20261123.md` |

## 8. 남은 사항 · 후속 후보

| 항목 | 구분 |
|---|---|
| `local/devel` 병합 · `devel` push · Issue #122 종료 | **작업지시자 별도 승인 필요** |
| **임시 비밀번호 전달 경로 부재**(서버가 임시 비밀번호를 반환하지 않음, 메일 발송 미구현) | **보고 필요 · 후속 이슈 후보** — "비번 초기화"를 수행한 관리자가 대상자에게 임시 비밀번호를 알려줄 방법이 현재 없음 |
| 비밀번호 강도 정책 적용(서버 `isValidCheck`) | 후속 이슈 후보 |
| `loginStatus=CHANGE_PW` 초기 비밀번호 강제 변경 흐름 연동 검토 | 후속 이슈 후보 |
| `unlock` mutation UI 미연결 | 후속 이슈 후보 (사전 존재) |

## 9. 승인 요청

1. **최종 승인** — 위 결과(Stage 1~4)에 대한 최종 승인을 요청합니다.
2. 승인 후 `local/devel` 병합 · `devel` push · Issue #122 종료는 각각 별도 승인 범위입니다.
3. §8 의 "임시 비밀번호 전달 경로 부재"는 지시된 요구사항대로 구현된 결과이며, 별도 이슈로 다룰지 deciding을 요청드립니다.
