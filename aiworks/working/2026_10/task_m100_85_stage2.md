# Taxon 공통 Tree 전환 Stage 2 — DBML·DTO·저장 계약 정합화 보고서

## 1. 결과·승인 경계

- 보고 후 작업지시자의 `승인`으로 Stage 2 결과·커밋 및 Stage 3 착수를 승인받았다. 아래 미커밋·승인 대기 표현은 보고 당시 상태다. Stage 3 커밋·Stage 4 착수는 별도 승인 대상이다.

- 이슈 #85 / `V1.0.0`(`m100`), 브랜치 `local/task85`
- Stage 1 결과·커밋·DBML 최종안·정렬/부분수정/REST 제한 및 Stage 2 착수 승인 후 Stage 1을 `b98e8993a`로 커밋했다.
- 승인된 DBML을 먼저 반영하고 DTO/Input·Entity·Repository/JPA·REST 구현체를 Tree 계약으로 정합화했다. 선택 Java **235건 통과**, 관련 제품 모듈 컴파일 성공.
- **Stage 2 변경은 미커밋이며 Stage 3 서비스 전환은 미착수다.** 이번 단계 단독으로 Taxon 전체 구조 쓰기가 완성됐거나 배포 가능하다고 판정하지 않는다.
- 운영 DB·실서버·실화면에 접근하거나 데이터/DDL을 적용하지 않았다. GenTest·루트 test/build·생성기 전체 테스트를 실행하지 않았다. merge·push·이슈 종료도 하지 않았다.

## 2. 실제 변경

### 2.1 DBML 선반영

`docs/db/dbml/cms.dbml`의 `now_cms_taxon`에 다음을 추가했다.

| 항목 | DBML·Entity 대응 |
| --- | --- |
| sort_order | nullable BIGINT, DB 기본값 0, Entity Long |
| node_depth | nullable BIGINT, DB 기본값 0, Entity Long |
| full_path | nullable VARCHAR(1000), Entity `@Size(max=1000)` |
| 인덱스 | 비유일 `(comp_oid, parent_oid, sort_order)`, `idx_now_cms_taxon_comp_parent_sort` |

- 기존 parent/status/slug 인덱스·공통 감사 컬럼을 유지했다. 새로운 UNIQUE/FK/상태 컬럼을 추가하지 않았다.
- `@ColumnDefault("0")`는 DDL 기본값 표현이다. ORM이 명시적 null을 insert할 때 자동으로 0이나 경로를 채운다는 의미가 아니다. 기존 데이터 초기화 완료 판정에도 사용할 수 없다.

### 2.2 DTO·경로·변환

- `CmsTaxon.DTO/Input`은 `CmmTree.DTO/Input`을 상속하고 parentOid 중복 선언을 제거했다. Input→DTO에 sortOrder/nodeDepth/fullPath를 포함했다.
- 공통 깊이는 Integer, 저장 깊이는 Long이다. 명시 변환은 null을 초기화 미완료 값으로 보존하고 음수·17 이상·Integer overflow를 좁히기 전에 거부한다.
- DTO useYn은 itemStatus에서 계산하며 별도 저장/상태 전파 계약으로 사용하지 않는다.
- 신규 `CmsTaxonTreePath`는 OID 저장 경로만 담당한다. `/` 시작·빈/공백/중복/50자 초과 세그먼트·깊이16·길이1000·depth 일치를 검사한다.
- 기존 `CmsTaxonPath`의 슬러그 조립과 `CmsTaxonTree`의 path/depth/children 응답 동작은 바꾸지 않았다. 기존 주석만 저장 경로와 구분하도록 갱신했다.

### 2.3 Repository·JPA

- `CmsTaxonRepository`→`CmTreeRepository`, `CmsTaxonJPAdapterRepository`→`AbstractTreeJPAAdapter`로 전환했다. 공통 기반 제품 코드는 변경하지 않았다.
- 신규 회사 범위 계약:
  - `updateTreePosition(dto)` — 명시적 parent null 저장, 순서·경로·깊이·수정 감사 값만 갱신
  - `plusChildSortOrder(compOid,parentOid,sortOrder,value)` — 회사·부모 범위, overflow/음수/미초기화 순서 방어
  - `updateChildrenPath(compOid,oldFullPath,newFullPath,depthOffset)` — 자신 제외, 전체 새 경로/깊이 선검증 후 부모부터 저장
  - `listByFullPathPrefix(compOid,prefix)` — 구분자 경계로 자신/자손 조회, 접미 `/`면 자신 제외
- 경로 조회는 LIKE wildcard에 기대지 않고 equality/locate+구분자를 사용해 `/r_%`와 `/r_%2`를 구분한다.
- 구조 저장에서 대상·부모 회사 범위와 부모 유래 expectedPath를 확인한다. dto의 업무 필드·상태는 무시해 저장된 이름/slug/상태 등을 보존한다.
- 일반 edit는 새 sortOrder/nodeDepth/fullPath 입력을 반영하지 않는다. null 부모를 생략하는 기존 일반 edit 동작은 유지하며, 루트 명령은 구조 전용 저장으로 분리한다. 서비스의 부모 누락 해석 변경은 Stage 3이다.
- 무회사 순서/자손 갱신·공통 상태 전파/상태 정책 조회는 명시적 미지원으로 거부한다. JPA `lockByOid`는 실제 잠금 조회를 사용하되 회사 권한 검사와 서비스 트랜잭션을 대체하지 않는다.
- listAll/listByParent는 sortOrder 우선·기존 업무키/OID fallback, listByType은 기존 업무 정렬을 유지한다. 조회 시 legacy null 순서는 nulls last다. 초기화는 별도 승인된 절차로 수행해야 한다.

### 2.4 REST 구현체 동기화

- `CmsTaxonRestRepository`→`AbstractTreeRestRepository`, Tree 값 변환 및 신규 회사 범위 계약을 구현했다.
- controller에 updateTreePosition/listByFullPathPrefix/plusScopedChildSortOrder/updateScopedChildrenPath 엔드포인트를 추가했다. CMS 서버의 repository 호출 경계는 유지했다.
- 무회사 구조 갱신과 공통 상태 전파는 거부한다. `lockByOid`는 null 루트 인자도 포함해 HTTP 호출 없이 `UnsupportedOperationException`을 던진다.
- **서비스 add/move/reorder/edit가 최초 저장 전에 이 거부를 만나도록 연결하는 것은 Stage 3이다.** 새 단일 repository endpoint는 업무 전체 원자적 명령이 아니며, 직접 여러 번 호출하는 경로를 안전하다고 활성화한 것이 아니다.
- 기존 `existsBySlug`의 DTO/Boolean 불일치는 아직 바꾸지 않았다. 실제 HTTP/JSON 왕복·스칼라 정합화는 Stage 4다. GraphQL operation/schema·WebUI도 이번 단계에 수정하지 않았다.

## 3. 기존 데이터 fixture·GenTest 분석

### 3.1 격리 구형 스키마 fixture

- 기존 안전 JPA 테스트 DB `jdbc:h2:mem:cms_taxon_task85`를 재사용하고 모든 일괄 삭제 전에 실제 URL을 확인했다.
- 별도 `jdbc:h2:mem:cms_taxon_legacy_task85` 연결에서 최소 구형 Taxon 테이블(oid/company/parent/slug)과 root/child row를 만들었다. 운영 테이블이나 DB에 적용한 것이 아니다.
- 3컬럼·인덱스 추가 후 기존 parent/slug 보존을 확인했다. 기존 child는 default depth=0, path=null이므로 **컬럼 추가≠초기화**임을 assertion으로 확인했다.
- 테스트 내 수동 경로/깊이 UPDATE 후 rollback하여 두 row의 path=null 원상복귀를 확인했다. H2 DDL은 트랜잭션 rollback 대상으로 간주하지 않는다.
- 이는 컬럼 추가·미초기화 상태·DML rollback을 검증한 최소 fixture다. 실제 스키마 전체 이관·회사별 자동 초기화 알고리즘·매핑 전체 복구·운영 DB별 DDL 리허설은 Stage 5에 남아 있다.

### 3.2 GenTest는 분석만 수행

읽기 전용 명령:

```bash
node /Users/nowone/.config/opencode/skills/dbml-gen/scripts/dbml-sync.mjs diff --table now_cms_taxon
```

- 대상: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsTaxonGenTest.java`
- 선언과 DBML 차이: sortOrder Long, nodeDepth Long, fullPath String(1000) **추가 3건**, 변경/삭제/치환 0건.
- 기존 생성 입력 덮어쓰기 범위를 확정하기 위해 분석 결과만 남겼고 선언·baseline 파일은 수정하지 않았다. 최초 생성 입력의 선언 동기화가 필요하면 해당 3필드만 별도 승인 후 반영하고 `compileTestJava`로 검증한다.
- DBML nullable/default/index는 실제 Entity에 직접 반영했다. 동기화 스크립트의 제안 한 줄을 nullable/길이 검토 없이 자동 복사하지 않았다. 기존 엔티티이므로 GenTest 재실행은 계속 금지다.

## 4. 검증 결과·증거 범위

| 선택 테스트 | 실행 | 통과 | 핵심 증거 |
| --- | ---: | ---: | --- |
| CmsTaxonTreeContractTest | 6 | 6 | 상속 Input/DTO·감사 필드 전달, 상태 useYn, 기존 slug 응답 분리, 867자/깊이16, 잘못된 path·depth overflow |
| CmsTaxonPathTest | 15 | 15 | 기존 슬러그 경로 유틸 보존 |
| CmsTaxonPersistenceTest | 31 | 31 | 기존17+추가14. 실제 구조 저장·범위·정렬·자손 rollback·legacy DDL fixture |
| CmsBoardPersistenceTest | 35 | 35 | 같은 CMS JPA context에서 기존 Board 저장 회귀 |
| DefaultCmsTaxonServiceTest | 36 | 36 | Stage 1 기준 계약 보존. 아직 신규 Tree 서비스 성공 증거 아님 |
| DefaultCmsContentTaxonServiceTest | 21 | 21 | 리비전 분류 매핑 기존 정책 회귀 |
| DefaultCmsBoardServiceTest | 49 | 49 | 기존 Board 업무 정책 회귀 |
| DefaultCmsContentBoardServiceTest | 24 | 24 | 기존 Board 매핑 회귀 |
| CmsTaxonRestContractTest | 1 | 1 | 미지원 잠금/무회사/상태 전파 명령이 RestClient 무호출로 거부됨 |
| CmsTaxonGqlControllerTest | 17 | 17 | 기존 controller 위임 계약 보존. 실제 schema/직렬화 왕복 근거 아님 |
| **합계** | **235** | **235** | 선택 집합 최종 실행 기준. 반복 실행 중복 합산 없음 |

### 4.1 JPA 증거 세부

- 구조 root 이동 후 새 TransactionTemplate에서 flush/clear/재조회하여 parent null·path·Long depth·순서·업무 상태·감사 보존 확인.
- 타회사 대상/부모·회사 누락·잘못된 expectedPath·depth 불일치·음수 순서 거부, 저장 불변 확인.
- stored depth가 Integer 범위를 넘으면 읽기 변환에서 거부, 미초기화 null은 null 유지.
- 다른 회사와 다른 부모의 순서는 불변, 다른 타입의 같은 회사/부모 형제는 같은 범위로 이동.
- Long.MAX_VALUE 순서 증가를 사전 거부하고 앞선 형제 순서도 바뀌지 않음 확인.
- 자손 경로·깊이 변경과 업무 값/순서 보존. 먼저 저장한 자손 이후 다른 자손의 부모 불일치로 예외를 발생시켜 Adapter 트랜잭션의 앞선 자손 저장 rollback 확인.
- OID 50자×17단계(867자) 구조를 실제 저장하고 depth16/길이를 재조회. depth17 거부.
- 이 증거는 **Adapter 경계**다. 서비스 대상+형제+자손 전체 업무 트랜잭션 rollback, concurrent 이동/정렬 안전성은 Stage 3 이후 별도 증거가 필요하다.

### 4.2 실행 명령

기존 테스트는 Stage 1에서 dry-run과 격리를 확인한 동일 task를 사용했다. 신규 REST test task도 dry-run으로 생성 테스트 미포함을 확인했다.

```bash
./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-service-default:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava --console=plain
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.dto.CmsTaxonTreeContractTest --tests com.nowone.cms.cmm.util.CmsTaxonPathTest
./gradlew :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsTaxonPersistenceTest --tests com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest
./gradlew :now-cms:now-cms-persistence-rest:test --tests com.nowone.cms.persistence.rest.CmsTaxonRestContractTest
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsTaxonGqlControllerTest
```

- 모든 대상 실행은 종료 코드 0이다. 컴파일에서는 기존 공통 모듈의 UP-TO-DATE를 재사용하고 변경 CMS 모듈은 재컴파일했다.
- 새 의존성은 추가하지 않았다. 서비스 제품 코드·공통 Tree 구현·HrGroup 소스를 변경하지 않아 HrGroup의 Stage 1 기존 실패 12/19는 재실행하지 않았다. 전체 회귀 통과로 판정하지 않는다.
- XML 결과는 마지막 선택으로 덮어써지므로 위 대상 외 테스트가 현재 XML에 없는 것을 성공/실패 판정에 사용하지 않는다.
- `graphify update .` 완료: 66,595 nodes, 122,324 edges, 5,586 communities. 기존 형식 추출 경고 225건이 남았고 그래프 크기로 HTML 생성은 생략됐다. 코드 그래프 갱신은 테스트 통과 증거와 구분한다.

## 5. 잔여·다음 단계 승인

- Stage 3: 서비스 공통화, 추가/이동/재정렬 서버 계산, 초기화 미완료 방어, 부모 누락 유지, 이벤트/감사 계약, REST 구조 쓰기 조기 거부, 서비스 전체 rollback.
- Stage 4: REST scalar/HTTP·실제 schema/GraphQL 회사 강제·WebUI 및 기존 정적 검사기의 미지원 문법.
- Stage 5: 실제 데이터 초기화 계획과 격리 리허설, 회귀·실화면. 운영 데이터 수정·DB별 DDL은 미실행이다.
- **Stage 2 결과·현재 변경의 커밋 및 Stage 3 착수 승인을 요청한다.** GenTest 선언 3필드 동기화가 필요하면 별도 대상을 지정해 승인받는다. 생성 테스트 실행은 포함하지 않는다.
