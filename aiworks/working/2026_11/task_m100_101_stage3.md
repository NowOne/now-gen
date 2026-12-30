# #101 Stage 3 완료보고서 — 공개 계약(GraphQL)

## 1. 작업 식별

- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / [#101](https://github.com/NowOne/now-msa/issues/101)
- 마일스톤: `m100` / 작업 브랜치: `local/task101`
- Workflow 상태: `STAGE_IMPLEMENTING` (stage 3) → 완료 후 자동 승인
- 실행 모드: **BATCH** — Stage 3 승인 출처: **사전 일괄 승인(계획서 v1 §5)**

## 2. 변경 파일 및 내용 (허용 목록 §5.1 #12~#17, §5.2 T6)

| 파일 | 변경 내용 |
| --- | --- |
| `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.contentpubevent.graphqls` | `CmsContentPubEventMutation` 에 operation 5종 추가. 기존 `add`/`edit`/`remove` 과 루트 확장은 **유지**. 신규 SDL 타입 없음 |
| `now-cms/now-cms-graphql-service/.../CmsContentPubEventGqlService.java` | SPI 5종 추가 (각각 Javadoc) |
| `now-cms/now-cms-graphql-service-default/.../impl/DefaultCmsContentPubEventGqlService.java` | CMS 서비스로의 위임 구현 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentPubEventMutationGqlController.java` | `@SchemaMapping` 5종 + 컨텍스트 `compOid` 전달(`currentCompOid()`) |
| `now-cm/now-cm-webui/.../base/info/cms/cms.contentpubevent.gql.query.js` | mutation **등록 5건만** 추가. `dist/` 재생성 없음, 화면 구현 없음 |
| `now-cms/now-cms-graphql-service-default-controller/src/test/.../CmsContentPubEventGqlControllerTest.java` | **신규 10건** |

- 조회 컨트롤러(`CmsContentPubEventQueryGqlController`)는 **변경 없음**(신규 조회 요구 없음 → 허용 목록에 포함되나 불필요).

### 2.1 SDL operation 시그니처

```graphql
schedule(cntOid: String!, scheduledTime: Long): CmsContentPubEvent
publishNow(oid: String!): CmsContentPubEvent
cancel(oid: String!): CmsContentPubEvent
unpublish(oid: String!): CmsContentPubEvent
requeue(oid: String!): CmsContentPubEvent
```

### 2.2 UI 등록 키 ↔ 화면 호출 명칭 일치

| 등록 키 | 화면 호출부(`base/ui/cm/cm.cms.js`) |
| --- | --- |
| `scheduleCmsContentPubEvent` | `request('schedule' + entity, ...)` → `scheduleCmsContentPubEvent` ✓ |
| `publishNowCmsContentPubEvent` | `request('publishNow' + entity, ...)` ✓ |
| `cancelCmsContentPubEvent` | `request('cancel' + entity, ...)` ✓ |
| `unpublishCmsContentPubEvent` | `request('unpublish' + entity, ...)` ✓ |
| `requeueCmsContentPubEvent` | `request('requeue' + entity, ...)` ✓ |

## 3. 실행한 검증

환경 접두사: `JAVA_HOME=C:\dev\jdk\jdk25` · `GRADLE_USER_HOME=C:\gh2` · `-I fix-agent.init.gradle` · `--offline --no-daemon` · `jvmargs -Xmx640m`

| # | 명령 | 종료 코드 | 결과 |
| --- | --- | --- | --- |
| 1 | `:now-cms:now-cms-graphql-service-default-controller:test --tests "com.nowone.cms.graphql.controller.CmsContentPubEventGqlControllerTest"` | 0 | 10건 통과 (구현 중 최초 1회는 `dataFetcher` 오버로드 모호성으로 컴파일 실패 → 명시적 `DataFetcher` 타입 지정으로 수정 후 통과) |
| 2 | 회귀 5모듈 전체 + `:now-cms:now-cms-graphql-service:compileJava` + `:now-cms:now-cms-graphql-service-default:compileJava` | 0 | **205 tests / failures 0 / errors 0** (cmm 18 · persistence-jpa 27 · service-default 114 · graphql-controller 36 · inter-default 10) — 기준선 195 대비 **+10** |

- 2번은 **오케스트레이터가 독립 재실행**으로 확인(BUILD SUCCESSFUL, 종료 코드 0). 지정 명령이 컴파일하지 않던 `graphql-service-default` 모듈 컴파일을 함께 수행해 위임 구현의 컴파일 완전성을 확인했다.
- SDL 검증: 공통·루트·발행 이벤트 SDL 을 실제로 조립해 파싱하고, UI JS 문서 5건도 검증하는 테스트를 포함했다. 명시적 `DataFetcher` 로 GraphQL 실행해 `INVALID_STATUS` 오류 응답을 확인했다.

### 미실행 검증(사유 명시)

| 항목 | 사유 |
| --- | --- |
| `:now-mvc-server:now-admin-mvc-server:test` | 실행 시 `now-cm-webui` 의 `dist/js/nowjs.*.min.js` 8개 재생성 → 허용 범위 밖 파일 변경(Batch 금지 동작). 해당 테스트가 요구하는 `schedule(`·`publishNow(`·`cancel(`·`unpublish(`·`requeue(` operation은 SDL 에 **선언 완료**되었고, #102~#106 operation 부재로 테스트 전체는 여전히 실패한다 |
| Spring GraphQL 자동 resolver 바인딩(애노테이션 기반 런타임 해석) | 실제 Spring GraphQL 컨테이너 부팅은 관리자 서버 테스트 영역이며 미실행. 컨트롤러 매핑은 `CmsRouteGqlControllerTest` 선례와 동일 구조로 작성 |
| `spotless` | 포매터 jar 부재(Stage 1 S2 동일) |

## 4. 수락 조건 충족 (AC18)

- 5개 operation 이 SDL 에 선언되고 GraphQL 서비스·컨트롤러를 통해 CMS 서비스로 위임된다 ✓
- 부적법 전이(`PUBLISHED` 상태 `publishNow`)는 오류로 반환된다 ✓
- `compOid` 는 컨텍스트에서 전달된다 ✓
- 관리자 서버 `CmsGraphqlSchemaTest` 가 요구하는 5개 operation 이름이 모두 SDL 에 존재한다 → 해당 테스트의 #101 항목 해소 (전체 테스트는 #102~#106 부재로 잔존 실패)

## 5. 위험·미해결

| # | 항목 | 처리 |
| --- | --- | --- |
| S10 | Spring GraphQL 자동 resolver 바인딩 미검증 | 컨트롤러는 `CmsRouteGqlControllerTest` 와 동일한 `@SchemaMapping` 패턴. 최종 보고서 잔여 위험으로 이월 |
| S11 | 관리자 서버 스키마 빌딩 전체 검증 미실행 | `dist/` 재생성 부副作用 때문. #108 운영 검증 항목으로 이월 |
| S12 | UI 화면(페이지 JS) 구현 없음 | #107 범위. 이번 Stage 는 등록만(계획 D14) |

## 6. 다음 단계 진입 조건

Batch 자동 진행 조건 5개 모두 충족 → **Stage 4 자동 진행**(now-cms 전체 회귀 · `now-cms/GLOSSARY.md` §5.3 현행화 · `graphify update .` · 최종 결과보고서 · todo 갱신).
