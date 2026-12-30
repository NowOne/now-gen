# #127 작업 4단계 완료 — 관리자 서버 배포·CSP·회귀

- [Issue #127](https://github.com/NowOne/now-msa/issues/127), `m100`, `local/task127`. 2026-11-30 실행.
- 관리자 서버 JDK 25·오프라인 `bootJar` 및 대상 JUnit 5건(실패 0), Node 9건(실패 0) 통과.
- Windows 11에서 Chrome Headless `158.0.8127.38` 및 Microsoft Edge Headless `158.0.4370.45`로 각각 인증·공급·SVG 렌더링·Scene 전환 20회·종료 및 Stage 0 진입을 확인했다.
- 데스크톱 최소 1280×720 및 권장 1920×1080, 360px 모바일 에뮬레이션(DPR 2)에서 Canvas와 종료 버튼을 확인했다. 실제 응답의 `script-src 'self'; object-src 'none'` 아래 두 브라우저 모두 예기치 않은 CSP 위반·미처리 JS 예외 0건이었다.
- Chrome 기존 Stage 0 smoke: 좌표 6조합, Scene 전환 및 정리 20회, CSS 폭 변경과 입력 소비, 측정 절차 회귀 통과.
- 미실행: Safari 17+/macOS Ventura+, 실제 iOS·Android, Chrome/Edge 지원 기간 내 다른 버전과 운영 환경. 모바일 에뮬레이션은 실제 기기 및 승인 업무의 증거가 아니다.

증거: `.scratch/ui25d/127/gradle-stage4.txt`, `node-stage4.txt`, `chrome-stage4.txt`, `chrome-stage4-edge.txt`, `chrome-stage0-regression.txt`.
