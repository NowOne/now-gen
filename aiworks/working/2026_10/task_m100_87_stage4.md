# Board 공통 Tree 전환 Stage 4 완료보고서

## 1. 작업·승인 경계

- 이슈: #87 / `V1.0.0`(`m100`), 브랜치: `local/task87`
- 기준: `aiworks/plans/2026_10/task_m100_87_impl.md` Stage 4
- Stage 4 착수·ModelMapper 추가 승인을 받았다. 별도 질문에서 Stage 3 커밋을 승인받아 `ed0df26fe`로 커밋했다.
- REST 왕복 검증을 위한 CMS 서버의 `testImplementation project(":now-cms:now-cms-persistence-rest")` 연결도 별도 승인받았다.
- 보고서 제시와 그래프 완료 반영 후 작업지시자의 `승인`으로 Stage 4 결과·커밋 및 Stage 5 착수를 승인받았다. 승인 범위 소스·테스트·배포 JS·보고서를 커밋한 뒤 Stage 5를 진행한다. 기존 scratch 자료는 보존한다.

## 2. 구현 결과

### REST

- `CmsBoardRestRepository.existsBySlug`는 Boolean, `countDefault`는 Long, `clearDefault`는 Boolean 응답을 읽도록 맞췄다. DTO 존재 여부를 실제 정책 응답으로 오해하던 처리를 제거했다.
- Stage 2의 회사 범위 Tree 라우트를 실제 RestClient→loopback HTTP→MockMvc Controller→Repository mock→JSON 응답 경로로 검증했다. HTTP 수신은 JDK HttpServer이며 실제 배포 서블릿 서버가 아니다.
- 루트 null, Integer 깊이 null/0/8, 경로·순서·회사·운영자·감사·파생 상태, Boolean false/true 및 30억 Long 응답을 확인했다.
- 회사·부모·정렬 임계값·경로 변경 인자 전달, Repository 실패 전파, 무회사 Tree 쓰기/상태 전파 라우트 404를 확인했다.

### GraphQL

- `changeParentOrder(oid: String!, parentOid: String, preOid: String): CmsBoard`를 관리자 SSOT와 controller/service에 연결했다.
- 기존 operation과 `nodeDepth: Long`을 유지했다. 실제 schema 실행으로 Long 8 입력→Java Integer, Integer 응답→Long scalar를 확인했고 Integer 범위 초과는 서비스 진입 전에 실패했다.
- mutation의 회사·입력 감사 사용자와 삭제/재정렬 요청 사용자는 로그인 값으로 강제하며 로그인 회사·사용자 부재는 거부한다.
- 상속 CRUD 조회가 회사 없는 경로로 빠지지 않도록 get/list/listWithPage/count/countAll을 회사 범위로 제한했다. 평면 검색 조건에 회사 조건을 OR 결합하지 않도록 Board 검색은 명시적으로 AND로 제한한다.
- 최초 GraphQL 검증 9건 중 OR 거부 기대 1건이 실패했다. 현행 SearchInput 바인딩에서 `isOr`가 예상대로 전달되지 않았으며, 특정 바인딩에 의존하지 않고 결과 SearchParam을 AND로 강제하는 방식으로 수정했다. 수정 후 9건 모두 통과했다.

### 화면·테스트 구성

- 기존 이동은 유지하고 Board 전용 재정렬 버튼과 부모·앞 형제 OID 입력을 연결했다. 앞 형제를 비우면 첫 위치에 놓는 서버 계약을 사용한다.
- 일반 Board 편집에서 sortOrder 직접 입력을 제거했다. 재정렬 명령은 oid/parentOid/preOid만 전송하고 성공 시 Tree를 재조회한다.
- 드래그 이동은 기존처럼 비활성 상태다. 실화면 동작을 확인한 것으로 주장하지 않는다.
- Gradle로 재생성된 `nowjs.infos.min.js`, `nowjs.ui.min.js`와 각 source map 4개 파일을 배포 산출물 변경으로 구분한다.
- 승인된 ModelMapper를 CMS 서버 testImplementation으로 명시하고 JPA 통합 fixture는 직접 ModelMapper Bean을 구성한다. 제품 의존성·DBML·GenTest는 변경하지 않았다.

## 3. 검증 증거

| 대상 | 테스트 | 결과 |
| --- | ---: | --- |
| CmsBoardRestRoundTripTest | 6 | 통과 |
| CmsBoardTreeTransactionTest | 12 | 통과 |
| CmsBoardSchemaContractTest | 9 | 통과 |
| CmsBoardGqlControllerTest | 18 | 통과 |
| scripts/test-cms-page.cjs | 11 | 통과 |

- Java 합계 45건, 실패·오류·스킵 0. XML 기준 REST/JPA는 2026-10-27 13:18 KST, schema/controller는 13:20 KST 실행 결과다.
- REST/JPA 성공 후 GraphQL 실패로 최초 결합 Gradle 명령은 실패했다. 해당 실패를 수정하고 schema/controller 명령을 재실행하여 `BUILD SUCCESSFUL`을 확인했다.
- Node 11건은 재정렬 버튼→입력→요청 인자→성공 후 재조회까지 fake DOM에서 검증한다. 브라우저 렌더링·실서버 저장의 증거는 아니다.
- 수정 base JS 2개와 dist JS 2개의 `node --check`, tracked diff의 `git diff --check` 통과.

```bash
./gradlew :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.rest.CmsBoardRestRoundTripTest --tests com.nowone.cms.persistence.jpa.CmsBoardTreeTransactionTest :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.cms.graphql.CmsBoardSchemaContractTest :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsBoardGqlControllerTest --console=plain

# 최초 실패 수정 후 GraphQL 대상 재실행
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.cms.graphql.CmsBoardSchemaContractTest :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsBoardGqlControllerTest --console=plain
node --test scripts/test-cms-page.cjs
```

## 4. 한계·다음 승인

- REST Repository는 mock이므로 HTTP 왕복 성공을 DB 저장·다중 요청 트랜잭션 성공으로 확대하지 않는다. #86 원자적 REST 업무 명령은 미구현이다.
- GraphQL은 실제 schema/controller/GqlService와 mock Board service를 조립했다. 인증 필터·실데이터 권한·타회사 DB 조회 차단을 end-to-end로 검증한 것은 아니다. 타회사 부모 오류는 서비스 mock 예외와 로그인 회사 전달로 확인했다.
- Stage 3의 실제 JPA 통합 12건은 ModelMapper fixture 변경 후 재실행했다. 그 외 서비스 정책 회귀 전체는 이번 단계에서 재실행하지 않았다.
- HrGroup 기존 실패 12/19는 Stage 3 변경 전후 동일하다는 기존 증거를 유지하며, 교차 도메인 전체 통과로 표시하지 않는다.
- 동시 재정렬·기본 게시판 동시성, commit 후 이벤트 전달, 실화면·복합 화면 검수, 데이터 점검은 미검증이다.
- `graphify update .` 완료: 66,399 노드·121,867 엣지·5,562 커뮤니티로 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다. 추출 경고 225건이 보고되었고 크기 제한으로 HTML 생성은 생략되었다. 그래프 유지보수는 기능 테스트 증거나 그래프 전체 정합성 보장이 아니다.
- Stage 4 결과 검토·범위별 커밋 및 Stage 5 착수 승인을 요청한다. merge/push/이슈 종료는 수행하지 않는다.
