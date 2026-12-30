# #132 구현계획서 v1 — UI25D Stage 6 고급 공간 콘텐츠·이동·가림

[수행계획서 v1](task_m100_132.md) · [GitHub #132](https://github.com/NowOne/now-msa/issues/132) · `m100` · `local/task132`(`1cc16172e`).
작업지시자가 수행계획 v1과 Batch Stage 1~4를 승인했다. 이 문서는 구현계획 초안이다. 소스 수정·로컬 검증·단계 커밋은 아직 승인되지 않았다.

## 1. 구성 계약

- **Collider·Navigation.** `object/cm.collider.js`는 객체 footprint(직사각형, 논리 단위)로 장애 격자를 만든다. `motion/cm.navigation.js`는 저장소 내부 격자 A*로 시작·목적지 셀 경로를 계산한다. 외부 경로 라이브러리는 도입하지 않는다. 도달 불가·영역 밖 목적지는 명시적 오류, 시작 셀이 막힌 경우는 인접 이동 가능 셀에서 시작한다. 이동은 기존 Motion의 waypoint 체인으로 실행해 직선 이동·깊이 정렬·취소 계약을 그대로 쓴다.
- **ContentSurface.** `content/cm.content.surface.js`는 객체 로컬 직사각형 면({x,y,width,height})에 Canvas 콘텐츠를 표시한다. 면은 소유 객체의 WORLD 정렬을 따르고, 입력은 화면→월드→객체 로컬 역변환으로 Surface Hit를 판정한다. 면 내부 콘텐츠의 표시 순서가 실제 Canvas 정렬과 일치하는지 검증한다. 복합 가림은 Occlusion Zone의 최소 계약(영역 판정, 등급 `none` 기본)으로 확정하고 `hide`·`fade` 판정은 후속으로 남긴다. Quad·Mesh·원근 투영은 범위 밖이다.
- **Spine.** `visual/cm.spine.js`는 `visual.type = spine` 어댑터다. 런타임 `samples/vendor/spine-phaser-v4.min.js`(4.3.13)는 `runtime=stage6` 화면에서만 일반 script로 로드하고, 자산은 고정 WebJar 경로(`samples/spineboy/*`)만 허용해 정의 검증에서 다른 경로·미등록 조합을 거부한다. 애니메이션 키는 idle/walk/run으로 한정하고 미지원 키는 거부한다. 라이선스 파일 2종(`license.txt`, `SPINE-RUNTIMES-LICENSE.txt`)을 자산과 함께 보관하고 보고서에 조건을 기록한다.
- **LOD.** `content/cm.content.lod.js`는 가시성·투영 크기 기반 LOD 0~2 전환과 히스테리시스를 담당한다. 전환은 콘텐츠 표시 등급만 바꾸고 Scene 수명·구독은 유지한다.
- **Video.** `content/cm.content.video.js`는 등록된 조합(canvas·WORLD·single)에서만 로컬 WebM을 Phaser Video로 표시한다. 객체가 뷰포트 밖이면 재생을 정지하고 돌아오면 재개한다. 미지원 백엔드·계층·레이아웃 조합은 실행 전에 거부한다. 샘플 WebM은 헤드리스 Chrome MediaRecorder로 생성해 `samples/stage6.webm`으로 보관한다(외부 콘텐츠 없음).
- **Dashboard.** Stage 5의 Plugin·Preset 조합(`stage5-banner` 1.0)을 재사용해 Dashboard 샘플 구성을 `samples/stage6-scene.json`에 정의한다. Dashboard 콘텐츠는 고정 항목 배열을 표시하고 새 서버 API·Renderer 종류를 추가하지 않는다.
- **로딩과 실행 분리.** `CmApplication`에 Stage 6 진입을 추가한다. 같은 출처의 고정 WebJar JSON(`samples/stage6-scene.json`)만 허용하고 기존 Stage 0~5 경로 검사를 완화하지 않는다. 구성 검증은 Stage 5의 `validateStage5Bundle` 체계를 Stage 6 정의(footprint·surface·spine·lod·video)로 확장해 실행 전에 거부하고, Plugin factory는 검증 통과 뒤에만 호출한다.
- **렌더링 연결과 정리.** 면·영상·Spine 표시 객체는 기존 WORLD 컨테이너와 Scene scope가 소유한다. Scene 전환·종료에서 이전 표시·Texture·구독·리스너가 남지 않는지 확인한다. Stage 0~5의 기존 계약은 회귀로 유지한다.

## 2. 실행 단계 및 검증 책임

아래 경로는 [수행계획 §5](task_m100_132.md)의 접두 경로 기준이다. 담당자는 자기 단계의 대상 검사와 증거를 남기고, 총괄은 모든 변경을 대조한 뒤 최종 통합 검증을 수행한다.

| Stage | 작업 범위와 산출물 | 전이 전에 확인할 증거 |
| --- | --- | --- |
| 1. Collider·Navigation | `object/cm.collider.js`, `motion/cm.navigation.js`, 필요 시 `scene/cm.scene.js`·`motion/cm.motion.js`, `ui25d-stage6.test.cjs`, Stage 1 보고 | 대상 Node에서 A* 우회·도달 불가·영역 밖 거부·footprint 검증, 기존 직선·waypoint 이동 회귀. 착수 전 Node·Chrome 기준선 기록. |
| 2. Surface·가림 | `content/cm.content.surface.js`, 필요 시 `scene/cm.layer.js`·`content/cm.content.presentation.js`, Stage 2 보고 | 대상 Node에서 면 좌표 변환·Surface Hit·미지원 기하·Occlusion Zone 최소 계약 검증. Chrome에서 면 표시 순서·Anchor 회귀. |
| 3. Spine·LOD·Video·Dashboard | `visual/cm.spine.js`, `content/cm.content.lod.js`, `content/cm.content.video.js`, `samples/vendor/spine-phaser-v4.min.js`, `samples/spineboy/*`, `samples/stage6.webm`, `samples/stage6-scene.json`, `pagejs/stage6.js`, `templates/ui25d/test.html`, 필요 시 `core/cm.application.js`·`content/cm.content.presets.js`, Stage 3 보고 | 대상 Node에서 자산 경로·애니메이션 키·Video 조합·LOD 전환 검증. Chrome에서 spineboy 렌더·애니메이션 전환, LOD 전환, 비가시 영상 정지, Dashboard 표시와 CSP 오류 0건. |
| 4. 통합 회귀·성능 | Stage 4 보고, 최종 보고, todo 갱신. 통합 검증과 허용 파일 대조. | Node Stage 1~6, Chrome Stage 0~6, §23.1 기본 부하에 Stage 6 요소를 더한 측정, 허용 파일·커밋 대조. Graphify 갱신으로 HTML 미생성 확인. 최종 보고 승인 요청. |

## 3. 명령·환경과 중단 기준

- **Node:** 저장소 루트에서 `$d = 'now-cm/now-cm-webui/src/test/js'`; 기준선 `node --test (1..5 | ForEach-Object { "$d/ui25d-stage$_.test.cjs" })`, 단계 대상 `node --test "$d/ui25d-stage6.test.cjs"`, 최종 `node --test (1..6 | ForEach-Object { "$d/ui25d-stage$_.test.cjs" })`. Node 파일을 명시해 전체 테스트 및 GenTest를 실행하지 않는다.
- **로컬 브라우저:** Windows의 JDK 25·Chrome을 쓰며 `JAVA_HOME`을 JDK 25로 지정한다. `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:bootJar --offline -x :now-cm:now-cm-webui:minifyJS`로 빌드한다(dry-run 확인 후). 루프백 관리자 서버·시드 테스트 계정·격리 H2·루프백 Chrome CDP·임시 프로필·엄격한 CSP는 #131의 `.scratch/ui25d/131/run-smoke.ps1` 방식을 재사용하되 단계마다 서버·브라우저를 새로 띄운다. `UI25D_CDP_PORT`, `UI25D_TEST_ID`, `UI25D_TEST_PASSWORD` 환경 변수로 Stage 0~6 스모크를 실행하고 자격 증명은 기록하지 않는다.
- **WebM 생성:** 헤드리스 Chrome CDP에서 MediaRecorder로 최소 길이 WebM을 생성해 `samples/stage6.webm`으로 저장한다. 생성 실패 시 해당 검증을 미실행으로 기록하고 중단 조건으로 판정한다.
- **증거:** 명령마다 종료 코드·테스트 건수·브라우저 오류 목록·변경 목록을 `.scratch/ui25d/132/`에 저장한다. Graphify는 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`로 갱신하며 무시된 산출물 외 변경은 커밋하지 않는다. 외부 환경·타 브라우저·운영은 미실행으로 기록한다.
- **자동 전이와 롤백:** 각 단계에서 종료 0, 신규/기준선 초과 실패 0, §5 허용 파일·예산 준수, 단계 보고·커밋을 확인한다. 검증 실패·범위 초과·미결 설계·외부 연동·사용자 변경 충돌이 생기면 `hold=BLOCKED`를 기록하고 해당 단계는 커밋하지 않는다. 성공 단계의 커밋이 롤백 단위다. Stage 4 종료 후 최종 보고·통합·Issue 종료를 각각 승인받는다.

## 4. 승인 요청

`#132 구현계획서 v1과 Stage 1~4 소스 수정·로컬 검증·단계 커밋을 승인`해 주면, 승인된 Batch 범위에서 Stage 1을 시작한다. 최종 결과보고, merge·push 및 Issue 종료는 포함하지 않는다.
