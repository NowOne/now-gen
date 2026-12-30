# #106 Stage 4 완료 보고서 — 전달 워커 + 실행 모듈 전달 클라이언트

> Issue: [#106](https://github.com/NowOne/now-msa/issues/106) · 마일스톤 `m100` · 브랜치 `local/task106` · 커밋 `be7151c4c`
> 승인: 사전 일괄 승인(수행계획서 v1 §4)

## 1. 결과
| 목표 | 결과 |
|---|---|
| `CmsWebhookWorker` | **완료** — `@Value` 런타임 게이트(기본 비활성), `@Scheduled(fixedDelay)`, `processDue(limit)` 위임, tenant 순회 없음, 예외 원문 미노출 |
| `HttpWebhookDeliverer` | **완료** — JDK `HttpClient` POST, 요청별 timeout, 상태 코드·본문 반환(8192 절단), 전송 실패는 예외 타입만 `errorMessage` 로 반환 |
| `application.yml` | **완료** — `now.cms.webhook.worker.{enabled,fixed-delay,limit}` 3종(`comp-oids` 없음 — 단일 스키마) |
| 테스트 | **완료** — 워커 6건(H2) + 전달 클라이언트 5건(로컬 HTTP 서버) = 11건 |

## 2. 검증
| 명령 | 종료 코드 | 결과 |
|---|---|---|
| service-default `CmsWebhookWorkerIntegrationTest` | 0 | 6건 통과 |
| webmvc-server `HttpWebhookDelivererTest` | 0 | 5건 통과 |
| 회귀(5모듈) | 0 | **442건 / 실패 0** (cmm 36 · persistence-jpa 36 · service-default 278 · graphql-controller 76 · inter-default 16) |
| spotlessCheck service-default | 0 | 통과 |
| spotlessCheck webmvc-server | 1 | **기존 파일 `FlmMediaValidatorTest.java` 의 import 순서 위반** — `380ef6533` 에서 이미 존재하는 기존 결함이며 허용 범위 밖이라 **수정하지 않음**(Batch 금지 동작: 범위 밖 자동 재포맷) |

## 3. 판단 근거
- `@ConditionalOnProperty` 대신 **`@Value` 런타임 게이트**(`CmsContentPubEventWorker` 와 동일 이유 — 모듈에 Boot 자동설정이 없다).
- 타임아웃은 `HttpRequest.timeout(...)` 으로 **요청별** 적용.
- 응답 본문 절단은 `CmsConst.Webhook.MAX_RESPONSE_BODY_LENGTH`(8192) 규칙을 서비스와 동일하게 적용.
- 전달 클라이언트는 `@Component` 로 **무조건 등록**(조건 등록 대신 반드시 조립 원칙).
- 예외 메시지에 URL·헤더가 포함될 수 있어 **예외 타입명만** 반환.

## 4. 잔여 위험
- HTTP 응답은 전체 수신 후 절단하므로 **수신 메모리 상한**은 별도 과제다(§15 질문 31번).
- `now-cms-webmvc-server` 모듈의 `spotlessCheck` 은 기존 결함 때문에 통과하지 않는다(본 작업 범위 밖).

## 5. 다음 단계
Stage 5 — 공개 계약(GraphQL) + UI 등록(자동 진행).
