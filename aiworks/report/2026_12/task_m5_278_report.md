# #278 기기별 접속 및 세션 수명 통합 결과

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

2026-12-18 작업지시자는 `login_verify`의 자동 갱신 정책과 기기별 접속 테스트를 최종 승인하고 `local/devel` 반영, 통합 검사 통과 후 공식 [#278](https://github.com/NowOne/now-msa/issues/278) 본문·코멘트 정리 및 종료를 지시했다.

- 이전 #278 구현의 원복 `f22bc8e87` 이후 로그인 경로를 사용자와 함께 점진적으로 재작성했다. 승인 작업 브랜치 `afb4961a0`, 최신 통합 기준 `a614cf8c9`(#326 포함), 병합 `a3c10c5a4`, Java 포맷 정리 `8c4ef1175`, 두 회사의 독립 스키마 한도 시험 보완 `3390444ca`.
- 검증 후보 `3390444ca00f1944f3ec3d81f14394a5aee1a4a5`, 트리 `9ef9c86e30465d07396bca91e7102280f03dbe9c`. 작업 브랜치의 코드와 수락 조건을 병합했으며 포맷 정리 및 회사별 실제 스키마 회귀 시험을 추가했다. 기존 사용자 now-js 문서 및 보고서 작업을 보존했다.

## 승인된 정책과 수락 결과

| 조건 | 검증 결과 |
| --- | --- |
| REQ-020.1 | 회사·계정·기기별 `login.duplicate.count.<device>` 우선/공통값 대체, USER/ADMIN 합산, WEB·MOBILE 경계, 0 거절, LOGOUT·EXCEPTION 정책, 회사 스키마의 동일 키 1/2 한도 격리 PASS. |
| REQ-020.2 | 특정 SID 종료 및 후속 검증 거부, 다른 기기와 회사의 접속·집계 유지 PASS. |
| REQ-021.1 | Client 설정과 공유 설정 우선순위, 요청 후 60초 기준 `nextExpiredTime` 자동 갱신, `maxExpiredTime` 상한 PASS. |
| REQ-021.2 | 자동 요청에 동일한 자동 갱신 정책을 적용하며 유휴·최대 만료 후 검증 거부와 DB 접속 종료 PASS. |

두 로그인 경로는 SID를 `CmParam.SID`로 세션에 직접 저장하고 같은 HTTP 세션의 이전 SID를 종료한다. `BrowserLoginSessions`는 기존 인증 실패 핸들러·보안 설정·세션 종료 리스너에 기능을 이전했다. 모바일 정책과 개별 기기 종료는 공통 서비스 호출 및 후속 검증으로 확인하는 승인 범위를 적용했다. ID 소유 회사 변경과 인증 시점의 경합 및 별도 SNS 컨텍스트 선택은 후속 검토 범위이며 승인된 정상 로그인 경로의 회사별 설정 격리 시험은 통과했다.

## 통합 검사 결과

- [독립 검증](../../working/2026_12/task_m5_278_verify.md) 31/31 PASS, 실패·오류·생략 0. 검증 후보 및 트리 고정.
- 전체 도메인 qualityFull 1,115/1,115 PASS, 실패·오류·생략 0 (`aiworks/quiality/2026-12-18/gate/17-06-24_all_qualityFull/summary.json`). `qualityArchitecture` PASS.
- 관리자 전체 시험 229건 중 225건 통과, 실패·오류 0. 환경 선택 브라우저·JAR 시험 4건 생략(CompanyBrowserTest, A2uiBrowserTest, NowBrowserTest, NowJsViteJarTest). `now-admin-mvc-server/build/test-results/test`, `/private/tmp/now-278-final-integration-admin.log`.
- 최소·관리자 실행 JAR 빌드 및 `scripts/check-hr-minimal-server.py` HTTP 회귀 PASS, 기본 로그인·독립 계정·HR 조회·접근 거부 10종·현재/전체 로그아웃·퇴직 접속 차단 확인.
- 문서 검사 오류 0, `git diff --check` PASS, Graphify 운영 코드 갱신 완료. 추가 회사별 검증은 테스트 변경만 포함한다.
- 소스 생성 실행 및 원격 브랜치 push 없음. 승인된 범위의 통합 검증 PASS.

## 공식 이슈 종료

- 공식 이슈 [#278](https://github.com/NowOne/now-msa/issues/278) 상태 CLOSED / COMPLETED. 네 수락 조건의 완료 체크와 통합 근거 본문, [최종 통합 코멘트](https://github.com/NowOne/now-msa/issues/278#issuecomment-7834518629)를 재조회하여 작성 내용과 일치함을 확인했다. 기존 코멘트는 당시의 변경 이력으로 보존했다.
