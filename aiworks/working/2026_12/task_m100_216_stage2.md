# #216 Stage 2 — SDK 비밀 가져오기와 설정·진단 경계

| 항목 | 내용 |
|---|---|
| Issue | [GitHub #216](https://github.com/NowOne/now-msa/issues/216) · V1.0.0 (`m100`) |
| 작업 위치 | `local/task216` · Stage 1 기준 `3518ddbac3900db83aa0ddbe77a20fef293a1d1e` |
| 절차 | Full / Interactive · HIGH · Stage 2/3 |
| 승인 근거 | 직전 Stage 2 착수 승인 요청에 작업지시자 “승인” 회신 |
| 근거 문서 | [구현계획 v1](../../plans/2026_12/task_m100_216_impl.md), [Stage 1 보고](task_m100_216_stage1.md) |
| 상태 | **Stage 2 지정 검증 통과 · 결과 및 해당 파일의 로컬 커밋 승인 확인** |

## 1. 변경 범위

SDK의 명시적 비밀 가져오기 선택·실패·설정 적용과 지정 테스트가 대상이다. 신규 비밀 발급, SDK의 검증 경계 이후 실제 HTTP 요청, 관리 서버 GCM 및 공유 부트스트랩, 운영 설정은 이 단계에서 변경하지 않는다.

레거시 SDK에서 명시적 휴대 입력에 별도 설정된 IV 옵션이 필요하던 조건과, 유효한 입력에 내장 IV가 있으면 복호 서비스가 이를 우선하는 동작을 변경하지 않는다. 값이 없는 옵션만으로 명시적인 보호 입력 선택을 추론하지 않는다. 파일이나 인라인 보호 입력을 선택했다면 읽기 실패·필수값 누락·복호화 실패를 다른 소스로의 폴백으로 숨기지 않는다.

- `now-cm/now-cm-client/src/main/java/com/nowone/cm/client/AbstractClientApiManager.java`: 지정 파일의 우선순위를 유지하고, 선택한 입력이 실패하는 경우 `configMap` 갱신 전에 `CRYPTO_ERROR`로 반환한다. 선택 파일의 읽기 오류나 복호 오류에서 경로·입력·구조화 인자·원인 예외를 사용자에게 넘기지 않는다. 제공자 초기화 로그에는 고정 메시지만 남긴다. 명시적 평문 설정은 보호 입력을 선택하지 않은 경우에 한해 기존대로 적용된다.
- `now-cm/now-cm-client/src/test/java/com/nowone/cm/client/ClientSecretImportTest.java`: 합성 레거시 CBC와 테스트 전용 임시 파일로 정상 복원, 파일·내장 IV 우선순위, 실패 시 기존 설정 유지, 오류 데이터 제거 및 빈 복원 결과의 거부를 검증한다.

## 2. 검증 결과

| 명령 | 종료 코드 | 결과 |
|---|---:|---|
| `./gradlew --offline --console=plain :now-cm:now-cm-client:test --tests "com.nowone.cm.client.ClientSecretImportTest" --dry-run` | `0` | SDK의 지정 테스트 태스크만 포함. GenTest·게시 없음. |
| `./gradlew --offline --console=plain :now-cm:now-cm-client:test --tests "com.nowone.cm.client.ClientSecretImportTest"` | `1` → `0` | 최초 테스트 코드에서 비공개 생성자를 호출해 컴파일에 실패했다. 격리한 `AbstractClientApiManager` 인스턴스로 수정·재실행하여 **7개 통과, 실패·오류·스킵 0개**. |
| `./gradlew --offline --console=plain :now-cm:now-cm-client:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath` | `0` | 기본 모듈에서 BC를 거쳐 SDK 테스트 런타임에 API가 전이되며 `2.0.20`으로 해석됨. |
| `./gradlew --offline --console=plain :now-cm:now-cm-client:spotlessJava "-PspotlessIdeHook=$PWD/now-cm/now-cm-client/src/main/java/com/nowone/cm/client/AbstractClientApiManager.java,$PWD/now-cm/now-cm-client/src/test/java/com/nowone/cm/client/ClientSecretImportTest.java"` | `0` | 지정 Java 두 파일 모두 `IS CLEAN`. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`, `git diff --check` | 각각 `0` | 그래프·보고서 갱신, HTML 없음, 공백 오류 없음. 일부 파일 유형의 추출 경고는 테스트와 별개다. |

JUnit 근거는 `now-cm/now-cm-client/build/test-results/test/TEST-com.nowone.cm.client.ClientSecretImportTest.xml`(2026-12-07T06:20:13.696Z), 실행 로그는 승인된 임시 경로의 `task216-stage2-dry.z5qTX822`, `task216-stage2-test.eLF4ZhGp`, `task216-stage2-test.brVfL18f`, `task216-stage2-sdk-runtime.vkxyf5`, `task216-stage2-format.cDTXA3`, `task216-stage2-graphify.OLYZb0`에 있다.

Hyper-Waterfall·Skill Router·Java Coding Standards·Verification Planning으로 단계 범위와 실행 근거를 관리했다. 예외 메시지·인자·데이터·원인·억제 예외에 값이 전달되지 않음을 테스트했다. XML 표준 출력은 비어 있고 표준 오류는 SLF4J NOP 안내뿐이다. 변경된 로그 호출은 정적으로 확인했으며 **실제 로깅 백엔드의 이벤트를 전부 캡처한 검증은 아니다.** 기존 SDK의 HTTP 테스트, 운영 DB·외부 서비스 및 #219 암복호 전체는 실행하지 않았다.

## 3. 다음 승인

- `ApiConfig.Builder`가 제거하는 빈 소스 속성 자체를 SDK 매니저에서 미지정과 구분할 수는 없다. 파일이 실제로 선택된 뒤 빈 필수 항목을 읽은 경우는 명시적으로 실패한다. 임의 손상 전체를 검출하거나 관리 서버 GCM 발급과 SDK CBC가 교차 호환된다고 주장하지 않는다.
- 2026-12-07 작업지시자가 Stage 2 결과와 Java 두 파일·보고서의 로컬 커밋을 승인했다. Stage 3은 이 승인에 포함되지 않으며, 별도 착수 승인 뒤 최종 회귀와 안내 문서에 한정한다.
