# Stage 3 완료보고서 — 문서 정합화, 회귀, Graphify 갱신 (#175)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #175 (상위 #165 JPA-09 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task175` / `8cc66d82e` (Stage 2 커밋 `ed3058205` 이후)
- **단계:** Stage 3 / 4 (문서 정합화 + 회귀 + Graphify)
- **실행일:** 2026-12-04
- **상태:** 완료.

## 1. 문서 변경

### 1.1 `docs/manual/persistence-jpa-guide.md`

`## 25. 공유 캐시 만료·키 계약` 절을 추가하고 `## 문서 이력`에 1.12 행을 기재했다(1.11 행은 #174의 §24 행으로 유지).

추가한 계약 항목:

1. 만료 시각의 단위는 **epoch 밀리초**(저장 `System.currentTimeMillis() + ttlMillis`, 조회 기준 `DateUtil.currentTime()`). 초 단위와 비교하면 만료 항목이 반환되는 결함이 재발한다.
2. `expires_at`이 `null`이면 영구 저장이고 조회된다. 지난 값은 조회되지 않는다.
3. 논리 키는 `cache_key` **단독 전역 유일**, 조회·삭제는 `(key_hash, cache_key)` 쌍. `key_hash`는 비유일 조회 인덱스.
4. `cache_group`은 마지막 기록자의 무효화 태그이며 upsert로 갱신된다.
5. 검증 위치(`ShareCacheTtlContractTest`·`ShareCacheKeyContractTest`, 실제 share 매핑·실제 어댑터, 격리 H2).
6. **검증 한계** — upsert 검증은 H2 호환 MERGE 템플릿을 쓴다. 운영 SQL은 Oracle 계열 `MERGE INTO ... USING (VALUES ...)` 문법이라 H2에서 그대로 실행되지 않으며 **운영 방언의 MERGE 실행 의미는 증명 대상이 아니다.** 동시성·운영 데이터 상태도 보증 대상이 아니다.

### 1.2 `docs/specs/now-share/GLOSSARY.md`

2.7 ShareDbCache 절에 **만료 계약** 항목을 추가했다(epoch 밀리초 저장·조회, `null`이면 영구 저장, 단위를 섞지 말 것).

## 2. 회귀 검증

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-persistence-jpa:test` | 0 | **18건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-inter-default:test` | 0 | **8건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:spotlessJavaCheck` | 1 (기존 실패) | 위반 목록 **4개 파일로 유지**(변경 전부터 있던 메인 소스). 이번 파일은 위반 목록에 없음 |

- 기준선 대비 **신규 실패 0**.

## 3. Graphify 갱신

- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` → 종료 0, **40,663 nodes / 96,403 edges / 2,173 communities**.
- 산출물은 Git 무시 로컬 `graphify-out/` 안에 있고, `git status`의 추적 변경은 문서 2건뿐이다.
- **HTML 산출물 0건.** Graphify 산출물은 커밋하지 않았다.
- **파일 예산:** 이 작업의 추적·커밋 대상 파일은 11개로 상한 25 이내다.

## 4. 변경 파일

- `docs/manual/persistence-jpa-guide.md` (§25 절 + 이력 1.12 행)
- `docs/specs/now-share/GLOSSARY.md` (2.7 만료 계약)

## 5. 위험·미해결 사항

- 문서 계약은 H2 격리 검증 기준이다. 운영 방언의 MERGE 실행 의미는 문서에 한계를 명시했다.
- 메인 소스 4개 파일의 Spotless 위반은 남아 있다(후속 항목).

## 6. 다음 단계

**Stage 4 착수.** 최종 결과보고서를 작성하고 `aiworks/todos`를 갱신한 뒤 최종 승인을 요청한다.
