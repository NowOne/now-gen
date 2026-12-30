# 구현계획 v1 — 기존 검색·DataLoader 경계의 최소 수정 (#197)

## 1. 승인·범위

- GitHub NowOne/now-msa#197 / `V1.0.0`·`m100` / `local/task197`.
- 기준 HEAD `9bbd417acc86d50c388d90e960f74b15f5a5b50b`.
- 수행계획 v1의 D1·D2 승인 질문에 사용자 **“승인”**을 확인했다. 승인 대상 SHA-256은 `F98467BFDBD825A346B4C0E4DC01F46D558259EFC042F6E1ACFA22935E428657`다.
- 이 문서는 별도 구현계획이며 **아직 미승인**이다. 소스 수정·커밋은 없다.
- 사용자 규칙에 따라 단독 “승인” 문장만으로 Batch 모드 명시까지 추정하지 않는다. 수행계획은 승인 상태로 두되 Batch 승인 기록은 PENDING이며, 아래 실행 범위의 **명시적 Batch 승인**을 요청한다. 확정 전 자동 실행하지 않는다.
- 소스/구성7파일·추적문서7파일은 수행계획 §5 그대로다. 새 framework·공통 API·생산 의존성·인가·SDL·JPA·운영 설정은 추가/변경하지 않는다.

## 2. Stage1 — 기본 검색 정규화

작성 범위는 수행계획 §5의 공통 컨트롤러·신규 테스트·바인더 테스트·공통 controller build.gradle 4파일이다.

### 2.1 정규화 판정

`AbstractBaseQueryGqlController.toSearchParam`의 기존 null 거부 부분에 국한해 정규화한다.

- null이면 새 SearchInput.Param을 만든다.
- 비-null의 기본 빈 입력 판정은 다음 조건을 **모두** 만족하는 경우다.
  - columnList·params의 실제 유효 값·sortList가 비어 있다.
  - needPage=false, isAll=false, isOr=false.
  - page=0, size=10, offset=-1, limit=-1.
- 위 기본 입력은 **새 객체**로 대체해 needPage=true·page0·size10·isAllfalse로 설정한다. 입력 객체에 페이징 값을 덮어써 호출자 상태를 바꾸지 않는다.
- 그 외 입력은 기존 변환 경로를 그대로 사용한다. 명시적 isAll=true, 조건·정렬, 페이지/offset/limit 및 잘못된 입력의 기존 의미를 추가 해석하지 않는다.
- 이후 기존 isCompOid·필수 조건 추가 경로를 반드시 거친다. list/listWithPage/count의 서비스 위임 메서드는 그대로 유지한다.
- 저장소 검색에서 SearchInput.Param 서브클래스나 컨트롤러의 별도 toSearchParam override는 확인되지 않았다. 이 작업으로 사용자 확장 전반을 통제하는 계층은 만들지 않는다.

### 2.2 기존 페이징·count 계약

- JPA는 needPage=false이면 페이지를 적용하지 않는다. true이면 SearchParam/adapter의 기존 fallback으로 offset0·limit10이 된다. limit만 설정하는 안은 쓰지 않는다.
- countBySearchParam은 조회 조건으로 건수를 계산하며 pageable을 적용하지 않으므로 count를10건으로 잘라 반환하지 않는다.
- 위 근거는 기존 `SearchInput`, `SearchParam`, `AbstractJPAAdapter` 및 페이지 계약 테스트의 소스다. 격리 GraphQL 테스트에서 mock 서비스가10개만 반환한다는 사실을 실제 DB 한도 적용 증거로 혼동하지 않는다.

### 2.3 테스트

- `SearchParamArgumentBinderTest`: 전체 인자 생략/null과 빈 맵·기존 params 바인딩을 구분해 확인한다.
- 신규 `AbstractBaseQueryGqlControllerTest`: 실제 AnnotatedControllerConfigurer·GraphQlSource와 테스트용 구체 컨트롤러를 사용한다.
- 테스트 SDL의 SearchParam 필드 이름·선택성은 현행 common.graphqls를 기준으로 한다. 단위 테스트를 위해 생산 SDL을 수정하지 않는다.
- list/listWithPage/count × 생략/null/`{}`/정상 검색 입력을 실행하고 서비스의 SearchParam과 응답을 관측한다.
- 기본값과 같은 명시 입력도 제한된 기본 검색임을 확인한다. 필터·params·정렬·명시적 페이지/offset/limit·isAlltrue는 보존한다.
- 입력 객체의 페이징 상태가 바뀌지 않음을 직접 검사한다. 필수 compOid 사용 테스트는 적절한 기존 CmRequestContext를 바인딩하고 누락 시 서비스 호출0회를 검증한다.
- 인가 Aspect는 이 검색 계약 하네스에 추가하지 않는다. 실제 서버 인가 검증으로 결과를 확대 해석하지 않는다.
- 실제 Spring 설정기 테스트를 위해 BOM 관리 `testRuntimeOnly "org.springframework:spring-web"` 한 줄만 추가한다.

## 3. Stage2 — 컨트롤러 내부 복합 key

작성 범위는 수행계획 §5의 HR 컨트롤러·신규 HR 테스트·HR build.gradle 3파일이다.

### 3.1 로더·그룹화

- `HrGroupQueryGqlController`에 내부 record `GroupMetaKey(HrGroup.DTO parent, String itemStatus)`를 둔다. 공개 DTO/SDL/공통 helper 계약은 바꾸지 않는다.
- `"groupMeta"`의 key 타입을 내부 record로 바꾸고 resolver에서 현재 dto와 itemStatus를 함께 전달한다. 다른 상태의 키가 같아지지 않게 한다.
- 기존 요청 GraphQLContext에 최초 상태를 put하는 코드는 제거한다.
- 배치 진입 시 keys를 상태별로 묶는다. null key를 지원하는 일반 Map과 명시적 루프를 사용한다.
- 각 상태 그룹에서 부모 집합을 모으고 상태만 넣은 전용 GraphQLContext를 만든다. null이면 상태를 넣지 않는다.
- 기존 `loadGroupMetaList(Set<HrGroup.DTO>,GraphQLContext)`를 그대로 호출한다. 반환 parent→children 결과를 원래 GroupMetaKey→children으로 변환해 합친다.
- **모든 그룹의 helper Mono를 배치 콜백 진입 시 먼저 생성한 뒤** 합쳐 구독한다. lazy flatMap 내부로 helper 호출을 늦춰 요청 컨텍스트 캡처 시점을 바꾸지 않는다.
- 원래 GraphQLContext·부모 DTO를 수정하지 않는다. helper 및 HrUser 호출자는 변경하지 않는다.
- 같은 상태 그룹은 기존 IN 조회/500개 청크를 재사용한다. 상태 간 결과를 공유하거나 첫 상태를 다른 그룹에 전용하지 않는다.

### 3.2 실제 실행 하네스·검증

- 신규 `HrGroupQueryGqlControllerTest`는 실제 컨트롤러, GenericApplicationContext, AnnotatedControllerConfigurer, DefaultBatchLoaderRegistry, GraphQlSource, DefaultExecutionGraphQlService를 조립한다.
- `executionService.addDataLoaderRegistrar(batchLoaderRegistry)`로 요청별 DataLoader를 등록한다. DataLoader.load를 직접 호출하는 테스트만으로 통합 성공을 선언하지 않는다.
- 최소 SDL은 실제 관리자 hr.group.graphqls의 get(oid:String!)·metaList(itemStatus:String)·Query.hrGroup 계약을 그대로 따른다. 필요한 관련 타입만 테스트 문자열에 포함한다.
- 실제 요청 한 건에서 같은 부모의 ENABLED/DISABLED/null 별칭 필드를 함께 조회한다. 상태별 응답 및 전달된 SearchParam 필터가 독립적이어야 한다.
- 같은 상태 중복 별칭은 한 번의 서비스 조회, 같은 상태 여러 부모는 하나의 IN 조회(청크 한도 내), 단일 상태도 한 번임을 검증한다.
- 부모의 자식이 없을 때 빈 목록을 반환하고 다른 부모의 자식이 섞이지 않음을 확인한다.
- ScopedValue로 바인딩한 실제 CmRequestContext를 batch dispatch부터 worker 서비스 대역에서 관측한다. 별도 두 요청의 컨텍스트/상태가 섞이지 않는지도 검증한다.
- 원래 GraphQLContext에는 groupMetaStatus가 생성/덮어쓰기되지 않아야 한다.
- 테스트용 응답은 서비스 대역이 반환한다. DB·HTTP 포트·전체 Boot 자동 구성은 기동하지 않는다.
- HR build.gradle에도 같은 테스트 전용 spring-web 한 줄만 추가한다.

### 3.3 API 준비 근거

로컬 Spring GraphQL2.0.6 JAR의 공개 API를 javap로 확인했다(각 종료0).

- DefaultBatchLoaderRegistry() 및 registerDataLoaders(DataLoaderRegistry,GraphQLContext).
- DefaultExecutionGraphQlService(GraphQlSource) 및 addDataLoaderRegistrar(DataLoaderRegistrar).
- DefaultExecutionGraphQlRequest(document,operationName,variables,extensions,id,locale).
- GraphQlSource.SchemaResourceBuilder의 schemaResources/configureRuntimeWiring.
- AnnotatedControllerConfigurer의 afterPropertiesSet/configure.

증거 `.scratch/workflow/task197-impl-api.log`. API 존재 근거이며 실제 새 하네스의 실행 성공은 아직 아니다.

## 4. 실행 검증·Stage3

각 Stage 작성 담당이 허용 파일과 집중 테스트를 소유하고 오케스트레이터가 실제 diff/XML/로그를 대조한다. 문서·WSM·커밋은 오케스트레이터 소유다.

### Stage1 검증

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJavaCheck
```

### Stage2 검증

```powershell
.\gradlew.bat --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --tests "com.nowone.hr.graphql.controller.HrGroupQueryGqlControllerTest"
.\gradlew.bat --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:spotlessJavaCheck
```

### Stage3 최종 검증

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:build :now-hr:now-hr-graphql-service-default-controller:build
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .
```

- 소스 생성 매뉴얼에 따라 실행 그래프의 GenTest/소스 쓰기 작업을 먼저 확인한다. 관리자 task·minifyJS는 이번 검증에 포함하지 않는다.
- 포맷 준비용 spotlessJava의 build 출력은 허용 Java에만 반영한다. Windows 줄바꿈도 그 출력과 일치시켜 불필요한 재시도를 피한다.
- 기준선은 공통24/24·HR 기존 테스트0개다. 새 테스트는 실제 실행 XML과 종료 코드로 확인하고, 로그·XML을 `.scratch/workflow/task197-stage{N}-*`에 보관한다.
- Stage3는 바뀐 상태의 build 결과, D1/D2 수락 조건, 허용 범위·의존성 diff를 최종 검토한다. 이미 유효한 집중 검증은 소스가 바뀌지 않은 경우 재사용한다.
- 마지막 소스 상태에서 Graphify를 HTML 없이 갱신하고 경고·미추적 산출물 경계를 기록한다.
- 단계별 보고와 소스를 같은 Stage 커밋으로 남긴다. 최종 보고·todo도 타스크 브랜치에서 관리한다. 전체 루트 build/test는 실행하지 않는다.

## 5. 중단·승인

- 현재 미결 설계 질문은 없다. 수행계획에서 승인된 D1·D2를 위 구체 방식으로 실행하는 제안이다.
- 허용 범위는 수행계획 §5의7소스/구성+7문서 그대로이며, 이 문서 작성은 승인 수행계획의 내용을 바꾸지 않는다.
- 실행 예산120분·30파일·6커밋은 Stage1 실제 착수 시 시작한다.
- 새로운 검증 실패·범위 이탈·설계 미결·예산 초과·파괴적/외부 작업 필요·사용자 변경 충돌 시 즉시 중단한다. 자동 수정/재시도/미완료 Stage 커밋은 하지 않는다.
- 현재 요청은 **구현계획 v1·지정 검증/허용 파일 한정 포맷·Stage별 로컬 커밋과 Stage1~3의 명시적 Batch 사전 일괄 승인**이다.
- 이 작업은 **Batch 모드로 진행됩니다 — Stage1~3 자동 승인**. 이 범위를 Batch 모드로 명시 승인한 후에만 자동 실행한다. 그 외에는 Interactive로 처리한다.
- 최종 승인·merge/push·Issue 종료·운영 변경·Worktree 정리는 계속 별도 승인 대상이다.
