# #149 Stage 2 완료보고서 — 중복 등록·null 입력 현행 동작 특성화

- Issue: [GitHub #149](https://github.com/NowOne/now-msa/issues/149), 상위 #137, 마일스톤 `V1.0.0`(`m100`)
- 브랜치/Worktree: `local/task149` / `../wt/task149/now-msa`, 기준 커밋 `cb6a0c630`, Stage 1 커밋 `185af46e5`
- 단계: Stage 2 / 3. 상태: `STAGE_REVIEW_PENDING`(hold `NONE`)
- 승인 근거: `#149 수행계획서 v1, Stage 1~3 Batch 실행, 역방향 검증 대체안을 승인합니다.`, `#149 구현계획서 v1과 Stage 1~3의 테스트 소스 수정·로컬 검증·단계 커밋을 승인합니다.`(2026-12-03 KST). Stage 1 자동 승인 후 Stage 2 진입.

## 1. 목표와 결과

목표는 중복 등록·null 입력의 **현행 동작**(무음 교체, `NullPointerException`)을 그대로 고정하는 것이다. 정책 변경(F-04)은 하지 않는다.

| 수락 기준 | 결과 |
|---|---|
| Stage 2 테스트 4건 추가 | 달성(registry 3 + executor 1) |
| 누적 13건 통과 | 달성. XML `7 + 6 = 13`, failures/errors/skipped 0 |
| `spotlessCheck` 통과 | 달성. combined 명령에서 `test`와 함께 실행 |
| 변경 범위 = 승인된 테스트 2개 파일 | 달성. `+56` insertions, 다른 파일 변경 없음 |
| `src/main`·공개 API 무변경 | 달성. `git diff` `src/main` 빈 출력 |
| Stage 커밋 | **미생성**(상위 지시: Java/index/commit 금지) |

## 2. 변경 범위 (승인된 테스트 2개 파일, +56줄)

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java` | +31줄, 테스트 3건 추가 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` | +25줄, 테스트 1건 추가 |

- `git diff --stat`: 위 2개 파일, `2 files changed, 56 insertions(+)`. 삭제·다른 파일 변경 없음.
- 운영 `src/main`, Gradle 설정, 소비 모듈, 공개 시그니처·예외 코드·중복 정책·null 계약은 변경하지 않았다.

## 3. 추가 테스트 명세 (4건, 누적 13건)

| # | 테스트 | 절차 | 단언 |
|---|---|---|---|
| 10 | `register_duplicateKey_silentlyReplacesWithLastAction` | 같은 키로 액션 두 개를 차례로 등록 후 실행 | 마지막 등록 결과가 반환되고 첫 액션은 호출되지 않음(무음 교체) |
| 11 | `register_nullName_throws_nullPointerException` | 기존 등록 후 `register(null, other)` | `NullPointerException`, 기존 매핑 유지 |
| 12 | `register_nullAction_throws_nullPointerException` | 기존 등록 후 `register("keep", null)` | `NullPointerException`, 기존 매핑 유지 |
| 13 | `getAction_nullName_throws_nullPointerException` | `getAction(null)` | `NullPointerException`(`CmException` 아님) |

- 4건 모두 “현행 특성 고정이며 정책 승인이 아니다. 후속 F-04에서 변경 예정” 주석을 포함한다.
- 기존 9건의 이름·기대값은 수정하지 않았다.

## 4. 검증 결과

- 명령(승인된 combined, 변경 없음):
  `./gradlew :now-cm:now-cm-action:test :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon`
- 결과: **exit 0, 30.85s**, `test`·`spotlessCheck` **둘 다 실행**되어 통과. `spotlessApply` 미실행.
- JUnit XML(읽기 전용 확인):

| 스위트 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `AbstractActionExecutorTest` | 7 | 0 | 0 | 0 |
| `AbstractActionRegistryTest` | 6 | 0 | 0 | 0 |
| **합계** | **13** | **0** | **0** | **0** |

- 공백·범위:
  - `git diff --check` → **exit 0**, 출력 없음.
  - `git diff --stat -- now-cm/now-cm-action/src/main` → 빈 출력.
  - 변경 파일은 승인된 테스트 2개뿐(+56줄).

## 5. 위험·미실행·한계

- **Stage 2 커밋 미생성**: 상위 지시에 따라 커밋하지 않았다. Batch 자동 진행 조건 2(Stage 커밋 존재)가 충족되지 않아 Stage 3로 자동 진입하지 않는다.
- Stage 3(미착수): `CmDataMap` 8건 + 역방향 대조 1건, `build`, Graphify bootstrap.
- 최종 보고·통합·Issue 종료는 PENDING.
- 4건은 현행 동작 고정이므로 F-04 정책 변경을 승인하지 않는다.

## 6. 다음 단계 진입 조건

1. 이 Stage 2 보고 승인(또는 승인된 Stage 커밋 생성).
2. Stage 3 착수 — 구현계획 §6.

## 7. 승인 요청

Stage 2 결과(테스트 4건 추가, 누적 13건 전부 통과, `spotlessCheck` 통과, 변경 2파일 +56줄, `src/main` 무변경, 커밋 미생성)를 검토하고 Stage 2 승인 및 Stage 3 진행을 승인해 주십시오.
