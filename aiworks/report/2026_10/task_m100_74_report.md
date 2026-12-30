# CMS 콘텐츠 메타·리비전·포인터 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#74](https://github.com/NowOne/now-msa/issues/74) `[CMS] 콘텐츠 메타·리비전·작업중/서비스중 포인터 구현`
- 브랜치: `local/task74`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_74.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_74_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_74_stage1.md`

## 2. 목표와 결과

콘텐츠 메타와 불변 본문 리비전을 분리하여 저장하고, `draft_rev_oid`와 `live_rev_oid`로 작업중/서비스중 리비전을 독립적으로 관리하는 것이 목표였다.

최종적으로 다음 동작을 구현했다.

1. 콘텐츠 생성 시 version 1의 최초 리비전을 저장하고 `draft_rev_oid`를 설정한다.
2. 콘텐츠 수정 시 기존 리비전을 보존한 채 새 버전 리비전을 추가하고 `draft_rev_oid`를 이동한다.
3. 일반 콘텐츠 수정으로는 `live_rev_oid`를 변경할 수 없으며, publish-complete operation만 서비스중 리비전과 `PUBLISHED` 상태를 변경한다.
4. `(cnt_oid, version_no)`를 DB unique constraint로 보장하고 content row lock으로 version 할당 경합을 직렬화한다.
5. tenant(`comp_oid`) 범위 조회·연결·이력 조회를 서비스와 persistence 계층에 반영한다.
6. GraphQL, InterService, persistence REST가 동일한 도메인 operation을 사용한다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 콘텐츠 생성/수정/조회/리비전 이력이 GraphQL 및 InterService 계약으로 동작 | 완료 | GraphQL schema/controller/service 연결, `CmsContentInterService` 추가 |
| 버전 번호가 순차적이고 고유하며 누락/중복 없음 | 완료 | version 1 초기화 + `max(version_no)+1` + DB unique constraint |
| 작업중 리비전과 서비스중 리비전이 독립적으로 추적 | 완료 | `draft_rev_oid`/`live_rev_oid` 분리 및 publish 전용 전환 |
| 동시 저장 및 DBML 제약 위반에 대한 검증 또는 회귀 테스트 | 완료 | content row pessimistic lock, unique constraint 재현 테스트, tenant mismatch 테스트 |

## 4. 주요 변경

### 4.1 CMM·Persistence

- `CmsConst`: 콘텐츠 상태/본문 포맷 상수 추가
- `CmsContentDraft`: 콘텐츠 메타 + 리비전 결합 입력 추가
- `CmsContentRepository`: tenant 조회, draft/live 포인터 갱신 SPI 추가
- `CmsContentRevisionRepository`: tenant 이력 조회, next version 할당 SPI 추가
- JPA Entity: DBML unique/index 제약 반영
- JPA Repository: content row `PESSIMISTIC_WRITE` lock, revision tenant 조회/버전 쿼리 추가

### 4.2 Service

- `CmsContentService`: `get`, `addWithRevision`, `editWithRevision`, `publishRevision` 추가
- `DefaultCmsContentService`: 리비전 생성·버전 할당·포인터 갱신·상태 전이·tenant 검증 구현
- 일반 edit의 live 포인터 변경 거부, revision edit 자체를 unsupported로 제한해 append-only 보장

### 4.3 API

- `CmsContentInterService` / `DefaultCmsContentInterService` 신규 추가
- GraphQL `addWithRevision`, `editWithRevision`, `getByTenant`, `revisions` 연결
- `cms.graphqls` schema 추가 및 CMS 서버 GraphQL 모듈 조합 활성화
- persistence REST client/controller에 tenant 조회·포인터 갱신·이력/버전 endpoint 추가

## 5. 검증 결과

### 5.1 컴파일

`now-cms`의 cmm, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, service, service-default, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공.

### 5.2 테스트

- `DefaultCmsContentServiceTest`: 7 tests 성공
  - 최초 리비전/version 1/draft 포인터
  - 수정 시 이력 보존/draft 이동/live 유지
  - live 포인터 변경 거부
  - tenant 불일치 및 tenant 누락 거부
  - publish 시 live 포인터와 PUBLISHED 상태 반영
- `CmsContentRevisionConstraintTest`: 2 tests 성공
  - `(cnt_oid, version_no)` unique constraint 위반
  - tenant 범위 이력 조회/버전 순 정렬

### 5.3 기타

- `git diff --check` 통과
- `graphify update .` 완료
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음

## 6. 남은 범위와 후속 연결

1. 실제 예약 발행 worker와 publish 이벤트의 live 포인터 연결: 이슈 #77
2. 리비전별 media reference / taxon 매핑: 이슈 #80, #79
3. WebUI 관리 화면: 이슈 #83
4. 통합 서버 schema 수집·배포 조합 검증: 이슈 #84
5. now-am 권한 resource/action 이름 확정: 후속 보안 이슈
6. 다중 인스턴스 실제 동시 요청 스레드 테스트는 현재 row lock + DB unique 조합으로 검증하며, 별도 부하/동시성 시나리오로 확장할 수 있다.

## 7. 최종 상태

- 이슈 #74 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
