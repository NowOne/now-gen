# #132 최종 결과 — UI25D Stage 6 고급 공간 콘텐츠·이동·가림

[GitHub #132](https://github.com/NowOne/now-msa/issues/132) · `m100` · `local/task132` · 2026-12-01. [수행계획서 v1](../../plans/2026_12/task_m100_132.md)(§7 범위 변경 승인 포함)와 [구현계획서 v1](../../plans/2026_12/task_m100_132_impl.md)에 따라 Batch 작업 1~4단계를 구현하고 로컬 검증을 마쳤다. 최종 보고 승인을 기다린다.

`/page/ui25d-test?runtime=stage6`에서 footprint Collider와 격자 A*로 장애물을 우회하고, spineboy 캐릭터가 run/walk/idle로 전환하며, 안내판 면의 로컬 입력과 표시 순서가 일치하고, 카메라 배율로 LOD 0~2가 전환되며, 뷰 밖 영상이 정지하고, Dashboard가 Plugin renderer로 실제 콘텐츠를 표시한다.

| 작업 단계 | 산출물 | 커밋 |
| --- | --- | --- |
| 1 | [footprint Collider와 격자 A* Navigation](../../working/2026_12/task_m100_132_stage1.md) | `22ca9ae0d` |
| 2 | [ContentSurface 면 계약과 Occlusion Zone 최소 계약](../../working/2026_12/task_m100_132_stage2.md) | `036c01819` |
| 3 | [Spine·LOD·Video·Dashboard와 Stage 6 샘플](../../working/2026_12/task_m100_132_stage3.md) | `3b6466ea8` |
| 4 | [Stage 0~6 통합 회귀와 성능](../../working/2026_12/task_m100_132_stage4.md) | 최종 보고 커밋 |

## 수락 기준 대비 결과

| 기준 | 결과 |
| --- | --- |
| 승인된 리소스로 Spine과 충돌 회피/경로 탐색 확인 | 달성. 공식 `spine-phaser-v4` 4.3.13(Phaser 4.2.1 peer)과 spineboy 4.2 예제 자산(라이선스 파일 동반)으로 spineboy가 렌더·애니메이션 전환하고, A* 경로 10웨이포인트로 벽을 우회해 목적지에 정확히 도착한다. |
| Surface 로컬 입력과 Canvas 표시 순서 일치 | 달성. 면 중심 클릭의 로컬 좌표(0.39, 0.40)가 기대값 0.05 이내이고, 면 콘텐츠 깊이(4)가 소유 객체(3)보다 나중에 그려진다. |
| LOD 전환과 비가시 영상 정지 확인 | 달성. 축소/기본/확대에서 LOD 0→1→2가 전환되고, 카메라 이동으로 뷰 밖 영상이 정지했다가 복귀 시 재생된다. |
| Dashboard 샘플이 실제 콘텐츠 표시 | 달성. Stage 5 Plugin(`stage5-banner`)이 "대시보드: 나우원"을 표시한다. |
| MVP 기존 Scene 회귀와 성능 기록 | 달성. Chrome Stage 0~6 전 단계 종료 0, Node 59건 통과. Stage 6 샘플에서 3회 평균 **59.9 FPS**, p95 **18.3 ms**. |

## 검증 결과

- Node Stage 1~6 **59건** 통과(기준선 46건 대비 13건 추가, 실패 0), 관리자 `bootJar --offline` 종료 0, 로컬 Chrome Stage 0~6 전 단계 종료 0. 허용 목록 밖 변경은 작업지시자가 승인한 기존 하네스 1줄 수정(`ui25d-stage3-smoke.cjs`, §7)뿐이다.
- Stage 3 Chrome 스모크의 연속 실패는 A/B 검증(#132 착수 전 JAR도 3회 동일 실패)으로 **제품 회귀가 아닌 기존 하네스 결함**임을 확정하고 승인받아 수정했다. 첫 전체 실행의 Stage 1·2 실패는 찌꺼기 프로세스 정리 후 재실행으로 해결됐다(제품 소스 무변경).
- WebM 샘플은 외부 콘텐츠 없이 로컬 Chrome MediaRecorder로 생성했다(VP9, 2.2KB). 헤드리스에서는 MediaRecorder가 프레임을 생성하지 않아 합성이 이루어지는 로컬 창에서 생성했다.
- 검증 환경은 Windows 로컬 Headless Chrome 158, 1280×720, DPR 1, 인메모리 H2, 엄격한 CSP다. §23.1 확장 부하(정적 100)는 이번 허용 파일에 부하 fixture가 없어 Stage 6 샘플 규모로 측정했고 이 한계를 기록한다. Edge·Safari·실기기·운영 환경은 범위 밖이다.

## 라이선스 기록

- `samples/vendor/spine-phaser-v4.min.js`: Spine Runtimes License(Esoteric Software). 런타임 통합은 조건 안이며 전문을 `samples/spineboy/SPINE-RUNTIMES-LICENSE.txt`로 보관한다.
- `samples/spineboy/*`: spineboy 예제 라이선스(라이선스 파일 동반 재배포 가능, 이미지 상업 사용 금지). 본 사용은 로컬 검증용이다.

**승인 요청:** 이 최종 결과보고서의 승인을 요청한다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
