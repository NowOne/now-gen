# Stage 2 완료보고서 — 트리·캐시 엔티티 동일성·해시 계약 구현 (#172)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #172 (상위 #165, JPA-01), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task172` / `d649f1864` (Stage 1 커밋 `98084f3e7` 이후)
- **단계:** Stage 2 / 4 (엔티티 계약 구현 + 계약 테스트 교체)
- **실행일:** 2026-12-04
- **상태:** 완료.

## 1. 구현 내용

### 1.1 `EntityIdentity` (신규, 패키지-private)

- `com.nowone.cm.data.jpa.entity.EntityIdentity` — 최종 클래스, 생성자 private, **공개 API 아님**.
- `static Class<?> resolveEntityType(Class<?> baseType, Object candidate)` — 후보 객체의 클래스 계층을 거슬러 올라가 **직접 상위가 기준 베이스 클래스인 첫 클래스**를 반환한다. Hibernate 프록시(엔티티 클래스의 직접 서브클래스)와 실제 엔티티가 같은 타입으로 판정된다.
- 클래스 계층 메타데이터만 읽으므로 **프록시를 초기화하지 않고**, Hibernate API에 의존하지 않는다.

### 1.2 `AbstractTreeEntity`

- `equals`(`AbstractTreeEntity.java:51–73`)
  1. `this == o` → 참.
  2. `!(o instanceof AbstractTreeEntity)` → 거짓.
  3. **형제 타입 경계:** `EntityIdentity.resolveEntityType(AbstractTreeEntity.class, this)` 와 `...that` 이 다르면 거짓.
  4. 식별자는 **getter**로만 읽는다: `getOid()` / `that.getOid()`. 두 값이 `null`이 아니고 문자열이 같을 때만 참.
- `hashCode`(`:75–90`) — **고정 상수 31** 반환. ID와 무관해 영속화 전후 해시가 안정적이다.
- 필드·컬럼 매핑·`@Id`·`@Size`·`@Getter`/`@Setter`·클래스 선언은 변경하지 않았다.

### 1.3 `AbstractSolidCacheEntity`

- `equals`(`AbstractSolidCacheEntity.java:62–87`) — 트리와 동일 구조: 타입 경계 → getter 기반 `cache_id` 비교(`Arrays.equals`).
- `hashCode`(`:89–103`) — **고정 상수 31** 반환.
- 생성자·필드·컬럼 매핑·`@Lob`·`@NoArgsConstructor`는 변경하지 않았다.

### 1.4 계약 테스트로 교체

`EntityIdentityContractTest`의 Stage 1 특성화 단언을 **승인된 계약 단언**으로 교체했다(단언 약화가 아니다).

| Stage 1 특성화(현재 동작) | Stage 2 계약(승인된 동작) |
| --- | --- |
| 형제 트리 + 같은 `oid` → 동등 | **비동등** + 해시 집합에 함께 존재 |
| 형제 캐시 + 같은 `cache_id` → 동등 | **비동등** |
| 트리 해시가 `oid` 할당 시 변경 | **변경 없음** |
| 캐시 해시가 `cache_id` 할당 시 변경 | **변경 없음** |
| ID 할당 후 `HashSet.contains` 실패 | **조회 유지** |
| `proxy.equals(entity)`=true, `entity.equals(proxy)`=false | **양방향 모두 true** |
| 프록시는 엔티티 클래스의 직접 서브클래스 | 유지(설계 전제) |
| 프록시 getter는 초기화 없이 식별자 반환 | 유지 |

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:test` | 0 | **118건** 실행 / 실패 0 / 오류 0 / 건너뜀 0 (기준선 105 + 신규 13) |
| `:now-cm:now-cm-data-jpa:test --tests ...EntityIdentityContractTest` | 0 | **13건** 실행 / 실패 0 |
| `:now-cm:now-cm-data-jpa:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | 통과(보조) |
| `:now-cms:now-cms-persistence-jpa:compileJava` | 0 | 통과(보조) |
| `:now-am:now-am-persistence-jpa:compileJava` | 0 | 통과(보조) |
| `:now-hr:now-hr-persistence-jpa:compileJava` | 0 | 통과(보조) |
| `:now-corp:now-corp-persistence-jpa-entity:compileJava` | 0 | 통과(보조) |

> 보조 컴파일은 두 상위 엔티티를 상속하는 도메인 모듈(share·cms·am·hr·corp)이 API 변경 없이 계속 컴파일됨을 확인하기 위한 **읽기 전용 검증**이다. 테스트 작업은 실행하지 않았다.

## 3. 새로 확인된 사실

- **프록시 해시 대칭성:** Hibernate은 프록시 `hashCode`를 대상 엔티티로 위임한다. `proxy.hashCode() == loaded.hashCode()`가 **통과**했다(`proxyHashCodeMatchesEntityHashCode`). 따라서 프록시와 엔티티는 `equals`·`hashCode` 모두 대칭이다.
- **프록시 ID 비교 비용:** 미초기화 프록시의 `getOid()`는 **초기화 없이** 식별자를 반환한다. 따라서 getter 기반 ID 비교는 프록시 초기화를 유발하지 않는다(Stage 1 관찰 4가 Stage 2에서도 유지됨을 재확인).
- **Spotless 형식:** 신규 파일은 저장소 작업 트리 규칙(CRLF)에 맞춰 생성해야 `spotlessJavaCheck`가 통과한다. Palantir 포맷 차이는 `spotlessApply` 대신 **미사용 생성자 제거**로 해결했다(포매터 직접 실행 금지 준수).

## 4. 변경 파일

- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java`
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java`
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/EntityIdentity.java` (신규)
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/EntityIdentityContractTest.java`

의존성·빌드 설정·DBML·공개 시그니처는 변경하지 않았다.

## 5. 위험·미해결 사항

- **해시 분포 트레이드오프:** 고정 상수 해시로 인해 동일 타입 엔티티 다수가 한 해시 집합에 모이면 조회가 선형 시간으로 느려진다. 현재 프로덕션에서 이 엔티티를 해시 키로 쓰지 않으므로 실측 영향은 없다. 문서화 대상(Stage 3).
- **검증 범위:** H2 + Hibernate 프록시에 한정된다. 다른 JPA 프로바이더의 프록시 전략과 운영 DB 동작은 보증되지 않는다.
- **`AbstractTreeEntity`를 상속하지 않는 다른 공통 엔티티**(`AbstractEntity` 직접 상속 계층)는 이번 변경 대상이 아니다. 하위 도메인 엔티티가 `equals`/`hashCode`를 재정의하지 않는 사실은 Stage 1 정적 검색으로 확인했다.

## 6. 다음 단계

**Stage 3 착수.** 매뉴얼에 엔티티 동일성·해시 계약 절(§22)을 추가하고, 대상 모듈 회귀와 Spotless를 재확인하고, Git 무시 로컬 Graphify 산출물만 갱신한다.
