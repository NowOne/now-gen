# Board 공통 Tree 전환 Stage 5 검증보고서

## 1. 상태·승인 경계

- 이슈 #87 / `V1.0.0`(`m100`), 브랜치 `local/task87`
- Stage 4 결과·커밋·Stage 5 착수 승인 후 Stage 4를 `b9e566a3b`로 커밋했다.
- 자동 회귀·격리 데이터 fixture 점검 후, 작업지시자가 `http://localhost:8021/adm`을 제공하고 `로그인 했어. 쓰기 허용.`으로 실화면 쓰기 검수를 승인했다. 아래 §7에 실제 브라우저 검수 결과를 추가했다. **Stage 5 결과 검토 대기이며 전체 회귀 통과를 주장하지 않는다.**
- 최초 접속은 502였으나 작업지시자의 로그인 후 정상 접속했다. 기존 로그인 세션을 사용했고 비밀번호를 수집하지 않았다. 새 테스트 게시판·콘텐츠만 변경했으며 서버 시작/재시작·배포·기존 업무 데이터 변경은 하지 않았다.
- 제품 소스·DBML·의존성 변경 없음. 테스트 1개와 단계 보고·계획 이력·todos만 변경하며 커밋은 별도 승인 대상이다. scratch 자료는 보존한다.
- 실화면 결과 제시 후 작업지시자의 `승인`으로 Stage 5 결과·커밋 및 최종 보고서 작성이 승인되었다. 본 단계 변경을 커밋한 뒤 최종 보고서를 작성하며, 최종 보고서 커밋·merge·push·이슈 종료는 별도 승인 대상이다.

## 2. 검증 책임과 증거 범위

모든 판단의 담당자는 현재 작업 세션이다. 다음 최소 경계를 사용했고, 관련 제품 코드가 바뀌지 않은 Stage 2~4 증거를 반복 실행으로 부풀리지 않았다.

| 검증 주장 | 증거 | 판정·한계 |
| --- | --- | --- |
| 기존 공통 경로가 새 helper를 자동 사용하지 않음 | Stage 2 기준 공통 diff + 전체 Java 사용처 검색 | 기존 메서드는 그대로이고 helper 3개만 추가. 새 경로 호출은 Board에 한정 |
| Taxon/콘텐츠-분류/API 계약 보존 | 해당 서비스·controller 테스트 72건 | 통과. 실화면/DB 통합 증거는 아님 |
| HrGroup 기존 계약 회귀 | Service/Lifecycle 테스트 19건 | 12건 실패, Stage 3 baseline 비교와 동일한 실패 이름·위치. 전체 통과 아님 |
| 나머지 공통 상속자 소스 호환 | CorpGroup/ShareGroup/AmResource/FlmFileFolder 구현 모듈 compileJava | 성공(UP-TO-DATE 재사용). 업무 동작 회귀 통과로 확대하지 않음 |
| 데이터 이상 판정의 재현 가능성 | 테스트 전용 Row fixture 8건 | 통과. 운영 DB 감사 도구가 아니며 실제 데이터가 정상이라는 증거 아님 |
| 실제 Tree/콘텐츠-게시판 복합 화면 | 로그인 브라우저에서 생성·수정·이동·재정렬·상태·연결/해제·대표 지정 및 전체 페이지 재진입 | §7 시나리오 통과. 단일 회사·테스트 데이터 범위이며 DB 직접 조사·타회사 실검수는 아님 |

## 3. 공통 사용처 조사

`graphify query "AbstractTreeService" --budget 1600` 후 Java 소스를 검색했다. `git diff 0b3af1140..HEAD -- now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java`에서 변경이 다음 세 helper 추가뿐임을 확인했다.

```java
protected D getLastChild(String compOid, String parentOid);
protected long nextSortOrder(String compOid, String parentOid);
protected D prepareTreePosition(D dto, D parentDTO, long sortOrder);
```

- 실제 상속자: Board, HrGroup, CorpGroup, ShareGroup, AmResource, FlmFileFolder.
- 새 `nextSortOrder(compOid, parentOid)` 및 `prepareTreePosition(...)` 호출은 Board에 한정된다. 회사 범위 `getLastChild`는 새 nextSortOrder 내부에서 호출한다.
- 기존 한 인자 overload와 add/edit/changeParentOrder 등 기존 공통 경로는 수정되지 않았다. 공통 Repository/REST 기반 자체도 #87에서 수정하지 않았다.
- Taxon은 `AbstractCmService` 기반이며 공통 Tree 상속자가 아니다. 다만 CMS Tree 화면 연결부를 공유하므로 Taxon·콘텐츠-분류·GraphQL 경계를 직접 회귀 검증했다.
- CorpGroup 등에는 새 호출 경로가 없어 추가 업무 테스트 수정·실행 대신 소스 호환 확인으로 범위를 제한했다. 해당 도메인의 모든 동작이 검증되었다는 뜻은 아니다.

## 4. 실행 결과

| 대상 | 실행 | 실패 | 오류/스킵 |
| --- | ---: | ---: | --- |
| DefaultCmsTaxonServiceTest | 34 | 0 | 0/0 |
| DefaultCmsContentTaxonServiceTest | 21 | 0 | 0/0 |
| CmsTaxonGqlControllerTest | 17 | 0 | 0/0 |
| CmsBoardDataAuditFixtureTest | 8 | 0 | 0/0 |
| DefaultHrGroupServiceTest | 12 | 8 | 0/0 |
| DefaultHrGroupLifecyclePolicyTest | 7 | 4 | 0/0 |
| 합계 | **99** | **12** | **0/0** |

독립 CMS 대상 80건은 통과했다. HrGroup 7건 통과·12건 실패를 포함한 전체 99건 중 87건 통과이며, **전체 회귀 성공으로 표시하지 않는다.** XML timestamp 기준 Taxon/HrGroup은 2026-10-27 13:46 KST, fixture는 13:48 KST다.

```bash
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentTaxonServiceTest :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsTaxonGqlControllerTest :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest --continue --console=plain

./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsBoardDataAuditFixtureTest :now-corp:now-corp-service-default:compileJava :now-share:now-share-service-default:compileJava :now-am:now-am-service-default:compileJava :now-flm:now-flm-service-default:compileJava --console=plain
```

- 첫 명령은 HrGroup 실패로 `BUILD FAILED`, 두 번째 명령은 `BUILD SUCCESSFUL`이다.
- HrGroup 실패는 primitive matcher null 언박싱, 후속 Mockito 오류 및 상태 정책 기대값 실패 등 Stage 3 §5.2와 동일하다. Stage 5에서 baseline 대체 컴파일을 반복하지 않았으며 제품/테스트를 임의로 고치지 않았다.
- Stage 2 JPA/깊이 변환, Stage 3 Board 정책·트랜잭션, Stage 4 REST/schema/Node 증거는 각각 단계 보고서를 참조한다. 이번 테스트 실행으로 일부 모듈의 XML이 다른 선택 집합으로 교체되므로 보고서에 기록한 이전 결과와 구분한다.

## 5. 격리 데이터 fixture

파일: `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/util/CmsBoardDataAuditFixtureTest.java`

- DB에 접속하지 않고 테스트 내부 raw Row로 점검 판정을 재현한다. Entity/DTO 변환 전에 BIGINT 깊이 범위 문제를 표현하도록 Long을 사용했다.
- 정상 루트/자식 경로, 공백 루트, 부모 누락, 자기·다중 노드 순환, 부모 회사 불일치, 부모 링크와 다른 경로, null/Integer 초과 깊이, 실제 깊이 9, 순서 동률을 확인했다.
- 순환은 방문 집합으로 종료하며, 부모 링크를 기준으로 기대 경로·깊이를 계산한다. 저장 경로끼리 일치한다고 정상으로 판정하지 않는다.
- 공백 부모는 비표준 입력으로 보고하지만 fixture 자체는 수정하지 않는다. 순서 동률은 검토 경고이며 자동 재번호화하지 않는다. `sortOrder→insertTime→oid`의 결정적 fallback도 확인했다.
- 테스트 전용 검사이며 중복 OID·전체 DB 제약·모든 감사 필드·운영 데이터 상태를 포괄하지 않는다. 기존 제품의 허용/거부 동작 검증과 구분한다.

## 6. 실데이터 점검·보정 절차 (미실행)

### 6.1 대상·사전 통제

1. 작업지시자가 DB 환경·회사 범위·조회 권한과 개인정보 보관 위치를 지정한다. 이 보고서는 운영 DB 접근 승인을 대신하지 않는다.
2. 회사별 전체 Board 원본과 관련 콘텐츠-게시판 매핑을 일관된 읽기 snapshot으로 추출한다. 부모 부재는 회사 내 자식 목록 일부만으로 판단하지 않고 전체 부모 존재·회사 값을 대조한다.
3. 변환 Adapter 전에 raw `oid, comp_oid, parent_oid, full_path, node_depth, sort_order, insert_time`을 확인한다. DTO 변환의 범위 검증 예외 때문에 이상 row가 보고에서 누락되지 않게 한다. 실행 SQL·row 수·snapshot 식별자·checksum을 기록한다.
4. 보정 전에 승인된 백업 및 실제 복구 가능성을 확인한다. Board 구조·상태·기본값·운영자·감사 필드와 매핑 모두 복원 가능해야 한다.

### 6.2 판정·수동 결정

| 항목 | 점검 기준·대응 |
| --- | --- |
| 루트/부모 | DB 루트는 null. 빈 문자열·공백·주변 공백을 후보로 보고. 부모 누락·자기 참조·순환은 자동 루트 승격하지 않음 |
| 회사 | 부모의 회사가 자식 회사와 같아야 함. 회사 이동으로 자동 해결하지 않고 소유 관계 결정을 요청 |
| 경로 | 부모 링크로 계산한 `/root/.../self`와 원본을 대조. 최대 500자·빈 세그먼트·후행 `/`·접두어 세그먼트 경계 확인 |
| 깊이 | null·음수·Integer 범위 초과·최대 8 위반·부모 링크 계산값 불일치 보고. 임의 절삭/0 보정 금지 |
| 순서 | null·음수·최댓값 및 회사+부모 내 동률을 보고. 동률은 현재 결정적 정렬로 조회 가능하므로 무조건 결함/재번호화 대상으로 간주하지 않음 |
| 업무 보존 | 기본 게시판·상태·운영자·slug와 콘텐츠 연결·대표 지정 전후 비교. 구조 보정을 이유로 변경하지 않음 |

### 6.3 승인 후 실행할 순서·검증·복구

1. 이상 목록·부모 선택·루트 정규화·회사 관계 등 업무 결정을 먼저 승인받는다. 변경 row의 before/after와 자손 영향 전체를 사전 제시한다.
2. 승인된 점검용 복제 DB에서 부모 관계를 먼저 확정한 뒤 루트부터 경로/깊이를 계산한다. 회사·순환·경로/깊이 상한을 다시 검증한다. 순서 재작성은 별도 필요성·승인을 받는다.
3. 실제 보정은 서버 측 단일 DB 트랜잭션과 승인된 유지보수/동시 쓰기 통제 하에 수행한다. REST 여러 요청으로 전체 원자성을 가정하지 않는다. 백업값과 현재값이 다르면 덮어쓰지 않고 중단한다.
4. fresh transaction 재조회로 부모 null·전체 자손 경로/깊이·row 수·업무 필드·매핑·조회 순서를 대조한다. 실패 시 커밋 전 전체 rollback한다.
5. 커밋 이후 문제는 임의 역산 대신 승인된 before-image/백업을 사용한다. 이후 정상 사용자 변경과 충돌하는 row는 자동 복원하지 않으며 별도 복구 결정을 받는다. 복구 후 같은 검증을 반복한다.

**기존 데이터의 raw DB 감사·보정·백업·복구는 모두 미실행이다.** §7의 새 테스트 데이터 API 조회/화면 쓰기는 이 운영 데이터 점검·보정과 구분한다.

## 7. 실화면 검수 결과

### 7.1 환경·범위

- 사용자 제공 URL: `http://localhost:8021/adm`
- 경로: `/adm/cms-board`, `/adm/cms-content`, `/adm/cms-content-board`
- 로그인 회사 `corpcompany0001`(나우원), 감사 사용자 `sysuseroid`. 작업지시자가 로그인한 기존 브라우저 세션을 사용했다.
- 배포 중인 정확한 Git SHA는 확인하지 않았다. 재정렬 버튼·operation과 실제 응답을 확인했지만 실행 중 바이너리를 현재 HEAD와 동일하다고 단정하지 않는다.
- 브라우저 도구로 실제 페이지 이동·버튼/폼을 조작했다. 접근성 ref와 DOM에서 관찰한 요소를 사용했으며 저장은 기존 폼 submit·GraphQL 전송 경로를 통과했다. 일부 결과 검증은 화면 Details와 기존 `CmsPage.request('listCmsBoard', {}, 'CmsBoard')` 읽기로 보강했다.
- DB 직접 SELECT/UPDATE는 하지 않았다. 저장 후 새 API 조회·전체 페이지 재진입으로 결과 유지를 확인했으며 실제 DB 파일/트랜잭션 로그까지 독립 검사한 것은 아니다.

### 7.2 통과 시나리오

| 시나리오 | 실제 결과 |
| --- | --- |
| 초기화·루트 A 추가 | Tree 표시·Details 재조회에서 회사 강제, parent null, depth 0, `/oid`, sortOrder 0, 로그인 감사 사용자 확인 |
| A 아래 자식 추가 | parent=A, depth 1, `/A/child`, sortOrder 0 확인 |
| 루트 B 추가 | 서버가 다음 루트 순서 1을 계산. 일반 폼에는 sortOrder 입력이 없음 |
| 자식 A→B 부모 이동 | 새 Details API 조회에서 parent=B, depth 1, `/B/child` 확인 |
| 자식 루트 복귀 | 부모 입력을 비우고 저장. 이후 Details에서 parent null, depth 0, `/child` 확인 |
| 앞 형제 B 뒤 재정렬 | 부모는 루트, preOid=B. 표시 순서 A→B→child를 assertion으로 확인 |
| 첫 위치 재정렬 | 부모·앞 형제 모두 공백 입력. child→A→B 순서 확인 |
| 전체 페이지 재진입 | 첫 위치 순서와 root parent null·depth 0·path·sortOrder 0 유지 확인 |
| 재정렬로 부모 변경 | child를 A 아래 첫 위치로 이동. 최종 재조회에서 parent=A, depth 1, `/A/child` 확인 |
| 상태 비전파 | A disable 후 Details에서 A=DISABLED, child=ENABLED 확인. 이어 A enable 후 ENABLED 복원 |
| 기본 게시판 지정·해제 | 읽기 목록에서 기본 게시판이 없고 대상이 테스트 데이터뿐임을 확인 후 B 지정. Y가 B 한 건임을 확인. B edit로 N 복원 |
| 일반 수정 저장 | B 설명 수정과 기본값 N 저장. 전체 페이지 재진입 후 설명·기본값·구조 값 유지 확인 |
| 복합 화면 선택·연결 | 새 초안 콘텐츠 선택, 자식 Board 클릭, Connect selected. 해당 콘텐츠/Board 매핑이 화면에 표시됨 |
| 대표 지정·재진입 | 매핑 Set primary→Save 후 Yes 확인. 전체 페이지 재진입하고 콘텐츠를 다시 선택해 Yes 유지 assertion 통과 |
| 연결 해제·재진입 | Unlink→Save 후 빈 매핑 목록 확인. 전체 페이지 재진입·동일 콘텐츠 재선택 후에도 매핑 없음 assertion 통과 |

### 7.3 중간 오류와 재검증

1. 추가 후 명시적으로 Tree 노드를 클릭하기 전 Details는 `Select an item first.`를 표시했다. 노드를 클릭한 뒤 정상 조회했다. 자동 선택을 성공 근거로 삼지 않았다.
2. 이동 폼의 기존 parentOid를 브라우저 fill 도구로 바꿀 때 문자열이 덧붙어 잘못된 50자 OID가 전송되었다. 캡처된 `moveCmsBoard` 요청과 `DATA_NOT_FOUND(parentOid)` 응답으로 잘못된 입력을 확인했다. 입력 DOM 값을 정확한 B OID로 치환·검증하고 기존 form submit을 재실행하자 성공했다. 제품 결함으로 분류하지 않으며 입력 검증 없이 fill 성공만 믿지 않았다.
3. 오류 폼이 열린 상태에서 배경 Details를 JavaScript로 누른 시도는 성공 증거에서 제외했다. 모달을 닫은 후 새 Details 요청으로 이동 결과를 확인했다.

### 7.4 남긴 테스트 데이터

| 구분 | 식별자 | 최종 상태 |
| --- | --- | --- |
| 루트 A | `NOW01M5XVCZTRE6EVGK2GGCQD6RR7` / `T87_UI_ROOT_A` | 루트·ENABLED·default N·sortOrder 1 |
| 루트 B | `NOW01M5XVFTFJFEF8ZGV9EFRJXNPN` / `T87_UI_ROOT_B` | 루트·ENABLED·default N·sortOrder 2, 설명 수정 확인 |
| 자식 | `NOW01M5XVEX3SEW3SB8BPH9XTV8WB` / `T87_UI_CHILD` | A 아래·depth 1·sortOrder 0·ENABLED·default N |
| 콘텐츠 | `NOW01M5XVQRN9F8XSGFJQ53AG39JM` / `T87 UI 검수 콘텐츠` | POST·DRAFT, 테스트 본문, 연결 해제 상태 |
| 최초 리비전 | `NOW01M5XVQRNAEJ48K82PGSHQDZ6J` | 테스트 콘텐츠 생성 시 자동 생성 |

- 콘텐츠-게시판 연결은 해제했으며 기본 게시판은 없는 상태로 복원했다. 검토 재현을 위해 새 테스트 게시판 3개·콘텐츠 1개를 남겼다. 물리 삭제·연쇄 정리는 수행하지 않았다.
- 타회사 계정 전환·타회사 실제 데이터 조작, 동시성, 브라우저에서 최대 깊이/경로 길이 한계 재시험은 하지 않았다. 자동화 증거와 구분하며 이 성공을 모든 권한/데이터/동작의 보장으로 확대하지 않는다.

## 8. 변경·미보장·다음 승인

- 신규 테스트 외 제품 코드 변경 없음. 별도 의존성·생성 테스트·서버 실행·배포·push·merge·이슈 종료 없음.
- `git diff --check`와 신규 테스트/보고서의 후행 공백·마지막 개행 검사 통과.
- `graphify update .` 완료: 66,428 노드·121,930 엣지·5,548 커뮤니티로 `graph.json`·`GRAPH_REPORT.md` 갱신. 추출 경고 225건이 보고되었으며 크기 제한으로 HTML 생성은 생략되었다. 그래프 유지보수는 기능 검증이나 그래프 전체 정합성 보장이 아니다.
- REST 다중 요청 원자성(#86), 동시성·commit 후 이벤트 전달은 기존 한계를 유지한다.
- 실화면 검수 결과를 포함한 Stage 5 결과 검토·커밋 및 최종 보고서 작성 승인을 요청한다. HrGroup 기존 실패와 §7의 검증 범위 한계를 명시적으로 유지하며 승인 전 최종 보고서로 넘어가지 않는다.
- 본 단계 테스트·문서 커밋도 별도 승인 후 수행한다.
