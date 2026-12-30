# Stage 4 완료보고서 — H2 시드 SQL 갱신 + 운영 DDL 문서

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) (재개 OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl_v2.md` v1 §1 Stage 4 |
| Stage | 4 / 6 (rename 작업) |
| 작성일 | 2026-11-26 |

## 1. Stage 4 목표

H2 개발/테스트 시드 SQL 의 `now_share_config` INSERT 컬럼명을 `group_oid` 로 갱신하고(Entity 매핑과 일치),
운영 환경 적용용 DDL 을 **문서로만** 제공한다(실행 금지).

## 2. 변경 파일 (허용 목록 #16~#18)

| # | 파일 | 변경 내용 |
|---|---|---|
| 16 | `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-share-data.sql` | `INSERT INTO now_share_config (oid, config_group, config_id, ...)` → `(oid, group_oid, config_id, ...)` (1곳) |
| 17 | `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-data.sql` | 동일 (1곳) |
| 18 | `docs/db/dbml/share.dbml` | `now_share_config` Note 에 **[마이그레이션 1.3]** 블록 추가 — 운영 DDL(컬럼·인덱스 rename), 데이터 변환 불필요 사유, **배포 순서(코드 동시 배포 후 DDL)**, 롤백 DDL, **"에이전트가 실행하지 않는다"** 명시 (문서 이력 1.3 은 Stage 1에서 추가) |

## 3. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `grep -n "INSERT INTO now_share_config" init-share-data.sql init-data.sql` | **PASS** | 두 파일 모두 컬럼 목록에 `group_oid` |
| V2 | `grep -rn "config_group" .../sql/h2/` | **PASS** | 잔존 2건은 **`now_login_config`** INSERT 2곳 — `LoginConfig` 는 별개 엔티티로 **본 작업 범위 밖**(의도적 잔존) |
| V3 | DBML 마이그레이션 블록 확인 | **PASS** | 운영 DDL 3줄 + 배포 순서 + 롤백 DDL + 미실행 명시 확인 |
| V4 | Entity 매핑 ↔ 시드 SQL 일치 | **PASS** | `@Column(name="group_oid")` ↔ INSERT `group_oid` — H2 는 `ddl-auto: create` 로 스키마를 생성하므로 두 쪽이 일치해야 기동 성공(과거 `config_group` 불일치 실패 이력 확인) |
| V5 | 운영 DDL 실행 | **NOT_RUN (의도적)** | `AGENTS.md` §3.1.3 금지 동작 — 운영 DDL 은 문서만 제공 |
| V6 | 서버 기동·E2E | **NOT_RUN** | Stage 5 예정 |

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 근거 |
|---|---|---|
| AC1 이름 일관(전 계층) | **충족** | DBML·서버·WebUI·생성 템플릿·시드 SQL 모두 `group_oid`/`groupOid` 로 통일 |
| AC6 운영 DDL 문서 제공(실행 금지) | **충족** | V3 |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 운영 DB 미적용 | 보고 | 운영 DB 는 `config_group` 유지. **코드 동시 배포 후** DDL 적용 필요(문서화 완료) |
| `now_login_config.config_group` | 범위 밖 | `LoginConfig` 는 별개 엔티티. 동일 명명 통일을 원하면 **별도 이슈** 필요 |
| H2 기동 검증 | Stage 5 | 시드·스키마 일치 여부를 서버 기동으로 최종 확인 |

## 6. 작업지시자 승인 요청

- Stage 4(3개 파일 변경 + 검증 PASS, 운영 DDL 미실행) 승인 → Stage 5(관리자 서버 E2E) 착수
