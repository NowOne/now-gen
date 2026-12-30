# #106 Stage 1 완료 보고서 — 전달 규칙 계층 + 상태 축·제약 확인

> Issue: [#106](https://github.com/NowOne/now-msa/issues/106) · 마일스톤 `m100` · 브랜치 `local/task106` · 커밋 `ee8a07b6c`
> 승인: 사전 일괄 승인(수행계획서 v1 §4 · `approved_stages: 1-6`)

## 1. 결과
| 목표 | 결과 |
|---|---|
| `CmsWebhookGuard` 신규 | **완료** — endpoint 검증(HTTPS·길이·필수값), timeout/retry 기본값·범위, CSV 구독 정규화, 상태 전이 검증, 응답 본문 절단, 서명 헤더 구성 |
| `CmsWebhookSignature` 확인 | **합격** — 입력 `timestamp + "." + body`, `sha256=<hex>`, `MessageDigest.isEqual` 비교. 공백 secret 미서명 처리만 최소 보강(`isBlank`) |
| 엔티티 index 반영 | **완료** — `CmsWebhookEntity` 1건, `CmsWebhookEventEntity` 2건. **UNIQUE 미추가**(DBML 에 없음) |
| 테스트 3종 | **완료** — 서명 4 · 가드 8 · H2 제약 1 = 13건 |

## 2. 검증
| 명령 | 종료 코드 | 결과 |
|---|---|---|
| cmm `CmsWebhookSignatureTest` | 0 | 4건 통과 |
| service-default `CmsWebhookGuardTest` | 0 | 8건 통과 |
| persistence-jpa `CmsWebhookConstraintTest` | 0 | 1건 통과 |
| 회귀(5모듈) | 0 | **405건 / 실패 0** (기준선 392 + 신규 13) |
| spotlessCheck 3모듈 | 0 | 통과 |

## 3. 환경 이슈 (해결)
- `380ef6533` 의 modelmapper 3.2.8 이 `C:\gh2` 오프라인 캐시에 없어 컴파일 실패 → **Maven Central 경유로 1회 보강** 후 `--offline` 복귀(내부 Nexus `192.168.11.9:8888` 는 도달 불가, Central 은 가능). 수행계획서 §7.1 에 기록.

## 4. 기준선 정정
- 착수 시점 단순 XML 합산값(266)은 **오래된 결과 파일이 섞인 값**이었다. 실제 기준선은 **5모듈 명령 실행 기준 392건**(Stage 1 종료 405 − 신규 13). 수행계획서 §2.3 을 392건으로 정정.
- `:now-cms:test` 는 집계 모듈이라 **NO-SOURCE** — 회귀 명령으로 사용할 수 없다. 5모듈 명시로 대체.

## 5. 다음 단계
Stage 2 — endpoint 관리 서비스(자동 진행).
