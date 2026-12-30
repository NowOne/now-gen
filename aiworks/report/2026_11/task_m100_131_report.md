# #131 최종 결과 — UI25D Stage 5 Preset·Plugin 확장 계약 고도화

[GitHub #131](https://github.com/NowOne/now-msa/issues/131) · `m100` · `local/task131` · 2026-12-01. [수행계획서 v1](../../plans/2026_11/task_m100_131.md)와 [구현계획서 v1](../../plans/2026_11/task_m100_131_impl.md)에 따라 Batch 작업 1~4단계를 구현하고 로컬 검증을 마쳤다. 최종 보고 승인을 기다린다.

`/page/ui25d-test?runtime=stage5`에서 엔진 변경 없이 등록된 Plugin과 Preset 조합으로 페이지를 구성했다. 신뢰된 배포 스크립트(`samples/stage5-renderer.js`)가 `stage5-banner` 1.0 Plugin을 등록하고 등록을 마감했고, 고정 구성 파일(`samples/stage5-scene.json`)은 같은 Plugin을 쓰는 두 구성을 Preset·덮어쓰기로 정의한다. 구성 A는 `fontSize 10 · #405060`, 구성 B는 `fontSize 14 · #203040 · "B · "`로 그려진다.

| 작업 단계 | 산출물 | 커밋 |
| --- | --- | --- |
| 1 | [버전 고정 Preset 해석과 거부 계약](../../working/2026_11/task_m100_131_stage1.md) | `03515a6ae` |
| 2 | [Plugin 등록 마감과 지원 Schema](../../working/2026_11/task_m100_131_stage2.md) | `a07b54f50` |
| 3 | [Plugin 렌더링 확장 지점과 Stage 5 샘플 구성](../../working/2026_11/task_m100_131_stage3.md) | `9ed5958b6` |
| 4 | [Stage 1~5 통합 회귀와 최종 정리](../../working/2026_11/task_m100_131_stage4.md) | 최종 보고 커밋 |

## 수락 기준 대비 결과

| 기준 | 결과 |
| --- | --- |
| 엔진 변경 없이 등록된 Plugin과 Preset 조합으로 새 페이지 구성 | 달성. 확장 지점은 WORLD 표시 지점 한 곳이고, Stage 5 페이지는 스크립트·JSON 조합만으로 두 구성을 만든다. |
| 버전이 고정된 구성의 해석 결과가 재현됨 | 달성. Preset 해석은 Framework Default → Base → Custom → 덮어쓰기 순서로 고정되고, 결과는 동결된 독립 값이다. 같은 ID의 다른 버전은 격리되고 최신 폴백이 없다. |
| 순환·미등록 참조, 중복 등록, 미지원 설정, 임의 스크립트 참조 거부 | 달성. 사용하지 않는 Preset의 순환까지 검증하고, 미등록·버전 불일치 참조, 등록 마감 뒤 등록, Schema 위반, 미지원 표시 조합, JSON의 스크립트·함수·경로 속성을 실행 전에 거부한다. 거부 경로에서 factory 호출은 0건이다. |

## 검증 결과

- Node Stage 1~5 **46건** 통과(기준선 30건 대비 16건 추가, 실패 0), 관리자 `bootJar --offline` 종료 0, 로컬 Chrome Stage 0~5 전 단계 종료 0이다. 변경 15개 파일이 모두 수행계획 §5 허용 목록 안이다.
- Stage 5 브라우저 검증에서 같은 Plugin이 두 구성에서 다른 결과를 만들고, 전환 후 이전 구성 픽셀은 0건이며, 브라우저 오류·CSP 위반은 0건이었다. 등록 마감 뒤 Plugin 추가 등록은 거부된다.
- 검증 환경은 Windows 로컬 Headless Chrome 158, 1280×720, DPR 1, 인메모리 H2, 엄격한 CSP(`script-src 'self'; object-src 'none'`)다. Edge·Safari·실기기·운영 환경과 CMS 발행 경로는 검증 범위 밖이다. 성능 수치는 측정하지 않았다.

**승인 요청:** 이 최종 결과보고서의 승인을 요청한다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
