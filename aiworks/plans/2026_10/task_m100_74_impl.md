# CMS 콘텐츠 메타·리비전·포인터 구현 구현 계획서

## 1. 작업 식별

- GitHub 이슈: [#74](https://github.com/NowOne/now-msa/issues/74)
- 수행계획서: `aiworks/plans/2026_10/task_m100_74.md`
- 브랜치: `local/task74`
- 마일스톤: `m100`

## 2. 구현 목표

DBML의 기존 스키마를 변경하지 않고, 생성된 CMS 레이어를 직접 수정하여 콘텐츠 메타와 불변 리비전, `draft_rev_oid`/`live_rev_oid` 포인터의 도메인 규칙을 구현한다.

## 3. 단계별 구현 계획

### 단계 1: CMM 및 persistence 계약 확장

- CMS 공통 DTO/Input에 콘텐츠 작성·리비전 저장에 필요한 계약을 보완한다.
- `CmsContentRepository`에 tenant 범위 단건 조회와 원자적 포인터 갱신 operation을 정의한다.
- `CmsContentRevisionRepository`에 tenant+content 범위 이력 조회, 다음 버전 할당, append-only 저장을 정의한다.
- JPA Entity에 `(cnt_oid, version_no)` unique 제약과 DBML index/FK/default 대응을 반영한다.
- JPA Repository에서 content row를 pessimistic lock하여 version allocation 경합을 직렬화한다.

**검증**
- 관련 모듈 `compileJava`
- Entity column/default/unique/index와 DBML 대조
- Repository method의 tenant 조건 포함 여부 검토

### 단계 2: service-default 도메인 규칙 구현

- 콘텐츠 생성 operation에서 최초 리비전(version 1)을 저장하고 `draft_rev_oid`를 설정한다.
- 콘텐츠 수정 operation에서 기존 리비전을 보존하고 새 revision을 저장한 뒤 `draft_rev_oid`를 갱신한다.
- revision append-only를 보장하여 revision edit operation을 차단한다.
- `live_rev_oid` 변경을 publish-complete 전용 operation으로 격리하고 트랜잭션 경계를 정의한다.
- tenant mismatch, 필수값 누락, 존재하지 않는 content/revision, 잘못된 pointer를 검증한다.

**검증**
- service 단위 테스트: 최초 생성, 수정, 이력 보존, draft/live 독립성, 잘못된 live 변경 거부
- persistence 통합 테스트: unique constraint, tenant 범위, version allocation

### 단계 3: GraphQL·InterService·REST 계약 연결

- GraphQL schema와 controller에 content 생성·수정 및 revision history 조회를 연결한다.
- GraphQL controller에서 tenant `comp_oid`와 인증 사용자 정보를 서버에서 주입한다.
- CMS InterService contract와 default 구현체를 추가하여 content/live revision 조회 capability를 제공한다.
- persistence REST client/controller 계약이 tenant 및 revision 필드를 보존하는지 검토하고 필요한 operation을 추가한다.
- GraphQL/inter layer가 service-default의 도메인 규칙을 우회하지 않도록 한다.

**검증**
- controller/inter delegation 테스트
- 관련 graphql/inter/persistence-rest 모듈 `compileJava`
- CMS 서버 모듈 `compileJava`

### 단계 4: 동시성·회귀 검증 및 단계 보고

- 동시 revision 생성 시 unique constraint로 하나만 성공하는 시나리오를 검증한다.
- tenant 불일치, draft/live pointer, revision append-only, DBML 제약 회귀 테스트를 실행한다.
- 변경 범위 diff를 검토하고 범위를 벗어난 변경이 없는지 확인한다.
- `aiworks/working/2026_10/task_m100_74_stage1.md`를 작성하고 승인 요청한다.

**검증**
- 범위 한정 테스트 전체 통과
- `git diff --check`
- 관련 모듈 compile 결과 기록

### 단계 5: 최종 보고서·할 일 갱신

- `aiworks/report/2026_10/task_m100_74_report.md`를 작성한다.
- `aiworks/todos/2026_10/todo_20261026.md`의 #74 상태를 완료로 갱신한다.
- 작업지시자의 최종 승인 후 commit 및 GitHub issue 종료를 수행한다.

## 4. 변경 범위

예상 파일/모듈:

- `now-cms/now-cms-cmm`
- `now-cms/now-cms-persistence`
- `now-cms/now-cms-persistence-jpa`
- `now-cms/now-cms-persistence-rest`
- `now-cms/now-cms-persistence-rest-controller`
- `now-cms/now-cms-service`
- `now-cms/now-cms-service-default`
- `now-cms/now-cms-inter`
- `now-cms/now-cms-inter-default`
- `now-cms/now-cms-graphql-service`
- `now-cms/now-cms-graphql-service-default`
- `now-cms/now-cms-graphql-service-default-controller`
- CMS GraphQL schema 위치
- 관련 테스트

이번 단계에서는 다음을 변경하지 않는다.

- `docs/db/dbml/cms.dbml` — 기존 스키마 기능 개발이므로 schema 변경이 필요하지 않으면 그대로 유지한다.
- GenTest source 및 GenTest 실행
- `now-cms-webmvc` 화면 구현 — 별도 이슈 #83
- 실제 예약 발행 worker — 별도 이슈 #77

## 5. 검증 예산

| 주장 | 책임 | 최소 증거 |
| --- | --- | --- |
| 생성은 content와 revision 1을 원자적으로 만든다 | 단계 2 | service + persistence 통합 테스트 |
| 수정은 revision을 추가하고 draft pointer를 이동한다 | 단계 2 | revision history/draft pointer 테스트 |
| version은 콘텐츠별 순차·고유하다 | 단계 1~2 | lock/unique 통합 테스트 |
| live pointer는 publish-complete operation만 변경한다 | 단계 2 | 잘못된 live edit 거부 테스트 |
| tenant 경계를 넘을 수 없다 | 단계 1~3 | tenant mismatch 테스트 |
| API 계층은 동일한 도메인 규칙을 사용한다 | 단계 3 | delegation 테스트 + compile |

## 6. 완료 기준

- [ ] 단계 1~5가 완료된다.
- [ ] 관련 compile/test 및 회귀 검증이 통과한다.
- [ ] DBML과 Entity/constraint 대응을 확인한다.
- [ ] 단계별 완료보고서를 작성하고 승인을 받는다.
- [ ] 승인 전 Git commit 및 GitHub issue 종료를 수행하지 않는다.
