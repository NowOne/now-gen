# #126 작업 3단계 완료 — Scene 전환과 자원 정리

- Issue [#126](https://github.com/NowOne/now-msa/issues/126), `m100`, `local/task126`. 운영 Runtime은 추가하지 않았다.
- 기존 검증 페이지의 Phaser Game에서 실제 Scene을 생성·전환·정지·제거했다. 각 Scene에 이벤트 리스너, Phaser 타이머, HTML 버튼, 공유 Texture lease를 연결했다.
- 준비·활성 실패 및 취소를 fixture에서 주입해 이전 Scene의 화면 표시·포커스·입력을 확인했다. 취소는 전환 전의 제어 모델을 검증했으며 실제 네트워크 요청 중단을 포함하지 않는다.

| 검사 | 결과 |
| --- | --- |
| JDK 25 오프라인 `bootJar`, 두 JS의 `node --check` | 종료 코드 0 |
| Chrome 158 Headless, DPR 1/2 좌표·입력 회귀 | 6개 조합 통과 |
| Scene 전환·이전 Scene 정리 | 20회 통과. 후보/기존 Scene이 공유 Texture를 함께 사용하고 활성 입력 Scene 최대 1개 |
| 준비 실패·활성 실패·취소 | 3건 모두 이전 Scene의 표시, 입력, 포커스, Texture 유지 |
| deadline 및 종료 잔존 | 의도적 timeout 1회 별도 판정 후 지연 종료 완료. 소유 리스너·타이머·DOM·lease 0, 공유 Texture 제거, 최초 포커스 복원 |

증거: `.scratch/ui25d/126/gradle-bootjar-stage3.txt`, `.scratch/ui25d/126/chrome-stage3.txt`. 이 결과는 최소 fixture의 검증이며 운영 Scope, 앱 종료 경쟁, 장시간 메모리 누수 시험을 대체하지 않는다.
