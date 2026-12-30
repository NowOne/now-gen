# Stage 2 완료보고서 — 계약 확정(프로덕션 수정 없음) (#175)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #175 (상위 #165 JPA-09 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task175` / `8cc66d82e` (Stage 1 커밋 `776e7bbcc` 이후)
- **단계:** Stage 2 / 4 (계약 확정)
- **실행일:** 2026-12-04
- **상태:** 완료. **프로덕션 소스 변경 없음.**

## 1. 결과 — 계약 위반 없음

Stage 1에서 작성한 회귀 테스트 15건(TTL 8 + 키 계약 7)이 **모두 통과**했다. 즉:

- #171에서 코드 검토로만 검증된 **만료 판정 단위(epoch 밀리초)**가 실제 share 매핑에서 성립하고,
- #171에서 확정한 **키 계약**(`cache_key` 단독 유니크, `(key_hash, cache_key)` 조회·삭제, `cache_group` 마지막 기록자 갱신)이 실제 `ShareDbCacheEntity`·`ShareSolidCacheEntity` 매핑에서 성립한다.

따라서 수행계획서 §2.1 **D5(계약 위반이 있을 때만 최소 수정)** 에 따라 **프로덕션 소스를 수정하지 않았다.** 계약 위반이 드러나지 않았으므로 수정은 불필요하다.

## 2. 두 어댑터의 대칭성 확인

| 계약 | `ShareDbCacheJPAdapterRepository` | `ShareSolidCacheJPAdapterRepository` |
| --- | --- | --- |
| 만료된 항목 미조회 | ✔ | ✔ |
| 영구 저장(`expires_at` null) 조회 | ✔ | ✔ |
| 만료 시각 밀리초 저장 | ✔ | ✔ |
| `cache_key` 단독 유니크 | ✔ | ✔ |
| `(key_hash, cache_key)` 조회 | ✔ | ✔ |
| `(key_hash, cache_key)` 삭제 | ✔ | —(db cache에서 검증, 공통 경로) |
| `cache_group` 마지막 기록자 갱신 | ✔ | ✔ |

- 두 어댑터는 `AbstractSolidCacheJPAAdapter`를 공유하고 조회·저장·삭제 구현이 대칭이므로, **한쪽만 어긋나는 상태는 관찰되지 않았다.**
- 삭제 케이스는 db cache 어댑터에서 검증했다. solid cache는 동일한 상위 클래스 경로(`deleteByKeyHashAndCacheKey`)를 사용한다.

## 3. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-persistence-jpa:test` | 0 | **18건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-inter-default:test` | 0 | **8건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | 통과 |
| `:now-share:now-share-inter-default:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:spotlessJavaCheck` | 1 (기존 실패) | 위반 목록 **4개 파일로 유지**(변경 전부터 있던 메인 소스 4개). 이번에 만든 파일은 위반 목록에 없음 |

## 4. 변경 파일

- `aiworks/working/2026_12/task_m100_175_stage2.md` (문서만)

## 5. 위험·미해결 사항

- **upsert 검증은 H2 호환 MERGE 템플릿**을 사용한다. 운영 방언(Oracle 계열 MERGE·MySQL/MariaDB `ON DUPLICATE KEY UPDATE`)의 실행 의미는 증명되지 않는다.
- 메인 소스 4개 파일의 Spotless 위반은 남아 있다(후속 항목).

## 6. 다음 단계

**Stage 3 착수.** 매뉴얼 §25와 now-share GLOSSARY에 캐시 만료·키 계약을 기록하고, 회귀를 확인하고, Git 무시 로컬 Graphify 산출물만 갱신한다.
