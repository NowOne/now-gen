# 피드백 — 이벤트 이력의 targetOid null 처리 도메인별 차이를 통일하지 않는다

- **일자:** 2026-12-05
- **대상:** Issue [#190](https://github.com/NowOne/now-msa/issues/190) (상위: #176 → #183)
- **출처:** 작업지시자 결정 (옵션 선택: "통일하지 않고 문서화만")

## 결정 내용

이벤트 이력(`now_share_history`)의 **대상 식별자(`target_oid`) null 처리**가 이력 기록 경로마다 다른데, 이를 **통일하지 않고 의도적 도메인 정책으로 문서화만**한다.

| 경로 | null `target_oid` 처리 |
| --- | --- |
| 공통 `DefaultEventHistoryService` (`now-inter/common-impl`) | `event.getTargetOid()` 를 그대로 사용 → null 이어도 **행 저장**(`target_oid = NULL`) |
| HR 메타 `HrGroupMetaEventListener` / `HrUserMetaEventListener` | 대상 DTO 의 `oid` 가 null 이면 **이력 저장 스킵**(기존 정책 유지) |

## 판단 근거

- `now_share_history.target_oid` 가 **nullable** 로 설계되어 있어, "식별자를 몰라도 이력 행은 남긴다"는 것이 스키마 의도에 부합한다.
- 두 경로의 차이는 버그가 아니라 도메인 정책이며, 어느 쪽으로 통일해도 **기존 동작이 바뀌거나 축적된 데이터와 어긋난다.**
  - 공통 쪽으로 통일(HR 거절 제거) → null-oid 행이 쌓이고 `target_version` 이 1 로 고정되는 상태가 확대된다.
  - HR 쪽으로 통일(공통에 null 스킵 추가) → 지금까지 저장되던 null-oid 행이 더 이상 쌓이지 않는다(동작 변경).
- 어느 쪽이든 **이력 기록량과 조회 결과가 바뀌는** 변경이므로, 필요 시 별도 결정 사항으로 다룬다.

## 반영 위치

- 매뉴얼: `docs/reference/event-history.md` §2 (경로별 필수/선택 필드 계약), §2.3 (null-oid 행의 `target_version` 고정 함정)
- 남은 후속: `target_oid` 가 null 인 행의 `target_version` 을 정상 증가시키려면 `findNextTargetVersion` JPQL 을 null-safe 로 바꿔야 한다(운영 DB 제약 변경 아님, JPQL 변경). 별도 Issue 로 다룬다.
