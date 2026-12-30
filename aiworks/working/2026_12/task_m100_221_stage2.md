# #221 Stage 2 완료보고서 — 수신 보호·생성 시각 검증

- GitHub NowOne/now-msa #221 · `V1.0.0 (m100)` · `local/task221` · Stage 1 기준 커밋 `c598fa3dfd83e289771aa79a6cce4c3ef02853ad`.
- Full / HIGH · Batch Stage 2 · `STAGE_IMPLEMENTING` · 구현과 지정 검증 완료, 부모 검토·단계 커밋 대기. `current_stage`는 `PENDING`이다.
- 수행계획 v1 §4의 `batch 모드 승인`과 구현계획 v1의 `승인`에 따라 Stage 1 커밋·검증을 부모가 대조하고 Stage 2에 진입했다. Stage 3, 운영 배포, 통합, Issue 종료에는 착수하지 않았다.

## 변경 범위

| 경로 | 변경 |
|---|---|
| `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/msg/MsgDecrypt.java` | 신뢰된 빌더의 MAC·신선도 옵션, 명시 모드 검증, CBC의 MAC 필수화, 본문 복호 전 공통 MAC 검사와 필수 신선도의 문자열 거부, 인증 이후 맵 시각 검사. 생성 시각 DEBUG 값을 제거했다. |
| `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/MsgProtectionPolicyTest.java` | Stage 1 테스트 8개를 유지하고 Stage 2 계약 10개를 추가했다. 실제 JDK·BC의 지원 조합 6개와 제공자 폴백 부재, 키 해제 전 설정 거부, 본문 복호 전 MAC·문자열 정책, GCM 인증 우선, 신선도 및 호환 경계를 검증했다. |
| `aiworks/working/2026_12/task_m100_221_stage2.md` | 이 보고서. |

두 보호 옵션의 기본값은 false다. 보호 설정의 허용 모드는 AES/ARIA-GCM 및 AES/ARIA-CBC/PKCS5이며, 제공자 지원 범위를 바꾸지 않는다. 강제 시각 검사는 인증된 평문의 epoch 밀리초를 한 번 읽은 현재 시각과 비교한다. 기본 120초 이내 및 미래 30초 이내의 양쪽 경계를 포함하며, `Instant`로 비교해 정수 오버플로를 피한다. 시간 필드 오류를 입력 반향 없는 `HTTP_CALL_TIME_OUT`으로 분류하되 다른 JSON 오류는 보존한다. 호환 맵은 빈 시각 생략, 시각 검사 비활성화 및 미래 상한 없음과 기존 비어 있지 않은 입력의 구문 검사 순서를 유지한다.

수신 코드가 옵션을 설정해야 하며 기존 서비스 호출에 강제 정책을 연결하지 않았다. 새 보호 정책은 `decrypt()`/`decryptString()`의 계약이고 저수준 도우미나 키 번들은 보호 판정이 아니다. 신선도는 재전송 방지를 보장하지 않는다. Hyper-Waterfall·Skill Router의 HIGH 검증, 소스 생성 워크플로, java-coding-standards 및 승인 구현계획 §4~5를 적용했다.

## 지정 검증

모든 Gradle 명령은 `./gradlew --offline --console=plain`을 사용했다. 각 명령 직전 fresh `--dry-run`에서 대상 모듈의 작업 그래프와 지정 테스트 태스크만을 확인했다. GenTest·게시 작업은 없었다.

| 순서 | 지정 태스크와 인수 | KST 본 실행 | dry-run / 실행 / XML |
|---|---|---|---|
| A | `:now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest` | 15:05:54–15:05:55 | 0 / 0 / 0 |
| D | `:now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest` | 15:06:03–15:06:06 | 0 / 0 / 0 |
| C | `:now-cm:now-cm-webmvc:test --rerun --tests com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest` | 15:06:13–15:06:16 | 0 / 0 / 0 |

| XML 클래스 증거 | 건수 | SHA-256 |
|---|---:|---|
| `DefaultAesGcmContractTest` | 9 | `d5f10b100d9ad7c260f4ffd9f8010cd45c430a5e4fe6f9f9ea62f5bc25840458` |
| `BouncyCastleGcmContractTest` | 6 | `8383972fb246b9dacfad45e618d5767e2a83d07b97028dd4f361f4317923a2ca` |
| `MsgProtectionPolicyTest` | 18 (기존 8 + 신규 10) | `922cf26015747d95ab3e2f716175933caf6c7d2e12992b4b653fdb53dec56ff8` |
| `AbstractHttpDataCryptoServiceTest` | 8 | `cb5a6d7640fb6a4441a7162cdd0d0e6b40e029f8e0db664eace3e5a13c6a70a0` |

총 41건이며 실패·오류·건너뜀은 모두 0건이다. 실행별 새 XML을 다른 실행 전에 복사하고 `python3 -I .../validate_suites.py`로 XML 파일·클래스 집합, 마커보다 새 파일, 건수 및 해시를 확인했다. Stage 1 결과는 건수·기존 테스트 이름의 대조에만 사용했다. 정책 테스트 XML에 선언된 18개 이름이 정확히 일치하며 이전 이름 8개가 모두 포함됐다.

파일 한정 Palantir는 코어 `MsgDecrypt.java`, BC `MsgProtectionPolicyTest.java` 각 한 파일에 대해 모듈의 `spotlessJavaApply "-PspotlessIdeHook=<해당 파일 절대 경로>"`를 dry-run 후 적용했다. 두 dry-run 및 본 실행 종료 코드 모두 0이다. 각 모듈의 IDE 훅에서 해당 파일을 직접 반영해 Apply는 SKIPPED였다. Gradle 네이티브 접근·Gradle 10 호환 경고는 증거 로그에 보존했다.

`GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 15:06:16–15:07:14 KST에 한 번 실행해 종료 0이었다. `graphify-out/graph.json`, `GRAPH_REPORT.md` 및 내부 캐시·메타데이터만 존재하며, 전체 3,331파일이 Git 무시 대상이고 HTML은 없다. 결과는 43,882 노드, 105,584 간선, 2,217 커뮤니티다. 기존 유형의 미분류 305파일, SQL 파서 미설치에 따른 17파일 제외, 구문 오류 가능 180파일, 심볼 미추출 236파일 경고가 있었다. 광역 탐색이나 별도 그래프 질의는 하지 않았다.

정확한 `.command`·`.exit`·`.start`·`.end`·`.marker`·`.log`, 복사 XML과 CSV, 정책 테스트 이름·그래프 출력 목록은 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task221-stage2.g7Hhlthr`에 보존했다. 전체 빌드·전체 테스트·GenTest·localhost HTTP·외부 실행을 하지 않았다. `git diff --check`, 미추적 파일 공백, HEAD·인덱스 불변 및 허용 경로를 대조했다. 스테이징 후 검증은 부모 커밋 단계에 남겨 두었다.

## 예산 및 다음 조건

14:48:18 KST Batch 착수부터 15:07:32 KST까지 19분 14초다. Stage 2 변경 3경로, 누적 고유 Stage 경로 7개(기존 착수 문서 3개 포함 시 10개), 커밋 1개로 120분·30파일·6커밋 한도 이내다. 부모가 Stage 2 diff·증거·보고서를 검토하고 지정 3경로만 커밋해야 한다. 성공 커밋과 자동 전이 요건을 확인하기 전에는 Stage 3에 진입하지 않는다.
