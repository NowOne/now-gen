# #130 최종 결과 — UI25D Stage 4 공간 콘텐츠와 기업 홈페이지 MVP

[GitHub #130](https://github.com/NowOne/now-msa/issues/130) · `m100` · `local/task130` · 2026-11-30. [수행계획서](../../plans/2026_11/task_m100_130.md)와 [구현계획서](../../plans/2026_11/task_m100_130_impl.md)에 따라 Batch 작업 1~4단계 구현과 로컬 검증을 완료했다. 최종 보고 승인을 기다린다.

`/page/ui25d-test?runtime=stage4`에서 기업 안내 홈과 로비를 전환할 수 있다. Canvas의 Board·Shelf와 캐릭터를 따라가는 DOM Bubble을 추가하고, 카메라 이동·줌, 직선 이동, 클릭, 등록 REST 조회 및 기존 읽기 전용 회사 정보 창을 연결했다. 콘텐츠 조회에는 Scene 단위의 진행 중 요청 병합과 종료 정리를 적용했다.

| 작업 단계 | 산출물 | 커밋 |
| --- | --- | --- |
| 1 | [콘텐츠 정의, 서버 샘플 및 조합 검증](../../working/2026_11/task_m100_130_stage1.md) | `61daf25e5` |
| 2 | [콘텐츠 표현, 조회 및 Scene 생명주기](../../working/2026_11/task_m100_130_stage2.md) | `1f5170906` |
| 3 | [기업 안내 MVP 및 Anchor 좌표 검증](../../working/2026_11/task_m100_130_stage3.md) | `bf3e9cd1d` |
| 4 | [Chrome 회귀 및 고정 부하](../../working/2026_11/task_m100_130_stage4.md) | `3d1298163` |

## 검증 결과

- Node Stage 1~4 **30건**, 관리자 `Ui25dApiControllerTest` **13건**, 오프라인 `bootJar`, 엄격한 로컬 CSP의 Chrome Stage 0~4 및 Graphify 갱신이 통과했다. 승인 범위 29개 파일에 최종 보고서가 포함된다.
- 고정 부하에서 120 프레임 간격을 3회 측정했다. 세 차례 모두 **60.00 FPS**, p95 **16.7–16.8 ms**였다. Scene 전환 20회는 **10.1–22.3 ms**였고, 전환 후 이전 Scene의 콘텐츠 리소스와 종료 후 Texture·소유 DOM·창 잔여는 0이었다.
- 최초 Chrome 기준선은 로그인 시점과 회사 선택 준비를 보완해 통과했다. Anchor 좌표 검증은 작업지시자 승인 후 Canvas와 DOM을 같은 프레임에 측정해 **1 CSS px** 이내로 통과했다. 원래 작업 트리의 `dist` 변경 5개는 보존하고 별도 작업 트리에서 구현과 검증을 마쳤다.
- 성능 수치는 해당 로컬 Chrome의 비교 지표다. Edge·Safari·실기기·운영 환경은 검증 범위에 포함되지 않았다.

**승인 요청:** 이 최종 결과보고서의 승인을 요청한다. 통합·push와 Issue 종료는 별도 승인 대상이다.
