---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m5_277.md §2'
  budget:
    max_minutes: 120
    max_files: 40
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #277 연동된 접속 기록과 인증 세션 종료

[공식 이슈](https://github.com/NowOne/now-msa/issues/277) · Full HIGH · Batch. 선행 #276의 HR 원본 인증 기준을 유지한다. 기준은 `6acb5d78c`이다. 작업지시자가 범위와 Batch, 적극 실행 120분·35파일·6커밋 예산을 승인했다. 첫 독립 검토 후 HR 복원 처리와 회귀 범위 확대 및 파일 한도 40개를 승인했다. 시간과 커밋 예산은 유지한다.

## 1. 수락 조건과 순서

1. 로그인 접속 행의 만료 전환을 한 번만 적용한다. 실제 사용자 OID의 집계를 갱신한다.
2. 관리자 서버 인증 세션에 접속 행을 연결한다. 현재 로그아웃과 CSRF 검증을 받는 POST 전체 로그아웃을 구분한다. HR 사용 불가 및 계정 비활성 전환에서 관련 행을 만료한다. 후속 보호 요청에서 만료된 인증 세션을 폐기한다.
3. 최소·관리자 서버를 두 독립 HTTP 쿠키 저장소로 시험한다. 수락 조건 019.1·019.2·096.1·096.2, 접속 기록, 중복 만료, 기존 로그인·회사 구분을 확인한다. #278의 기기별 한도와 세션 시간 정책은 기존 실행 서버 설정을 따른다.

## 2. 허용 파일

- 작업 문서 `aiworks/plans/2026_12/task_m5_277.md`, `task_m5_277_impl.md`, 해당 날짜의 할 일, `aiworks/working/2026_12/task_m5_277_stage{1,2,3}.md`, `task_m5_277_verify.md`, `aiworks/report/2026_12/task_m5_277_report.md`, 로컬 Workflow State
- 로그인 접속·계정 변경 경계의 `LoginInfoInterService.java`, `DefaultLoginInfoInterService.java`, `LoginUserInterService.java`, `DefaultLoginUserInterService.java`, `LoginInUserService.java`, `DefaultLoginInUserService.java`, `LoginUserInfoService.java`, `DefaultLoginUserInfoService.java`, `LoginInUserRepository.java`, `LoginInUserJPAdapterRepository.java`, `LoginInUserJPARepository.java`, `LoginUserInfoRepository.java`, `LoginUserInfoJPAdapterRepository.java`, `LoginUserInfoJPARepository.java`, `LoginSessionExpirationTest.java`
- 공통 인증의 `AuthInterService.java`, `DefaultAuthInterService.java`, `HrLoginAccessListener.java`, `HrLoginAccessTest.java`, 신규 `BrowserLoginSessionService.java`
- HR 복원 경로의 `HrUserEventListener.java`, `HrUserEventListenerTest.java`, `HrUserRollbackFailureTest.java`, 실행 서버의 `HrBeanConfig.java`와 `RegisteredEventListenerRollbackTest.java`
- 실행 서버의 `SecurityConfig.java`, 신규 `BrowserLoginSessions.java`, `AdminSecurityTestContext.java`, `SnsSignupTransactionTest.java`
- `scripts/check-hr-minimal-server.py`, `docs/prd/now-msa/STATUS.md`, `docs/modules/now-login.md`

검증 범위는 now-hr, now-login, now-inter, now-mvc-server다. 변경 전 baseline, 세 단계의 stage, 누적 final, 독립 verify와 report를 실행한다. 두 실행 JAR는 루프백·로컬 H2에서 검증하며 운영 데이터와 스키마를 변경하지 않는다.
