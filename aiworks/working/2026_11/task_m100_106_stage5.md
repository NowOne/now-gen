# #106 Stage 5 완료 보고서 — 공개 계약(GraphQL) + UI 등록 + secret 노출 제거

> Issue: [#106](https://github.com/NowOne/now-msa/issues/106) · 마일스톤 `m100` · 브랜치 `local/task106` · 커밋 `0daa32f4d`
> 승인: 사전 일괄 승인(수행계획서 v1 §4)

## 1. 결과
| 목표 | 결과 |
|---|---|
| GraphQL 서비스·컨트롤러 | **완료** — `disable`/`enable`/`retry`/`listByWebhook` 매핑(tenant 주입 없음) |
| SDL | **완료** — 위 operation 4종 추가, **출력 타입 `CmsWebhook` 에서 `webhookSecret` 제거**(입력 타입은 유지) |
| WebUI | **완료** — operation 등록, props·화면 정의에서 secret 노출 제거. **`dist/` 무변경** |
| 테스트 | **완료** — 컨트롤러 테스트 2종 8건 |

## 2. 검증
| 명령 | 종료 코드 | 결과 |
|---|---|---|
| graphql-service-default-controller 신규 2종 | 0 | 8건 통과 |
| 회귀(5모듈) | 0 | **450건 / 실패 0** (cmm 36 · persistence-jpa 36 · service-default 278 · graphql-controller 84 · inter-default 16) |
| **관리자 서버 `CmsGraphqlSchemaTest`** (minify 5종 제외) | **0** | **4/4 전부 통과** |
| spotlessCheck 3모듈 | 0 | 통과 |

### 관리자 서버 테스트 상세 — baseline 잔존 실패 해소
| 테스트 | 결과 |
|---|---|
| `cmsSchema_shouldAssembleFromPerEntityFiles` | PASSED |
| `webuiQueries_shouldValidateAgainstCmsSchema` | PASSED (secret 제거 후 UI props 와 SDL 출력 타입 일치) |
| `cmsSchema_shouldDeclareRootEntries` | PASSED |
| `cmsSchema_shouldDeclareContentDomainOperations` | **PASSED — `retry` operation 부재로 인한 잔존 실패가 해소** |

- `dist/` 재생성 없음(`git status` 로 무변경 확인).

## 3. 환경 이슈 (해결)
- 관리자 서버 컴파일이 `org.webjars:AdminLTE:4.10.1` 오프라인 캐시 부재로 차단 → Maven Central 경유 1회 보강 후 `--offline` 재실행으로 통과. Stage 1 의 modelmapper 와 동일 유형.

## 4. 판단 근거
- `CmsWebhookQueryGqlController` 는 기존 조회 매핑으로 충분하여 **변경하지 않았다**(필요 operation 없음).
- 목록 쿼리 루트는 실제 SDL 계약인 **`cmsWebhookEvent`** 를 사용(요청 예시의 `cmsContentEvent` 는 오타).
- 출력 타입에서 secret 을 제거하면 WebUI props 에 남은 `webhookSecret` 이 스키마 검증 실패를 유발하므로 **양쪽을 함께 변경**했다.

## 5. 다음 단계
Stage 6 — 회귀 검증 · GLOSSARY §5.4 현행화 · 최종 결과보고서(자동 진행).
