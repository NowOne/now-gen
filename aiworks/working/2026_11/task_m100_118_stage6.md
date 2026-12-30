# Stage 6 완료보고서 — 콘텐츠와 분류 연결을 한 번에 등록

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | #118 (github / NowOne/now-msa) · Milestone m100 (V1.0.0) |
| 작업 브랜치 | `local/task118` (커밋 `91f29fd61` 위에 추가) |
| 작업 유형 / 위험도 | `REFACTOR` / `MEDIUM` (기존 add 경로 변경 · 공개 GraphQL 입력 타입 확장) |
| 선행 문서 | `aiworks/working/2026_11/task_m100_118_stage5.md` · `aiworks/report/2026_11/task_m100_118_report.md` |

## 2. 현재 단계와 승인 상태

- Hyper-Waterfall: `STAGE_IMPLEMENTING` → `STAGE_REVIEW_PENDING` (Stage 6 구현·단위 검증 완료, E2E 는 서버 재기동 대기)
- 승인 상태: 작업지시자 지시("graphqlService에서 입력을 처리하여 CmsContent와 CmsContentTaxon을 동시에 입력하면 논리가 simple해지지 않을까", "CmsContentTaxon.Input에 CmsContent.DTO 추가했어. 변경된 소스 그대로 작업해줘")에 따라 구현. **커밋·통합·push·Issue 종료는 승인 대기**.

## 3. 작업지시자 지시(원문)

> "contentTaxon에서 입력시 CmsContent.DTD를 보내지 않고 CmsContentTaxon을 보니 graphqlService에서 입력을 처리하여 CmsContext와 CmsContentTaxon을 동시에 입력하면 좀더 로직이 simple해 지지 않을까?
> CmsContentTaxon.Input에 CmsContent.DDT 추가했어. 변경된 소스 그대로 작업해줘."

## 4. 변경 내용

### 4.1 배경

기존에는 화면에서 콘텐츠를 등록(`cmsContent.add`)한 뒤, 클라이언트가 별도로
`cmsContentTaxon.connect` 를 호출해 선택한 분류에 연결했다. 등록 직후 노출을 위해
`globalSuccessCallBack('add')` 에서 클라이언트가 두 번째 호출을 조립하고 있었다.

작업지시자 지시에 따라 **입력에 콘텐츠를 담아 보내고 서버가 콘텐츠와 분류 연결을 한 번에
만들도록** 바꿨다. 서버 입력 처리 경로가 하나가 되고 클라이언트 조립 코드가 사라졌다.

### 4.2 서버

| 파일 | 내용 |
|---|---|
| `CmsContentTaxon.java` | `Input.cmsContent` 타입을 `CmsContent.DTO` → **`CmsContent.Input`** 로 변경. GraphQL 입력 바인딩은 setter 대상 타입에만 값이 들어가므로 `Input`(setter 보유) 타입이어야 한다. `toDTO()` 는 `cmsContent.toDTO()` 로 변환 |
| `CmsContentTaxonService.java` | `addWithContent(CmsContent.DTO contentCommand, String taxonOid, Long sortOrder)` 선언 |
| `DefaultCmsContentTaxonService.java` | `addWithContent` 구현(`@Transactional`): 콘텐츠를 먼저 저장해 콘텐츠 OID·최초 리비전 OID 를 얻고 그 값으로 분류 연결을 만든다. 연결 저장이 실패하면 콘텐츠 저장도 함께 롤백된다. 응답 DTO 에 만든 콘텐츠를 담아 돌려준다. `CmsContentService` 의존성 추가 |
| `DefaultCmsContentTaxonGqlService.java` | `add(dto)` 오버라이드: 입력에 `cmsContent` 가 있으면 `addWithContent` 로 위임, 없으면 기존 연결만 만든다 |
| `CmsContentTaxonMutationGqlController.java` | `inputToDTO` 에서 입력의 콘텐츠를 서버 소유 값(회사·소유자·감사값)이 적용된 저장 명령으로 바꾼다. `CmsContentGraphQlInput.createCommand` 를 재사용해 위조 방지를 그대로 적용한다 |
| `cms.contenttaxon.graphqls` | `CmsContentTaxonInput.cmsContent: CmsContentInput` 추가, `CmsContentTaxon.cmsContent: CmsContent` 출력 필드 추가 |

**트랜잭션**: 콘텐츠 생성과 연결 생성은 `DefaultCmsContentTaxonService.addWithContent` 하나의
트랜잭션 안에서 일어난다. 둘 중 하나가 실패하면 전부 롤백된다.

### 4.3 웹UI

| 파일 | 내용 |
|---|---|
| `admin.cms.contenttaxon.js` | 목록의 등록을 `cmsContentTaxon.add` 로 보낸다. `getExtGqlQuery('add')` 로 전용 쿼리를 고르고 `transformItemToRemote('add')` 로 입력을 `{ taxonOid, sortOrder, cmsContent: {...} }` 로 바꾼다. **클라이언트 후속 연결 호출(`globalSuccessCallBack` 오버라이드)을 삭제**했다 |
| `cms.contenttaxon.gql.query.js` | 변경 없음. 기존 `addCmsContentTaxon` 쿼리(`$input: CmsContentTaxonInput!`)를 그대로 사용 |

**동작**: 분류 선택 상태에서 등록 → 서버가 콘텐츠·최초 리비전·분류 연결을 한 번에 생성 →
그리드가 새로고침되며 선택한 분류 목록에 새 콘텐츠가 바로 보인다.

## 5. 검증

| 항목 | 결과 |
|---|---|
| `:now-cms:now-cms-service-default:test` | BUILD SUCCESSFUL (신규 테스트 `새_콘텐츠와_분류_연결을_한_번에_만든다` 통과) |
| `:now-cms:now-cms-graphql-service-default:compileJava` · `...-controller:compileJava` | BUILD SUCCESSFUL |
| `:now-cms:now-cms-graphql-service-default-controller:test` | BUILD SUCCESSFUL — SDL 검증 테스트가 콘텐츠 타입을 함께 읽도록 보완 (`CmsContentTaxonInput.cmsContent` 가 `CmsContentInput` 을 참조하므로 관련 SDL 파일 추가 필요) |
| `scripts/verify-cms-webui.sh` | PASS 14 / FAIL 0 |
| `node --check` (pagejs) | 통과 |
| `:now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL (dist 변화 없음 — info 번들은 pagejs 를 포함하지 않는다) |
| E2E (관리자 서버, 재기작 후) | **통과** — 아래 §5.1 |

### 5.1 E2E 결과 (관리자 서버 `http://localhost:8021`, 로그인 test/12345)

| 항목 | 결과 |
|---|---|
| 화면 진입 | 정상. 좌측 트리 `전체 분류` 자동 선택, 우측 목록 `회사 소개` 표시 |
| 등록 (통합) | `addCmsContentTaxon` **1회 호출**. 변수 = `{ taxonOid: "cmstaxon0001", sortOrder: 0, cmsContent: { cntTitle, cntType, cntSummary, bodyFormat, cntBody } }`. 응답 = 매핑 `oid`·`cntOid`·`revOid`·`taxonOid`·`itemStatus: ENABLED` |
| 클라이언트 추가 호출 | 없음. 기존 후속 `connectCmsContentTaxon` 호출이 사라짐 |
| 등록 직후 노출 | 목록 재조회 후 `회사 소개` + `E2E 통합 등록 콘텐츠` 가 함께 표시 → **바로 보임** |
| 롤백(원자성) | 존재하지 않는 분류(`cmstaxon9999`)로 등록 → `DATA_NOT_FOUND(taxonOid)` 반환, **콘텐츠가 만들어지지 않음**(목록 총건수 변화 없음). 콘텐츠 생성과 연결 생성이 같은 트랜잭션임을 확인 |
| 정리 | 테스트 콘텐츠 `removeCmsContent` → `DELETED`, 남은 매핑 `unlink` → `DISABLED`. 분류 목록은 `회사 소개` 만 남음 |

## 6. 잔여 위험·후속

| ID | 내용 | 처리 |
|---|---|---|
| S6-1 | `CmsContentTaxon.Input.cmsContent` 를 `CmsContent.DTO` 가 아닌 `CmsContent.Input` 으로 둠 | GraphQL 입력 바인딩 제약. `DTO` 는 setter 가 없어 바인딩되지 않는다. 작업지시자 확인 필요 |
| S6-2 | 분류 미선택 상태에서의 등록은 콘텐츠만 만들어지고 목록에 노출되지 않는다 | 트리는 초기 첫 노드가 자동 선택되므로 실무상 발생하지 않는다. 분류 미선택 시에는 기존 `cmsContent.add` 경로를 그대로 쓴다 |
| S6-3 | 개발 DB 에 DISABLED 매핑 1건 잔존 | 서버 `remove(oid)` 결함으로 물리 삭제 불가 (Stage 5 기록) |
| S6-4 | **삭제(DELETED)된 콘텐츠가 분류 목록에 그대로 남는다** | `listWithPageByTaxon` 은 매핑의 `itemStatus=ENABLED` 만 거르고 연결된 콘텐츠의 `itemStatus` 는 거르지 않는다. E2E 에서 확인(삭제 직후 목록에 노출). 이번 변경 이전에도 있던 결함이며, 콘텐츠 삭제 시 매핑을 함께 해제할지·목록에서 콘텐츠 상태를 거를지는 작업지시자 결정 사항 |
| S6-5 | `listWithPage` 의 `cntTitle LIKE` 검색이 동작하지 않는다(E2E 확인: `E2E` 로 조회하면 0건) | 화면의 검색 기능과 별개 문제. 이번 변경 범위 밖. 후속 과제로 분리 |

## 7. 남은 승인 게이트

- Stage 6 완료 승인(본 보고)
- 통합(`local/task118` → `local/devel` → `devel`)·push·Issue #118 종료는 별도 승인
