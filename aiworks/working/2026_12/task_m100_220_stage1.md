# #220 Stage 1 보고서 — 입력 키 암호화의 IV 일치 계약

- Issue: GitHub NowOne/now-msa #220 · `V1.0.0 (m100)` · `local/task220` · Full / HIGH.
- 기준 HEAD: `e253548f59280ce485c85b73c7293328494e7bd7`. 수행계획서 v1과 Batch Stage 1~3 승인 원문은 “batch 모드 승인”, 구현계획서 v1 및 실행 범위 승인 원문은 “승인”이다.
- 현재 `STAGE_IMPLEMENTING` Stage 1/3: 구현·지정 검증 완료, 부모의 증거 대조 및 Stage 1 커밋 대기. 아직 `current_stage: PENDING`이다. Stage 2는 시작하지 않았다.
- Hyper-Waterfall·Batch·Skill Router로 승인과 전이를 확인했다. `java-coding-standards`는 명시 타입·한국어 테스트 주석·파일 한정 포맷에 적용했고, `verification-planning`은 기준선과 신규 XML 증거에 적용했다. 아키텍처·소스 생성·암호 검증 매뉴얼 및 승인 계획을 확인했다. `now-cm/GLOSSARY.md`와 착수 시점의 Graphify 그래프는 없었다.

## 변경 범위

| 파일 | 결과 |
|---|---|
| `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/InputSecretInitKeyService.java` | 암호화마다 IV를 한 번 생성한다. 같은 배열을 연산과 성공 후 HEX 직렬화에 사용하고, 빌더 완성 전 실패를 포함해 `finally`에서 정리한다. 기존 평문·파라미터·결과 정리는 유지했다. |
| `now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto/InputSecretInitKeyServiceIvContractTest.java` | 합성 대역으로 두 레코드의 단일 IV 생성·저장 배열 동일성·연산 IV와 저장 필드 일치 및 성공·키 획득 실패·암호화 실패의 정리를 확인한다. 전역 holder 상태나 PBKDF2를 사용하지 않는다. |
| `aiworks/working/2026_12/task_m100_220_stage1.md` | Stage 1 검증과 부모 인계 증거를 기록한다. |

버전 관리 변경 대상은 위 세 파일뿐이다. 착수 전 존재한 수행계획서·구현계획서·todo는 바이트 단위 해시가 그대로다. Git 무시 WSM 및 승인된 Graphify 출력 외에 별도 작업 파일을 추가하지 않았다. 공개 시그니처, 읽기, 제공자 선택, salt, 난수 정책 및 형식은 바꾸지 않았다.

## 검증 결과

증거 경로: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task220-stage1.UQkR9oMv`. 표의 각 ID에 `.command`, `.start`, `.end`, `.exit`, `.log`가 있다. `.command`는 실제 전체 명령, `.exit`는 직접 종료 코드다. 기준선은 소스를 바꾸기 전에 현 HEAD에서 확보했다. 모든 Gradle dry-run에 지정 대상의 테스트 태스크만 있었으며 GenTest는 없었다.

| ID | 2026-12-08 KST 시작–종료 | 직접 종료 | 결과 |
|---|---|---:|---|
| A-dry | 11:22:25–11:22:35 | 0 | 코어만 |
| A | 11:22:51–11:22:56 | 0 | 기준선 3클래스, 13건 |
| B-dry | 11:23:04–11:23:05 | 0 | BC만 |
| B | 11:23:22–11:23:24 | 0 | 기준선 4클래스, 22건 |
| C-dry | 11:23:31–11:23:32 | 0 | SDK만 |
| C | 11:23:50–11:23:52 | 0 | 기준선 1클래스, 7건 |
| Palantir-dry | 11:25:09–11:25:10 | 0 | 파일 한정 Spotless 작업 그래프 |
| Palantir | 11:25:21–11:25:22 | 0 | 설정된 Palantir 2.100.0 적용, 운영 코드 포맷 변화 없음·테스트 줄바꿈 배치만 변경 |
| D-dry | 11:25:31–11:25:32 | 0 | 코어만 |
| D | 11:25:48–11:25:50 | 0 | 4클래스, 16건(기존 13건 + 신규 3건) |
| Graphify | 11:25:57–11:26:41 | 0 | 지정 명령 1회, 그래프·보고서 생성 |

A·B·C·D는 구현계획서 §4의 정확한 명령이다. 포맷은 `./gradlew --offline --console=plain :now-cm:now-cm-crypto:spotlessJavaApply "-PspotlessIdeHook=<위 Java 두 파일의 쉼표 구분 절대 경로>"`로 제한했다. 훅이 `spotlessJava`에서 한 파일의 변경을 직접 반영해 `spotlessJavaApply` 하위 작업은 `SKIPPED`로 표시됐다. 두 파일의 포맷 전 사본 및 `Palantir.diff`로 실제 변경을 확인했다. diff SHA-256은 `9bfd6ce52e7638dfb5e5a48d7b7bf64b7c41ba1f2ea9326295a978e75084caee`다. Gradle 공통 경고는 네이티브 접근 제한 및 Gradle 10 예정 비호환 항목이며 로그로 보존했다.

실행 시작 마커보다 새롭고 지정 클래스 목록과 정확히 일치하는 `TEST-<정규 클래스명>.xml`을 다음 실행 전에 각각 `<ID>-xml/`에 복사했다. 클래스별 건수·실패·오류·건너뜀 및 SHA-256은 `<ID>.xml-summary`에 있다. 기준선 합계는 8클래스 42건, 수정 후 코어는 4클래스 16건이다. 모든 실행에서 실패·오류·건너뜀은 0이며 코어 기존 13건의 건수도 동일하다. 의도적 실패 테스트는 실행하지 않았다.

`GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 43,750 노드·104,738 엣지·2,177 커뮤니티를 생성했다. SQL 파서 미설치 17개, 부분 추출 가능 구문 오류 180개, 심볼 없음 236개 및 분류 제외 305개가 로그에 기록되었다. 승인 범위에서 도구가 만든 `graphify-out/` 내부 파일 3,320개는 모두 Git 무시 상태이며 HTML은 없다. 전체 목록은 `Graphify.outputs`(SHA-256 `0796bd2502ba6d837b2111d09d88c319ae073373486d60bb3a424240d9b8063c`)에 있다.

| 출력 | SHA-256 |
|---|---|
| `graphify-out/graph.json` | `6530051c21f8c6ca661c23895a9b2a4b2ddff471d40c96cc6bd9fd51a23bf154` |
| `graphify-out/GRAPH_REPORT.md` | `f0b948f6dcd5abf050e50b251689cc0151b212aec624188b6c8dd611b7dbe4b6` |

## 인계와 남은 범위

- Batch 실행 착수는 11:21:57 KST다. 11:26:53 확인 시 경과 4분 56초이며 Stage 1 변경 대상 3개·실제 커밋 0건이다. 승인된 Graphify 출력은 파일 예산에서 제외한다. 예산 상한 120분·30파일·6커밋 이내다.
- `git diff --check`·`git status --short` 및 미추적 파일 공백·경로 검사를 수행했다. 부모가 증거·보고서·diff를 대조하고 승인된 Stage 1 세 파일만 스테이징하여 인덱스를 검사한 뒤 커밋한다.
- 제공자별 새 인스턴스·독립 JCA 및 최종 결합 회귀는 후속 단계다. 운영 레코드·복구·배포 상태, 전체 테스트·생성 테스트, 원격 작업은 검증하지 않았다. 통합·push·Issue 종료 및 최종 결과 승인은 별도다.
