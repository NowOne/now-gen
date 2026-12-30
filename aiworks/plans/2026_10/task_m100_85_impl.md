# Taxon 공통 Tree 전환 구현계획서

## 1. 승인 상태·진행 원칙

- 이슈 #85 / `V1.0.0`(`m100`), 브랜치 `local/task85`
- 수행계획서: `aiworks/plans/2026_10/task_m100_85.md`
- 작업지시자의 `승인`으로 수행계획 및 본 구현계획서 작성이 승인되었다. **본 구현계획·Stage 1 착수는 아직 승인 대기다.**
- 현재는 문서만 작성한다. DBML·제품/테스트 소스 수정, 테스트 실행, 서버/DB 접근, 생성기 실행, 커밋은 하지 않는다.
- 각 단계 완료 후 결과·미검증·diff를 보고하고 다음 단계 및 해당 커밋을 별도 승인받는다. 단계 소스와 보고서는 함께 커밋한다. merge·push·이슈 종료는 별도 승인 대상이다.
- 검증 담당은 현재 작업 세션이다. `verification-planning`의 증거 경로를 아래 §4~6에 적용한다.

## 2. 제안 계약과 Stage 1 확정 게이트

### 2.1 저장 모델·타입·조회 호환

| 항목 | 제안 | 확정·검증 조건 |
| --- | --- | --- |
| 저장 순서 | `sort_order BIGINT`, default 0 | 회사+부모별 계산, 0부터 시작. 같은 부모의 타입별 분리 없음 |
| 저장 깊이 | `node_depth BIGINT`, default 0 | Java DTO/Input Integer, Entity Long, 음수/overflow/16 초과 거부 |
| 저장 경로 | `full_path VARCHAR(1000)` | `/rootOid/.../selfOid`, root=0, OID 50자×17단계와 구분자 17개=867자 수용 |
| 루트 | `parent_oid=null` | 명시적 구조 쓰기에서 공백→null, 일반 부분 수정 누락은 구조 초기화로 취급하지 않음 |
| null 허용 | 신규 3컬럼은 초기 전환 시 nullable | 기본값만으로 초기화 완료 판정 금지. 정상 구조 쓰기에서 3필드 모두 계산·검증 |
| 인덱스 | `(comp_oid, parent_oid, sort_order)` 비유일 추가 제안 | 기존 slug/status/parent 인덱스는 무단 제거하지 않음. 대상 DB 인덱스 크기·실행 계획은 실제 환경 확인 후 판단 |
| Tree 응답 | `CmsTaxonTree` 유지 | `depth: Long`, 슬러그 `path`, `children`, 기존 listTree/listFlat 형태 보존 |
| 새 API 필드 | sortOrder Long, nodeDepth Long, fullPath String | GraphQL Long↔Java Integer 깊이는 명시 범위 검사·변환. 기존 depth scalar 변경 없음 |
| 상태 | 대상 itemStatus만 enable/disable | 공통 useYn을 별도 DB 컬럼이나 자손 상태 전파로 도입하지 않음 |

수행계획서의 VARCHAR(500)은 후보였다. 현행 `CmsConst.Taxon.MAX_TREE_DEPTH=16`과 OID 최대 길이를 확인해 1000자로 구체화했다. **Stage 1에서 DBML 변경안과 경계 테스트 설계를 보고·승인받기 전 DBML을 수정하지 않는다.** 기존 데이터에서 깊이 16 초과가 발견되면 무단 자르지 않고 중단·보고한다.

### 2.2 순서와 초기화

- 새 형제 조회는 `sortOrder` 우선, 동률은 기존 `taxonCode → taxonName → taxonSlug → oid`로 결정한다. nullable 업무 정렬 키는 기존 nulls last를 유지한다.
- 기존 데이터 초기 순서는 회사+정규화 부모별 기존 정렬에서 0부터 부여한다. 타입을 섞은 기존 형제 관계를 유지한다.
- 타입 조회는 계층 순서를 대표하는 조회가 아니므로 기존 업무 정렬을 기본 보존한다. 전체/Tree/부모/공통 상속 조회의 정확한 정렬 계약은 Stage 1 비교표로 확정한다.
- 새 노드는 회사+부모 마지막 순서 뒤에 추가한다. 코드/이름/slug 편집은 순서를 자동 재배치하지 않는 방향으로 제안하며, 이는 기존 정렬과의 의미 변화이므로 Stage 1에서 명시 승인받는다.
- 초기화되지 않은 기존 row가 있는 회사의 구조 쓰기를 허용하지 않는 방어를 설계한다. 단순 null 검사 외에도 default 0만 채워진 행·부모와 불일치한 경로를 검증한다. silent backfill이나 무한 재귀는 허용하지 않는다.

### 2.3 서비스·영속성

- `CmsTaxon.DTO/Input` → `CmmTree.DTO/Input`, Repository → `CmTreeRepository`, JPA Adapter → `AbstractTreeJPAAdapter`, Service → 공통 Tree 계약으로 전환한다. 실제 제네릭·상속 충돌을 Stage 1에서 대조한다.
- #87의 회사 범위 `getLastChild`, `nextSortOrder`, DTO 기반 `prepareTreePosition` 재사용을 우선한다. 공통 기존 메서드는 변경하지 않는 것을 원칙으로 한다.
- 구조 전용 저장은 parent=null을 실제 반영하고 일반 편집은 구조 필드 위조·누락으로 경로/순서를 훼손하지 못하게 한다. 명시적 변환으로 Integer/Long overflow를 거부한다.
- 제안 재정렬 계약: `changeParentOrder(CmsTaxon.DTO request, String parentOid, String preOid)`. 회사·대상 OID·감사 사용자만 신뢰하고 업무 값/현재 구조는 DB에서 다시 읽는다. preOid가 없으면 첫 위치다.
- 대상·부모·앞 형제 회사 일치, 앞 형제의 새 부모 일치, 자기/자손 이동, 비활성 부모, 전체 자손 경로·깊이 한계를 확인한다. 검증 전 path의 정합성을 신뢰하지 않는다.
- standalone move는 기존 EDIT 이벤트를 보존한다. 기존 edit→move는 소스상 EDIT가 두 번 발행될 수 있다. 이를 Stage 1 테스트로 확정하고 이벤트 개수·전후 DTO 계약을 승인 없이 단순화하지 않는다. 신규 재정렬은 대상 EDIT 1회, 내부 자손/형제 저장은 추가 업무 이벤트 없음으로 제안한다.
- 추가/수정/삭제/상태·리비전별 매핑·slug·감사를 보존한다. slug 중복은 기존 비유일 인덱스와 사전 검사 수준이며 동시 유일성 보장으로 확대하지 않는다.
- JPA 서비스 proxy의 한 트랜잭션에서 대상·형제·자손을 저장하고 일부 실패 시 전체 rollback을 입증한다. HR 비동기 경로 ADR은 Taxon에 복사하지 않는다.

### 2.4 REST·GraphQL·화면

- REST 계약은 Tree 필드·회사 범위 인자·응답 타입을 맞추고 lock이 다음 HTTP 요청까지 유지되지 않음을 명시한다.
- #86이 해결되지 않은 REST 다중 구조 쓰기는 지원한다고 주장하지 않는다. 공통 `lockByOid` 무동작을 그대로 성공으로 처리하지 않고 Taxon의 해당 경로를 명시적으로 거부하는 방향으로 설계한다. 기존 move/edit의 REST 사용 영향과 차단 시점은 Stage 1에서 보고·승인한다. 단건 필드 왕복 성공과 업무 원자성을 구분한다.
- 관리자 `graphqlall/cms/cms.taxon.graphqls`를 SSOT로 사용한다. 기존 operation/Tree scalar는 유지하고 `changeParentOrder(oid,parentOid,preOid)` 및 저장 Tree 필드를 추가한다.
- mutation 회사·감사 사용자는 로그인 값으로 강제한다. 상속 get/list/count 등도 회사 경계를 점검하며 회사 조건을 OR로 우회하지 못하게 한다.
- CMS 서버는 GraphQL service가 아닌 repository 호출 원칙을 유지한다.
- WebUI `cm.cms.js`, Taxon query/info/pagejs의 실제 사용처를 확인해 Board와 같은 명시 재정렬 버튼을 연결한다. 일반 폼 sortOrder 직접 입력과 drag는 허용하지 않는다. 콘텐츠-분류는 콘텐츠가 아니라 **선택 리비전**을 포함한 매핑을 검증한다. 변경 base의 dist/map도 기존 빌드 절차로 맞춘다.

## 3. 변경 파일·모듈 범위

| 경계 | 대상 |
| --- | --- |
| DBML·도메인 문서 | `docs/db/dbml/cms.dbml`, 필요 시 `now-cms/GLOSSARY.md`·기존 스키마 문서 |
| DTO·도구 | `now-cms-cmm`의 CmsTaxon, CmsTaxonTree, CmsTaxonPath, CmsConst 및 변환/검증 테스트 |
| Persistence | `now-cms-persistence`의 CmsTaxonRepository |
| JPA | CmsTaxonEntity, CmsTaxonJPARepository, CmsTaxonJPAdapterRepository, CmsTaxonPersistenceTest |
| 서비스 | CmsTaxonService, DefaultCmsTaxonService, 기존 Taxon/ContentTaxon 테스트 |
| 외부 계약 | Taxon REST client/controller, GqlService/interface/controller, 관리자 schema와 계약 테스트 |
| 화면 | `now-cm-webui`의 Taxon GraphQL/info/pagejs 및 `ui/cm/cm.cms.js`, 관련 dist/map·테스트 |
| 실통합 증거 | `now-cms-webmvc-server`의 신규 CmsTaxonTreeTransactionTest, CmsTaxonRestRoundTripTest |
| 초기화 검증 | 격리 테스트용 초기화/감사 fixture 및 전환·복구 절차 문서. 운영용 실행 도구/DB별 SQL은 별도 범위 승인 |
| 공통 기반 | 원칙상 #87 helper 재사용. 추가 변경 필요 시 구체 diff·회귀 범위를 제시하고 재승인 |

경로는 `now-cms/` 하위 해당 모듈을 기준으로 한다. GenTest 선언 동기화는 필요성·정확한 파일을 확인해 보고한 뒤 진행하며 실행하지 않는다. 새로운 라이브러리나 테스트 전용 의존성이 필요하면 별도 승인받는다. 기존 CMS 서버 테스트 의존성은 재사용 가능 여부를 확인했다.

## 4. 단계별 실행·승인 게이트

### Stage 1 — 기준 계약·설계 확정 (DBML 변경 전)

1. 관련 하위 AGENTS, 생성 이력, 공통 Tree·#87 구현, 테스트 task/profile를 대조한다.
2. 기존 Taxon/path/매핑/GraphQL 및 Board/HrGroup 테스트 결과를 baseline으로 기록한다. 기존 실패와 새 실패를 이름·위치로 구분한다.
3. §2의 스키마·정렬·상태·이벤트·부분 수정·REST 제한·초기화 계약을 비교표로 확정한다. 기존 부모 누락 편집과 루트 이동의 차이도 실제 테스트로 확인한다.
4. 초기화 검사·계산·복구를 검증할 격리 fixture 설계를 작성한다. DBML은 변경안만 제시한다.

완료 게이트: `task_m100_85_stage1.md` 결과와 **DBML 최종안·정렬 의미 변경·REST 제한** 승인 요청. 불명확한 정책은 임의 구현하지 않는다.

### Stage 2 — DBML 선행·Tree 저장 계약 전환

1. 승인 DBML을 먼저 수정한 뒤 DTO/Input·Entity·변환·Repository/JPA와 REST 구현체의 인터페이스를 동기화한다. 기존 엔티티 직접 수정, 재생성 금지.
2. 구조 저장·루트 null·null/overflow 깊이·경로·상태 보존·회사별 집합 연산을 검증한다.
3. 격리 기존 스키마 fixture에 컬럼 추가·초기화·재조회 검증을 준비한다. 실제 운영 DB에 적용하지 않는다.

완료 게이트: DBML/코드 대응·컴파일·JPA 결과와 stage2 보고서 검토·커밋 및 Stage 3 승인.

### Stage 3 — 서비스 전환·실제 트랜잭션

1. 공통 Tree 기반에서 add/edit/move/reorder·자손 경로/깊이 갱신을 연결한다.
2. 상태 비전파·기존 이벤트·slug·감사·삭제·매핑 계약과 초기화 미완료 방어를 검증한다.
3. 기존 Board 통합 fixture 패턴을 참조해 `CmsTaxonTreeTransactionTest`를 작성한다. 테스트 자체 외부 트랜잭션에 기대지 않고 실제 proxy commit/rollback 후 새 트랜잭션에서 조회한다.
4. 자손 중간 실패·깊이/경로 초과·형제 갱신 후 실패를 유도해 대상/형제/자손·업무 값 rollback을 확인한다. 테스트 이벤트 개수와 commit-after 보장을 구분한다.

완료 게이트: 저장 불변식·전체 rollback 증거·stage3 보고서 검토·커밋 및 Stage 4 승인.

### Stage 4 — REST·GraphQL·WebUI

1. REST 응답 타입·회사 인자·Tree 필드를 실제 loopback HTTP/JSON으로 확인한다. mock repository를 쓰는 왕복 테스트는 DB 트랜잭션 증거가 아님을 기록한다.
2. 관리자 실제 schema·controller·GqlService를 사용해 필드/scalar·기존 operation·회사 강제·AND 검색과 재정렬 위임을 검증한다. mock service의 권한 검증 범위 한계를 기록한다.
3. 화면 재정렬과 Tree 표시를 연결하고 슬러그 path/children·리비전 선택·매핑 동작을 보존한다. base/dist 및 Node 계약 검증을 수행한다.

완료 게이트: 외부 계약별 결과·stage4 보고서 검토·커밋 및 Stage 5 승인.

### Stage 5 — 데이터 전환 리허설·회귀·실화면

1. fixture에서 공백 루트·고아·순환·타회사 부모·깊이 초과를 거부하고, 정상 트리 부모 우선 경로·깊이·기존 형제 순서·매핑 보존을 검증한다. 재실행은 검증/거부 조건을 명시하고 사용자 재정렬을 자동 덮어쓰지 않는다.
2. snapshot·before-image·쓰기 중단·검증·rollback·구버전 복귀 절차를 작성한다. 실제 DB 엔진·버전이 확정되지 않으면 특정 DDL의 운영 호환성을 주장하지 않는다.
3. Taxon·ContentTaxon·Board·HrGroup 회귀를 수행한다. 공통 기반 변경이 있으면 Corp/Share/AM/FLM 상속자까지 확대한다.
4. 사용자 제공 URL·로그인 세션·새 데이터 쓰기/정리 범위를 별도 승인받아 Tree와 콘텐츠-분류 복합 화면을 검수한다. 새로고침 후 구조·정렬·슬러그 path·리비전 매핑 유지를 확인한다.
5. 실행 서버 SHA 확인 여부, 실제 DB 점검/보정 실행 여부, 잔여 실패·미검증을 기록한다. 환경 부재 시 실화면 완료로 판정하지 않고 누락 수용을 별도 승인받는다.

완료 게이트: stage5 결과·커밋 및 최종 보고서 작성 승인 → 최종 결과·문서 커밋 승인. 이슈 종료 등은 별도 지시를 따른다.

## 5. 검증 명령과 안전 조건

아래는 승인 후 사용할 기존 테스트 명령이다. **실행 전 `--dry-run`으로 task 경로를 확인하고 생성 테스트가 끼지 않는지 확인한다.** `CmsTaxonPersistenceTest`는 BeforeEach에서 콘텐츠·리비전·Taxon·매핑을 일괄 삭제하므로 명시적인 전용 in-memory H2 연결을 확보하지 못하면 실행하지 않는다. `@ActiveProfiles("test")`만으로 격리됐다고 판단하지 않는다.

```bash
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsTaxonPathTest
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentTaxonServiceTest
./gradlew :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsTaxonPersistenceTest
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsTaxonGqlControllerTest
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest
```

신규 작성 예정 테스트는 다음의 정확한 FQCN을 사용한다.

```bash
./gradlew :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.jpa.CmsTaxonTreeTransactionTest
./gradlew :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.rest.CmsTaxonRestRoundTripTest
./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-service-default:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava
git diff --check
graphify update .
```

신규 테스트는 구현 후에만 실행한다. GraphQL 실제 schema·Node 테스트와 압축 명령은 Stage 1에서 기존 스크립트/파일을 확인해 정확한 경로로 보완한다. 추측한 npm 명령을 실행하지 않는다. 테스트 profile·전용 H2 설정 보완 자체가 필요하면 승인된 구현 단계에서 수행한다. 루트 test/build·GenTest 실행은 하지 않는다.

## 6. 검증 예산·대체 경로·한계

| 주장·담당 | 최소 증거 | 확대·재실행 조건 |
| --- | --- | --- |
| 저장 타입/계약 — 현재 세션 | DTO/직렬화 경계 + 컴파일 + JPA 변환 재조회 | 변환·상속·schema 변경 시 관련 경계 재실행 |
| 구조/회사 격리 — 현재 세션 | 두 회사·복수 타입·루트/자손/앞 형제·경계 값의 JPA 통합 | 회사 predicate·정렬·경로 계산 변경 시 재실행 |
| 원자성 — 현재 세션 | 서비스 proxy→JPA 실패 주입 후 독립 조회 | 저장 호출 순서·트랜잭션 변경 시 재실행. REST로 확대 해석 금지 |
| 초기화/복구 — 현재 세션 | old-shape fixture→변환→저장→재조회·before-image 복구 | 실제 DB 확정 시 별도 환경 리허설 필요 |
| 정책/슬러그 응답 — 현재 세션 | Taxon/ContentTaxon/path·이벤트·상태 baseline 비교 | 업무 정책·호환 변환 변경 시 재실행 |
| 외부 계약 — 현재 세션 | REST 실제 HTTP/JSON + 실제 GraphQL schema + Node | DTO/operation/scalar/UI wiring 변경 시 해당 경계 재실행 |
| 실제 화면 — 현재 세션 | 승인된 새 데이터 UI 조작·새 API 조회·전체 재진입 | 서버 버전 변경·브라우저에서 결함 발견 시 관련 재검증 |
| 공통 회귀 — 현재 세션 | Board/HrGroup 변경 전후 동일 테스트 비교 | 공통 diff가 생기면 타 상속자 검증 확대 |

- Mock 단위 테스트는 빠른 원인 분리 경로, 실서비스+JPA는 결정적 저장 증거다. 환경이 불가능하면 Mock으로 대체 완료하지 않고 미검증으로 남긴다.
- 기존 #87 테스트 전용 서버 의존성과 H2 패턴을 재사용해 새 의존성 추가를 피한다. 새 진단 surface·운영 도구가 필요하면 먼저 승인받는다.
- 관련 코드/입력/환경이 바뀌지 않은 증거는 재사용하고 동일 주장을 불필요하게 중복 실행하지 않는다. 변경 전 baseline은 현재 브랜치에서 다시 확인한다.
- 테스트 선택 실행은 XML 결과를 덮어쓸 수 있으므로 단계 보고서에 명령·대상·건수·실패 이름을 기록한다. 단계별 건수를 중복 합산해 전체 테스트 수로 부풀리지 않는다.
- 동시 구조 쓰기의 완전 직렬화, slug 동시 유일성, commit 이후 이벤트 전달, REST 다중 요청 원자성은 별도 증거 없으면 미보장이다.

## 7. 문서·승인 이력

- 최종 보고 후 작업지시자의 `승인`으로 최종 결과·보고서 및 계획/할일 문서 커밋을 승인받았다. 구현·검증·최종 보고를 완료로 갱신하되 이슈는 열린 상태를 유지한다. 이슈 종료·merge/push·계획서 보관 이동·검수 데이터 정리는 미승인·미실행이다. 아래 승인 대기 표현은 각 보고 당시 상태다.

- Stage 5를 `08c02fd81`로 커밋하고 승인된 최종 결과보고서 `aiworks/report/2026_10/task_m100_85_report.md`를 작성했다. 5단계 커밋·267건 회귀·실화면·보존 데이터 및 #86/HrGroup/운영DB/감사 관찰 한계를 정리했다. 최종 결과·본 보고서와 계획/할일 갱신 커밋 승인 대기다. 이슈 종료·merge/push·데이터 정리는 미승인·미실행이다.

- Stage 5 보고 후 `승인`으로 결과·커밋 및 최종 결과보고서 작성을 승인받았다. Stage 5 테스트·전환 절차·단계 보고·계획/할일을 먼저 커밋하고 최종 보고서를 작성한다. 최종 결과·문서 커밋과 이슈 종료·merge/push는 별도 승인 대상이다.

- 이후 `http://localhost:8021/adm` 로그인과 새 #85 데이터 `생성·수정 승인, 보존`, `현재 소스로 기동 완료` 확인을 받아 Stage 5 실화면 검수를 완료했다. Taxon 이동·루트 재정렬·재진입/슬러그경로, 리비전별 연결·재정렬·해제 격리를 확인했다. 보존 OID와 서버 SHA 독립 확인 부재·ContentTaxon 감사 null 관찰은 Stage 5 보고서에 기록한다. Stage 5 결과·커밋 및 최종 결과보고서 작성 승인 대기다.

- Stage 4 커밋 `63653bf31` 후 Stage 5 격리 초기화/복구 리허설10건과 선택 CMS267건 통과, HrGroup은 Stage 1과 같은12/19 실패를 확인했다. 전환 절차는 `aiworks/tech/task_m100_85_data_transition.md`, 진행 보고는 `aiworks/working/2026_10/task_m100_85_stage5.md`다. 실화면 환경·쓰기 범위 제공 또는 누락 수용 승인 대기이며 Stage 5 전체 완료/커밋·최종 보고서 작성은 아직 하지 않았다.

- Stage 4 보고 후 `승인`으로 결과·커밋 및 Stage 5 착수를 승인받았다. Stage 4를 먼저 커밋하고 격리 fixture의 전환·복구 리허설과 회귀를 진행한다. 실제 DB/서버/브라우저 쓰기 범위 및 Stage 5 커밋은 별도 승인받는다.

- Stage 3 커밋 `bb714b33f` 후 Stage 4 REST·GraphQL·WebUI 계약 연결을 완료했다. 선택 Java 50건·Node16건·정적 검사14건 및 infos/UI dist/map 검증 통과. `aiworks/working/2026_10/task_m100_85_stage4.md` 참조. Stage 4 결과·커밋 및 Stage 5 착수 승인 대기다. 실제 DB·서버·브라우저 미변경이다.

- Stage 3 보고 후 `승인`으로 결과·커밋 및 Stage 4 착수를 승인받았다. 서비스/실트랜잭션 변경을 먼저 커밋하고 REST·GraphQL·WebUI 계약을 연결한다. 실제 DB/서버 작업과 Stage 4 커밋은 별도 승인 대상이다.

- Stage 2 커밋 `2a6940082` 후 Stage 3 서비스 전환과 실제 proxy/JPA·실패 주입 검증을 완료했다. 선택 Java 253건 통과, `aiworks/working/2026_10/task_m100_85_stage3.md`에 근거·이벤트/동시성/REST 한계를 기록한다. Stage 3 결과·커밋 및 Stage 4 착수 승인 대기다.

- Stage 2 보고 후 `승인`으로 결과·커밋 및 Stage 3 착수를 승인받았다. Stage 2를 먼저 커밋하고 서비스 전환·실제 proxy/JPA 트랜잭션 검증을 진행한다. Stage 3 커밋은 별도 승인받는다.

- 수행계획서 작성 승인 후 본 구현계획서를 작성했다. 문서 외 소스·DBML 변경 및 테스트 실행 없음.
- 이후 작업지시자의 `승인`으로 구현계획 및 Stage 1 착수를 승인받았다. 테스트 DB 격리·현행 이벤트/부모 누락/저장 characterization과 baseline을 수행했으며 `aiworks/working/2026_10/task_m100_85_stage1.md`에 기록한다. DBML·제품 소스는 미변경, Stage 1 결과·커밋·DBML 최종안·Stage 2 승인 대기다.
- Stage 1 보고 후 `승인`으로 결과·커밋·DBML 최종안과 정렬/부분수정/REST 제한 계약·Stage 2 착수를 승인받았다. Stage 1을 커밋한 뒤 DBML부터 선반영하며 Stage 3 서비스 전환·Stage 2 커밋은 별도 승인받는다.
- Stage 1 커밋 `b98e8993a` 이후 Stage 2 DBML·DTO·저장 계약 정합화와 선택 Java 235건 검증을 완료했다. `aiworks/working/2026_10/task_m100_85_stage2.md`에 결과·잔여 증거를 기록했다. Stage 2 결과·커밋 및 Stage 3 착수 승인 대기이며 실제 DB/서버 작업은 미실행이다.
- 보고서는 `aiworks/working/2026_10/task_m100_85_stage{N}.md`, 최종은 `aiworks/report/2026_10/task_m100_85_report.md`를 사용한다.
- 기존 사용자 todo 변경을 보존하고 #83/#87 내용은 변경하지 않는다. 기존 trailing whitespace는 이번 문서 작업에서 임의 정리하지 않는다.
- **승인 요청: 본 5단계 구현계획 및 Stage 1 기준 계약·설계 검증 착수. Stage 2 DBML 변경·실제 데이터 작업·커밋은 후속 승인 대상이다.**
