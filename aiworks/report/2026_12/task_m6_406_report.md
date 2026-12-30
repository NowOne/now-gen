# #406 기존 화면과 공통 코드 SPA 비교

관리자 메뉴에서 공통 코드를 선택하거나 /adm/spa/share-code로 진입한다. 코드로 검색하고 행을 선택한 뒤 상세를 확인하고 수정할 수 있다. [도메인 설정](../../../now-ui/now-js/share.config.mjs)을 재사용했지만 수작업 페이지 코드는 90줄에서 279줄로 늘었다. 이 사례만으로 개발량 감소를 입증할 수 없다.

[공식 요구](https://github.com/NowOne/now-msa/issues/406) · [계획](../../plans/2026_12/task_m6_406.md) · [구현](../../../now-ui/now-js/src/pages/share/share-code.ts) · [재현 예시](../../../docs/manual/webui/now-js-migration.md#share-code) · [비교 검사](../../../now-ui/now-js/examples/check-parity.mjs)

## AC-01 같은 H2와 관리자 세션에서 대조한 결과

두 경로의 접두사는 기존 /adm/과 신규 /adm/spa/다. 표의 키와 전송값은 build/pilot6/compare.jsonl에서 확인할 수 있다. 매번 폐기하는 DB라서 새 oid는 실행마다 달라진다.

| 화면과 입력 | 기대값 | 기존 WebUI 관찰 | now-js 관찰 | 분류 |
| --- | --- | --- | --- | --- |
| hr-user 첫 진입 | 선택 없이 전체 사용자 | listWithPageHrUser, page 0 size 10, 8건 | NowJsManageUsers, page 0 size 20, oid 오름차순, 같은 8개 키 | 동등한 대체 동작 |
| hr-user ID 정확 일치 | 없는 값 0건, member4 1건 | userId EQUAL missing406 → 0, member4 → e2eMember4 | 같은 조건과 결과, 선택 후 연구원 4 | 동일 |
| hr-user 메타 열기 | 선택한 oid만 조회 | 행 메뉴에서 userOid EQUAL e2eMember4, 최초 0건 | 행 선택으로 같은 조건 조회, 기존에서 만든 1건 | 동등한 대체 동작 |
| 메타 저장 후 재조회 | 소유자 고정, 값 변경과 삭제 반영 | addHrUserMeta에 userOid=e2eMember4, metaType=test, metaName=legacy406, metaValue=original406, itemStatus=ENABLED. 목록에서 확인 | 같은 oid NOW01MACKH9AFEEVR0RPGKMJH9839에 editHrUserMeta로 updated406 저장 후 재조회, removeHrUserMeta에 oid만 전송 후 0건 | 동일 |
| hr-dept 트리 | 부서만, 부모와 형제 유지 | listWithPageHrGroup, groupType EQUAL DEPT, 4건 | NowJsManageGroups, 같은 조건과 4쌍. DEPT의 부모는 null, deptoid0002는 DEPT 아래, deptoid0003과 deptoid0004는 deptoid0002 아래 | 동일 |
| share-code 목록 | 같은 관리자 데이터 | 루트에서 첫 페이지 10행 | page 0과 1 각각 20행, 초기화 후 첫 페이지, code EQUAL CEO → dutyoid01 | 동등한 대체 동작 |

[관리자 JAR 검사](../../../scripts/test/nowjs-pages.cjs)와 [엔티티 검사](../../../now-ui/now-js/examples/check-entities-jar.mjs)는 별도 초기화한 H2에서 다음을 확인했다.

- 사용자 등록 test399, 이름 신규 → 수정, 이메일 마스킹과 수정 요청에서 이메일 제외. member4 메모에 397 memo를 저장하고 원래 값으로 복원했다. member3과 member4의 메타를 각각 등록·수정·삭제하고 상대 값이 노출되지 않음을 확인했다. 미저장 전환 거절, 한영 전환, 세션과 접근 거부 시 화면 정리, 재진입과 지연 응답 취소를 확인했다.
- 부서 펼침과 선택 후 deptoid0003 이름을 397 제품개발팀으로 바꾸고 부모를 deptoid0004로 옮긴 뒤 deptoid0002로 복원했다. 이름과 메모도 복원했다. 이동은 상위 선택과 서버 재조회로 대체한다.
- [업무 정책](../../../docs/architecture/now-js.md#crud-patterns)에 따라 사용자 삭제와 부서 사용 여부 변경은 제외한다. 기존 메뉴의 하위 추가와 부서 메타는 SPA에 미구현이다. 체크·부분 재조회는 공통 위젯 시험과 업무 화면 지원을 구분한다. 기존 사용자·부서의 모든 쓰기 조합과 정렬 순서까지 양쪽이 같다고 판단하지 않는다. 남은 이전 판단은 #320, 플랫폼 판정은 #387에서 다룬다.
- 기존 공통 코드 화면은 /nowjs-check에서 스크립트가 컨텍스트 경로 없이 요청되어 404가 발생했다(build/hr2/compare.jsonl). 루트에서 정상 동작했다. 기존 번들이나 라우팅을 바꾸지 않았고 하위 경로 문제는 별도 수정이 필요하다.

## AC-02~03 공통 코드 저장과 재사용

추가 검사에서 codeType EQUAL DUTY와 codeName EQUAL 대표이사를 결합해 dutyoid01 한 건, 이름을 missing406으로 바꿔 0건, 초기화 후 첫 20건과 빈 필터를 확인했다(build/pilot6/compare.jsonl).

코드 TEST406 검색 0건에서 분류 JOB, 이름 Pilot, 상태 ENABLED, 정렬 순서 9, 메모 null로 등록했다. 더블클릭에도 addShareCode 한 번, 반환된 NOW01MACKHCP0EAMR6SRK1NWVA450를 선택하고 이름만 Revised로 바꿔 editShareCode 한 번, 같은 oid로 removeShareCode 한 번이었다. 상세와 목록에 변경값이 표시됐고 삭제 후 같은 검색은 0건이었다. 빈 필수값과 세션 확인 403 모의 응답에서는 추가 변경 요청이 없었다. 권한 정책 자체를 변경하거나 실제 계정의 접근 권한을 회수하지 않았다.

[페이지 구성](../../../now-ui/now-js/src/pages/share/share-code.html)은 entityGrid와 bindCrudForm을 사용한다. createCrud와 원본 문서를 연결하고 recordEditor에서 저장 잠금과 선택 수명을 관리한다. 먼저 선택한 CEO 응답을 늦춰도 CTO가 유지됐고 전환 취소 시 메모 초안이 남았다. 공통 실행 코드에 업무별 분기나 외부 위젯 DOM 조작은 추가하지 않았다. 빌드 설정에서 도메인 목록을 순회해 기존 HR 전용 경로 조합을 일반화했다. 초기 저장 실패는 선택 메모의 빈 문자열 길이 제약 때문이었으며 값이 없으면 null로 보낸다.

정렬·페이지 전환과 재진입은 공통 위젯과 관리자 라우터 검사에 포함했다. [메뉴 검사](../../../now-ui/now-js/examples/verify-actions.mjs)에서 상세와 수정 분리, [편집 검사](../../../now-ui/now-js/examples/verify-editing.mjs)에서 저장 중 전환 차단과 선택 복원을 확인했다. 한영 전환은 등록 전 영어와 삭제 전 한국어로 확인했다. 권한 거부 시험에서 발생하는 의도한 HTTP 403은 정상 동작의 콘솔 오류 집계와 분리했다.

## AC-04 작성량

기준 f283bf8b5의 동일한 공통 코드 목록·검색·상세·등록·수정·삭제 화면과 구현 274ff7063을 비교했다. 파일 전체 물리 줄 수로 주석과 공백을 포함한다. 기존은 유지 중인 파일 크기이고 신규는 git diff --numstat의 추가/삭제다. 기존 파일을 새로 작성한 이력이나 같은 시간의 작업량으로 해석할 수 없다.

| 구분 | 기존 파일 수와 줄 수 | 신규 변경 파일 수와 추가/삭제 |
| --- | --- | --- |
| 화면 | adminShareCode.html 40, admin.share.code.js 50 | 2개 279/0 (HTML 25, TS 254) |
| 기존 정보와 쿼리 | share.code.ui.info.js 100, share.code.gql.query.js 48 | 원본 수정 0 |
| 변환 설정과 도메인 설정 | 기존 공통 기반 재사용 | 2개 19/3 |
| 번역 | 기존 번역 재사용 | 2개 54/0 |
| 생성물 | 해당 없음 | 2개 314/1 |
| 공통 런타임 | 기존 기반 | 변경 0 |
| 테스트 | 과거 작성량 미측정 | 3개 311/1 |
| 계획과 개발자 문서 | 미측정 | 3개 37/0 |

구현 커밋은 14파일 +1014/-5다. 최종 보고서는 별도다. 신규는 검증 규칙과 GraphQL 본문을 다시 작성하지 않았으나 응답 검사, 저장 확인, 재선택과 번역 연결을 작성했다. 공통 파일로 옮긴 페이지 코드가 없다. 기존 방식의 개발 시간과 시간 절감률은 미측정이다.

## AC-05 검사 원본

- Windows, 전용 작업 트리에서 python -B scripts/worktree.py ui --install로 기준선 199건, ui로 변경 후 37파일 200건, 타입·생성물 대조·lint·서식·앱·라이브러리·SPA·독립 소비자 통과. build/base.log, red.log의 ShareCode 키 누락, green.log의 같은 테스트 통과와 ui3.log와 ui4.log를 대조했다.
- 관리자 bootJar에 -PnowJsSpa=true를 사용했다. Chrome과 NowJsViteJarTest.packagedSpaUsesRegisteredGet을 --rerun으로 실행했다. NOWJS_TEST_SPA=spa, NOWJS_PAGE_TEST=entities, NOWJS_PARITY=1, 루트 컨텍스트에서 build/pilot4, pilot5와 pilot6를 확인했다. both와 /nowjs-check에서 build/both406/pages.json의 A2UI 게시와 선택창, staleDetailCancelled, forbiddenCleared, sessionCleared가 모두 true, 오류는 0건이었다.
- Chrome actions, editing, entities, widget-state 반복과 locales, 별도 오프라인 Playwright 1.56.1로 renderer-final1/2에서 각 13개 생성·해제를 확인했다. build/work.log 문서 오류 0, impact.log 등록 품질 도메인 없음. 기존 WebUI 배포 소스와 서버·DB·스키마 변경 0건이다. Graphify는 승인 후 통합 시 갱신한다.

## 검증 1회차 · FINAL

- 검증 HEAD 2e004cdd17bb9313059df808a4b9ce1e9a59b0f6 · 트리 1c3e0f5f85b85ad57d03385ff86f847098baf835
- 판정 FAIL

2026-12-22 00:26:53~00:27:30 KST, 구현에 참여하지 않은 /root/verify406이 독립 재실행한 share-code.test.mjs는 1건 통과했다. 기준선과 구현, 검사 원본 대조에서 AC-02의 분류·코드명 복합 검색 서버 근거가 없어 승인을 보류했다. 재검사에서는 비교 스크립트에 실제 필터 조작과 결과 검증을 추가했다. 제품 코드는 동일하다.

## 검증 2회차 · FINAL

- 검증 HEAD 274ff706386de1961cdc9ab467c8cf58c8d2f21d · 트리 4e1d71dec502afb3106560dce7e3609828bec049
- 판정 PASS

Windows D:/nowworks/wt/task406/now-msa, local/task406. 기준 f283bf8b5a0991f9b8241e4d3eeb572c81b34b5e부터 누적 변경을 대조했다. Standard MEDIUM, Batch 1단계. 작업지시자의 채팅 지시와 별도 now-js 생성 승인에 따라 진행했다.

구현 미참여 /root/verify406이 2026-12-22 00:30:31~00:30:40 KST에 검증했다. 전후 HEAD와 트리가 일치했다. 1회차 이후 비교 스크립트 23줄 추가만 확인했고 pilot6 원본에서 분류와 이름의 EQUAL 조건, 1건·0건·초기화 20건을 독립 단언으로 검증했다. ui4의 200/200, 앱·SPA와 독립 소비자, H2, 문서 오류 0건과 git diff --check를 대조했다. 동일한 제품의 기존 소비자 증거는 재사용했다. AC-01~05 범위에서 차단 결함이 남지 않았다.

기본 예산 120분·35파일·6커밋 중 보고 포함 약 25분·15파일·3커밋이다. 복구는 승인 후 단계별 커밋을 역순으로 되돌린다.

## 최종 승인과 통합

2026-12-22 작업지시자가 보고 커밋 fbead825a를 최종 승인했다. local/devel 병합 7adb66255의 트리는 승인본과 일치했다. report_pilot.py check로 승인 기록과 2회차 FINAL의 커밋·트리를 대조했다.

- 통합 후 단위 테스트 200건과 Chrome actions, editing, entities, widget-state를 재실행해 통과했다. 원본은 build/merge406-*.log에 있다.
- Graphify가 변경 파일 17개를 재분석해 노드 57,091개와 연결 145,651개로 갱신했다. share-code.test.mjs에서는 심볼을 추출하지 못했다. 테스트 실행 결과는 단위 검사에서 확인했다.
- 2026-12-22 00:34:07 KST에 [GitHub #406](https://github.com/NowOne/now-msa/issues/406)의 CLOSED와 COMPLETED를 확인했다. 원격 push와 작업 트리 정리는 수행하지 않았다.
