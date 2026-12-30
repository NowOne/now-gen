# #221 Stage 3 완료보고서 — MVC 호환 검증과 운영 가이드

- GitHub NowOne/now-msa #221 · `V1.0.0 (m100)` · `local/task221` · Stage 2 기준 커밋 `b8cad207675e1734374d4c458ee1ad2583f2ab94`.
- Full / HIGH · Batch Stage 3 · `STAGE_IMPLEMENTING` · 구현과 지정 검증 완료, 부모 검토·단계 커밋 대기. `current_stage`는 `PENDING`이다.
- 수행계획 v1 §4의 `batch 모드 승인` 및 구현계획 v1의 `승인`에 따라 Stage 2 완료 커밋과 검증을 부모가 대조한 뒤 진입했다. 최종 보고·통합·Issue 종료는 이 단계에 포함하지 않았다.

## 변경 범위

| 경로 | 변경 |
|---|---|
| `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/http/service/abst/AbstractHttpDataCryptoServiceTest.java` | 기존 MVC 계약 8개에 공개 `DefaultMsgCryptoService.msgEncrypt(..., true, true).encrypt()`의 SDK 형태 봉투가 기존 REST에서 복원되고, 잘못된 별도 MAC만 제공하면 `VERIFY_MAC_INVALID`로 거부되는 테스트 2개를 추가했다. |
| `docs/manual/security/crypto-verification.md` | #221 절만 추가했다. 송신 필드 변화와 MAC 직접 범위, 제공자·모드, 신뢰된 수신자의 옵션 설정, 시각·문자열 제약, 기존 호출 호환 및 업무 단회성 책임을 명시했다. |
| `aiworks/working/2026_12/task_m100_221_stage3.md` | 이 보고서. |

테스트는 임시 RSA·대칭키 및 모의 Servlet만 사용했다. 기본 ARIA-GCM·SHA256·BASE64URL로 생성한 `enc_d_a`·`encsymka`·`enc_d_a_m`을 전달하고, `tgentme`나 별도 모드 선택값은 넣지 않았다. 정상 복호나 잘못된 MAC 모두 요청 키 번들을 폐기한다. 단언에는 키·평문·태그·봉투 대신 불리언과 오류 코드만 사용했다. 운영 웹, 공통 암호 소스·테스트, SDK, 브라우저, 서버 설정은 변경하지 않았다. 외부 소비자의 배포 호환이나 운영 환경의 엄격 정책 활성화를 의미하지 않는다.

Hyper-Waterfall·Skill Router의 HIGH 검증, 소스 생성 워크플로, java-coding-standards 및 승인 구현계획 §4~5를 적용했다. 스키마와 소스 생성은 해당하지 않는다.

## 지정 검증

각 명령은 `./gradlew --offline --console=plain`으로 실행했다. 동일 명령에 `--dry-run`을 먼저 붙였고, 지정 테스트 외 타깃·GenTest·게시가 없는 작업 그래프를 확인하고 본 실행했다.

| 순서 | 지정 태스크와 인수 | KST 본 실행 | dry-run / 본 실행 / XML 수집 |
|---|---|---|---|
| A | `:now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest` | 15:12:57–15:12:58 | 0 / 0 / 0 |
| D | `:now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest` | 15:13:06–15:13:09 | 0 / 0 / 0 |
| C | `:now-cm:now-cm-webmvc:test --rerun --tests com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest` | 15:13:15–15:13:18 | 0 / 0 / 0 |

| 새 XML 클래스 | 건수 | 복사본 SHA-256 |
|---|---:|---|
| `DefaultAesGcmContractTest` | 9 | `df4dd30be9eda55593e92a3b407103aa39ee483577907ab76af378dd125696d6` |
| `BouncyCastleGcmContractTest` | 6 | `38d8bb58f7f6c4b50e3a44d345eb4c25e68cddcbf8bfd880d9e55e8452ce8b61` |
| `MsgProtectionPolicyTest` | 18 | `1ccaee2222c2ab2f19801fde01fe0db52946cf489f990eb570dc148c6146e135` |
| `AbstractHttpDataCryptoServiceTest` | 10 (기존 8 + 신규 2) | `6758b9005a9d25f0c98e6ab05d5d7ad7d7afdce49447b924fbf9b6a5f8e855b3` |

총 43건, 실패·오류·건너뜀 0건이다. `python3 -I .../validate_suites.py`로 새 XML을 각 실행 직후 복사하고 클래스 집합, 마커보다 새 수정 시각, 테스트 건수, 실패·오류·건너뜀, 해시를 확인했다. 이전 Stage 결과는 회귀 대비 건수·이름 대조에만 썼다. 기존 MVC 8개 이름 및 신규 2개 이름이 선언과 일치하고, A·D의 이름 집합은 Stage 2와 동일하다. 공통 암호 소스·테스트는 Stage 2 커밋 기준과 같다.

MVC 단일 파일에 `./gradlew --offline --console=plain :now-cm:now-cm-webmvc:spotlessJavaApply "-PspotlessIdeHook=<AbstractHttpDataCryptoServiceTest.java 절대 경로>"`를 사용했다. dry-run 및 15:12:48–15:12:49 KST 본 실행 모두 종료 0이고 IDE 훅에서 직접 반영돼 Apply는 SKIPPED였다. Gradle 네이티브 접근·Gradle 10 호환 경고는 로그에 보존했다.

`GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`는 15:13:33–15:14:25 KST 1회 실행해 종료 0이었다. `graphify-out/graph.json`, `GRAPH_REPORT.md` 및 내부 보조 파일 총 3,334개가 Git 무시 대상이며 HTML은 없다. 그래프는 43,893 노드·105,626 간선·2,258 커뮤니티다. 미분류 305파일, SQL 파서 미설치에 따른 17파일 제외, 구문 오류 가능 180파일, 심볼 미추출 236파일이 보고됐다. 별도 그래프 질의는 하지 않았다.

증거 위치: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task221-stage3.ZZ8DtkEG`. 검증·포맷·Graphify 직접 종료 12개가 모두 0이며, 정확한 `.command`·`.exit`·`.start`·`.end`·`.marker`·`.log`, 실행별 XML·CSV, MVC 테스트 이름·그래프 출력 목록을 보존했다.

`git diff --check`, 미추적 보고서 공백, 경로 및 승인 문서 불변을 확인했다. 전체 빌드·전체 테스트·GenTest·localhost HTTP·외부 실행·Git 쓰기는 하지 않았다. 스테이징 후 검증은 부모 커밋 시 수행한다.

## 예산 및 다음 조건

14:48:18 KST Batch 착수부터 15:14:38 KST까지 26분 20초다. Stage 3 변경 3경로, 누적 고유 Stage 경로 10개(기존 착수 문서 3개 포함 시 13개), 커밋 2개로 승인 한도 120분·30파일·6커밋 이내다. 부모가 diff·신규 XML·종료 코드 및 로그를 대조한 후 지정된 Stage 3 파일만 스테이징하고 검증·커밋해야 한다. 성공 커밋과 자동 승인 요건을 확인하기 전에는 최종 단계로 전이하지 않는다.

## 후속 기록 — 문서 보안 검토 실패로 중단

- 2026-12-08 15:17:58 KST 확인: `STAGE_IMPLEMENTING` 3/3, `hold: BLOCKED`, `current_stage: PENDING`. 위 실행 검증 결과(43건 통과, 실패·오류·건너뜀 0)와 Graphify 종료 0은 그대로 보존한다. 별도 문서 보안 검토 결과는 `FAIL`이며 이를 실행 검증과 구분한다.
- 부모가 확인한 검토 결과: 가이드 99–113행의 `.privateKey(privateKey)` 예제에 소유권과 폐기 시도 설명이 없다. 기존 `PkiCryptoParam` 181–188행은 동일한 `PrivateKey` 참조를 저장하며, 215–224행의 정리가 `ClrUtil.clear(Key)` 74–76행을 통해 제공자의 `destroy()`를 시도한다. 합성 RSA 테스트는 운영 RSA/HSM 키의 안전한 재사용을 입증하지 않는다. 신규 런타임 회귀나 실제 키 손실을 확인한 것은 아니다.
- Batch 중단 조건을 적용해 Stage 3은 미커밋 상태로 보존한다. 마지막 성공 단계는 Stage 2 커밋 `b8cad207675e1734374d4c458ee1ad2583f2ab94`다. 부모 검토 실패 이후 가이드·소스·테스트 변경, 추가 테스트·재시도·커밋·최종 단계 전이는 하지 않았다.
- 재개 제안(미승인): 가이드 예제의 `.encDataKey(...).privateKey(...)`를 신뢰된 경계에서 이미 해제한 메시지별 바이트를 `.dataKey(messageDataKey)`로 넘기는 예제로만 바꾼다. 빌더는 사본을 보관하며 호출자가 자신의 원래 버퍼를 정리하고 `MsgDecrypt.clear()`로 인스턴스의 사본을 정리해야 한다. 주석은 “검증된 메시지; 발신자 인증·인가·단회성은 업무 경계에서 별도 확인”으로 명확히 한다. 기존 개인키 처리 동작 변경은 승인 범위가 아니다. 작업지시자의 명시적 승인 후 가이드만 고치고 문서를 다시 검토하며, 유효한 기존 43건 증거를 재사용해 Stage 3 커밋과 남은 승인 범위를 진행한다.
- Batch 예산은 재설정하지 않는다. 14:48:18 KST 시작 기준 확인 시점에 29분 40초가 경과했다. [중단 결과보고서 초안](../../report/2026_12/task_m100_221_report.md)을 참조한다.

## 후속 기록 — 승인된 가이드 수정 완료, 재검토 대기

- 2026-12-08 15:22:10 KST 작업지시자의 `승인`을 확인했다. 범위는 가이드 #221 예제·인접 수명 설명 수정, 문서 재검토와 유효한 이전 43건 증거 재사용, 검토 완료를 전제로 한 Batch 재개다. 운영 소스·테스트나 새 실행 검증을 승인한 것이 아니다.
- 15:22:57 KST에 수정 가이드 SHA-256 `2f61fa50b80ce3d429804e60c24a31eb8def8867f33b02672837d290643465cc`를 확인했다. 예제는 `.dataKey(messageDataKey)`로 신뢰 경계에서 이미 해제한 메시지 전용 배열을 받으며, 빌더의 사본과 호출자 소유 원본을 각각 소거한다. 발신자 인증·인가·단회성은 업무 경계에서 별도로 확인한다. 개인키 처리 동작은 변경하지 않았다.
- 읽기 전용 `python3 -I -` 대조 종료 0: 앞서 보존한 4개 XML의 정확한 이름·클래스·해시, CSV의 마커 대비 원본 수정 시각 및 XML 시각, 9/6/18/10건(총 43), 실패·오류·건너뜀 0, 기존 직접 종료 기록 12개의 값 0을 확인했다. `git diff --quiet b8cad207675e1734374d4c458ee1ad2583f2ab94 -- now-cm/now-cm-crypto now-cm/now-cm-crypto-bc`는 종료 0이고 MVC 테스트 SHA-256 `009f08123f9b89d20cb69e9ad429249a2d337bf25be827d6c9d3e98c672bf2f8`은 Stage 3 실행본과 같다. 증거 복사본은 변경하지 않았다.
- 과거 문서 보안 검토 `FAIL`을 보존한다. 재검토 결과를 확정하지 않았으며 부모의 문서 재검토·증거 재사용 판정까지 `STAGE_IMPLEMENTING` 3/3, `hold: BLOCKED`, `current_stage: PENDING`이다. Stage 3은 미커밋이다. Gradle·테스트·Graphify·포맷·Git 쓰기를 하지 않았다.
- 14:48:18 KST 시작, 마감 16:48:18 KST를 유지한다. 15:22:57 KST 기준 34분 39초 경과, 85분 21초 남았다. 예산을 재설정하지 않았다.

## 후속 기록 — 문서 재검토 통과 및 보류 해소

- 2026-12-08 15:25:37 KST 부모 확인 대조: Oracle 문서 보안 재검토 `PASS`, 차단 사유 없음. 가이드 98–120행은 신뢰 경계에서 해제한 메시지 전용 배열을 넘기고, 빌더가 복제한 사본은 `MsgDecrypt.clear()`, 호출자가 소유한 원본은 `ClrUtil.clear(messageDataKey)`로 정리한다. 공유 키 캐시 원본은 넘기지 않으며, 기존 개인키 경로의 폐기 시도를 별도로 경고한다. 최초 개인키 소유권 설명 누락은 해소됐고 앞선 문서 검토 `FAIL` 기록은 유지한다. 부모가 가이드 98–128행과 승인 범위를 대조했다. 가이드 SHA-256은 `2f61fa50b80ce3d429804e60c24a31eb8def8867f33b02672837d290643465cc`다.
- 부모는 공통 암호 소스·테스트가 Stage 2 HEAD `b8cad207675e1734374d4c458ee1ad2583f2ab94` 기준과 같고, MVC 테스트 SHA-256 `009f08123f9b89d20cb69e9ad429249a2d337bf25be827d6c9d3e98c672bf2f8`이 실행본과 같음을 확인했다. 부모의 원래 XML 검증과 추가 읽기 전용 대조를 바탕으로 기존 유효 43건(실패·오류·건너뜀 0)의 증거 재사용을 인정했다. 실행 대상 변경이 없어 Gradle·테스트·Graphify·포맷을 다시 실행하지 않았다.
- 15:22:10 KST에 확인한 작업지시자 `승인` 범위에서 `hold: BLOCKED`를 `NONE`으로 변경했다. `STAGE_IMPLEMENTING` 3/3 및 `current_stage: PENDING`은 유지하며 Stage 3은 부모 커밋 대기다. Git 쓰기나 최종 단계 전이는 하지 않았다. 14:48:18 KST 시작과 16:48:18 KST 마감을 유지한다. 15:25:37 KST 기준 37분 19초 경과, 82분 41초 남았다.
