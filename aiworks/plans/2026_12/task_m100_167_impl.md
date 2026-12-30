# 구현계획서 v1 — JPA `addAll`의 단건 추가 계약 준수

- **GitHub Issue / 마일스톤:** NowOne/now-msa #167 (상위 #165), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task167` / `46f0838d9`
- **작성일 / 분류:** 2026-12-04, HIGH / Full, `BUG_FIX`, `TEST`
- **승인 근거:** 작업지시자 메시지 `수행계획서 v1을 Batch 모드로 승인`(2026-12-04). [수행계획서 v1](task_m100_167.md) §2 및 Batch Stage 1~3 사전 일괄 승인에 한정한다.
- **상태:** 구현계획서 v1 초안, 별도 구현계획 및 소스 수정 승인 대기. Stage 미착수.

## 1. Stage 1 — 기준선 및 단건 계약 회귀

1. 소스 변경 전에 §4의 모듈 테스트, 대상 테스트, Spotless 명령을 각각 `--dry-run`으로 확인한다. 자산 재생성과 `GenTest`가 없는지 확인하고 기존 모듈 테스트를 실행해 기준선 종료 코드와 JUnit 결과를 기록한다. 과거 40건은 참고치이며 이번 기준선으로 간주하지 않는다.
2. `AbstractJPAAdapter.addAll`의 반복문에서 직접 변환·`persist`하는 부분만 재정의 가능한 `add` 호출로 바꾼다. 필요하면 인접 주석만 정정한다. 기존 `@Transactional`과 하나의 트랜잭션, `null`·빈 목록의 무동작, 100건 단위 및 반복문 종료 후의 `flush`/`clear`를 그대로 유지한다. 단건 감사 정책, 공개 API, 소비자 프로그램은 수정하지 않는다. 별도 최적화와 JPA-09는 제외한다.
3. `AbstractJPAAdapterAddAllTest` 한 파일에 모의 객체와 중첩 픽스처로 단건 계약 회귀를 작성한다. 컴파일 전에 실제 상속 계층의 추상 메서드 전체, 제네릭 시그니처와 오버로드를 대조한다. 재정의한 `add`와 `insert`가 모두 호출되는지, 이미 초기화된 과거 감사 시각이 기존 정책대로 덮어써지는지, 유효하지 않은 입력 및 `null` 요소가 단건 계약의 실패를 따르는지, `null`·빈 목록에 부작용이 없는지 확인한다.
4. 추가 `flush`가 없는 픽스처에서 99·100·101건 순으로 `flush`와 `clear`가 각각 1·2·2회인지 검증한다. 100건에서도 경계 호출 뒤 반복문 종료 호출이 유지되어야 한다. Java는 `java-coding-standards` 및 명시적 타입을 적용하며, Palantir 포맷은 승인된 Gradle Spotless 작업으로 검증한다.
5. 모듈 테스트, 대상 클래스 테스트, Spotless가 모두 통과하면 Stage 1 보고서에 증거를 남기고 Stage 1 변경을 보고서와 함께 커밋한다.

## 2. Stage 2 — H2에서 실제 커밋·롤백 검증

1. JPA 모듈 `build.gradle`에 기존 BOM이 관리하는 Spring Boot Data JPA 및 H2 테스트 의존성만 추가한다. 운영 의존성 및 버전 정의는 유지한다. 의존성 변경 직후 §4의 작업 그래프를 `--dry-run`으로 다시 확인한다.
2. 같은 테스트 클래스에 어노테이션을 붙인 중첩 엔티티와 독립 H2용 Hibernate `EntityManagerFactory`를 구성한다. H2는 로컬 단일 스키마에서만 `create-drop`을 사용한다. 애플리케이션·Boot 서버 구동, WebUI 자산 생성, 운영 DB 접속은 하지 않는다. H2는 운영 DB 방언을 검증하지 않는다.
3. `JpaTransactionManager`에 연결된 공유 `EntityManager`를 실제 어댑터에 주입한다. `AnnotationTransactionAttributeSource`와 Spring `TransactionInterceptor`로 프록시를 만들고, 프록시의 공개 `addAll`을 호출해 메서드 실행 중 트랜잭션이 활성화되었는지 확인한다. 테스트가 외곽 트랜잭션을 열거나 호출자 측에서 수동 롤백하지 않는다.
4. 정상 호출이 끝나면 새 `EntityManager`로 저장된 데이터를 확인한다. 실패 검증에서는 첫 100건의 `flush`가 완료됐음을 확인한 다음 101번째 `add` 재정의에서 예외를 던지거나 결정적인 픽스처 제약 위반을 일으킨다. 검증의 목적은 첫 `flush` 이후 실패해도 전체 트랜잭션이 롤백돼 별도 조회에서 커밋된 행이 0건인지 확인하는 것이다. `null` 요소도 단건 계약의 실패로 처리되고 앞서 추가한 행이 남지 않는지 별도 조회로 확인한다.
5. 모듈 테스트, 대상 클래스 테스트, Spotless가 모두 통과하면 Stage 2 보고서에 증거를 남기고 Stage 2 변경을 보고서와 함께 커밋한다.

## 3. Stage 3 — 최종 회귀·Graphify·보고

1. §4의 세 명령으로 모듈 회귀, 대상 클래스 실행, 포맷 검증을 마무리한다. §5 범위를 확인하고 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행한다. Git이 무시하는 로컬 `graphify-out/` 산출물만 허용하며 HTML을 생성하거나 그래프를 커밋하지 않는다.
2. 통과하면 Stage 3 보고서와 해당 단계 변경을 커밋한다. 단계별 종료 코드, JUnit 결과, Graphify 갱신 범위와 H2 한계를 최종 보고서에 정리하고 오늘 할 일을 갱신해 최종 보고용 커밋을 남긴다. 최종 보고 승인, 통합(merge), push, Issue 종료는 각각 별도 승인을 받는다.

## 4. 승인된 검증 명령과 통과 기준

```bash
./gradlew :now-cm:now-cm-data-jpa:test
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
```

각 실제 실행 전과 테스트 의존성 변경 후에 `--dry-run`으로 작업 그래프를 확인한다. 전체 저장소 테스트, 생성 테스트, 자산 재생성 및 포매터 CLI 직접 실행은 하지 않는다. 실행한 명령과 종료 코드를 각각 기록하고, JUnit 실행·성공·실패 건수로 기준선과 회귀를 대조한다. 대상 클래스 전용 명령은 해당 클래스가 실제 실행되었는지 별도 JUnit 증거로 확인하며 `--dry-run`은 테스트 증거로 쓰지 않는다.

검증 명령은 모두 종료 코드 0, 신규 실패 및 기준선 초과 실패 0이어야 한다. 예외가 예상되는 케이스는 테스트가 그 예외와 롤백을 검증하여 통과해야 하며, 의도적으로 실패하는 명령을 Batch 통과 조건으로 쓰지 않는다. 검증 명령의 비정상 종료, 기준 초과 회귀 또는 범위 밖 작업이 확인되면 즉시 중단한다.

## 5. 변경 범위와 승인 게이트

변경 범위는 [수행계획서 v1 §5 허용 파일 목록](task_m100_167.md#5-허용-파일-목록)의 정확한 경로로 제한한다. 운영 소스는 `AbstractJPAAdapter.java`, 테스트는 `AbstractJPAAdapterAddAllTest.java` 한 파일, 빌드는 해당 모듈의 `build.gradle` 내 테스트 의존성만 허용한다. 문서 및 상태 파일은 §5에 열거된 경로만 사용한다. Graphify는 Git이 무시하는 로컬 `graphify-out/` 산출물(캐시·매니페스트 포함)만 갱신하며 HTML 생성과 커밋은 제외한다.

이 문서 v1과 소스 수정이 별도로 승인되기 전에는 Stage 1에 진입하지 않는다. 승인 후에도 현재 단계의 검증, 허용 파일 확인, 보고서와 커밋, 강제 중단 조건 없음이 모두 충족된 경우에만 다음 단계로 넘어간다. 중단 시 미완료 Stage는 커밋하지 않고 중단 사유와 재개 조건을 기록한다. 롤백은 승인 후 Stage 커밋 단위로 수행한다.
