# Taxon 공통 Tree 전환 Stage 1 — 기준 계약·설계 검증보고서

## 1. 상태와 변경 범위

- 이슈 #85 / `V1.0.0`(`m100`), `local/task85`
- 결과 제시 후 작업지시자의 `승인`으로 Stage 1 결과·커밋 및 §4 DBML 최종안·§3 의미 변경/REST 제한·Stage 2 착수가 승인되었다. 아래 승인 대기 표현은 보고 당시의 상태다. Stage 2 커밋과 Stage 3 착수는 별도 승인 대상이다.
- 수행계획·구현계획 및 Stage 1 착수 승인 후 조사·기준 테스트를 수행했다. **Stage 2·DBML 수정·커밋은 승인 대기다.**
- 제품 코드·DBML·GenTest는 변경하지 않았다. 기존 테스트 2파일에 안전한 DB 격리와 현행 동작 characterization을 추가했다.
- 기존 사용자 todo 변경과 #83/#87 내용을 보존했다. 커밋·merge·push·이슈 종료·실서버 접속·운영 DB 조회/보정은 하지 않았다.

## 2. 조사와 테스트 안전성

- `graphify query "CmsTaxonRepository CmsTaxonJPAdapterRepository DefaultCmsBoardService" --budget 1200` 결과를 출발점으로 실제 공통/Taxon/Board 소스를 확인했다.
- 공통 `AbstractTreeService`의 회사 범위 helper 3개는 재사용 가능하다. 공통 `CmTreeRepository`의 회사 없는 순서/자손 갱신·상태 전파 메서드는 Taxon에 그대로 사용할 수 없다. Board와 같이 회사 범위 구조 저장 계약을 별도로 제공하고 무회사/상태 전파 경로는 명시적으로 거부하는 방향이다.
- `CmsTaxonGenTest`와 기존 DTO/Entity/Service가 존재한다. 생성 테스트는 DTO/JPA/서비스/SQL/DBML 등을 덮어쓸 수 있으므로 실행하지 않았다. Stage 2에서 DBML을 반영한 선언 동기화가 필요하더라도 재생성하지 않는다.
- 대상 Gradle task는 실행 전 `--dry-run`으로 확인했다. 선택 task 경로에 `now-cm-gen:test`가 없었다.
- 기존 `CmsTaxonPersistenceTest`에는 `@ActiveProfiles("test")`만 있고 테스트 리소스 설정이 없으며, BeforeEach에서 매핑·분류·리비전·콘텐츠를 일괄 삭제한다. 기존 상태로 실행하지 않았다.
- 해당 테스트에 `jdbc:h2:mem:cms_taxon_task85` 전용 URL·H2 driver·빈 비밀번호·create-drop·SQL script 초기화 금지를 인라인 설정했다. 모든 삭제 직전 실제 Connection metadata URL을 assertion으로 확인한다. #87의 Board 안전 패턴을 재사용했다.
- Spring Boot 4.1.0 공식 문서의 테스트 속성 우선순위·DataSource·SQL 초기화 항목을 Context7로 확인했다. 사용자 DB 설정이나 서버를 변경하지 않았다.

## 3. 현행 계약과 전환 결정안

아래의 **보존**은 기존 계약 유지, **변경 제안**은 이번 결과 승인 시 명시적으로 승인받을 항목이다. 새 저장 기능은 아직 구현하지 않았다.

| 경계 | 현행 증거 | 결정안 |
| --- | --- | --- |
| 저장 모델 | `cms.dbml:282~307`, 부모만 저장 | 순서·깊이·OID 경로 3컬럼 추가 제안, §4 최종안 |
| 깊이 | `CmsConst.Taxon.MAX_TREE_DEPTH=16`, 조회 부모 순회에 사용 | 깊이 16 유지. 쓰기에서도 전체 자손 포함 0~16 검증 도입. 현행 상수가 모든 쓰기를 차단한다는 뜻은 아님 |
| 루트 | 서비스 null/공백→루트, Adapter edit는 null 부모를 생략 | 구조 저장에서 null을 실제 저장하도록 수정 제안. 일반 edit 누락과 분리 |
| 일반 edit의 부모 누락 | 신규 characterization에서 자식에 parent 미지정 시 루트 요청·저장 2회·이벤트 2회 | **변경 제안:** null 누락이면 현 부모 유지, 명시 공백 또는 move(parent=null)만 루트 이동. 기존 GraphQL/Input에는 누락/null 구분 marker가 없으므로 null도 유지 의미로 취급 |
| 명시적 부모 변경 edit | move 내부 EDIT + 최종 edit EDIT, 전후 이름도 각각 다름 | 2회 EDIT 보존. 새 구조 저장 구현으로 바꾸더라도 이벤트를 무단 1회로 축소하지 않음 |
| standalone move | 저장 후 EDIT 1회 | 1회 보존. Board 무이벤트 정책 복사 금지 |
| 새 재정렬 | 기존 없음 | 대상 EDIT 1회 제안, 내부 형제·자손 갱신 업무 이벤트 추가 없음 |
| 상태 | enable/disable 대상만 변경 | 비전파 보존. useYn 저장 컬럼/공통 상태 전파 노출 금지 |
| 슬러그 path | `CmsTaxonTree`/`CmsTaxonPath`, `/slug/.../slug`, slug 없으면 OID, depth Long | 기존 조회 DTO·응답 유지. 저장 fullPath와 분리. slug 수정 후 자손 표시 path는 조회 때 다시 계산 |
| Tree 조립 | listTree는 preorder flat 반환과 children 보유, listFlat은 전체 노드 응답 | 형태·서브트리의 절대 depth/path·children 유지. 신규 sortOrder로 형제 순서 결정 |
| 기존 이상 조회 | assembleTree가 순환 예외를 처리해 표현상 루트화하는 관용 로직 | 읽기 호환과 raw 데이터 진단을 구분. 표시된 부모를 운영 DB 보정 입력으로 사용하지 않음 |
| slug 유일성 | 회사+타입+slug, 비유일 DB 인덱스·서비스 사전 검사 | 기존 수준 보존. 동시 유일성 보장/새 UNIQUE 도입 없음 |
| 콘텐츠 매핑 | 회사+콘텐츠+리비전+Taxon | 식별자/리비전 관계·연결/해제/순서 회귀 보존 |
| 삭제 | Taxon Adapter remove→공통 delete 경로 | 기존 삭제 정책 보존. 신규 연쇄 삭제·자동 고아 루트화 도입 금지. 삭제 후 고아 가능성과 구조 진단 실패를 별도 기록 |
| 감사 | 일반 GraphQL mutation은 클라이언트 감사 값이 null일 때만 로그인 값 설정, id DTO 회사 누락 | 회사·감사 값 서버 강제 및 회사 없는 쓰기 거부로 정합화 제안. 계약 테스트 추가 |
| 조회 회사 | Taxon 전용 조회는 currentCompOid, 상속 일반 조회는 별도 점검 필요 | get/list/count와 AND 회사 조건까지 Stage 4에서 명시 검증 |
| REST slug 응답 | controller Boolean, client requesterDTO로 해석 | Board에서 확인한 것과 같은 scalar 정합화 대상. HTTP 왕복으로 입증 예정 |

### 3.1 정렬 계약 최종 제안

1. 형제 집합은 **회사+부모**, 타입으로 나누지 않는다.
2. 기존 데이터 초기 sortOrder는 각 형제 집합에서 `taxonCode ASC NULLS LAST, taxonName ASC NULLS LAST, taxonSlug ASC NULLS LAST, oid ASC` 순서로 0부터 부여한다.
3. `listAll/listByParent/listTree/listFlat`의 형제 순서에는 sortOrder 우선, 동률은 위 기존 정렬을 적용한다. 전체 flat의 행 순서와 Tree preorder는 동일 개념으로 혼동하지 않는다.
4. `listByType`는 기존 업무 정렬 유지. 일반 검색은 사용자가 명시한 정렬을 유지하며 회사 필터를 강제한다. 공통 마지막 형제 조회만 sortOrder DESC를 사용한다.
5. add는 마지막 형제 뒤, reorder는 첫 위치 또는 지정 앞 형제 뒤. 음수·null·Long.MAX_VALUE 순서 등 이상 데이터에서 자동 overflow하지 않고 거부한다.
6. **의미 변경 승인 대상:** 코드/이름/slug 편집만으로 기존 형제 순서를 자동 변경하지 않는다. 명시 재정렬로만 위치를 바꾼다. move는 기존 순서값을 보존하는 것을 기본으로 하고 동률은 deterministic fallback으로 처리한다. 순서 간격을 매번 조밀하게 정규화하지 않는다.

### 3.2 REST 지원 한계·차단 제안

- 원격 getForUpdate가 성공해도 이후 요청까지 잠금이 유지되지 않는다. HTTP 구조 쓰기 여러 회의 원자성은 #86 미해결이다.
- Taxon REST의 공통 `lockByOid` 및 잠금이 필요한 구조 쓰기 진입은 명시적 미지원 예외로 fail-closed 처리한다. 루트 경로도 부모가 없다고 잠금을 생략해 우회하지 못하도록 한다.
- add/move/reorder·부모 변경 edit 등 구조 준비 단계에서 먼저 잠금 지원 여부를 확인하고, 미지원이면 첫 저장 전에 거부한다. 일반 업무 필드 수정과 읽기·스칼라/필드 왕복 검증은 별도로 유지한다.
- 기존 원격 move도 제한될 수 있으므로 이는 호환성 영향이 있는 **명시적 승인 대상**이다. 새 원자적 REST 명령을 이번 이슈에서 구현하지 않는다. controller 단일 저장을 분산 업무 성공으로 취급하지 않는다.

## 4. DBML 최종 변경안 — 아직 미적용

`docs/db/dbml/cms.dbml`의 `now_cms_taxon.parent_oid` 뒤에 아래 정의를 추가한다.

```dbml
sort_order BIGINT [default: 0, note: '회사·부모 범위 형제 분류 정렬 순서']
node_depth BIGINT [default: 0, note: '분류 트리 깊이 (root=0, 최대 16)']
full_path VARCHAR(1000) [note: 'OID 구조 경로 (/ 구분 루트→자신), 슬러그 조회 path와 구분']
```

Indexes에 비유일 인덱스를 추가한다.

```dbml
(comp_oid, parent_oid, sort_order) [name: 'idx_now_cms_taxon_comp_parent_sort']
```

- 새 컬럼은 초기 전환을 위해 nullable, 기존 인덱스·FK·공통 감사 컬럼 유지. full_path 인덱스는 추가하지 않는다. 기존 경로 컬럼 500자를 복사하지 않고 1000자로 정의해 최대 50자 OID 17개+구분자 17개=867자를 수용한다.
- Java DTO/Input 깊이는 Integer, Entity/DB 깊이는 Long/BIGINT. 명시 범위 검사·변환을 두며 GraphQL 새 nodeDepth는 Long으로 응답·입력을 맞춘다. 기존 `CmsTaxonTree.depth: Long`은 유지한다.
- 신규 컬럼만 더하고 배포하는 것은 완료가 아니다. default 0이 기존 경로·깊이를 자동 계산하지 않는다. 기존 row는 보정 검증이 끝나기 전 구조 쓰기 대상으로 인정하지 않는다.
- GenTest 선언을 동기화한다면 DBML 대응 입력만 수정하고 `compileTestJava`만 사용한다. **기존 엔티티 GenTest 실행 금지.**
- DB별 ALTER/인덱스 생성 시간·잠금·배포 호환성은 운영 엔진·버전 미확인으로 보장하지 않는다.

## 5. 데이터 초기화·복구 fixture 설계

### 5.1 입력과 판정

표시용 Tree DTO가 아닌 raw row `(oid, compOid, parentOid, type, code, name, slug, status, 감사, 매핑 참조)`를 입력으로 한다.

- 두 회사·복수 타입·다중 루트·깊이 0/1/16·최대 길이 OID·동률/nullable 업무 정렬 키
- 공백 부모, 없는 부모, 자기 순환, 2노드/다노드 순환, 타회사 부모
- 깊이 17, OID 자체 길이/구분자 위반, 잘못된 저장 경로·깊이, null/음수/overflow 순서
- 코드/이름/slug가 동률인 형제의 OID fallback, 리비전 매핑 보존

공백 부모는 승인된 정규화로만 null로 보정한다. 고아·순환·타회사 부모는 진단 결과로 반환하고 자동 삭제·임의 루트화하지 않는다. 부모 추적으로 먼저 검증한 뒤 경로를 계산한다.

### 5.2 전환·검증·복구

1. 실제 대상 환경·읽기 범위·쓰기/DDL 승인과 백업 책임자를 확보한다. 이 단계에서는 접근하지 않는다.
2. 구조/업무 쓰기 중단 또는 일관된 snapshot 확보, 대상 row와 매핑 before-image·건수·버전 기록.
3. 컬럼 추가 후 raw 관계 전체 진단. 이상이 있으면 초기화를 시작하지 않고 승인 요청.
4. 정상 회사의 부모 우선 경로·깊이 계산, 형제별 기존 정렬로 sortOrder 부여. 상태·slug·매핑·감사 필드를 무단 변경하지 않는다.
5. 임시 계산 결과를 저장 전 대조하고 한 회사 단위의 승인된 트랜잭션에서 반영. 실패 주입 시 전체 rollback 확인.
6. 별도 재조회로 회사·부모/자손·depth/path·순서·원본 업무 값·매핑 건수/키 일치 검증. 새 코드 전환 전 구버전 쓰기 중단을 보장한다.
7. 이미 초기화된 데이터에 다시 0부터 부여해 사용자 재정렬을 덮어쓰지 않는다. 재실행은 검증 모드 또는 명시 거부, 부분 실행 복구는 before-image 기반 별도 승인 절차다.
8. 커밋 전 실패는 rollback, 커밋 후 실패는 before-image와 이후 쓰기 내역을 대조해 승인 복구한다. snapshot 이후 새 입력이 있으면 무조건 덮어쓰지 않는다. 구버전 복귀 시 새 순서 기능이 유지되지 않는 한계도 명시한다.

Stage 2/5에서 테스트 전용 fixture로 old-shape→계산→저장→재조회→복구를 검증한다. 운영 CLI·영속 진단 API·보정 배치를 이번 단계에 추가하지 않는다.

## 6. 테스트 결과와 명령

실행 전 dry-run에 생성기 task가 없음을 확인했다. 로그는 세션 임시 디렉터리 `.../T/opencode/t85_*.log`에 보관하며 커밋 대상이 아니다. 추가 characterization 전후 반복 실행을 중복 합산하지 않고, 아래 최종 선택 집합만 집계한다.

| 대상 | 건수 | 통과 | 실패 |
| --- | ---: | ---: | ---: |
| CmsTaxonPathTest | 15 | 15 | 0 |
| DefaultCmsTaxonServiceTest (추가 2건 포함) | 36 | 36 | 0 |
| DefaultCmsContentTaxonServiceTest | 21 | 21 | 0 |
| DefaultCmsBoardServiceTest | 49 | 49 | 0 |
| DefaultCmsContentBoardServiceTest | 24 | 24 | 0 |
| CmsTaxonGqlControllerTest | 17 | 17 | 0 |
| CmsTaxonPersistenceTest (추가 1건 포함) | 17 | 17 | 0 |
| DefaultHrGroupServiceTest | 12 | 4 | 8 |
| DefaultHrGroupLifecyclePolicyTest | 7 | 3 | 4 |
| **Java 선택 집합 합계** | **198** | **186** | **12** |

- CMS Java만 179건 통과. HrGroup은 기존 12/19 실패를 재현했다. 현재 제품/공통 소스를 변경하지 않은 baseline이며 전체 회귀 통과가 아니다.
- Node 계약 테스트 11건 통과. 현재 `Board만 재정렬` 기대를 포함하며 Taxon 신규 재정렬 성공 근거는 아니다. Stage 4에서 Taxon 계약 추가에 맞춰 기대값을 변경한다.
- WebUI 정적 검사 **13 PASS / 1 FAIL**. `CmsBoardMutation.changeParentOrder`가 미등록으로 표시된다. 실제 Board query는 `setQuery`에 inline template literal과 따옴표 없는 `query:`로 등록되어 있으나 스크립트 §4/5는 `"query": <상수명>`만 읽는다(`scripts/verify-cms-webui.sh:344,489`). 등록 존재 및 Node Board 재정렬 검증 통과와 구분한다. 현행 검사기 미지원 문법에 따른 baseline 실패이며 이번 단계에서 제품 JS/검사기를 수정하지 않았다. Stage 4에 검사기 지원 또는 검사 가능한 표현 정합화 범위를 포함한다.

### 6.1 HrGroup 실패 기준 목록

| 클래스 | 실패 메서드 | 주요 위치/종류 |
| --- | --- | --- |
| ServiceTest | changeParentOrder_shouldRejectSelfParentBeforeSaving | 244행 null-unboxing |
| ServiceTest | add_shouldRejectUnknownGroupTypeBeforeSaving | 앞선 244행 이후 UnfinishedVerification |
| ServiceTest | changeParentOrder_shouldRejectDescendantParentBeforeSaving | 앞선 matcher 상태로 InvalidUseOfMatchers |
| ServiceTest | changeParentOrder_shouldRejectPreOidFromDifferentParentBeforeSaving | 334행 null-unboxing |
| ServiceTest | edit_shouldRejectUnknownGroupTypeBeforeLoadingOrSaving | 앞선 334행 이후 UnfinishedVerification |
| ServiceTest | repairDeptFullPath_shouldRequestRecalculationForDeptOnly | 앞선 matcher 상태로 InvalidUseOfMatchers |
| ServiceTest | changeUseYn_shouldDisableSelfAndChildrenAndPublishUseYnChange | 133행 NullPointerException |
| ServiceTest | changeParentOrder_shouldRejectSelfPreOidBeforeSaving | 295행 null-unboxing |
| LifecyclePolicyTest | changeUseYn_shouldAllowVgDisableWhenGroupUserExists | 185행 NullPointerException |
| LifecyclePolicyTest | changeUseYn_shouldDisableDeptTreeWhenNoRepresentativeDeptExists | 149행 NullPointerException |
| LifecyclePolicyTest | changeUseYn_shouldRejectDeptTreeDisableWhenDescendantRepresentativeDeptExists | 128행 AssertionFailedError |
| LifecyclePolicyTest | changeUseYn_shouldRejectDeptDisableWhenCurrentRepresentativeDeptExists | 103행 AssertionFailedError |

이는 #87 Stage 3/5에서 기록한 실패 분류·위치와 같다. #85에서 HrGroup 수정은 하지 않았다. Mockito 후속 오류를 서로 독립된 제품 결함 12개로 단정하지 않는다.

```bash
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsTaxonPathTest
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsTaxonGqlControllerTest
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest
./gradlew :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsTaxonPersistenceTest
node --test scripts/test-cms-page.cjs
bash scripts/verify-cms-webui.sh
graphify update .
```

### 6.2 추가한 증거

- 서비스 테스트: standalone move EDIT 1회 assertion 강화, 명시 부모 변경 edit의 EDIT 2회와 각 DTO 이름 확인, parent 누락 edit의 루트 요청·저장/이벤트 2회 확인. 제품 동작을 고친 테스트가 아니라 현행을 기록한 것이다.
- JPA 테스트: 전용 H2 안전 설정·삭제 전 실제 URL assertion. null parent 일반 edit 후 독립 repository 재조회에서 기존 부모가 남는 현행을 확인하는 사례 추가.
- 서비스 mock의 루트 DTO 반환과 실제 저장의 부모 유지가 다르므로 기존 루트 이동이 정상이라고 결론내리지 않는다. 구조 전용 null 저장의 필요성을 보여주는 근거다.
- parent 누락 characterization은 현행 문서화용이다. 승인 후 의미를 변경할 때 이 테스트도 새 계약 검증으로 명시적으로 전환하며, 기존 결과를 그대로 만족시키려고 결함을 재현하지 않는다.

### 6.3 정적 검사·그래프·증거 한계

- 변경 테스트 2파일의 `git diff --check` 및 신규 계획/보고서 문서의 공백 검사는 통과했다. 기존 사용자 todo 말미의 공백/빈 줄은 보존했으며 전체 diff 공백 검사가 깨끗하다고 주장하지 않는다.
- `graphify update .` 성공: 66,497 노드·122,012 엣지·5,561 커뮤니티. 추출 경고 225건, 크기 제한으로 HTML 생략. AST 갱신이며 문서 의미 전체 추출·기능 검증을 뜻하지 않는다.
- Stage 4 정확한 기존 명령을 확인했다: `node --test scripts/test-cms-page.cjs`, `bash scripts/verify-cms-webui.sh`. 후자는 위 baseline 1건 해소 범위를 포함해 다시 검증한다.
- 압축은 `./gradlew :now-cm:now-cm-webui:minifyJsInfos :now-cm:now-cm-webui:minifyJsUI`를 사용한다. `build.gradle:175~245`의 Closure Compiler 경로를 확인했으며 실제 실행은 JS 변경 단계에서만 한다. 생성 dist/map은 쓰기 산출물로 diff를 검토한다.
- 현재 검증은 기존 정책 기준선이다. 신규 컬럼·초기화·전체 자손 rollback·실제 REST/GraphQL 왕복·실화면은 아직 구현/검증하지 않았다. 제안 계약을 이미 달성한 성과로 취급하지 않는다.

## 7. 다음 단계 승인 요청

1. Stage 1 결과와 기존 실패·미검증 수용, 테스트/문서 변경의 커밋 승인.
2. §4 DBML 최종안: BIGINT 순서·깊이, nullable 초기 전환, VARCHAR(1000), 회사+부모+순서 비유일 인덱스.
3. §3의 의미 변경: 순서 명시 관리, 부모 null 누락 유지·공백/명시 move 루트, 감사 서버 강제, REST 구조 쓰기 미지원 시 fail-closed.
4. 위 계약을 기준으로 Stage 2 DBML 선반영 및 DTO/Repository/JPA 전환 착수 승인.

실제 데이터 작업·운영 DDL·서버 조작·merge·push·이슈 종료는 요청 범위에 포함하지 않는다. 승인 전 다음 단계로 진행하지 않는다.
