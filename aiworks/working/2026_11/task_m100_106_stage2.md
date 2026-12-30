# #106 Stage 2 완료 보고서 — endpoint 관리 서비스

> Issue: [#106](https://github.com/NowOne/now-msa/issues/106) · 마일스톤 `m100` · 브랜치 `local/task106` · 커밋 `8f8c3890d`
> 승인: 사전 일괄 승인(수행계획서 v1 §4)

## 1. 결과
| 목표 | 결과 |
|---|---|
| `CmsWebhookService` SPI 확장 | **완료** — `disable(oid)` · `enable(oid)` · `listByEventType(eventType)` |
| `DefaultCmsWebhookService` 규칙 구현 | **완료** — HTTPS·길이·필수값 검증, 구독 CSV 정규화, timeout/retry 기본값과 범위, null 부분 수정 보존(secret 포함), 논리 삭제(`DELETED` 마킹으로 FK 보존), 상태 전환 |
| 보안 | **완료** — 조회·저장 응답 DTO **전부에서 `webhookSecret` 제외**(저장 경로에서만 사용) |
| 테스트 | **완료** — `DefaultCmsWebhookServiceTest` 11건 |

## 2. 검증
| 명령 | 종료 코드 | 결과 |
|---|---|---|
| service-default `DefaultCmsWebhookServiceTest` | 0 | 11건 통과 |
| 회귀(5모듈) | 0 | **416건 / 실패 0** (cmm 36 · persistence-jpa 36 · service-default 252 · graphql-controller 76 · inter-default 16) |
| spotlessCheck 2모듈 | 0 | 통과 |

## 3. 판단 근거
- 어댑터 `remove` 가 물리 삭제 경로로 위임함을 확인 → 서비스는 `super.edit` 로 `DELETED` 마킹(전달 이력 FK 보존).
- `listByEventType` 은 `SearchParam(itemStatus=ENABLED)` 조회 후 **서비스 계층에서 CSV 토큰을 trim·대소문자 무시로 판정**(파생 쿼리 미생성, AGENTS.md 규칙 7). 빈 구독은 전체 구독.
- secret 은 **저장 원문 유지 + 반환 시 복사본에서 null 처리**. `get`/`getFirst`/`list`/`listWithPage` 및 변경 응답과 발행 이벤트에도 동일 적용.

## 4. 다음 단계
Stage 3 — 이벤트 생성·선점·전달 파이프라인(자동 진행).
