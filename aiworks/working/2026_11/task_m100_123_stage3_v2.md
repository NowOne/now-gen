# Stage 3 완료보고서 — WebUI · 생성 템플릿 · 로케일 rename + 번들 재생성

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) (재개 OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl_v2.md` v1 §1 Stage 3 |
| Stage | 3 / 6 (rename 작업) |
| 작성일 | 2026-11-26 |

## 1. Stage 3 목표

WebUI 계층(GraphQL props · 그리드 UI 정보 · 페이지 JS · 로케일)과 **생성 템플릿**에서 `configGroup` → `groupOid` 로 통일하고,
번호들(`dist/js`)을 재생성한다. 개발자 미커밋 변경(configGroup 숨김 처리 + 프롬프트 템플릿 추가)은 **그 위에 적용**하여 함께 커밋한다(작업지시자 승인 사항).

## 2. 변경 파일 (허용 목록 #8~#15 + 개발자 미커밋 2종)

| # | 파일 | 변경 내용 |
|---|---|---|
| 8 | `base/info/share/share.config.gql.query.js` | props `configGroup` → `groupOid` |
| 9 | `base/info/share/share.config.ui.info.js` | `ShareConfigValidate` 규칙/메시지 key, itemsInfo `name`·`title`·`i18n`(`domain.shareConfig.groupOid`) → `groupOid`. **개발자 변경(숨김 처리) 위에 적용** — 최종 형태: `header:false` + `filter:createHidden()` + `input:createHidden()` |
| 10 | `base/pagejs/share/admin.share.config.js` | `toGrid.filter/edit` 키 `'configGroup'` → `'groupOid'`, 주석 |
| 11 | `base/locales/share_message_ko.js` / `share_message_en.js` | `domain.shareConfig.configGroup` → `domain.shareConfig.groupOid` (ko "그룹 아이디" / en "Group Oid") |
| 12 | `base/info/login/login.config.ui.info.js` | 잘못된 참조 `i18n:'domain.shareConfig.configGroup'` → `i18n:'domain.loginConfig.configGroup'` (D6 정정 — 키 이동에 따른 필수 동반 수정) |
| 13 | `now-share-webmvc-server/.../template/grid/ShareConfig.gql.query.js` | props `configGroup` → `groupOid` (신규 프로젝트 산출 기준) |
| 14 | `now-share-webmvc-server/.../template/grid/ShareConfig.ui.info.js` | rules·messages·itemsInfo·locale 예시를 `groupOid` 로 (D5: 기존 키 삭제) |
| 15 | `dist/js/nowjs.infos.min.js(.map)` · `nowjs.locales.min.js(.map)` | `minifyJS` 재생성 |
| 개발자분 | `aiworks/prompt/ui_ai_pair.txt` | 트리\|목록 화면 구조 프롬프트 템플릿 추가(개발자 작성분) — 그대로 커밋 |

## 3. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (변경 JS 6종) | **PASS** | 오류 0 (6/6 OK) |
| V2 | `grep -rn "configGroup"` (share UI 4종 + 생성 템플릿 2종) | **PASS** | **잔존 0건** |
| V3 | `grep -rn "groupOid"` 반영 확인 | **PASS** | ui.info 3건 · gql query 1건 · pagejs 3건 · 로케일 1건 |
| V4 | `./gradlew :now-cm:now-cm-webui:minifyJS` | **PASS** | BUILD SUCCESSFUL in 4s · infos 120개 파일 · locales 28개 파일 압축 완료 |
| V5 | 번들 반영 확인 | **PASS** | `nowjs.infos.min.js` groupOid 19건 · `nowjs.locales.min.js` 16건 |
| V6 | ko/en 로케일 키 1:1 비교 | **PASS** | ko 146 / en 146 — 신규 불일치 0건(기존 `itemStatus`/`useYn` 5쌍은 기준선 동일, 본 변경 무관) |
| V7 | `domain.shareConfig.groupOid` 값 | **PASS** | ko "그룹 아이디" / en "Group Oid" |
| V8 | `git status` 범위 확인 | **PASS** | 허용 파일 + 개발자 미커밋 4종만 변경. 그 외 파일 변경 0건 |
| V9 | E2E | **NOT_RUN** | Stage 5 예정 |

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 근거 |
|---|---|---|
| AC1 이름 일관 | **부분 충족** | DBML(1)·서버(2)·WebUI(3) 반영. 시드 SQL 은 Stage 4 |
| AC5 로케일·번들 | **충족** | V5~V7 |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| `groupOid` 를 hidden 처리 | 개발자 확정 동작 | 트리 선택값이 자동 입력되므로 화면에 노출하지 않음. `createHidden()` filter 로 값 주입은 계속 동작(Stage 5 E3 으로 확인) |
| `login.config.ui.info.js` 참조 정정 | D6 | login 화면의 그룹 라벨이 `domain.loginConfig.configGroup`(login 로케일 키 존재)으로 정상 표시 |
| 시드 SQL 미갱신 | **Stage 4** | 현재 시드는 `config_group` 컬럼을 INSERT → 서버 기동 실패 예상. Stage 4 에서 갱신 |
| 운영 DB | 미적용 | Stage 4 문서만 |

## 6. 작업지시자 승인 요청

- Stage 3(8개 파일 + 개발자 미커밋 4종 포함 커밋, 검증 PASS) 승인 → Stage 4(시드 SQL + 운영 DDL 문서) 착수
