# #220 Stage 2 보고 — 제공자 검증 및 중단·재개 이력

**13:10:41 KST 재개:** 최신 사용자 원문 “승인”에 따라 이름이 다른 새 수집기를 `python3 -I`로 실행했다. 종료 `0`, 보존 D XML 4클래스 16건(실패·오류·건너뜀 0)의 시각·대상·해시를 확인해 D 재실행 없이 재사용했다. 아래 중단 이력은 보존하며 현재 해당 보류는 해소되었다.

## 재개 후 검증 및 인계

현재 `STAGE_IMPLEMENTING` 2/3, `hold: NONE`, `current_stage: PENDING`이다. 부모 검토·커밋 전까지 Stage 3은 시작하지 않는다. BC 테스트는 재개 전후 SHA-256 `1c212d5d619edf521cd5bdf6348b49593512071111e5245fe0c72c871a22b051`로 동일하며 저장된 Palantir diff와 일치했다. 운영 코드와 Stage 1 코어 테스트는 Stage 1 커밋과 동일했다. 계획서 두 개와 todo도 변경하지 않았다.

| ID | 2026-12-08 KST 시작–종료 | 직접 종료 | 확인 결과 |
|---|---|---:|---|
| D-recovery | 13:10:41–13:10:41 | 0 | 기존 D 시작 마커보다 새로운 정확한 4클래스 16건, 파일 시간·SHA-256 원본과 복사본 일치. D 재실행 없음. |
| E-dry | 13:11:10–13:11:12 | 0 | BC 대상 테스트 태스크만, GenTest 없음. |
| E | 13:11:20–13:11:23 | 0 | 구현계획 §4 지정 BC 테스트만 `--rerun`. |
| E-collection | 13:11:23–13:11:23 | 0 | E 시작 마커보다 새로운 정확한 5클래스 25건, 파일 시간·SHA-256 원본과 복사본 일치. |
| Graphify | 13:11:28–13:12:23 | 0 | `env GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 1회. 허용된 Git 무시 파일만 생성·갱신, HTML 없음. |

승인된 수집기 명령, E 명령 원문 및 모든 로그는 아래 증거 디렉터리의 `<ID>.command`, `<ID>.start`, `<ID>.end`, `<ID>.exit`, `<ID>.log`에 보존했다. 새 파일 `collect_stage2_suites.py`(SHA-256 `f39c6a4be0e48f258c9dc97ad0bca88380c33122b39159ba3c4cbadf012573d0`)만 추가하여 `python3 -I`로 실행했으며, 최초 `xml.py`와 종료 1 이력은 그대로다. 복사 XML은 `D-xml/`·`E-xml/`, 클래스별 확인은 `D.xml-summary`(`7e4fd78dc2f4a2a84995021c111c64b63e8d28218724821cc4702d8598092da3`)·`E.xml-summary`(`e14ac51a329eb560ff57a5dd82ec6ea157b82670437b233eaef0bea7acf976db`)에 있다.

Stage 2의 D·E는 합계 9클래스 41건으로 실패·오류·건너뜀 0이다. 이는 코어 기존 13건·Stage 1 신규 3건·BC 기존 22건·Stage 2 신규 3건이며, Stage 1 기준선 42건을 중복 합산하지 않았다. SDK 7건은 Stage 2 대상이 아니다. 신규 3건은 JDK AES-GCM, BC AES-GCM, BC ARIA-GCM 각각에서 실제 PBKDF2와 새 읽기 인스턴스, 독립 JCA 인증, 정상 합성 기존 형식 읽기와 IV 불일치 거부·재시도 없음까지 확인했다. 실제 holder 전역 상태나 제공자 등록을 바꾸지 않았으며 운영 자료·복구·제공자 내부 버퍼 정리는 검증하지 않았다.

Graphify 출력은 43,789 노드·104,868 엣지·2,238 커뮤니티다. SQL 파서 미설치 17개, 구문 추출 경고 180개, 심볼 없음 236개, 분류 제외 305개 및 커뮤니티 변경 안내를 로그에 남겼다. `Graphify.outputs`(`970b12be2e7dda9c99c90a657d2337c8c44c62b4cec98780744478e288422a64`)의 3,324개가 모두 승인된 `graphify-out/` 내부 Git 무시 파일이며 HTML은 없다. `graph.json` SHA-256은 `7cfcb464f0c7cb951a67b3b86bc9eb73db96e822116ee10fb216489c35eeb679`, `GRAPH_REPORT.md`는 `da020a6d94074c817db05bd8ee9908fe4a5f9e3d1468ead1e651fb108769ba9d`다.

Batch 착수 11:21:57 KST, 13:12:39 대조까지 110분 42초로 120분 이내다. 누적 Stage 변경 경로 5개, 계획·todo·결과 초안·WSM을 포함해도 10개, 커밋 1개로 승인 예산 이내다. Stage 2 커밋에는 BC 테스트와 본 보고서만 대상으로 하며 부모 검토·스테이징·커밋 전에는 다음 단계로 넘어가지 않는다.

## 최초 중단 이력 (아래는 당시 상태)

**중단 (`STAGE_IMPLEMENTING` 2/3, `hold: BLOCKED`)**: D Gradle 본 실행은 직접 종료 `0`이었으나 신규 XML 수집 명령은 종료 `1`이었다. 증거 디렉터리의 `xml.py`가 Python 표준 `xml` 패키지를 가려 `ModuleNotFoundError: No module named 'xml.etree'; 'xml' is not a package`로 중단됐다. D 신규 XML 복사, 개별 SHA-256·mtime·클래스 및 건수 대조는 완료되지 않았으며 실패 이후 재시도하지 않았다. E·Graphify·커밋·Stage 3은 미실행이다.

- 작업: GitHub NowOne/now-msa #220 · `V1.0.0 (m100)` · `local/task220`.
- Stage 1 마지막 성공 커밋: `43186ae499552e56bcd1a1291f2fc16ea368ecf1`(11:28:49 KST). 부모가 Stage 1의 기준선 42건·D 16건·허용 경로·Graphify 및 계획 해시를 대조했다. 사전 일괄 승인(계획서 v1 §4 승인) 출처는 사용자 “batch 모드 승인”과 구현계획 사용자 “승인”이다.
- 미완료 변경: `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/InputSecretInitKeyServiceGcmProviderTest.java`를 추가하고 파일 한정 Palantir를 적용했다. 제공자별 합성 왕복과 독립 JCA·기존 형식·인증 실패 경로는 작성했으나 E를 실행하지 않아 검증 결과는 없다. 운영 코드·계획서·todo는 수정하지 않았다.

증거 위치: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task220-stage2.Ps8tDL0e/`. 각 Gradle 명령 원문·시각·직접 종료·로그는 `<ID>.command`, `<ID>.start`, `<ID>.end`, `<ID>.exit`, `<ID>.log`에 남아 있다.

| ID | 2026-12-08 KST | 종료 | 결과 |
|---|---|---:|---|
| Palantir-dry | 11:31:25–11:31:26 | 0 | BC 파일 한정 포맷 작업 그래프 |
| Palantir | 11:31:33–11:31:34 | 0 | 신규 BC 테스트 한 파일에 적용; 변경은 `Palantir.diff` 참조 |
| D-dry | 11:31:39–11:31:40 | 0 | 코어 대상 테스트 태스크만, GenTest 없음 |
| D | 11:31:46–11:31:47 | 0 | `--rerun`으로 코어 테스트 태스크 실행, 신규 XML 검증 미완료 |
| D XML 증거 수집 | D 직후 | 1 | Python 표준 패키지 이름 가림, 복사·해시·mtime·클래스 검증 미완료 |

D XML 증거 수집 명령은 아래와 같다(`e`는 위 증거 디렉터리).

```bash
python3 "$e/xml.py" D 'now-cm/now-cm-crypto' com.nowone.cm.crypto.EnumTest com.nowone.cm.crypto.PasswordHashTest com.nowone.cm.crypto.DefaultAesGcmContractTest com.nowone.cm.crypto.InputSecretInitKeyServiceIvContractTest
```

Batch 착수 11:21:57 KST부터 중단 기록 11:31:57 KST까지 10분, 누적 Stage 변경 파일 5개(미완료 보고서 포함), 커밋 1개다. 현재 단계 승인은 `PENDING`이며, 증거 수집 문제를 검토하고 명시적 재개 지시를 받기 전에는 진행하지 않는다.
