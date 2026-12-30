# #129 작업 1단계 완료 — 입력·Hotspot·Scene 공급

[GitHub #129](https://github.com/NowOne/now-msa/issues/129) · `m100` · `local/task129` · 2026-11-30. [수행계획 v1](../../plans/2026_11/task_m100_129.md)과 [구현계획 v1](../../plans/2026_11/task_m100_129_impl.md)의 Batch 사전 승인 범위다.

- `?runtime=stage3`에서 고정된 서버 Scene 두 개 중 하나를 조회할 수 있다. Stage 3 전용 Hotspot·Behavior 검증을 추가했고 Stage 1·2의 기존 JSON 형식은 유지한다.
- Phaser의 WORLD 표시 순서와 hit 결과를 사용한다. 포인터 취소·8px 이상 이동·멀티터치·대상이 달라진 종료에서는 선택을 발행하지 않는다. Phaser 4.2.1 소스에서 입력 이벤트의 상위 hit 전달과 기본 포인터 수를 확인하고 Stage 3 입력에는 두 개의 터치 포인터를 설정했다.
- Skill Router에서 선택한 `tdd`로 입력 및 정의 동작을 검증했고 `java-coding-standards`에 맞춰 변경된 Java 세 파일에만 Palantir 포맷을 적용했다. 실행·창 연동의 검증은 해당 단계에서 수행한다.

| 검증 | 결과 |
| --- | --- |
| `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage{1,2,3}.test.cjs` | 종료 0, 기준선 19건 → 21건, 실패 0. |
| JDK 25 오프라인 관리자 `bootJar` + `test --tests '*Ui25dApiControllerTest'`, `minifyJS` 제외 | 종료 0, 기준선 JUnit 7건 → 9건, 실패 0. |
| 대상 파일 Palantir 포맷, `git diff --check`, 수행계획서 §5 범위 대조 | 통과. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 종료 0, HTML 미생성. SQL 파서 및 일부 기존 파일 추출 경고. |
| 인증 브라우저·실제 터치 | 미실행. 계획에 따라 후속 단계에서 통합 확인. |

검증 로그는 `.scratch/ui25d/129/`에 보관한다. 이 단계의 커밋이 롤백 단위다.
