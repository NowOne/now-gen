# #222 Stage 3 — 인증서 Javadoc과 암호 런타임 가이드

- `m100` · `local/task222` · Batch Stage 3/3 · 기준 HEAD `1ed5c03e09365a8363ad14370c0634b6459928ab`. Stage 1·2는 각각 `cf293512ca007a60e65dff7e23992b848b0e186f`, `1ed5c03e09365a8363ad14370c0634b6459928ab`로 부모 검토·Oracle 검토 및 커밋을 거쳐 사전 일괄 승인됐다.
- 현재 `STAGE_IMPLEMENTING` / `hold: NONE` / `current_stage: PENDING`. 지정 검증 완료, 부모 검토·단계 커밋 대기다. 최종 보고·최종 문서 커밋은 아직 승인 요청하지 않는다.
- Hyper-Waterfall·Skill Router의 Full / HIGH 범위와 `java-coding-standards`를 유지했다. 루트·`now-cm` 지침, 아키텍처·소스 생성 제한·암호 런타임 가이드와 구현계획 §3–5를 확인했다. DBML·UI는 비대상이다.

## 변경 및 정적 대조

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/SelfSignedCertificateService.java` | `generate` 3·4·5인자와 `generateToPem` 3·4인자의 Javadoc 5개만 수정했다. 기본 `SHA256withRSA`와 RSA 키 쌍, 명시 알고리즘과 호환 키 쌍, BC 비 CA 위임, `X509Certificate`/PEM 반환을 실제 선언에 맞췄다. |
| `docs/manual/security/crypto-verification.md` | #222 절만 추가했다. 구분자 리더 선택·레거시 IV, 기본 JDK 자가검증의 좁은 범위, 인증서 문서 계약과 실제 검증 범위를 기록했다. |
| 이 보고서 | 위임 경로, 명령·종료 코드·검증 증거, 커밋 대기 상태를 기록한다. |

`AbstractSelfSignedCertificateService.generate(dn, pair, days)`는 `SHA256withRSA`로 4인자 `generate`에 위임한다. `BcSelfSignedCertificateService.generate(dn, keyPair, days, algorithm)`는 5인자 메서드에 `false`를 전달하고, 5인자 구현은 전달 알고리즘으로 서명하고 `isCA`에 따라 확장을 구성한다. 추상 구현의 두 `generateToPem`은 각각 대응하는 `generate` 호출을 `convertToPem`에 넘기며 `PemUtil`이 인증서 PEM을 반환한다. 구현체·서명·검증·확장·키 소유권은 수정하지 않았다.

`GIT_OPTIONAL_LOCKS=0 python3 -I "$E/verify_scope.py"`는 HEAD와 수정본 각각에서 정확히 Javadoc 5개를 제거한 뒤 나머지 **Java 바이트가 완전히 같은지** 대조했다. 기존 가이드 전체 바이트가 새 파일의 접두부로 보존됐고 바로 뒤에 #222 절만 추가됐음을 확인했다. `git diff --check`, `git diff --cached --quiet`, 허용 경로·HEAD·수행/구현계획·TODO·최종 중단 초안 해시 대조도 모두 통과했다.

## 지정 검증 D→C→E→F

`$E` = `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task222-stage3.Jf47njLY`. 각 `<이름>.meta`에 인자를 포함한 실제 명령·KST 시작/종료·직접 종료 코드, `.log`에 전체 출력이 있다. 모든 Gradle 명령은 동일 명령의 `--dry-run`을 먼저 확인했다. 지정 테스트와 의존 컴파일 외 테스트·GenTest·게시·서버 작업은 없었다.

```bash
file="$PWD/now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/SelfSignedCertificateService.java"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:spotlessJavaApply "-PspotlessIdeHook=$file"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest --tests com.nowone.cm.crypto.DefaultSelfTestContractTest
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest --tests com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
./gradlew --offline --console=plain :now-cm:now-cm-security-cert-bc:compileJava --rerun
"$JAVA_HOME/bin/javadoc" --version
"$JAVA_HOME/bin/javadoc" -Xdoclint:all,-missing -Werror -encoding UTF-8 -d now-cm/now-cm-crypto/build/task222-javadoc now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/SelfSignedCertificateService.java
python3 -I "$E/validate_suites.py" "$E" stage3-D now-cm-crypto com.nowone.cm.crypto.DefaultAesGcmContractTest com.nowone.cm.crypto.DefaultSelfTestContractTest
python3 -I "$E/validate_suites.py" "$E" stage3-C now-cm-crypto-bc com.nowone.cm.crypto.StaticKeyCryptorIvContractTest com.nowone.cm.crypto.CryptoRuntimeSmokeTest com.nowone.cm.crypto.MsgProtectionPolicyTest com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
env GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 이름 | dry-run (KST / 코드) | 본 실행 (KST / 코드) | 격리 XML 수집 (KST / 코드) |
|---|---|---|---|
| `format-core` | 17:21:20–17:21:21 / 0 | 17:21:47–17:21:48 / 0 | 해당 없음 |
| `stage3-D` | 17:21:48–17:21:49 / 0 | 17:21:57–17:21:58 / 0 | 17:21:58–17:21:59 / 0 |
| `stage3-C` | 17:21:59–17:21:59 / 0 | 17:22:08–17:22:10 / 0 | 17:22:10–17:22:10 / 0 |
| `stage3-E` | 17:22:10–17:22:11 / 0 | 17:22:19–17:22:20 / 0 | 해당 없음 |
| `javadoc-version` | 해당 없음 | 17:22:20–17:22:20 / 0 | 해당 없음 |
| `stage3-F` | 해당 없음 | 17:22:20–17:22:21 / 0 | 해당 없음 |
| `graphify` | 해당 없음 | 17:22:30–17:23:26 / 0 | 해당 없음 |
| `scope` / `scope-after` | 해당 없음 | 17:21:48–17:21:48 / 0, 17:23:26–17:23:27 / 0 | 해당 없음 |

- **D 17건:** `DefaultAesGcmContractTest` 9, `DefaultSelfTestContractTest` 8. `stage3-D.csv`의 SHA-256은 `b89a0c51830be5085f311739d4f5d876f1e1a7ca10db18ca10ebb3837298dcc7`.
- **C 36건:** `StaticKeyCryptorIvContractTest` 9, `CryptoRuntimeSmokeTest` 2, `MsgProtectionPolicyTest` 18, `StaticKeyCryptorDelimiterContractTest` 7. `stage3-C.csv`의 SHA-256은 `595743c7dce4696490c48ebba35aca5f97bafc65798368da6402f61f62cb7a67`.
- 실패·오류·건너뜀은 모두 0이다. 시작 마커 이후의 새 XML만 원래 이름으로 `stage3-D-xml/`, `stage3-C-xml/`에 복사했다. 클래스 집합·건수·XML 시각·mtime·XML SHA-256은 CSV에 있다. 이전 단계 XML을 재사용하지 않았다.
- Palantir IDE 훅에서 지정 인터페이스 한 파일이 `IS CLEAN`이었고 별도 Apply 태스크는 `SKIPPED`였다. Gradle의 네이티브 접근·CDS·Gradle 10 호환 경고를 로그에 보존했다.
- E에서는 인증서 BC 구현 `compileJava`가 실제 실행됐다. F는 `JAVA_HOME`의 JDK 25.0.2로 단일 인터페이스만 검사했다. 외부 클래스패스를 지정하지 않았고 `-Werror`에서 경고 없이 완료했다. 생성된 Javadoc HTML은 Git 무시 `now-cm/now-cm-crypto/build/task222-javadoc/`에만 있다.
- Graphify는 1회 새로 실행했고 44,002 노드·105,962 엣지를 보고했다. 출력은 Git 무시 `graphify-out/` 내부이며 이 경로에 HTML은 없다. 미분류 305·SQL 파서 미설치 17·구문 경고 180·심볼 없음 236·커뮤니티 라벨 변경은 추출 경고로 기록했으며 설치·라벨 갱신·재실행은 하지 않았다.

## 예산·미실행·남은 게이트

Batch 착수 17:00:37 KST, 17:23:27 KST 점검 기준 22분 50초 경과(기한 19:00:37). Stage 1~3 소유 11개와 보존 중인 초안 4개 합계 15/30경로, 커밋 2/6건이다. WSM·증거·Graphify·빌드 출력은 예산에서 제외한다.

실제 인증서 발급·운영 키·전체 테스트·GenTest·서버·외부 연동·Git 쓰기는 미실행이다. 부모가 Stage 3의 허용 파일 3개와 증거를 검토하고 승인된 단계 커밋을 수행해야 다음 상태로 전이할 수 있다. 현재 단계와 최종 보고 승인 상태는 `PENDING`이다.
