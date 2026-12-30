# #139 최종 결과보고서 — 공개 타입과 Gradle 의존성 계약 정합화

- Issue: [GitHub #139](https://github.com/NowOne/now-msa/issues/139) (상위 추적 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task139` · Worktree `../wt/task139/now-msa` · 기준 `a8882e94faf0397abcdeca7e939aae8f45ec86ad`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 위험도 `HIGH`
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `graphify`

## 1. 목표와 결과 요약

평가(`docs/evaluation/reports/projects/now-cm-cmm/2026-12-02.md`)에서 F-04로 확인된 `now-cm-cmm`의 공개 API와 Gradle 의존성 선언 불일치를 해소했다.

| 목표 | 결과 |
|---|---|
| 공개 노출 타입과 소비 모듈의 컴파일 의존성 확인 | 달성. `javap`과 Gradle 의존성 보고로 3개 노출 지점 확정 |
| 기존 공개 시그니처를 유지하며 필요한 의존성 선언만 조정 | 달성. `gson`·`uuid-creator`만 `implementation` → `api`. 소스와 시그니처 무변경 |
| 별도 소비자가 동일 의존성을 직접 선언하지 않아도 컴파일되는지 검증 | 달성. `now-cm-data` 회귀 테스트 4건 통과. 소스 원복 시 컴파일 오류 12건으로 실패함을 확인 |
| 모듈 빌드 및 관련 소비자 검증 결과 기록 | 달성. 신규 실패 0건, 기준선 실패 17건은 착수 이전부터 존재하며 동일하게 잔존 |

## 2. 확인된 노출 지점과 수정

`now-cm-cmm`의 공개 API가 외부 타입을 노출하는 지점은 세 곳이다. `javap`으로 확인한 실제 서명이다.

| 공개 지점 | 노출 타입 | 이전 선언 | 현재 선언 |
|---|---|---|---|
| `UuidUtil.v3(GUID, String)`, `v5(GUID, String)` | `com.github.f4b6a3.uuid.alt.GUID` | `implementation` | `api` |
| `CustomizedObjectTypeAdapter extends TypeAdapter<Object>` | `com.google.gson.TypeAdapter` | `implementation` | `api` |
| `GsonMapDeserializer implements JsonDeserializer<Map<String,Object>>` | `com.google.gson.JsonDeserializer` | `implementation` | `api` |

```groovy
dependencies {
    implementation "com.github.f4b6a3:ulid-creator:${ulidCreatorVersion}"
	implementation "com.fasterxml.uuid:java-uuid-generator:${javaUuidGeneratorVersion}"
    implementation "commons-codec:commons-codec:${commonsCodecVersion}"
    // 공개 API(UuidUtil.v3/v5, CustomizedObjectTypeAdapter, GsonMapDeserializer)가
    // Gson과 uuid-creator 타입을 노출하므로 소비자가 직접 선언하지 않아도 쓸 수 있게 api 로 공개한다.
    api "com.google.code.gson:gson:${gsonVersion}"
    api "com.github.f4b6a3:uuid-creator:${uuidCreatorVersion}"
}
```

`ulid-creator`는 공개 시그니처에 나타나지 않아 `implementation`으로 두어도 계약이 성립한다. 버전, Java 소스, 공개 시그니처는 변경하지 않았다.

## 3. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `now-cm/now-cm-cmm/build.gradle` | +6/-2 | `385e46c6b` |
| `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/CmmPublicApiDependencyTest.java` | 신규 69줄 | `533724f1e` |
| `aiworks/working/2026_12/task_m100_139_stage1.md` | 신규 | `385e46c6b` |
| `aiworks/working/2026_12/task_m100_139_stage2.md` | 신규 | `533724f1e` |
| `aiworks/working/2026_12/task_m100_139_stage3.md` | 신규 | Stage 3 커밋 |
| `aiworks/plans/2026_12/task_m100_139.md`, `aiworks/plans/2026_12/task_m100_139_impl.md`, `aiworks/todos/2026_12/todo_20261202.md` | 신규·갱신 | Stage 3 커밋 |

`now-cm-data`의 `build.gradle`, Java 소스, DBML, 의존성 버전 변경 없음.

## 4. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. JUnit 51건·실패 0 |
| `:now-cm:now-cm-data:build --offline` | FAIL(기준선 실패만) | 종료 코드 1. JUnit 43건·실패 1건, 실패 ID가 기준선과 동일 |
| `:now-cm:now-cm-crypto-bc:build --offline` | FAIL(기준선 실패만) | 종료 코드 1. JUnit 27건·실패 16건, 실패 ID가 기준선과 동일 |
| 추가 소비 모듈 컴파일 | PASS | `:now-cm:now-cm-client`, `:now-cm:now-cm-graphql`, `:now-cm:now-cm-passwd`, `:now-cm:now-cm-token-jwt` 동시 `compileJava`, 종료 코드 0 |
| `:now-cm:now-cm-cmm:generatePomFileForMavenJavaPublication --offline` | PASS | `gson`·`uuid-creator` `compile`, 나머지 3개 `runtime` |
| 결함 재현(Stage 1 소스 원복) | FAIL(재현 성공) | 소비자 테스트 컴파일 오류 12건(`package com.google.gson does not exist`, `cannot access GUID`) |
| 신규 소비자 테스트 | PASS | `CmmPublicApiDependencyTest` 4건 통과·실패 0 |
| 회귀 기준선 | PASS | 3개 모듈 모두 신규 실패 0건, 기준선에서 사라진 실패 0건 |
| Graphify 갱신 | PASS | 종료 코드 0, 38537 노드, HTML 미생성 |
| `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, push·merge, Issue 조작, 운영 DDL | NOT_RUN | 금지 동작 |

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안과 §5 허용 파일 목록 | 작업지시자 "batch 모드 승인", 2026-12-02 |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋 | 같은 승인 |
| Stage 1 | 의존성 scope 정합화와 POM 확인 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 2 | 소비자 컴파일 계약 회귀 테스트 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 3 | 통합 검증·Graphify·보고 | 사전 일괄 승인(수행계획서 v1 §3) |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

직접 승인은 수행계획서·구현계획서 승인 1건이며, Stage 1~3은 사전 일괄 승인으로 처리했다.

## 6. 남은 위험·미검증

- **기준선 실패 17건 잔존**: `now-cm-data` 1건(`DefaultMapDataServiceTest`의 `UnsupportedOperationException`), `now-cm-crypto-bc` 16건(BouncyCastle `pad block corrupted`, `InvalidKeySpecException` 등). 착수 이전부터 존재하며 이번 변경으로 추가되거나 사라지지 않았다. 두 모듈의 빌드 명령은 이 때문에 종료 코드 1을 반환한다. 원인과 수정은 별도 작업 대상이다.
- **클래스패스 확대**: `api` 전환으로 `now-cm-cmm`의 모든 소비자의 컴파일 클래스패스에 `gson`·`uuid-creator`가 추가된다. 확인한 소비 모듈 4개는 문제가 없으나 저장소 전체 빌드는 부작용과 기준선 실패로 실행하지 않았다.
- **미사용 의존성**: `now-cm-cmm`의 `java-uuid-generator`·`commons-codec`은 이 모듈 소스에서 사용되지 않는다. 제거 시 게시 런타임 클래스패스가 바뀌므로 별도 작업으로 분리한다.
- **소비자 정리 미실시**: 6개 소비 모듈의 불필요해진 `gson` 직접 선언은 범위 밖이다.
- **수치 변환 정책**: `GsonMapDeserializer`의 정수 `Long` 반환 계약은 그대로다. 별도 이슈 대상이다.
- **미검증**: 외부 publish 소비자의 실제 컴파일·실행, 전체 저장소 빌드, 운영 배포 환경의 클래스패스 충돌 여부.

## 7. 최종 판정

Stage 1~3의 수락 기준을 충족했고 신규 테스트 실패·회귀 초과 실패·범위 이탈·미결 설계 결정이 없었다. **PASS**로 기록한다. 기준선 실패 17건과 외부 소비자 영향은 미검증 항목으로 명시한다.

## 8. 다음 승인 요청

1. 최종 결과보고서 승인
2. `local/devel` 통합 및 `devel` push (별도 승인)
3. GitHub #139 종료 (별도 승인)
