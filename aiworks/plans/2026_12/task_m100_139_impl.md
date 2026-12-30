# #139 구현계획서 v1 — 공개 타입과 Gradle 의존성 계약 정합화

- 기준: [수행계획서 v1](task_m100_139.md) 및 Batch 블록(`approved_stages: 1-3`). 소스 수정·로컬 검증·단계 커밋은 승인 대기.
- 허용 파일과 예산은 수행계획서 §5 그대로 적용한다.

## 1. Stage 1 — 의존성 scope 정합화

- `now-cm/now-cm-cmm/build.gradle`의 `dependencies` 블록에서 두 선언을 `implementation`에서 `api`로 전환한다. 버전 표기와 순서는 유지한다.
  - `api "com.google.code.gson:gson:${gsonVersion}"`
  - `api "com.github.f4b6a3:uuid-creator:${uuidCreatorVersion}"`
- `ulid-creator`, `java-uuid-generator`, `commons-codec` 선언은 그대로 둔다.
- **증거**:
  - `:now-cm:now-cm-cmm:build --offline` 종료 코드 0.
  - `:now-cm:now-cm-cmm:generatePomFileForMavenJavaPublication --offline` 실행 후 생성된 POM에서 `gson`과 `uuid-creator`의 scope가 `compile`이고 `ulid-creator`·`java-uuid-generator`·`commons-codec`은 `runtime`인 것을 확인한다.
  - `:now-cm:now-cm-data:dependencies --configuration testCompileClasspath`에서 `gson`과 `uuid-creator`가 `project :now-cm:now-cm-cmm` 경유로 나타나고 `now-cm-data`가 이 둘을 직접 선언하지 않았음을 확인한다.

## 2. Stage 2 — 소비자 컴파일 계약 검증

- `now-cm/now-cm-data`에 회귀 테스트를 추가한다. 이 모듈은 `gson`·`uuid-creator`를 직접 선언하지 않으므로, 테스트가 컴파일된다는 사실 자체가 `api` 전이의 증거가 된다.
- 테스트는 다음을 단언한다.
  - `UuidUtil.v3(GUID, String)`을 `com.github.f4b6a3.uuid.alt.GUID` 인자로 호출해 UUID가 반환된다.
  - `UuidUtil.v5(GUID, String)`도 동일하게 동작한다.
  - `CustomizedObjectTypeAdapter`를 인스턴스화해 `com.google.gson.TypeAdapter`로 업캐스트되고, Gson으로 직렬화·역직렬화한 값이 기대한 형태로 유지된다.
  - `GsonMapDeserializer`가 `com.google.gson.JsonDeserializer`로 업캐스트되고 `Map<String, Object>` 역직렬화 결과의 정수 값이 `Integer`로 유지된다.
- `now-cm-data`의 `build.gradle`은 변경하지 않는다. 테스트가 컴파일되려면 `api` 전이가 실제로 동작해야 한다.
- **증거**: `:now-cm:now-cm-data:build --offline` 종료 코드 0. 수정 전(Stage 1 소스 원복)에는 `GUID`·Gson 타입을 찾을 수 없다는 컴파일 오류로 실패함을 확인한다.

## 3. Stage 3 — 통합 검증·Graphify·보고

- `:now-cm:now-cm-cmm:build --offline`, `:now-cm:now-cm-data:build --offline`, `:now-cm:now-cm-crypto-bc:build --offline`을 실행해 종료 코드 0을 기록한다.
- 각 모듈의 JUnit XML 합계와 회귀 기준선을 대조한다.
- 변경 파일이 수행계획서 §5 목록 이내인지 `git status`로 대조하고, 빌드 산출물이 추적 대상이 아님을 확인한다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행하고 `graphify-out/graph.json`·`GRAPH_REPORT.md`만 갱신됐는지 확인한다. HTML은 생성하지 않는다.
- `aiworks/working/2026_12/task_m100_139_stage{N}.md`와 `aiworks/report/2026_12/task_m100_139_report.md`를 작성한다. 최종 보고서에는 사전 일괄 승인된 Stage와 직접 승인 항목을 구분해 기록한다.
- 통합(merge·push)과 Issue 종료는 최종 승인 이후에만 수행한다.

## 검증 명령과 기준선

| 대상 | 명령 | 기준선 |
|---|---|---|
| `now-cm-cmm` | `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | 2026-12-02 #138 통합 결과 51건 통과·실패 0 |
| 게시 POM | `./gradlew :now-cm:now-cm-cmm:generatePomFileForMavenJavaPublication --offline` | `gson`·`uuid-creator` scope `compile` |
| `now-cm-data` | `./gradlew :now-cm:now-cm-data:build --offline --console=plain --no-daemon` | 기존 4개 테스트 클래스 통과 기준선을 착수 시점에 기록 |
| `now-cm-crypto-bc` | `./gradlew :now-cm:now-cm-crypto-bc:build --offline --console=plain --no-daemon` | 기존 테스트 통과 기준선을 착수 시점에 기록 |
| 금지 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 | 실행하지 않음 |

생성 테스트는 `now-cm-cmm`에 존재하지 않으며 모듈 `build.gradle`에 생성 훅이 없다. 실행 전 `*GenTest` 부재와 의존 구성을 재확인한다.

## 중단 기준

- 검증 명령 종료 코드 1, 신규 테스트 실패, 기준선 회귀 초과 실패
- 허용 파일 목록 밖 파일·모듈·공개 API 변경 필요
- 의존성 scope 결정에 대한 미결 설계 결정
- 실행 예산(120분·30파일·6커밋) 초과
- 사용자 미커밋 변경과의 충돌

발생 시 판단 없이 중단하고 사유를 기록한다. 대안 조안을 직접 적용하지 않는다.

## 승인 요청

이 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋 승인을 요청한다. 최종 보고, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
