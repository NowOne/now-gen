# #277 독립 검증

## 검증 1회차 · FINAL

- 원본 [#277](https://github.com/NowOne/now-msa/issues/277), Full HIGH Batch
- 기준 `6acb5d78ca6b9c9f92253f4a2db630be210215e1`, 검증자 `/root/verify277`, 구현 미참여
- 검증 HEAD 3167231fff36ff76d725d29089464924a7db87f5 · 트리 2cf5790464d4e755ce5bb95ccb9a783455021f7f
- 판정 FAIL

복직 이력을 되돌려 업무 사용자가 휴직 상태가 되는 경우, 복원 트랜잭션에서 실제 접속 만료가 수행되지 않았다. 두 브라우저의 후속 요청 전 다시 복직되면 활성 접속과 기존 인증이 남을 수 있다. 또한 기존의 `expired_yn=NULL` 행을 만료 조건에서 누락했다.

후보 일치와 `git diff --check`는 통과했다. 독립 실행 검사는 범위 확대 승인 대기로 보류했다. 이후 주관자가 실제 H2에서 두 결함을 각각 재현했다.

## 검증 2회차 · FINAL

- 검증 HEAD fbf04eb13235ca4c26211dbb98355df0b05be6aa · 트리 7c081dbacec39ed223395be8ab0848d663386434
- 판정 PASS
- 기준 `6acb5d78ca6b9c9f92253f4a2db630be210215e1`, 검증자 `/root/verify277`, 구현 미참여. 검증 전후 HEAD·트리와 작업 파일·인덱스가 일치했다. 후보는 38파일·4커밋이고 `git diff --check`를 통과했다.

검증자가 HR 복원 커밋과 롤백, 기존 빈 만료 표시, 회사 이동 시 이전 회사 접속의 만료 범위를 원본 코드와 H2 단언에서 확인했다. 별도 복사한 두 JAR를 `python3 -B scripts/check-hr-minimal-server.py <jar> --edition <edition>`으로 검증해 각각 종료 0을 확인했다. 같은 복사본에서 Chrome 두 독립 컨텍스트로 현재·전체 로그아웃과 퇴직 후 후속 요청·재로그인 차단을 재검증했다. 문서 224페이지와 5,438링크의 검사 오류는 0건이었다.

아래 독립 집중 검사는 종료 0이며 8개 테스트 클래스 82건이 통과했다. 실패·오류·생략은 0건이다.

```bash
TMPDIR=/private/tmp ./gradlew --offline --console=plain -x :now-cm:now-cm-webui:minifyJS \
  :now-login:now-login-inter-default:test --tests '*LoginSessionExpirationTest' --rerun \
  :now-inter:common-impl:test --tests '*HrLoginAccessTest' --rerun \
  :now-hr:now-hr-service-default:test --tests '*HrUserEventListenerTest' --tests '*HrUserRollbackFailureTest' --rerun \
  :now-mvc-server:now-admin-mvc-server:test --tests '*SnsSignupTransactionTest' \
  --tests '*RegisteredEventListenerRollbackTest' --tests '*SecurityConfigAuthorizationTest' \
  --tests '*SnsCallbackSecurityTest' --rerun
```
