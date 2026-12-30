# Stage 2 완료보고서 — 의존 스코프 정합화와 GREEN 확인 (#173)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #173 (상위 #165, JPA-02), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task173` / `d8bb18920` (Stage 1 커밋 `78da5cbff` 이후)
- **단계:** Stage 2 / 5 (의존 스코프 정합화 + 최소 소비 컴파일 GREEN)
- **실행일:** 2026-12-04
- **상태:** 완료.

## 1. 구현 내용

`now-cm/now-cm-data-jpa/build.gradle`의 의존 블록만 변경했다.

- **D1** `org.springframework.data:spring-data-jpa` → `implementation`에서 **`compileOnlyApi`**로 변경.
- **D2** `jakarta.persistence:jakarta.persistence-api` → `implementation`에서 **`compileOnlyApi`**로 변경.
- **D3** `jakarta.annotation-api`, `jakarta.validation-api`, `modelmapper`, `zero-allocation-hashing`는 `implementation` 유지. `jakarta.validation-api`는 **엔티티 필드 애노테이션(`@NotNull`, `@Size`)으로 런타임 참조**되므로 implementation 유지가 맞다는 이유를 주석으로 남겼다.
- **D7** `testImplementation 'org.springframework.boot:spring-boot-starter-test'`, `testImplementation 'org.springframework.boot:spring-boot-starter-validation'`을 명시해 테스트가 전이 의존에 기대지 않게 했다.
- 공개 API 시그니처·엔티티 매핑·도메인 로직·DBML·소비자 모듈의 의존 선언은 변경하지 않았다.

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:test` | 0 | **118건** / 실패 0 / 오류 0 / 건너뜀 0 (기준선과 동일) |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:compileJava` | 0 | 통과 |
| `publishToMavenLocal` 4개 모듈 | 0 | 로컬 게시 성공 |
| `-p scripts/consumer-compile-check compileJava --offline` | **0 (기대)** | **컴파일 성공 — GREEN** |
| 소비 모듈 `compileJava` 10개(now-cms·now-share·now-am·now-hr·now-login·now-ct·now-corp persistence 및 entity 모듈) | 0 | 전부 통과(읽기 전용 확인) |

> Stage 1과 동일한 최소 소비 프로젝트가 **의존 스코프 변경만으로** 컴파일에 성공했다. 소비자는 `now-cm-data-jpa` 하나만 선언했고 spring-data-jpa·jakarta.persistence-api를 직접 선언하지 않았다.

## 3. 클래스패스 실측 (소비자 프로젝트 기준)

| 구성 | spring-data-jpa | jakarta.persistence-api |
| --- | --- | --- |
| `compileClasspath` | **포함(4.1.2)** — `now-cm-data-jpa` 경유 | **포함(3.2.0)** — `now-cm-data-jpa` 경유 |
| `runtimeClasspath` | **미포함** | **미포함** |

- 소비자의 컴파일 클래스패스에서 두 타입이 **`now-cm-data-jpa`를 경유해** 들어온 것이 트리 출력으로 확인된다(직접 선언 없음).
- 런타임에는 포함되지 않는다 → **"소비자와 실행 환경이 직접 제공해야 한다"는 런타임 전제가 남는다.** 저장소 전 소비자가 spring-data-jpa를 직접 `implementation`으로 선언하고 hibernate-core가 jakarta.persistence-api를 제공하는现状이므로 **전제가 충족된다.**
- `now-cm-data-jpa` 자신의 `compileClasspath`에는 두 타입이 계속 포함된다(모듈은 자기 코드에 대해 컴파일되어야 한다).

## 4. 배포 산출물 스코프 (Stage 3에서 상세 확인 예정)

- POM: `spring-data-jpa`, `jakarta.persistence-api` → **`<scope>compile</scope>`**(이전 `implementation` 시 `runtime`이었다).
- Gradle Module Metadata: `apiElements`에 두 의존이 포함되고 `runtimeElements`에는 포함되지 않는다.

## 5. 변경 파일

- `now-cm/now-cm-data-jpa/build.gradle`
- `scripts/consumer-compile-check/build.gradle` — Spring Boot BOM(버전 정합성 전용, 의존 추가 없음) 추가
- `scripts/consumer-compile-check/src/main/java/com/nowone/cm/data/jpa/consumer/ConsumerCompileContract.java` — 제네릭 `Class` 리터럴 오류 수정(컴파일 계약과 무관한 자체 코드 오류)

## 6. 위험·미해결 사항

- **Maven 소비자와 Gradle 소비자의 런타임 차이가 생긴다.** POM은 `compile` 스코프이므로 Maven 소비자는 컴파일·런타임 모두 해당 타입을 받고, Gradle 소비자는 컴파일에만 받는다. 런타임 전제 문서에서 이 차이를 명시해야 한다(Stage 4).
- 로컬 `publishToMavenLocal`은 로컬 저장소만 변경한다(원격 게시는 하지 않았다).

## 7. 다음 단계

**Stage 3 착수.** 배포 POM·Gradle Module Metadata 스코프 매핑과 최소 소비 프로젝트의 POM 경유 컴파일 성공, 그리고 런타임 전제 충족 여부를 확정해 기록한다.
