# #106 Stage 3 완료 보고서 — 이벤트 생성·선점·전달 파이프라인

> Issue: [#106](https://github.com/NowOne/now-msa/issues/106) · 마일스톤 `m100` · 브랜치 `local/task106` · 커밋 `6e5ba7e35`
> 승인: 사전 일괄 승인(수행계획서 v1 §4)

## 1. 결과
| 목표 | 결과 |
|---|---|
| `CmsWebhookDeliverer` 포트 | **완료** — HTTP 타입 미노출, 중첩 `record Request/Result` |
| `CmsWebhookEventService` SPI | **완료** — `enqueue`/`processDue`/`claim`/`completeSuccess`/`completeFailure`/`retry`/`listByWebhook` |
| 전달 파이프라인 | **완료** — 멱등 사전 검사, row lock 선점, HMAC 서명 전달, 2xx 성공·그 외 실패 기록, 지수 백오프 재예약, 고아 `DELIVERING` 회수, 건별 격리 |
| 영속 계층 | **완료** — 선점 `@Lock(PESSIMISTIC_WRITE)`, 조회는 `SearchParam` 우선(NULL·기한 경과 분리 조회 병합) |
| 테스트 | **완료** — 단위 14 + H2/선언적 트랜잭션 통합 6 = 20건 |

## 2. 검증
| 명령 | 종료 코드 | 결과 |
|---|---|---|
| service-default 신규 2종 | 0 | 20건 통과 |
| 회귀(5모듈) | 0 | **436건 / 실패 0** (cmm 36 · persistence-jpa 36 · service-default 272 · graphql-controller 76 · inter-default 16) |
| spotlessCheck 2모듈 | 0 | 통과 |

## 3. 착수 전 계약 충돌과 결정
- **충돌**: Stage 2 가 조회 응답에서 secret 을 제거하는데, Stage 3 의 HMAC 서명에는 저장 원문이 필요했다.
- **결정(작업지시자 승인)**: `DefaultCmsWebhookEventService` 가 **`CmsWebhookRepository` 를 생성자 주입**해 **내부 전달 경로에서만** 원문을 읽는다. Stage 2 의 공개 조회 경로는 **무변경**(secret 노출 없음). `CmsWebhookRepository` 에 새 SPI 메서드는 추가하지 않았다.
- **기준선 정정**: 이전 "266건" 은 오래된 XML 합산값 → 실제 기준선 **392건**으로 정정(수행계획서 §2.3).

## 4. 구현 중 발견·수정한 결함
- **고아 회수 경계**: `DELIVERING` 회수로 `FAILED` 를 커밋한 뒤 재예약한 시각이 **배치 시작 시각보다 뒤**여서 due 판정에서 즉시 재처리될 수 있는 문제가 테스트에서 발견되었다. → **회수 완료 후 due 기준 시각을 갱신**하도록 수정.

## 5. 판단 근거
- 멱등 검사는 `PENDING`/`DELIVERING` 을 각각 `SearchParam` 조회해 합친다(OR 표현 회피).
- 실패를 **독립 커밋**한 뒤 `delayMillis(retryCount+1)` 로 재예약(`FAILED→PENDING` 허용 전이만 사용).
- `processDue` 는 `Propagation.NOT_SUPPORTED` + **자기 프록시 경유**로 선점·완료·예약을 각각 독립 트랜잭션 처리한다. **HTTP 호출 중에는 DB 잠금을 유지하지 않는다.**
- 포트 부재·웹훅 없음/비활성·payload 누락은 모두 `FAILED` 기록.

## 6. 남은 위험
DB UNIQUE 없는 동시 enqueue 경쟁(§15 질문 26번)·외부 전달 직후 프로세스 중단 시 재전달 가능성. H2 결과는 운영 DB 잠금 보장이 아니다.

## 7. 다음 단계
Stage 4 — 전달 워커 + 실행 모듈 전달 클라이언트(자동 진행).
