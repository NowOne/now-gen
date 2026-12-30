# 최종 결과보고서 — 트리·캐시 엔티티 동등성과 해시 안정성 계약 정합화 (#172)

- **GitHub Issue:** NowOne/now-msa #172 (상위 #165, JPA-01) — https://github.com/NowOne/now-msa/issues/172
- **마일스톤:** V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task172` / `d649f1864` (`local/devel`)
- **모드:** Batch (`/todaytodo #172 batch`) — Stage 1~4 사전 일괄 승인, 통합·push·Issue 종료는 별도 승인 대상
- **작성일:** 2026-12-04
- **상태:** **최종 승인 대기.** 통합(merge)·push·Issue 종료는 수행하지 않았다.

## 1. 결함과 해결

| # | 결함 (관찰) | 해결 |
| --- | --- | --- |
| 1 | `AbstractTreeEntity.equals`가 `instanceof`만 확인해 **형제 엔티티 타입**(서로 다른 테이블)의 동일 ID를 동등으로 판정 | 구체 엔티티 타입 경계 판정 추가 |
| 2 | `AbstractTreeEntity.hashCode`가 `oid` 파생 값이라 **ID 할당 전후에 해시가 변경** | ID와 무관한 **고정 상수(31)** 로 변경 |
| 3 | `AbstractSolidCacheEntity`에 동일한 두 패턴 존재 | 동일하게 수정 |
| 4 | `AbstractTreeEntity.equals`가 `that.oid` **필드를 직접 읽어** 프록시와 엔티티의 동등성이 **비대칭**(프록시가 `equals` 위임 → true, 엔티티→프록시 → false) | 식별자를 **getter로만** 읽도록 변경해 양방향 동등성 확보 |

## 2. 확정된 계약

1. **타입 경계** — 동등성은 **동일한 구체 엔티티 타입** 사이에서만 성립한다. `oid`·`cache_id`는 테이블별 유일이므로 형제 타입은 값이 같아도 비동등이다.
2. **프록시 대칭성** — Hibernate 프록시는 엔티티 클래스의 직접 서브클래스다. 타입 판별은 "기준 베이스 클래스의 직접 서브클래스" 기준으로 수행해(`EntityIdentity`, 패키지-private) 프록시와 엔티티를 같은 타입으로 취급한다. Hibernate이 프록시의 `equals`·`hashCode`를 대상 엔티티로 위임하므로 **양방향 동등·동일 해시**가 성립한다.
3. **초기화 무발생** — 타입 판별은 클래스 계층 메타데이터만 읽고, 식별자 getter는 초기화 없이 식별자를 반환한다. 동등성 판정이 프록시 로딩을 유발하지 않는다.
4. **해시 안정성** — `hashCode()`는 ID와 무관한 고정 상수(31)다. ID 할당 전후로 `HashSet`·`HashMap` 조회가 유지된다.
5. **ID 미할당 엔티티**는 서로 동등하지 않다(기존 동작 유지).
6. **의존성·빌드 설정·DBML·공개 시그니처·컬럼 매핑**은 변경하지 않았다.

## 3. 단계별 커밋

| Stage | 커밋 | 내용 |
| --- | --- | --- |
| Stage 1 | `98084f3e7` | 기준선 측정, 특성화 테스트 9건, Hibernate 프록시 전제 실측 |
| Stage 2 | `f41ffa3cb` | `EntityIdentity` 추가, 두 상위 엔티티 계약 구현, 계약 테스트 13건 |
| Stage 3 | `18dfe38d7` | 매뉴얼 §22·이력 정합화, 회귀, Graphify 갱신 |
| Stage 4 | (이 커밋) | 최종 결과보고서, `aiworks/todos` 갱신 |

## 4. 검증 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:test` (Stage 1 기준선) | 0 | 105건 / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-cm:now-cm-data-jpa:test` (Stage 2·3) | 0 | **118건** / 실패 0 / 오류 0 / 건너뜀 0 (신규 13건 포함) |
| `:now-cm:now-cm-data-jpa:test --tests ...EntityIdentityContractTest` | 0 | 13건 / 실패 0 |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:compileJava` (보조) | 0 | 통과 |
| `:now-cms:now-cms-persistence-jpa:compileJava` (보조) | 0 | 통과 |
| `:now-am:now-am-persistence-jpa:compileJava` (보조) | 0 | 통과 |
| `:now-hr:now-hr-persistence-jpa:compileJava` (보조) | 0 | 통과 |
| `:now-corp:now-corp-persistence-jpa-entity:compileJava` (보조) | 0 | 통과 |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0 | 40,370 nodes / 95,814 edges / 2,063 communities, HTML 0건, Git 무시 산출물만 갱신 |

- **신규 실패 0, 기준선 초과 실패 0.**
- 운영·공유 DB, 운영 DDL, GenTest, 관리자 서버 테스트, 전체 스위트, `build` 작업은 수행하지 않았다.

## 5. 변경 파일 (추적 14개)

프로덕션 소스 3개(신규 1), 테스트 1개(신규), 문서 10개.

- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java`
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java`
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/EntityIdentity.java` (신규, 패키지-private)
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/EntityIdentityContractTest.java` (신규)
- `docs/manual/persistence-jpa-guide.md` (§22 + 이력 1.9)
- `aiworks/plans/2026_12/task_m100_172.md`, `aiworks/plans/2026_12/task_m100_172_impl.md`
- `aiworks/working/2026_12/task_m100_172_stage1.md` ~ `task_m100_172_stage4.md`
- `aiworks/report/2026_12/task_m100_172_report.md`, `aiworks/todos/2026_12/todo_20261204.md`

`.scratch/workflow/state/task_github_172.md`는 Git 무시 로컬 상태 파일이다.

## 6. 한계와 위험

1. **검증 범위** — 격리 인메모리 H2 + Hibernate 6/7 프록시에 한정된다. 운영 DB 동작, 다른 JPA 프로바이더의 프록시 전략, 동시성은 보증되지 않는다.
2. **해시 분포 트레이드오프** — 고정 상수 해시로 동일 타입 다수가 한 해시 집합에 모이면 조회가 선형 시간으로 느려진다. 현재 프로덕션에서 이 엔티티를 해시 키로 쓰는 코드가 없어 실측 영향은 없다(매뉴얼 §22 항목 6에 명시).
3. **공통 모듈 범위** — `AbstractEntity`을 직접 상속하는 계층은 이번 변경 대상이 아니다. 두 상위 엔티티를 상속하는 실제 엔티티 8종(`AmResourceEntity`, `CorpGroupEntity` 2개, `ShareGroupEntity`, `CmsTaxonEntity`, `CmsBoardEntity`, `HrGroupEntity`, `ShareSolidCacheEntity`, `ShareDbCacheEntity`)은 정적 검색으로 **`equals`·`hashCode`를 재정의하지 않음**을 확인해 계약이 그대로 상속된다. Lombok `@EqualsAndHashCode`를 쓰는 다른 엔티티들은 `AbstractEntity` 직접 상속 계층이므로 이번 범위 밖이다.
4. **DB 검증** — 이번 변경은 스키마·SQL에 영향이 없으므로 운영 DDL·운영 DB 검증이 필요하지 않다.

## 7. 후속 항목(별도 승인 필요)

1. 대량 해시 집합에서 이 엔티티를 사용해야 하는 요구가 생기면 ID 기반 키 구조를 별도 이슈로 다룬다.
2. `AbstractEntity` 직접 상속 계층까지 동일성 계약을 확장할지 결정한다.
3. `docs/manual/persistence-jpa-guide.md` §20·§21 추가 당시 누락된 이력 행은 이번 1.9 행에 함께 기재했다.

## 8. 승인 요청

- **최종 결과 승인**을 요청한다.
- **통합(merge) → `local/devel`**, **`git push`**, **GitHub Issue #172 종료**는 각각 **별도 승인 대상**이며 현재 미수행 상태다.
