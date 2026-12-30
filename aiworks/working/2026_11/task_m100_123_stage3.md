# Stage 3 완료보고서 — 번들(dist/js) 재생성 + 정적 검증

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl.md` v1 §2 Stage 3 |
| Stage | 3 / 5 |
| 작성일 | 2026-11-26 |

## 1. Stage 3 목표

Stage 1 의 `info/share/share.group.ui.info.js` · `locales/share_message_*.js` 변경이 실제 화면에 반영되도록
`now-cm-webui` 의 번들(`dist/js/*.min.js`)을 재생성하고, **재생성 산출물이 Stage 1/2 변경분만 포함하는지** 확인한다.

## 2. 변경 파일 (허용 목록 #6~#7 + 생성물 2종)

| # | 파일 | 변경 내용 |
|---|---|---|
| 6 | `.../nowjs/2.0.0/dist/js/nowjs.infos.min.js` | `groupTypeKeys` `["ROLE","PERM"]` → `["ROLE","PERM","CONFIG"]` |
| 7 | `.../nowjs/2.0.0/dist/js/nowjs.locales.min.js` | `enums.shareGroupType` 에 ko `"CONFIG":"설정"`, en `"CONFIG":"Config"` |
| 8 | `.../dist/js/nowjs.infos.min.js.map` | (범위 밖 생성물) minifier 가 함께 갱신한 소스맵 |
| 9 | `.../dist/js/nowjs.locales.min.js.map` | (범위 밖 생성물) minifier 가 함께 갱신한 소스맵 |

> **범위 차이 명시**: 구현계획서 허용 목록은 `*.min.js` 2종이었으나, `minifyJS` 태스크가 `.map` 2종을 **자동 생성·갱신**한다.
> `.map` 은 브라우저 디버깅용 생성물이며 동일 태스크 산출물이므로 함께 커밋한다(ROLLBACK 시 함께 되돌림).
> **허용 목록 밖 임의 파일 재생성(spotlessApply 등)은 실행하지 않았다.**

## 3. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `./gradlew :now-cm:now-cm-webui:minifyJS` | **PASS** | `BUILD SUCCESSFUL in 4s` · `JS Minification 완료: nowjs.locales.min.js (총 28개 파일)` · `minifyJsUI UP-TO-DATE` |
| V2 | `node --check` (재생성 min 파일 2종) | **PASS** | 오류 0 (2/2 OK) |
| V3 | 반영 확인 `grep -c "CONFIG"` | **PASS** | `nowjs.infos.min.js` 2건 / `nowjs.locales.min.js` 6건 |
| V4 | **의미적 변경 1건뿐 검증** (HEAD 번들 vs 신규 번들 정규화 비교) | **PASS** | `nowjs.infos.min.js`: `CONFIG` 제거 후 **완전 일치** / `nowjs.locales.min.js`: `CONFIG` 제거 후 **ko·en CONFIG 추가 1곳만 차이**(나머지는 closure compiler 줄바꿈 재배치뿐, 내용 동일) |
| V5 | `git status` 변경 파일 4건 확인 | **PASS** | `nowjs.infos.min.js(.map)`, `nowjs.locales.min.js(.map)` — 그 외 파일 변경 0건 (범위 밖 파일 재생성 없음) |
| V6 | E2E | **NOT_RUN** | Stage 4 예정 |

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 근거 |
|---|---|---|
| AC5 로케일 1:1 | 충족 (Stage 1 V2 + 본 Stage V4) | 신규 불일치 0건, 번들 반영 확인 |
| AC6 번들 반영·커밋 | 충족 (V1, V3, V4, V5) | Stage 1 변경분이 번들에 실제 반영 |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 번들 라인 재배치 (최소 diff 아님) | 수용 | closure compiler 출력 줄바꿈 변화이며 **내용은 동일**(V4에서 의미 비교로 확인) |
| `.map` 파일 허용 목록 초과 | 승인 요청 | 동일 태스크 산출물. 함께 커밋/롤백 |
| 실제 화면 반영 확인 | Stage 4 예정 | jar 재빌드 후 관리자 서버 기동 필요 |

## 6. 작업지시자 승인 요청

- Stage 3(번들 4개 파일 재생성 + 의미적 변경 1건뿐 검증 PASS) 승인 → Stage 4(E2E) 착수
