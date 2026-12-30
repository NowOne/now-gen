# #131 작업 3단계 완료 — Runtime 연결과 Stage 5 샘플

[GitHub #131](https://github.com/NowOne/now-msa/issues/131) · `m100` · `local/task131` · [구현계획서 v1](../../plans/2026_11/task_m100_131_impl.md). 엔진에 Plugin 렌더링 확장 지점을 한 번만 제공하고, 신뢰된 배포 스크립트가 등록한 Plugin과 Preset 조합으로 두 가지 고정 구성을 그렸다.

| 변경 파일 | 내용 |
| --- | --- |
| `base/ui25d/core/cm.application.js` | Stage 5 진입. 같은 출처의 고정 WebJar 구성 파일만 허용하고 Plugin Registry를 Scene 수명에 전달 |
| `base/ui25d/content/cm.content.presets.js` | `validateStage5Bundle`. 구성 번들·Preset 해석·Plugin 참조·표시 조합 검증 후 해석된 Scene 정의 반환 |
| `base/ui25d/content/cm.content.presentation.js` | WORLD 표시 지점에서 등록된 Plugin renderer를 사용. 검증 통과 뒤에만 factory 호출 |
| `base/ui25d/core/cm.registry.js` | 공통 검증 헬퍼(`validators`) 노출 |
| `base/ui25d/samples/stage5-renderer.js` | 신뢰된 배포 스크립트. `stage5-banner` Plugin 등록·마감과 renderer 구현 |
| `base/ui25d/samples/stage5-scene.json` | 고정 구성 번들. Preset 3개와 동일 엔진·Plugin을 쓰는 Scene 2개 |
| `base/ui25d/pagejs/stage5.js` | Stage 5 페이지 진입과 구성 전환 |
| `templates/ui25d/test.html` | `runtime=stage5` 분기, 스크립트·구성 파일 로드 |
| `src/test/js/ui25d-stage5.test.cjs`, `src/test/js/ui25d-stage5-smoke.cjs` | Node 3건·Chrome 스모크 1건 추가 |

## 검증

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~5 | 46건 통과, 실패 0. `stage3-node.log`, `stage3-node-regression.log` |
| Chrome Stage 5 (신규) | 종료 0. 구성 A는 `fontSize 10 · #405060`, 구성 B는 `fontSize 14 · #203040 · "B · "`로 같은 Plugin이 다른 결과를 냈다. 전환 후 이전 구성 픽셀 0건, 브라우저 오류·CSP 위반 0건, 마감 뒤 등록 거부. `chrome-stage3.log` |
| Chrome Stage 0~4 (회귀) | 전 단계 종료 0. `chrome-stage3-regression.log` |
| 관리자 `bootJar --offline` (`-x :now-cm:now-cm-webui:minifyJS`) | 종료 0. WebJar 정적 자원에 Stage 5 구성 파일이 포함된다 |

## 결정과 제외

- Stage 5 진입은 서버 API를 쓰지 않고 같은 출처의 고정 WebJar 구성 파일만 읽는다. JSON으로 스크립트·함수·경로를 넘길 수 없다.
- Stage 5 콘텐츠는 Plugin renderer만 허용한다. Stage 4의 `board`·`shelf`·`bubble` 경로는 그대로 유지된다.
- Chrome 기준선은 Windows 로컬 Headless Chrome 158, 1280×720, DPR 1, 엄격한 CSP(`script-src 'self'; object-src 'none'`) 조건이다. Edge·Safari·실기기·운영 환경은 검증 범위 밖이다.
