# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

## 1. Executive Summary

`now-login`은 인증 계정, 외부 로그인 연결, 접속 중 세션, 로그인 이력 및 설정을 관리하는 14개 Gradle 모듈이다. JDK 25·Gradle Wrapper 9.1.0·Spring Boot 4.1.2·Spring Data JPA·GraphQL 기반이다(`settings.gradle:123–136`, `build.gradle:25–30,81–87`, `gradle/wrapper/gradle-wrapper.properties:3`, `docs/db/dbml/login.dbml:43–247`).

**건강도: 개선 필요.** 저장소 계약은 분리되어 있으나 인증 데이터 DTO가 관리 API까지 전달되고, 세션의 생명주기와 계정 카운터가 함께 바뀌는 규칙이 여러 서비스로 분산됐다. 우선순위는 **① 인증 재료의 GraphQL·문자열화 노출 축소 [SAFE-01] ② 세션과 접속 카운터 정합성 [SAFE-02] ③ 관리자 비밀번호 초기화의 완료 계약 [MOD-01]**이다.

기준 HEAD `b9c4b6b67`. 등록된 166개 모듈의 빌드 스크립트와 관련 소스·통합 설정을 정적으로 대조했다. `now-login/GLOSSARY.md`는 없으며 `docs/specs/now-login/GLOSSARY.md` 및 Login DBML을 참조했다. 빌드·테스트·GenTest 및 실제 접근 검증은 수행하지 않았다.

## 2. 서브모듈 토폴로지 및 의존성 매트릭스

`now-login-`과 CM의 접두사 `:now-cm:now-cm-`를 생략했다. 라인은 각 `build.gradle`; A=`api`, I=`implementation`.

| 모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈 |
| --- | --- | --- | --- |
| `cmm` | 계정·ALk·세션·이력·설정 DTO/이벤트 | A CM:cmm/event (32–33) | 인증 재료와 관리 조회의 DTO 공유 |
| `inter` | 계정·개별 세션·설정·이력 타 도메인 계약 | A cmm (31) | 사용자와 세션 식별자 혼용 |
| `inter-default` | inter 위임, 설정 캐시, 세션/카운터 조합 | A CM:cache, service/inter (34–37) | 조합 작업의 원자성 부재 |
| `service` | 계정·세션·설정·이력 업무 계약 | A CM:service, cmm (35–37) | 인코딩 재료와 저장 명령 경계 |
| `service-default` | 비밀번호·계정 상태·세션·이력 처리 | A CM:passwd, persistence/service (35–38) | 일반 CRUD와 인증 상태 전환 혼합 |
| `persistence` | 저장소 계약 | A CM:repository, cmm (34–36) | 원자적 세션/카운터 갱신 계약 필요 |
| `persistence-jpa` | 저장소·DTO 매핑 | A CM:data-jpa, persistence; I persistence-jpa-entity (36–40) | 인증용과 관리용 매핑 동일 |
| `persistence-jpa-entity` | 기본 엔티티 5종 | I CM:data-jpa (36) | 스키마 변형과 FQCN 동일 |
| `persistence-jpa-entity-schema` | `public_schema` 변형 5종 | I CM:data-jpa (36) | 선언된 생산 유입 없음 |
| `graphql-service` | GraphQL 계약/스키마 | A CM:graphql-service, service (28–30) | 업무 계약의 광범위한 재노출 |
| `graphql-service-default` | GraphQL 위임과 관리자 암호 초기화 | A CM:crypto/action, graphql-service; I `:now-inter:common` (29–35) | 변경 정책이 GraphQL로 이동 |
| `graphql-service-default-controller` | 계정·세션 등 Query/Mutation | A CM:graphql-controller, graphql-service (31–33) | 관리 응답 모델 분리 필요 |
| `webmvc` | 추적 생산 소스 없는 웹 조립 자리 | I CM:data/webmvc, service (28–31) | WebFlux 간접 사용 점검 |
| `webmvc-server` | 독립 Boot 서버 | I CM:data/graphql/webmvc/webmvc-boot, service-default, persistence-jpa, webmvc (60–69) | 관리자 실행 조립과 다름 |

```text
webmvc-server --I--> service-default, persistence-jpa, webmvc
webmvc --I--> service
inter-default --A--> service, inter
service-default --A--> persistence, service
persistence-jpa --A--> persistence; --I--> persistence-jpa-entity
graphql-service-default, graphql-service-default-controller --A--> graphql-service
graphql-service --A--> service
inter, service, persistence --A--> cmm
persistence-jpa-entity-schema : Login 내부 유입 없음
```

생산 프로젝트 선언 기준 내부 16·외부 송신 20·수신 9간선, Login을 포함한 순환 없음. 내부 최장 3간선, 외부 포함 6간선(`graphql-service-default → graphql-service → CM:graphql-service → CM:service → CM:repository → CM:data → CM:cmm`). 공통 허브 `CM:cmm`의 직접 유입은 모노레포 37개이나 Login에서 더 구체적인 결합은 `graphql-service-default → now-inter:common → now-login-cmm`이다. 계약 모듈로 돌아오지만 구현 역참조는 없다(`now-inter/common/build.gradle:35–48`). 통합 관리자 서버는 Login GraphQL·inter 구현도 조립한다(`now-mvc-server/now-admin-mvc-server/build.gradle:133–139`).

**Git 이력:** `git log -50 --no-merges --name-only -- now-login`에서 확인된 47개, 2026-05-30 `061854db9` ~ 2026-11-27 `a3d42b017`. 경로 변경은 별도 파일, 동시 변경은 커밋당 한 번씩 집계했다.

| 변경 집중 파일 | 커밋 수 |
| --- | ---: |
| `now-login/now-login-graphql-service-default/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java` | 13 |
| `now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java` | 12 |
| `now-login/now-login-persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginUserInfoJPAdapterRepository.java` | 11 |
| `now-login/now-login-persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginInUserJPAdapterRepository.java` | 9 |

동시 변경 상위: `graphql-service-default/service-default` 10회(Jaccard 0.50), `inter/inter-default` 10회(0.67), `persistence-jpa/service-default` 10회(0.50), `cmm/service-default` 9회(0.53). 계정 규칙 변경이 GraphQL까지 잦은 사례여서 초기화 조율의 소유 위치를 먼저 정리할 가치가 있다.

## 3. 영역별 상세 진단 및 리팩토링 후보

### [BUILD-01] 고정 엔티티 선택과 업무 서비스의 전이 노출
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-login/now-login-persistence-jpa/build.gradle:36–40`, `now-login/now-login-persistence-jpa-entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginUserInfoEntity.java:11–37`, `now-login/now-login-persistence-jpa-entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginUserInfoEntity.java:11–37`, `now-login/now-login-graphql-service/build.gradle:26–33`, `now-login/now-login-graphql-service-default/build.gradle:26–35`.
- **현재 문제점:** 두 엔티티 모듈이 같은 패키지와 이름의 클래스 5개를 제공하나 JPA 모듈은 기본 엔티티를 고정 선택한다. 둘이 같이 들어가지 않도록 하는 선언은 확인되지 않았다. 별개로 GraphQL 계약의 `api service`는 내부 업무 계약을 컨트롤러 소비자까지 전이시킨다.
- **리팩토링 방향:** 배포 모드에서 스키마 변형이 필요한지 확인해 단일 매핑 또는 상호 배타적인 capability로 정리한다. GraphQL 계약은 직접 필요한 DTO에만 `api`, 구현은 `implementation service`를 우선 검토한다. 공개 생성자가 소비하는 `InterAction` 등의 타입은 실제 ABI 확인 없이 숨기지 않는다.
- **기대 효과 & 주의사항:** 동명이인 클래스와 우연한 전이 의존을 줄인다. 별도 발행 좌표의 소비자, 단일 스키마 매핑과 서버 클래스패스 검사로 확인한다.

### [BUILD-02] 실행 서버·라이브러리의 공통 빌드 로직과 웹 의존 중복
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `build.gradle:25–39,55–87,103–123,125–131,274–319`, `now-login/now-login-webmvc/build.gradle:24–37`, `now-login/now-login-webmvc-server/build.gradle:1–5,65–77`, `now-mvc-server/now-admin-mvc-server/build.gradle:133–139`.
- **현재 문제점:** 루트가 공통 플러그인·BOM·테스트 런처를 주입하고 모듈에서도 일부 테스트/플러그인 설정을 반복한다. WebMVC 모듈에 추적 생산 소스가 없는데 WebFlux를 전이한다. 독립 서버의 GraphQL 구현과 컨트롤러는 주석 처리되어 통합 관리 서버와 기능 조립이 다르다. `mavenLocal()` 우선 해석과 Nexus HTTP 허용은 확인된 설정이며, 실제 해석 버전 불일치나 CVE는 확인하지 않았다.
- **리팩토링 방향:** `build-logic`에서 라이브러리·출판·Boot 규칙을 분리하고 `springBootVersion`과 플러그인 버전을 한 기준으로 맞춘다. `gradle/libs.versions.toml`은 현재 없으므로 도입은 별도 선택이다. WebFlux와 빈 모듈은 실행 클래스패스 검증 후 축소하고 독립 앱의 지원 기능을 명시한다.
- **기대 효과 & 주의사항:** 실행 조립의 책임과 필요 의존이 보인다. Boot JAR·POM·테스트 런타임 해석, Nexus HTTPS 사용과 로컬 저장소 제거 전후 해석을 비교한다.

### [MOD-01] GraphQL 어댑터가 비밀번호 초기화 정책과 후처리를 소유
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-login/now-login-graphql-service-default/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java:54–70,85–159`, `now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java:227–263`, `now-login/now-login-inter-default/src/main/java/com/nowone/login/inter/impl/DefaultLoginUserInterService.java:65–78`.
- **현재 문제점:** GraphQL 구현이 입력/고정/랜덤 정책, 복호화, 인증 서비스 실행, 후처리 액션까지 조합한다. 후처리에는 평문 `char[]`가 전달되고 이후 `finally`에서 지워진다. 저장 호출 이후 후처리 실패를 일반 오류로 변환하므로 이 경로에 외부 트랜잭션이 없으면 이미 상태가 변경된 뒤 실패를 보고할 수 있다. 서비스의 초기화 시 `CHANGE_PW`를 이미 지정하므로 GraphQL의 TODO만으로 비밀번호 변경 강제가 없다고 볼 수 없다.
- **리팩토링 방향:** 초기화 유스케이스를 업무 인터페이스로 이동하고 GraphQL은 권한에 맞는 입력 변환과 응답만 처리한다. 후처리에 전달되는 데이터와 실패 상태를 좁히고, 비밀번호 전달이 필요한 기존 통지 방식은 일회성 재설정 또는 기존 운영 호환이 가능한 별도 정책으로 이행한다. 기존 `char[]` 정리 시점은 지킨다.
- **기대 효과 & 주의사항:** 관리자 화면과 다른 호출자가 같은 정책과 실패 의미를 사용한다. 설정 우선순위, 초기화 후 상태, 후처리 실패·재시도 시 계정 값 변경 여부를 검증한다.

### [SAFE-01] 관리 GraphQL 타입과 DTO가 인증 재료를 노출
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/login/login.userinfo.graphqls:5–36,68–77`, `now-login/now-login-persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginUserInfoJPAdapterRepository.java:142–172`, `now-login/now-login-cmm/src/main/java/com/nowone/login/cmm/dto/LoginUserInfo.java:90–107,156–173`, `now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java:94–105,142–158`.
- **현재 문제점:** 통합 스키마가 계정 응답에 `password`, `passwordSalt`, `loginEncValue`를 선언하고, 어댑터는 저장 값을 같은 DTO로 반환한다. DTO와 입력의 `@ToString`은 해당 필드를 제외하지 않는다. 기본 생성 경로에서 `password`는 인코더의 결과다. 실제 접근 권한·로그 기록·평문 저장을 확인한 것은 아니다.
- **리팩토링 방향:** 일반 관리 응답 타입에서 인증 저장 재료를 제거하고 초기화/변경 명령을 전용 입력으로 좁힌다. 인증 검증 인터페이스만 필요한 내부 표현을 받고 문자열화는 필드 허용 목록으로 바꾼다.
- **기대 효과 & 주의사항:** 운영 관리용 조회와 인증 자재의 보유 범위가 구분된다. 기존 생성/변경 소비자, 문자열화, 합성 계정으로 스키마 계약을 검증한다.

### [SAFE-02] 세션 식별자와 사용자 식별자 혼용, 접속 카운터 비원자적 갱신
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-login/now-login-inter-default/src/main/java/com/nowone/login/inter/impl/DefaultLoginInfoInterService.java:24–52`, `now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginInUserService.java:49–56,76–112`, `now-login/now-login-persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginUserInfoJPAdapterRepository.java:292–299`, `now-login/now-login-persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginUserInfoJPARepository.java:29–37`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginInterService.java:244–256`.
- **현재 문제점:** 로그아웃 경로는 세션 OID를 `expire()`에 전달하지만 구현은 그 값을 계정 카운터 UPDATE에도 넘긴다. `add()`는 저장 결과의 사용자 OID로 카운터를 갱신한다. 두 연산을 묶는 트랜잭션이 inter 구현에 없으며 카운터 UPDATE에는 `@Modifying`만 선언되어 있다. 호출 경로에 외부 트랜잭션이 없다면 실패 또는 부분 반영 가능성이 있다. `listValid()`는 `loginDevice`가 비어 있을 때만 필터를 추가해 메서드 인자 이름 및 호출 목적과 반대 조건으로 보인다. SQL이 실제로 어떻게 해석되는지는 DB/검색 테스트가 필요하다.
- **리팩토링 방향:** 세션 ID와 사용자 ID를 계약에서 구분하고, 세션에서 사용자 ID를 확인한 뒤 저장과 카운터 변경을 하나의 선언적 트랜잭션에 묶는다. 이미 종료한 세션 재호출은 카운터를 다시 변경하지 않도록 하고, 기기 미지정 조회의 의미를 명시한다. 기존 카운터 자료를 대조할 읽기 전용 검증도 설계한다.
- **기대 효과 & 주의사항:** 세션 반영 건수와 표시 카운터가 일치한다. `updateLoggedCount()`가 수정시간에 `currentSecond()`를 넘기는 반면 세션 경로는 `currentTime()`을 쓰므로, 시간 단위 계약도 테스트로 고정한다. 운영 데이터 불일치를 계측한 것은 아니다.

### [TEST-01] 인증 상태와 조립 검증 대상이 Gradle 설정에만 존재
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-login/now-login-webmvc-server/build.gradle:65–83`, `now-login/now-login-inter-default/src/main/java/com/nowone/login/inter/impl/DefaultLoginConfigInterService.java:42–76`, `now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java:175–263`, `docs/manual/source-generation-workflow.md:60–67`.
- **현재 문제점:** 추적 `src/test` 파일이 없다. 암호 초기화/변경, 세션 상태·카운터, 만료, 설정 캐시가 모두 직접 호출 또는 주입으로 분리 가능하지만 검증되지 않는다. `getConfig()`의 단일 캐시 키는 설정 쓰기 경로에서 무효화가 확인되지 않았으므로, 설정 반영 시점도 계약 테스트가 필요하다. 확인한 계정·외부 연동 조회에서 N+1이나 자원 누수의 확정 근거는 없었다.
- **리팩토링 방향:** 계정 상태 전환은 대역 저장소, 세션 카운터와 제약은 DB 트랜잭션 테스트, 공개 스키마는 실제 통합 조립 테스트로 검증한다. 설정 수정 후 갱신 지연 정책을 확정하고 읽기/변경 동작을 함께 확인한다.
- **기대 효과 & 주의사항:** 실행 서버 전체를 띄워야 확인 가능한 조건이 줄어든다. 합성 인증 자료를 사용하고 생성 태스크가 제외된 모듈 테스트만 검증에 포함한다.

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)

- **Phase 1 (Quick Wins - 낮은 리스크, 높은 효과):** DTO 문자열화 제한, 관리 스키마 의존 호출 조사, 세션/계정 ID와 기기 필터 계약 테스트. 중복 빌드 설정은 해석 결과를 비교해 정리한다.
- **Phase 2 (Structural Refactoring - 모듈 경계 재정비):** 인증/관리 결과 타입 분리, 원자적 세션 상태·카운터 갱신, 엔티티 변형 배타적 조립, convention plugin 적용.
- **Phase 3 (Deep Architecture Improvement - 장기 과제):** 초기화·세션 정책의 업무 인터페이스 독립, 후처리의 완료/재시도 상태 정의, 독립/통합 서버의 지원 기능 및 배포 계약 정리.

## 5. 다음 단계 제안

1. **인증 재료 비노출 RFC:** 관리 필드 소비자 목록 → 응답/내부 검증 계약 분리 → 스키마·문자열화 테스트.
2. **세션 카운터 정합성 RFC:** 세션–사용자 매핑 → 트랜잭션·멱등성 → 동시 만료·생성 검증.
3. **관리자 초기화 계획:** 정책을 업무 인터페이스에 이동 → 통지 책임 분리 → 성공/실패·재호출 검증.
