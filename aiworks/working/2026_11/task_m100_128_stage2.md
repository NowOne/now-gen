# #128 작업 2단계 완료 — 논리 이동·방향·walk/idle

- [Issue #128](https://github.com/NowOne/now-msa/issues/128), `m100`, `local/task128`, 2026-11-30.
- `CmMotion`은 논리 좌표를 직선 또는 명시 waypoint 순서로 갱신하고, 이전 경로가 가진 명령 토큰을 교체한다. delta는 최대 100ms, 속도는 논리 단위/초이며 바닥 이동이 높이를 바꾸지 않는다.
- `CmDirection`은 논리 축 4방향 및 X축 우선 동률을 사용한다. Phaser Scene update에서 `CmAnimation`이 캐릭터별 방향 프레임을 갱신한다. Stage 2 페이지에 직선·경로·정지 제어를 추가했다.

| 검증 | 결과 |
| --- | --- |
| 오프라인 `bootJar` 및 JS 구문 | 종료 코드 0 |
| Node Stage 1·2 | 16건 통과. 다른 프레임 분할, 남은 distance 예산, 중복 waypoint, 범위 및 방향별 walk/idle 확인 |
| 실제 인증 Chrome | 동쪽 걷기 프레임 4, 직선 도착 `(1.5,2)`에서 idle, 세 waypoint 후 `(1,2,0)`·북쪽 idle 프레임 9 확인. Stage 2 CSP 위반 0 및 Stage 1 진입 보존 |

증거: `.scratch/ui25d/128/gradle-stage2.txt`, `node-stage2.txt`, `chrome-stage2.txt`. WORLD 정렬 및 표시·선택 순서 정합은 다음 작업에서 확인한다.
