# #129 작업 2단계 완료 — Action·Scope·Scene 전환

[GitHub #129](https://github.com/NowOne/now-msa/issues/129) · `m100` · `local/task129` · 2026-11-30. [수행계획 v1](../../plans/2026_11/task_m100_129.md) §4·§5의 Batch 범위.

- Scene·대상 AbortSignal을 순차 실행과 채널에 연결했다. 중복 클릭을 무시하고, 대상 제거와 채널 교체 시 대기 및 지연 작업을 취소한다. `wait:false` 작업은 Action이 반환된 뒤에도 실제 작업의 소유권을 유지한다.
- 기존 Motion·Animation의 프레임 경로를 사용해 이동·방향·명시적 애니메이션 Action을 연결했다. Scene EventBus는 동기·비동기 파생 실행에 동일한 루트 예산을 전달한다.
- App과 Scene 관리자에서 전환 준비·Commit·정리를 구분했다. Commit 전에 실패하거나 취소하면 기존 Scene을 유지하며, Commit 후에는 기존 Scope 취소나 해제 오류로 성공이 뒤집히지 않는다.

| 검증 | 결과 |
| --- | --- |
| `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage{1,2,3}.test.cjs` | 종료 0, 직전 21건 → 25건, 기존 기준선 19건 포함. 신규·회귀 실패 0. |
| JDK 25 오프라인 관리자 `bootJar` + 대상 `Ui25dApiControllerTest` | 종료 0, 9건, 실패 0. |
| 파일 제한 Palantir 포맷·`git diff --check`·수행계획서 §5 | 통과. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 종료 0; 기존 파서 경고, HTML 미생성. |
| 인증 브라우저 | 미실행. 작업 3~4단계의 창·인가 및 실제 입력 통합 검증에서 수행. |

적용 Skill: `tdd`(대기·중복·이벤트·전환 회귀), `codebase-design`(실행·채널 계약), `java-coding-standards`(서버 정의 검증). 로그: `.scratch/ui25d/129/`. 롤백 단위는 이 단계의 커밋이다.
