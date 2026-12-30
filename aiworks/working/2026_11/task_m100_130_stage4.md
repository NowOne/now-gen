# #130 작업 4단계 완료 — Chrome 회귀와 고정 부하

[GitHub #130](https://github.com/NowOne/now-msa/issues/130) · `m100` · `local/task130`. 동일한 관리자 JAR에서 인증·H2 회사 선택을 준비하고 기존 Stage 0~3 스모크와 새 Stage 4 스모크를 실행했다. macOS arm64, Headless Chrome 158, Phaser 4.2.1, 로컬 H2, CSP `script-src 'self'; object-src 'none'` 기준이다. Stage 0의 `failed` 배열은 사전 정의한 실패 주입 시나리오 3건의 복구 관측값이며 기준선과 일치했다.

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~4 | 30건, 실패 0, 종료 0. 기준선 대비 4건 추가. |
| JDK 25 오프라인 관리자 `bootJar` 및 대상 JUnit | 종료 0. 최종 패키지의 기존 실행 결과 재사용: 13건, 실패·오류·건너뜀 0. |
| Chrome Stage 0~4 | `UI25D_BENCHMARK=1 zsh .scratch/ui25d/130/chrome-run.zsh stage4-confirm 4 0 1 2 3` 종료 0. 기존 기준선 대비 신규 회귀 실패 0. |
| Graphify, `git diff --check`, 허용 파일 대조 | 종료 0. Graphify 기존 추출 경고, HTML 미생성. |

## 고정 부하

1280×720, DPR 1에서 정적 객체 100개, 이동 캐릭터 10개, Canvas 콘텐츠 30개, HTML Anchor 10개, 회사 정보 창 1개로 측정했다. 워밍업 뒤 세 차례 각각 120개 프레임 간격을 수집했다.

| 측정 | 결과 |
| --- | --- |
| FPS / p95 프레임 간격 (1~3회) | 60.00 / 16.8 ms · 60.00 / 16.8 ms · 60.00 / 16.7 ms |
| 초기 부하 준비 | 91.2 ms. 인증 완료 후 샘플 로딩, 부하 Scene 준비와 창 열기까지. |
| Scene 전환 20회 | 10.1–22.3 ms. 매 전환 직후 이전 Scene의 요청·구독·Anchor·리스너 각 0개. |
| 부하 시작 → 종료 | Texture 48→0, 요청 0→0, 구독 40→0, Anchor 10→0, 콘텐츠 프레임 리스너 1→0, 창 1→0. 소유 Canvas 및 Anchor DOM 잔여 0개. |
| Chrome 대상 전체 DOM 카운터 (부하 전 → 부하 중 → 종료 후) | 노드 7,790→10,575→3,483, JS 이벤트 리스너 797→985→368, 문서 22→28→8. 해당 탭의 다른 문서와 GC 시점도 포함된다. |

FPS는 비교 지표다. 통과는 시나리오 완주, 회귀 성공 및 자원 회수로 판정했다. Edge·Safari·실기기·운영 환경은 검증 범위 밖이다.

적용 Skill: `browser`, `graphify`, `git`. 로그: `.scratch/ui25d/130/stage4-confirm*.log`, `stage4-node.log`, `stage4-gradle.log`, `stage4-graphify.log`.
