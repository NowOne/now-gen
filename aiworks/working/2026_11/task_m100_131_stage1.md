# #131 작업 1단계 완료 — Preset 해석과 버전 고정 참조

[GitHub #131](https://github.com/NowOne/now-msa/issues/131) · `m100` · `local/task131` · [구현계획서 v1](../../plans/2026_11/task_m100_131_impl.md). Framework Default → Base Preset → Custom Preset → 덮어쓰기 순서의 해석을 독립 모듈로 구현하고, 참조·병합·거부 계약을 Node로 검증했다.

| 변경 파일 | 내용 |
| --- | --- |
| `base/ui25d/core/cm.preset.resolver.js` | `CmPresetResolver` 신규. 정확한 ID·버전 참조, 상속 그래프 전체 검증, 깊은 병합, 배열 교체, 입력 불변·결과 동결, 깊이·노드 수 한도 |
| `src/test/js/ui25d-stage5.test.cjs` | Stage 1 해석·거부 테스트 8건 |

## 검증

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~5 | 38건 통과, 실패 0. 기준선 30건 대비 8건 추가, 회귀 실패 0. `stage1-node.log`, `stage1-node-regression.log` |
| Chrome Stage 0~4 (기준선) | 착수 전 전 단계 종료 0. `chrome-baseline0.log`, `chrome-baseline234.log` |
| 관리자 `bootJar --offline` (`-x :now-cm:now-cm-webui:minifyJS`) | 종료 0, 추적 파일 변경 없음 |

## 결정과 제외

- 해석 모듈은 Plugin 등록과 분리해 두었다. Plugin Registry와 최종 Schema 검증은 작업 2단계에서 다룬다.
- 명시적 `null`은 해석 단계에서 유지하고, 허용 여부는 최종 Schema 검증 단계에서 판정한다.
- 실행 환경의 격리 H2 시드 계정(`test`)을 로컬 검증에만 사용했다. 자격 증명은 문서와 로그에 남기지 않았다.
- Chrome 기준선은 Windows 로컬 Chrome Headless 158로 다시 측정했다. #130의 macOS 측정치는 대체 기준으로 쓰지 않았다.
