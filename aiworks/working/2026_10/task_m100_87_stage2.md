# Board 공통 Tree 전환 Stage 2 완료보고서

## 1. 작업 식별·승인 경계

- 이슈: [#87](https://github.com/NowOne/now-msa/issues/87), `V1.0.0` / `m100`
- 브랜치: `local/task87`
- 수행·구현계획서: `aiworks/plans/2026_10/task_m100_87.md`, `task_m100_87_impl.md`
- Stage 1 보고서: `aiworks/working/2026_10/task_m100_87_stage1.md`
- Stage 1 보고 후 받은 작업지시자의 `승인`을 결과 승인 및 Stage 2 진행 승인으로 기록했다. Stage 1 그래프 갱신 완료 결과도 보고서에 반영했다.
- Stage 2 범위인 DTO/Input·Repository·JPA 기반 전환, 필수 구현체 동기화와 저장 검증을 수행했다.
- 보고서 제시 시 커밋과 Stage 3 전환은 미실행 상태였다. 이후 작업지시자의 별도 `승인`으로 Stage 2 결과·Stage 1/2 단계별 커밋·Stage 3 착수를 승인받았다.

## 2. 요약

1. Board DTO/Input을 공통 Tree로 전환하고, Java `Integer` 깊이와 기존 DB `BIGINT` 사이의 검증·변환을 명시했다.
2. 회사 범위 구조 저장·형제 순서 변경·자손 경로/깊이 갱신 계약을 구현했다.
3. 새 구조 저장에서 루트 부모의 실제 `NULL` 반영과 일반 부분 수정의 null 미변경을 구분했다.
4. 회사 없는 Tree 쓰기와 Board에 적용하지 않는 공통 상태 전파/정책 조회를 명시적으로 거부했다.
5. 관련 모듈 컴파일과 **Java 144건**이 통과했다. 테스트에는 DTO 계약 5건과 JPA 신규 14건이 포함된다.
6. DBML·Entity 컬럼·공통 Tree 제품 소스·GraphQL schema·화면 코드는 변경하지 않았다. 생성 테스트·DB 보정·배포도 실행하지 않았다.

## 3. 구현 내용과 파일

### 3.1 DTO/Input 공통 Tree 적용

파일: `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsBoard.java`

- `DTO extends CmmTree.DTO`, `Input extends CmmTree.Input` 적용.
- 직접 선언한 parentOid/sortOrder/nodeDepth/fullPath를 제거하고 상속 필드를 사용한다.
- 기존 Input→DTO 변환은 상속 Tree 필드와 Board 업무·감사 필드를 보존한다.
- DTO `getUseYn()`은 null 상태면 null, ENABLED면 Y, 다른 상태면 N이다. builder/Input의 독립 useYn 값으로 itemStatus를 바꾸지 않는다.

새 테스트: `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/dto/CmsBoardTreeContractTest.java` (5건)

### 3.2 Repository·JPA 기반

파일:

- `now-cms/now-cms-persistence/src/main/java/com/nowone/cms/persistence/CmsBoardRepository.java`
- `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsBoardJPAdapterRepository.java`
- `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/repository/CmsBoardJPARepository.java`

적용한 계약:

```java
CmsBoard.DTO updateTreePosition(CmsBoard.DTO dto);
int plusChildSortOrder(String compOid, String parentOid, long sortOrder, int value);
int updateChildrenPath(String compOid, String oldFullPath, String newFullPath, int depthOffset);
```

- `CmsBoardRepository`는 `CmTreeRepository`를, JPA Adapter는 `AbstractTreeJPAAdapter`를 사용한다. 공통 전파 native query는 연결하지 않고 Board 계약으로 대체/거부한다.
- 깊이 변환은 null을 보존하며 0~8만 허용한다. 기존 DB의 음수·9 이상·Integer 범위 초과 값을 truncation하거나 임의 보정하지 않는다.
- `updateTreePosition`은 회사+OID로 대상을 확인하고 구조 필드만 저장한다. 부모는 빈 값까지 null로 정규화하며, 같은 회사 부모의 실제 경로와 새 경로/깊이 일치를 확인한다. 운영자·기본 게시판·이름·slug·상태 등 업무 필드는 덮어쓰지 않는다.
- 구조 저장 시 지정된 updateUser와 현재 updateTime을 반영한다. 일반 `edit`의 부분 수정 규칙은 유지한다.
- 형제 일괄 갱신의 JPQL은 회사+부모+기준 순서 조건을 포함한다. 루트는 `IS NULL` 조건이다. 사전 검사로 overflow·음수 결과를 거부하고, bulk update 전 flush 및 후 clear로 영속성 문맥의 오래된 값을 피한다.
- 자손 갱신은 먼저 이동된 기준 노드가 회사와 신규 경로/깊이에 일치하는지 확인한다. 회사와 이전 prefix의 `/` 경계로 자손만 선택하고 모든 경로/깊이를 검사한 뒤 부모부터 갱신한다.
- 자손의 실제 부모 관계 불일치가 갱신 도중 확인되면 Adapter의 전체 호출이 롤백된다.
- 회사 없는 형제 쓰기/이전 경로 없는 자손 쓰기, 공통 상태 전파와 상태 정책 count는 미지원 오류로 거부한다. 비전파 단건 상태 변경으로 조용히 대체하지 않는다.
- JPA `lockByOid`는 저장된 회사로 범위를 확인해 기존 비관적 잠금 query를 호출한다. 잠금 수명은 호출자의 DB 트랜잭션에 종속된다.

경로 조회 보강:

- 후행 `/` prefix는 자기 자신을 제외한 자손 조회로 처리한다. 기존 서비스가 보낸 `/old/path/`에 query가 다시 `/%`를 붙여 실제 자손을 놓칠 수 있던 경계를 보강했다.
- SQL LIKE 대신 JPQL `locate(prefix + '/', fullPath)=1`로 세그먼트 경계를 검사한다. `%`를 포함한 OID가 SQL wildcard로 해석되지 않음을 테스트했다.

### 3.3 필수 REST 구현체 동기화

파일:

- `now-cms/now-cms-persistence-rest/src/main/java/com/nowone/cms/persistence/rest/CmsBoardRestRepository.java`
- `now-cms/now-cms-persistence-rest-controller/src/main/java/com/nowone/cms/persistence/rest/controller/CmsBoardRestRepositoryController.java`

- Tree REST Adapter/Controller 상속과 새 회사 범위 계약을 동기화했다.
- 새 persistence 라우트는 `updateTreePositionCmsBoard`, `plusScopedChildSortOrderCmsBoard`, `updateScopedChildrenPathCmsBoard`다. 회사 값과 정수 인자를 전송한다.
- 회사 없는 쓰기 및 공통 상태 전파/정책 조회는 Adapter에서 거부하고 새 상태 전파 라우트는 노출하지 않는다.
- Board REST의 `lockByOid`는 요청 간 잠금 미보장을 명시하는 예외를 던진다. 공통 REST base의 기존 no-op을 전역 변경한 것은 아니다.
- 이 변경은 신규 Repository 계약 때문에 필요한 구현체 동기화다. **실제 HTTP 왕복 및 REST 전체 업무 흐름은 Stage 4에서 검증한다.**
- 기존 `existsBySlug/countDefault`의 응답 타입 정합화도 Stage 4에 남아 있다. 이번 단계에서 해결했다고 주장하지 않는다.

### 3.4 서비스·기존 테스트의 타입 동기화

파일:

- `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsBoardService.java`
- `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/DefaultCmsBoardServiceTest.java`
- `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentBoardServiceTest.java`

기존 서비스의 깊이 계산 지역변수/인자와 테스트 builder/기대값을 Integer에 맞췄다. 공통 Tree 서비스 상속이나 add/edit/move/reorder 업무 흐름 전환은 Stage 3 범위이므로 여기서는 수행하지 않았다.

## 4. 저장 검증과 입증 범위

대상: `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsBoardPersistenceTest.java`

기존 21건에 다음 14건을 추가했다.

| 검증 | 결과 |
| --- | --- |
| 구조 저장 후 flush/clear/재조회에서 부모 NULL·경로·깊이·순서 확인, 업무 값 보존과 감사 사용자/시간 확인 | 통과 |
| 일반 부분 수정은 누락 parentOid를 루트 명령으로 취급하지 않음 | 통과 |
| 다른 회사 대상/부모로 구조 저장 거부 | 통과 |
| 두 회사 루트와 자식이 섞여 있어도 요청 회사의 루트만 순서 변경; Board 타입은 분리하지 않음 | 통과 |
| 회사 누락 쓰기 및 무회사 Tree 쓰기·공통 상태 전파/count 거부 | 통과 |
| 정렬 overflow/음수 결과 거부 및 부분 변경 없음 | 통과 |
| 후행 `/`의 자손 전용 조회 | 통과 |
| 경로의 SQL wildcard 미해석 | 통과 |
| null/0/8 깊이 왕복과 Entity BIGINT(Long) 보존 | 통과 |
| 음수/9/Integer 범위 초과 저장 깊이 읽기 거부 | 통과 |
| 음수/9 DTO 깊이 저장 거부 및 row 미생성 | 통과 |
| 자손 경로 갱신에서 회사·세그먼트 경계 보존, 타회사/공통 prefix 형제 불변 | 통과 |
| 루트 이동의 음수 depthOffset 적용 후 자손 경로/깊이 재조회 | 통과 |
| 첫 자손 저장 후 뒤 자손의 실제 부모 불일치로 실패하면 앞선 자손 저장도 롤백 | 통과 |

**중요한 한계:** 위 검증은 새 Repository/JPA 기본 연산을 대상으로 한다. 현재 서비스의 기존 `move`가 새 구조 저장을 사용하는지, 대상·형제·자손을 서비스 단일 트랜잭션에서 모두 롤백하는지는 Stage 3에서 별도로 입증해야 한다. 동시 요청 간 트리 구조 직렬화와 실제 운영 DB 보장은 이번 테스트 결과에 포함하지 않는다.

## 5. 실행 명령·결과

### 5.1 관련 모듈 컴파일

```bash
./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava :now-cms:now-cms-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava --console=plain
```

`BUILD SUCCESSFUL`. 의존하는 persistence/service/GraphQL interface도 함께 컴파일되었다. 이후 JPA 정렬 사전 검사 보강은 아래 최종 JPA 테스트에서 다시 컴파일·검증했다.

### 5.2 대상 테스트

```bash
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.dto.CmsBoardTreeContractTest --tests com.nowone.cms.cmm.util.CmsBoardPathTest :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsBoardGqlControllerTest --console=plain
```

위 실행 통과 후 정렬 overflow/음수 결과와 Adapter 자손 호출 롤백을 보강하고, 변경된 JPA 대상만 다시 실행했다.

```bash
./gradlew :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest --console=plain
```

| 테스트 클래스 | 최종 유효 건수 | 실패/오류/skip |
| --- | ---: | --- |
| CmsBoardTreeContractTest | 5 | 0/0/0 |
| CmsBoardPathTest | 28 | 0/0/0 |
| CmsBoardPersistenceTest | 35 | 0/0/0 |
| DefaultCmsBoardServiceTest | 34 | 0/0/0 |
| DefaultCmsContentBoardServiceTest | 24 | 0/0/0 |
| CmsBoardGqlControllerTest | 18 | 0/0/0 |
| 합계 | **144** | **0/0/0** |

- 각 모듈 `build/test-results/test/TEST-{정확한 FQCN}.xml`에서 건수·실패·오류·skip을 확인했다.
- 2026-10-27 11:37 KST 대상 실행과 11:39 KST 최종 JPA 실행 결과를 조합했다. 변경되지 않은 경계의 증거만 재사용했다.
- Stage 1의 Node 8건은 화면 코드가 바뀌지 않아 재실행하지 않았다. 이 144건에 Node 건수를 합산하지 않는다.
- JPA 테스트는 Stage 1의 전용 H2 설정과 삭제 전 URL 검사를 유지한다. 실행 서버/외부 DB를 사용하지 않았다.
- Gradle/JVM/ModelMapper 기존 경고는 있었으나 실패는 없다. 의존성 업그레이드는 하지 않았다.

### 5.3 변경·그래프 확인

- `git diff --check` 통과.
- `graphify update .` 완료. 66,245 nodes·121,404 edges·5,564 communities로 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다. 기존과 같은 label 누락 등 225개 추출 경고가 있었고, 그래프 규모 제한으로 HTML은 생성하지 않았다.
- DBML/Entity 컬럼과 공통 Tree 제품 소스는 무변경이다. `now-cm-gen:test`, 루트 build/test, 소스 재생성은 실행하지 않았다.
- Spring Data JPA 공식 문서의 bulk update/영속성 문맥 정리 기준을 참고했다(Context7 4.1.2 자료, 프로젝트는 4.1.1). 실제 프로젝트 동작은 위 테스트 결과로 확인했다.

## 6. 다음 단계·미검증 사항

Stage 3 승인 후:

- 공통 Tree의 회사 인자 helper와 Board 서비스 상속/업무 흐름 전환
- 회사별 마지막 순서 계산, 새 재정렬, 대상/부모/앞 형제 검증
- 기존 서비스 move/edit에서 새 구조 저장을 사용하고 전체 서비스 트랜잭션 롤백 검증
- Board 정책·기본 게시판·이벤트/감사 문맥 회귀 확대

Stage 4/5 잔여:

- REST 실제 왕복, 기존 Boolean/Long 응답 정합화, GraphQL schema Long scalar/Integer 변환 검증
- 로그인 회사의 전체 변경 권한, 기존 operation 보존 및 재정렬 화면 연결
- HrGroup/Taxon 영향 회귀, 기존 데이터 점검·보정 방안, 실제 Tree/복합 화면 검수
- #86의 REST 다중 요청 원자성은 여전히 미보장. 새 persistence 라우트만으로 해결하지 않았음

Stage 2 결과·Stage 1/2 단계별 커밋·Stage 3 착수를 승인받았다. Stage 1의 테스트 격리 변경과 해당 보고서·계획서는 `b35c0d8b2`로 커밋했다. Stage 2는 남은 해당 단계 소스·테스트와 본 보고서·오늘 할 일을 함께 커밋한다. 사용자 scratch 자료는 포함하지 않는다. merge·push·이슈 종료는 별도 승인 없이 수행하지 않는다.
