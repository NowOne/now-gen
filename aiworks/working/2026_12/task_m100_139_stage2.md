# #139 Stage 2 완료보고서 — 소비자 컴파일 계약 검증

- Issue: [GitHub #139](https://github.com/NowOne/now-msa/issues/139) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task139` · Worktree `../wt/task139/now-msa` · Stage 1 커밋 `385e46c6b`
- 상태: `STAGE_IMPLEMENTING` (Stage 2/3) · Batch 사전 일괄 승인 범위
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/CmmPublicApiDependencyTest.java` | 신규 (69줄) | 직접 의존성 선언 없는 소비자 컴파일·동작 회귀 테스트 4건 |
| `aiworks/working/2026_12/task_m100_139_stage2.md` | 신규 (본 보고서) | — |

`now-cm-data`의 `build.gradle`은 변경하지 않았다. 테스트가 컴파일되려면 `api` 전이가 실제로 동작해야 한다.

## 2. 구현 내용

`now-cm-data`는 `gson`과 `uuid-creator`를 직접 선언하지 않고 `api project(':now-cm:now-cm-cmm')`만으로 의존한다. 이 모듈에서 `now-cm-cmm`의 공개 외부 타입을 그대로 사용하는 테스트를 추가했다. 테스트가 컴파일되고 통과한다는 사실 자체가 `api` 전이의 증거가 된다.

| 테스트 | 고정하는 계약 |
|---|---|
| `derivesVersion3UuidFromPublicGuidType` | `UuidUtil.v3(GUID, String)`을 `com.github.f4b6a3.uuid.alt.GUID` 인자로 호출할 수 있다 |
| `derivesVersion5UuidFromPublicGuidType` | `UuidUtil.v5(GUID, String)`도 동일하게 호출할 수 있다 |
| `exposesTypeAdapterAsPublicGsonExtension` | `CustomizedObjectTypeAdapter`를 `com.google.gson.TypeAdapter<Object>`로 업캐스트해 쓸 수 있다 |
| `exposesJsonDeserializerAsPublicGsonExtension` | `GsonMapDeserializer`를 `com.google.gson.JsonDeserializer<Map<String, Object>>`로 업캐스트해 쓸 수 있고 정수는 `Long`으로 유지된다 |

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| 결함 재현(Stage 1 소스 원복, `git stash`) | FAIL(재현 성공) | `:now-cm:now-cm-data:compileTestJava` 종료 코드 1. `package com.github.f4b6a3.uuid.alt does not exist`, `package com.google.gson does not exist`, `cannot access GUID` 등 컴파일 오류 12건 |
| `./gradlew :now-cm:now-cm-data:test --offline --tests '*CmmPublicApiDependencyTest*'` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. JUnit XML `CmmPublicApiDependencyTest` 4건 통과·실패 0·오류 0 |
| `./gradlew :now-cm:now-cm-data:build --offline --console=plain --no-daemon` | FAIL(기준선 실패만) | 종료 코드 1. 신규 테스트 4건은 통과. 유일한 실패는 기준선과 동일한 `DefaultMapDataServiceTest.test_returned_data_does_not_expose_internal_state()` 1건. XML 합계 43건·실패 1건 |
| 회귀 기준선 대조 | PASS | 착수 기준선 39건·실패 1건 → Stage 2 종료 시 43건·실패 1건. 신규 4건은 모두 통과했고 실패 테스트 ID가 동일하다 |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 소스 변경 1개(신규 테스트)와 착수 전 문서 3개만 확인 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 미실행 |

## 4. 테스트 작성 중 바로잡은 기대값

초안은 `GsonMapDeserializer`가 정수를 `Integer`로 반환한다고 가정했고 `CustomizedObjectTypeAdapter`를 `GsonBuilder.registerTypeAdapter(Object.class, …)`로 등록했다. 두 가정 모두 실제 동작과 달랐다.

- Gson은 `Object` 타입의 기본 어댑터를 덮어쓸 수 없어 `IllegalArgumentException: Cannot override built-in adapter for class java.lang.Object`이 발생했다. 어댑터를 직접 구동하는 방식으로 바꿨다.
- `GsonMapDeserializer.processNumber`는 소수점이 없는 숫자를 `long`으로 반환한다. 기대값을 `Long`으로 수정했다.

테스트는 공개 타입이 **사용 가능한지**를 검증하는 것이 목적이므로, 라이브러리의 수치 변환 정책 자체를 바꾸지 않고 기대값을 실제 계약에 맞췄다. 이 수치 정책은 #139 범위가 아니며 별도 이슈 대상이다.

포맷 위반이 두 차례 발생했다. `spotlessJavaCheck` 지적에 따라 소스를 수동 수정했고 `spotlessApply`는 실행하지 않았다.

## 5. 위험·미해결·다음 단계

- 위험: `now-cm-data`가 `gson`을 직접 선언하지 않아도 되는 것은 `api` 전이 덕분이지만, 이는 `now-cm-cmm`이 `gson`을 `api`로 유지하는 동안에만 성립한다. `now-cm-cmm`이 언제든 `gson`의 공개 타입 사용을 중단하면 이 테스트는 컴파일이 아니라 계약 위반으로 실패해야 한다. 현재 상태는 두 상황이 구분되지 않는다.
- 미해결: `now-cm-data` 모듈 빌드 명령은 기준선 실패 1건 때문에 종료 코드 1을 반환한다. 이 실패는 본 작업 이전부터 존재하며 `DefaultMapDataServiceTest`가 반환 맵의 불변성 보장을 검증하는 과정에서 발생하는 `UnsupportedOperationException`이다. Stage 3에서 잔여 항목으로 기록한다.
- 다음 단계: Stage 3 — 영향 모듈 통합 검증, 허용 범위 대조, Graphify 갱신, 최종 보고서.

## 6. 승인 상태

Stage 2는 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
