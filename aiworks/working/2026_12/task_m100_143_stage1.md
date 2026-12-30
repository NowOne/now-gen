# #143 Stage 1 완료보고서 — 계약 문서화와 기준선 테스트

- Issue: [GitHub #143](https://github.com/NowOne/now-msa/issues/143) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task143` · Worktree `../wt/task143/now-msa` · 기준 `2eee9e1ac`
- 상태: `STAGE_IMPLEMENTING` (Stage 1/3) · Batch 사전 일괄 승인(수행계획서 v1 §3, 구현계획서 v1)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

제품 동작은 바꾸지 않았다. 승인된 Stage 1 범위에서 현행 계약을 문서화하고 현재 동작을 회귀 테스트로 고정했다.

| 파일 | 변경 | 내용 |
|---|---|---|
| `docs/manual/architecture.md` | +10/-0 | 「민감정보·파일 저장 계약」절 추가. 현행 계약과 Stage 2 계약 변경 안내 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/secure/SecureStringTest.java` | +54/-0 | 삭제 후 값·길이·비교·고정 마스크·부분 시퀀스 독립성 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/ByteUtilTest.java` | +63/-0 | 기본 배열 소거·명시적 보존·Secure 변환 입력 보존 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/FileContentInfoTest.java` | +51/-0 | Content-Type 우선순위·확장자·원래 경로 반환·저장 결과 보강 |

## 2. 문서화한 현행 계약

- `SecureString`: 삭제 후 길이 유지, 채움 문자 `'0'`, `isEquals`는 길이 불일치 시 즉시 거짓·길이 동일 시 첫 불일치에서 거짓, `toString()`은 `Secure:XXXXX` 고정값
- `ByteUtil`: 편의 오버로드의 기본 배열 소거, `isRemove=false`로 보존, `charToBytesSecure`·`bytesToCharSecure`는 소거 없음
- `FileContentInfo`: 검증기가 아님(파일명·루트 격리·확장자/MIME 허용목록 미보장), Content-Type은 클라이언트 값 우선, 크기 상한 인자 없고 예상 크기 일치 검사만
- 검증 범위: 비밀·키 검증에 운영 저장소와 실제 키 값을 쓰지 않음

Stage 2에서 확정 계약(NUL 채움값·누적 XOR 비교·선택적 크기 상한)으로 이 절을 갱신한다. Stage 1과 Stage 2 사이에도 문서와 코드가 어긋나지 않도록 Stage 1은 현행 계약만 적었다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --dry-run --offline` | PASS | 종료 코드 0. GenTest·생성 태스크 없음 |
| `:now-cm:now-cm-cmm:build --offline` 수정 전 | PASS | 종료 코드 0 |
| `:now-cm:now-cm-cmm:build --offline` 수정 후 첫 실행 | FAIL | 종료 코드 1. 포맷 줄바꿈 1건 `spotlessJavaCheck` 지적, 테스트 미실행 |
| 줄바꿈 수동 수정 후 동일 빌드 | PASS | 종료 코드 0. `spotlessJavaCheck`·`test` 통과 |
| JUnit XML 합계 | PASS | 17개 XML 기준 74건 → 86건, 실패·오류·건너뜀 전후 0. `SecureStringTest` 2→6, `ByteUtilTest` 1→6, `FileContentInfoTest` 3→6 |
| `./gradlew :now-cm:now-cm-webmvc-upload:build --offline` | PASS | 종료 코드 0. 빌드·포맷 검사 통과, 테스트 `NO-SOURCE` (Stage 2 기준선) |
| 허용 범위 대조 | PASS | 소스 변경 0건, 문서 1건·테스트 3건만 변경 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, Graphify, 커밋(Stage 1 단독 커밋은 아래) |

## 4. 계획과 현행의 차이

| 항목 | 계획 기대 | 현행 | 처리 |
|---|---|---|---|
| 삭제 채움값 | NUL | 문자 `'0'` | Stage 1은 현행 고정, Stage 2에서 교정 |
| 동일 길이 비교 | 누적 XOR | 첫 불일치에서 반환 | Stage 1은 현행 고정, Stage 2에서 교정 |
| 크기 상한 | 선택 인자 | 예상 크기 일치 검사만 | Stage 1은 현행 고정, Stage 2에서 선택 인자 추가 |
| 저장 파일명 | `FileContentInfo`가 서버 UUID 생성 | 업로드 계층이 서버 UUID 생성 | 문서表述을 실제 소유 계층에 맞게 수정 |
| `ByteUtilTest` 위치 | `util/ByteUtilTest.java` | `tree/ByteUtilTest.java` | 이동하지 않고 그 위치에 추가 |

## 5. 위험·미해결·다음 단계

- 위험: Stage 1 테스트는 현재 계약을 고정하므로 Stage 2에서 `SecureString` 채움값과 비교 방식이 바뀌면 일부 단언을 함께 갱신해야 한다. Stage 2에서 계약 변경에 맞춰 갱신하고 그 사실을 보고한다.
- 미해결: `FileContentInfo`의 원자적 이동 폴백 경로는 테스트에서 강제하지 않았다. 운영 파일시스템에 의존하는 경로라 단위 테스트로 고정하지 않는 편이 맞다고 판단했다.
- 다음 단계: Stage 2 — `SecureString` 채움값·비교 방식, `FileContentInfo` 선택적 크기 상한, `uploadAttach` 산출물 정리 교정과 회귀 테스트.

## 6. 승인 상태

Stage 1은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
