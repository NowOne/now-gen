# #132 작업 2단계 완료 — ContentSurface와 가림 최소 계약

[GitHub #132](https://github.com/NowOne/now-msa/issues/132) · `m100` · `local/task132` · [구현계획서 v1](../../plans/2026_12/task_m100_132_impl.md). 객체 로컬 직사각형 면과 Surface Hit, 그리고 복합 가림의 최소 계약(Occlusion Zone·등급 `none`)을 구현했다.

| 변경 파일 | 내용 |
| --- | --- |
| `base/ui25d/content/cm.content.surface.js` | `CmContentSurface`(면 기하 검증·월드 경계·로컬 Hit 변환)와 `CmOcclusionZone`(영역 판정, 등급 `none` 한정) 신규 |
| `src/test/js/ui25d-stage6.test.cjs` | 면·가림 검증 3건 추가(총 8건) |

## 검증

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~6 | 54건 통과, 실패 0. 기준선 46건 대비 8건 추가, 회귀 실패 0. `stage2-node.log`, `stage2-node-regression.log` |
| Chrome Stage 0~5 기준선 | 진행 중. 병렬 Node 실행으로 Stage 0에서 CDP 응답 시간 초과 1건 발생(환경 요인), 완료 후 격리 재실행으로 기준선을 확정한다. `chrome-baseline.log` |

## 결정과 제외

- 면은 직사각형만 지원한다. Quad·Mesh·원근 투영·회전은 이번 범위 밖이다.
- 가림 등급은 `none`만 허용하고 `hide`·`fade`는 정의 단계에서 거부한다. 실제 가림 판정은 후속 작업으로 남긴다.
- 면 렌더링·입력 연결과 Chrome 면 표시 순서 검증은 작업 3단계 샘플 화면과 함께 수행한다.
