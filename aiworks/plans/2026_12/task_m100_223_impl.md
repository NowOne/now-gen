# 구현계획서 v1 — #223 BC 테스트 신뢰성 및 암호 처리 정리

## 1. 계약·승인 상태

- Issue: [github:NowOne/now-msa#223](https://github.com/NowOne/now-msa/issues/223), `m100`, `local/task223`.
- 작업 공간: `D:/now_works/wt/task223/now-msa`, 기준 HEAD `02610cd14a31403d9f2b553656447df205721707`.
- 수행계획: [v1](task_m100_223.md). 승인 대상 원문 SHA256: `417B5B61219523DD3C0F8F1744CB5B67E2BCF97ECEA010509E3FDB323AD09888`.
- 2026-12-08 KST 사용자 **“batch 모드 승인”**으로 수행계획 v1, 추가 출력 제거 2파일 및 Stage 1~3 사전 일괄 승인을 확인했다.
- 이 문서는 그 범위의 실행 설계다. 현재 `IMPL_PLAN_DRAFTED`, **구현계획·소스 수정·Gradle 검증·Stage 커밋은 승인 대기**다.
- 재조회한 원격 Issue에는 `V1.0.0`(번호 2)이 지정되어 있다. 문서 식별자 `m100`은 사용자 지정이며 에이전트는 원격을 수정하지 않았다. 승인된 수행계획의 과거 조회 기록은 덮어쓰지 않는다.

## 2. 구현 불변식

1. 변경은 수행계획 §5의 20경로 안으로 한정한다. 프로덕션 변경은 BC의 GCM 임시 배열 정리뿐이며 공개·protected 시그니처, 포맷, 패딩·인증·서명 검증은 유지한다.
2. 수동 SSO 검사 외의 테스트는 서버·DB·실제 자격증명을 사용하지 않는다. 수동 SSO도 이번 Batch에서는 실행하지 않는다.
3. 출력 제거는 단순 침묵 처리가 아니다. 정상 원문 일치와 잘못된 결과 거부를 비밀값 없는 단언으로 남긴다. 값·객체 전체를 단언 실패 메시지에 출력하지 않는다.
4. 과거 평가의 3실패·58계약 성공을 현 작업 실행 결과로 쓰지 않는다. 시작 시점에 안전한 지정 9클래스를 새로 실행하여 기준선을 기록한다.
5. fixture의 원인 확인 없이 정상 자료로 치환하여 호환 회귀를 숨기지 않는다. 정상 레거시 자료와 잘못된 자료의 거부 검사를 구분한다. 생성 조건이나 보장할 호환 범위가 불명확하면 실행을 보류한다.
6. 검증 실패를 고치고 계속하는 무인 루프를 만들지 않는다. 승인된 실패 입력 테스트는 `assertThrows` 등으로 정상 종료해야 하며, 검증 명령 자체가 실패하면 즉시 중단한다.

## 3. 파일 소유권·실행 순서

현재 문서와 WSM은 Orchestrator 단일 작성이다. 구현 시 전문 에이전트는 아래 Stage 파일만 소유하며, 다음 Stage에 들어가기 전에 이전 작성자의 diff·검증·보고서·커밋을 모두 대조한다. 같은 파일을 동시 수정하지 않는다.

| Stage | 소스·테스트 쓰기 범위 | 보고 및 검증 소유자 |
|---|---|---|
| 1 | 모듈 `build.gradle`, 기존 테스트 8파일, 신규 `MsgCryptoSsoManualIntegrationTest.java` | 구현 담당: 지정 검사. Orchestrator: HTTP 제외·로그 안전성·범위·커밋 대조 |
| 2 | `LicenseTest.java`, `MsgCryptoServiceTest.java`, `MsgEncryptoTest.java`, 신규 `LegacyMessageFixtureContractTest.java` | 구현 담당: fixture 경로와 지정 회귀. Orchestrator: 생성 근거·정책 불변·증거 대조 |
| 3 | `BouncyCastleCryptoService.java`, 신규 `BouncyCastleGcmBufferCleanupTest.java` | 구현 담당: 소거·성공 반환 검사. 최종 검증 담당: 정착된 코드의 모듈 전체 검사. Orchestrator: 최종 리뷰·범위·보고·커밋 대조 |

모든 Java 테스트 경로는 `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/` 기준이다. 기존 테스트 8파일은 수행계획 §5의 6파일과 승인된 `PortableKeyEncryptorTest.java`, `InitKeyServiceTest.java`다. 단계 보고서·계획·오늘 할 일은 수행계획의 지정 경로만 변경한다. Java는 명시 타입·상세 한국어 설명·기존 이름 유지·Palantir 포맷을 적용한다.

## 4. Stage 1 — HTTP 격리·출력 안전화·단언

### 4.1 기본 실행에서 SSO 제거

- `MsgCryptoServiceTest`의 `test_apiLogin`, `test_tokenByCode`, `test_checkToken` 본문을 새 수동 클래스에 이관하고 기존 파일에서 일반 테스트로 실행되지 않게 한다. 파일 삭제·이동은 없다.
- 모듈 기본 `test`는 `**/MsgCryptoSsoManualIntegrationTest*.class`를 제외한다. 신규 `manualSsoIntegrationTest` 태스크는 같은 test runtime/class directories를 사용하지만 수동 클래스만 포함하고 `check`·`build`에 연결하지 않는다.
- 수동 태스크와 수동 클래스 양쪽에서 `NOW_CRYPTO_SSO_OPT_IN=true`를 확인한다. 단순 `onlyIf`·assumption으로 누락 설정을 성공/skip 처리하지 않는다. 기본 URL·기본 ID·비밀번호·토큰은 두지 않는다.
- 환경 이름은 `NOW_CRYPTO_SSO_BASE_URL`, `NOW_CRYPTO_SSO_CLIENT_ID`, `NOW_CRYPTO_SSO_CLIENT_SECRET`, `NOW_CRYPTO_SSO_USER_ID`, `NOW_CRYPTO_SSO_USER_PW`로 고정한다. 코드·토큰을 직접 받는 검사는 각각 `NOW_CRYPTO_SSO_AUTH_CODE`, `NOW_CRYPTO_SSO_TOKEN`을 요구한다. 키 자료가 필요한 기존 프로토콜 경로는 `NOW_CRYPTO_SSO_INIT_KEY`, `NOW_CRYPTO_SSO_ENCRYPTED_STATIC_KEY`, `NOW_CRYPTO_SSO_ENCRYPTED_PRIVATE_KEY`, `NOW_CRYPTO_SSO_PUBLIC_KEY`를 별도 검증 환경에서 발급받아 사용한다. 해당 검사에 필요한 설정이 없으면 통신 전에 실패한다. 어떤 값도 기본값·리포지터리 fixture로 대체하지 않으며 환경 값은 문서·명령·로그에 기재하지 않는다.
- 통신 예외를 출력하고 삼키는 catch를 제거한다. 네트워크 실패는 고정 설명과 함께 테스트 실패로 전달하고, 비정상 HTTP 상태·응답 누락·실패 응답을 실패로 처리한다. 요청·응답 원문과 키·token은 출력하지 않는다.
- 수동 클래스 안에 테스트 전용 package-private `SsoTransport`를 두고 `HttpUrlConnService.Result call(ClientRequest request) throws IOException`으로 정의한다. 실제 `com.nowone.cm.web.http.client` API와 중첩 `Result` 타입을 사용한다. 기본 어댑터만 `new HttpUrlConnService()::call`에 연결하며 일반 테스트는 fake transport를 주입한다. 인터페이스 메서드에는 역할·입력·실패 설명을 작성한다.
- 일반 `MsgCryptoServiceTest`의 신규 `ssoManualGuardAndResponseContract` 메서드에서 네트워크 없는 대역으로 설정·응답 검증 도우미를 확인한다. 실제 클라이언트 생성/요청은 수동 전용 경로에만 둔다. 누락 설정에서는 transport 호출 0회를 확인하고, fake `new Result(200, ...)`, 비정상 상태·빈 본문·필수 `enc_d_a` 누락·복호 불일치·`IOException` 응답을 확인한다. 실패 설명은 고정 문자열만 사용하며 URL을 포함할 수 있는 예외 원문·cause를 테스트 실패 진단에 그대로 연결하지 않는다.

### 4.2 비밀 출력과 약한 검사

- `ClientSecretTest`, `key/CBCToGCMInitKeyServiceTest`의 복호 키·secret·개인키 출력과 이들 파일 안의 관련 봉투 출력을 제거한다.
- 승인된 `PortableKeyEncryptorTest`, `InitKeyServiceTest`의 값 출력은 비노출 단언으로 바꾼다. 이 두 파일의 포맷·키 생성·제품 정책은 수정하지 않는다.
- `MsgCryptoServiceTest`, `MsgEncryptoTest`, `LicenseTest`, `BouncyCastleServiceTest`에도 값 출력이 남지 않는지 검토한다. 공개 합성 fixture라는 설명을 보강하되 생성 출처를 확인하지 않은 레거시 자료는 공개 합성 자료라고 단정하지 않는다.
- BC-05 대상 SEED/ARIA 왕복, client secret 비교, CBC→GCM 전환 검사는 원문 일치와 다른 기대값 불일치를 boolean 단언으로 확인한다. 필요한 공개 벡터·독립 호출과 교차 비교한다. 기존 알고리즘과 선택 모드는 그대로다.

### 4.3 Stage 1 게이트

1. 코드 변경 전 안전 계약 9클래스 기준선이 종료 0이며 계약 58개가 실제 XML에 존재한다.
2. 격리 후 수동 클래스가 기본 테스트 선택 경로에서 제외되고, 일반 테스트 코드에 실제 SSO 호출이 없음을 정적 대조한다.
3. 수정한 안전 레거시 검사와 네트워크 없는 추가 단위 검사를 지정 실행한다. 아직 복구 전인 BC-06의 세 기존 실패는 이 단계의 실행 선택에서 제외하며, 제외 사실을 보고한다.
4. stdout/stderr 및 XML/HTML에서 값 출력·원문 단언 실패 진단을 확인한다. 기존 위험 자료를 출력하는 무필터 실행은 하지 않는다.
5. 코드 리뷰·허용 범위·문서 검사 후 Stage 1 보고서와 변경을 명시 경로로 스테이징하여 로컬 커밋한다. 승인된 계획·TODO도 첫 Stage 커밋에 포함할 수 있다. 포괄 `git add .`는 사용하지 않는다.

## 5. Stage 2 — BC-06 fixture와 계약 복구

- 라이선스는 테스트가 생성한 키 쌍의 신뢰된 외부 공개키를 전달한다. 내부 토큰 키로 폴백하거나 서명 검증을 완화하지 않는다. 정상과 다른 외부 공개키의 거부를 값 노출 없이 확인한다.
- 메시지 둘의 공통 실패 경로는 `decreptKeyPair` → `DefaultKeyPairCryptor.toPrivateKey` → 등록 IV를 쓰는 CBC 복호다. 생성 조건·Git 이력·현재 키 유도와 배열 소유권을 확인하고, 원인과 근거를 보고서에 기록한다.
- 생성 조건을 재현할 수 있는 공개 합성 고정 벡터를 `LegacyMessageFixtureContractTest`에 남긴다. 기대값은 검사 대상 메서드의 같은 호출로 즉석 생성하지 않는다. 기존 자료는 원인 분류 전 그대로 보존한다. 무효가 입증된 자료만 거부 회귀로 분리하며, 실제 사용 가능성이 확인되지 않은 키 자료를 새로운 로그나 보고서에 복제하지 않는다.
- 기존 `test_encDec`와 `test_crypto` 정상 준비 경로는 확인된 합성 자료로 정합화하고, 본문 왕복·불일치 단언을 유지한다.
- 원인이 fixture 불일치로 좁혀지지 않거나 제품 코드 회귀·추가 API/호환 정책 변경이 필요하면 `BLOCKED`다. 제품 CBC나 공통 `now-cm-crypto` 코드를 수정하지 않는다.
- **진단 경계:** 부모가 두 테스트의 `bdskisv`·`yeksthash`·`encPrivateKey` 선언을 첫 커밋 `11344d836`과 현재에서 추출해 값 비노출 SHA256 동등성을 확인했다(6개 비교 모두 동일, 명령 종료 0). 이것은 최초 생성의 유효성을 입증하지 않는다. CBC 다중 블록에서 IV 차이는 첫 블록 평문만 바꾸므로 IV 차이만으로 패딩 실패 원인을 설명하지 않는다.
- 새 회귀 안에서 기존 실패를 예상 예외 단언으로 관측하고, 명시적 BC 인스턴스의 독립 JCA `ARIA/CBC/PKCS7Padding` 호출과 기존 lightweight 경로를 같은 입력으로 비교할 수 있다. 이는 별도 호출 경로 비교이지 다른 암호 구현체 검증은 아니다. 두 경로 모두 실패한다는 사실만으로 원래 fixture가 잘못됐다고 결론 내리지 않는다. 키 파생·인코딩·소유권과 생성 조건까지 설명돼야 수정한다. 설명 불가면 기존 fixture 교체 없이 중단한다. 구버전 실행용 Worktree·체크아웃·추가 파일 쓰기 실험은 이번 승인 범위 밖이다.
- 게이트: 계약 9클래스와 세 기존 실패가 같은 선택 실행에서 모두 통과하고, 새 고정 벡터의 정상·거부 검사가 통과한다. 새로운 실패·비밀 출력이 있으면 중단한다. Stage 2 보고서와 범위 내 변경을 로컬 커밋한다.

## 6. Stage 3 — GCM 실패 버퍼와 최종 검증

### 6.1 소유권 구현

- `doGCMBlockCipher`의 임시 출력 배열을 정리 가능한 외부 범위에 둔다.
- 인증·처리·정리를 포함해 성공적으로 결과를 넘기지 못한 경로에서는 출력 배열을 소거한다. 성공 반환 배열은 원문 그대로 유지한다. `cipher.reset()` 등 finally 작업이 실패하는 경로도 결과 반환 성공으로 표시하지 않는다.
- 기존 키·IV·KeyParameter 정리는 보존한다. 평문 반환이나 패딩·태그 오류의 정책·예외 코드를 바꾸지 않는다. 결과 복사·제공자 전역 등록·새 제품 API는 추가하지 않는다.
- 구조는 바깥 `try/finally`가 미이전 출력 소거를 담당하고, 안쪽 기존 `try/catch/finally`가 암호 연산·기존 예외 래핑·키/IV/cipher 정리를 담당하도록 한다. 안쪽 finally까지 정상 종료한 뒤에만 반환 성공을 표시하고 배열을 반환한다. 기존 finally에서 발생하던 예외를 새 예외 코드로 바꾸지 않는다.

### 6.2 직접 관측

- `BouncyCastleGcmBufferCleanupTest`에서 기존 `protected doGCMBlockCipher`를 노출하는 테스트 전용 하위 클래스를 사용한다. 프로덕션 가시성은 바꾸지 않는다.
- Mockito의 스레드 한정 static mock으로 `GCMBlockCipher.newInstance`가 테스트 cipher를 반환하게 한다. `processBytes`가 받은 출력 배열에 합성 비영 바이트를 쓰고 참조를 캡처한다.
- `doFinal` 인증 실패, 중간 처리 실패, 정리 실패를 주입해 반환 없음·배열 0 채움·기존 오류 경계를 확인한다. 성공 경로는 반환 배열이 지워지지 않고 기대 데이터가 남는지 확인한다.
- AES·ARIA별 실제 GCM 정상 및 태그 변조 거부는 기존 공개 벡터 회귀로 검증한다. 모킹 성공만으로 실제 암호 동작을 보증하지 않는다. static mock은 try-with-resources로 닫고 다른 테스트에 전파하지 않는다.

### 6.3 최종 게이트

모든 작성자 변경을 대조한 정착 상태에서 모듈 일반 테스트 전체를 1회 실행하고 컴파일·Spotless·JAR·Graphify를 확인한다. 전체 테스트 XML에 세 기존 실패와 58계약 및 신규 회귀가 포함되고 수동 HTTP 3건만 제외되는지 대조한다. 실행 수는 추가 테스트 때문에 늘어날 수 있으므로 과거 총수 85를 무조건 기대값으로 사용하지 않는다. 추가 제외가 있으면 이유·ID를 남기고 누락을 완료로 처리하지 않는다.

정상·실패 로그에 비밀값이 없고 범위·리뷰·검증이 통과한 뒤 Stage 3 변경·보고서를 로컬 커밋한다. 최종 보고서 초안·TODO를 작성하고 **최종 승인 및 최종 문서 커밋 승인을 별도로 요청**한다.

## 7. 실행 명령과 증거 예산

아래 명령은 **전부 미실행**이다. 구현계획 실행 승인 후 PowerShell에서 실행한다. 각 서로 다른 작업 그래프의 첫 실행 전에 같은 선택자의 `--dry-run`을 저장·점검한다. 대상 외 테스트·GenTest·게시 태스크가 있으면 실행하지 않는다.

```powershell
$module = ':now-cm:now-cm-crypto-bc:'
$common = @('--offline', '--console=plain')
$contractNames = @(
  'BouncyCastleGcmContractTest', 'BouncyCastleSignatureContractTest',
  'CryptoRuntimeSmokeTest', 'InputSecretInitKeyServiceGcmProviderTest',
  'LegacyClientSecretInputTest', 'LicenseSignatureCompatibilityTest',
  'MsgProtectionPolicyTest', 'StaticKeyCryptorDelimiterContractTest',
  'StaticKeyCryptorIvContractTest'
)
$contracts = @()
foreach ($name in $contractNames) {
  $contracts += @('--tests', "com.nowone.cm.crypto.$name")
}
# Stage 1 변경 전 안전 기준선과 Stage 2 계약의 공통 선택자
./gradlew.bat @common "${module}test" @contracts --rerun
# 컴파일(테스트 실행 없음)
./gradlew.bat @common "${module}compileJava" "${module}compileTestJava"
# Stage 2: 기존 실패 3건과 계약을 같은 선택 범위로 실행
./gradlew.bat @common "${module}test" @contracts `
  --tests 'com.nowone.cm.crypto.LicenseTest.test_genLicense' `
  --tests 'com.nowone.cm.crypto.MsgCryptoServiceTest.test_encDec' `
  --tests 'com.nowone.cm.crypto.MsgEncryptoTest.test_crypto' `
  --tests 'com.nowone.cm.crypto.LegacyMessageFixtureContractTest' --rerun
# Stage 3: 신규 소거 검사
./gradlew.bat @common "${module}test" `
  --tests 'com.nowone.cm.crypto.BouncyCastleGcmBufferCleanupTest' --rerun
# 정착 후에만: 모듈 일반 테스트 전체
./gradlew.bat @common "${module}test" --rerun
./gradlew.bat @common "${module}spotlessCheck" "${module}jar"
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'
graphify update .
```

Stage 1의 추가 선택 명령은 다음과 같다. 아래 선택은 안전화 후에만 실행하며, 아직 BC-06이 남은 두 메시지 클래스 전체나 LicenseTest는 실행하지 않는다. 출력 제거만 승인된 두 추가 클래스도 통과를 가정하지 않으며, 예상 밖 fixture 실패가 드러나면 수정 범위를 넓히지 않고 중단한다.

```powershell
./gradlew.bat @common "${module}test" `
  --tests 'com.nowone.cm.crypto.MsgCryptoServiceTest.test_newEncopryKeyPair' `
  --tests 'com.nowone.cm.crypto.MsgCryptoServiceTest.ssoManualGuardAndResponseContract' `
  --tests 'com.nowone.cm.crypto.ClientSecretTest' `
  --tests 'com.nowone.cm.crypto.BouncyCastleServiceTest' `
  --tests 'com.nowone.cm.crypto.key.CBCToGCMInitKeyServiceTest' `
  --tests 'com.nowone.cm.crypto.InitKeyServiceTest' `
  --tests 'com.nowone.cm.crypto.PortableKeyEncryptorTest' --rerun
```

테스트 재실행은 대상 `test`의 `--rerun`을 쓰고, 의존 태스크까지 일괄 재실행하는 `--rerun-tasks`는 기본적으로 사용하지 않는다. 실제 작업 그래프와 XML로 새 실행을 확인한다. Stage 2 후의 모듈 전체 중복 실행은 생략하고 정착된 Stage 3에서 1회 실행한다.

- 증거 저장: 이 Worktree의 무시된 `.scratch/verification/223/` 아래에 명령·직접 종료 코드·시작/종료 시각·HEAD·XML 클래스/메서드/파라미터 ID·건수·해시를 남긴다. 로그 본문에 fixture 값을 쓰지 않는다.
- 서로 다른 단계의 검증 증거를 덮어쓰지 않는다. 후속 테스트 전에 대상 XML을 단계별 증거 디렉터리에 복사한다. 캐시나 과거 XML을 새 결과로 보고하지 않는다.
- Java 포맷 적용은 승인된 변경 Java 파일만 대상으로 한다. `:now-cm:now-cm-crypto-bc:spotlessJavaApply`와 `-PspotlessIdeHook=<변경 파일의 쉼표 구분 경로>`를 사용하는 경우 대상 제한이 성립하는지 확인하고 실행한다. 제한 방식을 확인할 수 없으면 전체 포맷으로 전환하지 않고 중단한다.
- Windows의 JDK 25 toolchain, 오프라인 의존성, Mockito agent, Graphify 초기 갱신은 미검증이다. 의존성 설치·버전 변경·다른 Worktree 반입으로 우회하지 않는다. Graphify HTML은 생성하지 않는다.

## 8. 중단·재개·승인 요청

실행 예산은 승인된 120분·30파일·6커밋이다. Stage 커밋 3개를 기본으로 하며 최종 문서 커밋은 별도 승인 전까지 실행하지 않는다. `.scratch`와 Graphify 출력은 커밋하지 않는다. Graphify는 승인된 규칙에 따라 파일 예산에서 제외한다.

7가지 강제 중단 조건과 롤백은 수행계획 §7을 따른다. 실패하면 대안 적용·재시도·미완료 Stage 커밋 없이 `hold=BLOCKED`로 기록하고 사유·재개에 필요한 결정을 남긴다. 롤백·삭제·merge·push·Issue 조작은 별도 명시적 승인이 필요하다.

**현재 요청하는 승인:** 구현계획서 v1의 설계와 Stage 1~3의 허용 파일 소스 수정·안전한 Gradle 검증·제한 포맷·Graphify 갱신·각 Stage 로컬 커밋을 승인해 주세요. 사전 승인된 Batch 범위만 연속 실행하며 최종 결과·최종 문서 커밋·통합·Issue 종료는 별도 승인 대상으로 유지한다.
