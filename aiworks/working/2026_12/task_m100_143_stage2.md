# #143 Stage 2 완료보고서 — 확정된 4건 교정

- Issue: [GitHub #143](https://github.com/NowOne/now-msa/issues/143) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task143` · Worktree `../wt/task143/now-msa` · Stage 1 커밋 `3c61c4125`
- 상태: `STAGE_IMPLEMENTING` (Stage 2/3) · Batch 사전 일괄 승인 범위 + 범위 확장 승인
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/SecureString.java` | +18/-21 | 삭제 채움값 `'\0'`, 동일 길이 누적 XOR 비교, Javadoc 정리 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/FileContentInfo.java` | +67/-3 | 선택적 바이트 상한과 조기 중단, 역할 Javadoc 정정 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/ByteUtil.java` | +18/-8 | 배열 소거 계약 Javadoc만 변경(동작 없음) |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/secure/SecureStringTest.java` | +12/-8 | NUL 계약·동일 길이 비교 검증 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/FileContentInfoTest.java` | +59/-0 | 조기 중단·임시 파일 정리·상한 경계·기본 무제한 |
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java` | +24/-15 | 첨부 실패 시 산출물 정리, 정리 로직 공통화 |
| `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java` | 신규 59줄 | 첨부 실패 시 산출물 미잔존 회귀 테스트 |
| `now-cm/now-cm-webmvc-upload/build.gradle` | +2/-0 | 테스트 범위 servlet-api·slf4j-api 선언(작업지시자 승인) |
| `docs/manual/architecture.md` | +3/-4 | 최종 계약 반영, Stage 2 안내 제거 |

## 2. 구현 내용

### 2.1 SecureString

- `clear()`가 `chars`를 `'\0'`으로 채운다. `pad`는 0으로 유지되고 길이는 유지된다. 삭제 후 비교는 그 NUL 문자열과 비교한 결과가 된다.
- `isEquals(CharSequence, boolean)`은 길이를 먼저 비교해 다르면 즉시 거짓을 반환하고, 길이가 같고 비어 있지 않으면 모든 문자의 XOR 차이를 누적해 비교한다. 첫 불일치에서 반환하지 않으므로 비교 위치가 타이밍으로 드러나지 않는다. 반환값과 `bothEmpty` 의미는 그대로다.
- 공개 시그니처는 변경하지 않았다.

### 2.2 FileContentInfo

- `from(...)`에 선택적 `maxFileSize`를 받는 오버로드를 추가했다. 기존 시그니처는 유지되고 기존 호출은 무제한 경로를 그대로 쓴다. 음수는 무제한, 상한은 포함(inclusive) 기준 바이트다.
- 상한이 지정되면 복사 도중 상한을 넘는 첫 바이트에서 중단하고 임시 파일을 정리한 뒤, 상한과 중단 시점까지 읽은 크기를 담은 `IOException`을 낸다.
- 역할 Javadoc에서 "확장자 및 Content-Type 확인"을 "정규화(클라이언트 값 우선)"로 고치고, 저장 경계의 검증기가 아니며 루트 격리·확장자/MIME 허용목록을 보장하지 않는다고 명시했다.

### 2.3 AbstractFileUploadController

- 첨부 흐름이 일반 업로드와 같은 정리 로직을 쓰도록 바꿨다. 정리 로직은 `deleteArtifacts` 한 곳으로 합쳤고, 정리 실패는 원래 예외에 suppressed로 붙는다.
- 성공 경로와 응답 형태는 바뀌지 않았다.

### 2.4 ByteUtil

- 동작 변경 없이 Javadoc만 보강했다. 편의 오버로드의 기본 배열 소거, `isRemove=false`로 보존, `charToBytesSecure`·`bytesToCharSecure`는 소거 없음.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0. JUnit 89건·실패 0·오류 0·건너뜀 0 |
| `:now-cm:now-cm-webmvc-upload:build --offline` | PASS | 종료 코드 0. JUnit 1건·실패 0. `AbstractFileUploadControllerTest#attachRemovesBothArtifactsAndPropagatesTheOriginalFailure` 통과 |
| `:now-cm:now-cm-webmvc-upload:test --offline --rerun-tasks` | PASS | 종료 코드 0, 테스트 재실행 확인 |
| 오케스트레이터 재검증 | PASS | 두 모듈 동시 빌드 종료 코드 0, `BUILD SUCCESSFUL in 6s`. `now-cm-cmm` 89건·실패 0, `now-cm-webmvc-upload` 1건·실패 0 |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 승인된 9개 파일과 미추적 계획서 2개만 확인. `build/` 산출물 미표시 |
| `git diff --check` | PASS | 공백 오류 없음 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, Graphify, 운영 파일·실제 비밀 |

포맷 위반이 두 차례 발생했다. `spotlessApply` 대신 소스 수동 수정으로 해결했다.

## 4. 범위 확장 기록

Stage 2 초입 시 업로드 모듈의 `compileTestJava`가 `package jakarta.servlet.http does not exist`로 실패했다. `now-cm-webmvc-upload`에는 테스트가 한 번도 없어 `jakarta.servlet-api`와 `slf4j-api`가 `compileOnly`로만 선언돼 있었기 때문이다. `build.gradle`은 승인된 허용 목록에 없어 작업을 중단하고, **작업지시자가 해당 파일에 테스트 범위 선언 2줄 추가를 승인**했다. 버전 변수는 기존 값을 재사용했고 운영 의존성은 바뀌지 않았다.

## 5. 위험·미해결·다음 단계

- 위험: `SecureString.clear()`의 삭제 후 값이 `'0'`에서 NUL로 바뀌는 외부 계약 변경이다. 저장소 내 호출자는 없고 내부 호환 영향은 없으나, 외부 publish 소비자가 삭제 후 값이나 비교 결과에 의존한다면 결과가 달라진다. 최종 보고서에 명시한다.
- 위험: `FileContentInfo.from(...)` 오버로드가 추가돼 공개 API 표면이 늘어난다. 기존 시그니처는 유지되고 기본값이 무제한이므로 기존 호출 동작은 같다.
- 위험: 첨부 흐름이 이제 실패 시 산출물을 지운다. 이전에 남던 고아 파일이 사라지는 방향의 변경이며 정상 경로에는 영향이 없다.
- 미해결: `DefaultFileUploadService`가 전 메서드 null 스텁인 선행 결함, 업로드 경로 루트 격리·MIME 허용목록 부재, `ByteUtil` 기본 삭제 반전은 이번 범위 밖이다. 최종 보고서와 후속 이슈로 남긴다.
- 다음 단계: Stage 3 — 통합 검증, 허용 범위 대조, Graphify 갱신, 최종 결과보고서.

## 6. 승인 상태

Stage 2는 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함되며, `now-cm-webmvc-upload/build.gradle` 추가만 작업지시자가 별도로 승인했다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
