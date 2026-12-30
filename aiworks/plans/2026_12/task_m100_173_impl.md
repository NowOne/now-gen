# 구현계획서 v1 — JPA 공개 타입의 소비자 컴파일 의존 계약 명시

- **GitHub Issue / 마일스톤:** NowOne/now-msa #173 (상위 #165, JPA-02), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task173` / `d8bb18920`
- **작성일 / 분류:** 2026-12-04, MEDIUM / Standard, `BUG_FIX`, `TEST`, `DOCUMENTATION`.
- **승인 근거:** 작업지시자 메시지 `173 진행 해줘`(2026-12-04) + 승인 질문 응답으로 **[수행계획서 v1](task_m100_173.md) §2.1 설계(`compileOnlyApi`)**와 **Stage 1~5 일괄 진행**이 승인되었다.
- **상태:** 승인 완료. Stage 1 착수.

## 1. Stage 1 — 기준선 + 최소 소비 프로젝트(RED 재현)

1. **작업 트리 확인.** `git status --short`로 미커밋 변경이 없는지 확인하고 기준 커밋이 `d8bb18920`인지 확인한다.
2. **사전 dry-run.** §5의 각 Gradle 명령에 `--dry-run`을 붙여 금지 작업(관리자 서버 테스트, GenTest, 전체 스위트, build)이 없는지 확인한다.
3. **새 기준선 측정.** `:now-cm:now-cm-data-jpa:test`와 `:now-cm:now-cm-data-jpa:spotlessJavaCheck`를 실제 실행해 #173의 현재 기준선을 측정한다(과거 건수는 참고치일 뿐). 종료 코드가 0이 아니면 소스를 편집하지 않고 중단·보고한다.
4. **공개 타입 인벤토리 확정.** `now-cm-data-jpa`의 공개 타입이 노출하는 Spring Data·Jakarta Persistence 타입 목록을 소스에서 확정하고, `now-cm-repository`·`now-cm-data`는 해당 타입을 import 하지 않음을 함께 확인해 **조정 범위가 한 모듈로 한정**됨을 기록한다.
5. **최소 소비 프로젝트 작성.** `scripts/consumer-compile-check/`를 신규 작성한다. 메인 빌드(`settings.gradle`)에는 포함하지 않는다.
   - `settings.gradle`: `rootProject.name = 'now-msa-consumer-compile-check'`.
   - `build.gradle`: `plugins { id 'java' }`, `repositories { mavenLocal(); mavenCentral() }`, 의존은 **`implementation 'com.nowone:now-cm-data-jpa:1.0.0-SNAPSHOT'` 하나만** 선언한다. **spring-data-jpa·jakarta.persistence-api를 직접 선언하지 않는다**(직접 선언하면 계약 검증이 무의미해진다). Java 툴체인은 저장소와 동일한 JDK 25로 맞춘다.
   - `src/main/java/com/nowone/cm/data/jpa/consumer/ConsumerCompileContract.java`: 공개 API만 사용하는 최소 소비 클래스. `CustomSimpleJpaRepository`(SimpleJpaRepository 상속), `SearchableJpaRepository`(JpaRepository·JpaSpecificationExecutor 상속), `OffsetLimitPageable`(Pageable 구현), `Page`·`Pageable`·`Sort`·`Specification`, `JpaCriteriaSupport`의 `CriteriaBuilder`·`CriteriaQuery`·`Root`·`Predicate` 인자, `EntityManager`·`TypedQuery`를 사용한다. **엔티티 클래스(`AbstractTreeEntity` 등)는 참조하지 않는다**(애노테이션 타입 미해결 경로를 피한다).
   - `README.md`: 실행 절차(로컬 게시 → `gradle -p scripts/consumer-compile-check compileJava`)를 기록한다.
6. **RED 재현.** 로컬 게시(`publishToMavenLocal` 3개 모듈) 후 최소 소비 프로젝트에서 `compileJava`를 실행해 **컴파일 실패**를 확인한다. 실패 로그에서 해석되지 않는 타입을 확인해 기록한다. 컴파일이 **성공**하면 "결함 재현 실패"이므로 중단·보고한다.
7. **Stage 1 종료.** `aiworks/working/2026_12/task_m100_173_stage1.md`에 기준선·인벤토리·RED 로그를 기록하고 Stage 1 커밋을 남긴다. **의존 스코프는 아직 바꾸지 않는다.**

## 2. Stage 2 — 의존 스코프 정합화와 GREEN 확인

1. **D1·D2 적용.** `build.gradle`의 `spring-data-jpa`·`jakarta.persistence-api`를 `implementation` → **`compileOnlyApi`**로 변경한다.
2. **D3 유지 주석.** `jakarta.annotation-api`, `jakarta.validation-api`, `modelmapper`, `zero-allocation-hashing`는 `implementation`으로 유지하고, `jakarta.validation-api`가 엔티티 필드 애노테이션으로 런타임 참조되는 이유를 주석으로 남긴다.
3. **D7 적용.** `testImplementation 'org.springframework.boot:spring-boot-starter-test'`와 `testImplementation 'org.springframework.boot:spring-boot-starter-validation'`을 명시한다.
4. **의존 블록 정돈.** `compileOnlyApi` 의존을 `implementation` 의존보다 앞에 배치하고, 동일 의존의 중복 선언이 없는지 확인한다.
5. **GREEN 확인.** 로컬 게시를 다시 수행하고 최소 소비 프로젝트 `compileJava`가 **종료 코드 0**으로 컴파일되는지 확인한다. 여전히 실패하면 원인을 분석해 기록하고, D1·D2 외의 의존이 추가로 필요하면 **중단·재승인**한다.
6. **모듈 검증.** `:now-cm:now-cm-data-jpa:test`, `:now-cm:now-cm-data-jpa:spotlessJavaCheck`, `:now-cm:now-cm-data-jpa:compileJava`를 실행한다. 하나라도 실패하면 중단한다.
7. **클래스패스 실측.** `:now-cm:now-cm-data-jpa:dependencies --configuration compileClasspath`와 `--configuration api`를 실행해 `compileOnlyApi` 의존이 어디에 나타나는지 기록한다.
8. **소비자 모듈 확인(읽기 전용).** 의존을 상속하는 소비 모듈(`now-cms`·`now-share`·`now-am`·`now-corp`·`now-ct`·`now-hr`·`now-login` persistence 모듈)의 `compileJava`만 실행해 **빌드 영향이 없음**을 확인한다. 테스트 작업은 실행하지 않는다.
9. **Stage 2 종료.** `aiworks/working/2026_12/task_m100_173_stage2.md`에 스코프 변경·GREEN 결과·클래스패스·회귀를 기록하고 Stage 2 커밋을 남긴다.

## 3. Stage 3 — 배포 POM 기반 계약 확인

1. **로컬 게시.** `:now-cm:now-cm-data-jpa:publishToMavenLocal`과 `api`로 노출되는 `:now-cm:now-cm-data`, `:now-cm:now-cm-repository`의 `publishToMavenLocal`을 실행한다. **원격 게시는 하지 않는다.**
2. **POM 확인.** `~/.m2/repository/com/nowone/now-cm-data-jpa/1.0.0-SNAPSHOT/*.pom`을 열어 `spring-data-jpa`·`jakarta.persistence-api`의 스코프가 무엇으로 매핑되는지 확인해 기록한다. Maven 스코프와 런타임 포함 여부를 **실측 사실**로 적는다.
3. **최소 소비 프로젝트 재확인.** Stage 2와 동일하게 `gradle -p scripts/consumer-compile-check compileJava --offline`가 POM 경유로 성공하는지 확인한다.
4. **런타임 전제 확인(정적).** 최소 소비 프로젝트에 `runtimeClasspath`를 출력해 spring-data-jpa·jakarta.persistence-api가 **포함되지 않는지** 확인하고, 저장소 전 소비자가 직접 선언한다는 사실을 §2.1 D4와 대조해 기록한다. 실행 환경(Spring Boot 스타터)이 이를 제공한다는 점도 기록한다.
5. **Stage 3 종료.** `aiworks/working/2026_12/task_m100_173_stage3.md`에 POM 스코프·소비 프로젝트 결과·런타임 전제·한계를 기록하고 Stage 3 커밋을 남긴다(커밋 대상은 문서뿐).

## 4. Stage 4 — 문서 정합화, 회귀, Graphify

1. **매뉴얼 추가.** `docs/manual/persistence-jpa-guide.md`에 `## 23. 모듈 의존 계약(공개 타입과 소비자 전제)` 절을 추가하고 `## 문서 이력`에 행을 추가한다. 다음을 포함한다.
   - `now-cm-data-jpa`가 공개 시그니처로 노출하는 Spring Data·Jakarta Persistence 타입과 **`compileOnlyApi`** 선언 사실.
   - `compileOnlyApi`의 의미: **소비자의 컴파일 클래스패스에는 포함되고 런타임에는 포함되지 않는다.**
   - **런타임 전제:** 소비자와 실행 환경이 spring-data-jpa·jakarta.persistence-api를 직접 제공해야 한다. 저장소의 모든 소비자가 직접 선언하고 있고, 실행 환경은 Spring Boot 스타터가 제공한다.
   - `jakarta.validation-api` 등 `implementation` 유지 의존과 그 이유.
   - 검증 방법: `scripts/consumer-compile-check` 최소 소비 프로젝트 절차(로컬 게시 → `compileJava`).
   - **한계:** 배포 전 계약 검증이며 외부 소비자의 다른 BOM 환경은 보증 대상이 아니다.
2. **회귀.** §5의 명령을 다시 실행해 기준선 대비 신규 실패 0을 확인한다.
3. **Graphify.** `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 **Git 무시 로컬 `graphify-out/` 산출물만** 갱신한다. HTML 생성과 산출물 커밋은 금지한다. 실패하면 보고하고 일반 탐색으로 대체한다.
4. **Stage 4 종료.** `aiworks/working/2026_12/task_m100_173_stage4.md`에 문서·회귀·Graphify 결과를 기록하고 Stage 4 커밋을 남긴다.

## 5. Stage 5 — 최종 보고서와 todo 갱신

1. `aiworks/report/2026_12/task_m100_173_report.md`에 결함·결정·단계별 커밋·검증 명령과 종료 코드·POM 스코프 증거·변경 파일·한계·후속 항목을 기록한다.
2. `aiworks/todos/2026_12/todo_20261204.md`에 `## GitHub #173` 절을 갱신한다.
3. Stage 5 커밋 후 `git status`로 미커밋 변경이 없는지 확인하고 최종 승인을 요청한다.
4. **승인 경계.** 통합(merge)·push·Issue 종료는 각각 별도 승인 전 수행하지 않는다.

## 6. 검증 명령 및 통과 조건

```bash
./gradlew :now-cm:now-cm-data-jpa:test
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
./gradlew :now-cm:now-cm-data-jpa:dependencies --configuration compileClasspath
./gradlew :now-cm:now-cm-data-jpa:dependencies --configuration api
./gradlew publishToMavenLocal :now-cm:now-cm-data-jpa:publishToMavenLocal :now-cm:now-cm-data:publishToMavenLocal :now-cm:now-cm-repository:publishToMavenLocal
gradle -p scripts/consumer-compile-check compileJava --offline
```

- 각 Gradle 실제 실행 전에 `--dry-run`을 확인하고 dry-run 결과는 실행 증거와 구분해 기록한다.
- **통과 조건:** 검증 명령 종료 코드 0, 신규 실패 0, 기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음. **통과한 게이트만** 다음 Stage로 넘어간다.
- **금지:** 자산 재생성, GenTest, 관리자 서버 테스트, 전체 스위트, `build` 작업, `spotlessApply`, 포매터 CLI 직접 실행, 공개 API 시그니처 변경, **소비자 모듈 의존 선언 변경**, `settings.gradle` 변경, 원격 게시·배포, 운영 DDL, Issue 조작·push·merge.
- **검증 한계:** 로컬 mavenLocal POM·최소 소비 프로젝트는 배포 전 계약의 증거다. 실제 리포지토리 반영·외부 소비자 환경은 보증하지 않는다.

## 7. 허용 범위 및 승인 게이트

변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_173.md#5-허용-파일-목록)으로 제한한다.

- `now-cm/now-cm-data-jpa/build.gradle` — 의존 스코프 변경과 테스트 의존 명시, D3 유지 사유 주석만.
- `scripts/consumer-compile-check/settings.gradle`, `build.gradle`, `README.md`, `src/main/java/com/nowone/cm/data/jpa/consumer/ConsumerCompileContract.java` (신규)
- `docs/manual/persistence-jpa-guide.md` (의존 계약 절과 문서 이력만)
- `aiworks/plans/2026_12/task_m100_173.md`, `aiworks/plans/2026_12/task_m100_173_impl.md`
- `aiworks/todos/2026_12/todo_20261204.md`
- `aiworks/working/2026_12/task_m100_173_stage1.md` ~ `task_m100_173_stage5.md`
- `aiworks/report/2026_12/task_m100_173_report.md`
- `.scratch/workflow/state/task_github_173.md` (Git 무시 로컬)
- `graphify-out/`의 Git 무시 로컬 산출물(커밋 금지)

- **승인 게이트:** §2.1 설계와 Stage 1~5가 승인되어 Stage 1에 착수한다. 최종 결과 승인·통합·push·Issue 종료는 각각 별도 승인 대상이다.
- **예산:** 150분 / 추적 25파일 / 8커밋. 초과하면 중단한다.
- **엄격 중단:** 범위 밖 파일·모듈 변경, 검증 실패, 미결 설계 결정, 예산 초과, 사용자 미커밋 변경과의 충돌이 발생하면 즉시 중단하고 사유·재개 조건을 기록한다. 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.
