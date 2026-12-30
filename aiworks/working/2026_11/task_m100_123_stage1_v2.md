# Stage 1 완료보고서 — DBML + 생성 선언(GenTest) 동기화

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) (재개 OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl_v2.md` v1 §1 Stage 1 |
| Stage | 1 / 6 (rename 작업) |
| 작성일 | 2026-11-26 |

## 1. Stage 1 목표

`now_share_config` 의 컬럼명을 `config_group` → **`group_oid`** 로 정하고, 이를 진실원(SSOT)인 DBML 과 생성 선언(GenTest)에 반영한다.
소스 생성 테스트는 **재실행하지 않는다**(기존 엔티티 — `docs/manual/source-generation-workflow.md` §5/§7.1). 애플리케이션 소스는 Stage 2~3 에서 직접 수정한다.

## 2. 변경 파일 (허용 목록 #1~#2)

| # | 파일 | 변경 내용 |
|---|---|---|
| 1 | `docs/db/dbml/share.dbml` | `now_share_config.config_group` → `group_oid VARCHAR(50) [not null]`, 주석 → "설정 그룹 OID (now_share_group.oid 참조. 설정이 속한 그룹 트리 노드)", 유니크 `uk_share_config_group_oid_id (group_oid, config_id)`, 인덱스 `idx_share_config_group_oid (group_oid, item_status)`, Note 의 키 정의 갱신, 헤더 책임 주석 `configId/groupOid/configValue`, 문서 이력 **1.3** 추가(운영 DDL · 롤백 DDL · 배포 순서 · 미실행 명시) |
| 2 | `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareConfigGenTest.java` | `new FieldInfo("configGroup","config_group",...)` → `new FieldInfo("groupOid","group_oid",...)` (주석도 "설정 그룹 OID (now_share_group.oid)" 로 정정) — **선언 동기화만**(재실행 금지) |

## 3. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `./gradlew :now-cm:now-cm-gen:compileTestJava` | **PASS** | BUILD SUCCESSFUL in 1s · 선언·타입 컴파일 확인 |
| V2 | `grep -n "config_group" docs/db/dbml/share.dbml` | **PASS** | **테이블 정의에 잔존 0건** — 잔존 문자열은 문서 이력(1.3)의 DDL 예시 텍스트뿐(의도적 기록) |
| V3 | `grep -n "group_oid" docs/db/dbml/share.dbml` | **PASS** | 컬럼 정의 1건 + 유니크/인덱스 2건 + Note 2건 + 이력 |
| V4 | GenTest 선언 확인 | **PASS** | `FieldInfo("groupOid", "group_oid", "String", false, 1, 50, false, false)` 1건, `configGroup` 잔존 0건 |
| V5 | `git status` 범위 확인 | **PASS** | 본 Stage 소스 2종 + 보고서. **개발자 미커밋 변경 4종은 미포함**(Stage 3 에서 함께 처리) |
| V6 | 서버 컴파일·E2E | **NOT_RUN** | Stage 2(서버 레이어) 이후 |

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 근거 |
|---|---|---|
| AC1 DBML·코드·스키마·시드 SQL·JS 에서 이름 일관 | **부분 충족** | DBML·생성 선언 반영(Stage 1). 나머지 레이어는 Stage 2~4 |
| AC6 운영 DDL 문서 제공(실행 금지) | **충족** | DBML 문서 이력 1.3 에 DDL·롤백 DDL·배포 순서 기재, **미실행** |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 운영 DDL 미적용 상태 | 보고 | 운영 DB 는 여전히 `config_group` 컬럼. 배포 시 코드 동시 반영 후 DDL 필요(문서화 완료) |
| GenTest 재실행 | **미실행** | §5/§7.1 에 따라 금지. 선언 동기화만 수행 |
| 개발자 미커밋 변경 | 보류 | `share.config.ui.info.js`(configGroup 숨김) + `dist/js` 번들 + `aiworks/prompt/ui_ai_pair.txt` — Stage 3 에서 리네임과 함께 커밋 |

## 6. 작업지시자 승인 요청

- Stage 1(2개 파일 변경 + 검증 PASS) 승인 → Stage 2(서버 레이어) 착수
