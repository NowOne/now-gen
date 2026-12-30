# Stage 1 완료보고서 — [HR] 로그인 사용자의 비밀번호를 관리자가 변경 (공통 UI)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| 마일스톤 | m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7`) |
| Stage | 1 / 3 — 공통 UI: 2-input 비밀번호 다이얼로그 + 로케일 |
| 위험도 | HIGH (Full Task) |

## 2. 현재 상태 및 승인 근거

- Hyper-Waterfall 상태: **STAGE_IMPLEMENTATING → STAGE_REVIEW_PENDING** (Stage 1 구현 완료, 승인 대기)
- 승인 이력:
  - 수행계획서 `aiworks/plans/2026_11/task_m100_122.md` v1 — 작업지시자 승인 (2026-11-23)
  - 구현계획서 `aiworks/plans/2026_11/task_m100_122_impl.md` v1 — 작업지시자 승인 (2026-11-23)
- Stage 1 구현 범위: 구현계획서 §2 Stage 1 (허용 파일 #1~#4)

## 3. 선택된 Skill

| Skill | 이유 | 실행 여부 |
|---|---|---|
| (코드 변경 단계 — 별도 Skill 미선택) | UI 마크업/헬퍼/로케일 추가로 단위 테스트 자동화 대상이 아니며, 검증은 구현계획서 §2 Stage 1 검증 절차(`node --check` · ko/en 키 비교 · `minifyJS`)로 수행 | - |

## 4. 변경 파일 및 영향 범위

| # | 파일 | 변경 내용 |
|---|---|---|
| 1 | `now-cm/now-cm-webui/src/main/resources/templates/ui/cmTpl.html` | `#common-ui-changepw` 모달 추가 (제목 `common.title.changepw`, 입력 2개 `changepw-input`/`changepw-confirm-input` type=password, 취소 `changepw-btn-close` / 확인 `changepw-btn-ok`) |
| 2 | `.../base/ui/cm/cm.ui.common.js` | `innerJS.web.promptPass(msg, callback)` · `innerJS.web.closePromptPass()` · `hide.bs.modal` blur 처리 추가 (기존 `prompt`·`#common-ui-prompt` **미수정**) |
| 3 | `.../base/locales/message_ko.js` | `common.title.newpw` "새 비밀번호" · `common.title.confirmpw` "비밀번호 확인" · `common.dialog.pwNotMatch` "비밀번호가 일치하지 않습니다." 추가 |
| 4 | `.../base/locales/message_en.js` | 동일 3개 키 추가 ("New Password" / "Confirm Password" / "Passwords do not match.") |

- 서버(`now-login` 등) · GraphQL 스키마 · DBML 변경 **0건**.
- `dist/` 번들은 `minifyJS` 실행 결과로 워킹 트리에 변경이 남았으나 **커밋 대상 아님**(D5, `webui_screen_build_guide.md` §8).

## 5. 검증 실행 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (변경 JS 3종: `cm.ui.common.js`, `message_ko.js`, `message_en.js`) | **PASS** | 오류 0 (3/3 OK) |
| V2 | ko/en 키 1:1 비교 (vm 컨텍스트로 로케일 JS 로드 후 flatten) | **PASS (기준선 대비 증가 0)** | 기준선(HEAD) 37건 불일치 → 변경 후 37건, **동일 키 집합**. 신규 3키는 ko/en 양쪽 모두 존재 |
| V3 | `./gradlew :now-cm:now-cm-webui:minifyJS` | **PASS** | `BUILD SUCCESSFUL in 13s` (minifyJsBase/Locales/Infos/UI 4개 태스크 실행) |
| V4 | 허용 범위 준수 | **PASS** | `git status --short` — 소스 변경 4건 + `dist/` 산출물(미커밋) + 문서 산출물만 존재 |
| V5 | 서버 무영향 | **PASS** | `git diff --stat` 에 서버 경로 0건 |

- **미실행**: 자동화 단위 테스트(해당 없음 — 프론트 화면 변경), `node --check` 은 위 3개 JS 대상.
  관리자 서버 화면 동작 확인은 Stage 3 V6 항목으로 남김(작업지시자 확인 필요).

## 6. 위험 · 미해결 사항 및 다음 단계 진입 조건

| 항목 | 상태 | 비고 |
|---|---|---|
| 공통 UI(`cmTpl.html`·`cm.ui.common.js`) 변경의 다른 화면 영향 | 낮음 | 기존 `#common-ui-prompt` 미수정, 신규 id(`common-ui-changepw`)·클래스(`changepw-*`) 독립 사용 |
| 모달 i18n | 해결 | 라벨·제목은 `data-i18n` + `promptPass` 실행 시 `innerJS.msg()` 로 이중 설정(동일 소스) |
| Stage 2 진행 조건 | 충족 | Stage 1 승인 필요 |

## 7. 작업지시자 승인 요청

1. **Stage 1 완료 승인** — 승인 시 Stage 2(로그인 사용자 정보 화면: "비밀번호 변경" 버튼 + `changePassword` 핸들러 + D3 결함 수정) 진입.
2. Stage 1 산출물(커밋 2건: 문서 / 소스+보고서)을 확인해 주세요.
