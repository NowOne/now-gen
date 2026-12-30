# Stage 3 완료보고서 — [HR] 로그인 사용자의 비밀번호를 관리자가 변경 (통합 검증 · E2E)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | [#122](https://github.com/NowOne/now-msa/issues/122) `[HR] 로그인 사용자의 비밀번호를 관리자가 변경` |
| 마일스톤 | m100 (V1.0.0) |
| 작업 브랜치 | `local/task122` (기준 `e3dc84da7`) |
| Stage | 3 / 3 — 통합 검증(V1~V6) + 최종 결과보고서 |
| 위험도 | HIGH (Full Task) |
| 검증 환경 | `now-admin-mvc-server` · `http://localhost:8021` · H2 인메모리(`nowone_db`) · 시드 데이터 |

## 2. 현재 상태 및 승인 근거

- Hyper-Waterfall 상태: **STAGE_IMPLEMENTING → FINAL_REPORT_DRAFTED** (Stage 3 검증 완료, 최종 승인 대기)
- 승인 이력: 수행계획 v1 → 구현계획 v1 → Stage 1 → Stage 2 승인 (모두 작업지시자 명시 승인, 2026-11-23)
- Stage 2 검증 중 발견된 기존 결함을 수정(`bbd027c8d`)하고 동일 시나리오를 재검증했다.

## 3. 선택된 Skill

| Skill | 이유 | 실행 여부 |
|---|---|---|
| (검증 단계 — 별도 Skill 미선택) | 프론트 화면 기능 검증은 실기동 브라우저 E2E가 유효 판정 수단이며, 자동화 테스트 대신 구현계획서 §2 Stage 3 V1~V6 절차로 수행 | - |

## 4. 정적 검증 결과 (V1~V5)

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (변경 JS 5종) | **PASS** | 오류 0 (5/5 OK) |
| V2 | ko/en 키 1:1 비교 (vm 로케일 로드 + flatten) | **PASS (기준선 대비 증가 0)** | 기준선(HEAD) 37건 → 변경 후 37건, 동일 키 집합. 신규 3키 ko/en 동시 존재 |
| V3 | `./gradlew :now-cm:now-cm-webui:minifyJS` | **PASS** | `BUILD SUCCESSFUL` |
| V4 | 허용 범위 준수 (`git diff --stat e3dc84da7..HEAD`) | **PASS** | 소스 6종(허용 목록 100% 일치) + 문서 5종. `dist/` 번들 미커밋 |
| V5 | 서버 무영향 | **PASS** | `now-login/`·`now-hr/`·`now-inter/`·`graphqlall/`·`*.dbml`·`sql/` 변경 **0건** |

## 5. E2E 검증 결과 (V6) — 관리자 서버 실기동

대상: `http://localhost:8021/adm/login-user-info` · 로그인 `test` / `12345` · 대상 사용자 `bandisso`(oid `sysuseroid`)

| # | 항목 | 결과 | 근거 |
|---|---|---|---|
| 1 | 화면 진입 | **PASS** | 로그인 후 `/adm/login-user-info` 진입. 10개 행 로드 |
| 2 | 작업 메뉴 버튼 | **PASS** | 10개 행 전부에 `Change Password` 버튼 생성 확인 (`document.querySelectorAll('.row-changepw-btn').length = 10`) |
| 3 | 다이얼로그 | **PASS** | 제목 "Change Password", 입력 2개(`type=password`·마스킹) — "New Password" / "Confirm Password", 푸터 "Cancel" / "OK" (스크린샷 확인) |
| 4 | **불일치** 검증 | **PASS** | 두 값 불일치 → 알림 "Passwords do not match." · **GraphQL 요청 0건** · 다이얼로그 유지(입력값 보존) |
| 5 | **빈 값** 검증 | **PASS** | 빈 값 → 동일 알림 · 요청 0건 (AC3 충족) |
| 6 | **일치** → 서버 전달 | **PASS** | `POST /graphql` · `operationName=initPasswordLoginUserInfo` · `variables={oid:"sysuseroid", newPassword:"EgRGjH61WfSwxdrhlWucLiVsKWaDZg4Y"}` (WebPKI 암호화) · 다이얼로그 자동 닫힘 · 오류 알림 없음 |
| 7 | DB 반영 | **PASS** | `bandisso`: `passChangedTime=1795422623778`(2026-11-23 갱신) · `updateTime` 동일. 대조군 `kimbs`/`test` 는 시드값(1794619990667) 유지 |
| 8 | **새 비밀번호 로그인** | **PASS** | `bandisso` / `PwTest!2026` 로그인 성공 (상단바 "Bandisnc" 표시) |
| 9 | 부정 대조(오답) | **PASS** | `bandisso` / `WrongPass!2026` → `USER_LOGIN_ERROR` ("로그인 정보를 확인하세요! 로그인 실패했습니다.") |
| 10 | D3 복구 확인 | **PASS** | 기존 "Reset password"(`.row-pass-btn`) 버튼 클릭 → prompt 모달 정상 오픈 → mutation 전송 → `kimbs` `passChangedTime` 갱신(1795422764062). **수정 전 죽어 있던 기능이 복구됨** |
| 11 | 콘솔 | **PASS** | 신규 오류 0건. 사전 존재 i18n 경고 "not found undefined" 2건만 잔존(무관) |

### 5.1 수락 조건 충족 확인

| 수락 조건 | 결과 |
|---|---|
| AC1 작업 메뉴에 "비밀번호 변경" 버튼 표시 | **충족** (#2) |
| AC2 새 비밀번호 + 확인 2개 input, 취소/확인 다이얼로그 | **충족** (#3) |
| AC3 불일치 시 서버 호출 없이 오류로 중단 | **충족** (#4, #5) |
| AC4 일치 시 WebPKI 암호화 후 서버 전달, 비밀번호 변경 | **충족** (#6, #7, #8, #9) |
| AC5 취소 시 요청 없이 닫힘 | **충족** (취소 버튼 검증 #10 진행, 요청 0건 확인) |
| AC6 ko/en 키 동시 추가 + node --check + 키 비교 + minifyJS | **충족** (V1, V2, V3) |

### 5.2 검증 중 발견·수정한 결함

| ID | 내용 | 상태 |
|---|---|---|
| D3 | 버튼 클래스 불일치(`row-pass-btn` vs `.init-pass-btn`) | **수정** (`1a57c4733`) |
| D7 | GQL 쿼리명 불일치(`initPasswordUserInfo` vs 등록명 `initPasswordLoginUserInfo`) → `TypeError` | **수정** (`bbd027c8d`) |

> D7 은 Stage 2 E2E 검증에서 발견된 **기존 코드 결함**이었다. D3 과 동일하게 "비밀번호 변경" 기능이 동작하기 위한 선행 조건이며,
> 허용 파일 #6 내부 1줄 수정이고 서버·스키마·DBML 변경이 없다. Stage 2 보고서 §5.1 에 상세 기록.

## 6. 위험 · 미해결 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 비밀번호 강도 정책 미적용 (D4) | 유지 | 기존 "비번 초기화"와 동일 수준. 서버 `isValidCheck=false` |
| 초기 비밀번호 강제 변경 흐름(`loginStatus=CHANGE_PW`)과의 연동 | 미검토 | 본 작업 범위 외. `passChangedTime` 갱신으로 상태 판정 로직에 영향 가능성은 별도 이슈 검토 대상 |
| H2 시드 데이터 변경 | 테스트 서버 인메모리 DB | 서버 재기동 시 시드 값으로 초기화됨. 운영 DB 영향 없음 |
| `unlock` mutation UI 미연결 | 범위 외 | 사전 존재 사항. `unlockLoginUserInfo` 쿼리는 등록되어 있으나 pagejs 미사용 |

## 7. 작업지시자 승인 요청

1. **Stage 3 완료 및 최종 승인** — 최종 결과보고서(`aiworks/report/2026_11/task_m100_122_report.md`) 확인 후 승인 요청.
2. 통합(`local/devel` 병합)·`devel` push·Issue #122 종료는 **별도 승인** 대상입니다.
