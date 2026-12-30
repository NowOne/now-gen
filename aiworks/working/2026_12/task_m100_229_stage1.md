# #229 Stage 1 완료보고 — 테스트 레코드 정합화

## 1. 식별·승인·범위

- GitHub NowOne/now-msa#229 / V1.0.0·m100 / local/task229.
- 기준 b06c2837351eb806ee95a74944e84acc10ab7fbf, cwd /Users/nowone/nowworks/wt/task229/now-msa.
- 수행계획 v1·구현계획 v1 및 Stage1 수정·검증·보고·커밋은 사용자 `승인`으로 승인됨. 후속 `Stage1완료및Stage2가이드Javadoc수정검증보고커밋승인?` 요청에도 사용자 `승인`으로 Stage1 완료 및 Stage2 착수가 승인되었다. INTERACTIVE이며 Stage2 완료·Stage3 착수·최종·통합 승인은 별도 대기다.
- 수정은 JaspytLegacyCompatibilityTest.java 및 JaspytStringEncryptorTest.java 2개뿐이다. 제품 로직·의존성·이름·운영 데이터 변경 없음.

## 2. 수정·검토

- Legacy AES/SunJCE·ARIA/명시적 BC 2건을 유지하고 반환 레코드의 정확한 두 HEX 필드·IV16을 검사한다.
- 실제 레코드 IV와 합성 키로 독립 JCA 기대 암호문을 계산하여 정확 비교하고, 독립 JCA 레코드의 새 reader 복원 및 JCA의 제품 암호문 복호화를 유지했다.
- cleanup mock에 등록 IV와 별개인 유효 writeIV를 설정하고 소거 전 기대 HEX를 확정했다. 정확한 ciphertext:IV 입력/출력과 writeIV 소거 assertion을 추가하고 기존 성공/실패 예외 동일성·키/IV/메시지/결과 정리를 보존했다.
- 부모가 diff와 JUnit을 검사했고 Oracle 읽기 전용 리뷰에서 확정 결함·assertion 약화·제품 변경이 없음을 확인했다. ARIA는 BC JCA/lightweight 경로 교차검증이며 독립 엔진 검증으로 확대하지 않는다.

## 3. 검증 명령·증거

로그 root: now-cm/now-cm-crypto-jasypt/build/reports/task229/.

1. 구현계획 §6의 Jasypt/BC 지정 클래스·포맷 검사 task graph dry-run: exit0(preflight-dry-run.log),GenTest/서버 task 없음.
2. 아래 두 테스트 절대 파일 한정 formatter: exit0(stage1-scoped-format.log). Apply SKIPPED여도 spotlessJava IDE hook이 실제 지정 파일을 처리했다.

```bash
./gradlew --console=plain :now-cm:now-cm-crypto-jasypt:spotlessJavaApply '-PspotlessIdeHook=/Users/nowone/nowworks/wt/task229/now-msa/now-cm/now-cm-crypto-jasypt/src/test/java/com/nowone/cm/crypto/jaspyt/JaspytLegacyCompatibilityTest.java,/Users/nowone/nowworks/wt/task229/now-msa/now-cm/now-cm-crypto-jasypt/src/test/java/com/nowone/cm/crypto/jaspyt/JaspytStringEncryptorTest.java'
./gradlew --console=plain :now-cm:now-cm-crypto-jasypt:test --tests com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest --tests com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest
```

테스트 exit0(stage1-tests.log), 실제 실행8개: Legacy2/String6,failures/errors/skips0. 각 호출은 pipefail+tee로 종료 코드를 보존했다. JUnit은 해당 모듈 build/test-results/test/TEST-com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest.xml 및 JaspytStringEncryptorTest.xml에 있다.

기존 원본8개 중3실패 로그는 원본 build/reports/task228-integration/jasypt-integration-tests.log에서 재사용했다. 이번 Worktree에서 원래 실패를 재현했다고 주장하지 않는다. 이번 수정·검증에서 신규 실패 없음.

부모 GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update . exit0(stage1-graphify.log):44730nodes107824edges2223communities. graph.json/GRAPH_REPORT.md와 승인된ignoredmetadata를 생성했고HTML/wiki없음을검사했다. SQL17파일parser부재·180파일부분구문추출·236무심볼경고는그래프완전성한계로남으며의존성추가없음.

## 4. 미실행·다음 승인

전체 모듈 포맷 검사, BC 실제 회귀, Stage2 가이드/Javadoc,Stage3 정착 상태 검증,루트전체build/test,GenTest,관리자서버,운영자료 접근은 미실행이다. 포맷검사와 BC회귀를 통과한 것으로 보고하지 않는다.

부모가 diff·JUnit8개·Oracle리뷰·Graphify/output범위·stageddiff 검토를 완료하고 이 보고와 해당 두 테스트 및 계획/TODO checkpoint를 Stage1커밋 379d53f50에 포함했다(exit0, 이후 git status --porcelain 출력 없음). 사용자는 Stage1 완료 및 Stage2 가이드/Javadoc 수정·검증·보고·커밋 착수에 `승인`했다. Stage2 완료·Stage3 착수는 별도 승인 대기이며 #228 push/Issue종료보류는 유지한다.
