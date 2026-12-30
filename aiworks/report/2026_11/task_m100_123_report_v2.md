# 최종 결과보고서 v2 — ShareConfig `configGroup` → `groupOid` 컬럼명 통일 (Issue #123 재개)

| 항목 | 값 |
|---|---|
| Provider / Project / Issue | github / NowOne/now-msa / [#123](https://github.com/NowOne/now-msa/issues/123) (재개 OPEN) |
| 마일스톤 / 브랜치 | m100 (V1.0.0) / `local/task123` (기준 `805f7e686`, rename 라운드 커밋 5개) |
| 모드 / 위험도 | Interactive / **HIGH** — Full Task (6단계) |
| 수행계획서 / 구현계획서 | `aiworks/plans/2026_11/task_m100_123_v2.md` (D1~D6 기본안 승인) / `aiworks/plans/2026_11/task_m100_123_impl_v2.md` (6단계 승인) |
| 1차 작업 | `task_m100_123.md` · `task_m100_123_impl.md` · `task_m100_123_report.md` (트리\|목록 화면 구현) |
| 작성일 | 2026-11-26 |

---

## 1. 작업 목표 및 결과

작업지시자 지시(2026-11-26): *"`ShareConfig` configGroup 을 groupOid 로 변경해줘. 이름 통일하는 것이 좋을 것 같아."*

`now_share_config.config_group` 의 실제 저장 값이 **ShareGroup 의 OID** 였으므로(1차 작업 E2E 실측), 컬럼·필드 이름을
`group_oid` / `groupOid` 로 통일하여 의미 정합성을 맞추고, 동일 패턴(`now_hr_group_user.group_oid`)과 명명 규칙을 일치시켰다.

| 수락 조건 | 결과 | 근거 |
|---|---|---|
| AC1 `now_share_config` 관련 `configGroup`/`config_group` 잔존 0건 (DBML·코드·스키마·시드·JS·생성 템플릿) | **충족** | 전 계층 grep 0건. 잔존은 `now_login_config.config_group`(별개 엔티티)·`now_corp_config.config_group` 뿐 |
| AC2 #123 화면(트리\|목록) 동작 유지 | **충족** | E3 — 트리 7노드, 노드 선택 7건, 등록 시 `groupOid` 자동 입력, 상세/삭제/검색 정상 |
| AC3 GraphQL `groupOid` 동작 / `configGroup` 요청 시 명확한 오류 | **충족** | E2 — 34건 정상, `configGroup` → `FieldUndefined` 오류 |
| AC4 `ShareModelInterService.getConfig()` 정상 | **충족** | E4 — 동일 SearchParam 경로 34건 → Map 정상 구성 |
| AC5 ko/en 로케일 1:1 + 번들 반영 | **충족** | Stage 3 V5~V7 — 146/146, 신규 불일치 0건 |
| AC6 운영 DDL 문서 제공(실행 금지) | **충족** | `docs/db/dbml/share.dbml` 마이그레이션 1.3 (DDL·배포 순서·롤백 DDL), **미실행** |

## 2. 변경 파일 총괄 (커밋별)

| 커밋 | Stage | 파일 |
|---|---|---|
| `0406292bf` | 1 | `docs/db/dbml/share.dbml`(컬럼·유니크·인덱스·주석·문서 이력 1.3) · `ShareConfigGenTest.java`(선언 동기화) |
| `4653ae5d4` | 2 | `cmm/dto/ShareConfig.java` · `persistence-jpa/entity/ShareConfigEntity.java` · `persistence-jpa/ShareConfigJPAdapterRepository.java` · `graphql-service/.../mvc.ShareConfig.graphqls` · `admin-mvc-server/graphqlall/share/share.config.graphqls` |
| `b43c6f291` | 3 | `share.config.gql.query.js` · `share.config.ui.info.js`(개발자 숨김 변경 위에 적용) · `login.config.ui.info.js`(i18n 참조 정정) · `share_message_ko/en.js` · `admin.share.config.js` · 생성 템플릿 2종 · `dist/js` 4종 · 개발자분 `aiworks/prompt/ui_ai_pair.txt` |
| `e59535707` | 4 | `sql/h2/init-share-data.sql` · `sql/h2/init-data.sql` · `docs/db/dbml/share.dbml`(마이그레이션 블록) |
| `4ea174eb1` | 5 | E2E 검증(소스 변경 없음) + `aiworks/working/2026_11/task_m100_123_stage5_v2.md` |

단계 보고서: `aiworks/working/2026_11/task_m100_123_stage1~5_v2.md`

## 3. 최종 명명 일관성 (ShareConfig)

| 계층 | 이전 | 이후 |
|---|---|---|
| DBML | `config_group VARCHAR(50)` | `group_oid VARCHAR(50) [not null]` (note: "설정 그룹 OID (now_share_group.oid 참조…)") |
| DB 유니크/인덱스 | `uk_share_config_group_id` / `idx_share_config_group` | `uk_share_config_group_oid_id` / `idx_share_config_group_oid` |
| JPA Entity | `@Column(name="config_group")` `configGroup` | `@Column(name="group_oid")` `groupOid` |
| DTO / Input | `configGroup` | `groupOid` (+ `Input.toDTO()` 매핑) |
| GraphQL | `type`·`input` 의 `configGroup: String` | `groupOid: String` |
| 시드 SQL | `INSERT INTO now_share_config (oid, config_group, …)` | `(oid, group_oid, …)` |
| WebUI | props/validate/itemsInfo `configGroup` · i18n `domain.shareConfig.configGroup` | `groupOid` · `domain.shareConfig.groupOid` (ko "그룹 아이디" / en "Group Oid") |
| 페이지 JS | `toGrid.filter/edit` 키 `'configGroup'` | `'groupOid'` |

## 4. 검증 결과 요약

| 분류 | 항목 | 결과 |
|---|---|---|
| 정적 | `node --check` (JS 6종) | PASS (0 오류) |
| 정적 | `grep configGroup` (share UI·생성 템플릿·now-share 3모듈·graphqlall/share) | PASS (0건) |
| 정적 | ko/en 로케일 키 1:1 | PASS (146/146, 신규 불일치 0) |
| 빌드 | `:now-cm:now-cm-gen:compileTestJava` | PASS (BUILD SUCCESSFUL) |
| 빌드 | share 모듈 6종 `compileJava` | PASS (BUILD SUCCESSFUL) |
| 빌드 | `:now-mvc-server:now-admin-mvc-server:compileJava` | PASS (BUILD SUCCESSFUL) |
| 빌드 | `:now-cm:now-cm-webui:minifyJS` | PASS (BUILD SUCCESSFUL) |
| E2E | 서버 기동·H2 스키마(`group_oid`)·시드 INSERT | PASS (SQL 실패 0건) |
| E2E | GraphQL 34건·`groupOid` EQUAL 7건·`configGroup` 오류 | PASS |
| E2E | 화면(트리 7노드·7건·등록 자동 입력·상세·삭제·검색) | PASS |
| E2E | inter service 경로·ShareGroup 회귀·콘솔/로그 | PASS |

## 5. 마이그레이션 안내 (운영 DDL — **에이전트가 실행하지 않음**)

```sql
ALTER TABLE now_share_config RENAME COLUMN config_group TO group_oid;
ALTER TABLE now_share_config RENAME INDEX uk_share_config_group_id TO uk_share_config_group_oid_id;
ALTER TABLE now_share_config RENAME INDEX idx_share_config_group   TO idx_share_config_group_oid;
```
- 데이터 변환 불필요(값은 이미 그룹 OID).
- **배포 순서**: 구버전 코드가 `config_group` 을 참조하므로 **코드 동시 배포 후 DDL 적용** 권장.
- 롤백 DDL: `ALTER TABLE now_share_config RENAME COLUMN group_oid TO config_group;` (+ 인덱스 이름 원복).

## 6. 잔여 사항 (보고)

| 항목 | 내용 | 처리 |
|---|---|---|
| 운영 DB 미적용 | `config_group` 컬럼 유지 중 | 배포 시 §5 DDL 적용(코드 동시 배포 후) |
| `now_login_config.config_group` · `now_corp_config.config_group` | 별개 엔티티의 동일 패턴 | 본 작업 범위 밖 — 동일 명명 통일 원하면 **별도 이슈** |
| `ShareConfig` 공개 GraphQL 필드명 변경 | `configGroup` 을 직접 호출하는 외부 클라이언트는 스키마 오류 | 저장소 내 직접 호출자는 WebUI 뿐. 외부 사용처 확인 필요 시 별도 공지 |
| en 로케일 `domain.shareConfig.itemStatus` 미치환 | ko(`itemStatus`) / en(`useYn`) 기존 불일치 | rename 과 무관 — 별도 이슈 후보 |

## 7. 롤백

- 커밋 단위 revert: `4ea174eb1` ← `e59535707` ← `b43c6f291` ← `4653ae5d4` ← `0406292bf`.
- DB 되돌리기는 §5 롤백 DDL (문서만).
- E2E 검증 데이터는 생성 후 삭제 완료(잔여 0건).

## 8. 다음 단계

1. **최종 승인** (본 보고서) → 2. Issue #123 본문 스펙 갱신·종료 → 3. 통합(병합·push)은 작업지시자 별도 승인 시에만
