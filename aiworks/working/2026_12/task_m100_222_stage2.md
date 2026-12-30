# #222 Stage 2 — JDK 자가검증

**재개:** 사용자 응답 “승인”으로 2026-12-08 17:12:01 KST에 `BLOCKED`를 해제했다. `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/param/AbstractCryptoParam.java` 및 `CryptoParam.java:21` 상속 관계를 실제 확인했으며 사전 점검은 종료 0이었다. 기존 계획·HEAD·초안 해시·예산은 바뀌지 않았다. 아래 중단 기록은 이력이다.

**현재:** 구현·지정 검증 완료, 부모 검토·커밋 대기. `m100` · `local/task222` · Stage 2/3 · 상태 `STAGE_IMPLEMENTING` / `hold: NONE` / `current_stage: PENDING`.

## 구현 범위

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/impl/DefaultCryptoService.java` | 현재 인스턴스의 AES-128 CBC/NoPadding·CBC/PKCS5Padding·GCM/NoPadding 암복호를 독립 공개 기지값과 대조한다. 변조된 GCM 태그는 정확한 `CRYPTO_ERROR` 및 직접 `AEADBadTagException`일 때만 예상 거부로 인정한다. 유효성 불일치·런타임 예외는 false, JVM Error는 전파하며 입력·키·IV·비교 자료·결과를 정리한다. |
| `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/CryptoService.java` | 자가검증은 구현별 범위이며 기본 JDK의 AES 부분 검사 결과를 다른 구현 또는 제공자 전체 보증으로 해석하지 않도록 설명한다. |
| `now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto/DefaultSelfTestContractTest.java` | 실제 JDK 반복·경계 위임·정상 경로 예외·불일치·항등·태그 거부 식별·Error 전파·버퍼 정리 8건을 추가했다. |
| 이 보고서 | 재개 증거와 Stage 2 직접 실행 결과를 기록한다. |

공통 API 변경으로 Full / HIGH를 유지했고, 앞서 확인한 Hyper-Waterfall·Skill Router 및 설치된 `java-coding-standards`를 적용했다. 클래스명 기반 이름·명시 타입·한국어 주석 및 파일 한정 Palantir를 적용했다. 인증서·BC 구현·별도 JCA 자가검증·초기화·전역 제공자 변경은 없다. 기존 최종 중단 초안에는 재개 상태와 시각만 추가했다.

## 실제 검증

증거 경로 `$E`는 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task222-stage2.aUysdlu6`이다. 최초 중단 때 만든 빈 디렉터리를 재개 이후 실행 증거에 사용했다. 각 `$E/<이름>.meta`에 인자를 포함한 전체 명령, 시작·종료와 직접 종료 코드, `.log`에 전체 출력이 있다. D·C·Palantir 모두 동일 명령의 `--dry-run`을 먼저 확인했다. 지정 테스트와 의존 컴파일 외 테스트·GenTest·게시·서버 작업은 없었다.

```bash
base="$PWD/now-cm/now-cm-crypto/src"
scope="$base/main/java/com/nowone/cm/crypto/service/impl/DefaultCryptoService.java,$base/main/java/com/nowone/cm/crypto/service/CryptoService.java,$base/test/java/com/nowone/cm/crypto/DefaultSelfTestContractTest.java"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:spotlessJavaApply "-PspotlessIdeHook=$scope"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest --tests com.nowone.cm.crypto.DefaultSelfTestContractTest
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest --tests com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
python3 -I "$E/validate_suites.py" "$E" stage2-D now-cm-crypto com.nowone.cm.crypto.DefaultAesGcmContractTest com.nowone.cm.crypto.DefaultSelfTestContractTest
python3 -I "$E/validate_suites.py" "$E" stage2-C now-cm-crypto-bc com.nowone.cm.crypto.StaticKeyCryptorIvContractTest com.nowone.cm.crypto.CryptoRuntimeSmokeTest com.nowone.cm.crypto.MsgProtectionPolicyTest com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
env GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 이름 | dry-run (KST / 종료) | 본 실행 (KST / 종료) | 격리 XML 수집 (KST / 종료) |
|---|---|---|---|
| `format-core` | 17:14:15–17:14:16 / 0 | 17:14:42–17:14:43 / 0 | 해당 없음 |
| `stage2-D` | 17:14:43–17:14:43 / 0 | 17:14:55–17:14:56 / 0 | 17:14:56–17:14:56 / 0 |
| `stage2-C` | 17:14:56–17:14:57 / 0 | 17:15:06–17:15:09 / 0 | 17:15:09–17:15:09 / 0 |
| `graphify` | 해당 없음 | 17:15:09–17:16:09 / 0 | 해당 없음 |

- D: `DefaultAesGcmContractTest` 9 + `DefaultSelfTestContractTest` 8 = **17건**. `stage2-D.csv` SHA-256: `d12dee618f3ab5293e364fc0a975b7f31734c4e47ce4aa883463220371581cfd`.
- C: `StaticKeyCryptorIvContractTest` 9 + `CryptoRuntimeSmokeTest` 2 + `MsgProtectionPolicyTest` 18 + `StaticKeyCryptorDelimiterContractTest` 7 = **36건**. `stage2-C.csv` SHA-256: `896094ff5cf1bf6367ad4e319cef8dcb696d304ba0e51c08e12cc1beab2049d7`.
- 각 실행의 시작 마커 이후 XML만 원래 이름으로 `stage2-D-xml/`·`stage2-C-xml/`에 복사했다. 클래스 집합·XML 시각·파일 mtime·건수 및 각 XML SHA-256은 CSV에 있다. 모든 실패·오류·건너뜀 0. A/B 기준선은 다시 실행하지 않았으며, Stage 1 XML을 Stage 2 증거로 복사하지 않았다.
- Palantir IDE 훅은 지정 3개 중 2개에 포맷을 적용했다. 별도 Apply 태스크는 `SKIPPED`였고 JDK 네이티브 접근·CDS·Gradle 10 호환 경고는 로그에 보존했다.
- Graphify 1회. 43,998 노드·105,949 엣지, Git 무시 `graphify-out/` 내부만 변경. 해당 폴더에 HTML 없음을 확인했다. 미분류 305, SQL 파서 미설치 17, 구문 경고 180, 심볼 없음 236, 커뮤니티 라벨 변경은 추출 경고로 기록했다. 설치·라벨 갱신·재실행은 하지 않았다.

`git diff --check`, `git diff --cached --quiet`, `git rev-parse HEAD` 비교, `git check-ignore -- graphify-out/graph.json graphify-out/GRAPH_REPORT.md`, Graphify HTML·추적 경로 부재 검사, `shasum -a 256` 및 `GIT_OPTIONAL_LOCKS=0 git status --porcelain=v1 --untracked-files=all` 정적 점검은 0이었다. HEAD·인덱스·계획·TODO 바이트 및 Stage 1 소유 파일은 그대로다. 17:16:19 KST 점검 기준 Batch 착수 후 15분 42초, 기한 19:00:37, Stage 1·2 소유 8개와 계획/TODO/최종 중단 초안 4개 합계 12/30, 커밋 1/6이다. Git 쓰기·Stage 3·전체 테스트·GenTest·서버·외부 연동은 미실행이다.

**다음 게이트:** 부모가 Stage 2 증거와 허용 파일 4개를 검토하고 승인된 로컬 커밋을 수행한다. 이 보고서 자체로 다음 단계에 진입하지 않는다.

## 최초 중단 이력

**중단 (`BLOCKED`) — 소스 변경 전 읽기 명령의 경로 지정 오류.** 2026-12-08 17:09:33 KST에 기록했다. 읽기 대상을 다시 찾거나 검증을 재시도하지 않았다. 부모가 원인과 경로를 확인한 후 작업지시자의 명시적 재개 승인이 필요하다.

- `m100` · `local/task222` · Stage 2/3 · `STAGE_IMPLEMENTING`, `current_stage: PENDING`.
- Stage 1은 부모 경로·17개 명령 메타데이터·신규 XML A9/C36·해시·HTML 부재 확인 및 Oracle 독립 계약 검토 통과 후 `cf293512ca007a60e65dff7e23992b848b0e186f`로 17:08:20 KST에 커밋됐다.
- 착수 전 `git rev-parse HEAD`, `git show --format= --name-only HEAD`, `GIT_OPTIONAL_LOCKS=0 git status --porcelain=v1 --untracked-files=all`, `git diff --cached --quiet` 및 `shasum -a 256` 대조가 포함된 명령 묶음은 종료 0이었다. HEAD는 Stage 1 커밋이며 인덱스와 사용자 초안 3개는 그대로였다.
- 승인 문서 SHA-256: 수행계획 `85695f4b87c839ebaff8cc6547b4ca37f3a744e54a62b02ce05ac5d81dd9c082`, 구현계획 `f438175b0aa69437a2833e44dcadd238aefb95b7368fd8b0e5bc465436c32c16`, TODO `a0f971179d22da7864542a880dc19717d556491205f22e7d9241acf9c5c12a19`.

### 중단 당시 오류 및 미실행

```sh
cat 'now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/param/AbstCryptoParam.java'
grep -n 'getMsgBytes\|getEncMsgBytes' 'now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/param/AbstCryptoParam.java'
```

두 명령이 `No such file or directory`를 보고했다. 개별 직접 종료 코드는 수집되지 않았다. 마지막 `git diff --check`가 실행되어 묶음의 종료는 0이었으나 하위 읽기 실패를 통과로 보지 않았다. 경로는 작업 에이전트가 잘못 지정했으며 제품 소스나 테스트의 결함을 입증하는 결과가 아니다.

Stage 2 Java 파일은 수정하지 않았다. 파일 한정 Palantir, D→C dry-run·본 실행, XML·CSV 수집, Graphify는 모두 미실행이다. Stage 2 전용 증거용 임시 디렉터리 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task222-stage2.aUysdlu6`는 생성했으나 실행 증거는 없다. Git 쓰기·커밋·원격·Stage 3 진입은 하지 않았다.

Batch 예산: 17:00:37 KST 착수, 중단 기록 기준 8분 56초 경과, 기한 19:00:37 KST. 마지막 성공 Stage 커밋은 1/6이며 Stage 2에서 작성한 버전 관리 파일은 이 보고서와 중단 초안뿐이다.
