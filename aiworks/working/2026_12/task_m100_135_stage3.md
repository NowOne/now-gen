# #135 작업 3단계 완료 — A2UI 어댑터

[GitHub #135](https://github.com/NowOne/now-msa/issues/135) · `m100` · `local/task135` · [구현계획서 v1](../../plans/2026_12/task_m100_135_impl.md) §2 Stage 3. Batch 사전 일괄 승인에 따라 자동 진행했다.

## 구현

- `base/ui25d/ai/cm.ai.a2ui.js` — `CmA2ui`(신규, 기존 모듈 수정 0건):
  - **등록된 콘텐츠 유형만 HTML 매핑**: 프리셋 계약(`board`·`shelf`=canvas, `bubble`=dom)을 그대로 반영해 `bubble`(dom 백엔드)만 기본 변환기로 등록. canvas 백엔드를 HTML로 강제 매핑하는 시도는 거부한다.
  - **이중 방어**: 외부 문자열 `escapeHtml`(마크업 아닌 문자로 표시) + 변환기 출력 `safeMarkup`(속성 없는 최소 태그 `p·ul·li·strong·em·br`만 허용, 나머지는 이스케이프).
  - **거부 계약**: 미등록 유형·canvas 백엔드·static 외 source·빈 텍스트·200자 초과·unknown 필드를 **#134 검증 오류 형식(`{path, reason, code:'DATA_VALIDATE_ERROR'}`)의 배열**로 반환(�외 아님). 거부 시 폴백 렌더 없음, 마지막 성공 결과(`current`)는 유지.
  - **ContentWindow 연동**: `CmContentWindow.open(ref, ...)`이 등록된 동일 출처 화면 전용임을 확인하고, srcdoc·임의 URL 우회 없이 `attach(display)` 주입 계약으로 안전 HTML 결과를 전달해 **호출자가 등록 화면 연결을 소유**한다(§22 정제·origin 정책 준수, 창 구현 무변경).

테스트 확장: `ui25d-stage9.test.cjs` 3건 추가(bubble 안전 매핑·이스케이프, 미등록/canvas/api source/200자 초과/unknown 필드 거부 + 거부 시 기존 표시 보존 + 비함수 변환기 TypeError), `ui25d-stage9-smoke.cjs` fetch/DOM 모킹 성공·거부 E2E 추가.

## 검증

| 검증 | 결과 |
| --- | --- |
| `node --check` 신규/변경 3파일 | 종료 0 |
| Node stage9 단위 | 20/20 통과(기존 17건 포함, 신규 실패 0) — fixer 보고 후 별도 재검증 일치 |
| stage9 스모크 | 종료 0 |
| 기존 stage1~8 회귀 | 70/70 통과(변경 없음) |
| 기존 엔진·에디터·ContentWindow·서버 소스 | 수정 0건(git 추적 대조) |
| Gradle | NOT_RUN — 서버 소스 무관 변경. Stage 4 통합 회귀에서 전량 재실행 |

로그: `.scratch/ui25d/135/s9v3.log`, `s9smoke3.log`, `js-regress3.log`.

## 다음 단계 진입 판정(Batch §3.1.2)

사전 일괄 승인 범위 ✓ / 커밋 생성 예정 ✓ / 검증 종료 코드 0·신규 실패 0 ✓ / 허용 목록 내 ✓ / 강제 중단 조건 없음 ✓ → Stage 4(통합 회귀·샘플·최종 보고) 자동 진행.
