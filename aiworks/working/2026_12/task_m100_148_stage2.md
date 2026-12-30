# #148 Stage 2 완료보고서 — 웹 업로드 계층 설정값 연결

- Issue: [GitHub #148](https://github.com/NowOne/now-msa/issues/148) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task148` · Worktree `../wt/task148/now-msa` · Stage 1 커밋 `0b308de6b`
- 상태: `STAGE_IMPLEMENTING` (Stage 2/3) · Batch 사전 일괄 승인 범위
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/FileUploadInfo.java` | +107/-32 | 상한을 받는 `from(...)` 오버로드 추가, 저장 계층으로 상한 전달 |
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java` | +15/-4 | 상한 보관, 업로드·첨부 두 경로에 전달 |
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileUploadController.java` | +11/-2 | `@Value("${file.upload.max-size:104857600}")` 주입, 기존 생성자 유지 |
| `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java` | +76/-1 | 두 경로의 상한 초과·파일 정리·기본값 검증 |
| `docs/manual/architecture.md` | +1/-1 | 「민감정보·파일 저장 계약」절에 설정 키 명시 |

## 2. 구현 내용

- `DefaultFileUploadController`가 `@Value("${file.upload.max-size:104857600}")`로 상한을 읽는다. 기존 `file.upload.path`과 같은 방식이다. 기존 4인자 생성자는 `@Autowired`가 아닌 보조 생성자로 남겨 외부 직접 사용을 유지했다.
- `AbstractFileUploadController`는 상한을 보관하고 **일반 업로드와 첨부 두 경로 모두**에 전달한다. 기존 4인자 생성자는 `FileContentInfo.DEFAULT_MAX_FILE_SIZE`를 쓰는 위임으로 유지해 외부 하위 클래스가 컴파일된다.
- `FileUploadInfo`는 상한을 받는 `from(...)` 형태를 추가했다. 기존 공개 형태는 모두 유지하며 기본 상한을 사용한다.

### 상한 전달 경로

```
DefaultFileUploadController:36-38 (@Value)
  → AbstractFileUploadController:47-58 (상한 보관)
    → 일반 업로드:141-142 / 첨부:163-164 (FileUploadInfo.from(..., maxFileSize))
      → FileUploadInfo:93-105 → :138-151 → :187-209 → :302-317
        → FileContentInfo:172 store(input, targetPath, sourceFileSize, maxFileSize)
          → :225 copyWithLimit(..., maxFileSize)
```

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-webmvc-upload:build --offline` | PASS | 최초 종료 코드 1(`spotlessJavaCheck` 줄바꿈), 수동 수정 후 종료 코드 0. `spotlessCheck`·`test`·`build` 통과 |
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0. JUnit 92건·실패 0 |
| `:now-cm:now-cm-webmvc-upload:test --offline --rerun-tasks` | PASS | 종료 코드 0. JUnit 4건·실패 0 |
| 오케스트레이터 재검증(두 모듈 동시 빌드) | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. `now-cm-cmm` 92건·실패 0, `now-cm-webmvc-upload` 4건·실패 0 |
| `git diff --check` | PASS | 공백 오류 없음 |
| 허용 범위 대조 | PASS | 5개 파일과 착수 전 문서만 확인 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, Graphify, 운영 파일·실제 비밀 |

## 4. 테스트가 고정하는 계약

- 일반 업로드와 첨부 모두 상한 4바이트에 5바이트 입력을 거부하고, 예외 메시지에 상한과 관측 크기가 담기며 파일이 남지 않는다.
- 상한을 명시하지 않은 컨트롤러는 기본 상한을 사용한다(100MB를 만들지 않고 경로가 동일함을 확인).
- #143에서 추가한 첨부 실패 정리 테스트가 그대로 통과한다.

## 5. 위험·미해결·다음 단계

- 위험: `DefaultFileUploadController`가 5인자 생성자를 가지며 `@Autowired`가 지정됐다. Spring은 해당 생성자를 사용하고, 4인자 생성자는 외부 직접 호출용으로 남는다. 서버 기동 시 Bean 해석이 정상인지 런타임으로 확인하지 않았다.
- 위험: 설정값이 0 이하이면 저장 계층이 `IllegalArgumentException`으로 거부한다. 설정 오류가 요청 처리 중 예외로 드러난다. 운영 설정값 검증은 범위 밖이다.
- 미해결: multipart `max-file-size`와 새 설정값이 어긋나면 어느 쪽이 먼저 거부하는지가 설정에 따라 달라진다. 두 값은 같은 기본값(100MB)으로 시작한다.
- 미해결: `DefaultFileUploadService` null 스텁, 업로드 경로 루트 격리·MIME 허용목록은 범위 밖이다.
- 다음 단계: Stage 3 — 통합 검증, 허용 범위 대조, Graphify 갱신, 최종 결과보고서.

## 6. 승인 상태

Stage 2는 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
