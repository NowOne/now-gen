# Board 공통 Tree 계약 전환 구현계획서

## 1. 작업 식별과 승인 경계

- 이슈: [#87](https://github.com/NowOne/now-msa/issues/87)
- 마일스톤: GitHub `V1.0.0`, 문서 식별자 `m100`
- 브랜치: `local/task87`
- 승인된 수행계획서: `aiworks/plans/2026_10/task_m100_87.md`
- 수행계획서 제시 후 작업지시자의 `승인`을 받았다. 이번 승인 범위는 수행계획이며, 본 구현계획서 승인이나 Stage 1 결과 승인을 대신하지 않는다.
- 본 구현계획서 제시 후 작업지시자의 별도 `승인`을 받아 Stage 1을 수행했다. 계약 확정·기준 테스트 결과는 `aiworks/working/2026_10/task_m100_87_stage1.md`에 기록했으며, Stage 2는 결과 검토 승인 후 진행한다.
- Stage 1 결과 승인 후 Stage 2를 수행했다. DTO·Repository·JPA 및 필수 구현체 동기화 결과는 `aiworks/working/2026_10/task_m100_87_stage2.md`에서 검토한다. Stage 3은 별도 승인 전 진행하지 않는다.
- Stage 2 결과·Stage 1/2 단계별 커밋·Stage 3 착수를 승인받아 `b35c0d8b2`, `0b3af1140`으로 커밋했다. Stage 3 결과는 `aiworks/working/2026_10/task_m100_87_stage3.md`에서 검토하며, 해당 단계 커밋 및 Stage 4 착수는 별도 승인을 받는다.
- 이후 Stage 4 착수·ModelMapper 추가와 별도 `Stage 3 커밋 승인`을 받아 Stage 3을 `ed0df26fe`로 커밋했다. REST 왕복 테스트를 위한 CMS 서버의 테스트 전용 persistence-rest 모듈 연결도 승인받았다. Stage 4 결과는 `aiworks/working/2026_10/task_m100_87_stage4.md`에서 검토하며, Stage 4 커밋·Stage 5 착수는 별도 승인 대상이다.
- 커밋은 별도 승인 후 수행하며 merge·push·이슈 종료를 자동 실행하지 않는다.
- Stage 4 보고서와 그래프 완료 결과 제시 후 `승인`을 받아 Stage 4 결과·커밋 및 Stage 5 착수가 승인되었다. Stage 5 결과·커밋과 최종 보고서는 별도 검토·승인 대상이다.
- Stage 4 커밋은 `b9e566a3b`. Stage 5 자동 회귀·격리 fixture 결과와 실데이터 점검/복구 절차는 `aiworks/working/2026_10/task_m100_87_stage5.md`에 기록한다. 실화면 환경 질문에 답변이 없어 해당 검수는 미실시이며 Stage 5 전체 완료로 판정하지 않는다.
- 이후 작업지시자가 `http://localhost:8021/adm`과 로그인 세션을 제공하고 쓰기를 승인하여, 새 테스트 데이터로 실제 Tree·콘텐츠-게시판 복합 화면을 검수했다. 결과·잔여 한계·생성 데이터는 Stage 5 보고서 §7에 기록했다. Stage 5 결과·커밋 및 최종 보고서 작성 승인 대기다.
- 실화면 결과를 포함한 Stage 5 보고 후 `승인`으로 Stage 5 결과·커밋 및 최종 보고서 작성이 승인되었다. 최종 보고서 자체의 결과 승인·커밋은 별도로 요청한다.
- Stage 5를 `3edf209e7`로 커밋했다. 최종 결과보고서는 `aiworks/report/2026_10/task_m100_87_report.md`에 작성했으며, 최종 결과·문서 커밋 승인 대기다. merge·push·이슈 종료는 수행하지 않았다.
- 이후 `승인 및 이슈 종료.`로 최종 결과·문서 커밋·이슈 종료를 승인받았다. GitHub #87을 completed로 종료하고 잔여 한계·미merge/미push 상태를 코멘트로 기록했다. 최종 문서는 승인 범위로 커밋하며 merge·push는 수행하지 않는다.

Stage 1에서 확정한 정확한 공통 helper·Board Repository·재정렬 서비스 서명과 이벤트 보존 기준은 위 단계 보고서 §5를 따른다. 회사 문맥 없는 기존 Tree 쓰기와 공통 상태 전파 명령은 Board에 자동 적용하지 않는다.

## 2. 구현 원칙과 목표 계약

### 2.1 데이터 모델과 타입

1. `docs/db/dbml/cms.dbml`의 기존 Board 스키마를 유지한다. 신규 컬럼·타입 변경·GenTest 재실행은 계획하지 않는다.
2. `CmsBoard.DTO/Input`을 `CmmTree.DTO/Input` 기반으로 변경하고 중복 Tree 필드를 제거한다. 공통 `nodeDepth`는 `Integer`, Entity/DB 저장값은 기존 `Long`/`BIGINT`를 유지한다.
3. Entity→DTO는 명시적 범위 검사 후 변환한다. null은 null로 보존하고, 음수·범위 초과·업무 최대 깊이 위반을 숨기거나 임의로 0으로 보정하지 않는다. 쓰기 시에는 서버가 계산한 유효한 깊이를 저장한다.
4. GraphQL의 기존 `nodeDepth` scalar 계약을 보존한다. Java 필드 타입 변경으로 자동 호환된다고 가정하지 않고 실제 schema 기반 입력·응답 테스트로 확인한다. 필요하면 경계 변환으로 대응하며 scalar 변경이 불가피하면 먼저 보고한다.
5. `fullPath`와 `nodeDepth`는 서버 소유 구조 값이다. 일반 수정 요청의 임의 값을 저장하지 않는다.
6. 상속으로 생기는 `useYn`을 별도 DB 컬럼이나 별도 상태 원본으로 취급하지 않는다. 읽기에서는 `itemStatus` 기준 파생 표현을 검토하고, 입력에서 기존 `enable/disable` 정책을 우회할 수 없게 한다. 기존 GraphQL 입력에 `useYn`을 자동 추가하지 않는다.

### 2.2 트리 표현·그룹·정렬

| 항목 | 목표 계약 |
| --- | --- |
| 루트 | 입력 null·빈 문자열·공백을 null로 정규화하며 DB에는 null 저장 |
| 경로 | `/rootOid/childOid`, 후행 `/`와 빈 세그먼트 금지, 최대 500자 |
| 깊이 | 루트 0, 최대 8 (`CmsConst.BoardTree.MAX_DEPTH`) |
| 자손 판정 | 경로 세그먼트 경계를 포함하여 `/a`와 `/ab`를 구분 |
| 형제 그룹 | `compOid + parentOid`. 현행처럼 `boardType`별로 분리하지 않음 |
| 조회 정렬 | `sortOrder ASC`, `insertTime ASC`, `oid ASC`의 결정적 순서 유지 |
| 신규 추가 | 동일 회사·동일 부모의 마지막 순서 다음에 배치. 비어 있으면 0 |
| 구조 이동 | 기존 `move(compOid, oid, parentOid)` 유지. 순서 변경 전용 계약과 같은 검증·저장 경로 사용 |
| 재정렬 | `preOid=null`이면 첫 위치, 지정하면 같은 회사·같은 부모의 앞 형제 바로 다음 |
| 순서 공백 | 연속 번호 재작성 자체는 요구하지 않음. 중복/동률의 결과 순서는 결정적이어야 함 |

공통 서비스의 무회사 `getLastChild(parentOid)`와 공통 Repository의 무회사 `plusChildSortOrder(parentOid, ...)`를 Board의 루트 집합 변경에 사용하지 않는다.

### 2.3 회사 범위와 공통 기반 확장

- 로그인 회사의 변경 권한 검증은 GraphQL 진입점에서 수행하고, 서비스에서는 요청 회사와 대상·부모·앞 형제의 회사 일치를 검증한다. 단건 `get(oid)` 시그니처의 일괄 변경은 하지 않는다.
- Board Repository에는 필요한 회사 범위 집합 계약을 명시적으로 추가한다. 후보는 마지막 형제 조회, 형제 순서 증가, 자손 경로 갱신이다. 기존 회사 범위 조회를 재사용할 수 있으면 중복 계약을 만들지 않는다.
- `AbstractTreeService`에는 회사 범위 또는 이동 대상 DTO를 명시적으로 전달하는 후방 호환 helper/overload를 우선 검토한다. 기존 HrGroup 경로의 기본 동작은 유지한다.
- 회사 문맥을 서비스 인스턴스의 가변 필드·ThreadLocal에 저장하지 않는다. 단건 조회 후 회사 식별자를 추론할 수 없는 루트 연산은 명시적으로 회사 인자를 받아야 한다.
- 실제 공통 API의 최소 서명과 override 지점은 Stage 1 비교표에서 확정한다. 기존 계약을 깨거나 공통 Tree 전체 재설계가 필요하면 Stage 2로 넘어가지 않고 계획 변경 승인을 받는다.
- #85의 로컬 이슈·계획·현행 공통 소스를 확인하고, 공통 확장은 #87 보고서에 정확한 시그니처와 기본 동작으로 남겨 후속 재사용 기준으로 삼는다. 다른 타스크 브랜치의 변경을 임의로 가져오지 않는다.

### 2.4 상태·업무 정책과 이벤트

- 기존 Board `enable/disable`은 자기 게시판의 `itemStatus`만 변경한다. 자손 비활성화나 조상 비활성 시 활성화 금지를 새로 도입하지 않는다.
- `AbstractTreeService` 상속 때문에 구현해야 하는 `changeUseYn`을 기존 비전파 동작으로 조용히 대체하지 않는다. 공통 서비스 계약은 전파를 명시하므로 Board에서는 미지원임을 명시적으로 거부하고 GraphQL/UI에 새로 노출하지 않는 방안을 우선한다. 이 선택과 실제 호출처 유무를 Stage 1에서 확인한다. 기존 사용처가 있으면 정책 승인을 먼저 받는다.
- 운영자·slug·기본 게시판 지정/해제·콘텐츠 연결·대표 지정·상태/삭제 및 이벤트·감사 필드를 보존한다.
- 형제 재정렬은 신규 업무 계약이므로 발행 이벤트 종류·횟수를 Stage 1에서 명시한다. 기존 add/edit/move의 이벤트를 상속 helper 때문에 중복 발행하거나 삭제하지 않는다.
- 회사별 기본 게시판 단일성의 기존 동시성 한계는 기록한다. 새 보장이나 DB 제약 도입은 별도 설계·승인 없이 포함하지 않는다.

### 2.5 JPA와 REST의 증거 경계

- JPA 직접 경로에서는 공개 서비스 메서드의 DB 트랜잭션 안에서 대상과 자손을 갱신한다. 자손 유효성 검사 실패도 전체 롤백되어야 한다.
- 루트 이동은 전용 구조 갱신 또는 명시적 null 반영을 사용해 DB의 `parentOid`를 실제 null로 만든다. 일반 부분 수정에서 필드 누락과 null 초기화를 혼동하지 않는다.
- REST 변경은 Tree 인터페이스·필드·단일 호출의 인자/응답 정합화다. #86의 원자적 업무 명령을 구현하지 않는다.
- 공통 REST `lockByOid`는 현재 no-op이고 `getForUpdate`의 서버 트랜잭션은 응답 이후 유지되지 않는다. 이를 숨기거나 JPA 결과를 REST 안전성 근거로 사용하지 않는다.
- 회사 없는 루트 순서 갱신 요청을 새 화면에서 호출하지 않는다. 추가 REST 메서드는 회사 값을 전송하고 서버에서 검증하도록 한다.
- `CmsBoardRestRepository.existsBySlug/countDefault`는 현재 DTO 응답을 읽지만 서버는 Boolean/Long을 반환한다. Board 정책 보존을 위한 왕복 검증에서 해당 경계도 확인하고, 응답 타입만 맞추는 국소 수정은 Stage 4에 포함한다.

## 3. 단계별 구현·검증 계획

### Stage 1 — 계약 확정과 기준 증거 확보

**작업**

- Board와 HrGroup의 DTO/Input, Entity, Repository, JPA, Service, REST, GraphQL, Tree UI 호출 흐름을 표로 비교한다.
- §2의 공통 helper/overload, 회사 범위 Repository 메서드, 미지원 상태 API, GraphQL 재정렬 operation의 최소 서명을 확정한다.
- 기존 `move`와 새 순서 변경에서 이벤트·상태·감사 필드·기본 게시판 처리 기준을 명시한다.
- 테스트용 DB 설정 출처와 삭제 부작용을 확인한다. `CmsBoardPersistenceTest`는 `@BeforeEach`에서 3개 테이블의 데이터를 삭제하므로 격리된 인메모리 DB임을 보장하기 전 실행하지 않는다.
- 격리된 DB 설정이 없으면 테스트에 한정된 설정을 추가한다. 외부 DB 접속 설정이 발견되면 실행을 중단한다.
- 아래 기존 대상 테스트를 기준 실행한다. 기존 실패와 변경 후 회귀를 구분한다. 필요하면 기준/재현 테스트를 추가하되 제품 소스 전환은 Stage 2부터 수행한다.

**예정 파일**

- 기존 `DefaultCmsBoardServiceTest`, `CmsBoardPersistenceTest`, `CmsBoardPathTest`, `CmsBoardGqlControllerTest`
- 필요한 경우 `now-cms/now-cms-persistence-jpa/src/test/` 내 격리 설정·테스트 fixture
- `aiworks/working/2026_10/task_m100_87_stage1.md` (계약 비교표·확정 서명·기준 결과 포함)

**완료 게이트**

- DBML 무변경 가능 여부, 최소 공통 변경과 #85 경계, 상태 비전파·루트 null·회사 범위 전략이 확정되었다.
- 테스트 DB가 격리되고 기준 실행 결과와 기존 실패가 기록되었다.
- Stage 1 보고·커밋 범위 제시 후 승인을 받는다. Stage 2는 승인 전 실행하지 않는다.

### Stage 2 — DTO·Repository·JPA Tree 기반 적용

**작업 및 예정 파일**

- `now-cms/now-cms-cmm/.../dto/CmsBoard.java`: 공통 Tree 상속, 중복 필드 제거, Input 변환과 상태 파생 표현 정합화.
- `now-cms/now-cms-persistence/.../CmsBoardRepository.java`: `CmTreeRepository` 적용과 회사 범위 집합 계약.
- `now-cms/now-cms-persistence-jpa/.../entity/CmsBoardEntity.java`: 기존 DB 타입·컬럼·제약 보존 여부 검토. 필요한 변환만 Adapter에서 처리.
- `now-cms/now-cms-persistence-jpa/.../CmsBoardJPAdapterRepository.java`: `AbstractTreeJPAAdapter` 적용, 명시적 깊이 변환·구조 갱신·테이블/쿼리 연결.
- `now-cms/now-cms-persistence-jpa/.../repository/CmsBoardJPARepository.java`: 회사 범위 순서 연산과 null 루트 조건.
- 영향받는 기존 Java 빌더·테스트의 `nodeDepth(Long)` 사용을 `Integer`에 맞추되 저장 스키마는 유지.
- 공통 계약 변경으로 컴파일이 깨지지 않도록 REST 구현체에 필요한 메서드는 같은 단계에 동기화한다. 실제 HTTP 라우팅·왕복 검증은 Stage 4에서 완료한다.

**증거**

- DTO/Input·Entity 왕복의 null/0/8/음수/범위 초과, 필드 보존 테스트.
- 루트 이동 후 flush·영속성 문맥 초기화·재조회로 `parentOid IS NULL` 확인.
- 두 회사의 마지막 순서 조회·순서 증가가 격리되고 다른 회사 row가 바뀌지 않음을 확인.
- DBML의 유일성·길이·저장 타입과 Entity 대응 확인.

**산출물/게이트**: `aiworks/working/2026_10/task_m100_87_stage2.md`, 대상 diff·컴파일·JPA 결과 보고 후 승인.

### Stage 3 — 공통 Tree 서비스 적용과 Board 정책 보존

**작업 및 예정 파일**

- `now-cm/now-cm-service/.../abst/AbstractTreeService.java`: Stage 1에서 승인된 최소 helper/overload만 추가. 기존 기본 경로 보존.
- 필요한 경우 `now-cm/now-cm-repository/.../CmTreeRepository.java`: 공통화가 필요한 최소 계약만 후방 호환 확장.
- `now-cms/now-cms-service/.../CmsBoardService.java`, `now-cms/now-cms-service-default/.../DefaultCmsBoardService.java`: 공통 Tree 서비스 적용, 회사 명시 순서 변경 계약, 기존 move/상태/기본 게시판 계약 유지.
- `CmsBoardPath`와 공통 경로 helper의 역할을 정리한다. 경로 유효성·최대 깊이 검증은 유지하며 무관한 유틸 정리는 하지 않는다.
- 요청 검증 후 순서 갱신·자기 저장·자손 갱신을 같은 DB 트랜잭션에 두고, 이전/신규 부모·앞 형제 검증을 저장 전에 수행한다.

**증거**

- 추가·같은 부모 재정렬·부모 이동·루트 이동, 깊이 8 및 경로 500 경계.
- 자기/자손 이동·타회사 대상/부모/앞 형제·잘못된 앞 형제·비활성 부모 거부.
- 자손 경로 prefix 경계, 자손의 한 건 실패 시 대상·형제·자손 전체 롤백을 서비스+JPA 통합 테스트로 확인.
- 기본 게시판·운영자·slug·콘텐츠 매핑/대표·기존 상태/삭제·이벤트 종류/횟수 회귀.
- 순서 동률·빈 형제 목록·타입이 다른 형제가 함께 있는 경우의 결정적 결과.

**산출물/게이트**: `aiworks/working/2026_10/task_m100_87_stage3.md`, 정책 회귀 및 실제 DB 상태 증거 보고 후 승인.

### Stage 4 — REST·GraphQL·화면 경계 정합화

**작업 및 예정 파일**

- `CmsBoardRestRepository`, `CmsBoardRestRepositoryController`: `AbstractTreeRestRepository` / `AbstractTreeRepositoryRestController` 적용 범위를 맞추고 필요한 회사 범위 Tree 라우트·정확한 응답 타입을 구현한다. 상태 전파 라우트를 상속만으로 자동 노출하지 않는다.
- Board GraphQL service/interface/controller: 기존 CRUD·move·상태·기본 게시판 operation 보존. 재정렬은 승인된 명시적 operation으로 연결하고 현재 로그인 회사로 범위를 강제한다.
- `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.board.graphqls`: 관리자 SSOT 수정. 단일 통합 스키마를 새 SSOT로 만들지 않는다.
- CMS 서버의 현행 schema 배포 방식과 repository 직접 호출 원칙에 따라 필요한 부분만 맞춘다.
- `now-cm/now-cm-webui/.../info/cms/cms.board.gql.query.js`, `cms.board.ui.info.js`, `pagejs/cms/admin.cms.board.js`, 필요한 `ui/cm/cm.cms.js` 연결부: 화면 이동/재정렬이 회사 범위 operation을 사용하도록 한다.
- 콘텐츠-게시판 복합 화면의 선택·연결·해제·대표 지정 흐름은 보존한다.

**증거**

- 실제 HTTP 직렬화/역직렬화를 포함한 REST 요청·응답 테스트로 Tree 필드와 회사·Boolean/Long 응답 보존 확인. 컨트롤러 메서드 직접 호출만으로 왕복 성공 판정 금지.
- schema 기반 GraphQL 테스트로 기존 operation·nodeDepth·회사 강제·타회사 거부 및 재정렬 응답 검증.
- Node 화면 계약 회귀와 수정 JS 문법 검사. 서버 환경이 준비되면 실화면 최소 시나리오도 확인하고 최종 검수는 Stage 5에 기록.
- REST 여러 요청의 원자성은 검증 완료로 표시하지 않는다. #86 미해결 의존성을 보고한다.

**산출물/게이트**: `aiworks/working/2026_10/task_m100_87_stage4.md`, 외부 계약 증거와 미보장 사항 보고 후 승인.

### Stage 5 — 교차 도메인 회귀·데이터 점검 방안·실화면 검수

**작업**

- 변경한 공통 Tree helper/Repository/REST 계약의 모든 사용처를 확인하고 영향 도메인만 회귀 검증한다. 최소 HrGroup·Taxon을 확인하고 영향이 있으면 CorpGroup·ShareGroup·AmResource 등으로 확대한다.
- 격리 fixture로 기존 경로·깊이·루트 빈 문자열·부모 누락·순환·회사 불일치·순서 동률을 점검한다. 데이터 보정이 필요하면 대상/판정/백업/보정 순서/검증/복구 계획을 제시하고 실행은 별도 승인받는다.
- 실제 게시판 Tree에서 초기화, 루트/자식 추가, 저장, 이동, 재정렬, 재조회와 새로고침 후 유지, 기본 게시판·상태를 확인한다.
- 콘텐츠-게시판 복합 화면에서 연결/해제·대표 지정을 확인한다. 서버/계정/환경 부재는 미검증으로 기록하며 기존 화면 검수 결과를 이번 변경 증거로 재사용하지 않는다.
- 코드 수정 후 `graphify update .`를 실행한다. 그래프 생성 변경은 기능 소스와 구분한다.
- 단계 완료보고 및 승인 후 최종 결과보고서·오늘 할 일 상태를 정리한다. 최종 보고서·todos 커밋도 승인 대상이다.

**산출물/게이트**

- `aiworks/working/2026_10/task_m100_87_stage5.md`
- 단계 승인 후 `aiworks/report/2026_10/task_m100_87_report.md`
- 오늘 할 일 갱신, 검증 목록·미검증·REST 제한·미실행 보정 절차 명시
- 커밋 승인 후 타스크 브랜치 상태 확인. merge/push/이슈 종료는 별도 승인 전 수행하지 않음.

## 4. 검증 명령과 실행 안전성

### 4.1 기존 테스트 기준 실행 후보

```bash
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsBoardPathTest
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest
./gradlew :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsBoardGqlControllerTest
node --test scripts/test-cms-page.cjs
```

### 4.2 관련 모듈 컴파일

```bash
./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava :now-cms:now-cms-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava
```

추가 테스트의 정확한 FQCN과 관련 도메인 검증 명령은 생성·확인 후 각 단계 보고서에 실행 결과와 함께 기록한다. 테스트 구현·설정에 따른 프레임워크 동작 조사가 필요하면 공식 최신 문서를 확인한다.

- 루트 `build/test`, `now-cm-gen:test`, 생성 테스트 와일드카드 실행 금지.
- 새 의존성이나 실행 서버 재시작·배포·실데이터 쓰기가 필요하면 대상과 부작용을 제시하고 별도 승인.
- JPA 성공을 REST 원자성, Mock 응답을 DB 저장 성공, JS 정적 검사를 실제 화면 성공의 근거로 확대하지 않음.
- 동일 코드·입력·환경의 기존 통과 증거는 재사용하되, 그 경계가 바뀌면 해당 증거만 다시 실행.

## 5. 검증 책임·커밋·기존 변경 보존

- 검증 책임자는 현재 작업 세션이다. 기능별 증거 담당은 Stage 2 타입/영속성, Stage 3 구조/업무/트랜잭션, Stage 4 외부 계약, Stage 5 영향 회귀/실화면으로 나눈다.
- 테스트 실패 시 해당 주장과 관련된 최소 경계부터 조사하고, unrelated 테스트·코드의 일괄 수정은 하지 않는다.
- 원래부터 수정된 todos 및 미추적 scratch 자료를 보존한다.
- 계획 작성 중 확인된 `aiworks/feedback/blank.md` 삭제와 `aiworks/feedback/task10_m100_example.md` 추가는 사용자 변경으로 보존하며 #87 커밋에 포함하지 않는다. 예시의 승인 범위 구분 원칙만 참고한다.
- 단계 소스와 단계 보고서는 승인된 범위만 명시적으로 stage한다. 미추적 scratch·feedback을 일괄 stage하지 않는다.
- 계획/단계/최종 보고 문서의 승인과 결과 승인, 커밋 승인을 구분해 기록한다. 과거 커밋을 임의로 재작성하거나 사용자 변경을 되돌리지 않는다.
