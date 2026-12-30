# 구현계획서 v1 — #220 입력 키 암호화의 연산·저장 IV 일치 보장

- Issue: [GitHub NowOne/now-msa #220](https://github.com/NowOne/now-msa/issues/220), `V1.0.0 (m100)`, Full / HIGH.
- 브랜치: `local/task220`. 기준: `e253548f59280ce485c85b73c7293328494e7bd7`. 작성일: 2026-12-08 KST.
- [수행계획서 v1](task_m100_220.md) SHA-256: `d5ff9750009e0ca20fb779a75765f7ea90ba4fb08e79954b7fbffe84f0270582`.
- 수행계획서와 Stage 1~3은 사용자 원문 `batch 모드 승인`으로 승인됐다. 현재 `IMPL_PLAN_DRAFTED`이며 **구현계획·소스 수정·검증 실행·Stage 커밋은 승인 대기**다.

## §1. 운영 소스 설계

변경은 `InputSecretInitKeyService.java`의 `encrypt` IV 흐름과 관련 주석뿐이다.

1. IV 지역 변수를 `try` 밖에서 초기화하고, 기존 `getIvBytes()` 호출은 `try` 안에서 레코드당 한 번만 한다.
2. 생성한 동일 배열을 `CryptoParam`의 IV로 전달한다. 암호화 성공 후 같은 IV를 기존 `getSaveString`에 전달해 HEX `enc.iv.salt`로 반환한다.
3. `CryptoParam`은 전달 배열 참조를 보유하고 `getIvBytes()`는 사본을 반환한다. 파라미터 원본의 정리 전에 직렬화를 끝낸다. 제공자에 전달된 사본의 소거를 파라미터 원본의 소거로 혼동하지 않는다.
4. IV 생성 뒤 키 파생 등에서 실패하여 파라미터가 완성되지 않아도 지역 IV를 `finally`에서 정리한다. 기존 입력 평문·파라미터·결과 정리를 유지하고, 암호화 실패 시 저장 문자열을 반환하지 않는다.
5. 클래스 주석을 레코드별 IV 생성에 맞춘다. 공개 시그니처·IV 길이·난수원·PBKDF2 600,000회/256비트·salt·알고리즘 선택·복호화 경로는 바꾸지 않는다.

기존 두 IV는 독립 생성되어 일치가 보장되지 않는 것이며 매번 반드시 다르다는 주장은 하지 않는다. 기존 운영 자료의 사용·손실·복구성은 확인하지 않았다. 캐시·다중 salt 동일 인스턴스·비 GCM 생성자 옵션·복구·마이그레이션·다른 IV/모드 재시도는 수행계획서와 동일하게 제외한다.

## §2. 테스트 설계

### Stage 1: 결정적 IV 계약

신규 `com.nowone.cm.crypto.InputSecretInitKeyServiceIvContractTest`만 추가한다.

- 기존 보호 메서드 `getIvBytes`, `getKeyBytes`, `getSaltBytes`를 테스트 하위 클래스에서만 재정의한다. 합성 IV는 호출마다 정해진 새 배열, 키는 사본을 반환한다. 전역 holder와 PBKDF2는 이 테스트에서 사용하지 않는다.
- 두 번의 신규 쓰기 각각에서 IV 생성 1회를 단언한다. 암호 서비스 대역이 연산 경계에서 캡처한 IV와 저장된 가운데 HEX 필드의 바이트가 같음을 확인한다. 비어 있지 않은 합성 암호문·IV·salt 세 필드 형식을 검증한다.
- 성공, IV 생성 뒤 파라미터 완성 전 키 획득 실패, 파라미터 완성 뒤 암호 서비스 실패를 확인한다. 조기 실패에서는 암호 서비스 미호출, 실패 전파와 문자열 미반환을 확인한다. 소유 IV·입력 평문과 성공 시 결과 내부 배열의 정리를 참조로 단언한다. 소거 전 캡처 사본은 소거 판정과 분리한다.

### Stage 2: 제공자 및 새 인스턴스

신규 `com.nowone.cm.crypto.InputSecretInitKeyServiceGcmProviderTest`만 추가한다.

- 실제 `InputKeyHolder`는 초기화 후 교체하거나 `clear()` 후 재초기화할 수 없으므로 변경하지 않는다. 기존 Mockito의 범위 한정 `MockedStatic`으로 동일 테스트 스레드의 `getInstance()`만 대체한다. 테스트 holder의 `getPassword()`는 매번 합성 문자 배열 사본을 반환한다. 실제 서비스의 `getKeyBytes`·`getSaltBytes`는 재정의하지 않아 실제 PBKDF2·salt 직렬화/파싱 경로를 검증한다. 실제 holder의 레거시 비밀번호 변환은 검증 범위가 아니다.
- 정적 대역 범위에서 서로 다른 새 쓰기·읽기 인스턴스를 만든다. `finally`로 서비스 키·salt를 정리하고 try-with-resources로 정적 대역을 닫는다. 정적 대역이 현 환경에서 동작하지 않으면 의존성 변경·리플렉션 우회 없이 중단한다.
- 프로필은 JDK `DefaultCryptoService / AES_GCM_NOPAD`, BC `BouncyCastleCryptoService / AES_GCM_NOPAD`, BC `BouncyCastleCryptoService / ARIA_GCM_NOPAD`다. BC 무인자 생성자를 사용하고 전역 제공자를 등록하지 않는다. JDK ARIA 지원은 주장하지 않는다.
- 각 프로필에서 실제 서비스 왕복과 독립 JCA 인증·복호화를 확인한다. 독립 경로는 저장 salt와 합성 비밀번호의 별도 사본으로 `SecretKeyFactory`에서 직접 PBKDF2를 계산하며 서비스 파생 키·`CryptoParam`을 사용하지 않는다. 저장 IV·암호문과 128비트 `GCMParameterSpec`을 사용한다. AES는 JDK JCA, ARIA는 BC 제공자 인스턴스를 직접 지정한 JCA를 사용한다.
- 독립 JCA로 만든 정상 합성 기존 형식도 새 서비스로 읽는다. 저장 IV만 다르게 만든 자료는 별도 새 인스턴스에서 평문 반환 없이 인증 실패해야 한다. JDK는 `CmException`의 `AEADBadTagException`, BC는 `CmException`의 `InvalidCipherTextException` 원인을 확인한다. 실제 구현에 위임하는 테스트 대역으로 실패 호출 1회를 단언하여 IV·모드 재시도가 없음을 검증한다.
- 입력 평문은 복사해서 전달한다. 테스트 소유 비밀번호·파생 키·평문 및 `PBEKeySpec`을 정리한다. 실제 전역 상태를 복구하는 리플렉션은 쓰지 않는다. 자료의 값 자체를 로그나 단언 진단에 출력하지 않는다. 제공자 내부 버퍼 소거·운영 자료 복구·동일 인스턴스 다중 salt 지원은 보장하지 않는다.

### Stage 3: 가이드와 최종 회귀

`docs/manual/security/crypto-verification.md`에 #220 절만 추가한다. IV 일치, 기존 형식, 검증한 제공자와 새 인스턴스, 기존 자료의 인증 실패·복구 미검증 및 지정 명령을 기록한다. 기존 #216·#219 계약은 변경하지 않는다.

소스 설계의 미결정 사항은 0건이다. 아래 Graphify 로컬 출력 범위는 별도로 명시적 승인을 요청한다.

## §3. Stage별 허용 변경·커밋

운영 소스·테스트 경로의 공통 접두어는 각각 `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/`, `now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto/`, BC 테스트는 `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/`다. 정확한 전체 경로는 수행계획서 §5와 일치한다.

| Stage | 변경 파일 |
|---|---|
| 1 | `InputSecretInitKeyService.java`, 코어 `InputSecretInitKeyServiceIvContractTest.java`, `aiworks/working/2026_12/task_m100_220_stage1.md` |
| 2 | BC `InputSecretInitKeyServiceGcmProviderTest.java`, `aiworks/working/2026_12/task_m100_220_stage2.md` |
| 3 | `docs/manual/security/crypto-verification.md`, `aiworks/working/2026_12/task_m100_220_stage3.md` |

부모가 diff·새 XML·종료 코드·로그·Graphify 결과·보고서를 대조한 뒤 오케스트레이터가 해당 Stage 파일과 보고서만 명시적으로 스테이징하여 커밋한다. 계획서·todo·최종 보고서·WSM·그래프는 Stage 커밋에서 제외한다. Stage 3커밋을 계획하며 최종 문서가 별도 승인되면 추가 1커밋을 예상한다(합계 4, 상한 6). 최종 결과·최종 문서 커밋·통합·push·Issue 종료는 이번 승인에 포함되지 않는다.

자동 전이는 사전 승인 범위, 성공한 Stage 커밋, 지정 명령 종료 코드 0 및 신규·기준선 초과 실패 0, 경로 준수, 중단 조건 없음이 모두 성립할 때만 한다. 자동 승인 출처는 `사전 일괄 승인(계획서 v1 §4 승인)`이다.

## §4. 실행 순서와 증거

구현계획과 실행 권한 승인 후 이 Worktree에서만 실행한다. 실행 전 HEAD·승인 문서 해시·작업 트리를 확인하고 현재 계획·todo 초안을 보존한다. 각 명령 실행마다 동일 명령에 `--dry-run`을 붙여 먼저 작업 그래프를 확인한다. 대상 외 테스트·GenTest가 없고 종료 코드 0인 경우에만 본 실행한다.

```bash
# A: Stage 1 변경 전 코어
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
# B: Stage 1 변경 전 BC
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest
# C: Stage 1 변경 전 및 Stage 3 SDK
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests com.nowone.cm.client.ClientSecretImportTest
# D: Stage 1 변경 후 및 Stage 2·3 코어
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest --tests com.nowone.cm.crypto.InputSecretInitKeyServiceIvContractTest
# E: Stage 2·3 BC
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.LegacyClientSecretInputTest --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.InputSecretInitKeyServiceGcmProviderTest
```

| Stage | 순서 |
|---|---|
| 1 | 소스 변경 전 A→B→C의 8클래스 기준선을 보존한다. 이후 최소 수정과 새 테스트를 함께 적용하고 파일 한정 Palantir→D→Graphify→보고서 검토를 수행한다. |
| 2 | 새 제공자 테스트 추가→파일 한정 Palantir→D→E→Graphify→보고서 검토. |
| 3 | 가이드 추가→D→E→C→누적 범위·보고서 검토. Java 변경이 없어 Palantir·Graphify 재실행은 하지 않는다. |

Batch에서 수정 전 신규 테스트를 의도적으로 실패시키지 않는다. 실행마다 명령·시작/종료 시각·종료 코드·로그와 각 모듈 `build/test-results/test/TEST-<정규 클래스명>.xml`의 신규 생성 여부 및 건수·실패·오류·건너뜀을 기록한다. 다음 실행으로 결과가 바뀌기 전에 승인된 임시 공간에 증거를 보관한다. 캐시·기존 XML·누락된 클래스를 새 실행 증거로 쓰지 않는다. #219 결과는 현 기준선이 아니다.

Java는 `java-coding-standards`, 명시적 타입(`var` 금지), 상세 테스트 주석, 생성자 인자 명명 규칙을 따른다. Palantir는 기존 설정과 도구로 승인된 Java 파일에만 적용한다. 파일 한정 설정을 확보할 수 없으면 광범위한 자동 포맷·설정 수정으로 우회하지 않고 중단한다. 정확한 파일 한정 포맷 명령·종료 코드·출력·diff를 보고서에 남긴다. 의존성·버전 변경은 하지 않는다.

각 Stage에서 `git diff --check`, `git status --short`를 실행하고 미추적 파일도 검사한다. 스테이징 뒤 `git diff --cached --check`·`git diff --cached --name-only`를 확인한다. 최종 누적 경로는 수행계획서 §5와 대조한다. 전체 test/build·생성 테스트·서버 기동·운영 자료·의존성 다운로드는 하지 않는다.

## §5. Graphify 범위 확인과 강제 중단

수행계획서 §5는 로컬 기록을 WSM과 Graphify 결과 2개로 한정한다. 설치된 도구는 지정 명령에서 `graphify-out/` 내부의 Git 무시 잠금·캐시·메타데이터(예: `.graphify_root`, `manifest.json`, 레이블 파일)도 자동 생성한다. **이 Worktree 안의 `graphify-out/`에서 지정 명령이 자동 생성하는 Git 무시 내부 파일만 추가 허용**해 달라는 범위 확인을 요청한다. 기존 수행계획 파일은 변경하지 않으며 이 항목은 이번 구현계획 승인에 명시적으로 포함돼야 한다. HTML·다른 Worktree 파일 복사·삭제·강제 재생성·다른 명령·범위 밖 쓰기는 허용하지 않는다.

승인 후 Stage 1·2 소스 변경 뒤 각 1회 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행한다. 초기 그래프가 없다는 이유로 다른 그래프를 가져오거나 미리 생성하지 않는다. 실제 생성 출력·종료 코드·경고·HTML 부재를 확인한다. 실패하면 재시도·우회 없이 중단한다. 도구 출력은 커밋하지 않으며 파일 예산에서 제외한다.

실행 예산은 승인 뒤 Batch 실행 착수부터 120분·30파일·6커밋이다. 각 단계에서 시간·고유 변경 경로·커밋 수를 확인한다. 다음 7개 조건 중 하나라도 발생하면 즉시 `hold: BLOCKED`로 기록한다.

1. 검증 실패(명령·도구 실패, 신규 테스트 실패 또는 기준선 초과 회귀)
2. 허용 범위 밖 파일·모듈·공개 API 변경 필요
3. 미결 설계 결정 발생
4. 실행 예산 초과
5. 파괴적 조작 필요
6. 외부 시스템 연동 필요(push·merge·Issue·운영 DDL 등)
7. 사용자 미커밋 변경과 충돌 감지

실패 후 임의 수정·재시도·검증 생략은 하지 않는다. 마지막 성공 Stage 커밋·보고서를 보존하며 미완료 Stage는 커밋하지 않는다. 중단 사유·재개 조건을 WSM 및 결과보고서 최상단에 남긴다. 롤백은 별도 승인 후 의존 Stage부터 커밋 단위로 역순 적용하며 파괴적 정리를 하지 않는다. 코드 롤백은 레코드 복구나 결함 writer 운영 재활성화 승인이 아니다.

## §6. 확인 결과와 현재 승인 요청

- 이 단계는 읽기 전용 설계와 문서 작성이다. Oracle은 소스·전역 holder·제공자·테스트 구성의 정적 경로를 검토했다. 부모는 승인 수행계획의 해시·HEAD·소스 불변과 task/batch 승인·source/implementation 승인 대기 상태를 명령 종료 코드 0으로 대조했다.
- 신규 테스트·Mockito 정적 대역·독립 JCA·포맷·Graphify는 실제 실행하지 않았다. 테스트 실행 가능성이나 통과를 정적 조사만으로 보장하지 않는다. 기준선은 구현 승인 후 새로 확보한다.
- Hyper-Waterfall·WSM·Skill Router·verification-planning으로 설계와 승인 게이트를 검토했다. `java-coding-standards`를 로드했으며 실제 적용·검증은 승인된 구현 단계에서 한다.

**승인 요청:** 구현계획서 v1, §3의 소스·테스트·가이드 및 단계 보고서 변경, §4의 기준선·단계 검증, Stage 커밋 3건, §5의 Graphify Git 무시 내부 자동 생성 파일 범위를 승인해 주세요. 승인 뒤 사전 일괄 승인된 Batch Stage 1~3만 자동 실행한다. 최종 결과·최종 문서 커밋·통합·push·Issue 종료는 별도 승인 대상이다.
