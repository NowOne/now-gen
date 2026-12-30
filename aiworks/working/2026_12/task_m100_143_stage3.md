# #143 Stage 3 완료보고서 — 통합 검증·Graphify·최종 결과

- Issue: [GitHub #143](https://github.com/NowOne/now-msa/issues/143) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task143` · Worktree `../wt/task143/now-msa` · 기준 `2eee9e1ac`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 사전 일괄 승인(수행계획서 v1 §3, 구현계획서 v1)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `graphify`

## 1. 변경 범위 전체

| 종류 | 파일 | 커밋 |
|---|---|---|
| 문서 | `docs/manual/architecture.md` | `3c61c4125`, `7984d0e03` |
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/SecureString.java` | `7984d0e03` |
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/FileContentInfo.java` | `7984d0e03` |
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/ByteUtil.java` (Javadoc) | `7984d0e03` |
| 소스 | `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java` | `7984d0e03` |
| 빌드 | `now-cm/now-cm-webmvc-upload/build.gradle` (테스트 범위 2줄) | `7984d0e03` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/secure/SecureStringTest.java` | `3c61c4125`, `7984d0e03` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/ByteUtilTest.java` | `3c61c4125` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/FileContentInfoTest.java` | `3c61c4125`, `7984d0e03` |
| 테스트 | `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java` (신규) | `7984d0e03` |
| 보고 | `aiworks/working/2026_12/task_m100_143_stage{1,2,3}.md` | 각 Stage 커밋 |

## 2. 통합 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build :now-cm:now-cm-webmvc-upload:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s` |
| JUnit XML 합계 | PASS | `now-cm-cmm` 89건·실패 0·오류 0·건너뜀 0, `now-cm-webmvc-upload` 1건·실패 0·오류 0·건너뜀 0 |
| 회귀 기준선 대조 | PASS | `now-cm-cmm` 착수 74건·실패 0 → Stage 1 86건 → Stage 2·3 89건, 전 구간 실패 0. `now-cm-webmvc-upload`는 Stage 1 기준선에 테스트가 없었고(NO-SOURCE) Stage 2에서 1건 신규 통과 |
| 허용 파일 대조 | PASS | `git status --porcelain`에서 Stage 3에서 커밋할 계획서 2개만 남음. `build/` 산출물 미표시 |
| `git diff --check` | PASS | 공백 오류 없음 |
| Graphify 갱신 | PASS | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 0, HTML 미생성 |
| 금지 동작 | NOT_RUN | `:now-cm:now-cm-gen:test`, `spotlessApply`, 저장소 전체 `build`, `git push`·`merge`, Issue 조작, 운영 DDL·운영 DB·운영 파일 접근 |

`graphify-out/`은 `.gitignore` 대상이므로 커밋 대상이 아니다. 구현계획서 §3의 승인 항목에 따라 해당 디렉터리의 로컬 메타데이터·캐시 파일을 허용했고 커밋하지 않았다.

## 3. 해결된 문제

- `SecureString`의 삭제 후 채움값을 `'0'`에서 NUL로 바꿔 삭제된 값이 미리 알 수 있는 문자열과 비교 일치하지 않게 하고, 길이 유지와 비교 결과를 문서와 테스트로 고정했다. 동일 길이 비교는 누적 XOR로 바꿔 비교 위치가 타이밍으로 드러나지 않게 했다.
- `FileContentInfo`에 선택적 바이트 크기 상한을 추가해 호출자가 저장 크기를 제한할 수 있게 했다. 기본값이 무제한이라 기존 호출 동작은 바뀌지 않는다.
- `FileContentInfo`의 역할 Javadoc이 검증하지 않는다고 기술해 실제 계약과 맞췄다.
- `ByteUtil`의 편의 오버로드가 호출자 배열을 지운다는 사실을 Javadoc에 명시했다.
- 업로드 첨부 흐름이 일반 업로드와 같은 산출물 정리 경로를 쓰도록 해 실패 시 고아 파일이 남지 않게 했다.

## 4. 남은 위험과 미검증 항목

- **외부 계약 변경**: `SecureString.clear()` 이후 값이 `'0'`에서 NUL로 바뀐다. 저장소 내 호출자는 없고 내부 호환 영향은 없으나, 외부 publish 소비자가 삭제 후 값·비교 결과에 의존한다면 결과가 달라진다.
- **공개 API 증가**: `FileContentInfo.from(...)`에 `maxFileSize` 오버로드가 추가됐다. 기존 시그니처와 기본 동작은 유지된다.
- **선행 결함 미해소**: `DefaultFileUploadService`가 전 메서드 null 스텁이라 업로드·첨부가 NPE로 끝나고 첨부 쪽은 실패 정리 덕분에 고아 파일이 남지 않는다. 업로드 경로의 루트 격리·확장자/MIME 허용목록은 여전히 없다.
- **`ByteUtil` 기본 삭제 유지**: 기본값 반전은 파괴적이므로 금지했다. 호출자는 `isRemove=false`로 명시해야 한다.
- **미검증**: 운영 파일·실제 비밀을 쓰지 않아 실제 비밀 저장 흐름은 검증하지 않았다. 운영 `file.upload.path`의 실제 값과 상대/절대 여부, 실제 배포의 `FileUploadService` 구현체, 외부 JAR 소비자의 계약 의존은 확인하지 못했다. 업로드 모듈의 실제 HTTP 엔드포인트 동작과 Spring multipart 상한 적용값도 미검증이다.
- **그래프 범위**: `cacheExecutor` 주입 여부는 이번 작업 범위 밖이다.

## 5. 승인 상태와 다음 단계

- Stage 1~3은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`)으로 처리했고, `now-cm-webmvc-upload/build.gradle` 추가만 작업지시자가 별도 승인했다.
- 최종 결과보고서 승인을 요청한다. 승인 후 `local/devel` 통합, `devel` push, GitHub #143 종료는 각각 별도 승인 대상이다.
