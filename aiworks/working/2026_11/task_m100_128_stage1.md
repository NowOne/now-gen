# #128 작업 1단계 완료 — Stage 2 Scene 및 Sprite 배치

- [Issue #128](https://github.com/NowOne/now-msa/issues/128), `m100`, `local/task128`, 2026-11-30.
- 관리자 전용 Stage 2 샘플 경로, 버전 고정 sprite sheet 및 서버·브라우저 검증을 추가했다. Factory·Transform·Visual에 기존 정적 image와 새 sprite를 연결했다.
- Stage 0 기본 주소와 Stage 1 정적 Scene의 기존 형태를 보존한다.

| 검증 | 결과 |
| --- | --- |
| 오프라인 Gradle 태스크 그래프, Palantir, `bootJar`, 대상 JUnit | 종료 코드 0. JUnit 7건 실패 0. minify·clean·GenTest 미실행 |
| Node 및 구문 | 종료 코드 0. Stage 1·2 대상 총 12건 실패 0 |
| 인증 Chrome 158, 1280×720, DPR 1 | 익명 302, Scene·PNG HTTP 200, Phaser 4.2.1, image 픽셀 456개·sprite 픽셀 140개, 시작 프레임 0, Canvas 종료 및 Stage 1 진입 확인 |
| 실제 로컬 CSP | `script-src 'self'; object-src 'none'`. Stage 2·Stage 1 문서 위반 0. 이전 간헐 이벤트는 Chrome Log/Audits URL이 기존 `/adm?continue`로 확인됐다. 공통 CSP는 변경하지 않았다. |

증거: `.scratch/ui25d/128/gradle-stage1.txt`, `node-stage1.txt`, `chrome-stage1-csp-confirmed.txt`, `chrome-stage1-final.txt`.
