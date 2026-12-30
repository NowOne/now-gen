# 최종 결과보고서 — [HR] 로그인 사용자의 비밀번호를 관리자가 변경

## 1. 작업 개요

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| Provider / 프로젝트 | github / NowOne/now-msa |
| 마일스톤 | m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7` = `local/devel` HEAD) |
| Task Tiering / 위험도 | Full Task / `HIGH` (보안·인증 + 공통 UI 모듈) |
| 실행 모드 | Interactive (단계별 승인) |
| 완료 상태 | **구현·검증 완료 / 최종 승인 대기** |

## 2. 요구사항 대비 결과

| 요구사항 (Issue) | 결과 | 구현 위치 |
|---|---|---|
| 로그인 사용자의 비밀번호를 관리자가 변경 | **완료** | `base/pagejs/login/admin.login.userinfo.js` `changePassword()` |
| 작업 메뉴에 비밀번호 변경 메뉴 추가 | **완료** | `base/info/login/login.userinfo.ui.info.js` `row-changepw-btn` |
| 메뉴 선택 시 새 비밀번호·비밀번호 확인 input 2개 + 취소·확인 버튼 | **완료** | `templates/ui/cmTpl.html` `#common-ui-changepw` + `base/ui/cm/cm.ui.common.js` `promptPass()` |
| 확인 시 서버에 값 전달 (LoginUserInfoMutationGqlController 경유) | **완료** | 기존 `loginUserInfo.initPassword(oid, newPassword)` mutation **재사용** (신규 API 없음) |

## 3. 설계 결정 결과

| # | 결정 | 결과 |
|---|---|---|
| D1 | 서버 변경 없음 — 기존 `initPassword` mutation 재사용 | **유지** (서버·스키마·DBML 변경 0건) |
| D2 | 2-input 모달은 공통 UI(`cmTpl.html` + `cm.ui.common.js`)에 추가 | **유지** (기존 `#common-ui-prompt` 미수정) |
| D3 | 기존 결함(버튼 클래스 불일치) 동시 수정 | **수정** (`1a57c4733`) — 죽어 있던 "비번 초기화" 버튼 복구 |
| D4 | 비밀번호 정책 검증은 UI(일치·빈값)만, 서버 강도검사는 없음 | **유지** |
| D5 | `dist/` 번들 미커밋 | **유지** (소스 `base/**`만 커밋) |
| D6 | 로케일 3키 ko/en 동시 추가 | **추가 완료** (`common.title.newpw` · `common.title.confirmpw` · `common.dialog.pwNotMatch`) |

## 4. 변경 파일 (소스 6종 — 허용 목록 100% 일치)

| # | 파일 | 내용 |
|---|---|---|
| 1 | `now-cm/now-cm-webui/src/main/resources/templates/ui/cmTpl.html` | `#common-ui-changepw` 모달 추가 (입력 2개 + 취소/확인) |
| 2 | `.../base/ui/cm/cm.ui.common.js` | `innerJS.web.promptPass(msg, callback)` · `closePromptPass()` · hide 시 blur 처리 |
| 3 | `.../base/locales/message_ko.js` | 로케일 3키 추가 |
| 4 | `.../base/locales/message_en.js` | 로케일 3키 추가 |
| 5 | `.../base/info/login/login.userinfo.ui.info.js` | `row-changepw-btn` 버튼 추가 |
| 6 | `.../base/pagejs/login/admin.login.userinfo.js` | `changePassword()` · 클릭 바인딩 · D3 결함 수정 · D7 쿼리명 수정 |

**서버(`now-login`) · GraphQL 스키마 · DBML · `dist/` 번들 변경 0건.**

## 5. 검증 요약

| 구분 | 결과 |
|---|---|
| 정적 검증 | `node --check` 5/5 OK · ko/en 키 불일치 **기준선 대비 증가 0**(37→37) · `minifyJS` BUILD SUCCESSFUL · 서버 경로 변경 0건 |
| E2E (관리자 서버 실기동, 포트 8021) | 버튼 생성 10/10행 · 다이얼로그 정상(마스킹 2개 입력 + 취소/확인) · **불일치 → 서버 호출 0건** · **일치 → `initPasswordLoginUserInfo` mutation 전송 + WebPKI 암호화 값 전달** · `passChangedTime` DB 갱신 확인 · **새 비밀번호로 대상 계정 로그인 성공** · 오답 비밀번호 로그인 실패(부정 대조) · D3 복구("Reset password" 버튼 동작) 확인 · 콘솔 신규 오류 0건 |

상세는 `aiworks/working/2026_11/task_m100_122_stage{1,2,3}.md` 참고.

## 6. 커밋 이력

| 커밋 | 내용 |
|---|---|
| `fd43190b8` | docs(login): #122 수행계획서·구현계획서·todo 기록 |
| `c80047dac` | feat(login): #122 비밀번호 변경 공통 다이얼로그 추가 |
| `a51a49a84` | docs(login): #122 todo 진행 상황 갱신 — Stage 1 완료 |
| `1a57c4733` | feat(login): #122 관리자 비밀번호 변경 메뉴·화면 구현 |
| `71ea642c0` | docs(login): #122 Stage 2 완료보고서 및 todo 갱신 |
| `bbd027c8d` | fix(login): #122 initPassword GQL 쿼리명 오류 수정 (등록명 `initPasswordLoginUserInfo` 와 일치) |

## 7. 산출물 문서

| 종류 | 경로 |
|---|---|
| 수행계획서 | `aiworks/plans/2026_11/task_m100_122.md` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_122_impl.md` |
| 단계 보고서 | `aiworks/working/2026_11/task_m100_122_stage1.md` · `_stage2.md` · `_stage3.md` |
| 최종 보고서 | `aiworks/report/2026_11/task_m100_122_report.md` (본 문서) |
| todo | `aiworks/todos/2026_11/todo_20261123.md` |

## 8. 남은 사항 · 후속 후보

| 항목 | 구분 |
|---|---|
| `local/devel` 병합 · `devel` push · Issue #122 종료 | **작업지시자 별도 승인 필요** (본 작업 범위 밖) |
| 비밀번호 강도 정책 적용(서버 `isValidCheck`) | 후속 이슈 후보 |
| `loginStatus=CHANGE_PW` 초기 비밀번호 강제 변경 흐름과의 연동 검토 | 후속 이슈 후보 |
| `unlock` mutation UI 미연결 | 후속 이슈 후보 (사전 존재) |

## 9. 승인 요청

1. **최종 승인** — 위 결과에 대한 최종 승인을 요청합니다.
2. 승인 후 `local/devel` 병합 · `devel` push · Issue #122 종료는 각각 승인 범위에 따라 별도 승인 요청 예정입니다.
