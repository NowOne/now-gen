# #133 구현계획서 v1 — UI25D Stage 7: now-cms 저장·리비전·미리보기·발행

> 수행계획서: [task_m100_133.md](task_m100_133.md) v1 — 2026-12-01 Batch 모드 승인(Stage 1~4 사전 일괄)
> 설계 근거: ui25d 설계서 v0.5 §16 · §18 · §22 · §24

## 1. 전제

- 기존 모델 재사용(신규 테이블·DBML 변경 없음 기본안): `now_cms_cnt`(`cnt_type='SCENE'`), `now_cms_cnt_rev`(`body_format='JSON'`, 발행 본문 = 고정 원본), `now_cms_route`, `now_cms_preview_token`, `now_cms_cnt_pub_evt`, 기존 Guard·Worker.
- 검증 순서(§22.2): 작성용 Schema → 최종 Schema → Object/Asset/Behavior 참조 → 권한·테넌트 → Revision 저장 → 발행 재검증.
- 승인된 범위 밖 파일·DBML 변경·신규 의존성이 필요해지면 Batch 강제 중단(§3.1.4).

## 2. Stage 정의

### Stage 1 — Scene 콘텐츠 유형·저장·리비전 검증

- `now-cms-cmm` `CmsConst`: 콘텐츠 유형 `SCENE` 상수 추가. 워크플로우 전이(DRAFT/REVIEW/PUBLISHED/ARCHIVED)는 기존 규칙 그대로.
- 신규 `now-cms-cmm`(또는 `now-cms-service`) 검증 모듈 `CmsSceneValidator`(신규 파일):
  - 작성용 검증(초안 허용): JSON 구조·`schemaVersion`·`id` 계약, 알 수 없는 필드 거부, Object ID 유일·종류별 이름 공간.
  - 실행용 검증(완전): 작성용 + `ref/type/version` 참조 계약·필수 속성·허용 조합. JSON 파싱·직렬화는 JDK 내장(`java.util.json` 또는 기존 라이브러리)만 사용 — **신규 의존성 없이 자체 구현**(JSON Schema 라이브러리 미선정, §24.3 F13 대응).
- `now-cms-service-default` `DefaultCmsContentService`: `cnt_type='SCENE'` 저장 경로에서 상태별 검증 분기(DRAFT=작성용, REVIEW 이상·실행 대상=실행용). `DefaultCmsContentRevisionService` 리비전 저장 시 동일 적용.
- 테스트: `DefaultCmsContentServiceTest` 계열 확장 + 신규 `CmsSceneValidatorTest`(정상·초안 허용·실행 불가 정의 거부 케이스).
- 커밋: Stage 1 소스 + `task_m100_133_stage1.md` 보고서(회귀 기준선 기록 포함).

### Stage 2 — 미리보기·인가·테넌트 격리

- 기존 `CmsPreviewToken`(path-scoped, revoke=DISABLED) 재사용 — 신규 발급 로직 수정 최소화.
- 미리보기 조회 경로에서 실행용 검증 재수행: 실행 불가 정의는 미리보기에서 거부(완료 기준 2).
- 인가·테넌트: 기존 Guard(`CmsContentGuard`·`CmsPreviewTokenGuard`) 경로에 SCENE 콘텐츠가 동일하게 적용됨을 통합 테스트로 검증(미인가 사용자·타테넌트 차단).
- 테스트: `DefaultCmsPreviewTokenServiceTest`·`CmsPreviewTokenValidateControllerTest` 확장, 신규 통합 테스트(미인가·타테넌트 케이스).

### Stage 3 — 발행·버전 고정·Route 실행

- `DefaultCmsContentPubEventService`(claim → publish → `live_rev_oid` 갱신) 재사용: 발행 직전 **재검증**(실행용 Schema·참조·상태 전이)을 추가하고, 통과본 리비전 본문을 고정 원본으로 확정(Preset/Asset 참조 버전 포함).
- 게시 실패 시 동작: 검증 실패·예외 시 `pub_status='FAILED'`, 기존 `live_rev_oid`·서비스 중 리비전은 유지 — 통합 테스트로 검증.
- Route: 기존 Route가 SCENE 리비전을 반환·실행하도록 표현만 확인(실행 화면은 Stage 4 샘플). GraphQL 스키마는 기존 `cms.*.graphqls` 수정 없이 재사용을 원칙으로 하되, 검증 오류 코드 노출 계약상 꼭 필요한 최소 수정만 허용 목록 내에서 수행.
- 테스트: `DefaultCmsContentPubEventServiceTest`·`CmsContentTransactionIntegrationTest` 확장(발행 재검증·실패 동작·버전 고정).

### Stage 4 — 통합 회귀·보안 검증·샘플 실행

- `now-admin-mvc-server` `ui25d/` 기존 샘플 페이지 확장: 발행된 SCENE 리비전을 기존 Route 경로에서 로드·실행, 리비전별 미리보기 링크 확인(정적 샘플 수준, WebUI `dist/` 재생성은 미실행 명시).
- 통합 검증: `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test` — 신규 실패 0, 기준선 초과 실패 0.
- 보안 체크리스트(§22.1): 저장·미리보기·발행 각 경로에서 서버 독립 검증·인가·테넌트 격리가 실제 테스트로 증명되었는지 Stage 4 보고서에 표로 정리.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 갱신 → 최종 결과보고서(`aiworks/report/2026_12/task_m100_133_report.md`) 작성.

## 3. 검증 명령과 회귀 기준선

| 시점 | 명령 | 기준 |
|---|---|---|
| Stage 1 착수 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test` | 기준선 기록(모듈별 결과) |
| 각 Stage 종료 | 해당 모듈 테스트 | 종료 코드 0 · 신규 실패 0 · 기준선 초과 실패 0 |
| Stage 4 | §2 Stage 4 통합 + `graphify update` | 동일 + Graphify 갱신 |
| 미실행 | WebUI `dist/` 재생성·관리자 서버 부작용 테스트 | §8 검증 정책상 Batch 검증 제외, 보고서에 "미실행" 명시 |

## 4. 롤백

- 롤백 단위 = Stage 커밋 1개. 실패 시 해당 Stage 커밋 revert, 이전 Stage 커밋까지 유지.
- 미완료 Stage는 커밋하지 않고 중단 보고서로 마무리한다.

## 5. 허용 파일 목록 (수행계획서 §5와 동일)

`now-cms/**`(신규 `CmsSceneValidator` 및 테스트 포함), `now-mvc-server/now-admin-mvc-server/src/main/resources/{graphqlall/cms/*.graphqls, ui25d/**}`, `aiworks/plans|working|report|todos`의 #133 문서, `.scratch/workflow/state/task_github_133.md`, `graphify-out/**`, `docs/db/dbml/cms.dbml`(변경 시 중단·재승인).

## 6. 승인 요청

- Stage 1~4 소스 수정·로컬 검증·단계 커밋에 대한 승인(수행계획서 Batch 사전 일괄 승인과 별개로, 구현계획서 자체의 승인)을 요청한다.
- 승인 시 Stage 1~4를 자동 진행하고, 각 Stage는 검증 통과 후 자동으로 다음 Stage로 넘어간다. 중단 조건 발생 시 즉시 중단 후 보고한다. 최종 보고서 승인·통합·Issue 종료는 별도 승인이다.
