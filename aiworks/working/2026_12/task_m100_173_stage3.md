# Stage 3 완료보고서 — 배포 POM 기반 계약 확인 (#173)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #173 (상위 #165, JPA-02), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task173` / `d8bb18920` (Stage 2 커밋 `15cf508b1` 이후)
- **단계:** Stage 3 / 5 (배포 POM·모듈 메타데이터 스코프와 런타임 전제 확인)
- **실행일:** 2026-12-04
- **상태:** 완료. **원격 게시는 하지 않았다.**

## 1. 수행 내용

1. 로컬 게시(`publishToMavenLocal`)로 실제 배포 산출물(POM·Gradle Module Metadata)을 생성했다.
2. POM과 GMM의 스코프 매핑을 확인해 계약이 **배포 산출물에 실제로 반영**되었는지 확인했다.
3. 최소 소비 프로젝트가 **POM 경유**로 컴파일되는지 재확인했다.
4. 소비자의 `runtimeClasspath`를 확인해 **런타임 전제**를 실측했다.
5. 저장소 전 모듈의 의존 선언을 정적 확인해 런타임 전제가 충족되는지 확인했다.

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-cmm:publishToMavenLocal` 외 3개 모듈 | 0 | 로컬 게시 성공(원격 없음) |
| `-p scripts/consumer-compile-check compileJava --offline` | 0 | **POM 경유 컴파일 성공** |
| `-p scripts/consumer-compile-check dependencies --configuration compileClasspath` | 0 | spring-data-jpa 4.1.2·jakarta.persistence-api 3.2.0이 `now-cm-data-jpa` 경유로 포함 |
| `-p scripts/consumer-compile-check dependencies --configuration runtimeClasspath` | 0 | 두 타입 **미포함**(라이브러리만 존재) |

## 3. 배포 산출물 스코프 매핑

### 3.1 Maven POM (`now-cm-data-jpa-1.0.0-SNAPSHOT.pom`)

| 의존 | 이전(`implementation`) | 현재(`compileOnlyApi`) |
| --- | --- | --- |
| `now-cm-data`, `now-cm-repository` | `compile` | `compile` |
| `spring-data-jpa` | **`runtime`** | **`compile`** |
| `jakarta.persistence-api` | **`runtime`** | **`compile`** |
| `jakarta.annotation-api`, `jakarta.validation-api`, `modelmapper`, `zero-allocation-hashing` | `runtime` | `runtime` |

### 3.2 Gradle Module Metadata (`*.module`)

- `apiElements` 변형: `now-cm-data`, `now-cm-repository`, **`spring-data-jpa`**, **`jakarta.persistence-api`** 포함.
- `runtimeElements` 변형: `jakarta.annotation-api`, `jakarta.validation-api`, `modelmapper`, `zero-allocation-hashing`만 포함 → **공개 타입은 런타임에 제공되지 않는다.**

### 3.3 소비자 관점의 해석

| 소비자 종류 | 컴파일 클래스패스 | 런타임 클래스패스 |
| --- | --- | --- |
| Gradle 소비자(GMM 사용) | spring-data-jpa·jakarta.persistence-api **포함** | **미포함** |
| Maven 소비자(POM 사용) | **포함** | `compile` 스코프이므로 **포함** |

→ Gradle 소비자에게는 **런타임 전제**가 남고, Maven 소비자에게는 전제가 없다. 이 차이를 매뉴얼에 명시한다.

## 4. 런타임 전제 충족 확인 (정적)

- `spring-boot-starter-data-jpa`를 사용하는 모듈: `now-cms-persistence-jpa`, `now-cms-service-default`, `now-admin-mvc-server`(실행 서버), `now-cm-gen`의 corp/share webmvc 서버, `now-cm-data-jpa`(테스트).
- `hibernate-core`(→ `jakarta.persistence-api` 제공)를 직접 선언한 모듈: now-am·now-cms·now-corp·now-ct·now-hr·now-login·now-share persistence 모듈과 엔티티 모듈, `now-cm-multi-tenant`, `now-cm-gen` 템플릿.
- `spring-data-jpa`를 직접 선언한 모듈: 위 persistence 모듈 전부와 `now-cm-gen`의 corp/share MVC persistence 모듈.

→ **저장소의 모든 JPA 소비 모듈과 실행 서버가 해당 타입을 직접 제공하므로 런타임 전제가 충족된다.**

## 5. 한계

- 로컬 `mavenLocal` 게시 기반 검증이므로 **실제 배포 리포지토리 반영 결과가 아니다.**
- 외부 소비자 환경(다른 BOM·다른 spring-data-jpa 버전)은 이 검증으로 보증되지 않는다.

## 6. 변경 파일

- `aiworks/working/2026_12/task_m100_173_stage3.md` (문서만)

## 7. 다음 단계

**Stage 4 착수.** 매뉴얼 §23에 의존 계약(공개 타입·`compileOnlyApi` 의미·런타임 전제·Gradle/Maven 차이·검증 절차)을 추가하고, 회귀와 Spotless를 확인하고, Git 무시 로컬 Graphify 산출물만 갱신한다.
