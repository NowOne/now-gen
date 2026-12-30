# 구현계획서 v2 — ShareConfig `configGroup` → `groupOid` rename (Issue #123 재개)

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 / 브랜치 | [#123](https://github.com/NowOne/now-msa/issues/123) (재개 OPEN) / m100 / `local/task123` |
| 수행계획서 | `aiworks/plans/2026_11/task_m100_123_v2.md` v2 (**승인 완료** — 2026-11-26, D1~D6 기본안 채택) |
| 모드 / 위험도 | Interactive / HIGH — Full Task (6단계, Stage별 승인) |
| 작성일 | 2026-11-26 |

> 승인 전 어떤 소스도 수정하지 않는다. D1~D6 기본안:
> D1 `groupOid`/`group_oid` · D2 DB 컬럼까지 변경 · D3 인덱스 `uk_share_config_group_oid_id`/`idx_share_config_group_oid` · D4 i18n `domain.shareConfig.groupOid` · D5 기존 키 삭제 · D6 login 화면 i18n 참조 정정.

> **단계 보고서 파일명**: 1차 작업의 `task_m100_123_stage{N}.md` 와 충돌하지 않도록 rename 라운드는 **`task_m100_123_stage{N}_v2.md`** 를 사용한다.

---

## 1. 단계별 구현 계획 (6단계)

### Stage 1 — DBML + 생성 선언 동기화

| 항목 | 내용 |
|---|---|
| 허용 파일 | ① `docs/db/dbml/share.dbml`<br>② `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareConfigGenTest.java` |
| 변경 내용 | ① `now_share_config.config_group` → `group_oid`(VARCHAR 50, not null), 주석 → "설정 그룹 OID (ShareGroup.oid 참조)", 유니크 `uk_share_config_group_oid_id (group_oid, config_id)`, 인덱스 `idx_share_config_group_oid (group_oid, item_status)`, Note·문서 이력 갱신<br>② `new FieldInfo("configGroup","config_group",...)` → `new FieldInfo("groupOid","group_oid",...)` (주석도 정정) |
| 검증 | `./gradlew :now-cm:now-cm-gen:compileTestJava` (생성 테스트 **실행 금지** — §7.1) / `grep -rn "config_group" docs/db/dbml/share.dbml` → now_share_config 관련 0건 / `grep -n "group_oid" share.dbml` |
| 롤백 | 커밋 1개 revert |
| 주의 | **GenTest 재실행 금지**(기존 엔티티). 선언 동기화만 수행하고 애플리케이션 소스는 §6责任에 따라 직접 수정 |

### Stage 2 — 서버 레이어 (DTO · Entity · Adapter · GraphQL)

| 항목 | 내용 |
|---|---|
| 허용 파일 | ③ `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareConfig.java`<br>④ `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareConfigEntity.java`<br>⑤ `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareConfigJPAdapterRepository.java`<br>⑥ `now-share/now-share-graphql-service/src/main/resources/graphql/mvc.ShareConfig.graphqls`<br>⑦ `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.config.graphqls` |
| 변경 내용 | ③ DTO 필드·빌더 `configGroup` → `groupOid`<br>④ `@Column(name = "group_oid", length = 50, nullable = false)` + 필드 `groupOid`<br>⑤ `convertToEntity`/`convertToDTO` 매핑<br>⑥⑦ `type ShareConfig` · `input ShareConfigInput` 의 `configGroup: String` → `groupOid: String` |
| 검증 | `./gradlew :now-share:now-share-cmm:compileJava :now-share:now-share-persistence-jpa:compileJava :now-share:now-share-graphql-service:compileJava` → BUILD SUCCESSFUL / `grep -rn "configGroup" now-share/` → now_share_config 관련 0건 / GraphQL 스키마 2곳 대조 |
| 롤백 | 커밋 1개 revert (H2 스키마는 서버 재기동 시 자동 재생성) |

### Stage 3 — WebUI(JS · 로케일 · 생성 템플릿) + 번들 재생성

| 항목 | 내용 |
|---|---|
| 허용 파일 | ⑧ `now-cm/now-cm-webui/.../base/info/share/share.config.gql.query.js`<br>⑨ `now-cm/now-cm-webui/.../base/info/share/share.config.ui.info.js`<br>⑩ `now-cm/now-cm-webui/.../base/pagejs/share/admin.share.config.js`<br>⑪ `now-cm/now-cm-webui/.../base/locales/share_message_ko.js` · `share_message_en.js`<br>⑫ `now-cm/now-cm-webui/.../base/info/login/login.config.ui.info.js`<br>⑬ `now-share/now-share-webmvc-server/src/main/resources/template/grid/ShareConfig.gql.query.js`<br>⑭ `now-share/now-share-webmvc-server/src/main/resources/template/grid/ShareConfig.ui.info.js`<br>⑮ `dist/js/nowjs.infos.min.js(.map)` · `nowjs.locales.min.js(.map)` (생성물) |
| 변경 내용 | ⑧ props `configGroup` → `groupOid`<br>⑨ `ShareConfigValidate` 규칙 key·메시지 key, itemsInfo `name`/`title`/`i18n`(`domain.shareConfig.groupOid`) → **개발자 미커밋 변경(configGroup 숨김 처리) 위에 적용**<br>⑩ `toGrid.filter/edit` 키 `'configGroup'` → `'groupOid'`, 주석<br>⑪ `domain.shareConfig.configGroup` → `domain.shareConfig.groupOid` (ko "그룹 아이디" / en "Group Oid")<br>⑫ 잘못된 참조 `domain.shareConfig.configGroup` → `domain.loginConfig.configGroup`<br>⑬⑭ 생성 템플릿 동일 반영(신규 프로젝트 산출 기준) |
| 검증 | `node --check` (변경 JS 6종) / `./gradlew :now-cm:now-cm-webui:minifyJS` → BUILD SUCCESSFUL / 번들 `grep -c "groupOid"` / ko-en 로케일 키 1:1 비교 / `grep -rn "configGroup" base/info/share base/pagejs/share base/locales/share_message_*` → 0건 |
| 롤백 | 커밋 1개 revert (번들 ⑮ 동봉) |

### Stage 4 — 시드 SQL + 운영 DDL 문서

| 항목 | 내용 |
|---|---|
| 허용 파일 | ⑯ `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-share-data.sql`<br>⑰ `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-data.sql`<br>⑱ 신규 마이그레이션 DDL 문서(`docs/db/dbml/share.dbml` 의 Document History + DDL 블록) |
| 변경 내용 | ⑯⑰ `INSERT INTO now_share_config (oid, config_group, ...)` → `(oid, group_oid, ...)`<br>⑱ 운영 DDL(문서만): `ALTER TABLE now_share_config RENAME COLUMN config_group TO group_oid;` + 인덱스 이름 변경, 배포 순서(코드 동시 배포 → DDL) 주의 명시. **DDL 실행 금지** |
| 검증 | `grep -n "now_share_config" init-share-data.sql init-data.sql` → 컬럼 목록에 `group_oid` / `grep -rn "config_group" now-mvc-server/now-admin-mvc-server/src/main/resources/sql/` → `now_login_config`·`now_corp_config` 외 0건 |
| 롤백 | 커밋 1개 revert |

### Stage 5 — 관리자 서버 E2E

| 항목 | 내용 |
|---|---|
| 허용 파일 | 소스 변경 없음(검증 전용). `aiworks/working/2026_11/task_m100_123_stage5.md` 추가 |
| 전제 | `now-admin-mvc-server` 재기동(포트 8021, H2 test 프로필, `ddl-auto: create` + 시드 SQL) |
| 항목 | E1 서버 기동 성공(H2 스키마 `group_oid` 생성 + 시드 INSERT 성공 — 과거 `config_group` 불일치 실패 재발 여부 확인)<br>E2 `shareConfig.list` 응답에 `groupOid` 값 존재, `configGroup` 요청 시 스키마 오류<br>E3 #123 화면 회귀: CONFIG 트리 표시, 노드 선택 시 목록 필터, 등록 시 `groupOid` 자동 입력, 상세/삭제/검색<br>E4 `ShareModelInterService.getConfig()` 회귀(도메인 간 조회 정상)<br>E5 ShareGroup 화면 회귀<br>E6 콘솔·서버 로그 신규 오류 0건 |
| 검증 | 항목별 PASS/FAIL 표로 기록, 실패 시 동일 Stage 수정·재검증 |

### Stage 6 — 최종 결과보고서 v2 + Issue 갱신

| 항목 | 내용 |
|---|---|
| 허용 파일 | ⑲ `aiworks/report/2026_11/task_m100_123_report_v2.md` · `aiworks/todos/2026_11/todo_20261126.md` · `aiworks/working/2026_11/task_m100_123_stage{N}.md` · Issue #123 본문(스펙 갱신) · `aiworks/agents/issue-template.md`(필요 시) |
| 내용 | 수락 조건별 충족표 / 검증 결과 / 운영 DDL 안내 / 잔여 사항 | 

> **Issue 본문 갱신**: #123 본문에 rename 스펙(§2 데이터 매핑 갱신)을 반영해 AI 재개용 스펙으로 유지한다.

---

## 2. 허용 파일 총괄 (§2 scope — 19종 + 산출물)

| # | 파일 |
|---|---|
| 1 | `docs/db/dbml/share.dbml` |
| 2 | `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareConfigGenTest.java` |
| 3 | `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareConfig.java` |
| 4 | `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareConfigEntity.java` |
| 5 | `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareConfigJPAdapterRepository.java` |
| 6 | `now-share/now-share-graphql-service/src/main/resources/graphql/mvc.ShareConfig.graphqls` |
| 7 | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.config.graphqls` |
| 8 | `now-cm/now-cm-webui/.../base/info/share/share.config.gql.query.js` |
| 9 | `now-cm/now-cm-webui/.../base/info/share/share.config.ui.info.js` |
| 10 | `now-cm/now-cm-webui/.../base/pagejs/share/admin.share.config.js` |
| 11 | `now-cm/now-cm-webui/.../base/locales/share_message_ko.js` · `share_message_en.js` |
| 12 | `now-cm/now-cm-webui/.../base/info/login/login.config.ui.info.js` |
| 13 | `now-share/now-share-webmvc-server/src/main/resources/template/grid/ShareConfig.gql.query.js` |
| 14 | `now-share/now-share-webmvc-server/src/main/resources/template/grid/ShareConfig.ui.info.js` |
| 15 | `now-cm/now-cm-webui/.../dist/js/nowjs.infos.min.js(.map)` · `nowjs.locales.min.js(.map)` (생성물) |
| 16 | `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-share-data.sql` |
| 17 | `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-data.sql` |
| 18 | 운영 DDL 문서(`docs/db/dbml/share.dbml` Document History + DDL 블록) |
| 19 | `aiworks/plans/2026_11/task_m100_123_impl_v2.md` · `aiworks/plans/2026_11/task_m100_123_v2.md` · `aiworks/working/2026_11/task_m100_123_stage{N}.md` · `aiworks/report/2026_11/task_m100_123_report_v2.md` · `aiworks/todos/2026_11/todo_20261126.md` |

**범위 밖(변경 금지)**: `LoginConfig`(`now_login_config.config_group`) · `CorpConfig`(`now_corp_config.config_group`) · `now-cm-gen` **GenTest 실행** · 운영 DB 접근·DDL 실행 · `base/ui/cm/**` 공용 클래스 · `now-login`/`now-corp` 도메인 코드.

## 3. 롤백 계획

- Stage 커밋 1개 = 롤백 단위(revert).
- 운영 DDL 되돌리기: `ALTER TABLE now_share_config RENAME COLUMN group_oid TO config_group;` (+ 인덱스 이름 복원) — 문서에 병기, 실행 금지.
- H2 개발 DB: 서버 재기동 시 `ddl-auto: create` 로 자동 재생성.

## 4. 승인 요청

1. **구현계획서 v2 승인** — 위 6단계 정의와 허용 파일 목록(§2).
2. 승인 후 Stage 1 착수 → Stage 1 보고서 + 커밋 → **Stage 1 승인 요청** (Stage별 승인).
