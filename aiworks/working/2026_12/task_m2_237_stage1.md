# #237 Stage 1 — OIDC 검증 경계

- Issue: https://github.com/NowOne/now-msa/issues/237 / V1.0.0(m2).
- 브랜치: `local/task237`, Worktree: `D:\now_works\wt\task237\now-msa`.
- 상태: STAGE_REVIEW_PENDING / BATCH. 사용자 `모든 승인. 마지막까지 진행해.`에 따른 Stage 1~5 사전 승인. 최종 결과·통합·원격 작업은 별도다.
- 현재 단계 커밋: 아래 정착 검증 완료 후 생성한다. 실제 해시는 커밋 성공 후 WSM/후속 보고에 기록한다.

## 변경

- OIDC ID Token을 SignedJWT로 제한하고 공급자 메타데이터와 설정의 알고리즘 교집합, Nimbus 서명·issuer·audience·만료·필수 nonce·비어 있지 않은 subject를 검증한다.
- 생성자의 가상 init 호출을 제거하고 설정 완료 후 지연 초기화한다.
- SnsAuthOptions 및 기존 OIDC 생성자 options 오버로드·공개 계약 설명.
- 로컬 HTTP/실 RSA·EC 서명 기반 테스트와 테스트 로깅 의존성.
- 기존 protected 검증 확장 훅의 추가 거부 정책을 보존하면서 기본 검증은 우회하지 못하도록 리뷰 수리를 완료했다.

## 검증 이력

로그 루트: `C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stage1\`.
공통 실행 파일은 `.\gradlew.bat`, 옵션은 `--offline --console=plain`이다.

| 명령/검사 | 결과·증거 |
|---|---|
| `:now-cm:now-cm-sns:compileJava :now-cm:now-cm-sns:test` | baseline 종료 코드 0, test NO-SOURCE, `baseline.log` |
| 첫 개발 테스트 | LoggerFactory 미제공 런타임 실패, `tdd-red.log`. 제품 결함 red로 세지 않음 |
| baseline compileJava 제외 PlainJWT 테스트 | 의도된 결함 red 종료 코드 1, `tdd-baseline-red.log` |
| 최초 수정 후 tracer 테스트 | 종료 코드 0, `tdd-green.log` |
| `:now-cm:now-cm-sns:test --tests com.nowone.cm.sns.service.abst.OidcTokenValidationTest` | 최초 focused 종료 코드 0·20건 failure/error/skip 0, `focused-final.log`·동명 XML. 부모가 원문/건수 확인 |
| `:now-cm:now-cm-sns:spotlessCheck` | 최초 종료 코드 0, `spotless-final.log` |
| 훅 회귀 테스트 2개 | 의도된 strict override 미호출 red 종료 코드 1, `review-hook-red.log` |
| 리뷰 수정 이후 동일 focused 명령 | 종료 코드 0, **22건 failure/error/skip 0**, `review-hook-focused-final.log`·`review-hook-TEST-com.nowone.cm.sns.service.abst.OidcTokenValidationTest.xml`. 부모 원문/건수 확인 |
| 리뷰 수정 이후 `:now-cm:now-cm-sns:spotlessCheck` | 종료 코드 0, `review-hook-spotless-final.log` |
| `git diff --check` | 종료 코드 0. 기존 CRLF 변환 경고 있음 |
| Graphify | HTML 없이 Worktree snapshot 기반 update 배경 실행 중. 원본 snapshot의 built_at_commit은 8a2ebff이며 현 baseline보다 오래됨. 갱신 가능 여부·최종 소스 유효성은 후속 단계/최종 보고에서 확인한다. 성공으로 세지 않음 |

Skill: Java standards·TDD(담당), verification-planning·Hyper-Waterfall/Skill Router(부모), Oracle 읽기 보안/호환 리뷰. Graphify는 부모만 실행한다.

## 리뷰·한계

- Oracle이 protected validateTokenSign override 호출 의미 누락을 발견했다. 같은 담당자가 private 필수 검증 후 기존 훅 호출 및 no-op/strict override 회귀를 반영했다. 부모가 실제 호출 순서·테스트 XML·로그를 확인했다. 최종 gate 신규 테스트 실패 0건이다.
- Microsoft 검증 tenant 정책은 Stage 2, 전체 전송/키 회전/결과/민감 로그는 Stage 3 대상이다.
- 실제 공급자 로그인·운영 설정·원격 저장소·브라우저 동작은 검증하지 않았다.
- 기존 Gradle native-access/deprecation 및 RemoteJWKSet deprecated 경고가 있다.
- 단계 검증·범위 검토 완료. 사전 일괄 승인에 따라 로컬 단계 커밋 후 Stage 2로 진행 가능하다. Graphify 배경 결과는 아직 미확정이며 최신 코드의 최종 그래프 증거로 재사용하지 않는다.
