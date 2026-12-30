# #143 최종 결과보고서 — 민감정보·파일 유틸리티의 호출 계약 정리 (F-07)

- Issue: [GitHub #143](https://github.com/NowOne/now-msa/issues/143) (상위 추적 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task143` · Worktree `../wt/task143/now-msa` · 기준 `2eee9e1ac`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 위험도 `HIGH`
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `graphify`

## 1. 목표와 결과 요약

평가(`docs/evaluation/reports/projects/now-cm-cmm/2026-12-02.md`)에서 F-07로 확인된 `SecureString`·`ByteUtil`·`FileContentInfo`의 호출 계약을 조사해 문서화하고, 확인된 문제 4건만 교정했다.

| 목표 | 결과 |
|---|---|
| 세 유틸의 실제 사용처와 책임 확인 | 달성. `SecureString`은 프로덕션 호출자 0, `ByteUtil` 편의 오버로드 14곳, `FileContentInfo`는 업로드 1개 사슬 |
| 소유권·입력 검증 책임을 문서화 | 달성. `docs/manual/architecture.md`에 「민감정보·파일 저장 계약」절 추가 |
| 확인된 문제만 호환성 검토 후 교정 | 달성. 교정 4건과 문서 3건. 파괴적 변경은 금지 |
| 운영 파일·실제 비밀은 검증에 사용하지 않음 | 준수. 단위 테스트와 `@TempDir`만 사용 |

## 2. 조사 결과와 교정

### 2.1 확정 사실

| 대상 | 계약 |
|---|---|
| `SecureString` | 삭제 후 길이 유지·채움 `'0'`·조기 반환 비교. 프로덕션 호출자 0 |
| `ByteUtil` | 편의 오버로드가 호출자 배열을 기본 소거. Javadoc에 없음. 호출 14곳 |
| `FileContentInfo` | 루트 격리·확장자/MIME 허용목록·크기 상한 없음. Javadoc은 검증한다고 기술 |

### 2.2 교정 4건

1. **삭제 채움값**: `SecureString.clear()`가 `'\0'`으로 채운다. 삭제 후 길이는 유지되고 비교는 그 NUL 문자열과 비교한 결과가 된다.
2. **동일 길이 비교**: 길이가 다르면 즉시 거짓, 같으면 모든 문자의 XOR 차이를 누적해 비교한다. 반환값은 그대로고 early-return에 의한 타이밍 차만 사라진다.
3. **선택적 크기 상한**: `FileContentInfo.from(...)`에 `maxFileSize` 오버로드를 추가했다. 기본값은 무제한이라 기존 호출은 그대로 동작한다. 상한이 있으면 복사 도중 상한을 넘는 첫 바이트에서 중단하고 임시 파일을 정리한 뒤 상한과 관측 크기를 담은 `IOException`을 낸다.
4. **첨부 산출물 정리**: `uploadAttach`가 일반 업로드와 같은 정리 경로를 쓰도록 해 실패 시 고아 파일이 남지 않게 했다.

### 2.3 문서화만 한 항목

- `FileContentInfo`의 역할 Javadoc: 검증기가 아니며 루트 격리·확장자/MIME 허용목록을 보장하지 않음, Content-Type은 클라이언트 값 우선
- `ByteUtil` 편의 오버로드의 배열 소거와 `isRemove=false` 보존, `charToBytesSecure`·`bytesToCharSecure`는 소거 없음
- `SecureString`의 삭제 후 의미와 비교 방식, `toString()`이 값을 노출하지 않는 사실

### 2.4 하지 않은 것

`ByteUtil` 기본 `isRemove` 반전, `resolveContentType` 우선순위 변경, `DefaultFileUploadService` 구현, 공개 시그니처 변경, 업로드 경로·파일명 생성 방식 변경, 운영 파일·실제 비밀 사용.

## 3. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `docs/manual/architecture.md` | 계약 절 추가 및 최종 계약 반영 | `3c61c4125`, `7984d0e03` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/SecureString.java` | +18/-21 | `7984d0e03` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/FileContentInfo.java` | +67/-3 | `7984d0e03` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/ByteUtil.java` | +18/-8 (Javadoc) | `7984d0e03` |
| `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java` | +24/-15 | `7984d0e03` |
| `now-cm/now-cm-webmvc-upload/build.gradle` | +2/-0 (테스트 범위) | `7984d0e03` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/secure/SecureStringTest.java` | +54/-0 후 +12/-8 | `3c61c4125`, `7984d0e03` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/ByteUtilTest.java` | +63/-0 | `3c61c4125` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/FileContentInfoTest.java` | +51/-0 후 +59/-0 | `3c61c4125`, `7984d0e03` |
| `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java` | 신규 59줄 | `7984d0e03` |
| `aiworks/working/2026_12/task_m100_143_stage{1,2,3}.md` | 신규 | 각 Stage 커밋 |

## 4. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0. JUnit 89건·실패 0·오류 0·건너뜀 0 |
| `:now-cm:now-cm-webmvc-upload:build --offline` | PASS | 종료 코드 0. JUnit 1건·실패 0 |
| 두 모듈 동시 빌드(오케스트레이터 재검증) | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s` |
| 회귀 기준선 | PASS | `now-cm-cmm` 74→86→89건 전 구간 실패 0. `now-cm-webmvc-upload`는 Stage 1 기준선에 테스트가 없고 Stage 2에서 1건 신규 통과 |
| `git diff --check` | PASS | 공백 오류 없음 |
| Graphify 갱신 | PASS | 종료 코드 0, HTML 미생성 |
| `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, push·merge, Issue 조작, 운영 DDL·운영 파일 | NOT_RUN | 금지 동작 |

포맷 위반 2건은 `spotlessApply` 대신 소스 수동 수정으로 해결했다.

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안과 §5 허용 파일 목록 | 작업지시자 "#143 수행계획서 v1을 Batch 모드로 승인합니다.", 2026-12-02 |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋 | 작업지시자 "#143 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다", 2026-12-02 |
| 범위 확장 | `now-cm-webmvc-upload/build.gradle` 테스트 범위 선언 2줄 | 작업지시자 "build.gradle 추가 승인", 2026-12-02 |
| Stage 1 | 계약 문서화와 기준선 테스트 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 2 | 확정된 4건 교정 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 3 | 통합 검증·Graphify·보고 | 사전 일괄 승인(수행계획서 v1 §3) |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

직접 승인은 수행계획서·구현계획서·범위 확장 3회이며, Stage 1~3은 사전 일괄 승인으로 처리했다.

## 6. 남은 위험·미검증

- **외부 계약 변경**: `SecureString.clear()` 이후 값이 `'0'`에서 NUL로 바뀐다. 저장소 내 호출자는 없고 내부 호환 영향은 없으나, 외부 publish 소비자가 삭제 후 값·비교 결과에 의존한다면 결과가 달라진다.
- **공개 API 증가**: `FileContentInfo.from(...)`에 `maxFileSize` 오버로드가 추가됐다. 기존 시그니처와 기본 동작은 유지된다.
- **선행 결함 미해소**: `DefaultFileUploadService`의 null 스텁, 업로드 경로 루트 격리·확장자/MIME 허용목록 부재, `ByteUtil` 기본 삭제 유지.
- **미검증**: 운영 파일·실제 비밀을 쓰지 않아 실제 비밀 저장 흐름은 검증하지 않았다. 운영 `file.upload.path`의 실제 값과 상대/절대 여부, 실제 배포의 `FileUploadService` 구현체, 외부 JAR 소비자의 계약 의존, 실제 HTTP 엔드포인트와 multipart 상한 적용값도 미검증이다.

## 7. 최종 판정

Stage 1~3의 수락 기준을 충족했고 신규 테스트 실패·회귀 초과 실패·범위 이탈·미결 설계 결정이 없었다. **PASS**로 기록한다. 외부 계약 변경과 운영 환경 검증은 미검증 항목으로 명시한다.

## 8. 다음 승인 요청

1. 최종 결과보고서 승인
2. `local/devel` 통합 및 `devel` push (별도 승인)
3. GitHub #143 종료 (별도 승인)
