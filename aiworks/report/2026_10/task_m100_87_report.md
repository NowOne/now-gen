# Board 공통 Tree 계약 전환 최종 결과보고서

## 1. 결과·승인 상태

- 이슈: [#87](https://github.com/NowOne/now-msa/issues/87)
- 마일스톤: `V1.0.0` / 문서 식별자 `m100`
- 브랜치: `local/task87`
- 승인된 다섯 단계 구현·검증과 단계별 커밋을 완료했다. Stage 5 실화면 결과·커밋 및 본 최종 보고서 작성도 승인받았다.
- **Board를 공통 Tree 기반으로 전환하고 회사 범위 이동·재정렬을 연결했다.** 기존 Board 정책과 DBML 저장 타입·GraphQL scalar를 유지했다.
- **HrGroup 기존 실패 12/19는 남아 있으므로 전체 회귀 통과·무제한 운영 안전성을 주장하지 않는다.**
- 작업지시자의 `승인 및 이슈 종료.`로 최종 결과·문서 커밋 및 이슈 종료가 승인되었다. GitHub #87을 completed 사유로 종료했으며 잔여 한계와 미merge·미push 상태를 코멘트로 남겼다. 본 보고서·최종 todos/계획 이력은 승인 범위로 커밋한다. merge·push는 수행하지 않았다.

## 2. 단계별 커밋·근거

| 단계 | 결과 | 커밋 |
| --- | --- | --- |
| 1 | 계약·정책 확정, 격리 H2 기준 검증 | `b35c0d8b2` |
| 2 | DTO/Input·Repository·JPA 전환, REST 구현체 동기화 | `0b3af1140` |
| 3 | 공통 Tree 서비스·회사 범위 이동/재정렬·실제 트랜잭션 검증 | `ed0df26fe` |
| 4 | REST JSON 왕복·GraphQL·화면 경계 정합화 | `b9e566a3b` |
| 5 | 교차 도메인 회귀·데이터 점검 fixture/절차·실화면 검수 | `3edf209e7` |

계획: `aiworks/plans/2026_10/task_m100_87.md`, `task_m100_87_impl.md`

단계별 상세 명령·결과·중간 실패·제한은 `aiworks/working/2026_10/task_m100_87_stage1.md`부터 `task_m100_87_stage5.md`까지를 기준으로 한다. 단계별 문서의 당시 승인 대기 표현은 후속 승인 이력·위 커밋으로 해소된 역사적 상태다.

## 3. 구현 계약

### 데이터·영속성

- `CmsBoard.DTO/Input`은 공통 `CmmTree.DTO/Input` 기반, Repository/JPA/REST도 대응 Tree 기반을 사용한다.
- 공통 Java 깊이는 Integer이며 Entity/DB는 기존 Long/BIGINT다. 명시적 범위 검증·변환을 적용했다. DBML·컬럼·스키마를 바꾸거나 GenTest를 재실행하지 않았다.
- 루트 저장값은 parent null, 경로는 `/root/.../self`, 최대 깊이 8·경로 500자를 유지한다. 일반 부분 수정의 누락 값과 루트 이동의 명시적 null을 구분한다.
- 형제 범위는 회사+부모이며 boardType으로 분리하지 않는다. 조회는 sortOrder·insertTime·oid의 결정적 순서를 유지한다.
- 회사 없는 구조 쓰기·공통 상태 전파 계약은 Board에서 명시적으로 거부한다.

### 서비스·정책

- 공통 `AbstractTreeService`는 회사 인자 `getLastChild`, `nextSortOrder`와 DTO 인자 `prepareTreePosition` 세 helper만 후방 호환 추가했다. 기존 한 인자 경로를 변경하지 않았다.
- `changeParentOrder(CmsBoard.DTO request, String parentOid, String preOid)`는 요청 회사·대상·감사 사용자만 사용한다. 업무 값과 기존 구조는 저장 대상에서 읽고 서버가 새 위치를 계산한다.
- 앞 형제가 없으면 첫 위치, 지정하면 동일 회사·부모의 앞 형제 뒤에 배치한다. standalone move는 기존 순서와 무이벤트 동작을 유지한다. 새 재정렬은 대상 EDIT 이벤트 한 번이다.
- 부모/자손/앞 형제 검증, 루트 복귀, 대상·형제·자손 갱신과 rollback을 JPA 서비스 트랜잭션에서 검증했다.
- 운영자·slug·기본 게시판·콘텐츠 연결/대표·상태 비전파·기존 물리 삭제 정책을 유지한다. 상속 때문에 상태 전파 정책을 새로 도입하지 않았다.

### 외부 계약·화면

- REST 클라이언트의 Boolean/Long 응답 불일치를 정합화했다. 회사 범위 인자·Tree 필드·응답을 실제 HTTP/JSON 왕복으로 확인했다.
- GraphQL 기존 `nodeDepth: Long`과 operation을 유지하고 `changeParentOrder(oid, parentOid, preOid)`를 추가했다. 관리자 `graphqlall/cms/cms.board.graphqls`를 SSOT로 사용했다.
- mutation의 회사·감사 사용자는 로그인 값으로 강제한다. 상속 조회도 회사 범위로 제한하며 Board 평면 검색은 AND로 강제한다.
- Board 재정렬 버튼을 연결하고 일반 편집의 sortOrder 직접 입력을 제거했다. 드래그는 계속 비활성이다. dist JS·source map도 재생성했다.
- 승인된 ModelMapper 및 REST 테스트 모듈 연결은 테스트 전용이다. 제품 의존성 추가는 없다.

## 4. 검증 요약

아래는 단계별 유효 증거이며 **중복 테스트를 합산한 전체 테스트 수가 아니다.** 변경되지 않은 경계의 기존 증거를 재사용했다.

| 경계 | 증거·판정 |
| --- | --- |
| DTO·JPA·기준 정책 | Stage 2 Java 144건 통과. 깊이 변환·회사 격리·루트 null·Adapter rollback 포함 |
| 서비스·실제 DB 트랜잭션 | Stage 3 CMS 113건 통과. Spring proxy→JPA 통합 12건으로 대상/형제/앞선 자손/default 갱신 rollback 확인 |
| REST·GraphQL | Stage 4 Java 45건 통과. REST 6, JPA 통합 재실행 12, 실제 schema 9, controller 18 |
| 화면 계약 | Stage 4 Node 11건 통과, base/dist JS 문법·압축 및 diff 검사 통과 |
| 인접 도메인·데이터 fixture | Stage 5 CMS/fixture 80건 통과. 공통 상속자 4개 모듈 compileJava 성공(UP-TO-DATE 재사용) |
| HrGroup | Stage 5 19건 중 12건 실패. Stage 3 변경 전후 비교와 동일한 실패 이름·위치. 회귀 전체 통과 아님 |
| 실화면 | 로그인 세션·쓰기 승인 후 실제 Tree 및 콘텐츠-게시판 복합 화면 시나리오 통과 |

### 실제 화면에서 확인한 사항

- 루트·자식 추가, 일반 수정 저장, 부모 이동·루트 복귀, 앞 형제 뒤/첫 위치 재정렬
- 전체 페이지 재진입 후 순서·부모 null·경로·깊이·수정 값 유지
- 부모 비활성화 시 자식 활성 상태 유지, 부모 재활성화
- 기존 기본 게시판이 없는 상태를 읽기로 확인한 뒤 테스트 B 지정·해제
- 테스트 초안 콘텐츠 선택·게시판 연결·대표 지정·연결 해제, 각각 재진입 후 유지

최초 502는 사용자 로그인 후 해소됐다. 자동화 fill의 잘못된 부모 OID 전송은 네트워크 요청/오류 응답으로 분리하고 정확한 입력으로 재검증했다. 제품 결함으로 분류하거나 오류 응답을 성공으로 처리하지 않았다.

## 5. 남긴 테스트 데이터·미실행 보정

로그인 회사는 `corpcompany0001`, 감사 사용자는 `sysuseroid`였다. 새 데이터만 변경했다.

| 구분 | OID | 최종 상태 |
| --- | --- | --- |
| 루트 A | `NOW01M5XVCZTRE6EVGK2GGCQD6RR7` | `T87_UI_ROOT_A`, ENABLED, default N |
| 루트 B | `NOW01M5XVFTFJFEF8ZGV9EFRJXNPN` | `T87_UI_ROOT_B`, ENABLED, default N |
| 자식 | `NOW01M5XVEX3SEW3SB8BPH9XTV8WB` | `T87_UI_CHILD`, A 아래 depth 1, ENABLED, default N |
| 콘텐츠 | `NOW01M5XVQRN9F8XSGFJQ53AG39JM` | `T87 UI 검수 콘텐츠`, POST/DRAFT, 게시판 연결 해제 |
| 최초 리비전 | `NOW01M5XVQRNAEJ48K82PGSHQDZ6J` | 콘텐츠 생성 시 자동 생성 |

검토 재현용으로 남겼으며 물리 삭제·연쇄 정리를 하지 않았다. 기존 업무 데이터는 변경하지 않았다.

기존 데이터 raw DB 감사·보정·백업·복구는 미실행이다. Stage 5 §6에 대상/판정/일관된 snapshot·before-image/부모 확정→경로·깊이 계산/검증·rollback/커밋 후 복구 절차를 제시했다. 실제 실행은 별도 승인 대상이며 이번 실화면 쓰기 승인을 운영 데이터 보정 승인으로 확대하지 않는다.

## 6. 미해결·보장하지 않는 범위

1. **#86 REST 다중 요청 원자성:** HTTP 단일 왕복 성공이나 JPA 트랜잭션 성공으로 분산 업무 원자성을 주장하지 않는다.
2. **HrGroup 기존 실패:** 12/19 잔여. 이번 이슈에서 관련 없는 제품/테스트를 수정하지 않았다.
3. 동시 add/재정렬·기본 게시판 단일성, 이벤트의 commit 이후 전달 보장은 별도 과제다.
4. 실화면은 단일 회사·테스트 데이터 범위다. 타회사 실제 계정/데이터, 경로·깊이 상한 실화면 재시험, raw DB 직접 검사는 미실시다. 자동화 경계 증거와 구분한다.
5. 실행 서버의 정확한 Git SHA는 확인하지 않았다. 현재 화면/operation의 성공을 실행 바이너리와 HEAD의 동일성 증거로 확대하지 않는다. 서버 시작/재시작·배포는 하지 않았다.
6. 그래프는 마지막 코드 갱신 기준 66,428 노드·121,930 엣지·5,548 커뮤니티다. 추출 경고 225건과 크기 제한에 따른 HTML 생략이 있으며, 기능 테스트나 그래프 전체 정합성 보장으로 취급하지 않는다.

## 7. 최종 승인·이슈 종료

- 위 성과와 잔여 한계를 포함한 최종 결과보고서 및 본 보고서·최종 todos/계획 이력 커밋을 승인받았다.
- 작업지시자의 명시적 종료 지시에 따라 GitHub #87을 `completed`로 종료했다. 단계별 커밋·실화면 결과·HrGroup 기존 실패·#86 한계와 merge/push 미실행 상태를 이슈 코멘트로 남겼다.
- scratch 자료는 제외·보존한다. merge·push·테스트 데이터 삭제는 승인되지 않았으며 수행하지 않는다. 계획서 보관 이동도 merge 전이므로 수행하지 않았다.
