# 구현계획서 v1 — 트리 본인·하위 노드 상태별 집계 쿼리 누락 수정

- **GitHub Issue:** NowOne/now-msa #166 (상위 #165), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task166` / `4802381fb`
- **상위 계획:** [수행계획서 v1](task_m100_166.md), §2 본인 포함 집계 계약 및 Batch Stage 1~3 승인 완료.
- **현재 승인 상태:** 구현계획 v1 초안. 구현계획과 소스 수정 승인 전에는 Stage 0 검증이나 구현을 시작하지 않는다.

## Stage 0 — 착수 전 검증 (구현 단계 수에 포함하지 않음)

구현계획 승인 후, 소스를 수정하기 전에 수행계획서 §4의 두 명령을 다음과 같이 dry-run한다.

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest --dry-run
./gradlew :now-cm:now-cm-data-jpa:test --dry-run
```

두 작업 그래프에서 `GenTest` 및 자산 재생성 경로가 없음을 확인한다. 없음을 확인할 수 없으면 실제 명령을 실행하지 않고 중단한다. 확인 후 아래 JPA 모듈 명령으로 현행 기준선을 확인하고, 작업 트리 상태, 각 명령의 종료 코드와 해당 JUnit 결과를 기록한다. 기존 40건은 과거 기록이며 현재 기준선으로 사용하지 않는다.

## Stage 1 — 공통 SQL 등록 및 설정 계약 검증

- 관리자 서버 표준 공통 XML인 `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml`에 `query.cmm.tree.self.children.useyn.count`를 별도 키로 추가한다. 기존 `query.cmm.tree.children.status.count`는 변경하지 않는다.
- 지정한 `:oid`에 해당하는 노드를 시작점으로 삼고 `parent_oid`로 모든 하위 노드를 재귀 순회한다. 순회가 끝난 뒤에만 `item_status`로 필터링한다. 기존 고정 테이블 토큰 `[tree_table_name]`과 바인딩 매개변수 `:oid`, `:itemStatus`를 사용한다.
- `TreeSelfChildrenCountQueryTest.java`에서 실제 XML을 `Properties`로 읽고 새 키의 존재, 공백이 아닌 값, 테이블 토큰 및 두 바인딩 매개변수를 검증한다. 아래 관리자 서버 대상 테스트를 실행한다.

## Stage 2 — 실제 어댑터 집계 검증

- 같은 테스트 파일에 중첩 테스트 엔티티를 두고, 실제 `AbstractTreeJPAAdapter`와 Hibernate를 격리된 인메모리 H2 단일 스키마에 연결한다. 전체 Spring 애플리케이션은 기동하지 않는다. 조회 전에 테스트 데이터를 flush하고 트랜잭션을 커밋한다.
- 상태가 일치하는 본인·직계 자식·손자와, 상태가 일치하지 않는 중간 노드 아래에서 일치하는 손자가 집계되는지 확인한다.
- `Y` → `ENABLED`, `N` → `DISABLED` 기존 매핑을 확인한다. `N` 집계에는 `TRASHED`와 `DELETED`가 포함되지 않아야 한다. 없는 OID는 `0`을 반환해야 하며, 해당 트리와 무관한 `ENABLED` 노드도 집계되지 않아야 한다.
- 아래 관리자 서버 대상 테스트를 실행한다.

## Stage 3 — 한정 회귀 검증 및 보고

- 아래 관리자 서버 대상 테스트와 JPA 모듈 테스트를 모두 실행한다. 명령별 종료 코드와 JUnit 결과를 남기고, JPA 모듈 결과를 Stage 0 기준선과 대조한다.
- 단계별 증거와 최종 결과를 정리한다. H2 검증은 운영 SQL 방언의 동작을 보장하지 않음을 명시한다.

## 단계별 검증 및 중단 기준

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest
./gradlew :now-cm:now-cm-data-jpa:test
```

- 각 단계에서 `git diff --check`와 작업 트리 상태를 확인해 수행계획서 §5 허용 목록과 대조한다. 소스 변경에 따른 Graphify 갱신은 수행계획서 §4에 따라 필요하고 산출물이 승인된 파일 범위 안일 때만 진행한다. 필수 검증이나 갱신에 범위 확장이 필요하면 중단한다.
- 단계 보고서는 `aiworks/working/2026_12/task_m100_166_stage1.md`부터 `task_m100_166_stage3.md`까지 해당 단계 변경과 함께 단계 단위로 커밋한다. 최종 보고서는 `aiworks/report/2026_12/task_m100_166_report.md`에 작성한다.
- 검증 성공과 기준선 준수, 허용 파일 범위 준수, 단계 커밋 및 중단 조건 미해당을 확인한 후에만 승인된 다음 단계로 진행한다. 수행계획서 §6의 중단 조건에 해당하면 미완료 단계를 커밋하지 않고 보고한다.
- 롤백은 별도 승인 후 단계 커밋 단위로 수행한다. 최종 보고 승인, 통합 및 Issue 종료도 별도 승인 사항이다.
