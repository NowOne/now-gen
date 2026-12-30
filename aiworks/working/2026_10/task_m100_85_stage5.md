# Taxon 공통 Tree 전환 Stage 5 — 격리 리허설·회귀·실화면 결과

## 1. 현재 결과와 승인 경계

- 보고 후 작업지시자의 `승인`으로 Stage 5 결과·커밋 및 최종 결과보고서 작성을 승인받았다. 아래 미커밋·승인 요청 표기는 보고 당시 상태다. 최종 결과·문서 커밋, merge/push, 이슈 종료는 별도 승인 대상이다.

- 이슈 #85 / V1.0.0(`m100`) / `local/task85`.
- Stage 4 결과·커밋 및 Stage 5 착수 승인으로 Stage 4를 **`63653bf31`**에 커밋했다.
- 격리 데이터 전환/복구 리허설 **10/10**, 관련 CMS 회귀를 포함한 이번 단계 선택 Java **267/267** 통과.
- HrGroup은 **7통과/12실패(총19)**로 Stage 1의 실패 메서드12건과 정확히 일치한다. HrGroup·공통 Tree 제품 코드는 수정하지 않았다.
- 아래 실화면 승인 이후 **Tree 저장·재진입 및 선택 리비전 매핑의 연결/재정렬/해제 검수를 완료**했다. 실제 DB 엔진/운영 DDL 호환성·기존 데이터 운영 보정은 여전히 미검증이다.
- Stage 5 변경은 미커밋이며 최종 결과보고서는 아직 작성하지 않았다. 승인된 새 브라우저 검수 데이터만 생성·수정하고 보존했다. 기존 데이터 보정/삭제·DDL·서버 시작/재시작·merge/push/이슈 종료는 하지 않았다.

## 2. 변경 내용과 검증 주장

### 격리 초기화/복구

- `now-cms/now-cms-webmvc-server/src/test/java/com/nowone/cms/persistence/jpa/CmsTaxonMigrationRehearsalTest.java`를 추가했다. 새 의존성이나 운영 실행 surface 없이 기존 테스트 H2/JDBC를 사용한다.
- 테스트마다 `jdbc:h2:mem:taxon_stage5_<UUID>`를 직접 연결하고 metadata URL 일치를 확인한다. 파일/네트워크 DB에 연결하지 않으며 마지막 연결 종료로 메모리 DB를 폐기한다.
- 구조 필드가 없는 최소 Taxon 테이블14컬럼과 리비전별 매핑 테이블을 만든 후 nullable 구조3컬럼/default0·비유일 인덱스를 실제 ALTER/CREATE한다. 스키마 전체 복제나 실제 DB 엔진 DDL 검증은 아니다.
- 자식 우선 삽입된 기존 데이터에서 회사 전체 검증·부모 우선 OID경로·깊이·회사+부모(타입 무관) 기존 업무 정렬→0부터 순서를 계산한다. 업무/상태/감사/부모/다른 회사/리비전별 매핑은 바꾸지 않는다.
- 공백 루트·고아·타회사 부모·자기/다중 순환·깊이17은 전체 쓰기 전 거부하며 before/after 전체 행과 매핑을 비교한다. 깊이16은 정상 초기화한다. null/0 초기값과 정렬 동률의 이름/slug/OID·nulls-last를 확인한다.
- 첫 실제 UPDATE 후 같은 트랜잭션의 경로 저장을 확인하고 실패를 주입한다. rollback 후 **독립 연결**로 전체 before-image 복원을 확인한다.
- 정상 커밋도 독립 연결에서 root/child 경로·깊이·순서를 확인한다. 이미 초기화된/부분 초기화된 row나 사용자 변경 순서는 재초기화하지 않고 거부한다.
- 전환 후 전체 행의 after-image가 일치할 때만 구조 before-image를 복원한다. 이후 순서 변경뿐 아니라 수정 사용자 변경도 감지해 덮어쓰기를 거부한다. 업무/감사/리비전 매핑은 복구 중에도 변경하지 않는다.
- **fixture 계산기는 테스트 전용 구현**이다. 실제 운영 이관 프로그램, 실제 서비스의 초기화 API, 동시 실행 방지/성능 보장이 아니다. 실제 서비스의 미초기화 거부·Tree 저장은 기존 실서비스 proxy/JPA 테스트로 별도 확인한다.

### 전환·복구 절차

- `aiworks/tech/task_m100_85_data_transition.md`에 실제 환경 승인, 모든 쓰기 경로 중단, snapshot/before/after-image, 계산·검증·커밋 전후 실패, 후속 쓰기 감지, 구버전 복귀 제한을 정리했다.
- 운영 SQL이나 자동 보정 도구는 만들지 않았다. 운영 DDL·DB 복구 호환성은 미확정이며 H2 DDL과 데이터 rollback 증거를 구분한다.
- 구버전이 새 구조 필드를 유지하지 못할 수 있으므로 downgrade 후 구조 쓰기 자동 재개를 금지하는 절차와 사용자 순서/이벤트 보상 한계를 명시했다.

## 3. 실행과 결과

검증 담당은 현재 세션이다. 모든 신규 선택 Gradle 명령은 먼저 `--dry-run`으로 `now-cm-gen:test` 미포함을 확인했다. 루트 test/build·GenTest는 실행하지 않았다.

| 대상 | 통과/전체 | 근거 |
| --- | ---: | --- |
| CmsTaxonMigrationRehearsalTest | 10/10 | 실제 JDBC DDL·데이터 트랜잭션·독립 연결 재조회 |
| CmsTaxonTreeTransactionTest | 22/22 | 실제 서비스 proxy/JPA·초기화 거부·커밋/실패 rollback |
| CmsBoardTreeTransactionTest | 12/12 | 기존 Board 실제 트랜잭션 회귀 |
| DefaultCmsTaxonServiceTest | 42/42 | Taxon 업무·구조·이벤트 계약 |
| DefaultCmsContentTaxonServiceTest | 21/21 | 리비전 매핑·slug/상태 등 기존 계약 |
| DefaultCmsBoardServiceTest | 49/49 | Board 서비스 회귀 |
| DefaultCmsContentBoardServiceTest | 24/24 | Board 매핑 회귀 |
| CmsTaxonPersistenceTest | 31/31 | 전용 in-memory H2·실제 metadata URL 확인 후 fixture 삭제 |
| CmsBoardPersistenceTest | 35/35 | 전용 in-memory H2·실제 metadata URL 확인 후 fixture 삭제 |
| CmsTaxonPathTest | 15/15 | 슬러그/OID 경로·깊이 검증 |
| CmsTaxonTreeContractTest | 6/6 | DTO/Tree 계약 |
| **이번 단계 선택 CMS 합계** | **267/267** | 반복 실행 중복 합산 없음 |
| DefaultHrGroupServiceTest | 4/12 | Stage 1과 같은 실패8건 |
| DefaultHrGroupLifecyclePolicyTest | 3/7 | Stage 1과 같은 실패4건 |

- 최종 rehearsal/cmm/services/jpa Gradle 종료 코드0, HrGroup task 종료 코드1이다. HrGroup 실패 메서드 집합은 Stage 1 §6.1과 XML을 스크립트로 대조해 **12건 정확히 일치**했다. 예외 종류도 동일하다. Mockito 후속 오류를 제품 결함12개로 확대 해석하지 않는다.
- Stage 4 실제 GraphQL/REST 선택50건·Node16건·정적14건·dist/map 증거는 관련 제품 코드/입력이 바뀌지 않아 재사용한다. 이번 단계267건에 합산하지 않는다.
- `graphify update .` 완료: 66,836 nodes·123,171 edges·5,557 communities. 기존 추출 경고225건과 크기 제한으로 HTML 생성 생략을 확인했다. 그래프 갱신은 테스트 성공 근거와 구분한다.
- 실제 JPA fixture DB는 `cms_taxon_tree_stage3`, `cms_board_tree_stage3`, `cms_taxon_task85`, `cms_board_task87`의 메모리 연결이다. 각 fixture는 삭제 전 metadata URL을 검사한다.
- 로그: 세션 승인 임시 디렉터리 `.../T/opencode/`의 `t85_s5_rehearsal_verified.log`, `t85_s5_services.log`, `t85_s5_jpa.log`, `t85_s5_hr.log`, `t85_s5_cmm.log`. dry-run은 대응 `_dry.log` 파일이다.
- 기존 테스트 로깅 설정이 만든 `common.2026-10-27.1.log.gz` 회전 산출물은 `.../T/opencode/t85_s5_rotated_common.2026-10-27.1.log.gz`로 보존했다. 기존 common.log/nowone.log는 삭제하지 않았고 커밋에도 포함하지 않는다.

```bash
./gradlew :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.jpa.CmsTaxonMigrationRehearsalTest --tests com.nowone.cms.persistence.jpa.CmsTaxonTreeTransactionTest --tests com.nowone.cms.persistence.jpa.CmsBoardTreeTransactionTest --console=plain
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentTaxonServiceTest --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest --console=plain
./gradlew :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsTaxonPersistenceTest --tests com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest --console=plain
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsTaxonPathTest --tests com.nowone.cms.cmm.dto.CmsTaxonTreeContractTest --console=plain
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest --console=plain
graphify update .
```

## 4. 실화면 승인과 실행 환경

### 제공된 브라우저의 읽기 전용 사전 확인

- 작업지시자가 `http://localhost:8021/adm`과 로그인 완료를 제공했다. 같은 세션에서 `/adm/cms-taxon`에 진입했으며 로그인 회사는 `corpcompany0001`이다.
- Taxon 화면의 재정렬 버튼, CmsPage 모듈, 저장 구조3필드를 포함한 `changeParentOrderCmsTaxon` query 등록을 확인했다. 기존 공통 GraphQL 전송 경로의 `listFlatCmsTaxon` 읽기 요청은 성공했고 응답은 빈 목록이었다.
- `/actuator/info` GET은 JSON 버전 정보가 아닌 HTML을 반환해 서버 SHA/빌드 버전을 확인하지 못했다. 화면 JS 등록 확인을 백엔드가 현재 소스라는 증거로 대신하지 않는다.
- 이 사전 확인 시점에는 데이터 mutation을 실행하지 않았다. 이후 아래 명시 승인을 받은 뒤에만 §5 검수를 수행했다.

- 작업지시자는 실화면 누락 수용 대신 **검수 환경 제공**을 선택했고, 추가 질문에 **`생성·수정 승인, 보존`**, **`현재 소스로 기동 완료`**로 답했다. 승인 질문은 Stage 4 커밋 `63653bf31`을 포함한 현재 소스의 빌드·기동 여부를 명시했다.
- 따라서 서버 버전은 **작업지시자 확인**을 근거로 기록한다. 서버의 SHA를 actuator/아티팩트로 독립 검증했다고 주장하지 않는다.
- 허용 범위는 `corpcompany0001`의 새 #85 Taxon·콘텐츠·리비전·매핑 생성·수정 및 검수 후 보존이다. 기존 데이터와 #87 잔존 데이터는 변경하지 않으며 삭제/정리는 승인되지 않았다.

## 5. 실화면 검수 결과와 보존 데이터

### 5.1 Taxon Tree

1. `/adm/cms-taxon`의 실제 Add 폼에서 root A(CATEGORY), root B(TAG), A의 자식 C(CATEGORY), C의 자식 D(TAG)를 생성했다. 사용자 입력은 업무 필드·부모뿐이며 순서·깊이·OID 경로는 서버가 계산했다.
2. C를 선택하고 실제 **Move parent** 폼으로 부모를 B로 바꿨다. 새 GraphQL 조회에서 C의 `/B/C`·depth1과 D의 `/B/C/D`·depth2를 확인했다. 최초 A 아래 경로가 두 행 모두 B 아래로 변경됐다.
3. B를 선택하고 실제 **재정렬** 폼의 부모/앞 형제를 비워 root 첫 위치로 저장했다. 이후 B sortOrder0, A sortOrder1이고 두 루트의 parentOid는 null이었다. 타입이 다른 루트도 같은 형제 범위에 포함된다.
4. C의 실제 Edit 폼에서 이름만 `#85 검수 자식 C 편집`으로 바꿨다. 폼의 기존 B 부모를 유지했고 재조회에서 B/C/D 구조·순서·생성 사용자/시각이 유지됐다. mutation의 insertUser/updateUser는 `sysuseroid`였다.
5. 다른 화면을 거쳐 Taxon 화면에 완전히 재진입했다. 새 `listCmsTaxon`, `listFlatCmsTaxon`, `listTreeCmsTaxon` 요청에서 OID 저장 경로, 슬러그 표시 path, 절대 depth 및 children을 재확인했다.
6. Tree 펼치기의 비동기 화면 갱신 후 실제 표시 순서는 **B → C 편집 → D → A**로 일치했다. DOM의 즉시 읽기 한 번은 펼치기 완료 전 루트만 반환했으나, 갱신 후 전체 표시를 다시 확인했다. 이를 저장 실패로 해석하지 않았다.

최종 표시 path는 B=`/t85-20261027-b`, C=`/t85-20261027-b/t85-20261027-c`, D=`/t85-20261027-b/t85-20261027-c/t85-20261027-d`, A=`/t85-20261027-a`다. 저장 fullPath는 동일 구조의 **OID 경로**로, 슬러그 path와 구분된다.

| 데이터 | OID | 최종 부모 / 순서 / 깊이 |
| --- | --- | --- |
| root A | `NOW01M5YC2VR9E1MBNBBAM49KZ5RP` | null / 1 / 0 |
| root B | `NOW01M5YC35AFEPQRVAY5J1YZCYHQ` | null / 0 / 0 |
| 자식 C 편집 | `NOW01M5YC3G75EC4R0CY7VWF63JEG` | B / 0 / 1 |
| 손자 D | `NOW01M5YC3TA0F0MSMKP57BZQF8F5` | C / 0 / 2 |

### 5.2 콘텐츠-분류 복합 화면과 선택 리비전

1. `/adm/cms-content`의 실제 Add 폼에서 `#85 Taxon 리비전 검수 20261027`을 생성해 r1을 만들고 Edit 폼에서 본문·changeNote를 수정해 r2를 추가했다. 발행/리뷰/외부 전송 명령은 사용하지 않았다.
2. `/adm/cms-content-taxon`의 **Select content**로 새 콘텐츠를 선택했다. 처음에는 draft r2가 선택됐으며 dropdown에서 r1/r2 두 선택지를 확인했다.
3. r1을 명시 선택하고 Tree의 C를 선택해 **Connect selected**로 연결했다. r2로 바꿨을 때 매핑 목록은 비어 있었다. 같은 C를 r2에도 별도로 연결했다.
4. r1로 돌아가 매핑 행의 실제 **Reorder** 폼으로 sortOrder7을 저장했다. 새 `listByRevision` 두 요청에서 **r1=7, r2=0**을 확인했다. r2의 OID/시각/키는 바뀌지 않았다.
5. r1 행의 실제 **Unlink** 확인 폼으로 연결을 해제했다. 새 조회에서 **r1 빈 목록, r2 기존 매핑 유지**를 확인했다. 이후 r1을 다시 연결해 최종 두 리비전 모두 C 매핑을 보존했다(재연결 r1 순서는0).
6. 복합 화면에 완전히 재진입하고 콘텐츠를 다시 선택했다. 별도 새 조회에서 두 리비전의 각 매핑이 유지됨을 확인했다. 선택 리비전은 UI에서 다시 지정하며 과거 UI 선택 상태의 자동 영속화를 주장하지 않는다.

| 데이터 | OID / 최종 상태 |
| --- | --- |
| 콘텐츠 | `NOW01M5YC6MM1FH98J4GERHN99R8H`, DRAFT, draft=r2 |
| r1 | `NOW01M5YC6MM1FH98J4WFM6K3VM2N`, versionNo1, changeNote=`#85 r1` |
| r2 | `NOW01M5YC74A0EPZRP5863Y66PZME`, versionNo2, changeNote=`#85 r2` |
| r1 최종 매핑 | `NOW01M5YC9W4EFBNV4GB6CP4BVJAX`, Taxon C, sortOrder0 |
| r2 매핑 | `NOW01M5YC89WJF5TB51AXHR3MWXQR`, Taxon C, sortOrder0 |

- r1의 최초 검수 매핑 `NOW01M5YC7YQWFCN83YQVWB044W9V`는 승인된 연결/해제 시나리오에서 해제 후 새 매핑으로 재연결됐다. 기존 사용자 매핑이 아니다.
- 매핑의 insertUser/updateUser는 실제 connect/reorder 응답에서 null로 관찰됐다. ContentTaxon 감사 전달은 이번 제품 변경 대상이 아니며 이 관찰을 Taxon mutation 감사 강제 성공과 혼동하지 않는다. 원인/기존 결함 여부를 새로 진단하거나 범위 밖 수정을 하지 않았다.
- 화면 조작은 실제 폼·버튼·Tree 선택을 사용했다. 별도 브라우저 evaluate는 DOM 조작/조회와 기존 공통 GraphQL **읽기** 경로에 사용했고 mutation을 직접 호출해 화면 실패를 우회하지 않았다.
- Taxon 최종 화면 스크린샷: 브라우저 도구 임시 아티팩트 `/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode-browser-7xzo8K/0/screenshot.png`. 임시 경로이며 Git 장기 보존 파일은 아니다.

## 6. 남은 한계와 승인 요청

1. 신규 앞 형제 OID를 지정한 이동, 명시 빈 문자열 edit→root, 경계 오류·타회사 mutation·실패 rollback 등은 이번 브라우저에서 전부 재현하지 않았다. 해당 주장은 기존 선택 Java/실트랜잭션 증거를 사용한다. 실제 화면에서 확인한 범위를 §5로 한정한다.
2. 실제 DB 엔진/버전·운영 DDL 호환성·기존 데이터 일괄 이관은 미검증·미실행이다. 승인된 새 UI 데이터 쓰기와 실제 DB 보정/DDL 실행을 구분한다.
3. HrGroup 기존12/19 실패와 서버 SHA 독립 검증 부재, 위 ContentTaxon 감사 null 관찰을 남긴다. REST #86 원자성·동시 구조 쓰기 완전 직렬화·commit-after 이벤트 전달도 여전히 미보장이다. 전체 저장소 green/운영 전환 완료를 주장하지 않는다.
4. **Stage 5 결과·커밋 및 최종 결과보고서 작성 승인을 요청한다.** 최종 결과·문서 커밋, merge/push, 이슈 종료는 별도 승인받는다. 새 검수 데이터는 승인대로 보존한다.
