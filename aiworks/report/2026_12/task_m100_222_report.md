# #222 최종 결과보고서 v1 — 공통 암호 API 동작과 문서 계약 정합화

- [GitHub NowOne/now-msa #222](https://github.com/NowOne/now-msa/issues/222) · 공식 조회 당시 OPEN, 담당 NowOne · V1.0.0 (m100)
- `local/task222` · `/Users/nowone/nowworks/wt/task222/now-msa` · 기준 `618acb69cdf8e72d29b4334f052a28d06bc5bce3` · Stage 3 완료 HEAD `622544dd5fe928a6ae29b7e6c856cb011a783e11`
- Full / HIGH · BUG_FIX·SECURITY·TEST·DOCUMENTATION · Batch Stage 1~3 완료 · FINAL_REPORT_DRAFTED, 최종 승인과 문서 커밋 권한 대기

## 1. 결과와 변경 범위

| 승인 범위 | 결과 |
|---|---|
| D1·D2 — 정적 키 문자열 | 기본 ciphertext:IV와 레거시 IV 읽기를 유지했다. 사용자 지정 문자열은 안전한 ASCII 문장부호와 HEX·BASE64·BASE64URL로 제한하고 같은 리터럴로 읽고 쓴다. 사용자 지정 리더에서 콜론 레코드는 디코딩 전에 거부한다. GCM은 IV 필드가 없을 때만 등록 IV를 쓰고, 빈 필드·해석 오류·인증 실패에는 재시도하지 않는다. CBC 후행 빈 필드·바이트 오버로드는 그대로다. |
| D3·D4 — 기본 JDK 자가검증 | 현재 인스턴스의 AES-CBC 두 변형과 AES-GCM 암복호 결과를 독립 기지값과 비교하고, 변조된 태그가 정확한 인증 오류로 거부될 때만 전체 성공을 인정한다. 불일치·예상 밖 응답·런타임 예외는 false, JVM Error는 전파한다. 검사 소유 버퍼를 정리한다. |
| D5 — 인증서 문서 | 인터페이스의 다섯 Javadoc을 기존 위임에 맞췄다. 3인자 기본 SHA256withRSA와 RSA 키 쌍, 명시 알고리즘과 호환 키 쌍, BC의 isCA 생략 시 비 CA, X.509 객체와 PEM 문자열 반환을 구분한다. 서명·입력 검증·확장·키 소유권은 변경하지 않았다. |
| D6 — 경계 유지 | 공개 시그니처·모듈 경계, #219 IV 정책과 #221 MAC·신선도 계약을 유지했다. [런타임 가이드](../../../docs/manual/security/crypto-verification.md)는 기존 본문을 보존하고 #222 절만 추가했다. |

| 단계 | 작업·검증 기록 | 커밋 |
|---|---|---|
| 1 | 구분자·테스트 [Stage 1 보고서](../../working/2026_12/task_m100_222_stage1.md) | `cf293512ca007a60e65dff7e23992b848b0e186f` |
| 2 | 기본 JDK 자가검증·테스트 [Stage 2 보고서](../../working/2026_12/task_m100_222_stage2.md) | `1ed5c03e09365a8363ad14370c0634b6459928ab` |
| 3 | 인증서 Javadoc·가이드 [Stage 3 보고서](../../working/2026_12/task_m100_222_stage3.md) | `622544dd5fe928a6ae29b7e6c856cb011a783e11` · 17:25:49 KST |

세 단계는 부모의 증거·허용 경로 확인과 Oracle의 독립 계약 검토 후 커밋했으며, 단계 승인은 모두 사전 일괄 승인(계획서 v1 §4 승인)이다. 추가 단계별 직접 승인은 없었다. 수행·구현계획 승인 및 Stage 2 재개 승인은 작업지시자에게 직접 받았다.

## 2. 검증 결과와 증거

| 검증 시점 | 지정 테스트 | 실패 / 오류 / 건너뜀 |
|---|---|---|
| 변경 전 기준선 A·B | 38건(코어 9 + BC 29) | 0 / 0 / 0 |
| Stage 1 변경 후 A·C | 45건(코어 9 + BC 36) | 0 / 0 / 0 |
| Stage 2 변경 후 D·C | 53건(코어 17 + BC 36) | 0 / 0 / 0 |
| Stage 3 최종 D·C | **53건**(코어 17 + BC 36) | **0 / 0 / 0** |

최종 53건은 Stage 3의 새 XML 6개에서 확인한 최신 실행 건수다. 클래스별로 DefaultAesGcmContractTest 9, DefaultSelfTestContractTest 8, StaticKeyCryptorIvContractTest 9, CryptoRuntimeSmokeTest 2, MsgProtectionPolicyTest 18, StaticKeyCryptorDelimiterContractTest 7이다. 단계별 실행 건수는 합산하지 않는다.

아래 D·C·E·F 및 Graphify의 직접 종료 코드는 0이다. Gradle은 각 본 실행 전에 동일 명령에 --dry-run을 붙여 종료 0과 작업 범위를 확인했다. 파일 한정 Palantir와 격리 XML 수집도 직접 종료 0이다.

```bash
# D — 코어 지정 회귀
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest --tests com.nowone.cm.crypto.DefaultSelfTestContractTest
# C — BC 지정 회귀
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest --tests com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
# E — BC 인증서 구현 컴파일
./gradlew --offline --console=plain :now-cm:now-cm-security-cert-bc:compileJava --rerun
# F — JDK 25.0.2 단일 인터페이스 doclint
"$JAVA_HOME/bin/javadoc" -Xdoclint:all,-missing -Werror -encoding UTF-8 -d now-cm/now-cm-crypto/build/task222-javadoc now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/SelfSignedCertificateService.java
# 각 Stage에서 Java 변경 후 1회
 env GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

부모는 Stage 3의 새 XML·명령 메타데이터, 인증서 구현 컴파일, 단일 파일 doclint 무경고, Javadoc 5개 외 Java 바이트 불변 및 기존 가이드 전체 보존을 확인했다. Graphify 출력은 Git 무시 graphify-out 내부이며 HTML은 없다. SQL 파서 미설치 17개 등 추출 경고는 단계 기록에 남겼다. 별도 Javadoc HTML은 허용된 Git 무시 now-cm/now-cm-crypto/build/task222-javadoc에만 생성됐다.

| 증거 | 승인된 OpenCode 임시 디렉터리 |
|---|---|
| Stage 1: 기준선·구분자 | `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task222-stage1.CxXvVjnc` |
| Stage 2: 기본 자가검증 | `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task222-stage2.aUysdlu6` |
| Stage 3: 최종 지정 검증 | `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task222-stage3.Jf47njLY` |

각 단계 보고서의 .meta·.log와 CSV/XML 근거를 재사용한다. .meta에는 실제 명령·시각·직접 종료 코드, CSV에는 새 XML의 클래스·건수·시각·SHA-256이 있다. 최종 보고에서는 소스를 바꾸지 않으며, 이미 확인된 실행 증거를 재사용하므로 Gradle dry-run·빌드·테스트·포맷·Graphify 재실행은 하지 않는다.

## 3. 중단·재개 이력

- 17:09:33 KST, Stage 2 BLOCKED: 소스 변경 전 AbstCryptoParam.java를 잘못 지정해 cat·grep이 파일 없음 오류를 냈다. 개별 종료 코드는 수집하지 못했고 마지막 git diff --check로 묶음 전체는 0이었다. 이를 성공으로 처리하지 않았다. 중단 당시 Stage 2 소스·포맷·Gradle·테스트·Graphify·커밋은 미실행이며, 제품이나 테스트의 실패가 아니었다.
- 17:12:01 KST, 재개: 작업지시자의 명시적 응답 “승인”에 따라 올바른 AbstractCryptoParam.java와 상속 관계를 확인한 뒤, 계획·권한·예산을 바꾸지 않고 Stage 2만 재개했다. 기존 중단 기록은 Stage 2 보고서에 보존했다.

## 4. 한계와 남은 승인

- 외부 소비자와 운영 저장물 호환은 미확인이다. 새 사용자 지정 레코드는 같은 설정의 리더가 필요하며, 혼합 저장소를 사용자 지정 리더만으로 전환하거나 읽기 경로 확보 없이 이전 리더로 되돌리지 않는다. 자동 형식 탐지·이관은 구현하지 않았다.
- BC의 기존 selfTest는 구현 개선·검증 대상이 아니다. 기본 JDK 검사도 FIPS·서명·PBKDF2·인증서·제공자 전체 상태를 보증하지 않는다. 운영 배포·키·인증서·저장 자료 이관 및 실제 인증서 발급은 검증하지 않았다. 전체 테스트·GenTest·서버·DB·외부 연동은 실행하지 않았다.
- Hyper-Waterfall과 Skill Router는 승인·위험도·범위 판단에 참조했고, 저장소의 java-coding-standards는 구현 단계 Java 변경에 적용했다. 아키텍처·소스 생성 규칙을 참조했으며, 지정된 now-cm/GLOSSARY.md와 now-inter/GLOSSARY.md는 없었다. DBML·UI 변경은 비대상이다.
- Batch 착수 17:00:37 KST, 예산 120분·30파일·6커밋(기한 19:00:37 KST). Stage 3 커밋까지 25분 12초, 단계 변경 11개와 보류 문서 4개 합계 15/30경로, 3/6커밋이다. WSM·실행 증거·Graphify·빌드 출력은 커밋 대상이 아니다.
- 승인 문서 SHA-256: [수행계획서 v1](../../plans/2026_12/task_m100_222.md) `85695f4b87c839ebaff8cc6547b4ca37f3a744e54a62b02ce05ac5d81dd9c082`, [구현계획서 v1](../../plans/2026_12/task_m100_222_impl.md) `f438175b0aa69437a2833e44dcadd238aefb95b7368fd8b0e5bc465436c32c16`. 최종 문서 저장 뒤 부모가 HEAD·인덱스·승인 해시·변경 경로·공백·내부 링크·#220/#221 기존 바이트 보존을 정적으로 확인할 예정이다.

**승인 요청:** ① 이 최종 결과보고서 v1의 최종 승인과 ② 수행계획서·구현계획서·[오늘 할 일](../../todos/2026_12/todo_20261208.md)·이 최종 보고서 4개 문서의 로컬 커밋 권한을 각각 명시해 주세요. 두 항목 모두 현재 미승인이다. 테스트 통과는 승인 증거가 아니다. 통합·push·Issue 종료·Worktree 정리는 이번 요청에 포함하지 않으며 별도 승인이 필요하다.
