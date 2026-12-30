# Stage 1 검증 완료보고서 — #223 HTTP 격리·출력 안전화

## 0. 현재 정본 — Stage 1 검증 완료

- Issue #223 · `m100` · `local/task223`, 수행·구현계획 v4의 승인된 Stage 1 범위.
- **최종 지정 검증: 86/86 통과, 실패·errors·skips 0, 명령 종료0.** XML16개와 사례 ID·SHA256을 `.scratch/verification/223/stage1-final/`에 보존했다.
- 컴파일·Spotless 태스크 성공, 수정 파일 한정 Palantir 적용. 부모가 모든 작성자 diff·새 독립 oracle·frozen 자료·범위를 대조했다.
- 초기 10실패는 승인된 진단 범위에서 모두 정합화했다. 고정 문자열35개 선언은 HEAD와 동일하며 제품 main 소스는 변경하지 않았다.
- 수동 HTTP3검사는 기본 태스크에서 클래스파일로 제외하고 별도 태스크/환경 이중 opt-in 및 기대 JSON 완전 일치로 한정했다. 정상 실행에 포함된 SSO 검사는 fake transport뿐이다.
- legacy CBC는 생성 당시 SHA512 프로필을 명시하고, 오래된 GCM 키 fixture는 테스트 전용 SHA512/16바이트 JCA recipe로 읽는다. 현재 SHA256 기본 CBC 및 GCM12 쓰기는 독립 JCA로 별도 검증했다.
- 서로 다른 두 Portable 샘플의 평문 동등성을 추정한 추가 단언은 각 입력의 독립 JCA 전체 출력 검증으로 교정했다. 동일 합성 원문의 서버/portable 두 표현이 실제 SUT에서 같게 복호되는 긍정 회귀도 추가해 원래 비교 취지를 유지했다.
- **아직 모듈 전체 성공은 아니다.** BC-06 원래3실패와 기존 License 고정검사1건은 Stage 2 대상이다. JAR·Graphify는 Stage 3에 수행한다.
- 이 보고서·허용 변경을 Stage 1 로컬 커밋으로 묶은 뒤 조건 충족 시 사전 일괄 승인으로 Stage 2에 진입한다. 최종 결과·통합·Issue 종료 승인과는 구분한다.

### 변경 경로

모듈 `now-cm/now-cm-crypto-bc` 기준 `build.gradle`과 아래 테스트10파일, 총 소스11경로다. 테스트 접두사는 `src/test/java/com/nowone/cm/crypto/`다.

`MsgCryptoServiceTest.java`, `MsgEncryptoTest.java`, `LicenseTest.java`, `ClientSecretTest.java`, `BouncyCastleServiceTest.java`, `PortableKeyEncryptorTest.java`, `InitKeyServiceTest.java`, `key/CBCToGCMInitKeyServiceTest.java`, 신규 `MsgCryptoSsoManualIntegrationTest.java`, 신규 `LegacyMessageFixtureContractTest.java`.

계획 v1~v4·TODO #223 행·이 단계 보고서는 지정 문서 경로다. 무시된 WSM·증거는 커밋하지 않는다. 최종 보고서는 별도 승인 전 미커밋 초안으로 유지한다.

### 검증 이력 요약

| 시점·선택 | 결과 | 증거 |
|---|---|---|
| 변경 전 계약9클래스 | 58/58, 종료0 | stage1-baseline |
| 초기 Stage1 지정 | 79실행/10실패, 종료1 → 즉시 중단·범위 확대 승인 | stage1-post |
| SHA512 최소 P1 | 기존2벡터 2/2, 종료0 | stage1-diagnosis |
| 승인된10건 진단 중간 | 84실행/1잔여실패, 종료1; 새 실패ID0, 잔여 단언 근거 검토 | stage1-repair |
| 정착된 Stage1 지정 | **86/86, 종료0** | stage1-final |

정확한 명령·시작/종료 시각은 각 `*-execution.txt`, 새 XML·해시·사례 ID는 해당 증거 폴더에 있다. 같은 Gradle 설정·선택자의 dry-run 그래프는 유효 증거를 재사용했다. 루트 test/build·GenTest·실제 SSO·운영 자료·원격 Git/Issue 작업은 하지 않았다.

**아래 1~7절의 초안·중단·재개 문구는 시점별 이력이며 현재 상태는 이 0절을 따른다.**

> **현재: v4 진단·보정 재개(22:18:17 KST).** 사용자가 실패10건 원인 진단·필요한 기존 허용 테스트 fixture 보정·Batch 재개를 승인했다. 현재 읽기 진단 중이며 이전 검증 실패는 해결됐다고 보고하지 않는다. Stage 1 미완료·미커밋, Stage 2/3 미진입이다.

> **현재: 검증 실패로 BLOCKED(22:12:43 KST).** 기대 JSON 보완·제한 포맷 후 지정 테스트 79건 중10건이 실패했다. 계약58개와 새 SSO fake검사는 통과했으나 Stage 전체는 실패다. 즉시 중단했으며 재수정·재실행·커밋·다음 Stage 진입은 없다. 아래 과거 미실행·재개 설명은 해당 시점의 이력이다.

> **현재: v3로 재개(22:06:27 KST).** 사용자의 “적당히 선택” 위임에 따라 서버 성공 필드를 추정하지 않고 경로별 필수 기대 JSON과 복호 응답의 완전 동등성만 허용하는 방식을 선택했다. 설정·기대 fixture가 없으면 fail-closed다. 아래 두 중단 기록은 이력이며 현재 보완·검증 대기다.

> **현재 상태: 두 번째 BLOCKED(21:58:33 KST).** 승인된 corpuid 보완은 완료했으나, 수동 검사의 실제 복호 응답이 임의 맵도 성공시키는 문제가 정적 리뷰에서 발견됐다. 실제 서버의 성공 필드 계약이 저장소에 없어 추정하지 않고 중단했다. 변경 후 컴파일·테스트·포맷·커밋은 여전히 미실행이다.

> **재개:** 사용자가 중단 결과보고 §4의 회사 설정 추가·기존 전달 보존·Batch 재개를 승인했다. 21:49:48 KST에 수행·구현계획 v2로 재개했으며 아래 최초 BLOCKED 사유는 과거 이력이다. 현재 소스 보완·검증 대기, Stage 완료·커밋 전이다.

> **BLOCKED — Stage 1 미완료.** 수동 token 요청의 기존 `corpuid` 필드에 대한 회사 식별자 환경 매핑이 승인 목록에 없어 미결 설계가 발견됐다. 원래 필드 생략·client ID 대체·새 환경변수 도입을 채택하지 않고 2026-12-08 21:42 KST에 중단했다. 변경은 미커밋 상태로 보존한다.

- Issue: github:NowOne/now-msa#223 · 마일스톤 `m100` · 브랜치 `local/task223`.
- 상태: `STAGE_IMPLEMENTING / BLOCKED`, 수행·구현계획 및 Stage 1~3 Batch 사전 일괄 승인 확인. **Stage 1 완료·커밋·자동 승인이 아니다.**
- 실행 시작: 2026-12-08 21:32:43 KST. 예산 120분·30파일·6커밋.
- 승인 근거: 이 대화의 수행계획 및 구현계획 승인 요청 각각에 대한 사용자 “batch 모드 승인”.
- 선택 Skill: Hyper-Waterfall·Skill Router(상태와 HIGH 위험도), java-coding-standards(명시 타입·주석·제한 포맷), verification-planning(안전한 지정 기준선). diagnosing-bugs는 로드했으며 실제 fixture 진단은 Stage 2 대상이다. 의도적 실패 실행보다 프로젝트 Batch 중단 규칙을 우선한다.

## 1. 변경 전 기준선

| 검증 | 명령·증거 | 결과 |
|---|---|---|
| 안전 작업 그래프 | `.scratch/verification/223/stage1-baseline/dry-run.log` | 종료 0. 대상 BC `test` 외 테스트·GenTest·게시 없음 |
| 지정 계약 | `./gradlew.bat --offline --console=plain :now-cm:now-cm-crypto-bc:test`에 아래 9개 정확한 `--tests com.nowone.cm.crypto.<클래스>` 및 `--rerun` | 종료 0. XML 9개, **58실행/58통과/실패 0/errors 0/skips 0** |
| 실행 시간·명령 | `.scratch/verification/223/stage1-baseline/execution.txt` | 직접 종료 코드·시작/종료 시각 보존 |
| XML·해시 | 같은 경로의 `xml/TEST-*.xml`, `xml-sha256.txt` | 새 XML 시각 2026-12-08T12:34:31Z 이후 확인 |

| 클래스 | 사례 |
|---|---:|
| BouncyCastleGcmContractTest | 6 |
| BouncyCastleSignatureContractTest | 6 |
| CryptoRuntimeSmokeTest | 2 |
| InputSecretInitKeyServiceGcmProviderTest | 3 |
| LegacyClientSecretInputTest | 5 |
| LicenseSignatureCompatibilityTest | 2 |
| MsgProtectionPolicyTest | 18 |
| StaticKeyCryptorDelimiterContractTest | 7 |
| StaticKeyCryptorIvContractTest | 9 |

이 기준선은 부분집합이며 모듈 전체 성공을 뜻하지 않는다. BC-06의 기존 실패 3개·레거시 출력 검사·실제 HTTP 3개는 실행하지 않았다. Gradle native-access·CDS·deprecated feature 경고는 있었으나 오류·실패는 없었다.

## 2. Stage 1 쓰기 범위와 검증 책임

담당 에이전트는 구현계획 §3~4의 Stage 1 소스 10경로만 편집한다. Gradle·테스트·포맷·커밋은 담당 에이전트가 실행하지 않는다. Orchestrator가 diff·HTTP 기본 제외·fake transport·값 출력·허용 파일을 대조한 후 제한 포맷과 지정 검증을 실행한다.

인계된 변경은 모듈 build.gradle, 기존 8테스트 파일 및 새 MsgCryptoSsoManualIntegrationTest.java의 소스 10경로다. 생산 코드·Stage 2 fixture·빈 라이선스 공개키는 이번 단계에서 수정하지 않았다. 부모는 실제 변경 경로와 HEAD 원본의 corpuid 추가 위치, 신규 수동 경로의 누락을 대조했다. 완전한 코드 리뷰·변경 후 컴파일·테스트·포맷·Graphify·Stage 커밋은 **미실행**이다. BLOCKED 이후 소스 수정이나 대안 적용을 하지 않는다.

원본 `MsgCryptoServiceTest.java` HEAD 315행은 메시지를 암호화한 뒤 `encParams.put(CmParam.CORP_ID, ...)`를 수행한다. `CmParam.java:13`에서 실제 필드명은 `corpuid`다. 새 수동 클래스의 `runManual`은 이를 추가하지 않은 미완료 상태다. 필드 생략이 허용된다는 서버 계약 증거가 없으므로 정상적인 이관으로 인정하지 않는다.

## 3. 다음 단계 조건

Stage 1의 HTTP 격리·안전 출력·단언과 지정 테스트·범위·리뷰가 통과하고 보고서와 Stage 커밋이 생성된 뒤에만 사전 일괄 승인으로 Stage 2에 진입한다. 수동 SSO 외부 검사, 루트 test/build, GenTest, 운영 접근, 원격 Issue 조작·merge·push는 실행하지 않는다.

현재 재개 조건은 [중단 결과보고](../../report/2026_12/task_m100_223_report.md)의 환경 설정 변경안에 대한 명시적 승인이다. 성공 Stage 커밋은 아직 없고, 보존할 마지막 기준점은 착수 HEAD `02610cd14a31403d9f2b553656447df205721707`이다.

## 4. 재개 후 리뷰 및 두 번째 중단

- corpuid의 token 전용 필수 환경 검사·암호화 후 바깥 맵 전달·누락/공백 시 transport 0회는 구현 및 정적 대조했다.
- 부모는 HTTP 실패 검사에 항상 false인 복호 callback을 넘기던 약점을 찾아 동일 작성자에게 수정시켰다. 이제 비정상 상태·빈 본문·필수 필드 누락은 true callback으로도 거부돼야 하고, 복호 불일치 검사는 별도로 분리했다. 실행 검증은 하지 않았다.
- 정적 리뷰는 기본 클래스 파일 제외·수동 태스크/환경 이중 가드·설정 검증 시점·비노출 오류 경계·회사 필드 전달·생산 API 불변을 확인했다. 명백한 컴파일 심볼 누락은 발견하지 못했으나 실제 컴파일 성공은 미검증이다.
- 새 수동 클래스의 복호 predicate는 `success` 키가 없는 임의의 비어있지 않은 맵도 성공 처리한다. SDK는 `enc_d_a` 복호까지만 수행하며 SSO 서버 성공 응답의 의미를 제공하지 않는다. 성공 필드를 새로 추정할 수 없어 Batch 강제 중단 조건 3으로 처리했다.
- step-back Skill로 방향을 재검토했다. 응답별 추정 패치를 추가하는 대신 세 경로의 실제 성공·오류 계약을 확정해 검증부를 정리하는 안을 권장한다. 계약 확정 전 소스 수정·실행·커밋·다음 Stage 진입은 없다.

## 5. v3 반영 및 실제 검증 결과

사용자가 선택을 위임한 뒤 엄격 Gson 기대 JSON 완전 동등성·통신 전 기대 설정 검증·무통신 긍정/부정 검사를 반영했다. 부모가 새 코드와 작성자 인계를 대조한 뒤 수정 Java 9파일만 절대경로 `spotlessIdeHook`으로 포맷했다. 공식 IDE hook 문서의 파일 제한 동작을 확인했으며, 적용 명령은 종료 0이다. 이 모드는 `spotlessJava`에서 파일을 처리하므로 `spotlessJavaApply SKIPPED`만 보고 적용을 판단하지 않았고, 이어서 속성 없는 일반 `spotlessCheck` 성공으로 확인했다.

증거는 `.scratch/verification/223/stage1-post/`다.

| 작업 | 결과·근거 |
|---|---|
| 제한 포맷 dry-run·적용 | 각각 종료 0, `format-dry-run.log`, `format.log`, `format-execution.txt` |
| 결합 명령 dry-run | 종료 0, `check-dry-run.log`; 대상 외 테스트·GenTest·게시 없음 |
| 컴파일·Spotless | main compile UP-TO-DATE, 변경 test compile 및 spotlessJavaCheck 실제 실행 성공 |
| 지정 테스트 | **79실행/69통과/10실패/errors 0/skips 0**, 전체 결합 명령 종료 **1** |
| 새 증거 | `check.log`, `check-execution.txt`, XML 15개와 `xml-sha256.txt`; 시작 22:11:55 KST, 종료 22:12:43 KST |

정확한 전체 명령·16개 FQCN 선택자는 `check-execution.txt`에 보존했다. 테스트는 `--offline --console=plain --rerun`으로 실행했다. 계약 9클래스58개, BouncyCastleServiceTest 4개(SEED/ARIA 독립 JCA 비교 포함), MsgCryptoServiceTest의 새 SSO fake 검사와 새 키 검사 2개는 통과했다.

| 실패 클래스 | 실패 메서드 | 분류 |
|---|---|---|
| ClientSecretTest | test_decryptEncSecret, test_decryptSecret1, test_decryptSecret | CBC 패딩 오류 3 |
| InitKeyServiceTest | test_secretInitEncrypt, test_secretInitDecrypt | 고정 기대값 불일치 2 |
| InitKeyServiceTest | test_decryptoByInitKey | CBC 패딩 오류 1 |
| PortableKeyEncryptorTest | test_decreptKeyPair, test_decryptEncSecret | CBC 패딩 오류 2 |
| key.CBCToGCMInitKeyServiceTest | test_privateKeyCBCToGCM, test_clientSecretCBCToGCM | CBC 패딩 오류 2 |

패딩 오류는 XML의 `InvalidCipherTextException: pad block corrupted` 8건, 나머지는 값 비노출 boolean 단언 실패 2건이다. 이 레거시 선택 범위를 변경 전에 실행하지 않았으므로 기존 실패인지 수정 영향인지 확정하지 않는다. 원래 BC-06의 세 실패 테스트는 이번 선택에 포함하지 않았고 아직 복구하지 않았다. 모듈 전체 성공으로 보고하지 않는다.

검증 실패 후에는 XML·로그·해시만 보존·확인하고 소스 보정·재실행을 하지 않았다. Graphify·JAR·Stage 2/3는 미실행이다. Stage 1 미완료로 커밋·자동 승인은 없다. 다음 조건은 중단 결과보고 §7의 실패 진단·범위 보정 재승인이다.

## 6. v4 진단 — 레거시 프로필 확인

사용자 승인 후 실패 코드 경로·현재/초기 커밋을 대조했다. 실패 지점 이전의 입력·호출은 Stage 1에서 바꾸지 않았고, 기존 InitKey 두 단언도 의미가 동일하다. 과거 #139 Stage 1 보고서 51행의 실패 클래스별 건수는 현재10건의 클래스별 건수와 일치하는 부분집합이다. 원본 HEAD 실행이나 메서드 ID 완전 일치를 주장하지 않는다.

부모가 직접 확인한 핵심 이력:

- 최초 커밋 및 `685cf3eeb^`: SecretInitKeyService 기본 SHA512.
- `685cf3eeb`: 기본 SHA256으로 변경, CBC fixture는 갱신하지 않음.
- 최초 기본 블록은 ARIA-CBC였으며 `7cda61fbe`에서 ARIA-GCM으로 변경됨.
- CBC→GCM의 고정 GCM 키 자료는 `7e7e46c8e` 당시와 현재 문자열 해시가 같다. 당시 SHA512·16바이트 파생 IV였고 현재 신규 GCM은 SHA256·12바이트다.
- 이력 관측은 `.scratch/verification/223/stage1-diagnosis/history.txt` 및 직접 Git 조회에 근거한다. 문자열·키 값은 기록하지 않았다.

**P1:** InitKeyServiceTest의 기존 encrypt/decrypt 두 메서드에서 기존 벡터·기대값은 그대로 유지하고 기존 4인자 생성자로 SHA512를 명시했다. 정확한 두 선택자 실행은 **2/2 통과, 종료0**다. 실행은 22:27:21~22:27:30 KST이고 `p1-execution.txt`, `p1.log`, `p1-xml/` 및 해시를 보존했다. 두 고정 벡터 불일치 원인은 현재 기본값과 생성 당시 프로필의 차이로 확인했다. 아직 이 결과로 downstream8건 전체 복구를 주장하지 않는다.

Oracle는 역사적 생성 조건과 P1이 맞으면 테스트 전용 명시 프로필은 승인된 정합성 보정 범위라고 검토했다. 제품 기본값·운영 호환 정책을 바꾸지 않고 기존 공개 overload를 사용한다. 현재 SHA256 기본 동작은 별도 독립 JCA 교차검증으로 고정하고, 남은 각 fixture 의존성을 개별 대조한다.

현재 같은 작성자가 legacy CBC 프로필을 명시하고, 오래된 GCM 키 fixture는 테스트 전용 독립 JCA 역사 recipe로 읽도록 보완 중이다. 신규 GCM 쓰기의 SHA256·12바이트 규칙은 유지한다. 원래 fixture 바이트는 보존하며 자동 탐지·폴백·인증 완화는 없다. 후속 통합 검증은 보완·리뷰 후 실행한다.

## 7. v4 중간 결과와 잔여 단언 진단

역사 프로필 보정과 독립 JCA 계약5건을 함께 실행한 결과는 **84실행/83통과/1실패/errors·skips 0**, 명령 종료1이다(22:40:16~22:40:45 KST). 증거는 `.scratch/verification/223/stage1-repair/`다. 이전 실패10건 중9건이 통과했고, 새 독립 계약5건·기존58계약·SSO fake 모두 통과했다.

남은 사례는 승인된10건 중 PortableKeyEncryptorTest.test_decryptEncSecret 하나다. 이제 두 복호 호출은 성공하지만 Stage 1에서 추가한 두 출처 미확인 샘플의 상호 동등성 단언이 실패한다. 원본은 동일/불일치를 출력만 하던 경로이며, 별개 샘플의 평문이 반드시 같다는 API 계약 근거는 없다.

Oracle는 기존 입력을 보존하고 각 프로필의 **전체 출력**을 SUT의 파싱·파생·복호에 의존하지 않는 독립 JCA 결과로 비교하는 보정은 검증 완화가 아니라고 검토했다. 단순 assertFalse 전환은 하지 않는다. 원래 비교 취지는 별도의 동일 공개 합성 원문을 두 표현으로 독립 생성해 실제 두 SUT 결과가 같은지 확인하는 긍정 회귀로 보존한다.

현재는 명시 승인된10건의 동일 경로 안에서 검사 정합성을 보정하는 진단이다. 신규 실패 ID는0이나 그것만으로 새 회귀를 수용하지 않고 실제 실패 원인·프로필 증거를 대조했다. Stage 완료·커밋·Stage 2 진입은 아직 불가하며 종료0의 정착된 검증이 필요하다. 새로운 제품 회귀·독립 계약 실패·범위 밖 정책 결정이 생기면 즉시 중단한다.
