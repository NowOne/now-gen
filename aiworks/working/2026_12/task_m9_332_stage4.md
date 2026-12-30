# #332 M9 Stage 4 — 조건부 전문 기능 및 UI25D 실 장면 (Full HIGH, BATCH)

기준 Stage 3 590eef12d. 사용자 승인 독립 범위에 대해 M9-03a~e 및 M9-04의 실제 사용처·장면을 확인했다.

## 조건부 업무 확인

기존 `now-cm/now-cm-webui`의 관리자 Thymeleaf 템플릿/업무 pagejs, 현재 now-js 도메인과 관리자 메뉴·선택 화면에서 업무 데이터 연계 사용처와 입력 계약을 조사했다. Uppy Dashboard는 업로드 상태 UI이고 업무 KPI/차트 화면으로 집계하지 않는다.

| 조건 | 확인 결과 | 구현 착수 조건 |
| --- | --- | --- |
| M9-03a Chart | 보류 | 실제 조회 화면 및 시리즈 데이터 계약 |
| M9-03b KPI/Dashboard | 보류 | 실제 KPI 정의·계산식·대상 화면과 조회 API |
| M9-03c Calendar | 보류 | 이벤트 업무 화면·시간대·기간 및 CRUD 계약 |
| M9-03d Excel | 보류 | 실제 업로드/내보내기 업무 화면·컬럼 및 오류 계약 |
| M9-03e Report | 보류 | 실제 보고서 메뉴와 출력·데이터 계약 |

## 실 UI25D 검증

- 선택 진입 `/page/ui25d-test?runtime=stage3&nowJsApp=true`. 지연 로드 `domains/ui25d/scene-adapter.ts`가 실제 `CmApplication` Stage 3 Phaser 장면에 기존 Stage 9 원본 서버 작성 문서의 stage-marker NPC Behavior 및 bubble 콘텐츠를 연결한다. 기존 UI25D base/Scene 엔진·일반 URL/Stage3 기존 동작을 유지한다.
- 일반 장면에는 NPC Behavior가 없어 실제 object click 및 종료 시 Registry 0건. NPC 안내 선택 시 서버의 Stage 9 작성 문서와 장면을 읽어 `CmA2ui.attach/render`의 검증된 HTML을 DOM HUD에 전달한다. 실 클릭당 `CmAiNpc.trigger`와 `CmApiRegistry.query`가 호출되고 등록 objectId로 실 서버 1건 조회한다. Scene scope/선택 실행 수명 신호 결합으로 종료·취소·중복 클릭·늦은 응답을 처리한다. 장면 종료에서 canvas 및 표시 DOM을 정리하고 재진입은 새로운 실행을 만든다.
- `build/332/stage4-jar/jar.json` 실제 JAR 20/20 PASS, FLM/CMS 16개 회귀 및 신규 4개. 실제 일반 장면의 클릭 무조회, NPC 클릭 단일 등록 조회와 DOM bubble, 요청 진행 중 중복 클릭·종료 취소·늦은 응답 미표시·재진입 3번째 단일 요청을 검증. 기존 Stage 3 일반 URL 진입·canvas 종료도 PASS. HR 전문 청크 네 종류 미로드.
- 기존 UI25D Node Stage1~10 합계 102/102, now-js Vitest 132/132, typecheck/lint PASS. #334 R1~R5 Chrome 26개 회귀 Findings 0. eslint 초기 실패는 프로젝트 자동수정 및 포맷 후 재실행 PASS. 실제 JAR 선택 장면 연결이 새로운 회귀 증거다.

## 단계 품질

고정 후보 tree `656a021ab1a30dd94790eff311b5c7b6c713ce58`, 전체 도메인 quick/gate/boundaries/architecture PASS. 근거 `aiworks/quiality/2026-12-19/hyper-waterfall/18-00-04_all/2026-12-19_19-23-53_stage/evidence.json`. Graphify 증분 PASS 54,964 노드, 140,809 edges, 2,012 communities. M9-04 PASS 및 M9-03a~e 조건부 보류.
