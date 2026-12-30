# now-share · 05 테스트·운영

**검증 기반은 일부 확보했다. 이력 동시성 테스트의 성공 기준은 보완 필요하며 실행·성능·배포 판정은 보류한다.**

| 항목 | 내용 |
|---|---|
| 평가 회차 · 지시서 | [2026-12-12](../../README.md) · v3.1 · [05 단계](../../../../05-test-operation.md) |
| 평가 시각 · 상태 | 2026-12-13 22:46 KST · PARTIAL |
| 평가 대상 | `:now-share:now-share-*` 11개. 상위 `:now-share`는 구조 집계에서만 취급 |
| 회차 기준 → 이번 검토 | `local/devel` @ `e26e1cea5` → `devel` @ `57d7d73f95dd87821e52a8641106a2cd871cb295` · 시작 시 clean |
| 범위 | [01 목록](../../01-project-discovery.md) · [02 구조](../../02-architecture-foundation.md) · [공통 05](../../shared/05-test-operation.md) 연계. Gradle·소스·테스트 목록 전수 검색, 아래 경로 상세 표본 |
| 검증 수준 | 정적 검토. 두 커밋 사이 now-share 변경은 README에 한정. 조립 서버와 문서는 이번 커밋에서 다시 확인 |

## 영역별 평가

D는 테스트, E는 성능·확장성, I는 빌드·운영, M은 AI 개발 환경이다. I·M은 공통 Wrapper와 태스크 선택 가능성을 평가했다. 독립 배포는 11개 모두 N/A다. E의 HOLD는 측정 자료가 없다는 뜻이다.

| 프로젝트 접미사 | D | E | I | M | 테스트 파일 / 선언 | 주요 근거와 검증 한계 |
| --- | --- | --- | --- | --- | --- | --- |
| cmm | 2 | N/A | 3 | 2 | 0 / 0 | 이력 필드 매핑은 JPA 테스트로 일부만 관찰 |
| inter | 2 | N/A | 3 | 2 | 0 / 0 | 공개 위임은 구현 테스트와 연결. 기본 TTL 공백 |
| inter-default | 2 | HOLD | 3 | 2 | 2 / 9 | 영속 캐시 위임, 그룹 조회량 미측정 |
| service | 2 | N/A | 3 | 2 | 0 / 0 | 그룹 변경은 구현에서 관찰. 롤백 계약 공백 |
| service-default | 2 | HOLD | 3 | 2 | 4 / 12 | 트리와 소비 변환 위주. 이력 생성·비동기 경계 공백 |
| persistence | 3 | N/A | 3 | 2 | 0 / 0 | 캐시·그룹 저장 계약은 JPA 표본에 연결 |
| persistence-jpa | 2 | HOLD | 3 | 2 | 9 / 31 | 키·만료·동시 소비, 이력 채번 검증 한계 |
| graphql-service | 2 | N/A | 3 | 2 | 0 / 0 | DTO 위임과 실제 서버 SDL 정합성 구분 필요 |
| graphql-service-default | 3 | N/A | 3 | 2 | 2 / 12 | 두 캐시의 식별자 변환 검증. 타 서비스 미포괄 |
| graphql-service-default-controller | HOLD | HOLD | 3 | 2 | 0 / 0 | 실제 서버 요청·권한·쿼리 비용 증거 부족 |
| webmvc | N/A | N/A | 3 | 2 | 0 / 0 | 조립 의존성. 서버 기동 검증 미실시 |

## 테스트의 검출 범위

테스트 Java 17개 중 [공통 지원 클래스](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheJpaTestSupport.java#L68)를 제외한 16개에서 `@Test` 60개와 `@ParameterizedTest` 4개를 확인했다. 64는 메서드 선언 수다. 매개변수별 실행 횟수, 통과 수, 커버리지는 집계하지 않았다.

| 기능 | 코드로 확인한 테스트 | 검출 범위와 공백 |
|---|---|---|
| 캐시 | [영속 위임](../../../../../../../now-share/now-share-inter-default/src/test/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterServiceTest.java#L51) · [TTL](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java#L54) · [키](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheKeyContractTest.java) | 저장소의 만료 경계는 공개 SolidCache put의 null 언박싱을 지나지 않는다. F-03-003 미검출 |
| 일회성 소비 | [소비 계약](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheConsumeContractTest.java#L49) | 순차·만료·해시 충돌·병렬 1회·외부 롤백 검증. 운영 DB 잠금 대기는 별도 |
| 그룹 | [이동](../../../../../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java#L69) · [잠금](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareGroupLockContractTest.java) · [리스너](../../../../../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/event/ShareGroupEventListenerTest.java#L42) | 구조와 키 조립은 검증. 실제 무효화·커밋 후 실패는 미확인. F-03-004 |
| 이력 | [순차 채번](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryTargetVersionTest.java#L79) · [동시 시도](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L39) | null·일반 OID와 유형 분리. 롤백 행 해시·요청 키와 서비스 충돌 처리 공백. F-04-019·020 |
| GraphQL | [DB 캐시](../../../../../../../now-share/now-share-graphql-service-default/src/test/java/com/nowone/share/graphql/service/impl/DefaultShareDbCacheGqlServiceTest.java#L50) · [공유 캐시](../../../../../../../now-share/now-share-graphql-service-default/src/test/java/com/nowone/share/graphql/service/impl/DefaultShareSolidCacheGqlServiceTest.java) | 수정 ID 우선순위·거부·예외 위임. 진입점 권한과 회사 전환은 공통 F-05-002 유지 |

### F-05-015 · 동시 채번 테스트가 허용할 성공·충돌 결과를 단언하지 않음

| 항목 | 내용 |
| --- | --- |
| 관련 평가 영역 · 발견 유형 | D · 검증 공백 |
| 원인 프로젝트 | now-share-persistence-jpa |
| 영향 프로젝트 | 이력 서비스와 동시성 회귀 검증 |
| 심각도 · 확신도 · 확인 상태 | Medium (검증 공백) · 높음 · 정적 확인 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P1 |
| 관련 파일·심볼 | [H2 유일 키 설정](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L53) · [동시 조회 장벽](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L121) · [결과 집계](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L75) · [단언](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L96) |
| 기대 동작 | 관찰용 결과와 별도로 회귀 검증은 허용할 성공·충돌 건수와 저장 버전 집합을 명시한다. |
| 실제 동작 | 관찰된 버전과 충돌 수는 출력한다. 결과에 대한 핵심 단언은 성공 수와 실제 행 수의 일치이며 별도로 스레드 종료를 검사한다. |
| 발생 조건 및 영향 | 성공 수와 행 수가 같아도 의도한 동시 채번 결과인지 판별하기 어렵다. F-04-020 해소 여부를 이 테스트만으로 결정할 수 없다. |
| 반대 근거 및 보완 장치 | [SQLState와 제약명](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L140)을 검사하고 다른 오류는 전파한다. 관찰 테스트라는 목적은 명시돼 있다. |
| AI 복제 영향 | 출력 로그만 있는 관찰 코드를 회귀 보장 사례로 오해할 수 있다. |
| 최소 개선안 | 현 관찰용 테스트를 유지하고, 현재의 동일 버전·유일 키 조건에서는 한 건 성공과 나머지 지정 충돌을 검증한다. 업무 수준에서는 채택할 충돌 처리 정책에 맞춰 별도 검증한다. |
| 완료 검증 방법 | OID 유무, 같은 대상과 다른 대상, 서비스 재시도 유무를 분리한다. 성공·실패 합계, 최종 버전 집합, 타 예외 전파를 반복 검증한다. |

## 성능 및 확장성

| 대상 | 예상 비용과 보완 | 필요한 측정 |
|---|---|---|
| [그룹 조회](../../../../../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterService.java#L92) | 그룹 조건으로 줄인 목록과 결과 맵이 공존. 큰 그룹의 할당량 증가 가능 | 그룹 크기별 행 수·힙·지연 백분위, 실제 인덱스 계획 |
| [소비 잠금](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareDbCacheJPARepository.java#L38) | 키 단위 경쟁과 트랜잭션 길이에 따라 대기 증가 가능 | 키 편중·균등 조건의 대기·시간 초과·처리량 |
| [이력 채번](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareHistoryJPARepository.java#L23) · [직렬화 측정](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/EventSerializationCostMeasurementTest.java#L18) | 체인 크기·이벤트 크기에 따라 비용 변동. 출력값에 회귀 임계값 없음 | 실행 계획·충돌률·실패율·직렬화 시간과 할당량 |

전 항목 미측정이다. N+1, 성능 저하 또는 처리량 개선을 확정하지 않았다.

## 재현성과 개발 환경

- [Wrapper 9.1.0](../../../../../../../gradle/wrapper/gradle-wrapper.properties#L3), [Java 25 toolchain](../../../../../../../build.gradle#L82), [JUnit Platform](../../../../../../../build.gradle#L104)과 [모듈별 실행 절차](../../../../../../../docs/manual/gradle.md#L20)가 있다. 테스트 클래스는 좁혀 실행할 수 있다. 로컬 캐시와 도구 설치 여부는 미검증이다.
- [캐시 지원 코드](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheJpaTestSupport.java#L68)는 UUID 기반 H2 메모리 DB와 create-drop을 사용한다. [이력 테스트](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L41)도 독립 H2를 구성한다. 운영 DDL 및 방언과 동일하다고 간주하지 않는다.
- 이번 커밋에 추적된 `.github/workflows/` 파일은 없다. 외부 CI의 필수 검사, 배포 아티팩트, 헬스 체크·경보·이전 버전 복귀 검증은 HOLD다. F-01-003·F-06-005를 재사용한다.
- 평가 중 브랜치·Worktree를 만들지 않았다. 후속 실행 전 작업 트리와 동일 커밋, 대상 태스크 의존성, 생성기 제외, 외부 프로필 비활성, 로컬 DB URL 및 Gradle 캐시·모듈 build 쓰기 범위를 확인한다. 실행 뒤 Git 차이와 XML을 비교해 결과를 보존한다.

## 실행 기록과 후속 명령

| 목적 | 명령 | 결과·사전 조건 |
|---|---|---|
| 정적 목록·선언 집계 | `git ls-files` 및 Java 애너테이션 조회 | 실행. 11개 모듈, 64개 선언 |
| 캐시 소비 | `.\gradlew.bat --offline :now-share:now-share-persistence-jpa:test --tests "*ShareDbCacheConsumeContractTest"` | 미실행. 승인과 Wrapper·의존성 캐시, 격리 H2 필요 |
| 이력 채번 관찰 | `.\gradlew.bat --offline :now-share:now-share-persistence-jpa:test --tests "*ShareHistoryConcurrentVersionTest"` | 미실행. 같은 조건, 관찰 로그와 단언을 구분 |
| 그룹 이동 | `.\gradlew.bat --offline :now-share:now-share-service-default:test --tests "*ShareGroupTreeIntegrationTest"` | 미실행. 격리 설정과 태스크 그래프 선확인 |

평가 전용 범위에서 실행 승인을 전제하지 않았다. 다른 모듈의 이전 테스트 결과를 now-share 통과 수에 합산하지 않았다.

## 후속 평가 전달

P1 F-05-015 및 F-03-003·F-04-019의 서비스 경계 검증을 우선한다. [06 AI 기준 적합성](06-ai-reference.md)에는 일회성 소비 표본과 관찰 전용 동시성 테스트를 분리해 전달한다.

`git ls-files`, `git diff`, `rg`와 파일 직접 열람을 사용했다. Graphify 질의 시간 초과로 12월 11일 그래프 요약은 탐색에만 참고했다. 빌드·테스트·생성기·DB 접속은 수행하지 않았다. 점수는 4점 만점이며 HOLD는 증거 부족, N/A는 역할상 해당 없음이다.
