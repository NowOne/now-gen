# #126 작업 4단계 완료 — 성능 측정 절차와 검증 판정

- Issue [#126](https://github.com/NowOne/now-msa/issues/126), `m100`, `local/task126`. 실제 로컬 now-msa 배포 경로에서 Stage 0 검증용 화면을 사용했다.
- Chrome Headless 158.0.8127.38, Windows 11 Pro 10.0.26100, 뷰포트 960×640 CSS px, DPR 2, Canvas 640×360, 확대율 1. 격자·정적 사물·이동 캐릭터·Anchor가 있는 동일 fixture에서 Scene 검증 직후 `requestAnimationFrame` 간격을 수집했다.
- 1회 관측: **120개 간격 / 2001.8ms / 59.95 FPS / p95 16.9ms**. CDP JavaScript 힙은 20,880,108 → 17,851,696바이트, 문서 15·노드 2,379·이벤트 리스너 478은 측정 전후 동일했다. GC와 브라우저 환경에 영향을 받으므로 성능 보장이나 누수 부재의 근거로 사용하지 않는다.
- 동일 실행의 좌표·입력 6조합, Scene 전환 20회, 실패·취소 3종, 의도적 timeout·자원 회수도 통과했다. 페이지 응답 CSP `script-src 'self'; object-src 'none'`을 확인했다.
- `node --check` 및 Chrome CDP 검증 종료 코드 0. 실제 브라우저 로그는 `.scratch/ui25d/126/chrome-stage4.txt`. F01~F24의 근거와 후속 검증은 [최종 결과보고서](../../report/2026_11/task_m100_126_report.md)에 기록했다.
