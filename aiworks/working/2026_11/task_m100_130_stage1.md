# #130 작업 1단계 완료 — 콘텐츠 정의와 샘플 공급

[GitHub #130](https://github.com/NowOne/now-msa/issues/130) · `m100` · `local/task130` · 2026-11-30. [수행계획 v1](../../plans/2026_11/task_m100_130.md)과 [구현계획 v1](../../plans/2026_11/task_m100_130_impl.md)의 Batch 범위.

- Stage 4에서만 `stage4-home`과 `stage4-lobby`를 공급하고 `contents`를 허용한다. Board·Shelf·Bubble 조합, Source·에셋·Anchor 참조, Stage 간 전환 및 ID 중복을 서버와 브라우저에서 확인한다.
- 승인된 로컬 검증 실행기에서 로그인 핸들러 등록을 기다리고, 인증 뒤 격리된 H2 회사 fixture를 동일 출처 세션에 선택한다. 기준 패키지의 Chrome Stage 0~3 스모크는 기존 단언을 유지한 채 모두 통과했다. 최초 새 프로필에서의 회사 미선택 예외는 검증 준비 문제로 기록한다.

| 검증 | 결과 |
| --- | --- |
| 기준 패키지 + Chrome Stage 0~3 | 로컬 실행기 준비 후 각각 종료 0. `.scratch/ui25d/130/baseline-fixture-chrome*.log`. |
| Node Stage 1~4 | 28건 통과, 실패 0, 기준선 26건. |
| 오프라인 관리자 `bootJar` + 대상 JUnit | 12건 통과, 실패 0, 기준선 10건. |
| 파일 제한 Palantir 포맷, `git diff --check`, 허용 파일 확인 | 통과. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 종료 0. 일반 추출 경고, HTML 미생성. |
| Stage 4 렌더링과 실브라우저 통합 | 후속 단계 검증이며 이번 미실행. |

적용 Skill: `tdd`, `java-coding-standards`, `graphify`, `browser`. 로그: `.scratch/ui25d/130/`. 롤백 단위는 이 단계의 커밋이다.
