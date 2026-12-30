# #139 Stage 1 완료보고서 — 의존성 scope 정합화

- Issue: [GitHub #139](https://github.com/NowOne/now-msa/issues/139) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task139` · Worktree `../wt/task139/now-msa` · 기준 `a8882e94faf0397abcdeca7e939aae8f45ec86ad`
- 상태: `STAGE_IMPLEMENTING` (Stage 1/3) · Batch 사전 일괄 승인(수행계획서 v1 §3)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

수행계획서 §5 허용 목록 안에서만 변경했다.

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-cmm/build.gradle` | +6/-2 | `gson`·`uuid-creator`를 `implementation` → `api`로 전환하고 사유 주석 추가 |
| `aiworks/working/2026_12/task_m100_139_stage1.md` | 신규 (본 보고서) | — |

Java 소스와 공개 시그니처는 변경하지 않았다. `ulid-creator`·`java-uuid-generator`·`commons-codec` 선언과 모든 의존성 버전은 그대로다.

## 2. 구현 내용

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

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 9s`. `spotlessCheck`·`test` 포함 |
| `./gradlew :now-cm:now-cm-cmm:generatePomFileForMavenJavaPublication --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 6s`. `now-cm/now-cm-cmm/build/publications/mavenJava/pom-default.xml` 생성 |
| 게시 POM의 의존성 scope | PASS | `gson` 2.13.2와 `uuid-creator` 5.3.7이 `<scope>compile</scope>`, `ulid-creator`·`java-uuid-generator`·`commons-codec`이 `<scope>runtime</scope>`로 기록됨 |
| `:now-cm:now-cm-data:dependencies --configuration testCompileClasspath` (수정 전) | FAIL(결함 확인) | `gson`·`uuid-creator`가 `now-cm-cmm` 경유로 나타나지 않음. `now-cm-data`는 `api project(':now-cm:now-cm-cmm')`만 선언 |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 소스 변경 1개와 착수 전 문서 3개만 확인 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 미실행 |

## 4. 기준선 측정

Stage 2 착수 전에 소비 모듈의 기존 실패를 측정해 기준선으로 확정했다. 이 실패들은 **변경 이전 상태**에서 이미 존재하며 본 작업과 무관하다.

| 모듈 | 테스트 | 실패 | 실패 테스트 ID |
|---|---:|---:|---|
| `now-cm-data` | 39 | 1 | `DefaultMapDataServiceTest.test_returned_data_does_not_expose_internal_state()` (`UnsupportedOperationException`) |
| `now-cm-crypto-bc` | 27 | 16 | `ClientSecretTest` 3건, `InitKeyServiceTest` 3건, `LicenseTest` 1건, `MsgCryptoServiceTest` 4건, `MsgEncryptoTest` 1건, `PortableKeyEncryptorTest` 2건, `CBCToGCMInitKeyServiceTest` 2건 (BouncyCastle `pad block corrupted` 등) |

`now-cm-data`와 `now-cm-crypto-bc`의 모듈 빌드 명령은 이 기준선 실패 때문에 종료 코드 1을 반환한다. 따라서 Stage 2·3의 통과 기준은 **모듈 전체 명령의 종료 코드 0이 아니라, 기준선 실패 목록과 동일한 실패만 남고 신규 실패가 없는 것**으로 정의하고, 모듈 전체 결과는 기준선과 테스트 ID 단위로 대조한다. 이 기준선 실패들은 Stage 3 보고서에 잔여 항목으로 기록한다.

## 5. 위험·미해결·다음 단계

- 위험: `api` 전환으로 `now-cm-cmm`의 게시 산출물 POM에서 `gson`·`uuid-creator`가 `runtime`에서 `compile` scope로 바뀐다. 외부 소비자의 컴파일 클래스패스에 두 라이브러리가 추가된다. 버전은 바뀌지 않는다.
- 위험: `now-cm-cmm`에 의존하는 다수 모듈의 컴파일 클래스패스가 넓어진다. Stage 3에서 주요 소비 모듈의 컴파일을 확인한다.
- 미해결: `now-cm-cmm`의 `java-uuid-generator`·`commons-codec`은 이 모듈 소스에서 사용되지 않는다. 제거 시 게시 런타임 클래스패스가 바뀌므로 수행계획서 §6 잔여 항목으로 남긴다.
- 미해결: 6개 소비 모듈의 불필요해진 `gson` 직접 선언 정리는 범위 밖이다.
- 다음 단계: Stage 2 — `now-cm-data`에 직접 의존성 선언 없는 소비자 회귀 테스트 추가 및 컴파일·동작 검증.

## 6. 승인 상태

Stage 1은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
