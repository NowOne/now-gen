# Stage 1 완료보고서 — 트리·캐시 엔티티 동등성과 해시 안정성 (#172)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #172 (상위 #165, JPA-01), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task172` / `d649f1864`
- **단계:** Stage 1 / 4 (기준선 측정 + 특성화 테스트 + 프록시 전제 검증)
- **실행일:** 2026-12-04
- **상태:** 완료. 프로덕션 소스 미수정.

## 1. 수행 내용

1. 작업 트리 확인(`git status --short`) — 승인된 문서 변경 외 미커밋 변경 없음.
2. 사전 dry-run으로 작업 그래프에 금지 작업(관리자 서버 테스트, `GenTest`, 전체 스위트, `build`, 자산 재생성)이 없음을 확인.
3. `now-cm-data-jpa`의 **새 기준선**을 측정.
4. 테스트 소유 미러 엔티티 4종(트리 2종·캐시 2종)으로 특성화 테스트를 작성하고 **현재 구현의 동작**을 고정.
5. 실제 Hibernate 프록시를 만들어 D2(타입 판별 방식)의 전제를 **실측**으로 검증.

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:test --dry-run` | 0 | `test` 작업만 포함(관리자 서버 테스트·GenTest·build 없음) |
| `:now-cm:now-cm-data-jpa:test` (기준선) | 0 | **105건** 실행 / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:compileJava` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:test --tests ...EntityIdentityContractTest` | 0 | **9건** 실행 / 실패 0 |

> dry-run 출력과 실제 실행 증거는 구분해 기록했다. 과거 모듈 건수는 참고치이며 이 기준선의 근거로 쓰지 않는다.

## 3. 특성화 테스트가 고정한 현재 동작 (결함의 증거)

| 관찰 | 현재 동작 | 근거 |
| --- | --- | --- |
| 형제 트리 미러(다른 테이블) + 같은 `oid` | **동등(true)** | `treeSiblingEntitiesWithSameOidAreCurrentlyEqual` |
| 형제 캐시 미러(다른 테이블) + 같은 `cache_id` | **동등(true)** | `cacheSiblingEntitiesWithSameCacheIdAreCurrentlyEqual` |
| 트리 `hashCode`의 `oid` 할당 전후 | **변경됨** | `treeHashCodeCurrentlyChangesAfterOidAssignment` |
| 캐시 `hashCode`의 `cache_id` 할당 전후 | **변경됨** | `cacheHashCodeCurrentlyChangesAfterCacheIdAssignment` |
| `HashSet`에 넣은 뒤 ID 할당 → `contains` | **실패(false)** | `hashSetLookupCurrentlyFailsAfterIdAssignment` |
| ID 미할당 엔티티 2개 | 비동등(false) | `entitiesWithoutIdAreNotEqual` |

- 1·2번은 **`instanceof`만 확인해 형제 타입을 구분하지 않는** 문제다. `oid`·`cache_id`는 테이블별 식별자라 값이 겹칠 수 있다.
- 3~5번은 **`hashCode`가 ID 파생 값**이라 ID 할당 시점에 해시가 바뀌는 문제다. 두 클래스의 Javadoc이 선언한 "고정 상수 사용" 계약과 코드가 어긋난다.

## 4. 프록시 관찰 (설계 전제 검증)

`hibernateProxyIsDirectSubclassOfEntityAndDoesNotInitializeOnTypeInspection`, `currentProxyEqualityIsAsymmetric`, `identifierGetterAccessOnUninitializedProxyIsRecorded` 관찰값:

1. **프록시는 엔티티 클래스의 직접 서브클래스다.** `proxy.getClass().getSuperclass() == TreeMirrorEntityA.class`, 그 위가 `AbstractTreeEntity`다. → 수행계획서 §2.1 **D2의 전제가 성립한다.**
2. **타입 판별은 프록시를 초기화하지 않는다.** 클래스 계층 조회만으로 `Hibernate.isInitialized(proxy) == false`가 유지된다.
3. **현재 프록시 동등성은 비대칭이다.**
   - `proxy.equals(loaded)` → **true** (Hibernate이 프록시 `equals`를 대상 엔티티로 위임)
   - `loaded.equals(proxy)` → **false**
   - 원인은 `AbstractTreeEntity.equals`가 `that.oid` **필드를 직접 읽기** 때문이다. 프록시 인스턴스에는 식별자 필드가 없고 값은 대상 엔티티에 있으므로 `null`이 반환되어 동등 판정이 실패한다. 클래스 Javadoc이 요구한 "Getter 활용"이 코드에 반영되지 않은 상태였다.
4. **프록시의 식별자 getter는 초기화 없이 값을 반환한다.** 미초기화 프록시에서 `proxy.getOid()`는 `TREE-OID-0001`을 반환하고도 `Hibernate.isInitialized(proxy) == false`가 유지된다. → ID 비교를 **getter 기반**으로 바꾸면 프록시 대칭성을 **초기화 비용 없이** 만족시킬 수 있다.

## 5. 결정 반영

- 수행계획서 §2.1 **D2를 그대로 채택**한다(프록시가 직접 서브클래스임을 실측 확인).
- ID 비교는 **getter만 사용**한다(관찰 4). 필드 직접 접근은 금지한다.
- **D3(고정 상수 해시)**은 관찰 3~5와 함께 유지한다. `equals`/`hashCode` 계약 위반이 확인되어 수정이 필요하다.

## 6. 변경 파일

- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/EntityIdentityContractTest.java` (신규 1개, 테스트 소유 미러 엔티티 4종 포함)
- `aiworks/plans/2026_12/task_m100_172.md`, `aiworks/plans/2026_12/task_m100_172_impl.md`, `aiworks/todos/2026_12/todo_20261204.md`, `.scratch/workflow/state/task_github_172.md`

프로덕션 소스·의존성·빌드 설정·DBML은 변경하지 않았다.

## 7. 위험·미해결 사항

- **프록시 `hashCode` 대칭성은 아직 미확인**이다. Hibernate이 프록시 `hashCode`를 대상 엔티티로 위임하는지는 Stage 2 계약 테스트에서 확인한다. 위임하지 않으면 프록시 해시는 Hibernate 측 동작이므로 코드에서 통제할 수 없음을 기록한다.
- 검증은 격리 인메모리 H2 + Hibernate 프록시에 한정된다. 운영 DB·다른 JPA 프로바이더의 프록시 전략은 이 검증으로 보증되지 않는다.

## 8. 다음 단계

**Stage 2 착수.** 공통 상위 엔티티 2종의 `equals`/`hashCode`를 §2.1 계약에 맞게 수정하고, 특성화 단언을 승인된 계약 단언으로 교체한다. Stage 1 커밋 이후 자동 진입한다.
