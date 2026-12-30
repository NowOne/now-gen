# #135 작업 2단계 완료 — AI NPC 추론 호출 계약

[GitHub #135](https://github.com/NowOne/now-msa/issues/135) · `m100` · `local/task135` · [구현계획서 v1](../../plans/2026_12/task_m100_135_impl.md) §2 Stage 2. Batch 사전 일괄 승인에 따라 자동 진행했다.

## 구현

- `base/ui25d/ai/cm.ai.npc.js` — `CmAiNpc`(신규, 기존 모듈 수정 0건):
  - 문서의 `events.click` requestApi 액션(Stage 1 add-behavior 결과)에서 `ref`·`params`를 추출해 **기존 `CmApiRegistry.query(ref, params, signal)`에 그대로 위임**. 임의 URL·직접 fetch 금지, `Ui25dApiController`·`cm.api.registry.js` 무변경.
  - 상태 머진 `idle → calling → responding | aborted | failed → idle`. 각 전이 주석 명시, 종료 전이 직후 idle 복귀·재시도 없음.
  - 중복 트리거 차단(`_running`), AbortSignal 취소 전파, **취소 후 늦은 응답 미반영**(Promise.race + 재확인), 미등록 ref·잘못된 파라미터·timeout은 Registry 계약의 오류를 그대로 노출하고 idle 복귀.
  - **일반 실행 경로**: requestApi 액션이 없는 객체/문서는 `ignored` 반환만 하고 Registry에 접근하지 않는다 — 매 프레임 호출 금지(§23) 구조적 보장.
  - 성공 시 조회 결과를 NPC 응답 `{objectId, reply}`로 매핑.

테스트 확장: `ui25d-stage9.test.cjs` NPC 6건 추가(성공·미등록 오류·취소·늦은 응답 무시·중복 차단·**behavior 없는 Scene에서 query 호출 0건 증명**·문서 액션 해석), `ui25d-stage9-smoke.cjs` 실 Registry + fetch 모킹 통합 경로.

## 검증

| 검증 | 결과 |
| --- | --- |
| `node --check` 변경 3파일 | 종료 0 |
| Node stage9 단위 | 17/17 통과(Stage 1의 11건 포함, 신규 실패 0) — fixer 보고 후 별도 재검증 일치 |
| stage9 스모크 | 종료 0 |
| 기존 stage1~8 회귀 | 70/70 통과(변경 없음) |
| 기존 엔진·에디터·Registry·서버 소스 | 수정 0건(git 추적 대조) |
| Gradle | NOT_RUN — 이번 Stage는 서버 소스·Gradle 모듈 무관 변경이라 Node 검증으로 게이트 판정(구현계획 §3 Stage별 기준). Stage 4 통합 회귀에서 전량 재실행 |

로그: `.scratch/ui25d/135/s9v2.log`, `s9smoke2.log`, `js-regress2.log`.

## 다음 단계 진입 판정(Batch §3.1.2)

사전 일괄 승인 범위 ✓ / 커밋 생성 예정 ✓ / 검증 종료 코드 0·신규 실패 0·기준선 초과 실패 0 ✓ / 허용 목록 내 ✓ / 강제 중단 조건 없음 ✓ → Stage 3(A2UI 어댑터) 자동 진행.
