# #217 Stage 2 — AES·PBKDF2 기본 테스트의 회귀 단언

| 항목 | 내용 |
|---|---|
| Issue | [GitHub #217](https://github.com/NowOne/now-msa/issues/217) · V1.0.0 (`m100`) |
| 작업 위치 | `local/task217` · Stage 1 기준 `8a7198eaa9b2321050156367abceeea5efce83ca` |
| 절차 | Full / Interactive · HIGH · Stage 2/3 |
| 승인 근거 | 직전 Stage 2 착수 승인 요청에 작업지시자 “승인” 회신 |
| 근거 문서 | [구현계획 v1](../../plans/2026_12/task_m100_217_impl.md), [Stage 1 보고](task_m100_217_stage1.md) |
| 상태 | **Stage 2 지정 검증 통과 · 결과 및 해당 파일의 로컬 커밋 승인 확인** |

## 1. 변경 범위

기본 암호 모듈에 있는 `EnumTest`와 `PasswordHashTest`만 변경하는 단계다. 운영 알고리즘·정책, 런타임 의존성 및 #216 작업공간은 변경 대상이 아니다. AES 열거형 계약 검증은 #219의 실제 GCM 암복호화 검증과 구분한다.

- `EnumTest.java`: AES CBC/NOPAD, CBC/PKCS5, GCM/NOPAD의 알고리즘·모드·패딩을 단언하며 암복호화를 실행하지 않는다.
- `PasswordHashTest.java`: [RFC 7914 §11](https://www.rfc-editor.org/rfc/rfc7914#section-11)의 첫 PBKDF2-HMAC-SHA256 벡터와 반복 파생 결과의 일치, 다른 입력의 불일치를 단언한다. `hashPassword` 기본 계약의 SHA-256·256비트·600,000회는 기본 옵션을 바꾸지 않고 별도 JCA 계산과 비교했다. 테스트 실패 메시지에는 값을 포함하지 않으며 임시 배열과 파생 결과는 정리한다. 이전 출력문은 제거했다.

## 2. 검증 결과

다음 명령은 모두 종료 코드 `0`이다.

```bash
testdir="$PWD/now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --tests 'com.nowone.cm.crypto.EnumTest' --tests 'com.nowone.cm.crypto.PasswordHashTest' --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto:spotlessJava "-PspotlessIdeHook=$testdir/EnumTest.java,$testdir/PasswordHashTest.java"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --tests 'com.nowone.cm.crypto.EnumTest' --tests 'com.nowone.cm.crypto.PasswordHashTest'
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
git diff --check
```

| 확인 대상 | 결과 |
|---|---|
| 작업 그래프·정적 범위 | 생성 태스크와 부수 테스트 태스크 없음. 변경은 지정 Java 테스트 두 파일. Palantir `IS CLEAN`, 공백 오류 없음. |
| 지정 테스트 | `EnumTest` 1건과 `PasswordHashTest` 3건, **총 4건 통과·실패·오류·스킵 0건**. 이전 기준선의 SLF4J 클래스 초기화 오류로 막히지 않고 테스트 본문을 실행했다. 공개 벡터는 별도 `hashlib` 계산과도 대조했다. |
| 테스트 출력 | 두 XML의 표준 출력은 비어 있다. 표준 오류에는 SLF4J의 제공자 미설치에 따른 NOP 안내만 있었다. |
| Graphify | 작업 워크트리의 그래프·보고서 갱신 성공, HTML 없음. 일부 SQL·Gradle 추출 경고는 기존과 같은 별개 사항이다. |

- XML: `now-cm/now-cm-crypto/build/test-results/test/TEST-com.nowone.cm.crypto.EnumTest.xml`, `now-cm/now-cm-crypto/build/test-results/test/TEST-com.nowone.cm.crypto.PasswordHashTest.xml`.
- 로그: 승인된 임시 경로의 `task217-stage2.YTcOI5/`와 `task217-stage2-graphify.7OtLhg`.
- Hyper-Waterfall, Skill Router, Java Coding Standards, Verification Planning을 적용했다. 이번 단계에는 BC 재실행, 전역 테스트, 운영·외부 시스템 접근, #216 반영이 포함되지 않는다.

## 3. 다음 승인

2026-12-07 작업지시자가 Stage 2 결과와 두 테스트 및 보고서의 로컬 커밋을 승인했다. Stage 3의 최종 회귀 확인·취급 문서 작성과 #216 작업공간 반영은 이 승인에 포함되지 않는다.
