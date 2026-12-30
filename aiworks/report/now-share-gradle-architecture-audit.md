# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

## 1. Executive Summary

- **한 줄 요약:** `now-share`는 `now-msa`의 명시적 Gradle 하위 프로젝트 166개 중 12개를 차지하며, JDK 25·Gradle Wrapper 9.1.0·Spring Boot 4.1.2 기반에서 공유 설정·코드·그룹·인증 코드·서버 키·IP 필터·영속 캐시·변경 이력을 Java 인터페이스, JPA 어댑터, GraphQL, MVC 서버로 분리한다(`settings.gradle:95–106`, `gradle/wrapper/gradle-wrapper.properties:3`, `build.gradle:25–30,81–87`, `docs/db/dbml/share.dbml:13–22`).
- **건강도: 개선 필요.** 선언된 생산 의존성에 `now-share`가 포함된 순환은 없고, 업무 서비스는 JPA 구현 대신 저장소 계약을 사용한다. 반면 데이터 정합성과 보안의 핵심 규칙이 DTO·공통 구현·서버 조립에 흩어져 있고, 대상 프로젝트의 테스트 소스 한 파일은 이를 보호하지 못한다.
- **우선순위 Top 3**
  1. **[SAFE-01] 서버 키 관리 응답에서 개인키 암호문 제거:** 통합 관리자 스키마가 조회·변경 결과 타입에 `privateKey`를 선언하고, 영속성 어댑터가 그 값을 동일 DTO로 전달한다.
  2. **[SAFE-02] 두 영속 캐시의 TTL 단위 일치:** 저장과 정리는 밀리초를 사용하지만 읽기는 초를 넘긴다. 정리 전에 만료 항목이 계속 조회될 수 있다.
  3. **[SAFE-03] 이력 기록과 실제 롤백 완료의 의미 일치:** 롤백 이력을 추가하는 경로와 대상에 변경을 적용하는 경로가 분리되어 있고, 현재 공통 발행 구현에는 공유 설정·코드 처리 분기가 없다.

**조사 기준:** `local/devel`, HEAD `b9c4b6b67927f781b74ef2123fa0a23014faa3c1`. 루트 설정과 명시적으로 include된 166개 모듈의 빌드 스크립트에서 정적 의존 선언을 읽고, `now-share` 12개와 유관 생산 코드·리소스를 대조했다. 표의 수치는 Gradle 평가 결과나 실제 배포 구성을 뜻하지 않는다. 기존 Graphify 질의는 대상 모듈 관계를 반환하지 않아 원본 파일과 Git으로 확인했다. `GLOSSARY-MAP.md:30,41`의 `now-share/GLOSSARY.md` 및 관련 `now-cm`·`now-inter`·`now-mvc-server` 루트 용어집은 없으며, `docs/specs/now-share/GLOSSARY.md`와 `docs/db/dbml/share.dbml`을 확인했다. 별도 용어집의 REST 모듈·행 단위 `compOid` 설명(`docs/specs/now-share/GLOSSARY.md:22–34,44–55`)은 현재 include 및 DBML 컬럼 정의와 일치하지 않는다. 이 보고서는 현행 코드와 설정을 우선한다.

## 2. 서브모듈 토폴로지 및 의존성 매트릭스

아래 이름에서 `now-share-`, `CM:` 대상에서 `:now-cm:now-cm-`를 생략했다. 각 행의 라인은 `now-share/now-share-<모듈명>/build.gradle` 기준이다. `A`는 `api`, `I`는 `implementation`이며, 프로젝트 의존만 표시했다.

| 모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈 |
| --- | --- | --- | --- |
| `cmm` | DTO·입력·이벤트·캐시 키 상수 | A: `CM:cmm`, `CM:event` (32–33) | 내부 영속 DTO와 전송 모델이 같은 JAR에 있음 |
| `inter` | 타 도메인용 설정·코드·키·캐시·이력 계약 | A: `CM:cmm`, `CM:event`, `cmm` (32–35) | `cmm` 경유 노출과 직접 선언 중복 점검 |
| `inter-default` | 타 도메인 계약 구현, 캐시 조회·직렬화 | A: `CM:cache`, `service`, `inter` (34–37) | 읽기·캐시 정책 집중, Gson 선언 점검 |
| `service` | 업무 서비스 계약 | A: `CM:service`, `cmm` (35–37) | 계약 모듈에 Spring 구현 의존 선언 |
| `service-default` | 변경 트랜잭션·이벤트·키 관리·롤백 | A: `CM:cache`, `CM:crypto`, `persistence`, `service`; I: `:now-inter:common` (35–41) | 공통 계약 묶음 역참조, 테스트 부족 |
| `persistence` | 도메인 저장소 계약 | A: `CM:repository`, `cmm` (34–36) | 계약 모듈에 Spring 구현 의존 선언 |
| `persistence-jpa` | 엔티티·Spring Data 저장소·DTO 매핑 | A: `CM:data-jpa`, `persistence` (36–38) | 캐시 어댑터 복제 및 TTL 단위 오류 |
| `graphql-service` | GraphQL 서비스 계약과 `graphql/` 스키마 리소스 | A: `CM:graphql-service`, `service` (28–30) | 업무 서비스 모듈이 계약을 통해 전이 노출됨 |
| `graphql-service-default` | GraphQL 업무 위임·일부 특화 연산 | A: `graphql-service` (29) | 순수 위임 구현과 특화 어댑터가 공존 |
| `graphql-service-default-controller` | GraphQL Query/Mutation 진입점 | A: `CM:graphql-controller`, `graphql-service` (31–33) | 통합 서버 스키마와 별도 관리, 계약 테스트 없음 |
| `webmvc` | 현재 추적 소스·리소스 없는 라이브러리 조립 자리 | I: `CM:data`, `CM:webmvc`, `service` (28–31) | WebFlux까지 런타임에 전이되는 빈 모듈 |
| `webmvc-server` | 독립 Boot 진입점, 프로필·DB·스키마 리소스 | I: `CM:data`, `CM:graphql`, `CM:webmvc`, `CM:webmvc-boot`, `service-default`, `persistence-jpa`, `webmvc` (60–69) | 통합 서버와 GraphQL·이벤트·암호화 조립이 다름 |

**의존성 방향:** 화살표는 소비자 → 의존 대상이다. 외부 기반 모듈의 직접 간선은 위 표에 모두 표시했다. 아래 `share` 내부 간선은 15개다.

```text
webmvc-server ──I──> service-default, persistence-jpa, webmvc
webmvc ─────────I──> service
service-default A──> service, persistence
persistence-jpa A──> persistence
inter-default ──A──> inter, service
graphql-service-default ────────────A──> graphql-service
graphql-service-default-controller ─A──> graphql-service
graphql-service ────────────────────A──> service
service, persistence, inter ────────A──> cmm
```

- **외부 진입:** `now-mvc-server/now-admin-mvc-server/build.gradle:91–96`은 `inter-default`, `service-default`, `persistence-jpa`, GraphQL 구현 및 컨트롤러, `webmvc`를 `implementation`으로 조립한다. `now-inter/common/build.gradle:48`은 `inter`를 `api`로 재노출한다. 또한 `now-hr/now-hr-service-default/build.gradle:37`, `now-hr/now-hr-graphql-service-default/build.gradle:29`, `now-am/now-am-service-default/build.gradle:40`은 직접 `implementation`, `now-am/now-am-graphql-service-default/build.gradle:29`는 직접 `api`로 `inter`를 사용한다. 명시적 프로젝트 간선 기준으로 외부 → Share 11개, Share → 외부 19개다.
- **깊이와 공통 허브:** Share 내부의 최장 경로는 3간선(`graphql-service-default → graphql-service → service → cmm`), 외부까지는 6간선(`graphql-service-default → graphql-service → CM:graphql-service → CM:service → CM:repository → CM:data → CM:cmm`)이다. 외부 연쇄는 `now-cm/now-cm-graphql-service/build.gradle:26–28`, `now-cm/now-cm-service/build.gradle:34–35`, `now-cm/now-cm-repository/build.gradle:32`, `now-cm/now-cm-data/build.gradle:28`에서 확인했다. `now-cm-cmm`은 다른 명시적 모듈 37곳에서 직접, 159곳에서 생산 의존 경로로 도달한다. 높은 의존 빈도만으로 분리를 결정할 근거는 부족하다. 직접 유입 3개·전이 도달 31개인 `now-share-cmm`의 실제 문제는 키 DTO 같은 내부 데이터가 도메인 간 계약과 API 응답에 함께 실리는 것이다. 두 공통 모듈 모두 `api`·`implementation` 등을 포함한 선언 그래프 기준이며, 전이 *컴파일* 클래스패스 모듈 수는 아니다.
- **순환 여부와 집계 한계:** `now-share`에서 출발해 `project("…")` 형태의 비테스트 간선을 방문했을 때 순환은 없었다. `service-default → now-inter:common → now-share:inter`는 도메인으로 돌아오지만 `inter`가 구현에 의존하지 않아 모듈 순환이 아니다. `settings.gradle`에 없는 `now-cm-gen/source/now-share-mvc` 등의 예제 스크립트, 암묵적 부모 프로젝트, 주석 처리된 선언, 외부 아티팩트 및 런타임 빈 그래프는 집계에서 제외했다.

**변경 핫스팟 및 동시 변경.** `git log -50 --no-merges --format=… --name-only -- now-share`로, 대상 경로에 변경이 있는 비병합 커밋 50개(`1d2cdbf6a`, 2026-10-02 ~ `b43c6f291`, 2026-11-26)를 집계했다. 파일/모듈은 커밋당 한 번, 모듈 쌍은 같은 커밋의 두 경로가 모두 변경된 경우 한 번 집계했다. Jaccard는 `동시 변경 / 둘 중 하나라도 변경`이다. 포맷 변경과 삭제도 포함하며 이름 변경 전후 경로를 합산하지 않았다.

| 변경 집중 파일 | 커밋 수 |
| --- | ---: |
| `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java` | 12 |
| `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareSolidCacheJPAdapterRepository.java` | 12 |
| `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java` | 11 |
| `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java` | 8 |
| `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareConfigJPAdapterRepository.java` | 7 |
| `now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java` | 6 |

| 동시 변경 모듈 쌍 | 개별 커밋 수 | 동시 변경 | Jaccard |
| --- | ---: | ---: | ---: |
| `inter-default` ↔ `service-default` | 16 / 19 | 8 | 0.30 |
| `persistence-jpa` ↔ `service-default` | 21 / 19 | 8 | 0.25 |
| `inter-default` ↔ `persistence-jpa` | 16 / 21 | 6 | 0.19 |
| `inter` ↔ `inter-default` | 5 / 16 | 4 | 0.24 |

`4653ae5d4`의 `groupOid` 전환은 DTO·JPA 어댑터·엔티티·GraphQL 스키마, 후속 `b43c6f291`은 Share 서버의 생성 템플릿과 `now-cm-webui`의 운영 화면 리소스를 변경했다. 도메인 필드 변경이 여러 계약에 걸치는 실제 사례다. `09b4fb47f`는 두 캐시 어댑터와 GraphQL 컨트롤러를 함께 바꾸면서 일부 삭제 기능을 이미 공통화했다. 이력에 나타나는 `persistence-rest`·`persistence-rest-controller`는 현재 토폴로지에서 제거된 과거 경로다(`66e981a3b`, `91558c85a`). 동시 변경 건수는 리팩토링 후보를 고르는 근거로 사용했고, 그 자체를 모듈 통합 근거로 사용하지 않았다.

## 3. 영역별 상세 진단 및 리팩토링 후보

심각도는 영향 범위와 현재 코드의 근거 강도를, S/M/L은 각각 국소 수정 / 복수 모듈 검증 / 계약·데이터 마이그레이션이 필요한 범위를 뜻한다. 보안 항목은 방어적 코드 리뷰이고 배포 환경에서 접근을 시도하지 않았다.

### [BUILD-01] GraphQL 계약이 내부 업무 서비스 모듈을 전이 노출
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-share/now-share-graphql-service/build.gradle:26–33`, `now-share/now-share-graphql-service/src/main/java/com/nowone/share/graphql/service/ShareConfigGqlService.java:13–24`, `now-share/now-share-graphql-service-default/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareConfigGqlService.java:13–25`, `now-inter/common/build.gradle:35–48`, `now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareServerKeyService.java:32–45`.
- **현재 문제점:** GraphQL 계약의 `ShareConfigGqlService`는 `GqlService`와 `ShareConfig.DTO`를 사용하고, 업무 `ShareConfigService`를 소비하는 곳은 기본 구현 클래스다. 현재 GraphQL 계약이 `api service`를 선언해 컨트롤러를 포함한 소비자 컴파일 클래스패스에 내부 업무 서비스가 같이 들어간다. `now-inter:common`도 12개의 프로젝트를 `api`로 묶어 `DefaultShareHistoryService`처럼 한 계약이 필요한 모듈에 다수 도메인 계약을 공급한다. 반면 `CryptoService`·`KeyPairCryptor`는 공개 구현 생성자의 타입이므로 암호화 의존성을 기계적으로 `implementation`으로 내릴 수 없다.
- **리팩토링 방향:** GraphQL 계약에서 업무 서비스 타입 사용을 전수 확인한 뒤 `graphql-service: api(project(':now-share:now-share-cmm'))`, `graphql-service-default: implementation(project(':now-share:now-share-service'))`로 재배치한다. 직접 생성자를 호출하는 소비자나 공개 생성자 계약을 유지해야 하는 경우 그 연동 타입의 노출은 유지하거나 조립 패키지에 숨긴 뒤 내린다. `now-inter:common`에서의 롤백 계약 분리는 [MOD-03]과 함께 진행한다.
- **기대 효과 & 주의사항:** 내부 서비스 의존을 직접 선언해야 하므로 클래스패스에 우연히 들어온 타입을 쓰기 어려워진다. 통합 서버와 `now-am`·`now-hr` 소비자의 컴파일, 출판 POM 및 Gradle 메타데이터의 범위 차이를 확인한다. `api → implementation`만으로 런타임 의존은 사라지지 않는다([Gradle Java Library](https://docs.gradle.org/current/userguide/java_library_plugin.html)).

### [BUILD-02] 루트 일괄 구성과 Share 발행·테스트 설정 중복
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `build.gradle:32–39,55–87,103–123,125–148,260–262,274–319`, `now-share/now-share-cmm/build.gradle:10–39`, `now-share/now-share-persistence-jpa/build.gradle:10–24,40–48`, `now-share/now-share-graphql-service-default/build.gradle:31–40`, `now-share/now-share-webmvc-server/build.gradle:1–5,51–55,75–83`.
- **현재 문제점:** 루트가 Java·발행·BOM·포매터·테스트 런처를 모든 하위 프로젝트에 주입한다. Share 라이브러리 11개는 JAR·`MavenPublication` 설정을 각각 반복하고, 12개 모두 `useJUnitPlatform()`을 반복한다. 4개 라이브러리는 루트의 Boot BOM 관리 위에 JUnit BOM/Mockito/launcher 버전까지 다시 선언한다. Boot 플러그인 버전과 `springBootVersion`은 현재 둘 다 `4.1.2`이지만 별도 위치에서 수정하며, `commonsIoVersion`은 루트에 같은 값으로 두 번 선언되어 있다. 이것은 확인된 선언 중복이며 현재 해석 버전 충돌은 아니다.
- **리팩토링 방향:** Share 한 모듈에서 중복 JUnit 설정을 줄이고 해석 버전·테스트 JVM 옵션 차이를 먼저 확인한 뒤, `build-logic` 포함 빌드의 `now.java-library`(툴체인·JUnit·포매터), `now.maven-publish`(라이브러리 발행), `now.boot-app`(서버 전용) 규칙으로 이동한다. Boot/BOM 버전의 기준을 단일화하고, 필요 시 현재 없는 `gradle/libs.versions.toml`을 별도 변경으로 도입한다. 카탈로그 도입 시에도 BOM과 실제 선택 버전은 따로 검증한다.
- **기대 효과 & 주의사항:** 개별 스크립트에서 적용 규칙이 보이고 구성 시점 결합이 줄어든다([Gradle 공통 빌드 로직](https://docs.gradle.org/current/userguide/sharing_build_logic_between_subprojects.html)). `group`/`artifactId`/`version`, Nexus 릴리스·스냅샷 라우팅, 일부 모듈의 `mavenLocal()` 발행, `-parameters`, Mockito 에이전트 주입, 서버 JAR/Boot JAR 이름은 기준선과 비교한다.

### [BUILD-03] 실행 모듈에 전이되는 미사용 후보와 재현성 저해 저장소 설정
- **심각도 / 난이도:** Medium / S
- **근거 위치:** `now-share/now-share-webmvc/build.gradle:24–33`, `now-share/now-share-service/build.gradle:30–38`, `now-share/now-share-persistence/build.gradle:30–37`, `now-share/now-share-service-default/build.gradle:32–41`, `now-share/now-share-inter-default/build.gradle:30–37`, `now-share/now-share-persistence-jpa/build.gradle:28–38`, `now-share/now-share-webmvc-server/build.gradle:57–58`, `now-share/now-share-webmvc-server/src/main/java/com/nowone/web/spring/config/QueryDslConfig.java:3–32`, `settings.gradle:10–15`, `build.gradle:36–39,274–290`.
- **현재 문제점:** 추적 파일 기준 `webmvc`에는 빌드 스크립트만 있는데 두 서버가 이 모듈을 포함하며, `spring-webflux`가 실행 클래스패스까지 전이된다. `service`·`persistence` 각각의 9개 Java 계약에 Spring import·애너테이션이 없고(예: `now-share/now-share-persistence/src/main/java/com/nowone/share/persistence/ShareConfigRepository.java:11–23`), `service-default`에는 `now-cm-cache` 직접 타입 참조가, `inter-default`에는 Gson 직접 참조가 확인되지 않았다. JPA 모듈에는 QueryDSL SQL 직접 import가 없지만 서버의 `QueryDslConfig.querydslConfiguration()`은 사용하므로 양쪽에서 한꺼번에 지울 수 없다. 루트는 Maven Central보다 먼저 로컬 저장소에서 동일 좌표를 해석할 수 있고, `allowInsecureProtocol=true`가 설정된 공통 발행은 Nexus URL이 HTTP일 때 암호화되지 않은 전송을 허용한다. 실제 URL이나 알려진 CVE의 적용 여부는 확인하지 않았다.
- **리팩토링 방향:** 조립별 런타임 차이를 확인하면서 빈 `webmvc`의 의존성, 계약 모듈의 Spring 선언, `service-default`의 캐시 재노출, `inter-default` Gson, JPA 쪽 SQL QueryDSL 순으로 제거 후보를 하나씩 검증한다. 로컬 해석은 명시적 개발 옵션으로 제한하고, milestone/snapshot 저장소는 필요한 그룹으로 한정한다. Nexus HTTPS 지원을 확인한 뒤 insecure 허용 옵션을 제거한다.
- **기대 효과 & 주의사항:** 불필요한 클래스패스와 개발자별 해석 차이가 줄어든다. 삭제 전 `dependencies`/`dependencyInsight`, 별도 사용자 홈에서의 해석, 부트 조립 테스트로 간접 사용을 확인한다. 버전의 구형 여부나 취약점 판정은 실제 해석 결과와 보안 공지를 대조한 뒤 기록한다.

### [MOD-01] ShareConfig의 얇은 GraphQL 위임과 서버별 스키마 조립
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-share/now-share-graphql-service/src/main/java/com/nowone/share/graphql/service/ShareConfigGqlService.java:13–24`, `now-share/now-share-graphql-service-default/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareConfigGqlService.java:13–29`, `now-share/now-share-graphql-service/src/main/resources/graphql/mvc.ShareConfig.graphqls:5–22`, `now-share/now-share-webmvc-server/build.gradle:65–69`, `now-share/now-share-webmvc-server/src/main/resources/application.yml:21–30`, `now-mvc-server/now-admin-mvc-server/build.gradle:91–96`, `now-mvc-server/now-admin-mvc-server/src/main/resources/application.yml:42–47`.
- **현재 문제점:** 기본 CRUD의 GraphQL 계약과 구현 각각은 `GqlService<DTO, String>`의 구체화 및 생성자 위임만 한다. 특화 로직이 없는데도 컨트롤러, GraphQL 계약, GraphQL 구현이 독립 발행 단위다. 또 독립 서버는 GraphQL 구현·컨트롤러 의존을 주석 처리한 상태에서 GraphQL 설정이 남아 있고, 통합 서버는 이를 조립하지만 `graphqlall/`, `graphqlcstm/`에서 스키마를 읽는다. `graphql/`에 있는 Share 계약 JAR의 스키마를 갱신하는 것만으로 통합 서버 API 변경이 보장되지 않는다.
- **리팩토링 방향:** 현재 운영 기준 스키마의 소유 위치를 하나로 정하고, 대상 서버의 스키마 경로에 동일 리소스를 명시적으로 연결한다. `ShareConfig`부터 순수 위임을 단일 GraphQL 어댑터 내부로 축소하고, `DefaultShareHistoryGqlService.rollback()`처럼 의미가 다른 특화 연산은 어댑터 안의 별도 정책 진입점으로 유지한다. 독립 서버는 제공 기능을 정의한 뒤 테스트 픽스처 또는 실제 제공 서버 중 하나로 역할을 정한다.
- **기대 효과 & 주의사항:** 스키마와 매핑의 변경 지점이 줄어든다. Query/Mutation 이름·인자·응답, 등록된 빈 이름과 기존 배포 단위를 유지하면서 이전 후 동일 타입이 중복 로딩되지 않는지 확인한다. 독립 서버의 실제 부팅 여부는 정적 진단에서 확정하지 않았다.

### [MOD-02] 공유 조회 어댑터에 설정 해석·검색·캐시 정책 집중
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java:29–53,61–135,138–212`, `now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareConfigEventListener.java:33–89`, `now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java:77–100`, `docs/db/dbml/share.dbml:54–74`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultConfigInterService.java:16–20`.
- **현재 문제점:** 213줄 자체보다 한 클래스가 설정 중복 해석, 코드 정렬/투영, IP 조회, 현재 요청 컨텍스트와 캐시 네임스페이스를 함께 안다는 점이 문제다. `getConfigMap()`은 활성 행을 그룹·정렬 조건 없이 읽고 `configId`가 충돌하면 마지막 순회 값을 사용한다. DBML 유니크 키는 `(group_oid, config_id)`이므로 여러 그룹이 키를 공유할 때 우선순위가 정의되지 않는다. `listCommonIpFilter()`는 `Optional.of(list)`로 null 반환을 처리하지 못하고, 가변 결과를 받으면 복제 없이 캐시·반환한다. 설정·코드·공통 IP 캐시의 prefix 사용을 쓰기 경로에서 찾지 못했으며, 설정 리스너는 이력만 기록한다. 그룹 리스너의 `removeCache()`도 키 계산 후 종료한다.
- **리팩토링 방향:** 기존 `ShareModelInterService` 계약은 유지하고, 업무 서비스에 설정 키 충돌 정책과 조회 범위를 숨긴다. 읽기와 변경이 같은 캐시 키 계산 및 커밋 후 무효화 경로를 사용하도록 하고, 결과 컬렉션은 한 번 스냅샷으로 만들어 저장한다. 중복 키는 기존 데이터를 조사해 명시적 그룹 우선순위 또는 업무상 허용되지 않는 것으로 결정한다.
- **기대 효과 & 주의사항:** 설정 우선순위와 변경 가시성이 일관되고 캐시를 포함한 읽기/쓰기 동작을 같은 인터페이스에서 테스트할 수 있다. `compOid`는 로컬 캐시 네임스페이스에 유지할 수 있지만 조회의 행 격리 조건으로 되돌리지 않는다. IP 목록의 가변성, 기존 코드 OID → 이름 매핑 및 정렬은 소비자 계약으로 확인한다.

### [MOD-03] 감사 이력의 실행 조립이 공통 구현과 통합 서버에 분산
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-share/now-share-service-default/build.gradle:38–41`, `now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java:26–38,62–64`, `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/ShareBeanConfig.java:17–24`, `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/AsyncConfig.java:10–32`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java:27–76`, `now-share/now-share-webmvc-server/build.gradle:60–69`.
- **현재 문제점:** 감사 입력은 `AFTER_COMMIT`·`@Async`·`REQUIRES_NEW`이고, 실제 기록 구현이 실행 스레드에서 `CmScopedHelper.ctx()`를 조회한 뒤 다시 Share의 inter 계약에 위임한다. 통합 서버에는 컨텍스트 데코레이터와 리스너 빈 등록이 있다. 동일한 구성 계약이 Share 독립 서버의 의존 구성에는 드러나지 않는다. 데코레이터가 있는 통합 서버를 두고 컨텍스트 전파가 항상 누락된다고 결론 내릴 수는 없지만, 성공한 최초 커밋과 이력 저장은 원자적이지 않고 실행기·요청 컨텍스트·등록 여부에 의존한다.
- **리팩토링 방향:** 이벤트 발행 시점에 이력 작성에 필요한 불변 메타데이터를 담고, Share 이력 저장과 도메인별 적용 핸들러 사이의 작은 계약을 명시한다. 트랜잭션과 함께 보존해야 하는 감사 이벤트는 같은 트랜잭션에 저장하거나 내구성 있는 아웃박스로 전달한다. 서버는 Share의 완성된 조립 단위를 가져오도록 한다.
- **기대 효과 & 주의사항:** 비웹 발행, 재시작 및 재처리 경계가 명확하고 `service-default`가 전체 `now-inter:common`을 바라보는 결합을 줄일 수 있다. 기존 HR 처리, 동일 이벤트 중복 적용 방지, 실행기 포화/종료 시 전달 정책을 검증한다. 비동기 적재 시 변경 순서와 조회 가시성은 정책으로 명시한다.

### [SAFE-01] 서버 키 DTO의 개인키 암호문이 GraphQL 응답 및 문자열 표현에 포함
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.serverkey.graphqls:5–17,31–50`, `now-share/now-share-graphql-service/src/main/resources/graphql/mvc.ShareServerKey.graphqls:1–20`, `now-share/now-share-graphql-service-default-controller/src/main/java/com/nowone/share/graphql/controller/ShareServerKeyQueryGqlController.java:21–33`, `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareServerKeyJPAdapterRepository.java:132–152`, `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareServerKey.java:90–102,129–160`, `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/impl/DefaultKeyPairCryptor.java:62–78`.
- **현재 문제점:** 관리 조회 타입이 `ShareServerKey.DTO`를 사용하고, DTO에는 저장된 `privateKey`가 매핑되며 스키마의 반환 타입에 필드가 있다. DTO와 입력 타입의 Lombok `@ToString`에도 해당 필드 제외가 없다. 관리 서버는 `DefaultKeyPairCryptor`를 등록해 개인키를 암호화한다(`now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/CryptoConfig.java:87–89`). 관찰된 문제는 암호문이 관리 API와 문자열화 경계까지 운반된다는 점이다. 실제 로그 기록, 평문 유출, 배포 권한 우회 여부는 확인되지 않았다.
- **리팩토링 방향:** 두 스키마에서 개인키 입력/출력 노출을 제거하고, GraphQL 어댑터에 공개키·상태·버전만 담는 결과 타입을 둔다. DTO/입력의 민감 필드를 `toString()`에서 제외한다. 장기적으로 서명·복호화는 내부 작업 인터페이스에서 실행하고 저장된 키 재료를 반환하지 않는다.
- **기대 효과 & 주의사항:** API 및 관측 시스템의 민감 데이터 보유 범위가 줄어든다. 발견된 클라이언트 선택 필드는 함께 마이그레이션하되 내부 키 소비자는 별도 호환성을 유지한다. 합성 키로 스키마·직렬화·문자열화 회귀를 확인한다.

### [SAFE-02] 두 영속 캐시의 TTL 단위 혼용과 어댑터 중복
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java:163–253`, `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareSolidCacheJPAdapterRepository.java:164–257`, `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareDbCacheJPARepository.java:35–56`, `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareSolidCacheJPARepository.java:36–59`, `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java:43–57`, `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/DateUtil.java:56–65`.
- **현재 문제점:** 저장은 `System.currentTimeMillis() + ttlMillis`, 정리는 `DateUtil.currentTime()`을 사용하는 반면 두 어댑터의 `getValueByKey()`는 `findActive(..., DateUtil.currentSecond())`를 호출한다. JPQL은 `expiresAt > :now`를 직접 비교하므로 정리 전 만료 항목이 일반 조회에서 계속 유효할 수 있다. 두 어댑터의 키 검증과 제한 삭제 로직이 거의 같고, SolidCache 쪽만 정상 miss에도 원본 키를 오류 로그에 남긴다.
- **리팩토링 방향:** 두 조회 경로를 epoch millis 기준으로 정렬하고, 만료 시각과 같은 순간의 조회/정리 조건을 명시한다. 두 어댑터에 동일한 계약 테스트를 적용한 뒤 공유할 만료 판정 및 키 일치 검사를 기존 `AbstractSolidCacheJPAAdapter`로 모은다. 원본 키 대신 안전한 식별자나 결과 구분을 기록한다.
- **기대 효과 & 주의사항:** 청소 스케줄과 독립적으로 TTL이 적용된다. 기존 레코드의 밀리초 저장 형식 및 두 테이블을 유지한 채, 활성·만료 직전/정각/이후·무기한·제한 삭제를 확인한다. 오래된 데이터가 실제로 초 단위로 적재되었는지는 배포 데이터 없이 확정할 수 없다.

### [SAFE-03] 이력 추가와 대상 상태 롤백의 완료 계약 불일치
- **심각도 / 난이도:** High / L
- **근거 위치:** `now-share/now-share-graphql-service-default-controller/src/main/java/com/nowone/share/graphql/controller/ShareHistoryMutationGqlController.java:60–62`, `now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java:60–92`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRollbackEventInterService.java:21–32`, `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareHistoryJPARepository.java:22–26`, `docs/db/dbml/share.dbml:383–386,412–416`, `docs/specs/now-share/SRS.md:194,513`.
- **현재 문제점:** GraphQL 컨트롤러는 롤백 호출을 위임한다. `rollback()`은 미존재·대상 타입·최신 버전·현재 상태를 검사하지 않고 `get(oid)`를 역참조해 신규 이력 작성 후 원본 DTO를 발행하고 반환한다. 기본 발행기는 HR 사용자 타입에서만 이벤트를 발행하므로 공유 설정·코드에 대해서는 이 구현대로라면 이력만 추가될 수 있다. 또한 발행 호출은 메서드 안에서 이루어지며, 이를 일반적인 커밋 후 전달 보장으로 볼 수 없다. `MAX(targetVersion)+1` 방식은 동시 요청에서 같은 번호를 산출할 수 있다. DBML에는 유니크 제약이 있으나 실제 DDL 적용 여부는 미확인이다. SRS 일부는 최신성 검증을 호출자에게 위임하지만 현재 GraphQL 경로에는 그 검증이 보이지 않는다.
- **리팩토링 방향:** 승인된 작업 정책을 하나의 롤백 유스케이스에서 강제한다. 처리 핸들러 미등록·미존재·오래된 버전은 이력 작성 전에 거부한다. 로컬 대상의 상태 변경과 롤백 이력은 같은 트랜잭션에, 외부 적용은 전달 상태와 함께 내구성 있게 관리한다. 대상별 잠금 또는 원자적 버전 할당과 멱등 키를 설계한다.
- **기대 효과 & 주의사항:** 원본과 신규 이력, 대상 수정을 한 계약으로 검증할 수 있다. 현재 호출자가 기대하는 원본 DTO 반환과 HR 이벤트 의미를 먼저 고정하고 응답 변경이 필요하면 버전업한다. 미적용·중복 조회를 할 수 있도록 기존 이력의 보존 및 운영 데이터 대조 방안을 포함한다.

### [SAFE-04] L2 실패 계약과 키 회전의 동시성 검증 부족
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareSolidCacheInterService.java:22–47,62–106`, `now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareServerKeyService.java:67–79,88–128`, `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareServerKeyJPAdapterRepository.java:229–252`, `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareServerKeyJPARepository.java:23–26`, `docs/db/dbml/share.dbml:220–239`.
- **현재 문제점:** L2 `get()`은 DB 실패·역직렬화 실패를 miss와 같은 결과로, `put()`·`evict()`는 저장소 실패를 로그와 정상 반환으로 처리한다. 직렬화 실패와 `removeByGroup()`의 예외 경로는 다르다. 키 생성은 최신 버전을 읽고 `+1`을 쓴다. 같은 키 유형의 동시 생성에서 같은 후보 버전이 계산될 수 있고, 활성화는 유형 전체를 바꾸는 bulk UPDATE와 관리 엔티티 변경을 결합하므로 충돌 시나리오의 직렬화/재시도 의미가 명시되어 있지 않다. 하나의 활성 키 보장이 실제 DB에서 깨졌다는 관측은 없다.
- **리팩토링 방향:** 캐시 miss·저장소 실패·손상된 값은 지표에서 분리하고, 일반 읽기의 fail-open과 명시적 운영 무효화 실패의 전달 정책을 나눈다. 키는 유형 단위의 로컬 트랜잭션에서 활성화·버전 할당을 직렬화하고, 유니크 제약 및 충돌 응답을 테스트한다.
- **기대 효과 & 주의사항:** 정상 miss가 장애나 성공한 무효화로 오인되지 않는다. 키 활성화는 동시 트랜잭션에서 활성 키 개수·버전 충돌을 검증하고 기존 토큰·서명 처리 호환성을 유지한다. 이 감사에서 JPA 연관 필드의 N+1, 열린 스트림/연결 누수, 민감 키 값의 하드코딩은 확정 근거를 찾지 못했다. 예를 들어 `DefaultShareModelInterService.listShareCode()`는 항목별 반복 조회 없이 `IN` 일괄 조회를 사용한다(위 [MOD-02] 파일 138–158행).

### [TEST-01] 유일한 Share 테스트가 키 포맷만 검증하고 실행 조립을 보호하지 못함
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-share/now-share-service-default/src/test/java/com/nowone/share/service/event/ShareGroupEventListenerTest.java:12–58`, `now-share/now-share-service-default/build.gradle:43–51`, `now-share/now-share-persistence-jpa/build.gradle:40–48`, `now-share/now-share-webmvc-server/build.gradle:75–83`, `now-share/now-share-webmvc-server/src/main/resources/application.yml:11–15,75–97,116–122`, `now-share/now-share-webmvc-server/src/main/resources/sql/h2/db-schema.sql:1–17`, `docs/manual/source-generation-workflow.md:60–67`, `now-cm/now-cm-gen/build.gradle:26–34`.
- **현재 문제점:** 12개 모듈의 추적 `src/test`에는 JUnit·Mockito 테스트 한 파일뿐이다. 세 메서드는 `toCacheId()`만 검증하며 이력 기록은 테스트 하위 클래스에서 비워 두었다. 단위 테스트가 구조상 불가능한 것이 아니라, 서비스 생성자에 저장소 인터페이스를 넣을 수 있는데도 TTL·롤백·키 경계·구성 쪽 테스트가 없다. 독립 서버의 기본 `test` 프로필은 H2 수동 SQL과 Hibernate 생성, 외부 접속 허용 H2 콘솔을 함께 설정하며 초기 SQL은 `bds_user`부터 선언한다. 이 프로필의 기동을 Share DBML 제약 검증으로 간주할 수 없다. 루트 전체 테스트는 생성 테스트를 포함할 수 있다.
- **리팩토링 방향:** 서비스에는 저장소 대역을 써서 롤백 거부/성공과 설정 우선순위를, JPA에는 두 캐시 TTL 및 버전 동시성 계약을, 관리자 서버에는 키 필드 부재와 리스너 등록·커밋 후 이력 저장을 각각 검증한다. 독립 서버를 배포한다면 그 조립도 별도 기동 테스트로 다루고, 배포 기본값과 로컬 콘솔/DDL을 분리한다. 생성 테스트는 일반 테스트와 태스크로 격리하는 별도 변경으로 다룬다.
- **기대 효과 & 주의사항:** 단일 서비스 규칙을 검증할 때 서버 전체를 띄울 필요가 없고, 통합 테스트는 배포 경계에 집중한다. 동시성과 DB 제약은 H2 결과만으로 운영 DB 동작을 확정하지 않는다. 이번 감사에서는 빌드·테스트·GenTest를 실행하지 않았다.

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)

- **Phase 1 (Quick Wins - 낮은 리스크, 높은 효과):** [SAFE-01]의 `toString()` 마스킹을 먼저 적용하고, 선택 필드 사용처 확인과 함께 공개 스키마에서 개인키 필드 제거를 별도 변경으로 적용한다. [SAFE-02]의 시간 단위는 두 어댑터에서 같이 수정하고 양쪽 경계 테스트를 통과시킨다. [BUILD-02/03]에서 중복 테스트 태스크 및 미사용 후보를 한 건씩 정리한다. 종료 기준은 두 캐시의 동일 TTL 계약, 관리자 스키마의 민감 필드 부재, 두 서버와 직접 소비자의 변경 전후 클래스패스 비교다.
- **Phase 2 (Structural Refactoring - 모듈 경계 재정비):** [MOD-02]의 설정 충돌·무효화 정책을 고정하고, [BUILD-01]의 GraphQL 계약과 업무 의존을 재배치한다. [BUILD-02] convention plugin은 Share 계약 모듈 한 곳 → 구현 모듈 → 실행 모듈 순으로 옮긴다. [MOD-01]의 운영 스키마 소유권을 일원화하고 [SAFE-04]의 키 활성화·오류 처리 계약을 검증한다. 종료 기준은 이전과 동일한 발행 좌표·기동 대상, 동시 키 회전 테스트, 설정 변경 후 캐시 가시성 보장이다.
- **Phase 3 (Deep Architecture Improvement - 장기 과제):** [SAFE-03/MOD-03]을 하나의 이력 변경 계획으로 묶어 롤백 완료·재시도·버전 할당을 명시하고, 감사 이벤트 전달과 대상 적용을 분리한다. 테스트로 보장된 기능부터 GraphQL의 순수 위임 경로와 공유 DTO 패키지를 재편하고, 공통 계약 묶음의 Share 재노출을 정리한다. 종료 기준은 공유 설정·코드와 기존 HR 경로의 호환, 중복/역순 이벤트 시 데이터 정합성, 저장소 또는 배포 방식 변경 시 독립 검증이다.

## 5. 다음 단계 제안

1. **서버 키 응답 모델 분리 RFC — [SAFE-01]:** 두 스키마 및 호출자 목록 → 입력/출력 모델 분리 → 민감 문자열화 차단 → 합성 키로 API·로그 계약 검증. 완료 기준은 공개 응답에서 개인키 재료가 없어도 기존 내부 키 사용이 동작하는 것이다.
2. **영속 캐시 만료 계약 작업 분할 — [SAFE-02], [TEST-01]:** 초/밀리초 정합성 패치 → 두 테이블 계약 테스트 → 공통 어댑터 중복과 로그 의미 정리. 완료 기준은 만료 정각부터 정리 실행과 무관하게 조회되지 않는 것이다.
3. **롤백 적용·이력 단일 계약 RFC — [SAFE-03], [MOD-03]:** 현재 GraphQL/HR 호출 계약 분석 → 대상별 정책과 적용 결과 모델 결정 → 버전 할당·전달 내구성 설계 → 실패·재처리·동시성 검증. 완료 기준은 대상 변경 없이 완료 이력만 남는 경로가 없고, 동일 요청 재처리가 이력을 중복 적용하지 않는 것이다.
