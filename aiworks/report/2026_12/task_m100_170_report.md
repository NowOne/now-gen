# 최종 결과보고서 — JPA 어댑터 flush/clear 영속성 컨텍스트 계약 정정

- **GitHub Issue / 마일스톤:** NowOne/now-msa #170 (상위 #165, JPA-09), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task170` / `4e6da6418`
- **작성일 / 분류:** 2026-12-04, MEDIUM / Full, `BUG_FIX`, `TEST`
- **최종 상태:** Stage 1~3 완료·커밋, **최종 승인 대기**. 통합·push·Issue 종료는 별도 승인 대상이며 수행하지 않았다.

## 1. 요약

`AbstractJPAGenericAdapter.updateNativeQuery`와 `AbstractJPAAdapter.addAll`이 트랜잭션 바인딩 공유 `EntityManager`에서 `clear()`를 호출해, 주변 트랜잭션이 관리 중인 엔티티까지 분리하던 잠재 결함을 제거했다. 승인된 §2.1 권장안에 따라 두 곳의 `clear()`를 flush 전용으로 교체하고, flush/clear 계약을 매뉴얼과 격리 H2 회귀 테스트로 고정했다.

- 기준선 86건 → Stage 1 93건 → Stage 3 97건, 최종 **97 / 0 실패 / 0 오류 / 0 건너뜀**.
- 생산 코드 변경은 두 메서드의 `clear()` 제거로 한정했고 공개/보호 시그니처는 바꾸지 않았다.
- Graphify는 Git 무시 로컬 산출물만 갱신했고 HTML·산출물 커밋은 없다.

## 2. 결함과 승인된 결정

- `updateNativeQuery:139–158`는 flush → 네이티브 실행 → `clear()`(:155) 순서였고, `addAll:664–684`는 100건 경계와 마지막에 `clear()`(:677, :683)를 호출했다.
- 주입된 `EntityManager`는 Spring Boot의 트랜잭션 바인딩 공유 프록시이므로 `clear()`가 호출자의 관리 엔티티를 분리한다. 이후 setter 변경은 조용히 유실되고 지연 프록시는 `LazyInitializationException`을 낼 수 있다.
- 승인된 §2.1 권장안: 두 `clear()`를 제거하고 `flush()`만 유지한다. 네이티브 벌크 UPDATE 직후의 오래된 재조회는 문서화하고 호출자가 `refresh`/재조회로 해소한다. §2.2 대안(clear 유지)은 선택되지 않았다.
- 계약 테스트의 기존 `clear()` 횟수 단언은 승인된 계약 변경으로 flush 횟수·`clear()` 미호출 단언으로 교체했다(단언 약화 아님).

## 3. 변경과 커밋

| Stage | 커밋 | 내용 |
| --- | --- | --- |
| 1 | `01c08600b` | `updateNativeQuery`·`addAll`의 `clear()` 제거(두 flush 유지), 기존 단언을 flush/미호출로 교체, 격리 H2 회귀 7건, 계획·Stage 1 보고서 |
| 2 | `221d7f90c` | 생산 코드 불변. 네이티브 쓰기 계약 4건 추가(선행 flush·추적 유지·문서화된 stale 재조회·읽기 경로 무clear) |
| 3 | `db87ba823` | 매뉴얼 §20 flush/clear 계약, 구현계획서 §5 예산 예외 보정, Stage 3 보고서 |
| 최종 | (이 보고서 커밋) | 최종 결과보고서와 todo 갱신 |

- 변경 파일(추적): 수행계획서·구현계획서, todo, Stage 1~3 보고서, 최종 보고서, main 2, test 2, 매뉴얼 1 — **예산 30 이내**.
- `#167` add 위임, `BATCH_SIZE`, `null`/빈 목록 조기 반환, `Integer.MAX_VALUE` 읽기 분기, `@Transactional` 경계는 불변이다.

## 4. 검증

| 항목 | 결과 |
| --- | --- |
| 편집 전 기준선 | 86 / 0 / 0 / 0 |
| Stage 1 (Spotless 선행) | 대상 7/0/0/0, 모듈 93/0/0/0 |
| Stage 2 (Spotless 선행) | 대상 11/0/0/0(2회 결정성 확인), 모듈 97/0/0/0 |
| Stage 3 (증거 재사용, 소스 불변) | Spotless exit 0, 대상 11/0/0/0, 모듈 97/0/0/0 |
| Graphify | exit 0, 40,045 nodes / 94,959 edges, HTML 0건, 무시 산출물 2,924개(151MB) |

- 승인된 명령만 사용했고 `build`, 전체 스위트, 관리자 서버, `GenTest`, 포매터 CLI, `spotlessApply`는 실행하지 않았다.
- Stage 1~2에서 발생한 중간 실패(테스트 컴파일 1회, H2 예약어 DDL 1회, Palantir 포맷 2회)는 모두 테스트/문서 범위에서 수정해 최종 게이트 exit 0을 확인했고, Stage 보고서에 기록했다.

## 5. 예산

| 구분 | 수치 | 상한/승인 |
| --- | --- | --- |
| 추적 파일(작업 전체) | 12 | `max_files: 30` |
| Git 무시 `graphify-out/` 산출물 | 2,924 | 2026-12-04 `승인` 예외(HTML·커밋 금지 유지) |
| HTML | 0 | 금지 유지 |
| 커밋 | 4 (Stage 1~3 + 최종) | `max_commits: 6` |

## 6. 승인 이력

| 항목 | 상태 | 근거 |
| --- | --- | --- |
| 수행계획서 v1·§2.1 권장안·Batch Stage 1~3 | APPROVED | 작업지시자 `승인`(2026-12-04) |
| 구현계획서 v1·소스 수정 범위 | APPROVED | 작업지시자 `승인`(2026-12-04) |
| Stage 1~3 | APPROVED | Batch 자동 승인 |
| Graphify 무시 산출물 파일 예산 예외 | APPROVED | 작업지시자 `승인`(2026-12-04), `graphify-out/` 2,924개 한정 |
| 최종 결과보고서 | **PENDING** | 최종 승인 대기 |
| 통합(merge)·push·Issue 종료·Worktree 정리 | PENDING | 각각 별도 승인 |

## 7. 남은 절차

1. 이 최종 결과보고서에 대한 작업지시자 최종 승인.
2. 승인 후 로컬 통합, `devel` 통합·push, Issue 종료, Worktree 정리를 각각의 승인 범위에서 수행.
3. 원격 조작은 현재까지 수행하지 않았다.
