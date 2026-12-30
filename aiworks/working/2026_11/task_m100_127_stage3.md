# #127 작업 3단계 완료 — Scene 전환·취소·공유 Asset 회수

- [Issue #127](https://github.com/NowOne/now-msa/issues/127), `m100`, `local/task127`. 2026-11-30 실행.
- Scene 준비와 활성 참조 교체를 분리했다. 앱 종료 신호를 참조 교체 직전 확인하며 준비·활성 실패 시 후보를 비활성화하고 기존 Scene을 복원한다. 이미 전환 중인 요청은 무시한다.
- Scope가 준비 시간 초과와 종료 취소를 구분한다. 공유 Asset 로딩의 소비자 취소를 분리하고, 마지막 lease 또는 취소 후 늦게 완료된 Texture를 회수한다. 취소 후 Phaser가 늦게 생성한 Scene도 입력을 점유하지 않는다.

| 검증 | 결과 |
| --- | --- |
| JDK 25 오프라인 `bootJar`와 JS 구문 | 종료 코드 0 |
| Node 단위 테스트 | 9건 통과. 준비·활성 실패 복원, 중복 요청, 앱 종료 후 늦은 처리, 취소·공유 로딩, timeout 및 늦은 Phaser `create` 포함 |
| 실제 Chrome CDP, 관리자 인증 경로 | Scene 교체 **20회**, 중복 무시, 내부 활성 참조 및 이전 Scene 제거 확인. 마지막 종료 후 Texture 없음, 대상 로더 리스너 0, 활성 Scene 없음, Canvas 제거 |

기존 Stage 0 페이지도 접근 가능함을 확인했다. 실패 주입은 Node에서 결정적으로 실행했다. 전체 서버 통합과 별도 Stage 0 smoke는 작업 4단계에서 종합 확인한다. 로그: `.scratch/ui25d/127/node-stage3.txt`, `gradle-stage3.txt`, `chrome-stage3.txt`.
