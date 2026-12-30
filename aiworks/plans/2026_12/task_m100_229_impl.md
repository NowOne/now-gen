---
provider: github
project: NowOne/now-msa
issue: 229
milestone: m100
branch: local/task229
version: 1
mode: INTERACTIVE
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
task_plan: aiworks/plans/2026_12/task_m100_229.md
task_plan_version: 1
task_plan_approval: APPROVED
source_change_approval: APPROVED
---

# #229 Jasypt 레코드 계약 구현계획서 v1

## 1. 승인·작업 경계

- GitHub NowOne/now-msa#229 / V1.0.0·m100 / local/task229.
- Worktree /Users/nowone/nowworks/wt/task229/now-msa.
- 기준 b06c2837351eb806ee95a74944e84acc10ab7fbf(local/devel).
- 사용자가 수행계획 v1 승인 요청에 `승인`으로 응답했고, 이어 구현계획과 Stage 1 수정·검증·보고·커밋 승인 요청에도 `승인`으로 응답했다. 구현계획 v1 및 Stage 1만 승인 완료이며 Stage 2/3·최종·통합 승인은 아직 없다.
- 현재 IMPL_PLAN_APPROVED / INTERACTIVE, Stage 1 착수 승인 완료. 승인된 Stage 1만 수행하며 단계 완료 후 사용자 승인 없이 다음 Stage를 시작하지 않는다.
- 기존 저장 raw HEX 호환은 보장하지 않지만 제품 decrypt 폴백 삭제·실제 데이터 접근·삭제·재암호화는 하지 않는다.

## 2. 허용 파일·담당 책임

수행계획 §5의 목록을 그대로 따른다. 제품 실행 로직·공개 API·의존성·버전·Gradle·테스트 이름·패키지·파일 위치는 변경하지 않는다.

| Stage | 편집 대상 | 역할 |
|---|---|---|
| 1 | JaspytLegacyCompatibilityTest.java, JaspytStringEncryptorTest.java | 구현 담당자가 두 테스트와 focused 검증, 부모가 범위·로그·JUnit·보고·단계 커밋 검사 |
| 2 | docs/manual/security/jasypt.md, JasyptStringEncryptor.java | 부모 소유의 가이드 내용을 실제 계약으로 정정; Java는 Javadoc·포맷만, 실행 토큰 동일성 검사 |
| 3 | 단계·최종 보고 및 TODO·WSM | 정착 상태 회귀·포맷·Graphify·리뷰; 제품과 테스트의 추가 변경은 계획하지 않음 |

Java 경로는 수행계획 §5의 정확한 경로를 사용한다. 각 Stage 보고는 aiworks/working/2026_12/task_m100_229_stage{N}.md, 최종 보고는 aiworks/report/2026_12/task_m100_229_report.md다. WSM은 ignored 상태로 유지한다. 같은 파일을 동시에 수정하지 않는다.

## 3. Stage 1 — 테스트 2개 정합화

### 3.1 JaspytLegacyCompatibilityTest

기존 AES-CBC/SunJCE 및 ARIA-CBC/명시적 BC Provider의 두 테스트·합성 키 fixture를 유지한다. 전역 Provider 등록은 하지 않는다.

assertJcaCompatibility 순서:

1. 합성 키와 UTF-8 평문을 준비하고 어댑터 encrypt를 호출한다.
2. 반환 문자열을 split(":", -1)로 분리하여 필드가 정확히 2개이며 양쪽이 비어 있지 않은 짝수 길이 HEX인지 assertion한다.
3. IV 필드를 디코딩하고 CBC의 정확한 16바이트를 assertion한다. 등록 IV로 기대 암호문을 미리 계산하지 않는다.
4. 레코드에서 추출한 IV와 합성 raw 키로 JCA Cipher를 초기화하고 동일 평문을 암호화하여 ciphertext 필드와 바이트 단위로 비교한다.
5. 독립 JCA 암호문과 실제 IV를 HEX 레코드로 조립하여 새 어댑터 인스턴스로 복호화하고 원문과 비교한다. 원시 HEX만 reader에 넘기지 않는다.
6. JCA Cipher로 실제 ciphertext를 복호화하여 UTF-8 원문 바이트와 비교한다.
7. 테스트 소유 평문·키·실제 IV·기대/실제 암호문·JCA 복원 배열을 finally에서 소거하고 SyntheticStaticKey.clear의 원본·발급 사본 정리를 유지한다.

기대 ciphertext를 제품 메서드로 생성하지 않는다. 레코드 구조 assertion은 제품 출력 검증이며 운영 입력 파서 정책을 새로 만드는 것이 아니다. 난수값 자체나 두 암호문의 우연한 차이에 의존하는 assertion은 추가하지 않는다. 테스트명 Legacy는 유지하되 현재 레코드의 JCA 대조임을 주석으로 명확히 한다.

### 3.2 JaspytStringEncryptorTest

실제 BC를 사용하는 Unicode·빈 평문 roundtrip과 잘못된 입력·잘못된 기대값 대조군을 유지한다. roundtrip에서 출력의 두 HEX 필드와 IV 길이를 함께 검사할 수 있다.

assertCleanup의 변경:

- 등록 키 fixture와 별개로 16바이트의 유효한 합성 쓰기 IV를 테스트가 소유한다.
- 암호화 분기에서 cryptoService.getRandomByte(16)가 해당 배열을 반환하도록 stub한다. 전용 fixture이므로 호출 간 전역 상태는 없다.
- 제품 호출 전에 expectedIvHex를 계산한다. 제품 finally가 배열을 소거한 뒤에 기대값을 계산하지 않는다.
- 성공 encrypt의 정확한 기대값은 "4142:" + expectedIvHex다. "4142:null"이나 빈 IV를 허용하지 않는다.
- 성공·실패 decrypt는 "4142:" + expectedIvHex를 입력하여 새 레코드 경로를 사용한다. 암호화·복호화의 검증 의미를 바꾸지 않는다.
- success/failure의 기존 ArgumentCaptor<CryptoParam>, 원인 동일성, 키32/IV16/평문·암호문/결과 배열 소거 assertion을 유지한다.
- 암호화에서 전달한 쓰기 IV 배열이 사용 후 소거되는지도 확인한다. 테스트 소유 배열은 assertion 실패와 무관하게 finally에서 소거한다.
- decrypt는 난수 IV를 생성할 필요가 없으며 불필요한 랜덤 stub·호출 보장을 추가하지 않는다.

mock의 0x41/0x42 결과는 메모리 정리 seam용이며 실제 AES ciphertext의 근거로 해석하지 않는다. 암호 정확성은 별도 JCA 대조와 실제 BC roundtrip이 담당한다.

### 3.3 Stage 1 검증·완료

- 원본의 기존 red 증거(8개 중3실패)를 재사용한다. 새 Worktree에서 기존 실패를 재현한 것처럼 보고하지 않는다.
- 수정 후 동일 두 클래스를 실행하여 8개 이상, 실패·오류·skip 0인지 확인한다.
- assertion 삭제·약화·skip·테스트 개수 감소 없이 차이를 검토한다.
- 한국어 설명 주석·명시적 Java 타입·기존 Palantir 스타일을 적용한다. var는 사용하지 않는다.
- 소스 변경 후 Graphify 갱신, Stage 1 보고와 해당 테스트를 같은 커밋에 포함하고 사용자 승인을 요청한다.

## 4. Stage 2 — 가이드·Javadoc 정정

가이드는 존재하는 com.nowone.cm.crypto.jasypt.impl.JasyptStringEncryptor 기준으로 정정한다. 삭제된 AuthenticatedJaspytStringEncryptor의 클래스·메서드·수명 계약을 현재 보장처럼 남기지 않는다.

정정할 내용:

1. 적용 범위는 현 ciphertext:IV 어댑터 및 기존 저장 호환 제외다. 과거 raw HEX 런타임 불변 문구를 제거한다.
2. Bean 예시는 주입받은 CryptoService cryptoService와 StaticKey staticKey로 new JasyptStringEncryptor(cryptoService, staticKey)를 반환한다. 실제 존재하지 않는 close/destroyMethod="close"/AutoCloseable 예시는 제거한다.
3. StaticKey 원본의 외부 공급·getter 사본·비밀 비출력 원칙은 유지하되 어댑터가 키/알고리즘을 생성 시 스냅샷으로 고정한다는 삭제된 클래스의 보증은 제거한다.
4. HEX ciphertext:IV, 모드별 IV, CBC 비인증/GCM AEAD를 구분한다. 모든 모드의 raw HEX 읽기 거부·정규화된 고정 무원인 예외·fail-closed 재시도 제한을 현재 어댑터 보증으로 주장하지 않는다.
5. 로그 비밀 제거·close 후 거부·Starter 조합 검증 등 과거 전용 어댑터의 결과는 과거 검증 맥락으로만 인용하고 현 클래스의 검증으로 확대하지 않는다.
6. Starter 버전은 실제 프로젝트의 관리 좌표와 과거 #224 검증 좌표를 구분한다. 이번 작업에서 Boot/Starter 소비 통합을 새로 실행하지 않았다면 검증됐다고 쓰지 않는다. 의존성 버전은 변경하지 않는다.
7. 실제 운영 암호문·설정 파일·Bean 조합을 자동 전환하거나 마이그레이션하지 않는다. 예시는 합성 자리표시자만 사용한다.

JasyptStringEncryptor.java는 클래스 Javadoc의 raw HEX·등록 IV·런타임 불변 설명만 현 계약으로 정정하고 기능 변경 없는 Palantir 포맷을 적용한다. 생성자·암복호화·finally 로직의 실행 토큰은 기준과 같아야 한다. 소스 주석 변경 후 Graphify를 갱신한다.

가이드 내용은 부모가 소유하며 문서 변경은 같은 담당 세션에서 유지한다. 범위 밖 매뉴얼의 오류를 발견해도 이번 수정 범위를 자동 확대하지 않는다.

## 5. Stage 3 — 회귀·정착 상태 검토

- Jasypt 두 클래스와 BC의 StaticKeyCryptorIvContractTest/StaticKeyCryptorDelimiterContractTest만 focused 실행한다.
- 해당 BC 클래스 파일의 실제 경로는 now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/ 아래임을 확인했다. 새 Worktree 기준선 실행은 아직 하지 않았다.
- 제품 로직을 바꾸지 않았어도 테스트 기대값이 핵심 IV·구분자 계약과 충돌하지 않는지 검증한다. BC 회귀 실패가 나면 원인과 원래 기준선을 확인하고 범위 밖 제품 수리를 하지 않는다.
- 대상 모듈 포맷 검사, 전체 diff·문서와 실제 클래스 일치·키/데이터 미접촉·Graphify 출력 범위를 검토한다.
- 같은 정착 상태의 유효한 실행 증거를 재사용하고 불필요하게 전체 suite를 반복하지 않는다.
- Stage 3 보고·커밋 및 최종 보고·TODO 갱신 후 최종 승인을 요청한다. #228 push/종료는 별도 통합 검증과 기존 승인 범위를 확인한 뒤에만 재개한다.

## 6. 승인 후 실행할 명령

모든 명령 cwd는 /Users/nowone/nowworks/wt/task229/now-msa다. 이번 구현계획 작성에서는 아래 명령을 실행하지 않았다.

사전 확인: pwd, git branch --show-current, git rev-parse HEAD, git status --short, java -version. 기존 계획·TODO·ignored WSM 외 사용자 변경이 있으면 충돌 여부를 확인한다.

생성·외부 작업 제외 확인:
```bash
./gradlew --console=plain :now-cm:now-cm-crypto-jasypt:test --tests com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest --tests com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest :now-cm:now-cm-crypto-bc:test --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest :now-cm:now-cm-crypto-jasypt:spotlessJavaCheck --dry-run
```
실제 test는 Jasypt/BC의 지정 클래스만 허용한다. GenTest·now-cm-gen:test·관리자 서버·루트 전체 test/build는 실행하지 않는다.

Stage 1·2 대상 Jasypt:
```bash
./gradlew --console=plain :now-cm:now-cm-crypto-jasypt:test --tests com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest --tests com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest
```

Stage 3 정착 상태 focused 검증:
```bash
./gradlew --console=plain :now-cm:now-cm-crypto-jasypt:test --tests com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest --tests com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest :now-cm:now-cm-crypto-bc:test --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
```

전체 대상 모듈 포맷 검사는 파일 한정 property 없이 실행한다.
```bash
./gradlew --console=plain :now-cm:now-cm-crypto-jasypt:spotlessJavaCheck
```

쓰기 포맷은 해당 Stage에서 승인된 Java 절대 파일 목록에만 적용한다.
```bash
./gradlew --console=plain :now-cm:now-cm-crypto-jasypt:spotlessJavaApply "-PspotlessIdeHook=<해당 Stage 허용 Java 절대 경로들을 쉼표로 연결>"
```
이 줄은 scope 전달 규약이며 실제 실행 시 placeholder가 아닌 정확한 경로를 로그에 기록한다. 전체 spotlessApply·수동 Formatter 런처·프로젝트 설정 변경은 하지 않는다.

소스·주석 변경 후:
```bash
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
git diff --check
git status --short
git diff --name-only
git ls-files --others --exclude-standard
```
Graphify는 ignored graphify-out/의 필수 메타데이터·캐시·잠금·임시 출력만 허용하고 HTML·wiki·강제 추적을 금지한다. 도구 정상 임시 파일 교체는 작업 소스의 삭제·이동과 구분한다. 소스 변경 없는 문서 전용 정리 때문에 유효 그래프를 불필요하게 재생성하지 않는다.

## 7. 검증 증거·실패 처리

- 테스트 실행 담당자가 exact 명령·cwd·exit·로그·JUnit 클래스별 건수/실패/오류/skip 및 실제 실행/UP-TO-DATE/FROM-CACHE를 보고한다. 부모가 모든 writer 정리 후 아티팩트·최종 범위와 staged diff를 검토한다.
- 로그는 ignored now-cm/now-cm-crypto-jasypt/build/reports/task229/ 하위, JUnit은 각 모듈 build/test-results/test/TEST-<FQCN>.xml에 남긴다. 결과가 덮어써지기 전에 실행별 집계를 보고서에 기록한다.
- filtered test의 원본 실패는 이미 존재한다. 승인된 Stage 안의 테스트 수정·재검증은 INTERACTIVE 절차로 수행하며, 실패를 숨기거나 green으로 보고하지 않는다.
- 새로운 제품 결함·허용 목록 밖 파일·미결 설계·사용자 변경 충돌·외부 변경 필요 시 멈추고 영향·수정안을 보고하여 재승인받는다.
- 실제 운영 키·평문·암호문을 명령·로그·테스트·문서에 사용하지 않는다. 합성 자료도 필요 이상 출력하지 않는다.

## 8. 보고·커밋·롤백

- 각 Stage 소스·해당 보고서를 같은 local/task229 커밋에 포함한다. Stage 1에는 승인 계획·TODO checkpoint를 함께 포함할 수 있다.
- Stage 1 완료 승인 → Stage 2, Stage 2 완료 승인 → Stage 3 순서다. 테스트 통과는 Stage 승인이나 최종 승인이 아니다.
- 마지막에 최종 보고·TODO를 타스크 브랜치에 커밋하고 최종 승인을 요청한다.
- 롤백 단위는 Stage 커밋이다. 실제 revert/파일 복원/삭제는 별도 명시 승인 후 수행한다. 원본·다른 Worktree·사용자 변경을 파괴적으로 정리하지 않는다.
- 이번 작업은 Batch가 아니며 임의 실행 시간 제한·자동 승인·예산을 설정하지 않는다.

## 9. 현재 승인 요청

사용자가 `승인`으로 응답하여 이 구현계획 v1 및 Stage 1의 테스트 두 파일 수정·focused 검증·허용 파일 한정 포맷·Graphify·해당 보고와 단계 커밋 승인이 완료되었다. Stage 1 완료 승인은 아직 아니며 Stage 2/3은 각 선행 Stage 완료 후 별도 승인을 요청한다. 최종·통합·push·Issue 종료는 별도 게이트를 유지한다.
