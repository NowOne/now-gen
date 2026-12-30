# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

## 1. Executive Summary

`now-am`은 역할·퍼미션·권한 대상·리소스 트리·권한 해시를 관리하는 12개 모듈의 Gradle 도메인이다. JDK 25·Gradle Wrapper 9.1.0·Spring Boot 4.1.2·Spring Data JPA·GraphQL을 사용한다(`settings.gradle:138–149`, `build.gradle:25–30,81–87`, `gradle/wrapper/gradle-wrapper.properties:3`, `docs/db/dbml/am.dbml:47–348`).

**건강도: 업무 단위 테스트는 있으나 권한 적용 경계의 검증이 부족하다.** 우선순위는 **① 권한 캐시 읽기·삭제 키 일치 [SAFE-01] ② 리소스 미등록의 허용 정책을 명시 [SAFE-02] ③ HR 테이블 및 서버 SQL 설정에 걸친 결합 축소 [MOD-01]**다.

기준 HEAD `b9c4b6b67`. 등록된 166개 모듈의 빌드 스크립트, AM 코드·DBML·관리 서버 설정을 정적으로 대조했다. 루트 `now-am/GLOSSARY.md`는 없으며 `docs/specs/now-am/GLOSSARY.md`를 사용했다. 빌드·테스트·GenTest와 배포 환경에서의 접근 확인을 수행하지 않았다.

## 2. 서브모듈 토폴로지 및 의존성 매트릭스

`now-am-` 및 `CM:` 접두사(`:now-cm:now-cm-`)를 생략했다. 근거 라인은 해당 모듈의 `build.gradle`; A=`api`, I=`implementation`.

| 모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈 |
| --- | --- | --- | --- |
| `cmm` | 권한 DTO·이벤트·상수 | A CM:cmm/event (32–33) | 키 규칙이 문자열 상수로만 공유 |
| `inter` | 외부 권한 모델 조회 계약 | A cmm (31) | 권한·메뉴 응집 경계 |
| `inter-default` | 권한·메뉴 캐시, URL 접근 판정 | A CM:cache, service/inter (34–37) | 조회 키와 무효화 키 불일치 |
| `service` | 역할·퍼미션·리소스 서비스 계약 | A CM:service, cmm (35–37) | 리소스와 권한 해시 관계 계약 |
| `service-default` | 변경 처리·이벤트·무효화 | A CM:cache/event, persistence/service; I HR inter, Share inter (35–43) | 이벤트 실패/무효화 순서 영향 |
| `persistence` | AM 저장소 계약 | A CM:repository, cmm (34–36) | HR 판정 데이터 의존이 드러나지 않음 |
| `persistence-jpa` | 엔티티·트리·역할/권한/메뉴 native SQL | A CM:data-jpa, persistence; I HR persistence-jpa (36–40) | HR 물리 스키마 및 배포 리소스 결합 |
| `graphql-service` | 업무용 GraphQL 계약/스키마 | A CM:graphql-service, service (28–30) | 업무 타입 전이 |
| `graphql-service-default` | 위임 및 참조 코드 표시 | A Share inter, graphql-service (29–30) | 외부 계약의 API 노출 재검토 |
| `graphql-service-default-controller` | 권한 관리 resolver | A CM:graphql-controller, graphql-service (31–33) | 실제 조립의 인가 테스트 부재 |
| `webmvc` | 추적 소스 없는 조립 자리 | I CM:data/webmvc, service (28–31) | 사용 없는 의존 후보 |
| `webmvc-server` | 독립 Boot 서버 | I CM:data/graphql/webmvc/webmvc-boot, service-default, persistence-jpa, webmvc (60–69) | 독립 resolver·SQL 조립 검증 필요 |

```text
webmvc-server --I--> service-default, persistence-jpa, webmvc
webmvc --I--> service
service-default --A--> persistence, service; --I--> HR inter, Share inter
persistence-jpa --A--> persistence; --I--> HR persistence-jpa
inter-default --A--> inter, service
graphql-service-default, graphql-service-default-controller --A--> graphql-service
graphql-service --A--> service
inter, service, persistence --A--> cmm
```

생산 선언 기준 내부 15·외부 송신 20·수신 10간선, AM을 포함한 순환 없음. 내부 최장 3간선, 외부 포함 6간선(`graphql-service-default → graphql-service → CM:graphql-service → CM:service → CM:repository → CM:data → CM:cmm`). `CM:cmm`은 모노레포 37개가 직접 소비하는 기반 허브이지만 AM에서 직접 문제가 확인된 간선은 HR JPA 소비다. 통합 관리 서버는 AM 구현·JPA·GraphQL·MVC를 조립한다(`now-mvc-server/now-admin-mvc-server/build.gradle:116–121`).

**Git 이력:** `git log -50 --no-merges --name-only -- now-am`의 50개(2026-07-20 `dbc994bc9` ~ 2026-11-25 `df5bfd1f7`). 다른 경로의 이름 변경은 별도이고, 파일·쌍은 한 커밋에서 한 번 집계했다.

| 변경 집중 파일 | 커밋 수 |
| --- | ---: |
| `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java` | 20 |
| `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java` | 18 |
| `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleJPAdapterRepository.java` | 12 |
| `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermJPAdapterRepository.java` | 12 |

동시 변경 상위: `persistence-jpa/service-default` 15회(Jaccard 0.41), `service/service-default` 11회(0.42), `inter-default/service-default` 8회(0.27), `persistence-jpa/service` 8회(0.28). 리소스 변경·권한 계산의 종단 검증부터 높은 효용을 얻을 수 있다.

## 3. 영역별 상세 진단 및 리팩토링 후보

### [BUILD-01] 업무 및 참조 도메인 의존의 API 노출 범위가 넓음
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-am/now-am-graphql-service/build.gradle:26–33`, `now-am/now-am-graphql-service-default/build.gradle:26–33`, `now-am/now-am-service-default/build.gradle:32–43`, `now-am/now-am-webmvc/build.gradle:24–37`, `build.gradle:32–39,55–87,103–123,274–319`.
- **현재 문제점:** GraphQL 계약이 `api service`를, 기본 구현이 Share inter를 `api`로 재노출한다. 업무 구현은 HR/Share를 `implementation`으로 선언하므로 같은 도메인에서도 소비자 계약 의도가 다르다. 공개 생성자가 외부 타입을 받는 케이스는 선언 자체가 전이 노출을 요구한다. 소스 없는 `webmvc`의 WebFlux·루트/모듈의 중복 JUnit 설정은 후보이며, 버전 불일치나 라이브러리 취약점은 해석 결과 없이 판단하지 않았다.
- **리팩토링 방향:** GraphQL 계약의 필요한 DTO를 직접 `api cmm`으로 명시하고, 구현 생성자가 외부 타입을 내보내는 경우 그 조립을 패키지 안에 숨긴 뒤 `implementation`으로 내린다. 중복 설정을 library/Boot convention으로 나누고 `mavenLocal()` 해석과 출판 HTTPS 정책을 검토한다. `gradle/libs.versions.toml`은 없다.
- **기대 효과 & 주의사항:** 변경 영향을 컴파일 시점에 명확히 파악할 수 있다. 서버 런타임 및 공개 생성자 소비자, 출판 POM, 독립 앱/관리 앱 스키마를 각각 확인한다.

### [MOD-01] AM 영속성 모듈이 HR 물리 모델과 서버 외부 SQL에 결합
- **심각도 / 난이도:** High / L
- **근거 위치:** `now-am/now-am-persistence-jpa/build.gradle:36–40`, `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleJPAdapterRepository.java:46–60,248–264`, `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermJPAdapterRepository.java:46–61,305–323`, `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml:115–175,262–293`, `now-am/now-am-webmvc-server/src/main/resources/dbquery/db.query.common.xml:1–12`.
- **현재 문제점:** AM JPA는 HR JPA를 직접 의존하고 권한/역할 SQL은 `now_hr_user`, `now_hr_group_user`, `now_hr_group`을 읽는다. 실행 SQL 템플릿은 통합 관리자 서버의 XML에 있으며 어댑터는 `@Value`의 빈 기본값을 허용한다. 독립 서버의 동명 SQL 파일에는 이를 확인하지 못했다. AM 단독 테스트는 실제 HR 행의 상태·기간과 SQL 설정까지 준비해야 권한 계산을 확인할 수 있다.
- **리팩토링 방향:** 우선 SQL 템플릿의 소유권을 AM 어댑터로 옮기고 필수 쿼리 누락 시 조립 시점에 명확히 실패하도록 한다. 그다음 HR이 노출하는 배치 자격 조회 또는 AM 읽기 모델로 경계를 설계한다. `implementation HR JPA` 제거는 대체 모델의 쿼리 횟수와 권한 변경 가시성이 검증된 뒤 진행한다.
- **기대 효과 & 주의사항:** 조직 모델 변경과 권한 판정의 물리 결합을 줄인다. 단순 원격 조회 반복은 기존 join의 처리량을 깎을 수 있어, 대표·추가 소속·기간과 상태를 다루는 동일 결과 테스트 및 쿼리 수 비교가 선행되어야 한다.

### [MOD-02] 리소스 트리·권한 매핑·메뉴 투영이 같은 구현에 집중
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java:97–171,177–242`, `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java:295–336,343–434`.
- **현재 문제점:** 가장 자주 바뀐 업무 구현은 트리 이동/상태 전환과 권한 해시 조합을 함께 맡고, 436줄 어댑터는 CRUD·트리 잠금·메뉴 SQL 선택 및 튜플 투영을 맡는다. `removePerm()`은 존재하지 않는 리소스를 조회한 뒤 바로 `dto.getOid()`를 호출하지만 `addPermList()`에는 동일 상황의 반환 규칙이 있다.
- **리팩토링 방향:** 리소스 변경 명령, 권한 할당 명령, 메뉴 읽기 인터페이스를 코드 안에서 구분한다. 메뉴 질의 네 가지는 현재 파라미터와 공개 메뉴 의미를 유지한 채 읽기 어댑터로 옮긴다. 누락 리소스의 계약을 통일한다.
- **기대 효과 & 주의사항:** 트리 규칙 변경이 메뉴 쿼리 수정으로 번지지 않는다. 권한 해시와 트리 갱신을 한 트랜잭션으로 묶어야 하는 기존 경로 및 반환값 호환은 유지한다.

### [SAFE-01] 사용자별 권한 무효화가 조회 캐시 키와 다름
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java:59–115,120–156`, `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationService.java:39–95`, `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleSubjectEventListener.java:47–96,128–149`, `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/LocalDistCmCache.java:193–212`, `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/CacheConfig.java:99–135`.
- **현재 문제점:** 읽기·쓰기는 `compOid + ":" + prefix + userOid`, 정밀 삭제는 `prefix + userOid`를 사용한다. 관리 서버가 쓰는 실제 캐시 어댑터는 받은 키를 그대로 하위 캐시들에 넘긴다. 영향 사용자 계산이 성공하면 전체 삭제 분기는 동작하지 않으므로, 역할 해제 이후에도 해당 경로의 기존 캐시가 남을 수 있다. 또한 리스너는 감사 이력을 무효화보다 먼저 수행하므로 이력 저장 예외가 후속 무효화를 막을 수 있다.
- **리팩토링 방향:** 하나의 권한 캐시 키 계약을 읽기/무효화 양쪽이 사용하도록 한다. 기존 키를 변경한다면 이전 키 폐기 전략을 같이 둔다. 이력 적재 실패와 무효화는 독립적으로 관측·재처리할 수 있게 한다.
- **기대 효과 & 주의사항:** 캐시가 데워진 상태에서도 권한 제거 후 재조회 결과가 반영된다. 단일 스키마 기준으로 실제 L1/L2 키, 정확한 사용자 대상 및 이전 키 제거를 검증한다. 권한이 부당하게 행사되었다는 관측은 없다.

### [SAFE-02] 접근 정책에서 미등록과 명시적 공개의 구분이 없음
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java:28–78`, `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java:59–76`, `now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java:33–72,90–100`.
- **현재 문제점:** `check()`는 미등록 리소스와 권한 해시가 비어 있는 활성 리소스를 허용한다. 미등록을 의도적인 공개로 사용하는 서비스에서는 호환 정책일 수 있지만, 보호 리소스의 등록/클라이언트 설정이 빠졌을 때 이 판정기만으로 구분하지 못한다. 상위 Spring 필터 및 배포 설정의 전체 결과는 검증하지 않았다.
- **리팩토링 방향:** 보호/공개/미등록을 명시적 판정으로 구분한다. 보호 범위가 요구하는 정책에서만 등록 실패를 거부하도록 적용하고, 현재 공개 경로의 인벤토리와 테스트를 먼저 만든다.
- **기대 효과 & 주의사항:** 운영 리소스 등록 오류를 탐지하기 쉬워진다. 일괄로 기본 거부로 바꾸면 정상 관리/공개 흐름이 끊길 수 있으므로 판정기 단독 및 실제 서버 정책 순으로 검증한다.

### [TEST-01] 권한 계산 테스트와 실제 저장/인가·캐시 조립 사이의 간극
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationServiceTest.java:61–78`, `now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java:33–72,95–100`, `now-am/now-am-persistence-jpa/build.gradle:36–47`, `now-am/now-am-webmvc-server/build.gradle:65–77`.
- **현재 문제점:** 테스트 소스 22개는 inter 구현 7, 업무 구현 13, GraphQL 컨트롤러 2이며 픽스처도 포함한다. 현재 인가 테스트는 mock join point로 Aspect를 직접 호출하고, 캐시 테스트는 호출된 삭제 메서드를 검증한다. 실제 읽기·삭제 동일 키, 서버의 resolver/Aspect 연결, HR SQL join과 상태/기간을 보호할 JPA/서버 테스트가 없다.
- **리팩토링 방향:** 권한 할당 → 캐시 워밍 → 해제 → 재조회 검증을 실제 캐시 계약에서 수행한다. JPA는 기간 및 조회 성능, 통합 관리 서버는 resolver별 인가 및 미등록 처리에 집중한다.
- **기대 효과 & 주의사항:** 현재 테스트를 살리면서 조립 경계의 공백을 보완한다. 한정된 네이티브 쿼리는 행마다 별도 조회하는 코드가 아니며, 전체 N+1·리소스 누수·민감 로그는 확인된 문제로 분류하지 않았다. 테스트는 생성 태스크가 포함되지 않는 경로로 실행한다(`docs/manual/source-generation-workflow.md:60–67`).

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)

- **Phase 1 (Quick Wins - 낮은 리스크, 높은 효과):** 권한 키 통일과 재조회 테스트, `removePerm()`의 누락 처리 통일, WebFlux 및 전이 API 사용처 확인.
- **Phase 2 (Structural Refactoring - 모듈 경계 재정비):** 미등록 리소스 정책과 기존 공개 경로를 형상화하고, AM이 SQL을 소유하며 기동 시 검증하도록 구성한다. GraphQL/BOM 의존성 정리를 적용한다.
- **Phase 3 (Deep Architecture Improvement - 장기 과제):** HR 자격 조회 인터페이스나 AM 읽기 모델과 동시성·일관성 계약을 정한 뒤 HR JPA 직접 의존 제거를 검증한다. 리소스 명령과 메뉴 투영을 분리한다.

## 5. 다음 단계 제안

1. **권한 캐시 일관성 계획:** 하나의 키 계약 → 기존 키 폐기 → 실제 L1/L2 해제 회귀.
2. **리소스 인가 정책 RFC:** 등록/공개/미등록 상태 정의 → 기존 경로 이행 → 실제 서버 계약 검증.
3. **HR/AM SQL 경계 RFC:** SQL 소유권 정리 → 자격 데이터 계약 → 지원 DB에서 결과/쿼리 수 동등성 확인.
