# Taxon 공통 Tree 전환 Stage 3 — 서비스·실제 트랜잭션 검증

## 1. 결과와 승인 경계

- 보고 후 작업지시자의 `승인`으로 Stage 3 결과·커밋 및 Stage 4 착수를 승인받았다. 아래 미커밋·승인 대기 표현은 보고 당시 상태다. Stage 4 커밋·Stage 5 착수는 별도 승인 대상이다.

- 이슈 #85 / `V1.0.0`(`m100`), 브랜치 `local/task85`.
- Stage 2 결과·커밋 및 Stage 3 착수 승인 후 Stage 2를 **`2a6940082`**로 커밋했다.
- 서비스 Tree 상속·서버 구조 계산·재정렬·회사별 초기화 방어·REST 구조 쓰기 조기 차단을 연결했다. 선택 Java **253건 모두 통과**했다.
- **Stage 3 변경은 미커밋이며 Stage 4는 미착수다.** GraphQL/WebUI 연결 전이므로 전체 기능 배포 완료로 판정하지 않는다.
- 실제 DB/서버/브라우저·운영 데이터/DDL은 변경하지 않았다. 테스트는 전용 in-memory H2와 웹 리스너 없는 Spring 컨텍스트에서 수행했다. GenTest 실행/선언 동기화·merge·push·이슈 종료는 하지 않았다.

## 2. 변경 계약

### 2.1 공통 Tree 재사용과 구조 쓰기

- `CmsTaxonService`는 `CmTreeService`, `DefaultCmsTaxonService`는 `AbstractTreeService`를 상속한다.
- #87에서 추가한 회사 범위 `getLastChild`→`nextSortOrder`와 DTO 기반 `prepareTreePosition`, 기존 `validateTreeMove`를 재사용한다. **공통 Tree 제품 코드·Board/HrGroup 소스는 미변경**이다.
- add: 회사+부모의 마지막 순서 뒤에 추가하며 클라이언트 sortOrder/nodeDepth/fullPath를 신뢰하지 않는다.
- move: 기존 순서값을 유지하고 대상·자손의 OID 경로와 깊이를 갱신한다. 자기/자손 부모·비활성 부모·회사 불일치를 거부한다.
- `changeParentOrder(request,parentOid,preOid)`: 회사·대상·수정 사용자만 사용하고 나머지는 DB에서 읽는다. preOid=null은 첫 위치, 지정 시 같은 회사·새 부모의 앞 형제 다음 위치다. 타입으로 형제 범위를 나누지 않는다.
- 무회사 재정렬·공통 자손 경로 갱신·useYn 상태 전파 진입점은 미지원 예외로 차단한다. 과거 부모 추적 기반 이동 판정은 제거하고 검증된 저장 경로와 공통 이동 검사를 사용한다.

### 2.2 회사 전체 초기화 검사

- 구조 쓰기 전에 `listAll(compOid)`의 raw DTO로 회사 전체를 검사한다. 표시용 Tree의 관용적인 순환 루트화 결과를 보정 입력으로 쓰지 않는다.
- 순서 null/음수, 잘못된 OID/경로/깊이, 부모 누락, 부모 경로와 불일치한 경로, 중복 OID를 거부한다. 기본 depth=0/order=0만 있는 path=null 행도 거부한다.
- 공백 루트 저장 데이터는 자동 수정하지 않는다. 기존 데이터 전환 단계에서만 승인된 정규화를 수행한다.
- 대상과 모든 자손의 이동 후 경로·깊이를 저장 전에 검사한다. 최대 깊이는 **16**이며 Board의 8을 복사하지 않았다. 유효 OID 최대 50자×17단계는 867자로, 길이1000 제한과 함께 적용한다.
- 같은 회사의 무관한 미초기화 행도 구조 쓰기를 막지만, 다른 회사의 미초기화 행은 막지 않는다.
- 전체 검사 비용은 회사 행 수에 비례한다. 대규모 데이터 성능이나 동시 쓰기의 일관된 snapshot을 이번 테스트로 보장하지 않는다.

### 2.3 부분 수정·이벤트·감사·정책

- 승인된 의미 변경: edit의 parentOid null/누락은 현재 부모 유지, 명시적 공백은 루트 이동이다. move의 parent=null은 계속 루트 명령이다.
- 일반 edit는 저장 구조와 기존 생성/삭제 감사 값을 유지한다. 구조/생성자/삭제 감사 필드 위조를 막고, 변경된 업무 필드와 수정 사용자만 반영한다.
- standalone move EDIT **1회**, 명시 부모 변경 edit는 기존 순서대로 이전 이름의 move EDIT + 최종 이름의 edit EDIT **2회**, 부모 누락 edit는 이제 EDIT **1회**다. 신규 재정렬은 대상 EDIT 1회이며 내부 형제/자손의 추가 업무 이벤트는 없다.
- 작업 사용자 전달을 위해 move/enable/disable의 DTO 요청 overload를 추가했다. 기존 회사+OID 메서드는 유지한다. 로그인 회사·사용자 강제와 새 overload의 외부 연결은 Stage 4에 남겼다. **이 단계만으로 인증 경계가 완성됐다고 주장하지 않는다.**
- slug 사전 중복 검사, 슬러그 기반 조회 path·Long depth·children, 상태 비전파 및 기존 물리 삭제를 유지한다. 물리 삭제 후 자손이 남아 고아가 되면 이후 회사 구조 검사는 실패할 수 있으며 자동 삭제/루트화하지 않는다.

### 2.4 JPA와 REST의 구분

- 구조 진입은 `lockByOid(null)`로 REST의 명시적 미지원 여부를 확인한다. JPA의 null 호출은 잠글 부모 row가 없는 루트이므로 no-op이며, REST는 null도 예외를 던진다.
- JPA 대상은 회사 범위 getForUpdate로 잠그고, 부모는 회사·상태를 확인한 후 잠금을 시도한다. 임의 타회사 OID를 먼저 무회사 잠금하는 경로는 사용하지 않는다.
- REST add/move/reorder는 첫 HTTP 호출 전, 부모 변경 edit는 읽기/검증 이후 **첫 저장 전** 거부된다. 일반 업무 edit·읽기·단일 repository 왕복은 별개다.
- 루트 형제 집합에는 잠글 부모 row가 없으며 모든 동시 이동/재정렬의 직렬화는 미보장이다. REST 다중 요청 원자성은 여전히 #86이며 새로운 분산 명령을 구현하지 않았다.

## 3. 검증 설계와 실제 증거

검증 담당은 현재 세션이다. Mock 정책 테스트와 실제 JPA 증거를 분리했고 새 라이브러리/운영 진단 API 없이 테스트 전용 실패 주입만 추가했다.

| 주장 | 최소 증거·결과 |
| --- | --- |
| 서버 구조 계산·범위 | 두 회사/복수 타입/다중 루트/자손 fixture에서 proxy 서비스 호출 후 새 TransactionTemplate·EntityManager.clear 재조회 |
| 부분 수정·업무 보존 | 누락 부모 유지·공백 루트·위조 구조/감사 입력, 저장 이름/상태/생성자/삭제 감사 확인 |
| 초기화 방어 | 같은 회사의 unrelated path=null/default0, 부모-경로 불일치 거부 및 DB 불변. 다른 회사의 legacy 행은 영향 없음 |
| 깊이/순서 경계 | 정상 조상 체인 depth15 아래 depth16 leaf 추가 성공, 자손 포함 depth17 이동/재정렬 사전 거부. 마지막/앞 형제/증가 대상 Long.MAX_VALUE 거부 |
| 회사·부모 검증 | 타회사 대상/부모/앞 형제, 다른 부모의 앞 형제, 자기/자손 부모, 비활성 부모 거부 |
| 전체 DB rollback | 형제 증가·대상 이동·첫 자손 저장 후 다음 자손에서 실패. 실제 형제 UPDATE 2건과 flush된 첫 자손 새 경로를 확인한 뒤 새 트랜잭션에서 원복 확인 |
| 후속 실패 rollback | 모든 자손 저장/flush 이후 실패, 부모 변경 뒤 최종 업무 저장 실패에서 대상/자손/업무 값 원복 |
| 이벤트의 한계 | 최종 업무 저장 실패 시 이미 호출된 move EDIT 1회는 남음. DB rollback이 발행 호출 취소/commit-after 전달을 뜻하지 않음을 명시 |
| 기존 외부·매핑 정책 | 기존 GraphQL controller 17건, ContentTaxon 21건, 기존 Taxon JPA 계약 포함 31건 회귀. 신규 실제 이동 fixture에 리비전 매핑 자체를 추가한 증거는 아님 |
| REST 조기 차단 | 실제 Taxon REST 구현체+mock RestClient로 slug 있는 루트 add/move/reorder 무HTTP 거부. 별도 서비스 Mock 테스트로 부모 변경 edit의 저장 무호출 확인 |

### 3.1 실제 트랜잭션 fixture

- 신규 파일: `now-cms/now-cms-webmvc-server/src/test/java/com/nowone/cms/persistence/jpa/CmsTaxonTreeTransactionTest.java`.
- 전용 URL: `jdbc:h2:mem:cms_taxon_tree_stage3;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE`. 일괄 삭제 전에 JDBC metadata의 정확한 DB URL을 확인한다.
- config location을 테스트 전용으로 고정하고 SQL init을 끈다. 테스트 메서드 자체는 `@Transactional`이 아니며 서비스 AOP proxy 여부를 assertion한다.
- 테스트 전용 Adapter 하위 클래스에서 실패 지점을 제어한다. 정상 계산·실제 JPA 쓰기는 제품 구현을 사용하고, 지정 자손/자손 저장 이후/업무 저장에서만 예외를 넣는다.
- 초기 실행의 실패 3건은 주입한 IllegalStateException이 repository 예외 번역으로 InvalidDataAccessApiUsageException에 감싸지는 것을 테스트가 예상하지 못한 문제였다. 번역된 예외와 원인·메시지를 함께 검사하도록 수정한 후 전부 통과했다. 제품 예외 번역을 우회하거나 assertion을 삭제하지 않았다.

### 3.2 최종 선택 결과

| 테스트 | 실행/통과 |
| --- | ---: |
| CmsTaxonTreeTransactionTest | 22/22 |
| CmsBoardTreeTransactionTest | 12/12 |
| DefaultCmsTaxonServiceTest | 42/42 |
| DefaultCmsContentTaxonServiceTest | 21/21 |
| DefaultCmsBoardServiceTest | 49/49 |
| DefaultCmsContentBoardServiceTest | 24/24 |
| CmsTaxonPersistenceTest | 31/31 |
| CmsBoardPersistenceTest | 35/35 |
| CmsTaxonGqlControllerTest | 17/17 |
| **합계** | **253/253** |

- 단계 내 반복 실행은 중복 합산하지 않았다. JPA 66건은 null 루트 잠금 처리 반영 후의 이번 단계 실행 결과를 재사용했다. 최종 서비스/실통합/GraphQL 선택은 최종 제품 변경 후 재실행했다.
- CMM 경로/변환·REST 저장 계약은 변경하지 않아 Stage 2 증거를 재사용하며 위 합계에 더하지 않았다.
- HrGroup 기존 실패 12/19 및 WebUI 정적 검사기의 기존 실패 1건은 이번 단계에서 고치거나 재실행하지 않았다. 전체 저장소 테스트가 green이라는 의미는 아니다.

### 3.3 실행 명령·로그

신규 서버 test task는 먼저 동일 선택의 `--dry-run`으로 생성 테스트 미포함을 확인했다. 기존 선택은 앞 단계의 task 안전 확인을 재사용했다.

```bash
./gradlew :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.jpa.CmsTaxonTreeTransactionTest --tests com.nowone.cms.persistence.jpa.CmsBoardTreeTransactionTest --console=plain
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest --console=plain
./gradlew :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsTaxonPersistenceTest --tests com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest --console=plain
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsTaxonGqlControllerTest --console=plain
git diff --check
graphify update .
```

- 최종 Gradle 선택 모두 종료 코드 0, 관련 모듈·기존 테스트 전체 소스 컴파일 성공. `git diff --check` 통과.
- 실행 로그: 세션 임시 디렉터리 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/`의 `t85_s3_transactions_verified.log`, `t85_s3_services_verified.log`, `t85_s3_jpa.log`, `t85_s3_gql_regression.log`. 실패 재현 로그는 `t85_s3_transactions.log`로 구분한다.

## 4. 잔여·승인 요청

- Stage 4: GraphQL 로그인 회사/감사 강제·Tree 필드/scalar·재정렬, REST Boolean/실제 HTTP 왕복, WebUI와 dist/map, 정적 검사기 미지원 문법 처리.
- Stage 5: 기존 데이터 전환/복구 리허설, 실제 환경의 별도 승인과 실화면. 운영 DDL/데이터 수정·서버 기동/재시작은 여전히 별도 승인 대상이다.
- **Stage 3 결과·커밋 및 Stage 4 착수 승인을 요청한다.** Stage 3 변경과 이 보고서는 승인 후 같은 타스크 커밋에 포함한다.
