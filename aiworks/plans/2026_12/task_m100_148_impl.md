# #148 구현계획서 v1 — 파일 저장 크기 상한 기본값 지정과 웹 업로드 설정 연결 (F-07 후속)

- 기준: [수행계획서 v1](task_m100_148.md), `local/task148`, `d673b9634`. Stage 1~3 Batch 범위는 승인 대상이며, 이 구현계획서의 승인 전에는 소스 수정·단계 커밋을 하지 않는다.
- 허용 파일과 예산은 수행계획서 §5 그대로 적용한다.

## 1. Stage 1 — 저장 계층 상한 계약 교정

- `FileContentInfo`에서 무제한 센티넬을 제거한다.
  - `UNLIMITED_SIZE` 상수를 없애고 `DEFAULT_MAX_FILE_SIZE = 104857600L`(100MB) 공개 상수를 둔다.
  - 상한 미지정 오버로드는 기본값 100MB로 동작한다. `store(input, targetPath, sourceFileSize)` 도 동일하게 기본값을 사용한다.
  - 상한을 받는 오버로드와 `store`는 0 이하·음수 값을 `IllegalArgumentException`으로 거부한다. "음수는 무제한" 규칙을 없앤다.
  - `copyWithLimit`은 항상 상한이 있는 경로로 동작한다. 남은 허용 바이트를 넘겨 읽되 초과분을 버퍼에 쓰지 않고 중단하며, 초과 시 상한과 관측 크기를 담은 `IOException`을 낸다.
  - Javadoc에 기본 상한 100MB, 설정 키가 웹 계층에 있다는 점, 무제한 센티넬이 없다는 점을 적는다.
- 회귀 테스트(`FileContentInfoTest`):
  - 기본 상한 상수가 104857600이다.
  - 상한 미지정 오버로드가 기본 상한을 사용한다(상한 전달 경로와 동일한 계산을 하므로 작은 상한을 넘기는 형태로 확인).
  - 0·음수 상한이 `IllegalArgumentException`으로 거부된다.
  - 상한과 같은 크기는 저장되고, 상한보다 1바이트 큰 크기는 저장되지 않고 임시 파일이 남지 않는다.
  - 상한 미지정 경로에서 100MB를 실제로 만들지 않고, 기본 상한이 적용된다는 사실을 상한 전달 경로의 동일한 계산으로 검증한다.

## 2. Stage 2 — 웹 업로드 계층 설정값 연결

- `DefaultFileUploadController`가 `@Value("${file.upload.max-size:104857600}")`로 상한을 읽어 `AbstractFileUploadController` 생성자에 전달한다. 기존 `file.upload.path`과 같은 방식이다.
- `AbstractFileUploadController`는 상한을 보관하고 업로드·첨부 흐름에서 `FileUploadInfo`로 넘긴다. 기존 생성자 형태는 유지하고 상한을 받는 형태를 추가한다(기존 생성자는 기본 상한을 사용한다).
- `FileUploadInfo`는 상한을 받는 `from(...)` 형태를 추가해 `FileContentInfo.from(...)`으로 전달한다. 기존 `from(...)` 형태는 유지하고 기본 상한을 사용한다.
- 회귀 테스트:
  - 컨트롤러에 작은 상한을 넣어 업로드하면 저장이 거부되고 만들어진 산출물이 남지 않는다. 실패 시 예외에 상한과 관측 크기가 담긴다.
  - 설정값이 없으면 기본 상한(100MB)이 사용된다.
  - 실제 운영 파일 경로와 실제 비밀은 쓰지 않고 `@TempDir`과 테스트 대역만 쓴다.

## 3. Stage 3 — 통합 검증과 기록

- `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon`과 `./gradlew :now-cm:now-cm-webmvc-upload:build --offline --console=plain --no-daemon`을 실행하고 종료 코드와 JUnit XML 합계를 기록한다. 착수 시 두 모듈의 기준선을 먼저 측정해 이후와 비교한다.
- 변경 파일이 수행계획서 §5 목록 이내인지 `git status`로 대조하고 `git diff --check`를 실행한다.
- `docs/manual/architecture.md`의 「민감정보·파일 저장 계약」절을 갱신한다. 기본 상한 100MB, 웹 계층 설정 키 `file.upload.max-size`, 무제한 센티넬 없음, 0 이하·음수 인자는 잘못된 인자라는 사실을 명시한다.
- 소스 변경이 있으면 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 Worktree 안에서 실행하고 HTML이 없음을 확인한다. `graphify-out/`에 자동 생성되는 로컬 메타데이터·캐시·잠금 파일은 커밋하지 않는다.
- `aiworks/working/2026_12/task_m100_148_stage{N}.md`와 `aiworks/report/2026_12/task_m100_148_report.md`를 작성한다. 최종 보고서에는 사전 일괄 승인된 Stage와 직접 승인 항목을 구분해 기록하고, #143에서 바뀐 동작(상한 미지정 경로가 무제한에서 100MB로 변경)도 명시한다.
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
- 기본 상한 값·설정 키·전달 경로에 대한 미결 설계 결정
- 실행 예산(120분·30파일·6커밋) 초과
- 사용자 미커밋 변경과의 충돌

발생 시 판단 없이 중단하고 사유를 기록한다. 대안 조안을 직접 적용하지 않는다.

## 승인 요청

이 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋 승인을 요청한다. 최종 보고, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
