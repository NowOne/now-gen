# 구현계획 v1 — helper 단위 비용 제한·검증 (#198)

## 1. 승인·범위

- github:NowOne/now-msa#198 / `V1.0.0`·`m100` / `local/task198`.
- 기준 `555052a056cce4b3851274fa39460051eb02180e`.
- 사용자 **“수행계획 v1을 batch 모드로 승인”**으로 D0~D3·Stage1~3 사전 승인 확인. 수행계획 SHA-256 `6507877351C96DA5B3F982FC50C326368B815D576FD135BCE412E590395F69B5`는 유지한다.
- 이 문서는 HIGH 작업의 **별도 구현계획 v1, 아직 미승인**이다. 소스·커밋 변경은 없다.
- 허용 범위는 수행계획 §5의 helper·기존 helper 테스트·신규 비용 테스트 **3Java**, 추적 문서7개 그대로다. 의존성·호출부·DTO/JPA·SDL·운영 설정을 추가 변경하지 않는다.

## 2. Stage1 — 경계·주석 최소 수정

### 2.1 수치와 호출 경계

GqlBatchLoadHelper의 private 상수로 다음 계약을 명시한다.

- 기존 부모 청크500 유지.
- 부모 입력 Set 최대5,000.
- 자식 합계 최대50,000, 각 list 요청은50,001개까지.
- 동시 chunk 조회2, flatMap prefetch1.

null/빈 부모는 기존 Mono.empty 동작을 유지한다. 부모5,001개 이상이면 부모 목록을 복사하거나 서비스 조회를 시작하기 전에 `Mono.error(CmException)`로 실패시킨다.

상한은 helper의 한 번의 구독에만 적용된다. 공유 GraphQLContext 예산·전역 static 카운터·pool·request interceptor를 만들지 않는다.

### 2.2 캡처·구독별 예산

1. 기존과 같이 helper 호출 시 부모 목록·상태 값·CmRequestContext를 캡처한다. 원래 GraphQLContext를 수정하지 않는다.
2. 반환 Mono의 구독별 실행을 `Mono.defer`로 감싸고, 그 내부에서 자식 합계 카운터를 새로 만든다.
3. 캡처한 부모 청크를 기존 loadChunk에 전달하되 `flatMap(..., 2, 1)`로 실행 수를 제한한다.
4. 각 chunk의 worker는 기존 ScopedValue 바인딩으로 childService.list를 실행한다.
5. 반환 목록 크기를 thread-safe 구독별 카운터에 원자적으로 더하고50,000을 넘으면 **grouping/병합 전에** 실패시킨다.
6. 모든 chunk가 성공할 때만 기존 부모별 결과 맵을 반환한다. 재구독은 새 예산이며 이전 구독의 합계가 누적되지 않는다.

기존 public helper 시그니처는 바꾸지 않는다. private 메서드에 필요한 카운터 전달만 추가한다.

### 2.3 SearchParam·초과 오류

- 각 query는 부모 EQUAL/IN·기존 optional itemStatus 조건을 유지한다.
- `isAll(false).needPage(true).offset(0).limit(50_001)`을 사용한다. limit만 지정하거나 isAlltrue를 남기지 않는다.
- 상한 이내는 전량 반환한다. 단일 list가50,001이거나 chunk 합계가50,001 이상이면 초과이며 부분 맵을 성공으로 반환하지 않는다.
- 초과는 기존 `CmErrorCode.DATA_VALIDATE_ERROR`의 CmException으로 나타낸다. 인자에는 부모/자식 구분과 최대값을 넣어 로그에서 원인을 구분할 수 있게 한다.
- 예외를 catch해 빈 결과/부분 목록으로 바꾸지 않는다. 이미 시작한 최대2개의 blocking 조회가 완료될 수 있다는 한계는 유지한다.
- 기존 JPA `!isAll && needPage` 경로에서 Slice content가 한도를 적용한다. 내부 추가1행과 DTO payload 바이트는 별개다. 실제 DB 실행 성공으로 증거를 확대하지 않는다.

### 2.4 GC-04

- mergeResults의 실제 역할은 맵 병합이다. 소비 마커 주석을 제거하고 미사용 context/statusContextKey 인자를 private 호출부와 함께 제거한다.
- 클래스/메서드 주석은 상태 캡처·읽기 전용 context·호출 단위 한도를 설명한다. #197의 상태별 호출을 요청 전역 단일 상태라고 설명하지 않는다.
- collectList/병합 구조 자체는 유지한다. 다른 메모리 최적화나 새 추상화를 추가하지 않는다.

### 2.5 기존 테스트 보강

GqlBatchLoadHelperTest에 다음을 추가하고 기존11건을 유지한다.

- 부모5,001에서 DATA_VALIDATE_ERROR·서비스 호출0.
- 자식50,000 허용, 단일 chunk50,001 거부.
- 두 chunk의30,000+20,001 합계 초과 거부.
- needPage/isAll/offset/limit 및 기존 FK/상태 조건 전달.
- 같은 Mono 두 번 구독 시50,000씩 성공해 예산 초기화 확인.
- GraphQLContext 읽기 전용·helper 호출 시점의 상태/CmRequestContext 캡처·worker 재바인딩 회귀.

실제 JPA를 테스트 모듈에 추가하지 않는다. mock/fake가 요청 한도를 지키는 동작과 캡처된 SearchParam을 검증하며, 실제 adapter 소스 근거와 구분한다.

## 3. Stage2 — 가상 대량·동시성 계측

신규 GqlBatchLoadHelperCostTest 한 파일에서 기존 JUnit/Mockito/Reactor·JDK 관리 API만 사용한다.

- 499/500/501/5,000 부모와 결정적인 자식 배치를 생성해 ceil(N/500) 조회·원래 부모 수·모든 자식 수·부모별 정확 매핑을 검증한다.
- 지원 최대 사례는 부모5,000·자식50,000이다. 빈 자식 부모·한 부모 다수 자식도 포함한다.
- fake 서비스가 생성한 자식 DTO 수, 반환된 자식 수, query 수, 현재/최대 active 수를 별도로 계측한다.
- 동시성은 첫2개의 fake list가 진입하는 latch를 두고 테스트 스레드가 확인한 뒤 release한다. 비동기 구독을 먼저 시작하고, 모든 await/get에는 제한시간을 둔다.
- release는 finally에서 보장하며 sleep·실행시간 threshold·실제 DB pool은 사용하지 않는다.
- 10개 chunk가 모두 처리돼도 최대 active2이며 첫2개가 실제 함께 진입했음을 확인한다.
- MemoryMXBean.getHeapMemoryUsage().getUsed() 전후 수치는 표준 출력/XML에 보조 관찰로 남긴다. System.gc·heap 크기 통과 기준·peak memory 주장은 하지 않는다.
- row/DTO 개수는 응답 바이트·전체 JVM heap 한도가 아니다. 병합 시 맵 참조가 겹치고, 이미 실행 중인 query 결과는 초과 감지 전 materialize될 수 있음을 결과보고에 남긴다.

## 4. 검증·작성 소유권

오케스트레이터는 문서·WSM·커밋 및 실제 diff/XML 대조를 소유한다. Stage1 작성 담당은 helper/기존 테스트2파일, Stage2 작성 담당은 신규 비용 테스트1파일만 소유한다. 서로 겹치는 소스 쓰기는 없다.

### Stage1

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJavaCheck
```

### Stage2

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test
.\gradlew.bat --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --tests "com.nowone.hr.graphql.controller.HrGroupQueryGqlControllerTest"
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJavaCheck
```

### Stage3

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:build :now-hr:now-hr-graphql-service-default-controller:build
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .
```

- 각 Stage는 dry-run으로 GenTest/minifyJS/소스 쓰기 task가 없는지 확인한다. 준비용 spotlessJava의 build 출력은 허용 Java만 반영하고 Windows 줄바꿈을 일치시킨다. 전역 Apply는 하지 않는다.
- 로그·실제 XML·비용 계측 표준 출력은 `.scratch/workflow/task198-stage{N}-*`에 보관한다. 기존 공통35+HR4=39 기준선과 비교한다.
- Stage3는 두 모듈 build·독립 범위/수락 조건 검토·Graphify 종료0·최종 보고/범위를 확인한다. Graphify 도구 제한600초를 사용하고 파서 경고·미추적 산출물을 명시한다.
- 검증 입력이 그대로인 집중 검증은 재사용한다. 수정한 뒤의 테스트 근거는 새로 확보한다.

## 5. 중단·최종 승인

- 미결 정책은 없다. 이 문서는 승인된 D0~D3의 실행 방식이며 수치·적용 단위·파일 범위를 바꾸지 않는다.
- 실제 Stage1 착수 시120분·30파일·6커밋 예산을 시작한다. 현재 계획 조사는 실행 시작이 아니다.
- 새 검증 실패·범위 이탈·미결 설계·예산 초과·파괴적/외부 조작 필요·사용자 변경 충돌은 즉시 BLOCKED. 자동 수정/재시도·미완료 Stage 커밋은 하지 않는다.
- 성공 단계만 검증·보고와 함께 로컬 커밋한 뒤 사전 일괄 승인으로 다음 Stage에 진입한다.
- 현재 요청은 **구현계획 v1·3Java·지정 검증/허용 파일 한정 포맷·Stage별 로컬 커밋의 Batch 실행 승인**이다.
- **이 작업은 Batch 모드로 진행됩니다 — Stage1~3 자동 승인.** 최종 승인·merge/push·Issue 종료·운영 변경·Worktree/브랜치 삭제는 별도 승인이다.
