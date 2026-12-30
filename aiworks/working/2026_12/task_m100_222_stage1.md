# #222 Stage 1 — 정적 키 문자열 구분자 계약

- `m100` · `local/task222` · 기준 HEAD `618acb69cdf8e72d29b4334f052a28d06bc5bce3` · Batch Stage 1/3.
- 수행계획·Batch 및 구현계획·소스 승인 확인. 현재 `STAGE_IMPLEMENTING`, `current_stage: PENDING`. 검증 완료, 부모 검토·단계 커밋 대기. Stage 2에 진입하지 않았다.
- Hyper-Waterfall·Skill Router는 공통 공개 계약 변경을 Full / HIGH로 분류하는 데, 설치된 `java-coding-standards`는 명시 타입·주석·파일 한정 Palantir 적용에 사용했다. DBML·UI는 비대상이며 `now-cm/GLOSSARY.md`·`now-inter/GLOSSARY.md`는 없다.

## 변경 범위

| 파일 | 변경 |
|---|---|
| `DefaultStaticKeyCryptor.java` | 생략·null·콜론은 기본 구분자 유지. 사용자 지정 구분자를 가시 ASCII 문장부호로 검증하고 지원 문자열 인코딩을 조기에 제한한다. 콜론 레코드는 사용자 지정 리더에서 디코딩·키 접근 전에 거부한다. `Pattern.quote`로 같은 리터럴을 읽고 GCM/CBC 분리 의미와 바이트·IV·소유권 경로를 유지한다. |
| `StaticKeyCryptor.java` | 기본 구현에 한해 선택형 구분자의 문자·인코딩 제약과 콜론 자료의 기본 리더 선택을 문서화했다. |
| `StaticKeyCryptorDelimiterContractTest.java` | 별개 인스턴스의 쓰기·읽기로 기본 상호운용, 리터럴/인코딩/제공자 매트릭스, 조기 거부, 바이트 호환 및 레거시 IV/GCM 빈 필드/CBC 후행 구분자를 검증하는 7건을 추가했다. |
| 이 보고서 | 검증 명령·증거 및 커밋 전 상태를 기록한다. |

## 검증 명령과 결과

증거 디렉터리 `$E`:
`/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task222-stage1.CxXvVjnc`

각 `$E/<이름>.meta`에 실제 전체 명령·KST 시작/종료·직접 종료 코드, `.log`에 전체 출력이 있다. 기존 Issue의 증거를 재사용하지 않았다. 테스트와 포맷은 각 본 실행 전에 같은 명령의 `--dry-run`을 수행했다. 테스트 dry-run에는 지정 모듈의 `test`와 의존 컴파일만 있었고 대상 외 테스트·GenTest·게시·서버 작업은 없었다.

```bash
# A: baseline-A 및 after-A
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
# B: baseline-B
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest
# C: after-C
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest --tests com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
# 파일 한정 Palantir: format-core 및 format-bc
core="$PWD/now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service"
bc="$PWD/now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/StaticKeyCryptorDelimiterContractTest.java"
./gradlew --offline --console=plain :now-cm:now-cm-crypto:spotlessJavaApply "-PspotlessIdeHook=$core/impl/DefaultStaticKeyCryptor.java,$core/StaticKeyCryptor.java"
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:spotlessJavaApply "-PspotlessIdeHook=$bc"
# Graphify: graphify
env GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 이름 | dry-run 시작–종료 / 코드 | 본 실행 시작–종료 / 코드 | XML 수집 시작–종료 / 코드 |
|---|---|---|---|
| `baseline-A` | 17:01:12–17:01:15 / 0 | 17:01:45–17:01:47 / 0 | 17:01:47–17:01:48 / 0 |
| `baseline-B` | 17:01:48–17:01:48 / 0 | 17:01:55–17:01:58 / 0 | 17:01:58–17:01:58 / 0 |
| `format-core` | 17:04:09–17:04:10 / 0 | 17:04:19–17:04:20 / 0 | 해당 없음 |
| `format-bc` | 17:04:10–17:04:11 / 0 | 17:04:20–17:04:21 / 0 | 해당 없음 |
| `after-A` | 17:04:21–17:04:21 / 0 | 17:04:29–17:04:31 / 0 | 17:04:31–17:04:31 / 0 |
| `after-C` | 17:04:31–17:04:31 / 0 | 17:04:39–17:04:42 / 0 | 17:04:42–17:04:42 / 0 |
| `graphify` | 해당 없음 | 17:04:49–17:05:33 / 0 | 해당 없음 |

Palantir IDE 훅이 본 실행에서 지정 파일만 검사해 코어 1개·BC 1개에 포맷을 적용했고 별도 Apply는 `SKIPPED`였다. JDK 네이티브 접근·CDS 및 Gradle 10 호환 경고는 로그에 남겼다.

`python3 -I "$E/validate_suites.py" "$E" <이름> <모듈> <테스트 FQCN...>`을 각 테스트 직후 실행했다. 새 시작 마커보다 최신인 XML의 정확한 클래스 집합·시각·건수를 대조하고, 독립 복사본을 `<이름>-xml/`에 보관했다. 행별 XML SHA-256과 시각은 아래 CSV에 있다. 모든 실패·오류·건너뜀은 0이다.

| CSV | 실제 클래스별 건수 | CSV SHA-256 |
|---|---|---|
| `baseline-A.csv` | DefaultAesGcmContractTest 9 | `4fcc14b329f9282ef48397f845d7919e6652ea821bf83b1a99041623248f9b91` |
| `baseline-B.csv` | StaticKeyCryptorIvContractTest 9, CryptoRuntimeSmokeTest 2, MsgProtectionPolicyTest 18 | `323c15233d8449926af7ce49f63b1fcf7ec1b756029e3d5b41ae7ca1cf097bfb` |
| `after-A.csv` | DefaultAesGcmContractTest 9 | `53cc7bbf0a303ba674e0e885447ea8f9991fb8f914b9510c79f14218523e5b22` |
| `after-C.csv` | StaticKeyCryptorIvContractTest 9, CryptoRuntimeSmokeTest 2, MsgProtectionPolicyTest 18, **StaticKeyCryptorDelimiterContractTest 7** | `e3284b39776742415f1cae81b86ac98be0ba5510cb119dadeee4c472761ca8cb` |

Graphify 초기 그래프·질의는 미실행했다. 지정 갱신을 1회 실행해 그래프·보고서·캐시·메타데이터를 Git 무시 `graphify-out/` 내부에 생성했고 해당 폴더에 HTML이 없음을 확인했다. 미분류 305개, SQL 파서 미설치 17개, 구문 경고 180개, 심볼 없음 236개는 추출 범위 경고이며 설치·재시도하지 않았다.

## 범위·예산·남은 게이트

- `git diff --check`, `git diff --cached --quiet`, HEAD·작업 트리 경로 확인, `shasum -a 256` 대조 통과. 승인된 수행계획 `85695f4b87c839ebaff8cc6547b4ca37f3a744e54a62b02ce05ac5d81dd9c082`, 구현계획 `f438175b0aa69437a2833e44dcadd238aefb95b7368fd8b0e5bc465436c32c16`, TODO `a0f971179d22da7864542a880dc19717d556491205f22e7d9241acf9c5c12a19`의 착수 전 바이트와 인덱스는 그대로다.
- Batch 착수 17:00:37 KST. 17:05:43 검증 시점 경과 5분 6초, Stage 1 소유 파일 4개(기존 승인 문서 초안 3개를 합쳐 총 7경로), 커밋 0/6. Git 무시 증거·WSM·그래프·빌드 출력은 제외한다.
- 전체 테스트·GenTest·서버·외부 네트워크·운영 키·Stage 2/3 검증은 미실행했다. 새 사용자 지정 자료는 동일 구분자의 리더가 필요하며 외부 소비자 호환은 확인하지 않았다.
- 다음 게이트: 부모가 증거 및 소유 경로를 대조하고 승인된 Stage 1 커밋을 수행한다. 커밋 전 자동 전이하지 않는다. 최종 승인·통합·Issue 종료는 별도다.
