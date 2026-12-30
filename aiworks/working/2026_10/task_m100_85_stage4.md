# Taxon 공통 Tree 전환 Stage 4 — REST·GraphQL·WebUI 계약 검증

## 1. 결과·승인 경계

- 보고 후 작업지시자의 `승인`으로 Stage 4 결과·커밋 및 Stage 5 착수를 승인받았다. 아래 승인 대기·미커밋 표기는 보고 당시 상태다. 실제 환경 작업과 Stage 5 커밋은 별도 승인 대상이다.

- 이슈 #85 / `V1.0.0`(`m100`), 브랜치 `local/task85`.
- Stage 3 결과·커밋 및 Stage 4 착수 승인 후 Stage 3를 **`bb714b33f`**로 커밋했다.
- REST scalar·실제 HTTP/JSON, 관리자 실제 schema·Controller/GqlService, WebUI 재정렬·Tree 표시·부분 수정 계약을 연결했다.
- 선택 Java **50/50**, Node **16/16**, WebUI 정적 검사 **14/14** 통과. infos/UI dist 및 source map을 재생성했고 압축 파일 문법과 map 소스 포함도 확인했다.
- **Stage 4는 미커밋, Stage 5는 미착수다.** 운영 DB/DDL·실서버·실브라우저는 변경하지 않았다. 테스트용 loopback HTTP 서버만 임시 포트로 열고 종료했다.
- GenTest·루트 test/build·새 의존성 추가·merge·push·이슈 종료는 하지 않았다.

## 2. 반영 내용

### 2.1 REST scalar·저장 필드

- `CmsTaxonRestRepository.existsBySlug`의 DTO 존재 여부 해석을 Boolean 응답 해석으로 수정했다. 같은 입력에 대한 실제 HTTP false→true를 각각 확인했다.
- Stage 2의 Tree DTO/Input·회사 범위 endpoint를 실제 RestClient→loopback HTTP→MockMvc/Controller→mock repository→JSON 응답으로 검증했다.
- 루트 parent=null, Integer nodeDepth 0/16/null, Long sortOrder, fullPath, 이름/slug/company/수정 사용자, itemStatus 유래 useYn이 왕복한다.
- 회사·null 부모·기준 순서·증감값 및 회사·이전/새 경로·깊이 offset 전달, 회사별 prefix 전달을 확인했다.
- repository 오류가 성공 DTO로 변환되지 않으며, 무회사 구조 쓰기·상태 전파·잠금의 상속 HTTP 경로는 404다.
- **이 테스트의 repository는 mock**이다. HTTP 단건 필드 전달 증거이지 DB 커밋/회사 권한/다중 요청 원자성 증거가 아니다. 서비스의 REST 구조 쓰기 거부 및 #86 한계를 해제하지 않았다.

### 2.2 GraphQL 외부 계약·회사·감사

- 관리자 SSOT `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.taxon.graphqls`만 수정했다. CMS 서버에 schema 사본을 만들지 않았다.
- CmsTaxon/CmsTaxonInput에 sortOrder Long·nodeDepth Long·fullPath String을 추가하고 `changeParentOrder(oid,parentOid,preOid)`를 추가했다.
- 기존 add/edit/remove/enable/disable/move 및 모든 기존 query를 유지했다. CmsTaxonTree의 **depth Long·슬러그 path·children**은 변경하지 않았다.
- mutation의 회사·생성/수정 사용자는 로그인 값으로 강제한다. 클라이언트 생성/수정 시각·삭제 감사 값은 제거하며 remove 식별자 요청에는 로그인 회사·수정/삭제 사용자를 넣는다.
- move/enable/disable/reorder는 Stage 3의 DTO 요청 overload로 위임해 로그인 수정 사용자를 전달한다. 기존 Java 회사+OID overload는 유지한다.
- 로그인/회사/작업 사용자 없는 mutation은 거부한다. 읽기도 로그인 회사가 없으면 거부한다.
- 상속 get은 회사 범위 get으로, list/listWithPage/count/countAll은 로그인 회사 조건을 포함한 검색으로 override했다. 평면 OR와 회사 조건의 결합으로 범위가 넓어지지 않게 **AND로 강제**한다. 사용자 OR 검색은 좁아질 수 있다.
- Long→Integer 바인딩 overflow는 서비스 호출 전 실패하며, 바인딩된 음수/17 이상 깊이도 명시 범위 검사로 거부한다. 정상 16/null 응답은 Long/null로 직렬화된다. 구조 값의 최종 계산·초기화 검사 책임은 계속 업무 서비스에 있다.
- GraphQL edit의 parent null/누락과 명시적 빈 문자열은 서로 다른 입력으로 보존한다.

### 2.3 WebUI와 정적 검사 호환

- 기존 Taxon pagejs의 CmsPage 연결을 재사용했다. 별도 Tree 구현이나 drag 저장을 추가하지 않았다.
- Taxon에도 Board와 같은 **재정렬** 버튼을 제공한다. 입력은 parentOid/preOid만이며 회사·감사·sortOrder/nodeDepth/fullPath를 재정렬 인자로 보내지 않는다.
- 정상 처리 뒤 Tree를 재조회하고, GraphQL 오류 시 성공 재조회/성공 표시를 하지 않는다. drag는 계속 비활성이다.
- Taxon 조회 query에 저장 구조 필드를 추가하되 listTree/listFlat은 기존 슬러그 path·depth·children 형태를 유지한다. 표시 정보는 read-only이며 구조 순서를 일반 폼에 노출하지 않는다.
- 일반 Taxon 편집에서 사용자가 기존 부모 입력을 명시적으로 지웠을 때만 parentOid=""를 보내 루트 명령으로 만든다. null/누락 부모 유지 정책 때문에 기존 UI의 지우기 동작이 무시되지 않도록 연결했다.
- 콘텐츠-분류의 기존 선택 리비전 동작은 변경하지 않았다. Node에서 unlink/reorder가 cntOid+revOid+taxonOid를 함께 보내는 것을 추가 확인했다. 실제 복합 화면 connect/선택 리비전 검수는 Stage 5 대상이다.
- 기존 정적 검사기가 인식하지 못했던 Board inline/unquoted 재정렬 등록을 **상수 + 인용된 query 키**로 바꿨다. Taxon도 같은 등록 형식을 사용한다. Board 쿼리 의미나 검사기 기준을 약화하지 않았고 검사기 소스는 수정하지 않았다.
- 변경 base: `cms.board.gql.query.js`, `cms.taxon.gql.query.js`, `cms.taxon.ui.info.js`, `cm.cms.js`. 대응 산출물은 `nowjs.infos.min.js(.map)`·`nowjs.ui.min.js(.map)` 네 파일이다. base/locales 번들은 변경하지 않았다.

## 3. 증거 경로·최종 결과

검증 담당은 현재 세션이다. Stage 3의 서비스/JPA 커밋·rollback 증거는 해당 제품 코드가 바뀌지 않아 재사용하며 이번 건수에 합산하지 않았다.

| 대상 | 통과 | 증거·한계 |
| --- | ---: | --- |
| CmsTaxonSchemaContractTest | 11/11 | 실제 관리자 schema·annotated Controller·GqlService. 업무 서비스/로그인 공급자는 mock |
| CmsBoardSchemaContractTest | 9/9 | 기존 Board schema/위임 회귀 |
| CmsTaxonRestRoundTripTest | 6/6 | 실제 loopback HTTP/JSON·MVC routing, repository mock |
| CmsBoardRestRoundTripTest | 6/6 | 기존 Board HTTP 왕복 회귀 |
| CmsTaxonGqlControllerTest | 17/17 | 기존 Taxon/ContentTaxon 위임, Taxon 명령은 감사 DTO 계약으로 정합화 |
| CmsTaxonRestContractTest | 1/1 | 미지원 공통 명령·잠금이 RestClient 무호출로 거부 |
| **선택 Java 합계** | **50/50** | 반복 실행 중복 합산 없음 |
| scripts/test-cms-page.cjs | 16/16 | 기존11+Taxon query/루트 재정렬/오류/명시 부모 지우기/표시·리비전 매핑 계약 |
| scripts/verify-cms-webui.sh | 14/14 | 기존 parser 실패 해소. 수동 쿼리의 루트·operation 정적 검사이며 전체 필드 타입 검증은 아님 |
| infos/UI 압축·map | 통과 | Closure 빌드, 양쪽 min.js의 node --check, map version3·변경 소스 각1건 포함 |

### 3.1 GraphQL 세부 증거

- 실제 schema에서 기존 operation·신규 재정렬·저장 nodeDepth Long/input Long 및 Tree depth Long을 확인했다.
- 재정렬 루트 null·앞 형제 바인딩·로그인 company/actor, add의 위조 회사/감사 덮어쓰기, 입력 16→Integer 및 출력 Long, null/16 출력, -1/17/Integer overflow/Long.MAX_VALUE 거부를 확인했다.
- move/enable/disable/remove의 로그인 actor 전달, parent 누락/빈 문자열의 구분, subtree 절대 depth/path/children 및 listFlat 형태를 확인했다.
- 로그인/회사 없는 요청은 서비스 무호출, 상속 get의 무회사 overload 미호출, OR+타회사 검색조건+isAll 입력에도 AND/회사 조건이 남는 것을 확인했다.
- 타회사 부모 업무 오류는 GraphQL 오류로 유지된다. 실제 권한 필터·세션·회사 predicate SQL을 이 mock 기반 테스트만으로 검증했다고 주장하지 않는다.
- 첫 schema 실행의 실패 1건은 테스트 쿼리의 닫는 중괄호 누락이었다. 쿼리를 고친 뒤 전체 선택을 재실행했다. 제품 오류를 assertion 제거로 숨기지 않았다.

### 3.2 실행 안전과 명령

- 신규 테스트 task는 dry-run으로 생성기 task 미포함을 확인했다. 관리자 test는 WebUI processResources에서 전체 minify에 의존하므로, 승인된 infos/UI 압축을 따로 실행하고 test에서는 `-x :now-cm:now-cm-webui:minifyJS`로 범위 밖 base/locales 쓰기를 막았다.
- H2/운영 DB가 필요한 테스트는 새로 실행하지 않았다. schema 테스트는 DB·HTTP 리스너 없는 GenericApplicationContext, REST 테스트는 127.0.0.1 임시 포트이며 AfterEach에서 종료한다.

```bash
./gradlew :now-cm:now-cm-webui:minifyJsInfos :now-cm:now-cm-webui:minifyJsUI --console=plain
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.cms.graphql.CmsTaxonSchemaContractTest --tests com.nowone.cms.graphql.CmsBoardSchemaContractTest -x :now-cm:now-cm-webui:minifyJS --console=plain
./gradlew :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.rest.CmsTaxonRestRoundTripTest --tests com.nowone.cms.persistence.rest.CmsBoardRestRoundTripTest --console=plain
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsTaxonGqlControllerTest --console=plain
./gradlew :now-cms:now-cms-persistence-rest:test --tests com.nowone.cms.persistence.rest.CmsTaxonRestContractTest --console=plain
node --test scripts/test-cms-page.cjs
bash scripts/verify-cms-webui.sh
git diff --check
graphify update .
```

- 최종 선택 Gradle 종료 코드 모두 0. 관련 CMS·관리자 Java 및 테스트 소스 컴파일 성공. `git diff --check` 통과.
- XML은 선택 실행으로 덮어써지므로 현재 XML에 Stage 3 Tree 테스트가 없는 것을 실패/미실행으로 오해하지 않는다.
- 임시 로그는 세션 `.../T/opencode/` 아래 `t85_s4_dist.log`, `t85_s4_schema_verified.log`, `t85_s4_rest_final.log`, `t85_s4_controllers_final.log`, `t85_s4_rest_contract.log`다. 첫 실패 로그는 `t85_s4_schema.log`로 구분한다.
- 공통 Tree·HrGroup 코드는 미변경이며 기존 HrGroup 실패 12/19는 이번 단계에서 재실행/수정하지 않았다. 전체 저장소 green 판정은 하지 않는다.
- `graphify update .` 완료: 66,770 nodes·122,940 edges·5,598 communities. 기존 추출 형식 경고225건, 크기로 HTML 생성 생략. 마지막 추가한 null/최대 깊이 응답 테스트 메서드도 `graphify explain`으로 반영을 확인했다. 그래프 갱신은 테스트 성공 근거와 구분한다.

## 4. 남은 범위와 승인 요청

- Stage 5는 기존 데이터 초기화/거부/재실행/복구 격리 리허설과 회귀, 승인된 실제 환경의 화면 검수다. 실제 DB 엔진·버전·대상 환경 및 데이터 쓰기 범위는 아직 확정되지 않았다.
- 서버 시작/재시작·배포·운영 DDL/데이터 보정은 Stage 5 착수만으로 자동 승인되지 않는다. 실화면 URL·실행 버전·로그인 세션·새 테스트 데이터 생성/정리 범위를 별도로 확인받는다.
- REST #86 원자성, 모든 동시 구조 쓰기의 직렬화, commit-after 이벤트 전달은 계속 미보장이다.
- **Stage 4 결과·커밋 및 Stage 5 착수 승인을 요청한다.** 현재 변경과 이 보고서는 승인 후 같은 타스크 커밋에 포함한다.
