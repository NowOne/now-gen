# Stage 3 완료보고서 — 문서 정합화, 회귀, Graphify 갱신 (#172)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #172 (상위 #165, JPA-01), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task172` / `d649f1864` (Stage 2 커밋 `f41ffa3cb` 이후)
- **단계:** Stage 3 / 4 (문서 정합화 + 회귀 + Graphify)
- **실행일:** 2026-12-04
- **상태:** 완료.

## 1. 문서 변경

`docs/manual/persistence-jpa-guide.md`에 `## 22. 엔티티 동일성·해시 계약` 절을 추가하고 `## 문서 이력`에 1.9 행을 기재했다.

추가한 계약 항목:

1. 동등성은 **동일한 구체 엔티티 타입** 사이에서만 성립한다(`oid`·`cache_id`는 테이블별 유일).
2. 식별자는 **getter로만** 읽는다(필드 직접 접근은 프록시에서 `null`).
3. 프록시와 엔티티는 **양방향 동등**하며, 타입 판별은 "기준 베이스 클래스의 직접 서브클래스" 기준(`EntityIdentity`, 패키지-private).
4. 타입 판별과 식별자 조회는 **프록시를 초기화하지 않는다**.
5. 해시는 **ID와 무관한 고정 상수(31)**이며 ID 할당 전후 `HashSet`·`HashMap` 조회가 유지된다.
6. 트레이드오프: 동일 타입 다수가 한 해시 집합에 모이면 조회가 선형 시간으로 느려진다. 현재 프로덕션 사용처가 없어 실측 영향은 없다.
7. ID 미할당 엔티티는 서로 동등하지 않다.
8. 하위 도메인 엔티티는 이 계약을 상속하며 `equals`·`hashCode`를 재정의하지 않는다.
9. 검증 범위: 격리 인메모리 H2 + 테스트 소유 미러 엔티티. 운영·공유 DB 미사용.

> §20·§21은 이전 작업에서 추가될 때 이력 행이 기재되지 않았다. 이번 행에 그 누락을 함께 기재했다.

## 2. 회귀 검증

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:test` | 0 | **118건** 실행 / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:compileJava` | 0 | 통과 |

- Stage 1 기준선 105건 → 현재 118건(신규 계약 테스트 13건). **신규 실패 0, 기준선 초과 실패 0.**
- Stage 2에서 수행한 의존 모듈(now-share·now-cms·now-am·now-hr·now-corp) 컴파일도 Stage 2에서 통과했다.

## 3. Graphify 갱신

- 명령: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` (작업 트리 루트)
- 결과: `graph.json`과 `GRAPH_REPORT.md` 갱신 — **40,370 nodes / 95,814 edges / 2,063 communities**.
- 산출물은 모두 **Git 무시 로컬 `graphify-out/`** 안에 있다(`.gitignore:53`). `git status`에 추적 파일 변화는 매뉴얼 변경 1건뿐이다.
- **HTML 산출물 0건.** Graphify 산출물은 커밋하지 않았다.
- 경고(기존 상태, 이번 변경과 무관): `tree_sitter_sql` 미설치로 SQL 17개 파일이 그래프에 기여하지 않음, `build.gradle` 등 180개 파일의 구문 경고, 234개 파일 무심볼.
- **파일 예산:** 이 작업의 추적·커밋 대상 파일은 14개로 상한 30 이내다. Git 무시 산출물에 예외를 적용하지 않았다.

## 4. 변경 파일

- `docs/manual/persistence-jpa-guide.md` (§22 절 + 이력 1.9 행)

## 5. 위험·미해결 사항

- 문서 계약은 Hibernate 6/7 프록시 동작에 근거한다. 다른 JPA 프로바이더의 프록시 전략은 이 문서로 보증되지 않는다(§22 항목 9에 명시).
- 고정 해시의 선형 조회 트레이드오프는 문서화만 했다. 대량 해시 집합이 필요해지면 별도 이슈가 필요하다.

## 6. 다음 단계

**Stage 4 착수.** 최종 결과보고서 작성과 `aiworks/todos` 갱신 후 Stage 4 커밋을 남기고, 최종 승인(통합·push·Issue 종료 포함)을 요청한다.
