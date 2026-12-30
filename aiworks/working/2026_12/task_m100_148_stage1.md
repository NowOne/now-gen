# #148 Stage 1 완료보고서 — 저장 계층 상한 계약 교정

- Issue: [GitHub #148](https://github.com/NowOne/now-msa/issues/148) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task148` · Worktree `../wt/task148/now-msa` · 기준 `d673b9634`
- 상태: `STAGE_IMPLEMENTING` (Stage 1/3) · Batch 사전 일괄 승인(수행계획서 v1 §3, 구현계획서 v1)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/FileContentInfo.java` | +23/-22 | 기본 상한 100MB, 무제한 센티넬 제거, 단일 제한 복사 경로 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/FileContentInfoTest.java` | +77/-6 | 잘못된 인자·경계값·기본값 경로 검증 |
| `docs/manual/architecture.md` | +1/-1 | 「민감정보·파일 저장 계약」절의 상한 서술 갱신 |

## 2. 구현 내용

- `UNLIMITED_SIZE = -1L` 센티넬을 제거하고 `public static final long DEFAULT_MAX_FILE_SIZE = 104857600L`(100MB) 공개 상수를 추가했다.
- 상한 미지정 오버로드(`from(...)` 3개, `store(...)`)는 100MB 기본 상한을 사용한다. **#143에서 무제한이었던 경로의 동작이 100MB로 바뀐다.**
- 상한을 받는 오버로드와 `store(...)`는 0 이하·음수 값을 `IllegalArgumentException`으로 거부한다. 검사는 경로·디렉터리 생성보다 먼저 이뤄져 파일이 만들어지지 않는다.
- 무제한 복사 경로(`copy`)를 제거해 모든 저장이 제한 있는 단일 경로를 쓴다. 상한 초과 시 첫 초과 바이트에서 읽기를 멈추고 임시 파일을 정리한 뒤 `File size limit exceeded. limit=..., actual=...` 예외를 낸다.
- Javadoc에 기본 상한, 상한 해제 값이 없음, 양수만 유효, 웹 계층이 설정값을 전달한다는 사실을 적었다.

### 공개 API 형태

| 메서드 | 상한 |
|---|---|
| `from(input, itemName, contentType, infoMap, uploadPath, targetPath)` | 기본 100MB, 예상 크기 검사 없음 |
| `from(input, itemName, contentType, sourceFileSize, infoMap, uploadPath, targetPath)` | 기본 100MB |
| `from(input, itemName, contentType, sourceFileSize, maxFileSize, infoMap, uploadPath, targetPath)` | 명시 상한(양수) |
| `store(input, targetPath)` / `store(input, targetPath, sourceFileSize)` | 기본 100MB |
| `store(input, targetPath, sourceFileSize, maxFileSize)` | 명시 상한(양수) |

기존 공개 `from` 오버로드와 `protected store` 오버로드 시그니처는 제거하지 않았다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --dry-run --offline` | PASS | 종료 코드 0. GenTest·생성 태스크 없음 |
| `:now-cm:now-cm-cmm:build --offline` 변경 전·후 | PASS | 종료 코드 0. JUnit XML 17개 기준 89건 → 92건, `FileContentInfoTest` 9 → 12건. 실패·오류·건너뜀 모두 0 |
| `:now-cm:now-cm-webmvc-upload:build --offline` | PASS | 종료 코드 0. 변경된 cmm API로 컴파일 성공, JUnit 1건 통과 |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 3개 파일과 착수 전 문서만 확인 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, Graphify, 100MB 실파일 쓰기 |

## 4. 테스트가 고정하는 계약

- `DEFAULT_MAX_FILE_SIZE`가 104857600이다.
- 상한 0과 -1은 `IllegalArgumentException`으로 거부되고, 이때 파일·디렉터리가 만들어지지 않으며 입력 스트림이 소모되지 않는다.
- 상한과 같은 크기는 저장된다(상한은 포함).
- 상한보다 1바이트 큰 크기는 거부되고 메시지에 상한과 관측 크기가 담기며, 최종·임시 파일이 모두 남지 않는다.
- 상한 미지정 경로와 기본값 명시 경로의 저장 결과(크기·체크섬)가 같다. 100MB를 실제로 만들지 않고 기본값이 적용됨을 확인한다.

## 5. 위험·미해결·다음 단계

- 위험: **#143의 동작 변경** — 상한 미지정 경로가 무제한에서 100MB로 바뀐다. 저장소 내 호출자는 `FileUploadInfo` 하나뿐이라 영향 범위는 업로드 계층으로 한정된다. 최종 보고서에 명시한다.
- 위험: 공개 상수 `DEFAULT_MAX_FILE_SIZE`를 새로 노출했다. 외부 소비자가 상한을 직접 지정하면 이 값과 어긋날 수 있으므로 웹 계층은 Stage 2에서 설정값을 명시적으로 전달한다.
- 미해결: 웹 계층 설정 연결은 Stage 2에서 진행한다. `DefaultFileUploadService` null 스텁, 업로드 경로 격리·MIME 허용목록은 범위 밖이다.
- 다음 단계: Stage 2 — `file.upload.max-size` 설정값을 `FileUploadInfo` → `FileContentInfo`로 명시적으로 전달하고, 설정값 적용을 회귀 테스트로 고정한다.

## 6. 승인 상태

Stage 1은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
