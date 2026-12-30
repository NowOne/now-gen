# #132 작업 1단계 완료 — Collider와 격자 A* Navigation

[GitHub #132](https://github.com/NowOne/now-msa/issues/132) · `m100` · `local/task132` · [구현계획서 v1](../../plans/2026_12/task_m100_132_impl.md). 객체 footprint 기반 장애 격자와 저장소 내부 격자 A* 경로 탐색을 독립 모듈로 구현하고 Node로 검증했다.

| 변경 파일 | 내용 |
| --- | --- |
| `base/ui25d/object/cm.collider.js` | `CmColliderGrid` 신규. footprint(객체 중심 직사각형, 반개구간)로 장애 셀 표시, 영역·좌표·크기 검증 |
| `base/ui25d/motion/cm.navigation.js` | `CmNavigation` 신규. 4방향 격자 A*, 실행 한도, 도달 불가·장애물·영역 밖 명시적 거부, 마지막 지점은 요청 좌표 그대로 반환 |
| `src/test/js/ui25d-stage6.test.cjs` | Stage 1 검증 5건 |

## 검증

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~6 | 51건 통과, 실패 0. 기준선 46건 대비 5건 추가, 회귀 실패 0. `stage1-node.log`, `stage1-node-regression.log` |
| Node 기준선(수정 전) | Stage 1~5 46건 통과. `baseline-node.log` |
| Chrome Stage 0~5 기준선 | 진행 중(소스 변경이 없는 기존 JAR 기준). `chrome-baseline.log` |

## 결정과 제외

- A*는 4방향만 사용한다. 대각선 이동은 두 장애물 사이 통과 판정이 모호해 제외했다.
- footprint는 `[min, max)` 반개구간으로 취급해 경계 셀 이중 표시를 막았다.
- Navigation 결과는 기존 Motion의 waypoint 체인으로 실행한다. 런타임 연결·샘플 화면은 작업 3단계에서 다룬다.
