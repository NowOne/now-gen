# Stage 3 완료보고서 — flush/clear 계약 문서화·최종 회귀·Graphify 로컬 갱신

- **GitHub Issue / 마일스톤:** NowOne/now-msa #170 (상위 #165, JPA-09), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task170` / Stage 2 커밋 `221d7f90c`
- **작성일:** 2026-12-04
- **승인 근거:** 구현계획서 v1·Batch Stage 1~3 사전 일괄 승인. Stage 3 Graphify 무시 산출물 파일 예산 예외는 작업지시자 `승인`(2026-12-04)으로 승인되어 [구현계획서 v1 §5](../../plans/2026_12/task_m100_170_impl.md)에 보정 기록을 추가했다.
- **단계 상태:** Stage 3 완료·검증 통과·커밋 대상. 최종 결과보고서와 최종 승인은 별도 단계다.

## 1. 변경 내용

1. `docs/manual/persistence-jpa-guide.md` §20 추가 — 승인된 flush/clear 계약 4개 항목만 문서화했다.
   - 쓰기는 대기 변경을 flush한다.
   - 배치/네이티브 쓰기 이후에도 엔티티는 관리·추적된다.
   - 네이티브 벌크 UPDATE 직후 같은 트랜잭션 재조회는 갱신 전 값일 수 있으며, `refresh`/재조회로 해소하고 네이티브 벌크 UPDATE 소비자에게 명시적 `refresh`를 권장한다.
   - 배치 INSERT는 1차 캐시를 증가시키며 100건 단위 `flush()`는 JDBC 배치만 제어한다.
2. `.scratch`가 아닌 허용 문서인 [구현계획서 v1](../../plans/2026_12/task_m100_170_impl.md) §5에 2026-12-04 파일 예산 예외 승인 보정을 기록했다. **수행계획서는 변경하지 않았다.**
3. `saveAndFlush` 문구 불일치는 범위 밖으로 남겨 수정하지 않았다(diff 내 0건).

생산 코드·테스트·의존성·`build.gradle` 변경은 없다.

## 2. 회귀 증거 재사용

Stage 3 검증 이후 소스가 변경되지 않았으므로(문서만 추가) 유효한 Stage 3 증거를 재사용했고, 재실행하지 않았다.

| 명령 | exit | JUnit |
| --- | --- | --- |
| `spotlessJavaCheck` (테스트 선행) | 0 | — |
| 대상 `JpaPersistenceContextContractTest --rerun-tasks` | 0 | 11 / 0 F / 0 E / 0 S |
| 모듈 전체 `test --rerun-tasks` | 0 | **97 / 0 F / 0 E / 0 S** |

- Stage 2 기준선 97건과 동일하며, 기존 Stage 1~2 계약이 모두 유지된다.

## 3. Graphify

```bash
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

- exit **0**, 40,045 nodes / 94,959 edges / 2,148 communities.
- `graphify-out/` **2,924개 파일(151MB)**, HTML **0건**.
- Git 무시 로컬 산출물만 갱신했으며 어떤 Graphify 산출물도 커밋하지 않았다.

## 4. 예산 계정

| 구분 | 수치 | 상한 |
| --- | --- | --- |
| 추적 파일(작업 전체) | **12** | 30 이내 |
| Git 무시 `graphify-out/` 산출물 | 2,924 | 2026-12-04 승인 예외 |
| HTML | 0 | 금지 유지 |

- 추적 파일 12개: 계획 2, todo 1, Stage 1~3 보고서 3, main 2, test 2, 매뉴얼 1, 최종 보고서 1, 구현계획서 보정 포함.
- 예외는 `graphify-out/` 무시 산출물에만 적용했고, 산출물 커밋 금지를 유지했다.

## 5. 다음 단계

- 이 보고서와 Stage 3 변경을 커밋한다.
- 최종 결과보고서와 todo 갱신을 별도 커밋한 뒤 최종 승인을 요청한다. 통합·push·Issue 종료는 별도 승인 대상이다.
