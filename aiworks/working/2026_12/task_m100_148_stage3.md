# #148 Stage 3 완료보고서 — 통합 검증·Graphify·최종 결과

- Issue: [GitHub #148](https://github.com/NowOne/now-msa/issues/148) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task148` · Worktree `../wt/task148/now-msa` · 기준 `d673b9634`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 사전 일괄 승인(수행계획서 v1 §3, 구현계획서 v1)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `graphify`

## 1. 변경 범위 전체

| 종류 | 파일 | 커밋 |
|---|---|---|
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/FileContentInfo.java` | `0b308de6b` |
| 소스 | `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/FileUploadInfo.java` | `40f51ced7` |
| 소스 | `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java` | `40f51ced7` |
| 소스 | `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileUploadController.java` | `40f51ced7` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/FileContentInfoTest.java` | `0b308de6b` |
| 테스트 | `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java` | `40f51ced7` |
| 문서 | `docs/manual/architecture.md` | `0b308de6b`, `40f51ced7` |
| 보고 | `aiworks/working/2026_12/task_m100_148_stage{1,2,3}.md` | 각 Stage 커밋 |

## 2. 통합 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build :now-cm:now-cm-webmvc-upload:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s` |
| JUnit XML 합계 | PASS | `now-cm-cmm` 92건·실패 0·오류 0·건너뜀 0, `now-cm-webmvc-upload` 4건·실패 0·오류 0·건너뜀 0 |
| 회귀 기준선 대조 | PASS | `now-cm-cmm` 착수 89건 → Stage 1 92건 → Stage 2·3 92건, 전 구간 실패 0. `now-cm-webmvc-upload` Stage 1 기준선 1건 → Stage 2·3 4건, 실패 0 |
| 허용 파일 대조 | PASS | `git status --porcelain`에서 Stage 3에서 커밋할 계획서 2개만 남음. `build/` 산출물 미표시 |
| `git diff --check` | PASS | 공백 오류 없음 |
| Graphify 갱신 | PASS | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 0, HTML 미생성 |
| 금지 동작 | NOT_RUN | `:now-cm:now-cm-gen:test`, `spotlessApply`, 저장소 전체 `build`, `git push`·`merge`, Issue 조작, 운영 DDL·운영 DB·운영 파일 접근 |

`graphify-out/`은 `.gitignore` 대상이므로 커밋 대상이 아니다. 구현계획서 §3의 승인 항목에 따라 해당 디렉터리의 로컬 메타데이터·캐시 파일을 허용했고 커밋하지 않았다.

## 3. 해결된 문제

- **무제한 경로를 없앴다.** `FileContentInfo`의 무제한 센티넬(-1)을 제거하고 모든 저장이 유한한 상한을 갖는다. 기본 상한은 100MB(104857600바이트)이고, 상한을 해제하는 값은 없다.
- **잘못된 상한 인자를早期 거부한다.** 0 이하·음수 상한은 파일·디렉터리를 만들기 전에 `IllegalArgumentException`으로 거부된다.
- **웹 계층에서 상한을 명시적으로 전달한다.** `file.upload.max-size`(기본 104857600)를 컨트롤러가 읽어 `FileUploadInfo` → `FileContentInfo`까지 내려보낸다. 일반 업로드와 첨부 두 경로 모두 동일하다.
- **저장 중 조기 차단한다.** 상한 초과 시 첫 초과 바이트에서 읽기를 멈추고 임시 파일을 정리한 뒤, 상한과 관측 크기를 담은 예외로 알린다.

## 4. 남은 위험과 미검증 항목

- **#143의 동작 변경**: 상한 미지정 경로가 무제한에서 100MB로 바뀐다. 저장소 내 호출자는 `FileUploadInfo` 하나뿐이며 영향 범위는 업로드 계층으로 한정된다. 외부 publish 소비자가 상한 미지정 `FileContentInfo.from(...)`을 쓰면 100MB에서 거부될 수 있다.
- **공개 API 증가**: `DEFAULT_MAX_FILE_SIZE` 공개 상수와 `from(...)`·생성자 오버로드가 늘었다. 기존 공개 형태는 모두 유지되며 기본 상한으로 동작한다.
- **Bean 해석 미확인**: `DefaultFileUploadController`가 5인자 생성자를 가지며 `@Autowired`가 지정됐다. 서버 기동 시 정상 해석되는지 런타임으로 확인하지 않았다.
- **설정 오류 처리**: `file.upload.max-size`가 0 이하이면 요청 처리 중 `IllegalArgumentException`이 발생한다. 기동 시 설정 검증은 범위 밖이다.
- **multipart와의 관계**: `spring.servlet.multipart.max-file-size`와 새 설정값이 어긋나면 어느 쪽이 먼저 거부하는지가 달라진다. 두 값의 기본값은 모두 100MB다.
- **미검증**: 실제 100MB 파일 저장, 운영 파일 경로·실제 비밀, 운영 배포 환경의 설정 반영, 외부 publish 소비자의 동작.
- **선행 결함 미해소**: `DefaultFileUploadService` null 스텁, 업로드 경로 루트 격리·확장자/MIME 허용목록 부재.

## 5. 승인 상태와 다음 단계

- Stage 1~3은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`)으로 처리했다.
- 최종 결과보고서 승인을 요청한다. 승인 후 `local/devel` 통합, `devel` push, GitHub #148 종료는 각각 별도 승인 대상이다.
