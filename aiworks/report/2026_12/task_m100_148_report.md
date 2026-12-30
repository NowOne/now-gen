# #148 최종 결과보고서 — 파일 저장 크기 상한 기본값 지정과 웹 업로드 설정 연결 (F-07 후속)

- Issue: [GitHub #148](https://github.com/NowOne/now-msa/issues/148) (상위 추적 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task148` · Worktree `../wt/task148/now-msa` · 기준 `d673b9634`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 위험도 `HIGH`
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `graphify`

## 1. 목표와 결과 요약

무제한 상태로 열려 있던 파일 저장 크기 상한에 선을 긋고, 웹 업로드 계층이 설정값으로 상한을 명시적으로 전달하게 했다.

| 목표 | 결과 |
|---|---|
| 상한을 항상 최대 바이트 수로 표현하고 무제한 센티넬 제거 | 달성. `UNLIMITED_SIZE(-1)` 제거, 해제 경로 없음 |
| 기본 상한 100MB, 0 이하·음수 인자는 잘못된 인자 | 달성. `DEFAULT_MAX_FILE_SIZE = 104857600L`, `IllegalArgumentException` |
| 상한 미지정 경로의 동작 변경을 회귀 테스트로 고정 | 달성(#143의 무제한 → 100MB) |
| 웹 계층이 `file.upload.max-size`(기본 104857600)를 명시적으로 전달 | 달성. 일반 업로드·첨부 두 경로 모두 |
| 초과 시 조기 중단·임시 파일 정리 | 달성. 첫 초과 바이트에서 중단하고 상한·관측 크기를 담은 예외 |
| 운영 파일·실제 비밀 미사용 | 준수. `@TempDir`와 테스트 대역만 사용 |

## 2. 구현 내용

### 2.1 저장 계층

- `FileContentInfo.UNLIMITED_SIZE`를 제거하고 `public static final long DEFAULT_MAX_FILE_SIZE = 104857600L`(100MB)을 추가했다.
- 상한 미지정 오버로드(`from(...)` 3개, `store(...)`)는 100MB 기본 상한을 사용한다.
- 상한을 받는 경로는 0 이하·음수를 `IllegalArgumentException`으로 거부하며, 검사는 경로·디렉터리 생성보다 먼저 이뤄진다.
- 무제한 복사 경로(`copy`)를 제거해 모든 저장이 제한 있는 단일 경로(`copyWithLimit`)를 쓴다.

### 2.2 웹 업로드 계층

- `DefaultFileUploadController`가 `@Value("${file.upload.max-size:104857600}")`로 상한을 읽는다. 기존 `file.upload.path`과 같은 방식이다.
- `AbstractFileUploadController`는 상한을 보관해 일반 업로드와 첨부 두 경로에 전달한다. 기존 4인자 생성자는 `DEFAULT_MAX_FILE_SIZE` 위임으로 유지된다.
- `FileUploadInfo`는 상한을 받는 `from(...)` 형태를 추가했다. 기존 공개 형태는 모두 유지되고 기본 상한을 사용한다.

전달 경로:
```
DefaultFileUploadController:36-38 (@Value)
  → AbstractFileUploadController:47-58
    → 일반:141-142 / 첨부:163-164
      → FileUploadInfo:93-105 → :138-151 → :187-209 → :302-317
        → FileContentInfo:172 store(..., maxFileSize) → :225 copyWithLimit(..., maxFileSize)
```

### 2.3 하지 않은 것

`spring.servlet.multipart` 설정 값 변경, `DefaultFileUploadService` 구현, 업로드 경로·파일명 생성 방식 변경, 기존 공개 시그니처 제거, 운영 파일·실제 비밀 사용.

## 3. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/FileContentInfo.java` | +23/-22 | `0b308de6b` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/FileContentInfoTest.java` | +77/-6 | `0b308de6b` |
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/FileUploadInfo.java` | +107/-32 | `40f51ced7` |
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java` | +15/-4 | `40f51ced7` |
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileUploadController.java` | +11/-2 | `40f51ced7` |
| `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java` | +76/-1 | `40f51ced7` |
| `docs/manual/architecture.md` | +2/-2 | `0b308de6b`, `40f51ced7` |
| `aiworks/working/2026_12/task_m100_148_stage{1,2,3}.md` | 신규 | 각 Stage 커밋 |

## 4. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0. JUnit 92건·실패 0·오류 0·건너뜀 0 |
| `:now-cm:now-cm-webmvc-upload:build --offline` | PASS | 종료 코드 0. JUnit 4건·실패 0·오류 0·건너뜀 0 |
| 두 모듈 동시 빌드(오케스트레이터 재검증) | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s` |
| 회귀 기준선 | PASS | `now-cm-cmm` 89→92건, `now-cm-webmvc-upload` 1→4건, 전 구간 실패 0 |
| 경계·인자 검증 | PASS | 상한과 같은 크기는 저장, 1바이트 초과는 거부·파일 미잔존, 0·음수 상한은 파일 생성 전에 거부 |
| `git diff --check` | PASS | 공백 오류 없음 |
| Graphify 갱신 | PASS | 종료 코드 0, HTML 미생성 |
| `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, push·merge, Issue 조작, 운영 DDL·운영 파일 | NOT_RUN | 금지 동작 |

포맷 위반이 두 차례 발생했다. `spotlessApply` 대신 소스 수동 수정으로 해결했다.

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안과 §5 허용 파일 목록 | 작업지시자 "#148 수행계획서 v1을 Batch 모드로 승인합니다.", 2026-12-02 |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋 | 작업지시자 "#148 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다", 2026-12-02 |
| Stage 1 | 저장 계층 상한 계약 교정 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 2 | 웹 업로드 계층 설정값 연결 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 3 | 통합 검증·문서·Graphify·보고 | 사전 일괄 승인(수행계획서 v1 §3) |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

직접 승인은 수행계획서·구현계획서 2회이며, Stage 1~3은 사전 일괄 승인으로 처리했다.

## 6. 남은 위험·미검증

- **#143의 동작 변경**: 상한 미지정 경로가 무제한에서 100MB로 바뀐다. 저장소 내 호출자는 `FileUploadInfo` 하나뿐이나, 외부 publish 소비자가 상한 미지정 `FileContentInfo.from(...)`을 쓰면 100MB에서 거부될 수 있다.
- **공개 API 증가**: `DEFAULT_MAX_FILE_SIZE` 공개 상수와 `from(...)`·생성자 오버로드가 늘었다. 기존 공개 형태는 모두 유지되며 기본 상한으로 동작한다.
- **Bean 해석 미확인**: `DefaultFileUploadController`의 5인자 생성자에 `@Autowired`가 지정됐다. 서버 기동 시 정상 해석되는지 런타임으로 확인하지 않았다.
- **설정 오류 처리**: `file.upload.max-size`가 0 이하이면 요청 처리 중 `IllegalArgumentException`이 발생한다. 기동 시 검증은 범위 밖이다.
- **multipart와의 관계**: `spring.servlet.multipart.max-file-size`와 새 설정값이 어긋나면 어느 쪽이 먼저 거부하는지가 달라진다. 기본값은 둘 다 100MB다.
- **미검증**: 실제 100MB 파일 저장, 운영 파일 경로·실제 비밀, 운영 배포 환경의 설정 반영, 외부 publish 소비자의 동작.
- **선행 결함 미해소**: `DefaultFileUploadService` null 스텁, 업로드 경로 루트 격리·확장자/MIME 허용목록 부재.

## 7. 최종 판정

Stage 1~3의 수락 기준을 충족했고 신규 테스트 실패·회귀 초과 실패·범위 이탈·미결 설계 결정이 없었다. **PASS**로 기록한다. 외부 소비자 영향과 운영 환경 검증은 미검증 항목으로 명시한다.

## 8. 다음 승인 요청

1. 최종 결과보고서 승인
2. `local/devel` 통합 및 `devel` push (별도 승인)
3. GitHub #148 종료 (별도 승인)
