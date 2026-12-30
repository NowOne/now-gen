# #132 작업 4단계 완료 — Stage 0~6 통합 회귀와 성능

[GitHub #132](https://github.com/NowOne/now-msa/issues/132) · `m100` · `local/task132` · [구현계획서 v1](../../plans/2026_12/task_m100_132_impl.md). 승인된 4개 작업 단계를 모두 마치고, 같은 빌드에서 Node·Chrome 전체 회귀·성능 측정·허용 파일 대조를 수행했다.

## 범위 변경(작업지시자 승인)

Chrome Stage 3 스모크가 연속 실패해 A/B 검증으로 원인을 확정했다. #132 착수 전 JAR로도 동일하게 실패(`chrome-ab-old-*.log` 3회)해 제품 회귀가 아니라 `ui25d-stage3-smoke.cjs`의 기존 결함(로그인 후 `_sel_cpny` 미설정)임을 확인했고, 작업지시자 승인([수행계획 §7](../../plans/2026_12/task_m100_132.md))으로 Stage 4~6 스모크와 동일한 1줄 설정을 추가해 통과시켰다.

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~6 | 59건 통과, 실패 0. 기준선 46건 대비 13건 추가. `stage4-node.log` |
| Chrome Stage 0~6 (최종) | 전 단계 종료 0. `chrome-stage4final2.log` |
| Chrome Stage 6 성능 | 3회 × 120 프레임: **59.88~59.96 FPS**, p95 **18.2~18.3 ms**, JS 힙 19.18 MB. Spine run 애니메이션·영상 재생 중 측정. `chrome-benchmark-stage6.txt` |
| 관리자 `bootJar --offline` (`-x :now-cm:now-cm-webui:minifyJS`) | 종료 0. 추적 파일·번들 변경 없음 |
| Graphify 갱신 | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0. 91911 노드·195392 엣지·5673 커뮤니티, `graph.html` 미생성. `graphify.log` |
| 허용 파일 대조 | 기준 `1cc16172e` 대비 추적 변경 23개 파일 + 승인된 범위 변경 1개(`ui25d-stage3-smoke.cjs`)이 모두 §5·§7 목록 안이다. 범위 밖 변경 0건 |

## 회귀 과정 기록

- 첫 전체 실행에서 Stage 1(로그인 리디렉션 대기)·2(깊이 fixture 클릭)가 실패했다. 디버그 실행 찌꺼기 Chrome 프로세스 15개가 자원을 점유해 타이밍 레이스가 악화된 원인으로 확인됐고, 프로세스 정리 후 동일 빌드로 전 단계가 통과했다. 제품 소스는 수정 없이 재실행으로 해결됐다.
- 성능 수치는 Windows 로컬 Headless Chrome 158, 1280×720, DPR 1, 인메모리 H2, 엄격한 CSP 조건의 비교 기록이다. §23.1의 정적 100·캐릭터 10 확장 부하는 이번 허용 파일에 부하 fixture가 없어 Stage 6 샘플 규모(정적 4·Spine 1·영상 1·면 1·Dashboard 1)로 측정했다. Edge·Safari·실기기·운영 환경은 검증 범위 밖이다.

## 남은 위험

- Stage 6 샘플은 단일 Scene이다. Scene 전환·종료에서 Spine·영상 정리는 `Scene scope` 해제로 처리했지만 전환 반복 회귀는 Stage 4~5 형태로 확장 검증하지 않았다.
- `hide`·`fade` 가림 등급, Quad/Mesh 면, 외부 Plugin 설치 경로는 이번 범위 밖이다.
