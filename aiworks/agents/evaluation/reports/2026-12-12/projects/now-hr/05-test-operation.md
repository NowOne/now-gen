# now-hr · 05 테스트·운영

> 최신 판정 · [#253 병합 후 재평가](#hr253) · #253의 HR 회귀 344건이 모두 통과했다. 이 실행에는 HR JPA 어댑터 변경도 포함된다.

> 이전 판정 · [#251·#252 및 JPA 변경 후 재평가](#hr252) · 독립 검증 결과는 #251 324건, #252 339건 통과다. 이후 JPA 변경을 포함한 현 HEAD는 실행하지 않았다.

> 이전 판정 · [#249·#250 통합 후 재평가](#hr250) · HR 회귀 316건 통과. 이전 실패 14건은 해소됐다. 실서버·운영 DB의 판정은 보류한다. 아래 이전 평가는 당시 기준으로 보존한다.

> 2026-12-15 [HR-07 재평가](#hr07) · 필수 324건이 통과했다. 비교 회귀는 기존 14건이 실패했다. 아래 원문과 행 번호는 `39daa878e` 당시 기록이다.

HR 테스트 선언 161개를 집계하고 주요 단언을 검토했다. 그룹 유형 조회 테스트는 모의 저장소를 사용해 JPA 경로 오류를 검출하지 못한다. 실행 결과와 소비 서버 운영 준비도는 판단 보류다.

| 항목 | 내용 |
|---|---|
| 회차 · 단계 · 상태 | 2026-12-12 · 05 · PARTIAL |
| 평가 일시 · 대상 | 2026-12-14 11:44 KST · now-hr 하위 11개 Gradle 프로젝트 |
| 브랜치 · 기준 커밋 | `local/devel` · 회차 `e26e1cea5` → 이번 검토 `39daa878e22ac54d3a5777424ad319d43c66b44c` |
| 작업 트리 · 검토 수준 | HR 착수 시 clean · 앞 단계 HR 보고서와 회차 README만 변경 · 정적 전수 검색과 소속·사용자 흐름 상세 검토, 그 외 표본 |
| 선행 결과 | [01 구조](../../01-project-discovery.md) · [02 기반](../../02-architecture-foundation.md) · [공통 05](../../shared/05-test-operation.md) · [HR 03](03-project-quality.md) · [HR 04](04-security-integrity.md) |

모듈명은 `:now-hr:now-hr-` 뒤의 이름이다. 상위 `:now-hr`은 구조 전용으로 N/A다. 파일 링크는 검토 시점의 저장소 경로와 시작 행을 가리킨다.

## 1. 테스트와 환경 평가

운영 Java 73개, 테스트 Java 21개에서 @Test 160개와 [DefaultHrGroupLifecyclePolicyTest 96](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java#L96) 의 매개변수화 선언 1개를 집계했다. 선언 수는 실행 건수나 커버리지를 의미하지 않는다. 소속·상태·이력·목록은 단언과 호출 경로를 대조하고 나머지는 표본 검토했다.

| 프로젝트 | D | E | I | M | 테스트 선언·판단 근거와 한계 |
|---|---|---|---|---|---|
| cmm | 2 | N/A | 3 | 3 | 1 · [HrUserTest 9](../../../../../../../now-hr/now-hr-cmm/src/test/java/com/nowone/hr/cmm/dto/HrUserTest.java#L9) 입력 변환. 관계 기간 왕복 미확인 |
| graphql-service | N/A | N/A | 3 | 3 | 0 · 타입 계약. SDL 일치는 서버 검증 필요 |
| graphql-service-default | 3 | 3 | 3 | 3 | 12 · [DefaultHrGroupUserGqlServiceTest 39–90](../../../../../../../now-hr/now-hr-graphql-service-default/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlServiceTest.java#L39) JOB 조회 횟수·페이지 단언. 실부하 미측정 |
| graphql-service-default-controller | 2 | 2 | 3 | 3 | 4 · 그룹 필터·별칭 단언. 사용자 필드 공백 F-03-006 |
| inter | N/A | N/A | 3 | 3 | 0 · DTO 계약. AM·common-impl 소비 검증 필요 |
| inter-default | 2 | 2 | 3 | 3 | 11 · [DefaultHrGroupInterServiceTest 55–131](../../../../../../../now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java#L55) IN·캐시 적중. 다중 인스턴스 미확인 |
| persistence | N/A | N/A | 3 | 3 | 0 · 검색·중복 계약. 실행 쿼리는 JPA 책임 |
| persistence-jpa | 1 | 2 | 2 | 2 | 0 · 모듈 내 DB 테스트 미발견. DDL·실행계획·경합 미검증 |
| service | N/A | N/A | 3 | 3 | 0 · 구현 테스트에 의존. 호출자 트랜잭션은 별도 |
| service-default | 2 | 2 | 2 | 3 | 133 · 실제 검증기와 mock 저장소 사용. 커밋·리스너·원자성 미검증 |
| webmvc | N/A | N/A | 2 | 2 | 0 · 관리 서버 조립에 의존. 독립 실행 대상 아님 |

I·M의 3은 루트 Java 플러그인·모듈별 태스크와 정적 검증 경로가 분명한 범위다. DB·비동기·서버에 의존하는 단계는 별도 환경이 필요하다. 11개 모두 자체 배포 준비도는 해당 없음이다.

## 2. 검출 능력과 발견

| 위험 | 현재 테스트와 검출 가능성 | 누락·완료 조건 |
|---|---|---|
| F-03-005·F-04-021 | [DefaultHrGroupUserServiceTest 59–120](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java#L59) 실제 검증기, 186–206행 SYSTEM 등록 거절, 246–268행 대표 기간 확인 | P1 가입 시각 지정·종료 생략 저장, 부적격 대표 수정 거부와 무변경 검증 |
| F-03-006 | [HrGroupQueryGqlControllerTest 103–206](../../../../../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupQueryGqlControllerTest.java#L103) 그룹에 한해 상태별 결과·동일 키 병합 구분 | P1 사용자 메타·소속에도 상태별 별칭 순서 교환 |
| F-04-013 | [HrGroupUserPeriodOverlapTest 57–132](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java#L57) 오류 이름·인수, 자기 제외, 저장 차단 확인 | P1 실제 JPQL에서 인접·중복·비활성·동시 최초 대표·실패 롤백 확인 |
| F-04-016·F-04-022 | [DefaultHrGroupUserServiceTest 503–539](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java#L503) DISABLED와 발행 검증. [HrGroupUserEventListenerTest 29–35](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupUserEventListenerTest.java#L29) 에서 직접 생성하고 83–105행은 무효화 후에도 ENABLED인 표본 사용 | P2 상태 표본을 실제 발행값과 맞춘다. 미등록 정책과 별도로 대체 기록 경로의 커밋·롤백을 검증 |
| F-04-003·F-05-002 | [AmAuthorizationWiringTest 56–100](../../../../../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java#L56) 공통 인가 조립, [공통 04](../../shared/04-security-integrity.md) H2 왕복 | P1 HR 요청·회사 소속·다른 객체 및 원문 조회 거부. 공통 실행 기록을 이번 HR 통과로 합산하지 않음 |

### F-05-016 · groupList 테스트가 실제로 해석되지 않는 조건을 기대한다

| 항목 | 내용 |
|---|---|
| 영역 · 유형 | D·B · 통합 결함 및 검증 공백 |
| 원인 → 영향 | service-default와 persistence-jpa의 검색 경로 계약 → HrGroupUserService.groupList 소비자 |
| 심각도 · 확신도 · 상태 | Medium · 높음 · 정적 확인. DB 실행 결과 미확인 |
| 복제 · 우선순위 | R2 · P1 |

- **기대와 실제**　그룹 유형은 [HrGroupEntity 41](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupEntity.java#L41) 속성이다. [DefaultHrGroupUserService 316–324](../../../../../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L316) 는 userOid와 단독 groupType을 전달한다. [HrGroupUserJPAdapterRepository 66–72](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java#L66) 는 userName만 별도 매핑한다. [AbstractJPAAdapter 472–485](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java#L472) → 366–396 → 176–180 및 306–323행에 따르면 단독 이름은 루트에서 해석된다. [HrGroupUserEntity 48–64](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupUserEntity.java#L48) 에는 hrGroup 연관만 있고 groupType이 없다.
- **조건과 반대 근거**　유형 조건을 지정해 JPA로 호출하면 경로 해석 실패가 예상된다. [DefaultHrGroupUserServiceTest 272–289](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java#L272) 는 mock 결과와 같은 단독 키를 단언하므로 이 문제를 잡지 못한다. 실제 운영 호출자는 검색에서 확인하지 못했다. GraphQL deptList는 사용자 키로 별도 조회하므로 그 화면의 장애로 확대하지 않는다.
- **복제·최소 개선·완료 검증**　유사한 연관 검색에 잘못된 키가 반복될 수 있다. 서비스에서 hrGroup.groupType으로 지정하거나 어댑터에 명시적으로 매핑한다. 단위 단언을 맞추고 동일 사용자의 DEPT·VG와 다른 사용자 자료를 넣은 격리 DB에서 각 유형에 해당하는 행만 반환하는지 확인한다.

**기존 F-05-003 · PARTIAL**　[2026-12-02 공통 05](../../../2026-12-02/shared/05-test-operation.md)의 중복 기간 약단언은 현재 CmException과 periodOverlap 검사로 개선됐다. 다만 [DefaultHrGroupUserServiceTest 75](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java#L75) 및 91·218행은 여전히 RuntimeException을 허용한다. 저장 차단은 보완 근거다. 시작 누락과 역전 기간에 기대한 업무 오류까지 구분하면 HR 범위를 재검증한다. 다른 도메인은 재판정하지 않았다.

## 3. 성능 위험과 측정안

| 경로 | 근거와 위험 | 측정 조건·판정 기준 제안 |
|---|---|---|
| 소속 목록 | [HrGroupUserJPAdapterRepository 90–96](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java#L90) 사용자 fetch join으로 반복 접근 완화. 188–235행은 사용자 상세 DTO 구성 | 사용자 수와 페이지 크기를 늘려 SQL 수·응답 바이트·p95 비교. 행마다 추가 조회하지 않고 합의된 응답 예산 충족 |
| 조직·메타 | [DefaultHrGroupInterService 59–128](../../../../../../../now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java#L59) 메타 일괄 조회 후 전체 목록 직렬화·캐시. 동시 만료와 큰 IN 비용 | 조직 크기·회사 수·동시 미적중별 쿼리, 힙, 캐시 적중률. 메모리·DB 한도 안에서 결과 누락 없음 |
| 배치 | [GqlBatchLoadHelper 29–41](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java#L29) 한 호출 부모 5천·자식 5만·청크 500·동시 2. 요청 합계는 별도 | 별칭·부모 수별 쿼리와 최대 연결 점유 확인. 상한 초과 시 부분 반환 없이 실패 |
| 기간·경합 | [HrGroupUserJPARepository 44–53](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java#L44) 기간 비교와 COALESCE. hr.dbml 142–147 인덱스의 운영 반영 미확인 | 같은 사용자와 분산 사용자로 실행계획·잠금 대기·중복 결과 대조. 대표 중복 0건, 경계 인접 허용 |

모두 미측정이다. H2 결과로 운영 DB의 쿼리 계획을 추정하지 않는다.

## 4. 빌드·운영과 AI 환경

| 항목 | 현재 방식과 격리 | 검증 한계·개선 |
|---|---|---|
| 도구 | 루트 build.gradle 55–120·306–310행 Java 25, JUnit Platform, Mockito, Spotless 설정. Wrapper 9.1.0 | mavenLocal·의존 캐시 영향. 빈 환경의 해석·잠금·아티팩트 추적과 OS별 재현은 미확인 |
| 태스크 | service-default/build.gradle 36–43행에 HR 계약·공통·Share 의존. now-cm-gen/build.gradle 36–60행 일반 테스트의 생성 태그 제외 및 별도 태스크 | HR 테스트에서 생성 호출을 찾지 못했다. 실제 태스크 그래프·설정 시 쓰기는 실행 전 재확인 |
| 작업 공간 | [Worktree 규칙](../../../../../hyper-waterfall/git-worktree.md)상 별도 체크아웃·승인 후 정리. 모듈 build와 프로젝트 캐시는 작업 경로별 관리 | Gradle User Home 공유와 DB·포트 충돌은 별도. 격리 임시 DB·출력 경로 확인, 기존 미커밋 보존 |
| CI·운영 | [공통 05](../../shared/05-test-operation.md) F-01-003·F-05-002. [AsyncConfig 14–32](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/AsyncConfig.java#L14) 실행기 상한·큐·종료 대기 | HR 필수 차단·실서버 프로필·헬스·경보·백업 복원 증거 부족. 배포 커밋과 결과·복구 기록 연결 필요 |

## 5. 실행 기록과 전달

| 목적 | 명령 | 실행 여부·근거 |
|---|---|---|
| 범위 확인 | `git status --short` · `rg --files now-hr` | 실행. 보고서 범위와 테스트 파일 확인 |
| 부분 컴파일 | `./gradlew --offline :now-hr:now-hr-service-default:compileTestJava` | 미실행. 승인 후 JDK 25·캐시와 출력 경로 확인 필요 |
| DB 없는 기간 단위 검증 | `./gradlew --offline :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.HrGroupUserPeriodOverlapTest` | 미실행. 정적 확인한 클래스와 태스크. 격리된 출력 및 실행 승인 필요 |

[Gradle 매뉴얼](../../../../../../../docs/manual/gradle.md)과 [생성 절차](../../../../../../../docs/manual/source-generation-workflow.md)를 대조했다. 승인 제한으로 서버·빌드·테스트·생성·DB 검증은 실행하지 않았다. 06에는 그룹 별칭과 기간 오류 단언을 참고 후보로, 모의 저장소만 검증한 검색을 제한 대상으로 전달한다.

<a id="hr07"></a>

## 2026-12-15 HR-07 재평가

2026-12-12 회차 · 05 · PARTIAL · local/task246. [변경 이력과 판정 범위](../../README.md#hr07)의 `037baeff7`에서 `9216693e7`까지 반영했다. 기존 점수는 과거 기록으로 보존한다.

[실행 명령과 기준선](../../../../../../plans/2026_12/task_m100_246.md#6-검증-명령과-기준선)과 [회귀 사례·기존 실패 목록](../../../../../../working/2026_12/task_m100_246_stage3.md)을 대조했다. 161개는 과거 정적 선언 수다. 이번 수치는 실제 실행 건수다.

| 검사 | 통과 / 실행 | 결과와 제외 범위 |
|---|---|---|
| D·E | 컴파일·형식 및 선언 대조 통과 | 생성 입력과 GraphQL 계약. GenTest와 재생성 제외 |
| A | 271 / 271 | 서비스 230, 연동 14, GraphQL 서비스 12와 컨트롤러 15. JPA 단독은 NO-SOURCE이며 서비스 모듈에서 격리 H2로 어댑터를 실행했다. |
| C | 53 / 53 | 관리자 등록 리스너와 SNS 가입 검사. 전체 서버·리소스 조립은 범위 밖이다. |
| B | 282 / 296 | 종료 1. A와 중복이다. 서비스 241/255, 나머지 41/41. 변경 전후 식별자와 실패 예외·메시지 대조 결과 추가·누락·건너뜀 0건이다. |

- F-05-003은 HR 기간 사례에서 시작 누락과 역전 기간을 각각 CmException의 startTime·period와 저장 0회로 구분한다. 중복은 periodOverlap을 확인했다. 과거 HR 약단언은 해결했으며 공통 타 도메인은 PARTIAL을 유지한다.
- F-05-016은 OPEN → RESOLVED다. #242의 HrGroupUserJPAdapterRepository가 groupType·groupName을 hrGroup 경로로 변환한다. HrGroupUserQueryIntegrationTest의 separatesGroupTypeAndUser와 searchesAndSortsByGroupType·searchesAndSortsByGroupName이 DEPT·VG와 다른 사용자를 구분한다. 모의 위임 검사는 JPA 검사의 대체 근거로 쓰지 않는다.
- B의 그룹 리스너 4건, 그룹 메타 1건, 사용자 메타 9건은 기존 실패다. 회사별 캐시·부모 경로, 삭제 전 값, 부서 검증과 모의 설정을 각각 대조해야 한다. 이 경로를 [06](06-ai-reference.md#hr07)의 권장 예시에서 제외했다.
- F-01-003·F-05-002·F-06-005는 CI·실제 회사 간 인가·필수 병합 검증 근거가 부족하다. 오프라인 선별 실행으로 운영 처리량이나 배포 복구를 판단하지 않는다. 전체 cmm 테스트와 실제 키를 사용하는 외부 연동은 승인 명령에 없다.

<a id="hr250"></a>

## 2026-12-15 #249·#250 통합 후 재평가

2026-12-12 회차 · 05 · PARTIAL · [local/devel `bb50ce953`](../../README.md#hr250)

이번에는 테스트를 새로 실행하지 않았다. [#249 독립 검증](../../../../../../working/2026_12/task_m100_249_verify.md)과 [#250 독립 검증](../../../../../../working/2026_12/task_m100_250_verify.md)의 결과 XML을 클래스·메서드·출현 횟수로 대조했다. #250 검증 대상 `03b11ebe1`부터 통합 HEAD까지 변경은 결과·검증·할 일 문서 3개뿐이다.

| 실행 기준 | 통과 / 전체 | 차이와 해석 |
|---|---|---|
| HR-07 비교 회귀 | 282 / 296 | cmm 제외. 필수 선별 검사 324건과 중복 |
| #249 변경 전 | 283 / 297 | cmm 1건 추가. 그룹 리스너 4건, 그룹 메타 1건, 사용자 메타 9건 실패 |
| #249 반영 후 | 313 / 313 | 리스너 4건의 변경된 이름을 대응시켜 기존 297건 유지, 신규 16건. 관리자 53건 통과는 별도 실행 |
| #250 반영 후 | 316 / 316 | 36개 XML. 313건 유지, 신규 3건. 실패·오류·건너뜀 0건 |

- **기존 실패 해소 근거**　회사별 캐시와 경로 갱신 책임을 구분하고, 실제 부서 검증기를 연결했다. [메타 삭제](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrMetaRemovalIntegrationTest.java#L1)와 [입사 확정](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java#L1)은 논리 삭제와 강제 실패 후 복원을 확인한다. 정책이 바뀐 삭제 검사는 행 보존·처리자·이벤트 값을 검증한다.
- **신규 3건**　[editWithoutParentPreservesTree](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L182), [commitsNameOnly와 rollsBackAfterFlush](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L51)는 B의 이름 변경 시 B와 C의 구조, 커밋과 롤백을 확인한다. 부모·상태 변경의 거부 사례는 [04의 두 발견](04-security-integrity.md#hr250)에서 보강한다.
- **실행 범위**　Darwin arm64, OpenJDK 25.0.2, Gradle 9.1.0 오프라인. #250 선별 37건과 H2 2건은 전체에 포함한다. JPA 단독은 NO-SOURCE이며 실제 어댑터를 서비스 모듈에서 검사했다. 컴파일·형식 검사는 기존 결과를 재사용했다.

| 모듈 | HR 실행 건수 | D 테스트 | E 성능 | I 운영 | M AI 환경 | 근거·미확인 |
|---|---|---|---|---|---|---|
| cmm | 1 | 2 | N/A | 3 | 3 | 입력 변환 일부 |
| graphql-service | — | N/A | N/A | 3 | 3 | 계약 |
| graphql-service-default | 12 | 3 | 3 | 3 | 3 | 일괄 보강과 페이지 |
| graphql-service-default-controller | 15 | 3 | 2 | 3 | 3 | 별칭·처리자. 실서버 보류 |
| inter | — | N/A | N/A | 3 | 3 | 계약 |
| inter-default | 14 | 3 | 2 | 3 | 3 | 비활성 메타 제외. 다중 인스턴스 보류 |
| persistence | — | N/A | N/A | 3 | 3 | 계약 |
| persistence-jpa | — | 2 | 2 | 2 | 2 | H2 간접 실행. 운영 쿼리 계획 보류 |
| service | — | N/A | N/A | 3 | 3 | 계약 |
| service-default | 274 | 3 | 2 | 2 | 3 | 경합·롤백·이력 확인. 그룹 일반 수정의 거부 검사 부족 |
| webmvc | — | N/A | N/A | 2 | 2 | 조립 전용 |

F-05-016 RESOLVED 유지. F-05-003의 HR 사례는 해결됐다. 공통 범위와 F-01-003·F-05-002·F-06-005는 PARTIAL이다. CI 강제 여부, 회사별 요청 격리, 운영 DB와 부하, 장애 후 재시작을 오프라인 회귀로 판정하지 않는다.

<a id="hr252"></a>

## 2026-12-15 #251·#252 통합 및 JPA 변경 후 재평가

2026-12-12 회차 · 05 · PARTIAL · [local/devel `e44f2d4b8` · 평가 시점과 범위](../../README.md#hr252)

**실행 근거**　[이전 316건](#hr250)과 [#251 검증](../../../../../../../aiworks/working/2026_12/task_m100_251_verify.md)·[#252 검증](../../../../../../../aiworks/working/2026_12/task_m100_252_verify.md)을 재사용했다. 각 작업 트리의 `now-hr/*/build/test-results/test/TEST-*.xml` 36개씩을 읽어 클래스·테스트명·출현 횟수로 비교했다. 단계별 선별 검사는 전체 건수에 더하지 않았다.

| 기준 | 통과 / 전체 | 이전 대비 추가 | 누락 / 실패 / 오류 / 건너뜀 |
|---|---|---|---|
| #250 | 316 / 316 | 기준 | — / 0 / 0 / 0 |
| #251 | 324 / 324 | 서비스 단위 3건, 격리 H2 5건 | 0 / 0 / 0 / 0 |
| #252 | 339 / 339 | 서비스 단위 6건, 격리 H2 9건 | 0 / 0 / 0 / 0 |

[이전 11개 모듈 D·E·I·M 표](#hr250)에서 service-default 실행 수는 274 → 282 → 297건이다. D 3, E 2, I 2, M 3을 유지한다. cmm 1, graphql-service-default 12, graphql-service-default-controller 15, inter-default 14건은 동일하다. 나머지 6개 모듈은 별도 실행 수가 없다. persistence-jpa는 서비스 H2를 통한 간접 검증으로 D 2를 유지한다.

- [일반 수정 거부](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L108)와 [실제 이동](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L236)은 정상 변경과 실패 시 복원을 함께 확인한다. [VG 비활성화](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java#L195)는 모의 저장소 검사다. [혼합 계층의 실제 일괄 변경](04-security-integrity.md#hr252)과 목적지의 기존 자식이 같은 순번인 경우를 먼저 추가한다.
- #252 검증 커밋 `cc10afc53` 이후 HR 어댑터 5개가 변경됐다. 현 HEAD에서 새 빌드나 테스트 실행은 승인 범위에 없어 수행하지 않았다. [#252 검사 절차](../../../../../../../aiworks/plans/2026_12/task_m100_252.md#5-검증과-중단-기준)에 등록자 유지·수정자 기록의 저장 후 재조회 검사를 더해 재검증한다. `git diff --check HEAD^ HEAD -- now-hr`에서 [HrUserMetaJPAdapterRepository 175행](../../../../../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserMetaJPAdapterRepository.java#L175)의 줄 끝 공백 1건을 확인했다. 현재 Spotless 결과는 미확인이다.
- F-05-016 RESOLVED, 공통 F-05-003 PARTIAL 유지. 실제 관리자 인가, 운영 DB 제약·실행 계획, 부하와 재시작 복구, CI 필수 검사는 미확인이다. 독립 배포 대상이 없는 HR 라이브러리의 자체 운영 준비도는 해당 없음이며 소비 서버의 운영 판정은 보류한다.

<a id="hr253"></a>

## 2026-12-15 #253 병합 후 재평가

2026-12-12 회차 · 05 · PARTIAL · [local/devel `6c62b28ed` · 기준과 검토 범위](../../README.md#hr253)

[#253 결과보고서](../../../../../../../aiworks/report/2026_12/task_m100_253_report.md)의 명령·기록과 기존 실행 로그, #252·#253의 테스트 XML 각 36개를 대조했다. 검증한 `925f9b767`부터 병합본까지 HR과 공통 코드의 차이는 없다. 이번 평가에서는 빌드·테스트를 새로 실행하지 않았다.

| 대상 | #252 → #253 | 검증 범위 |
|---|---|---|
| service-default | 297 → 302 | 모의 저장소를 사용한 등록 검증과 기존 격리 H2 회귀. 서비스 모듈 Spotless 통과 |
| graphql-service-default / graphql-service-default-controller | 12 / 15 → 12 / 15 | 조회 보강과 컨트롤러 단위 검사 |
| inter-default / cmm | 14 / 1 → 14 / 1 | 연동과 DTO 검사 |
| persistence-jpa | NO-SOURCE | 서비스 H2를 통해 일부 경로 검증. JPA 모듈 자체 형식 검사는 #253 명령에 없다. |
| graphql-service, inter, persistence, service, webmvc | 별도 집계 없음 | 계약과 조립 모듈에는 실행 건수를 배분하지 않았다. |

**대조 결과**　339 → 344건, 실패·오류·건너뜀 모두 0건이다. 클래스·테스트명·횟수 기준 기존 337건이 동일하다. 기존 루트·자식 등록 2건은 [부모 생략과 빈 값](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L91), [부서끼리와 가상그룹끼리의 등록](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L170) 4건으로 확장했다. [유형 불일치 두 방향과 부모 부재](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L129) 3건이 추가됐다. 수정 전 실패했던 2건의 선별 재실행은 중복 합산하지 않았다.

[모듈별 D·E·I·M 점수](#hr250)를 유지한다. service-default는 3·2·2·3이다. 신규 검사가 실제 부모 잠금과 동시 등록을 재현하지는 않는다. [입사 확정](../../../../../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java#L268)에서 감사 필드를 확인했지만 HR 5개 어댑터 전체에서 변경 요청으로 등록자를 덮을 수 없는지 따로 검증해야 한다.

**남은 검사**　[기존 계층·순번 충돌](04-security-integrity.md#hr253)을 우선한다. 이후 운영 DB 실행 계획과 부하, 실제 인가·회사 전환, 이력 재시작 복구와 필수 CI 여부를 확인한다. F-05-016 RESOLVED, 공통 F-05-003 PARTIAL 유지다. HR 자체 배포는 해당 없음, 소비 서버의 운영 준비도는 판단 보류다.
