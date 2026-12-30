# #127 작업 2단계 완료 — 검증된 정적 Scene Runtime

- [Issue #127](https://github.com/NowOne/now-msa/issues/127), `m100`, `local/task127`. 2026-11-30 실행.
- 기존 `/page/ui25d-test`는 Stage 0 fixture를 유지한다. `?runtime=stage1`에서만 일반 Script로 Stage 1을 시작한다.
- 관리자 서버의 Resolved Definition을 별도로 확인하고 재귀적으로 동결한다. 잘못된 정의에서는 Phaser를 만들지 않는다. 기존 Phaser WebJar로 등각 투영, Camera, 레이어, 정적 이미지 Object를 렌더링하고 종료 버튼에서 자원을 해제한다.

| 검증 | 결과 |
| --- | --- |
| JDK 25 오프라인 관리자 `bootJar`, JS `node --check` | 종료 코드 0 |
| Node 단위 테스트 | 5건 통과·실패 0. 불변성, 누락·중복·등록 참조 거부, Runtime 생성 전 거부, 좌표 왕복 343개, Scope 역순 정리 |
| 인증된 Chrome CDP, 데스크톱 1280×720 | `640×360` Canvas에서 샘플 SVG의 지정 색상 픽셀 1,160개. 종료 후 Canvas 제거·상태 표시, 기본 주소에서 Stage 0 진입 보존 |

첫 Node 실행의 오류는 테스트에서 존재하지 않는 `global.location`을 `mock.property`로 바꾼 것이었다. 승인 후 테스트 전역의 초기화만 고쳐 재검증했다. 로그: `.scratch/ui25d/127/gradle-stage2.txt`, `node-stage2-retry.txt`, `chrome-stage2.txt`.
