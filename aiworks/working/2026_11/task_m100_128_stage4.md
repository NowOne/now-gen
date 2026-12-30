# #128 작업 4단계 완료 — 배포와 브라우저 회귀

- [Issue #128](https://github.com/NowOne/now-msa/issues/128), `m100`, `local/task128`. 2026-11-30 실행.
- JDK 25 오프라인 관리자 `bootJar`, JUnit 7건(실패 0), Node Stage 1·2 총 19건(실패 0) 통과.
- Windows 11과 실제 localhost 관리자 서버에서 Chrome Headless 158.0.8127.38 및 Edge Headless 158.0.4370.45로 Stage 2 smoke를 확인했다. 1280×720, DPR 1, Phaser 4.2.1. 실제 문서의 `script-src 'self'; object-src 'none'`에서 Stage 2 예기치 않은 CSP 위반·JS 예외 0.
- 기존 Chrome Stage 0 smoke의 좌표 6조합과 Scene 전환 20회, Chrome Stage 1 smoke의 인증·SVG·전환 20회와 1920px·360px 확인을 그대로 통과했다.
- 기존 `/adm?continue`에서 간헐적으로 차단되는 인라인 스크립트는 URL과 프레임으로 구분됐다. 공통 관리자 페이지 및 CSP 설정을 변경하지 않았다.
- Safari·실제 iOS·Android·Chrome/Edge 지원 기간 내 다른 버전과 운영 환경은 별도 검증 사항이다.

증거: `.scratch/ui25d/128/gradle-stage4.txt`, `node-stage4.txt`, `chrome-stage3-final.txt`(동일 소스·스크립트의 Chrome 전체 증거), `chrome-stage4-edge.txt`, `chrome-stage4-stage0-regression.txt`, `chrome-stage4-stage1-regression.txt`.
