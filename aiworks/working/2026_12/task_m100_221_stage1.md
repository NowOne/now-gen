# #221 Stage 1 완료보고서 — 메시지 MAC 발급·호환 검증

- GitHub NowOne/now-msa #221 · `V1.0.0 (m100)` · `local/task221` · 기준 HEAD `a763bf7fca4176d8ffc5e9ccf480fcaa8b8211df`.
- Full / HIGH · Batch Stage 1 · `STAGE_IMPLEMENTING` · 구현과 지정 검증 완료, 부모 검토·단계 커밋 대기. `current_stage`는 `PENDING`이며 Stage 2에는 착수하지 않았다.
- 수행계획 v1의 `batch 모드 승인` 및 구현계획 v1의 `승인`을 WSM에 기록했다. 문서 해시와 범위가 승인본과 일치하며, Stage 커밋은 부모가 수행한다. 운영 배포·통합·Issue 종료 승인은 포함되지 않는다.

## 변경 범위

| 변경 파일 | 결과 |
|---|---|
| `DefaultMsgCryptoService.java` | 기존 공개 `isMac` 값을 송신 빌더에 전달한다. 서비스 시그니처와 기존 수신 기본값은 유지한다. |
| `MsgEncrypt.java` | 기본값 false. true이면 암호문과 IV의 전체 문자열에 MAC을 발급해 RSA 키 봉투 작성 전에 `enc_d_a_m`에 넣는다. 지원 인코딩은 BASE64URL·BASE64·HEX다. MAC 요청 시 raw 문자열 및 NONE·BASE62 조합은 암호화 전에 거부한다. 암호문과 암호화 키 로그를 제거했다. |
| `AbstractMsgCrypt.java` | 기존 유효 키 처리·설정 알고리즘·UTF-8 입력을 공유하고 HMAC에 키 유래 IV를 만들지 않는다. 사본·디코드·결과·파라미터를 정리한다. trim 후 빈 값은 생략하고 불량 태그 디코드 및 불일치만 `VERIFY_MAC_INVALID`로 정규화한다. HMAC 설정·제공자 오류 및 `isThrow=false` 규약은 보존한다. |
| `MsgDecrypt.java` | 키 봉투 값의 DEBUG 출력만 제거했다. 보호 플래그·시각 검사·운영 복호 동작은 이번 단계에서 변경하지 않았다. |
| `MsgProtectionPolicyTest.java` | 합성 데이터와 실제 JDK/BC, 독립 JCA MAC, 임시 RSA로 8개 계약을 확인한다. 별도 MAC 오류가 본문 복호보다 먼저 실패하는 것과, 별도 MAC이 없어도 유효해도 잘못된 GCM 태그는 거부됨을 구분한다. 값 자체는 단언에 출력하지 않는다. |
| `aiworks/working/2026_12/task_m100_221_stage1.md` | 이 보고서. |

Hyper-Waterfall·Skill Router로 공통 보안 변경을 HIGH로 다뤘으며, 소스 생성 규칙과 설치된 java-coding-standards(명시 타입, 계약 설명, 테스트 설명)를 적용했다. 별도 로컬 검증 계획 Skill은 발견되지 않아 승인 구현계획 §4~5의 지정 절차를 적용했다. 스키마·엔티티 생성과는 무관하다.

## 검증

아래 각 명령은 `./gradlew --offline --console=plain`으로 시작한다. 동일 인자에 `--dry-run`을 붙여 먼저 실행하고, 허용된 모듈 의존 빌드 및 지정 테스트 태스크만 있으며 GenTest·게시가 없음을 확인한 후 본 실행했다. 앞선 승인 외 dry-run은 기준선으로 쓰지 않았다.

| ID | 태스크 및 옵션 |
|---|---|
| A | `:now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest` |
| B | `:now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest` |
| C | `:now-cm:now-cm-webmvc:test --rerun --tests com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest` |
| D | `:now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest` |

| 순서 | KST 시작–종료(본 실행) | dry-run / 본 실행 / XML 검증 | 실행 건수 |
|---|---|---|---|
| 변경 전 A | 14:49:15–14:49:19 | 0 / 0 / 0 | JDK 9 |
| 변경 전 B | 14:49:35–14:49:37 | 0 / 0 / 0 | BC 6 |
| 변경 전 C | 14:50:08–14:50:13 | 0 / 0 / 0 | MVC 8 |
| 변경 후 A | 14:55:07–14:55:08 | 0 / 0 / 0 | JDK 9 |
| 변경 후 D | 14:55:26–14:55:28 | 0 / 0 / 0 | BC 6, 새 정책 8 |
| 변경 후 C | 14:55:44–14:55:47 | 0 / 0 / 0 | MVC 8 |

모든 지정 XML의 실패·오류·건너뜀은 0건이다. `python3 -I .../validate_suites.py`가 실행 마커보다 새 파일, 정확한 이름·클래스 집합, 테스트 건수 및 기준 대비 감소 없음, SHA-256을 확인했다. 새 XML을 다음 테스트 전에 복사했다.

| XML 증거 | SHA-256 |
|---|---|
| baseline-A/JDK | `f2f7e4e4d7266675142654145542aecb25a6826202c9be5f7d765dae26191c9e` |
| baseline-B/BC | `07206f4153b415053eb1c69bbe2ebb792a159310925ef35b4cc5fecc0d2bfa95` |
| baseline-C/MVC | `1a50eb0fcae47d3fc5ad1f382dd88f3c04b5c65263d48ab91475e2efd4134d9f` |
| after-A/JDK | `7789652822e8cd6fdc820203b7bb586575d92c5830503ad5981b254afe431a41` |
| after-D/BC | `a775c0729812245cd2d984364c1ed2cf98e8a89886e3607e0a09f14d8402880e` |
| after-D/새 정책 | `943a00fe0c883a3121a89bd4337cb67105e33a6c685319472c25a81c126f54a8` |
| after-C/MVC | `80dd449f6d6fa5ca3fc7f32b50b42c16984c7fe48826853eab1fadd61d6fe9a1` |

파일 한정 포맷은 각 모듈의 `:now-cm:<모듈>:spotlessJavaApply "-PspotlessIdeHook=<해당 모듈의 Stage 1 Java 파일 절대 경로>"`를 같은 접두어로 실행했다. 코어 4파일(쉼표 구분), BC 신규 1파일에 대해 dry-run과 본 실행 모두 0이다. IDE 훅이 본 작업에서 코어 1개와 BC 1개를 직접 반영했고 별도 Apply 작업은 SKIPPED였다. Gradle의 네이티브 접근 제한·Gradle 10 호환 경고는 로그에 보존했다.

`GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`는 14:55:54–14:56:40 KST 1회 실행해 종료 0이었다. `graphify-out/graph.json`과 `GRAPH_REPORT.md` 및 내부 보조 파일만 생성됐다. 전체 3,328파일이 Git 무시 대상이며 추적 파일 또는 HTML은 없다. 그래프는 43,853 노드·105,437 간선·2,209 커뮤니티이며, SQL 파서 미설치로 17개 SQL 추출 제외, 구문 오류 가능 180파일, 심볼 미추출 236파일과 미분류 305파일이 보고됐다. 그래프는 보조 자료이며 테스트 증거가 아니다. 시작 시 그래프가 없어 질의는 실행하지 않았다.

실행별 `.command`·`.exit`·`.start`·`.end`·`.marker`·`.log`, 복사 XML·CSV, 그래프 출력 목록은 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task221-stage1.A8Tse7m9`에 보존했다. 전체 빌드·전체 테스트·GenTest·localhost 테스트·외부 실행은 하지 않았다. `git diff --check`와 미추적 파일 검사 및 승인 경로 대조를 했으며, 스테이징 후 검증은 부모 커밋 단계에서 수행한다.

## 잔여 조건

Batch 예산은 14:48:18 KST에 시작했다. 14:57:16 KST 기준 8분 58초 경과, Stage 1 범위 6파일(기존 착수 문서 3파일 포함 작업 트리 총 9경로), 커밋 0개다. Git 무시 산출물은 제외한다. 부모가 diff·허용 경로·직접 종료 코드·신규 XML·보고서를 대조한 후 정확한 Stage 1 파일만 스테이징·검증·커밋해야 한다. 완료 커밋과 자동 전이 요건을 확인하기 전에는 다음 단계에 진입하지 않는다.
