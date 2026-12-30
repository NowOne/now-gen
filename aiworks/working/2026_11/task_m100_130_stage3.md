# #130 작업 3단계 완료 — 기업 안내 MVP

[GitHub #130](https://github.com/NowOne/now-msa/issues/130) · `m100` · `local/task130`. `/page/ui25d-test?runtime=stage4`에서 카메라 이동·확대와 정적 사물, 캐릭터 직선 이동, 콘텐츠 표시, 등록 조회와 회사 정보 모달을 연결했다.

- 실제 Chrome에서 Board·Shelf의 Canvas 픽셀과 Bubble DOM을 확인했다. 카메라 이동 및 캐릭터 이동 시 Anchor가 따라가며, CSS resize·DPR 2 및 줌 0.5/1/2의 같은 프레임 좌표 차이는 1 CSS px 이내였다. 최초 DPR 검증은 resize 전 Canvas와 resize 후 Anchor를 비교해 실패했으며, 작업지시자 승인 후 동일 프레임 측정으로 바로잡았다.
- 인증 REST는 `no-store`를 반환했고 별도 익명 세션은 조회할 수 없었다. 사물·Hotspot 클릭, 회사 정보 모달과 Escape 포커스 복귀, 로비 전환 및 Scene 종료 시 Canvas·Anchor 정리를 확인했다.

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~4 | 30건, 실패 0, 종료 0. |
| 오프라인 관리자 `bootJar` 및 대상 JUnit | 명령 종료 0. Java 변경이 없어 별도 작업 트리의 JUnit 13건 결과 재사용. |
| `zsh .scratch/ui25d/130/chrome-run.zsh stage3-same-frame 4` | 엄격한 로컬 CSP, 인증 Chrome Stage 4 스모크 종료 0, 미처리 오류 0. |
| `git diff --check`, 허용 파일 대조, Graphify 갱신 | 종료 0, HTML 미생성. |
| Chrome Stage 0~4 전체 패키지 회귀 및 부하 | 작업 4단계 검증으로 미실행. |

적용 Skill: `browser`, `diagnosing-bugs`, `graphify`. 증거: `.scratch/ui25d/130/stage3-*.log`.
