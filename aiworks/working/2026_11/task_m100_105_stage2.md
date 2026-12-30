# Stage 2 완료보고서 — [#105] [CMS] DB 기반 미리보기 토큰 구현

- Issue: https://github.com/NowOne/now-msa/issues/105
- Milestone: `m100`
- 브랜치: `local/task105`
- Stage: 2 / 5 — 서비스 구현
- 작성일: 2026-11-09
- 대응 계획: `aiworks/plans/2026_11/task_m100_105.md` v1 (승인) · `aiworks/plans/2026_11/task_m100_105_impl.md` v1 (승인)

---

## 1. 목표

`DefaultCmsPreviewTokenService` 에 **발급·검증·폐기·활성/만료 목록**을 구현한다.
조회는 전부 서비스 계층 `SearchParam`(§10) 으로 표현하고, JPA 저장소에 파생 쿼리를 만들지 않는다.

## 2. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-cms/now-cms-service/.../CmsRouteService.java` | `findOccupiedPath(compOid, cntLocale, cntPath)` 추가 (D3). 상태 무관 exact 조회, 기본 경로 폴백·콘텐츠 해석 없음 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsRouteService.java` | 위 operation 구현(SearchParam 3조건). 기존 private `findPath` 는 이를 위임 |
| `now-cms/now-cms-service/.../CmsPreviewTokenService.java` | `issue` / `validate` / `revoke` / `listActive` / `listExpired` 5종 계약 추가 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsPreviewTokenService.java` | 5개 도메인 메서드 구현. 생성자에 `CmsRouteService`·자기 참조 `ObjectProvider` 추가 |
| `now-cms/now-cms-service-default/src/test/.../impl/DefaultCmsPreviewTokenServiceTest.java` | **신규** 13건 |
| `now-cms/now-cms-service-default/src/test/.../impl/DefaultCmsRouteServiceTest.java` | `findOccupiedPath` 계약 테스트 1건 추가 |

## 3. 구현 규칙 (도메인 결정 반영)

| 절 | 반영 내용 |
|---|---|
| §5.10.2 | 저장 행에는 `tokenHash` 만. 원문은 `Issued` 반환값에만 존재 |
| §5.10.3 | 검증은 정규화 후 정확 일치. `prefix` 비교 없음 |
| §5.10.4 | 발급 시 라우트 조회 → 미존재 `DATA_VALIDATE_ERROR`, `cnt_oid` 불일치 `ACCESS_DENIED` |
| §5.10.5 | 만료 = 시간 판정(`expire_time <= now`). 폐기 = `item_status='DISABLED'` + `delete_user`/`delete_time`, 물리 삭제 없음, 멱등 |
| §5.10.6 | 만료·폐기·변조·범위 불일치 = **모두 `ACCESS_DENIED`**. 발급 시점 형식 오류만 `DATA_VALIDATE_ERROR` |
| §10 | 조회는 `SearchParam` (해시 단건: `tokenHash`, 활성: `compOid`+`itemStatus`, 만료: `compOid`+`expireTime LE`) + 다중 정렬(`expireTime` ASC → `oid` ASC). JPA 저장소 조회 메서드 추가 없음 |
| D9 | 해시 UNIQUE 충돌(`DataIntegrityViolationException`) 시 **새 난수로 1회 재시도**. 저장 자체를 `REQUIRES_NEW` 트랜잭션으로 분리해 실패한 트랜잭션이 재시도를 막지 않게 함 |

### 추가 안전장치 (판단 기록)

검증 시점에 **토큰이 가리키는 경로가 여전히 같은 콘텐츠를 가리키는지**도 확인한다. 경로가 삭제·재배치된 경우 토큰은 무효가 된다(§5.10.3 의 spirit).

## 4. 계획 대비 조정 (승인 범위 내)

1. **서비스 API 에 `compOid` 를 신뢰된 서버 값 파라미터로 포함**했다. 구현계획서 Stage 1 은 “서비스 시그니처에 두지 않는다” 고 기술했으나, §9.2 의 “서버 소유 값 강제” 를 컨트롤러에서 수행하려면 컨트롤러 → 서비스 경계로 값을 전달해야 한다.
   - 관리자 경로: 컨트롤러가 신뢰된 tenant 컨텍스트에서 주입(Stage 3).
   - 공개 검증 경로: **클라이언트 값을 받지 않는다.** 토큰 row 가 유일한 권위이며, 서비스가 콘텐츠·경로 소유권을 함께 검증한다.
2. `saveIssuedToken` 을 public 으로 두었다. 자기 참조 `ObjectProvider` 경유로 호출되어야 `@Transactional` 프록시가 적용되므로 public 이 필요하다(선행 사례: `DefaultCmsContentPubEventService`).

## 5. 검증 결과

| 명령 | 결과 | 근거 |
|---|---|---|
| `:now-cms:now-cms-service:compileJava` `:now-cms:now-cms-service-default:compileJava` | PASS | `BUILD SUCCESSFUL` |
| `:now-cms:now-cms-service-default:test --tests *DefaultCmsPreviewTokenServiceTest*` | PASS | 13건 / 실패 0 |
| CMS 7개 모듈 회귀 | PASS | **382건 / 실패 0** (기준선 368 + 신규 14) |
| `:now-mvc-server:now-admin-mvc-server:test --tests *CmsGraphqlSchemaTest*` | FAIL(선기존) | 4건 중 1건 — `'issue' operation 부재`. **#105 가 Stage 3 에서 해소할 대상**이며 변경 전 baseline 과 동일. 관리자 서버 **컨텍스트 부팅 성공**(DI 조립 정상) |
| `spotlessApply` | PASS | `BUILD SUCCESSFUL` |

- 금지 항목 준수: `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · `now-cm-webui` `dist/` 미재생성 · 운영 DDL 없음.

## 6. 잔여 위험·미해결

- **미실행**: 실제 DB(H2) 통합 검증(Stage 4) · GraphQL 실행 E2E · 공개 REST 호출 E2E(Stage 3·4) · `graphify update .`(Stage 5).
- 관리자 서버 `CmsGraphqlSchemaTest` 의 `'issue' operation 부재` 실패는 **Stage 3 SDL 구현으로 해소**되어야 한다. 해소되지 않으면 Stage 3 완료 조건 위반으로 본다.
- `CmsPreviewTokenEventListener` 는 Spring 빈으로 등록되어 있지 않아 **이벤트 이력이 기록되지 않는다**(GLOSSARY §14-12 와 동일). 등록은 런타임 이력을 바꾸므로 별도 승인 대상으로 §14 에 기록한다.
- 발급 권한의 now-am resource/action 문자열은 미정(§15-25). 이번 단계는 서버 결정 tenant + 소유권 검증까지만 수행한다.

## 7. 다음 단계

Stage 3 — 공개 계약(관리자 GraphQL 조작 4종 + SDL 정정 + 비인증 공개 REST `POST /api/cms/preview/validate` + UI 쿼리 등록).
