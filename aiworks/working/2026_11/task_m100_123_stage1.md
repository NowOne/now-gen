# Stage 1 완료보고서 — ShareGroup `CONFIG` 그룹타입 + 로케일

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl.md` v1 (승인 완료 2026-11-26) |
| Stage | 1 / 5 |
| 작업 유형 / 위험도 | NEW_FEATURE / HIGH (Full Task) |
| 작성일 | 2026-11-26 |

## 1. Stage 1 목표

ShareGroup 관리 화면에서 `groupType = 'CONFIG'` 그룹을 생성할 수 있도록 선택지에 `CONFIG` 를 추가하고(설계 결정 D2),
ko/en 로케일에 `enums.shareGroupType.CONFIG` 을 동일하게 추가한다.

## 2. 변경 파일 (허용 목록 #1~#3)

| # | 파일 | 변경 내용 |
|---|---|---|
| 1 | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/share/share.group.ui.info.js` | `groupTypeKeys = ['ROLE','PERM']` → `['ROLE','PERM','CONFIG']` |
| 2 | `.../base/locales/share_message_ko.js` | `enums.shareGroupType` 에 `"CONFIG" : "설정"` 추가 |
| 3 | `.../base/locales/share_message_en.js` | `enums.shareGroupType` 에 `"CONFIG" : "Config"` 추가 |

서버 코드·DBML·GraphQL 스키마·공용 UI 클래스(`base/ui/cm/*.js`)·`share.config.ui.info.js` 는 **변경 없음**.

## 3. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (변경 JS 3종) | **PASS** | 오류 0 (3/3 OK) |
| V2 | ko/en 로케일 키 집합 비교 (flatten 후 set 비교) | **PASS** | ko 146키 / en 146키 — **신규 불일치 0건**. ko-only 5건(`domain.*.itemStatus`) / en-only 5건(`domain.*.useYn`)은 **HEAD 커밋에서 이미 존재하던 기존 불일치**(커밋 `805f7e686`의 파일에서 동일 확인)이며 본 Stage 변화와 무관 |
| V3 | `enums.shareGroupType` 값 확인 | **PASS** | ko `{ROLE:역할, PERM:권한, CONFIG:설정}` / en `{ROLE:Role, PERM:Permission, CONFIG:Config}` |
| V4 | `grep` 로 변경 반영 확인 | **PASS** | 3개 파일 모두 `CONFIG` 포함 |
| V5 | `git status` 범위 확인 | **PASS** | 소스 3종 + Stage 보고서 1종(및 plan 문서 커밋) 외 변경 0건 |

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 비고 |
|---|---|---|
| AC2(트리 CONFIG 그룹 표시) | 선행 조건 충족 | Stage 2 화면 구현에서 적용 |
| AC5(로케일 1:1) | 충족 (V2) | 신규 불일치 0 |
| AC6(번들 반영) | Stage 3 예정 | 본 Stage 는 base 소스만 수정 |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 기존 ROLE/PERM 동작 | 영향 없음 | 선택지 추가만 했고 기존 키 순서·값 유지. 실제 회귀 확인은 Stage 4 E7 |
| `dist/js` 번들 미반영 | Stage 3 예정 | 번들은 Stage 3 `minifyJS` 에서 재생성 |
| 운영 데이터에 CONFIG 그룹 row 미존재 | 운영 데이터 작업 | 이번 범위 밖(수행계획서 §6). 트리는 비어 보일 수 있음 |

## 6. 작업지시자 승인 요청

- Stage 1(3개 파일 변경 + 검증 PASS) 승인 → Stage 2 착수
