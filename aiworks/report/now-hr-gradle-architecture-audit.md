# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

## 1. Executive Summary

`now-hr`는 사용자·그룹·추가 소속·메타데이터를 관리하는 12개 Gradle 모듈이다. JDK 25·Gradle Wrapper 9.1.0·Spring Boot 4.1.2 기반으로 Spring Data JPA, GraphQL 및 inter 계약을 사용한다(`settings.gradle:82–93`, `build.gradle:25–30,81–87`, `gradle/wrapper/gradle-wrapper.properties:3`, `docs/db/dbml/hr.dbml:38–265`).

**건강도: 보통, 정합성 경계 보강 필요.** 19개 테스트 소스로 서비스·DTO·GraphQL 위임을 보호하지만 DB 동시성·실제 GraphQL 배치에서 확인할 결함이 남아 있다. 우선순위는 **① 소속 기간/대표 소속 원자성 [SAFE-01] ② 원본 연락처 조회의 권한 및 복호화 경계 [MOD-01] ③ GraphQL 배치 필터 교차 적용 방지 [SAFE-02]**다.

기준 HEAD `b9c4b6b67`. 166개 등록 모듈의 빌드 스크립트를 읽었고, 동작 판정은 원본과 DBML을 대조한 정적 결과다. 루트 `now-hr/GLOSSARY.md` 부재로 `docs/specs/now-hr/GLOSSARY.md`를 참조했다. 빌드·테스트·GenTest는 실행하지 않았다.

## 2. 서브모듈 토폴로지 및 의존성 매트릭스

이름에서 `now-hr-`, `CM:`에서 `:now-cm:now-cm-`를 생략했다. 라인은 개별 `build.gradle`, A=`api`, I=`implementation`이다.

| 모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈 |
| --- | --- | --- | --- |
| `cmm` | HR DTO·이벤트·상수 | A CM:cmm/event (32–33) | 연락처 평문/암호문 표현 혼재 |
| `inter` | 타 도메인용 HR 서비스 계약 | A cmm (31) | `isOrigin`으로 반환 의미 전환 |
| `inter-default` | 사용자/그룹 조회·캐시·복호화 | A CM:cache/crypto, service, inter (34–38) | JPA와 연락처 복호화 중복 |
| `service` | HR 업무 인터페이스 | A CM:service, cmm (35–37) | 일반 조회와 민감 조회 계약 분리 후보 |
| `service-default` | 재직 상태·그룹·소속 정책과 이벤트 | A persistence/service; I CM:cache, Share inter (35–40) | 기간 정규화·검증·쓰기 분산 |
| `persistence` | 저장소 계약 | A CM:repository, cmm (34–36) | 겹침 검사 계약과 저장의 동시성 |
| `persistence-jpa` | JPA 엔티티·저장소·암호 필드/검색 변환 | A CM:crypto/data-jpa, persistence (36–39) | 연락처 매핑 책임 집중 |
| `graphql-service` | GraphQL 계약·스키마 | A CM:graphql-service, service (28–30) | 업무 계약 전이 |
| `graphql-service-default` | GraphQL 어댑터와 코드명 보강 | A graphql-service; I Share inter (29–31) | 서비스와 표현 처리의 결합 |
| `graphql-service-default-controller` | resolver와 DataLoader | A CM:graphql-controller, graphql-service (31–33) | 요청 공유 필터 사용 |
| `webmvc` | 추적 생산 소스 없는 조립 자리 | I CM:data/webmvc, service (28–31) | WebFlux 런타임 전이 |
| `webmvc-server` | 독립 Boot 서버 | I CM:data/graphql/webmvc/webmvc-boot, service-default, persistence-jpa, webmvc (60–69) | 통합 서버와 resolver 조립 차이 |

```text
webmvc-server --I--> service-default, persistence-jpa, webmvc
webmvc --I--> service
service-default --A--> persistence, service
persistence-jpa --A--> persistence
inter-default --A--> inter, service
graphql-service-default, graphql-service-default-controller --A--> graphql-service
graphql-service --A--> service
inter, service, persistence --A--> cmm
```

정적 비테스트 선언: 내부 15·외부 송신 19·수신 10간선, HR을 포함한 순환 없음. 내부 최장 3간선, 외부 포함 최장 6간선(`graphql-service-default → graphql-service → CM:graphql-service → CM:service → CM:repository → CM:data → CM:cmm`). `CM:cmm`은 37개 직접 모듈이 사용하는 기반 허브지만, HR의 구체적 역결합은 AM이 HR JPA 모듈을 직접 가져오는 지점이다(`now-am/now-am-persistence-jpa/build.gradle:36–40`). 통합 서버는 HR 구현·JPA·GraphQL·MVC 모듈을 조립한다(`now-mvc-server/now-admin-mvc-server/build.gradle:108–113`).

**Git 이력:** `git log -50 --no-merges --name-only -- now-hr`; 2026-07-07 `d10944c62` ~ 2026-11-25 `df5bfd1f7`. 파일·쌍은 커밋당 한 번, 이름 변경 전후 경로는 별도 집계했다.

| 변경 집중 파일 | 커밋 수 |
| --- | ---: |
| `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java` | 18 |
| `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java` | 15 |
| `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java` | 12 |
| `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java` | 10 |

`persistence-jpa/service-default` 13회(Jaccard 0.42), `cmm/persistence-jpa` 7회(0.32), `cmm/service-default` 7회(0.27), `inter/inter-default` 6회(0.50). 저장/서비스의 동시 변경은 기간·트리 규칙을 대상으로 공동 계약 검증을 우선할 신호다.

## 3. 영역별 상세 진단 및 리팩토링 후보

### [BUILD-01] GraphQL과 암호화 구현 타입이 전이 클래스패스로 유입
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-hr/now-hr-graphql-service/build.gradle:26–33`, `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java:20–39`, `now-hr/now-hr-persistence-jpa/build.gradle:28–44`, `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java:40–62`, `now-hr/now-hr-webmvc/build.gradle:24–31`, `build.gradle:32–39,55–87,103–123,295–319`.
- **현재 문제점:** GraphQL 계약이 `api service`를 선언해 업무 타입을 하위 소비자까지 내보낸다. JPA 모듈의 공통 암호화 `api`는 `HrUserJPAdapterRepository`의 공개 생성자에서 실제 타입을 사용하므로 단순 하향 변경이 어렵다. 소스 없는 웹 모듈의 WebFlux, 루트와 서브모듈의 테스트/BOM 중복은 제거 후보이며 실제 resolve 버전 충돌은 미확인이다.
- **리팩토링 방향:** GraphQL 계약이 DTO만 참조하는 경우 `api cmm`으로 바꾸고 업무 타입은 구현이 직접 가져온다. JPA 구현 생성자 호출을 서버의 조립 경계 내부로 두고 나서 crypto 노출 범위를 줄인다. 빈 웹 모듈의 런타임 영향과 발행 소비자를 확인하고, 반복 설정은 `build-logic`으로 옮긴다.
- **기대 효과 & 주의사항:** 컴파일 클래스패스에 우연히 노출된 구현 타입 사용을 줄인다. `mavenLocal()`의 해석 우선순위를 점검하고 라이브러리/서버의 발행 및 검증 조건을 비교한다. 현재 버전 카탈로그는 없다.

### [MOD-01] 원본 연락처 해석이 JPA·inter·GraphQL에 분산
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java:221–313,517–543`, `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java:55–115`, `now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java:84–100`, `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java:94–135`, `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.user.graphqls:36–55,117–124`.
- **현재 문제점:** 원본 읽기를 JPA와 캐시 조회 구현이 각각 복호화한다. JPA는 원본 조회 시 암호문 필드를 비우지만 inter는 `toBuilder()` 복사 후 평문만 덮어써 기존 암호문을 그대로 갖는다. API resolver는 호출자의 `isOrigin`을 전달하고 일반 DTO에 `@ToString`이 있으며 평문과 암호문 필드가 함께 있다. 공통 GraphQL 인가나 운영 로그의 실제 동작까지 확인한 것은 아니다.
- **리팩토링 방향:** 기본 조회와 원본 조회를 명시적 업무 계약으로 구분하고 원본 읽기의 권한 확인 및 감사 정책을 그 진입점에 둔다. 암호문 DTO를 외부 응답과 분리하고, 하나의 연락처 매핑 구현으로 JPA·캐시 반환 정책을 일치시킨다.
- **기대 효과 & 주의사항:** 캐시 hit/miss와 GraphQL/도메인 간 소비 경로에서 같은 마스킹이 적용된다. 기존 해시 검색 및 빈 값·구버전 데이터, 합성 연락처를 통한 인가·문자열화 회귀를 확인한다.

### [SAFE-01] 기간 겹침 선조회와 저장 사이의 경쟁 상태
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:136–173,253–303,361–380`, `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java:25–53`, `docs/db/dbml/hr.dbml:115–153`.
- **현재 문제점:** `add/edit`의 기간 겹침은 `COUNT`로 조회 후 별도 저장한다. 두 트랜잭션이 같은 소속의 겹침을 동시에 검사하면 둘 다 0을 볼 수 있다. 대표부서 변경도 기존 조회/일괄 상태 변경/저장으로 분리되어 있다. 일반 트랜잭션 애너테이션만으로 두 흐름의 직렬화는 확인되지 않는다. 퇴직 정리 `cleanupForOut()`은 관계별 edit를 호출하므로 대량 소속에서는 변경 건수에 비례해 쓰기 비용이 증가한다.
- **리팩토링 방향:** 사용자별 안정적인 상위 행 잠금 또는 DB에서 강제할 수 있는 동등한 직렬화 경계를 정하고, 기간 판정/대표 교체를 하나의 저장 작업으로 보장한다. 퇴직의 정상 종료와 예약 무효화 이벤트를 보존하며 변경 건수·쿼리 수를 측정한 뒤 일괄 저장 여부를 결정한다.
- **기대 효과 & 주의사항:** 단일 스키마 내 동시 요청에도 불변조건이 유지된다. `[시작, 종료)` 경계, 열린 기간, 신규·수정·퇴직의 상호 경쟁을 실제 지원 DB에서 검증한다. 운영에서 중복이 발생했다는 관측은 없다.

### [SAFE-02] GraphQL DataLoader가 첫 번째 필터를 공유
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java:103–146`, `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java:85–96,156–188,235–245`.
- **현재 문제점:** `userMetaList()`·`userDeptList()`는 `itemStatus`를 요청 `GraphQLContext`에 최초 값 하나로 기록하고 DataLoader 키에는 DTO만 넣는다. 한 요청에 같은 필드를 서로 다른 상태 조건으로 조회하면 두 결과를 별개 키로 캐시·배치할 수 없다. 이 경로는 배치 로더를 이미 사용하며, JPA의 기본 DTO 매핑도 사용자 fetch join을 설정한다. 따라서 관찰된 문제는 N+1 확정이 아니라 인자 구분 누락이다.
- **리팩토링 방향:** 로더 키에 `userOid`와 정규화된 `itemStatus`를 넣고, 필터별로 그룹화해 일괄 조회한다. 요청 컨텍스트에는 공유 정책 데이터만 둔다.
- **기대 효과 & 주의사항:** 별칭과 같은 부모의 반복 조회에서도 필터가 분리되며 배치 조회 횟수를 계측할 수 있다. 무인자 조회와 명시적 상태 필터의 기존 의미를 유지한다.

### [TEST-01] 많은 서비스 테스트가 JPA 겹침 쿼리와 실제 resolver를 검증하지 않음
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java:28–105`, `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:136–150`, `now-hr/now-hr-graphql-service-default/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlServiceTest.java:45–59`, `now-hr/now-hr-persistence-jpa/build.gradle:41–49`, `now-hr/now-hr-webmvc-server/build.gradle:65–77`.
- **현재 문제점:** 테스트 소스 19개는 `cmm` 1, `inter-default` 2, `service-default` 13, GraphQL 구현 3에 있다. JPA와 resolver/서버에는 없다. 기간 테스트 일부는 `repository.list()`를 stub하지만 현재 구현은 `countOverlappingAdditionalGroup()`을 호출하므로 기존 테스트 의도와 현재 실행 경로가 어긋난다. 테스트 실행 결과는 확인하지 않았다.
- **리팩토링 방향:** stub을 실제 겹침 계약과 맞추고 DB 테스트에서 입력 기간·동시성을 확인한다. GraphQL 배치 필터 및 원본 인가는 HTTP가 아닌 `GraphQlTester`를 우선 사용해 실제 스키마·resolver를 검증한다. 서버 기동 검증은 실제 조립 경계에 한정한다.
- **기대 효과 & 주의사항:** 기존 단위 테스트 자산을 유지하면서 JPA/조립 공백을 채운다. 생성 태스크를 피하고 대상 모듈만 실행한다(`docs/manual/source-generation-workflow.md:60–67`). 민감정보 로그 유출이나 연결 누수는 이번 정적 범위에서 확정하지 않았다.

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)

- **Phase 1 (Quick Wins - 낮은 리스크, 높은 효과):** 기존 기간 테스트의 계약을 갱신하고 GraphQL 배치 키에 상태를 포함한다. 개인정보 문자열화와 WebFlux 간접 사용을 점검한다.
- **Phase 2 (Structural Refactoring - 모듈 경계 재정비):** 소속 쓰기 직렬화, 원본 조회 권한 및 마스킹 일원화, GraphQL/업무 의존 분리와 빌드 convention 적용. 완료 기준은 동시 변경에서도 단일 대표 소속과 올바른 기간 판정이다.
- **Phase 3 (Deep Architecture Improvement - 장기 과제):** 연락처 저장 표현과 외부 응답 분리, 소속 전환/퇴직 정책의 단일 업무 인터페이스, AM에 제공할 좁은 일괄 자격 조회 계약을 정리한다.

## 5. 다음 단계 제안

1. **소속 정합성 RFC:** 기간·대표부서 불변조건 → 잠금 단위 → 두 트랜잭션 검증.
2. **연락처 조회 경계 RFC:** 원본 권한·감사 → 캐시/JPA 마스킹 동일화 → 기존 소비자 이행.
3. **GraphQL 배치 필터 계획:** 인자 포함 키 → 서로 다른 조건의 동시 조회 테스트 → 쿼리 수 확인.
