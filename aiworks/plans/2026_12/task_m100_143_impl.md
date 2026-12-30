# #143 구현계획서 v1 — 민감정보·파일 유틸리티의 호출 계약 정리 (F-07)

- 기준: [수행계획서 v1](task_m100_143.md), `local/task143`, `2eee9e1ac`. Stage 1~3 Batch 범위는 승인 대상이며, 이 구현계획서의 승인 전에는 소스 수정·단계 커밋을 하지 않는다.
- 허용 파일과 예산은 수행계획서 §5 그대로 적용한다.

## 1. Stage 1 — 계약 문서화와 기준선 테스트

- `docs/manual/architecture.md`에 민감정보·파일 저장 계약 절을 추가한다(한국어, 간결하게).
  - `SecureString`은 삭제해도 길이가 남고 값은 NUL이 된다. 삭제 후 비교는 그 NUL 문자열과 비교한 결과가 된다. 비교는 길이가 같을 때 누적 XOR로 수행한다. `toString()`은 값을 노출하지 않는 고정 문자열이다.
  - `ByteUtil`의 `charsToBytes(char[])`·`bytesToChars(byte[])` 등 편의 오버로드는 기본으로 호출자 배열을 지운다. 호출자가 배열을 계속 써야 하면 `isRemove=false`를 명시한다. `charToBytesSecure`·`bytesToCharSecure`는 배열을 지우지 않는다.
  - `FileContentInfo`는 저장 경계의 검증기가 아니다. 루트 격리·확장자/MIME 허용목록·크기 상한을 보장하지 않는다. 현재 저장 파일명은 서버가 만든 UUID다. Content-Type은 클라이언트 제공 값이 우선이고 probe는 빈 값일 때만 쓴다. 크기 상한은 호출자가 지정할 수 있고 기본값은 무제한이다.
  - 비밀·키는 운영 저장소와 실제 키 값으로 검증하지 않는다.
- 기준선 테스트를 현재 계약 그대로 보강한다. 이 단계에서는 제품 동작을 바꾸지 않는다.
  - `SecureStringTest`: `clear()` 후 길이 유지와 `asString()`이 `"000"` 형태가 되는 현재 동작, `isEquals`가 빈 값·null·길이 불일치·일치·불일치에서 무엇을 돌려주는지, `toString()`이 값을 노출하지 않는지, `charAt`·`toChars`·`toBytes` 결과를 고정한다.
  - `ByteUtilTest`: 편의 오버로드가 호출자 배열을 지우는지, `isRemove=false`면 지우지 않는지, `charToBytesSecure`·`bytesToCharSecure`가 배열을 지우지 않는지를 고정한다.
  - `FileContentInfoTest`: 임시 디렉터리에 저장해 크기·SHA-256·원자적 이동·크기 불일치 정리·정리 실패 suppressed를 확인하고, Content-Type 우선순위(클라이언트 값 우선)·확장자 추출·`targetPath()` 반환값을 고정한다. 운영 경로·실제 비밀을 쓰지 않는다.

## 2. Stage 2 — 확정된 4건 교정

- **SecureString 삭제 채움값**: `clear()`가 `chars`를 `'\0'`으로 채우도록 바꿔 삭제 후 값이 NUL이 되게 한다. `pad`는 0으로 유지한다. 삭제 후 길이는 유지되고 `asString()`은 NUL 문자열이 된다는 것을 Javadoc에 명시한다. 저장소 내 호출자가 없어 내부 호환 영향은 없다.
- **SecureString 비교**: 길이가 같을 때 전체 문자를 누적 XOR로 비교해 첫 불일치에서 반환하지 않게 한다. 반환값은 지금과 동일하다. 길이가 다르면 지금처럼 즉시 false를 반환하며 그 사실도 Javadoc에 적는다. `isEquals(CharSequence, boolean)`의 `bothEmpty` 의미는 그대로 둔다.
- **FileContentInfo 크기 상한**: `from(...)`과 저장 경로에 선택적 최대 크기 인자를 추가한다. 기본값은 무제한이라 현재 호출자는 동작이 변하지 않는다. 상한이 지정되면 복사 도중 상한을 넘는 즉시 중단하고 저장된 임시 파일을 정리한 뒤 예외를 낸다. 상한은 바이트 기준이다. 상한 초과 예외는 기존 예외 계약을 따르되 메시지에 상한과 실제 크기를 담는다.
- **uploadAttach 산출물 정리**: `now-cm-webmvc-upload`의 첨부 흐름이 `uploadFile`과 같은 방식으로 실패 시 이미 만든 산출물을 정리한다. 정상 경로와 응답 형태는 바꾸지 않는다.
- 회귀 테스트를 추가한다.
  - `SecureStringTest`: 삭제 후 값이 NUL이며 길이가 유지되는지, 삭제 후 비교가 그 NUL 문자열과 일치하는지, 길이가 같은 두 문자열의 비교가 일치·불일치 모두 올바른 결과를 내는지.
  - `FileContentInfoTest`: 상한을 넘기는 입력이 저장되지 않고 임시 파일이 남지 않는지, 상한을 넘지 않는 입력이 정상 저장되는지, 상한 미지정 시 기존 동작과 같은지.
  - `AbstractFileUploadControllerTest`(신규): 첨부 실패 시 만들어진 산출물이 남지 않는지. 파일 저장 없이 컨트롤러 흐름만 검증한다.

## 3. Stage 3 — 통합 검증과 기록

- `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon`과 `./gradlew :now-cm:now-cm-webmvc-upload:build --offline --console=plain --no-daemon`을 실행하고 종료 코드와 JUnit XML 합계를 기록한다. 착수 시 두 모듈의 기준선을 먼저 측정해 이후와 비교한다.
- 변경 파일이 수행계획서 §5 목록 이내인지 `git status`로 대조하고 `git diff --check`를 실행한다.
- 소스 변경이 있으면 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 Worktree 안에서 실행하고 HTML이 없음을 확인한다. `graphify-out/`에 자동 생성되는 로컬 메타데이터·캐시·잠금 파일은 커밋하지 않는다.
- `aiworks/working/2026_12/task_m100_143_stage{N}.md`와 `aiworks/report/2026_12/task_m100_143_report.md`를 작성한다. 최종 보고서에는 사전 일괄 승인된 Stage와 직접 승인 항목을 구분해 기록하고, 문서화만 하고 코드로 고치지 않은 항목과 범위 밖으로 남긴 선행 결함도 남긴다.
- 통합(merge·push)과 Issue 종료는 최종 승인 이후에만 수행한다.

## 검증 명령과 기준선

| 대상 | 명령 | 기준선 |
|---|---|---|
| `now-cm-cmm` | `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | 착수 시 측정 |
| `now-cm-webmvc-upload` | `./gradlew :now-cm:now-cm-webmvc-upload:build --offline --console=plain --no-daemon` | 착수 시 측정 |
| 금지 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB·운영 파일 접근 | 실행하지 않음 |

## 중단 기준

- 검증 명령 종료 코드 1, 신규 테스트 실패, 기준선 회귀 초과 실패
- 허용 파일 목록 밖 파일·모듈·공개 API 변경 필요
- 삭제 채움값·비교 방식·크기 상한·정리 범위에 대한 미결 설계 결정
- 실행 예산(120분·30파일·6커밋) 초과
- 사용자 미커밋 변경과의 충돌

발생 시 판단 없이 중단하고 사유를 기록한다. 대안 조안을 직접 적용하지 않는다.

## 승인 요청

이 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋 승인을 요청한다. 최종 보고, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
