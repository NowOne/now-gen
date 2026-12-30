# #229 Jasypt ciphertext:IV 정합화 최종 결과보고

## 현재 결과·승인 상태

기존 저장 raw HEX 호환 보장을 제외하고 새 ciphertext:IV 기준으로 테스트와 설명을 정합화했다. Jasypt8개·IV9개·구분자7개, 합계24건의 유효한 검증 근거가 모두 통과했다. 제품 실행 로직과 실제 데이터는 변경하지 않았다.

승인된 Stage1~3 구현·검증·보고·단계 커밋 완료. Stage3 완료 및 최종 결과 승인 대기다. 부모가 최종 아티팩트·검증 증거·허용 범위 및 Stage3 staged diff 검토를 완료했다. 최종 보고·TODO·Stage3 해시 보완을 포함하는 마지막 문서 커밋은 준비 단계이며 실제 해시는 성공 후 최종 응답과 ignored WSM에 기록한다. 사용자 Stage3 완료·최종 결과·#229 통합·push·Issue 종료 승인은 아직 없다.

## 작업 식별·범위

- GitHub NowOne/now-msa#229 / V1.0.0·m100 / local/task229.
- Worktree /Users/nowone/nowworks/wt/task229/now-msa, 기준 b06c2837351eb806ee95a74944e84acc10ab7fbf.
- 수행계획v1·구현계획v1 및 각 Stage 착수 승인을 근거로 수행했다. INTERACTIVE이며 자동 Stage 완료 승인은 없다.
- 테스트2개를 실제 레코드 IV 기반 독립 JCA 비교·양방향 복원·올바른 IV mock·배열 정리 계약에 맞췄다. 8개 기존 테스트와 assertion을 삭제·약화·skip하지 않았다.
- 가이드와 JasyptStringEncryptor Javadoc을 실제 공개 클래스·기본 출력·CBC 비인증/GCM 구분·현 오류/수명 한계에 맞췄다.
- 실행 토큰 동일 검사로 제품 로직·생성자·암복호화·finally 동작을 보존했다. 버전·의존성·Gradle·이름·운영 키·암호문·데이터 삭제/변환은 변경하지 않았다.
- 기존 decrypt 폴백은 삭제하지 않았으며 운영 레거시 저장 호환성을 보장한다고 주장하지 않는다.

## 원인·해결

기존3개 실패는 ciphertext:IV 전체를 순수 HEX로 파싱하고 등록 IV로 기대 암호문을 계산하던 테스트2건과, 유효 IV가 없는 mock으로 4142:null이 나오던 정리 fixture1건이었다.

추출한 실제 IV로 독립 JCA ciphertext를 계산·대조하고 완전한 레코드를 새 reader로 복원하도록 수정했다. 정리 fixture는 소거 전 기대 IV HEX를 확정하고 정확한 레코드를 검사하며 기존 성공/실패 배열 정리와 예외 객체 동일성을 유지했다. CBC에 인증·무결성 보증을 추가하지 않았다.

## 검증 증거

모든 명령 cwd는 해당 Worktree, 로그 root는 now-cm/now-cm-crypto-jasypt/build/reports/task229/다. exact 명령은 각 Stage 보고에 기록했다.

| 항목 | 실제 결과 | 로그·근거 |
|---|---|---|
| 기존 red baseline | 원본 8개 중3실패, 새 Worktree 재현으로 오인하지 않음 | 원본 build/reports/task228-integration/jasypt-integration-tests.log |
| task graph 안전 확인 | exit0, 생성·서버 test 없음 | preflight-dry-run.log |
| Stage1 Jasypt | 실제8개, 실패/오류/skip0, exit0 | stage1-tests.log |
| Stage2 Jasypt | 실제8개, 실패/오류/skip0, exit0 | stage2-tests.log |
| 실행 토큰 동일성 | exit0, 문자열·문자 리터럴 보존 | stage2-token-identity.log |
| Stage2 모듈 포맷 | 실제 실행 exit0 | stage2-format.log |
| Stage3 focused 검증 | exit0, 신규BC16개+Jasypt재사용8개, 총24개 실패/오류/skip0 | stage3-tests.log, 각 모듈 JUnit XML4개 |
| Stage3 포맷 | exit0, UP-TO-DATE로 Stage2 실제 통과 재사용 | stage3-format.log |
| Graphify | Stage1/2 각각 exit0, HTML/wiki 없음; 정착 후 유효 근거 재사용 | stage1-graphify.log/stage2-graphify.log |

Stage3 현재 JUnit: Legacy2/String6/IV9/Delimiter7. 같은 소스의 유효 결과는 재사용했으며24개 전부를 Stage3에서 새로 실행했다고 주장하지 않는다. 소스 변경 없는 문서 정리로 동일 테스트·그래프를 불필요하게 반복하지 않았다.

## 리뷰·한계·미실행

부모가 source diff·JUnit·토큰 동일 로그·가이드와 실제 구현·허용 범위·Stage3 staged diff 검토를 완료했다. 최종 JUnit4개·로그 exit0·신규16건/재사용8건·포맷 UP-TO-DATE 및 Stage2 실제 실행 근거·소스 정착·Graphify HTML/wiki 부재를 확인했다. Oracle 읽기 전용 Stage1/2 리뷰에서 확정 결함·문서 사실 오류·제품 기능 차이가 없었다. 루트 빌드의 Starter6.0.0 관리값은 부모가 직접 확인했지만 Boot/Starter 소비 통합은 이번 작업에서 새로 실행하지 않았다.

ARIA JCA/lightweight 대조는 BC의 API 경로 교차검증이다. CBC는 인증을 제공하지 않는다. String/Starter캐시/전체 JVM 메모리의 완전 소거나 예외 비밀 제거를 보증하지 않는다. Graphify SQL17개 parser 부재·180개 부분구문·236개 무심볼 경고 및 now-cm/GLOSSARY.md 부재를 기록했다.

루트 전체 build/test·GenTest·관리자 서버·실제 Boot 소비 통합·운영 자료 접근·외부 마이그레이션은 미실행이다. Skills hyper-waterfall/skill-router/diagnosing-bugs/verification-planning과 Java 규칙을 필요한 단계에서 적용했고, 실제 실행과 문서 확인을 구분한다.

## 커밋·다음 승인

- Stage1 379d53f50,Stage2 7d5baf681,Stage3 a01457a6b 모두 exit0 성공.
- 기준 대비 HEAD의 변경 파일10개와 최종 보고1개·ignored WSM1개를 확인하여 고유 변경12개다: 수정 파일4개·계획2개·Stage 보고3개·TODO·최종 보고·ignored WSM. Stage2 이후 소스 변경0이며 제품 실행 로직 변경 없음, 유효24건·포맷·그래프 근거를 유지한다.
- 단계 커밋3개 완료 및 최종 문서 커밋1개 준비로 총4개 예정이다. 예산 상한을 주장하지 않는다.
- 마지막 문서 커밋은 이 최종 보고·TODO·Stage3 해시 보완을 포함한다. 실제 자기 해시는 미리 기재하지 않고 부모 커밋 성공 후 최종 응답과 ignored WSM에 기록한다.
- Stage1/2 완료는 각각 사용자 명시 승인,Stage3 완료·최종 결과는 대기다. Batch·자동 완료 승인은 없다.
- 최종 승인 후 #229를 통합할지 별도 승인을 확인하고 원본 통합 상태에서 필요한 검증을 수행한다. #228의 기존 통합 승인·보류 사유와 #229 권한을 혼동하지 않는다.
- 현재 요청은 Stage3 완료 및 최종 결과 승인이다. 승인 전 merge/push/Issue 종료를 하지 않는다.
