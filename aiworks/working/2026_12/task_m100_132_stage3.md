# #132 작업 3단계 완료 — Spine·LOD·Video·Dashboard와 Stage 6 샘플

[GitHub #132](https://github.com/NowOne/now-msa/issues/132) · `m100` · `local/task132` · [구현계획서 v1](../../plans/2026_12/task_m100_132_impl.md). 승인된 Spine 런타임과 예제 자산, 로컬 생성 WebM으로 Stage 6 기능을 구현하고 `/page/ui25d-test?runtime=stage6`에서 통합 검증했다.

| 변경 파일 | 내용 |
| --- | --- |
| `base/ui25d/visual/cm.spine.js` | `CmSpineCharacter` 신규. spineboy 고정 경로, idle/walk/run 한정, 자산 로드·생성·파기 |
| `base/ui25d/content/cm.content.lod.js` | `CmLodPolicy` 신규. 배율 기반 LOD 0~2 전환·히스테리시스 |
| `base/ui25d/content/cm.content.video.js` | `CmContentVideo` 신규. 고정 경로 WebM·WORLD 한정, 비가시 정지·재개 |
| `base/ui25d/content/cm.content.presets.js` | `validateStage6Bundle` 추가. footprint·면·영역·Plugin 콘텐츠 검증 후 CmScene 정의 생성 |
| `base/ui25d/core/cm.application.js` | Stage 6 진입(고정 WebJar 구성)과 Stage 6 전용 Spine Scene 플러그인 설치 |
| `samples/vendor/spine-phaser-v4.min.js` | 공식 Spine 런타임 4.3.13(peer Phaser ^4.2.1) IIFE 빌드 포함 |
| `samples/spineboy/*` | spineboy 4.2 예제 자산(ESS json·atlas·png)과 라이선스 2종 |
| `samples/stage6.webm` | 헤드리스가 아닌 로컬 Chrome MediaRecorder로 생성한 VP9 영상(2.2KB) |
| `samples/stage6-scene.json`, `pagejs/stage6.js`, `templates/ui25d/test.html` | Stage 6 고정 구성, 페이지 진입·바닥 입력·카메라 조작, 템플릿 분기 |
| `src/test/js/ui25d-stage6.test.cjs`, `src/test/js/ui25d-stage6-smoke.cjs` | Node 5건 추가(총 13건)와 Chrome 스모크 |

## 검증

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~6 | 59건 통과, 실패 0. 기준선 46건 대비 13건 추가. `stage3-node.log`, `stage3-node-final.log` |
| Chrome Stage 6 (신규) | 종료 0. spineboy idle→run→idle 전환, A* 경로 10웨이포인트 우회·정확 도착, 면 Hit 로컬 좌표(0.39, 0.40)·표시 순서(surfaceDepth 4 > boardDepth 3), LOD 0→1→2, 비가시 영상 정지·뷰 복귀 재생, Dashboard Plugin 표시, 브라우저 오류·CSP 위반 0건. `chrome-stage3k.log` |
| 관리자 `bootJar --offline` (`-x :now-cm:now-cm-webui:minifyJS`) | 종료 0. WebJar에 Spine 런타임·자산·WebM·구성 JSON 포함 |
| WebM 생성 | 헤드리스 Chrome의 MediaRecorder는 프레임을 생성하지 않아(0 chunks), 합성이 이루어지는 로컬 Chrome 창에서 VP9 2.2KB 생성. 외부 콘텐츠 미사용. `make-webm.log` |

## 결정과 제외

- Thymeleaf `th:attr` 다중 조건 파싱이 실패해 `th:data-scene-url` 단일 식과 `th:with` 사전 변수로 변경했다.
- Spine 캐릭터·영상·면 표시는 Stage 6 샘플이 소유하고 `Scene scope` 해제로 정리한다. 기존 Stage 0~5 렌더링 경로는 변경하지 않았다.
- spineboy 라이선스는 "라이선스 파일 동반 재배포 가능, 이미지 상업 사용 금지"이며 Spine Runtimes License 전문을 함께 보관했다. 검증용 로컬 사용은 조건 안이다.
- Chrome 기준선은 Windows 로컬 Headless Chrome 158, 1280×720, DPR 1, 엄격한 CSP다. 성능 측정은 작업 4단계에서 수행한다.
