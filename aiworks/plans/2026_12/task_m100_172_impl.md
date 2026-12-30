# 구현계획서 v1 — 트리·캐시 엔티티 동등성과 해시 안정성 계약 정합화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #172 (상위 #165, JPA-01), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task172` / `d649f1864`
- **작성일 / 분류:** 2026-12-04, MEDIUM / Standard, `BUG_FIX`, `TEST`, `DOCUMENTATION`.
- **승인 근거:** 작업지시자가 `/todaytodo #172 batch`으로 Batch 모드를 지정했다. [수행계획서 v1](task_m100_172.md) front matter의 `mode: BATCH`·`batch.approved_stages: 1-4`와 상태 파일의 `workflow.mode: BATCH`·`approvals.batch_approval: APPROVED`로 **수행계획서 v1과 Batch Stage 1~4가 사전 승인**되었다.
- **상태:** 승인 완료. Stage 1 착수.

## 1. Stage 1 — 기준선 측정 + 특성화 테스트 + 프록시 전제 검증

1. **작업 트리 확인.** `git status --short`로 사용자 미커밋 변경을 확인하고, 기준 커밋이 `d649f1864`인지 확인한다. 충돌이 있으면 편집 전에 중단·보고한다.
2. **사전 dry-run.** §5의 Gradle 명령에 `--dry-run`을 붙여 실행해 작업 그래프에 금지 작업(관리자 서버 테스트, `GenTest`, 전체 스위트, `build`, 자산 재생성)이 없는지 확인한다. dry-run 출력과 실행 증거를 구분해 기록한다.
3. **새 기준선 측정.** `./gradlew :now-cm:now-cm-data-jpa:test`를 실제 실행해 **#172의 현재 기준선**을 측정한다. 과거 모듈 건수는 역사적 참고치일 뿐 기준선이 아니며 통과 근거로 인용하지 않는다. 이어 `:now-cm:now-cm-data-jpa:spotlessJavaCheck`와 `:now-cm:now-cm-data-jpa:compileJava`의 편집 전 상태를 측정한다. 하나라도 종료 코드가 0이 아니면 **소스를 편집하지 않고 중단·보고**한다. 실행 종료 코드와 JUnit 실행·성공·실패·오류·건너뜀 건수를 기록한다.
4. **테스트 파일 생성.** `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/EntityIdentityContractTest.java`를 신규 1개 만든다. 테스트 소유 미러 엔티티는 **같은 파일의 중첩 정적 클래스**로 두고 프로덕션 엔티티·의존성·빌드 설정은 변경하지 않는다.
   - 트리 미러: `TreeMirrorEntityA`, `TreeMirrorEntityB` — `AbstractTreeEntity`를 상속하고 **서로 다른 테이블**을 쓴다(형제 타입 재현).
   - 캐시 미러: `CacheMirrorEntityA`, `CacheMirrorEntityB` — `AbstractSolidCacheEntity`를 상속하고 서로 다른 테이블을 쓴다(형제 타입 재현).
   - 트리 미러는 `@Entity` + `@Table` + 기본 생성자를 갖되 `final`이 아니어야 Hibernate가 프록시를 생성할 수 있다.
5. **H2 격리 하네스.** `SolidCacheKeyContractTest`와 같은 방식으로 인메모리 H2(`jdbc:h2:mem:...`, 실행마다 고유 UUID)와 `LocalContainerEntityManagerFactoryBean` + `HibernateJpaVendorAdapter` + `hibernate.hbm2ddl.auto=create-drop`을 사용한다. Spring 컨텍스트 전체를 만들지 않는다. 테스트 종료 시 팩토리를 정리한다.
6. **특성화 단언(현재 동작 고정).** 아래 단언은 **현재 구현의 동작**을 기록한다. Stage 2에서 승인된 계약 단언으로 교체한다.
   - 형제 트리 미러 두 개가 **같은 `oid`**를 가질 때 현재 `equals`가 **참**임을 고정한다(형제 타입 경계 부재의 증거).
   - 형제 캐시 미러 두 개가 **같은 `cache_id`**를 가질 때 현재 `equals`가 **참**임을 고정한다.
   - 트리 미러의 `hashCode`가 `oid` 할당 **전후에 달라짐**을 고정한다(해시 불안정의 증거). 캐시 미러도 `cache_id` 할당 전후 해시가 달라짐을 고정한다.
   - ID가 `null`인 두 엔티티가 현재 **동등하지 않음**을 고정한다(기존 동작 유지).
7. **프록시 전제 검증(설계 검증).** H2에 미러 행을 저장한 뒤 `EntityManager.getReference(...)`로 **실제 Hibernate 프록시**를 얻어 다음을 확인해 기록한다.
   - 프록시 클래스의 **직접 상위 클래스**가 미러 엔티티 클래스인지(D2 전제의 핵심).
   - 프록시와 엔티티의 현재 `equals` 대칭성(양방향 결과).
   - 프록시의 `hashCode`가 엔티티의 `hashCode`와 같은지(Hibernate가 `hashCode`를 대상 엔티티로 위임하는지).
   - **프록시가 초기화되지 않은 상태에서 타입 판별이 가능한지**(D2가 초기화를 유발하지 않는 근거).
   - 이 결과가 §2.1 D2와 다르면 **Stage 1에서 중단·보고**한다.
8. **Stage 1 종료.** 프로덕션 소스는 수정하지 않는다. §5의 통과 조건을 충족하면 `aiworks/working/2026_12/task_m100_172_stage1.md`에 기준선·특성화 결과·프록시 관찰을 기록하고, 테스트와 보고서를 Stage 1 커밋으로 남긴다. 단언이 비결정적이면 **약화하지 말고 중단·보고**한다.

## 2. Stage 2 — 엔티티 동일성·해시 계약 구현

1. **`EntityIdentity` 헬퍼 추가.** `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/EntityIdentity.java`를 **패키지-private final 클래스**로 추가한다.
   - `static Class<?> resolveEntityType(Class<?> baseType, Object candidate)` — `candidate.getClass()`에서 시작해 **직접 상위가 `baseType`인 첫 클래스**를 반환한다. 없으면 `null`.
   - 판별은 **클래스 계층 메타데이터만** 사용하므로 프록시 초기화를 유발하지 않고, Hibernate API에 의존하지 않는다.
   - 공개 API로 노출하지 않는다(패키지-private).
2. **`AbstractTreeEntity` 수정.**
   - `equals`: `this == o` → 참. `!(o instanceof AbstractTreeEntity)` → 거짓. **`resolveEntityType(AbstractTreeEntity.class, this) != resolveEntityType(AbstractTreeEntity.class, o)` → 거짓(형제 타입 경계)**. `oid`가 양쪽 모두 `null`이 아니고 문자열이 같을 때만 참.
   - `hashCode`: ID와 무관한 **고정 상수 31**을 반환한다. Javadoc을 "고정 상수" 계약과 일치하도록 갱신하고, 해시 분포 트레이드오프를 주석에 남긴다.
   - 필드·컬럼 매핑·`@Id`·`@Size`·`@Getter`/`@Setter`·클래스 선언은 변경하지 않는다.
3. **`AbstractSolidCacheEntity` 수정.**
   - `equals`: `this == o` → 참. `!(o instanceof AbstractSolidCacheEntity)` → 거짓. **형제 타입 경계** 동일 적용. `cache_id`가 양쪽 모두 `null`이 아니고 `Arrays.equals`가 참일 때만 참.
   - `hashCode`: **고정 상수 31**을 반환하고 Javadoc을 갱신한다.
   - 생성자·필드·컬럼 매핑·`@Lob`·`@NoArgsConstructor`는 변경하지 않는다.
4. **테스트 계약 교체.** Stage 1의 특성화 단언을 **승인된 계약 단언**으로 교체한다(단언 약화가 아니라 승인된 계약 교체다).
   - 같은 타입 + 같은 ID → 동등. **다른 타입(형제) + 같은 ID → 비동등.**
   - `hashCode`가 ID 할당 **전후에 동일**하고, ID 할당 전후로 `HashSet`에 넣은 엔티티가 `contains`로 계속 조회된다.
   - ID 미할당 엔티티 2개는 비동등(기존 동작 유지).
   - **프록시 대칭성:** 실제 Hibernate 프록시와 엔티티가 양방향으로 동등하고 `hashCode`가 같다. 프록시 대칭성 검증은 Stage 1에서 관찰한 Hibernate 동작을 근거로 **관찰된 계약**을 고정한다.
   - 캐시 미러는 16바이트 `cache_id`를 사용해 트리 미러와 동일한 계약을 검증한다.
5. **Stage 2 종료.** §5의 통과 조건을 충족하면 `aiworks/working/2026_12/task_m100_172_stage2.md`에 구현 변경·계약 교체·검증 결과를 기록하고 Stage 2 커밋을 남긴다.

## 3. Stage 3 — 문서 정합화, 회귀, Graphify

1. **매뉴얼 추가.** `docs/manual/persistence-jpa-guide.md`의 §21 뒤에 `## 22. 엔티티 동일성·해시 계약` 절을 추가하고 `## 문서 이력`에 행을 추가한다(버전 1.9, 2026-12-04, AI). 절에는 다음을 포함한다.
   - `equals`는 **동일한 구체 엔티티 타입**끼리만 참이다. 형제 타입(다른 테이블)의 엔티티는 ID가 같아도 동등하지 않다.
   - `hashCode`는 **ID와 무관한 고정 상수**이며, 영속화 전/후 해시 집합 조회가 유지된다. 동일 타입 다수가 한 집합에 모이면 조회 비용이 O(n)이 되는 트레이드오프를 명시한다.
   - ID 미할당 엔티티는 서로 동등하지 않다.
   - 프록시 대칭성: JPA 프록시는 엔티티 클래스의 직접 서브클래스이므로 타입 판별이 성립하며, 판별은 초기화를 유발하지 않는다. 이 검증은 Hibernate 6/7 서브클래스 프록시에 대한 것이다.
   - 하위 도메인 엔티티는 이 계약을 상속하며, `equals`/`hashCode`를 재정의하지 않는다.
2. **회귀.** §5의 명령을 다시 실행해 Stage 1 기준선 대비 **신규 실패 0·기준선 초과 실패 0**을 확인한다. 건수는 늘어날 수 있으나 실패·오류는 0이어야 한다. 하나라도 실패하면 즉시 중단한다.
3. **Graphify.** `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행해 **Git 무시 로컬 `graphify-out/` 산출물(캐시·매니페스트)만** 갱신한다. HTML 생성과 Graphify 산출물 커밋은 금지한다. Graphify가 실패하면 보고하고 일반 코드 탐색으로 대체하며 갱신했다고 주장하지 않는다. **추적·커밋 대상 파일 수**가 §5 예산(30파일)을 넘으면 중단·승인 요청한다.
4. **Stage 3 종료.** `aiworks/working/2026_12/task_m100_172_stage3.md`에 문서·회귀·Graphify 결과를 기록하고 Stage 3 커밋을 남긴다.

## 4. Stage 4 — 최종 보고서와 todo 갱신

1. **최종 보고서.** `aiworks/report/2026_12/task_m100_172_report.md`에 Issue·마일스톤·브랜치, 단계별 커밋, 검증 명령과 종료 코드, JUnit 건수, 계약 변경 요약, **한계**(H2·Hibernate 프록시 범위, O(n) 해시 트레이드오프, 운영 데이터 미검증)와 후속 항목을 기록한다.
2. **todo 갱신.** `aiworks/todos/2026_12/todo_20261204.md`에 `## GitHub #172` 절을 추가해 승인 범위·진행 상태·최종 산출·대기 중인 승인을 기록한다.
3. **커밋.** Stage 4 커밋을 남기고 `git status`로 미커밋 변경이 없는지 확인한다.
4. **승인 경계.** 통합(merge), `git push`, Issue 종료는 각각 별도 승인 전 수행하지 않는다. Batch 모드에서도 최종 승인은 생략되지 않는다.

## 5. 검증 명령 및 통과 조건

```bash
./gradlew :now-cm:now-cm-data-jpa:test
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.entity.EntityIdentityContractTest
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
./gradlew :now-cm:now-cm-data-jpa:compileJava
```

- 각 Gradle 실제 실행 전에 같은 명령에 `--dry-run`을 붙여 확인하고, dry-run 결과는 실행 증거와 구분해 기록한다.
- 실행 명령·종료 코드, JUnit 실행·성공·실패·오류·건너뜀 건수를 단계별로 기록한다. 대상 클래스가 실제 실행됐는지 JUnit 결과로 확인한다.
- **통과 조건:** 검증 명령 종료 코드 0, 신규 실패 0, Stage 1 기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음. **통과한 게이트만** 다음 Stage로 넘어가며, 하나라도 어긋나면 즉시 중단한다.
- **금지:** 자산 재생성, `GenTest`, 관리자 서버 테스트, 전체 스위트 실행, `build` 작업, 포매터 CLI 직접 실행, `spotlessApply`, 공개/보호 시그니처 변경, 의존성·빌드 설정 변경, 운영 DDL·Issue 조작·push·merge. Java 구현은 명시적 타입 선언을 따르고, 포맷은 Gradle `spotlessJavaCheck`만 사용한다.
- **검증 한계:** H2는 운영 DB 방언·동시성·락을 증명하지 않는다. 프록시 검증은 Hibernate 6/7의 서브클래스 프록시에 대한 것이다. 운영 데이터·성능에 대한 보증은 없다.

## 6. 허용 범위 및 승인 게이트

변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_172.md#5-허용-파일-목록)으로 제한한다. 정확한 목록은 다음과 같다.

- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java` — `equals`/`hashCode`와 타입 판별 호출만.
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java` — `equals`/`hashCode`와 타입 판별 호출만.
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/EntityIdentity.java` (신규 1개, 패키지-private 헬퍼)
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/EntityIdentityContractTest.java` (신규 1개, 테스트 소유 미러 엔티티 포함)
- `docs/manual/persistence-jpa-guide.md` (엔티티 동일성·해시 계약 절과 문서 이력만)
- `aiworks/plans/2026_12/task_m100_172.md`
- `aiworks/plans/2026_12/task_m100_172_impl.md`
- `aiworks/todos/2026_12/todo_20261204.md`
- `aiworks/working/2026_12/task_m100_172_stage1.md`
- `aiworks/working/2026_12/task_m100_172_stage2.md`
- `aiworks/working/2026_12/task_m100_172_stage3.md`
- `aiworks/working/2026_12/task_m100_172_stage4.md`
- `aiworks/report/2026_12/task_m100_172_report.md`
- `.scratch/workflow/state/task_github_172.md` (Git 무시 로컬 상태 파일)
- `graphify-out/`의 Git 무시 로컬 산출물(캐시·매니페스트 포함, HTML 제외, 커밋 금지)

> 위 목록을 넘는 파일·모듈·공개 API·의존성·빌드 설정 변경이 필요하면 즉시 중단하고 재승인을 받는다.

- **승인 게이트:** 수행계획서 v1과 Batch Stage 1~4는 작업지시자의 `/todaytodo #172 batch`으로 사전 승인되었다. **최종 결과 승인, 통합(merge), push, Issue 종료는 각각 별도 승인 대상**이다.
- **예산:** 150분 / 추적 30파일 / 8커밋. 초과하면 중단한다.
- **엄격 중단:** 범위 밖 파일·모듈·공개 API·의존성 변경이 필요해지거나, 검증 실패, 프록시 전제 불일치, 예산 초과, 미결 설계 결정, 사용자 미커밋 변경과의 충돌이 발생하면 즉시 중단하고 사유·재개 조건을 기록한다. 미완료 Stage는 커밋하지 않으며, 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.
