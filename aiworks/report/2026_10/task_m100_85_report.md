# Taxon 공통 Tree 계약 전환 최종 결과보고서

## 1. 결과·승인 상태

- 이슈: [#85](https://github.com/NowOne/now-msa/issues/85)
- 마일스톤: `V1.0.0` / 문서 식별자 `m100`
- 브랜치: `local/task85`
- 승인된 5단계 구현·검증과 단계별 커밋을 완료했다. Stage 5 결과·커밋 및 본 최종 보고서 작성도 승인받았다.
- **Taxon을 공통 Tree 기반으로 전환하고 회사 범위 이동·재정렬 및 REST·GraphQL·WebUI 계약을 연결했다.** 기존 슬러그 Tree 응답·상태 비전파·삭제·리비전별 매핑 정책을 보존했다.
- CMS 선택 검증과 승인된 실화면 검수를 통과했다. **HrGroup 기존 실패12/19와 아래 한계를 남기며 전체 저장소 green 또는 운영 데이터 전환 완료를 주장하지 않는다.**
- 작업지시자의 `승인`으로 **최종 결과·본 보고서와 최종 계획/할일 갱신 커밋을 승인받았다.** merge·push·이슈 종료·검수 데이터 삭제는 별도 승인 대상이며 수행하지 않았다.

## 2. 단계별 커밋·근거

| 단계 | 결과 | 커밋 |
| --- | --- | --- |
| 1 | 기준 정책·정렬/부분 수정/이벤트 확정, 격리 baseline | `b98e8993a` |
| 2 | DBML 선반영·DTO/Input·Entity·Repository/JPA·REST 저장 계약 | `2a6940082` |
| 3 | Tree 서비스·회사 전체 초기화 방어·서버 계산·실제 JPA rollback | `bb714b33f` |
| 4 | REST HTTP/JSON·실제 GraphQL schema·로그인 회사/감사·WebUI/dist/map | `63653bf31` |
| 5 | 격리 전환/복구 리허설·회귀·실화면 Tree/선택 리비전 매핑 | `08c02fd81` |

- 계획: `aiworks/plans/2026_10/task_m100_85.md`, `aiworks/plans/2026_10/task_m100_85_impl.md`
- 상세 명령·증거·중간 실패·승인 이력: `aiworks/working/2026_10/task_m100_85_stage1.md`〜`task_m100_85_stage5.md`
- 전환·복구 절차: `aiworks/tech/task_m100_85_data_transition.md`
- 단계 문서의 미커밋·승인 대기 표현은 보고 당시 상태이며 후속 승인 이력과 위 커밋으로 해소됐다. 본 최종 결과 승인은 별개다.

## 3. 최종 구현 계약

### 데이터·영속성

- SSOT `docs/db/dbml/cms.dbml`에 nullable `sort_order BIGINT default 0`, `node_depth BIGINT default 0`, `full_path VARCHAR(1000)` 및 비유일 `(comp_oid,parent_oid,sort_order)` 인덱스를 추가했다. Entity와 대응하며 기존 slug/상태/감사 계약을 유지한다.
- `CmsTaxon.DTO/Input`→`CmmTree.DTO/Input`, Repository→`CmTreeRepository`, JPA Adapter→`AbstractTreeJPAAdapter`, Service→`CmTreeService`/`AbstractTreeService`로 전환했다. #87 helper를 재사용하고 **공통 Tree 제품 코드는 변경하지 않았다.**
- 깊이는 Java 공통 DTO Integer, Entity/DB Long/BIGINT다. 명시 범위 검사·변환으로 음수·깊이17 이상·overflow를 거부한다. 최대 깊이16, OID 저장 경로 길이1000이며 root parent는 null이다.
- 구조 전용 저장은 null 부모를 실제 반영하고 구조/수정 감사 필드만 갱신한다. 일반 edit는 구조 필드 위조를 무시하고 저장된 생성/삭제 감사 값을 보존한다.
- listAll/listByParent 및 Tree는 sortOrder 우선, 동률은 기존 code→name→slug→OID(nulls last)로 결정한다. 타입 조회의 기존 업무 정렬은 유지한다. 형제 범위는 타입 무관 **회사+부모**다.

### 서비스·정책·초기화 방어

- add는 마지막 형제 순서 뒤에 추가, move는 기존 순서 유지, `changeParentOrder(request,parentOid,preOid)`는 앞 형제 다음 또는 첫 위치를 서버 계산한다. 요청의 회사·OID·감사 사용자 외 업무/구조 값은 저장 데이터에서 다시 읽는다.
- 대상·부모·앞 형제의 회사/부모 관계, 자기/자손 이동, 비활성 부모, 전체 자손의 이동 후 경로·깊이를 검사한다. 대상·형제·자손은 JPA 서비스 트랜잭션에서 저장한다.
- **승인된 부분 수정 의미 변경:** edit의 parent null/누락은 현재 부모 유지, 명시적 공백/빈 문자열은 루트 이동이다. move(parent=null)은 계속 루트 명령이다.
- standalone move EDIT1회, 부모 변경 edit는 기존 move EDIT+업무 edit EDIT2회, 재정렬은 대상 EDIT1회를 유지한다. 자손/형제 내부 갱신에 추가 업무 이벤트를 도입하지 않았다.
- slug 사전 중복 검사, 상태 비전파, 기존 물리 삭제 및 리비전별 콘텐츠-분류 매핑 정책을 유지한다. 물리 삭제로 고아가 남으면 이후 회사 구조 쓰기를 거부하며 자동 연쇄 삭제/루트화를 하지 않는다.
- 구조 쓰기 전 회사 전체 raw row의 순서·OID 경로·깊이·부모 정합성을 검사한다. 무관한 미초기화 row가 있어도 같은 회사 구조 쓰기를 막으며 다른 회사의 legacy row는 영향을 주지 않는다. default0은 초기화 완료 증거가 아니다.
- REST 저장소의 구조 쓰기는 첫 저장 전에 명시 거부한다. 루트 add/move/reorder도 예외 없이 차단한다. 단일 repository endpoint 성공을 REST 다중 요청 원자성으로 해석하지 않는다.

### 외부 계약·WebUI

- REST `existsBySlug`를 Boolean scalar로 정합화하고 실제 HTTP/JSON에서 false/true·Tree 필드·회사 범위 인자·오류 응답을 확인했다. HTTP 테스트의 repository는 mock이며 DB 원자성 증거는 별도다.
- 관리자 SSOT `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.taxon.graphqls`에 저장 필드와 `changeParentOrder`를 추가했다. 기존 operation 및 **CmsTaxonTree.depth Long·슬러그 path·children·listTree/listFlat 응답 형태**는 유지했다.
- mutation의 회사·감사 사용자는 로그인 값으로 강제한다. 상속 get/list/listWithPage/count/countAll도 회사 범위를 강제하며 평면 검색은 OR 우회를 막기 위해 AND로 결합한다. 사용자 OR 검색 의미는 좁아질 수 있다.
- Taxon 재정렬 버튼을 추가하고 일반 폼의 sortOrder 직접 입력·drag 저장은 허용하지 않는다. 부모를 명시적으로 지운 edit 폼은 빈 문자열 루트 명령으로 연결한다. 성공 후 Tree 재조회, 오류 시 성공 처리 방지를 검증했다.
- infos/UI min.js·source map을 재생성했다. 기존 Board inline 재정렬 query를 검사 가능한 상수/인용 키 형식으로 바꿨으며 의미와 정적 검사 기준은 변경하지 않았다.
- 기존 엔티티를 직접 유지했고 GenTest는 재실행하지 않았다. 초기 생성 입력의 구조3필드 선언 차이는 Stage 2에 분석 기록만 남겼으며 자동 동기화/재생성을 하지 않았다.

## 4. 검증 요약

아래는 **단계별 유효 증거이며 서로 중복된 테스트를 합산한 전체 건수가 아니다.** 관련 코드·입력·환경이 바뀌지 않은 경계의 증거를 재사용했다.

| 경계 | 결과·증거 |
| --- | --- |
| DBML·DTO·저장 계약 | Stage 2 Java235건 통과. 전용 H2 구조 저장·변환·회사 경계·구형 최소 DDL fixture 포함 |
| 서비스·실제 트랜잭션 | Stage 3 Java253건 통과. 실제 Taxon 서비스 proxy/JPA22건으로 커밋·다단계 실패 rollback·초기화 거부 확인 |
| REST·GraphQL | Stage 4 Java50건 통과. Taxon schema11·Board schema9·각 REST HTTP6·controller17·REST 거부1 |
| WebUI·산출물 | Stage 4 Node16건·정적 검사14건 통과. infos/UI 압축·min.js 문법·map 소스 포함 확인 |
| 최종 CMS 회귀·전환 fixture | Stage 5 Java267/267 통과. Taxon 전환/복구10·Taxon 트랜잭션22·Board 트랜잭션12·서비스136·JPA66·CMM21 |
| HrGroup | Stage 5 총19건 중7통과/12실패. Stage 1 실패 메서드12건과 정확히 일치하며 범위 밖 수정 없음 |
| 실제 화면 | 사용자 제공 로그인·새 데이터 쓰기 승인 후 Tree/리비전 매핑 검수 통과. 아래 범위로 한정 |

- 실제 rollback 증거는 형제 UPDATE2건·대상·앞선 자손 flush 이후 후속 실패와 독립 트랜잭션 재조회다. DB rollback을 이미 호출된 이벤트의 취소로 해석하지 않았다.
- 전환 fixture는 구형 최소 테이블→컬럼 추가→전체 검증/부모 우선 계산→실제 저장→독립 연결 재조회, 쓰기 실패 rollback, after-image 일치 시 before-image 복구 및 후속 순서/감사 쓰기 감지 거부를 검증한다. 운영 도구·전체 운영 DDL 복제가 아니다.
- 새 Gradle 선택은 dry-run으로 생성 테스트 미포함을 확인했고 root test/build·GenTest를 실행하지 않았다. 기존 JPA 삭제 fixture는 실제 metadata URL이 전용 메모리 DB인지 먼저 확인한다.
- 마지막 코드 그래프 갱신은 66,836 nodes·123,171 edges·5,557 communities다. 추출 경고225건과 HTML 크기 제한 생략은 기능 테스트와 구분한다.

## 5. 실화면·보존 데이터

- 환경: `http://localhost:8021/adm`, 회사 `corpcompany0001`, Taxon 감사 사용자 `sysuseroid`.
- 승인: **새 #85 데이터 생성·수정 후 보존**, **Stage 4 커밋을 포함한 현재 소스로 빌드·기동 완료**. 서버 버전은 사용자 확인에 근거하며 `/actuator/info`가 HTML을 반환해 SHA를 독립 확인하지 못했다.
- 실제 Add/Move parent/재정렬/Edit 폼으로 A/B/C/D를 생성·이동·편집했다. C와 D의 경로가 A에서 B 아래로 갱신되고, root 재정렬 B0/A1 및 전체 재진입 후 B→C→D→A 표시·슬러그 path/depth/children을 확인했다.
- 실제 콘텐츠 Add/Edit로 r1/r2를 생성하고 복합 화면에서 같은 C를 각각 연결했다. r1만 순서7로 바꿔도 r2는0, r1만 해제하면 r1 빈 목록/r2 유지였다. r1 재연결 및 전체 재진입 후 두 매핑을 새 조회로 확인했다.

| 보존 데이터 | OID | 최종 상태 |
| --- | --- | --- |
| Taxon A | `NOW01M5YC2VR9E1MBNBBAM49KZ5RP` | root, 순서1, 깊이0 |
| Taxon B | `NOW01M5YC35AFEPQRVAY5J1YZCYHQ` | root, 순서0, 깊이0 |
| Taxon C | `NOW01M5YC3G75EC4R0CY7VWF63JEG` | B 자식, 순서0, 깊이1, 이름 편집 |
| Taxon D | `NOW01M5YC3TA0F0MSMKP57BZQF8F5` | C 자식, 순서0, 깊이2 |
| 콘텐츠 | `NOW01M5YC6MM1FH98J4GERHN99R8H` | DRAFT, draft=r2, 미발행 |
| r1 | `NOW01M5YC6MM1FH98J4WFM6K3VM2N` | versionNo1 |
| r2 | `NOW01M5YC74A0EPZRP5863Y66PZME` | versionNo2 |
| r1 최종 매핑 | `NOW01M5YC9W4EFBNV4GB6CP4BVJAX` | C 연결, 순서0 |
| r2 매핑 | `NOW01M5YC89WJF5TB51AXHR3MWXQR` | C 연결, 순서0 |

새 검수 데이터만 변경했다. r1의 최초 검수 연결은 승인된 unlink 시나리오 후 새 매핑으로 재연결했다. 기존 업무/#87 데이터·서버 기동/재시작·배포·운영 DDL·기존 데이터 보정·검수 데이터 일괄 정리는 수행하지 않았다. 상세 키·관찰·임시 스크린샷 경로는 Stage 5 보고서를 따른다.

## 6. 잔여 한계와 운영 전환 경계

1. **#86 REST 다중 요청 원자성:** 미해결이며 구조 쓰기를 계속 fail-closed한다. 실제 JPA 트랜잭션이나 HTTP 단건 성공을 REST 분산 원자성 증거로 확대하지 않는다.
2. **HrGroup 기존12/19 실패:** 남아 있으며 전체 저장소 회귀 성공이 아니다.
3. **동시성·이벤트:** root 형제 집합을 포함한 모든 동시 구조 쓰기의 직렬화, 동시 slug 유일성, commit-after 이벤트 전달은 미보장이다. 부모 변경 edit의 후속 실패는 DB를 rollback해도 이미 호출한 move 이벤트가 남을 수 있다.
4. **운영 데이터 전환:** 실제 DB 엔진·버전·DDL 호환성·일괄 이관/복구는 미검증·미실행이다. 쓰기 중단·snapshot/before-image·계획 검증·후속 쓰기 대조·구버전 복귀 절차를 별도 승인 후 적용해야 한다. H2 리허설 성공을 운영 적용 승인으로 사용하지 않는다.
5. **실화면 한계:** 단일 로그인 회사·새 데이터만 사용했다. 타회사 실제 계정, 깊이/경로 상한, 오류·rollback, 명시 빈 부모 edit→root와 신규 앞 형제 지정은 전부 브라우저에서 재실행하지 않았으며 관련 Java 증거를 사용한다. 서버 SHA는 사용자 확인과 독립 증거를 구분한다.
6. **ContentTaxon 감사 관찰:** 실제 connect/reorder 응답의 insertUser/updateUser가 null이었다. 이번 제품 변경 범위 밖 관찰이며 원인·기존 결함 여부를 새로 진단/수정하지 않았다. Taxon mutation의 감사 강제 성공과 혼동하지 않는다.
7. **기존 데이터·성능:** 미초기화/고아 row가 있는 회사는 구조 쓰기가 막힐 수 있다. 자동 보정은 없으며 전체 회사 검사 비용·운영 규모 성능은 별도 검증이 필요하다.

## 7. 최종 승인·후속 경계

- 위 성과·보존 데이터·잔여 실패·미검증 범위를 포함한 **최종 결과와 본 보고서·최종 계획/할일 갱신 커밋을 승인받았다.** 승인된 문서3건만 타스크 브랜치에서 커밋한다.
- 이슈 종료·merge/push·계획서 보관 이동·검수 데이터 삭제는 승인에 포함되지 않으며 수행하지 않는다. 이슈는 열린 상태로 유지하고 후속 지시를 따른다.
