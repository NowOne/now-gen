# now-js 목록·화면 상태·로딩 개선 결과

**독립 검증 PASS, 최종 승인 대기.** 작업지시자의 현재 브랜치 1~9번 수정 요청을 기준으로 [통합계획](../../plans/2026_12/task_local_now-js-refac.md)을 적용했다. GitHub NowOne/now-msa의 공식 이슈 번호를 지정받지 않아 현재 브랜치 이름으로 기록했다. 원격 변경과 통합은 수행하지 않았다.

## 결과

| 항목 | 수정 전 | 수정 후 확인 |
| --- | --- | --- |
| AC-01 | 회사 검색어 누락, 5페이지 유지 | [회사 목록 설정](../../../now-ui/now-js/src/info/corp/corp.companylist.ui.info.js)의 `searchField`에 따라 NowOne을 compName, LIKE_LAST, 0페이지로 요청했다. 검색어 삭제도 확인했다. |
| AC-02 | 뒤늦게 도착한 2페이지가 3페이지를 덮음 | [목록](../../../now-ui/now-js/src/lib/ui/components/list.js)에서 최신 요청만 처리했다. 모의 응답 순서를 바꿔도 활성 번호 2와 최신 행 item5가 일치했다. |
| AC-03 | 원격 행을 두 번 변환 | 회사 화면에서 item1, item2, item3, item5를 각 한 번 변환했다. 늦게 도착한 이전 응답은 변환하지 않았다. |
| AC-04 | 쿼리 속 메뉴 주소를 현재 주소로 판정하고 등호 뒤 값 손실 | [이동](../../../now-ui/now-js/src/lib/web/navigation.js) 시 정규화된 URL을 비교한다. [쿼리](../../../now-ui/now-js/src/lib/common/url.js)의 등호·공백·인코딩된 더하기를 복원하고 해시를 제외했다. |
| AC-05 | 동적 선택을 포함한 한국어 9개, 영어 37개 키 미해결 | 112개 UI 설정을 실행한 [메시지 대조](../../../now-ui/now-js/test/info.test.mjs)에서 누락 0개. 기존 GraphQL 398개와 화면 설정 대조를 통과했다. |
| AC-06 | 이전 cntOid 유지 | [본문 데이터](../../../now-ui/now-js/src/lib/web/page.js)는 새 JSON 객체를 사용한다. 값이 없거나 손상되면 빈 객체를 사용한다. |
| AC-07 | 표와 아코디언이 큰 페이지 크기로만 전체 조회를 표현 | [조회 정책](../../../now-ui/now-js/src/lib/ui/base/paging.js)에서 페이지 미사용 및 로컬 페이징은 needPage=false와 첫 페이지를 명시했다. 원격 페이지와 트리 계약은 유지했다. |
| AC-08 | 독립 화면에서 엔진을 쓰기 전에 모두 요청 | [독립 화면](../../../now-ui/now-js/index.html)에서 두 엔진의 준비를 미뤘다. 관리자와 기존 jQuery 화면은 동기 초기화를 유지했다. |
| AC-09 | JS 구현에 파일별 엄격 검사 없음 | URL, 메뉴 이동, 조회 정책, 선택 엔진 준비 조건, Tabulator 요청 변환 5개 파일에 @ts-check를 적용했다. |

## 자체 검사와 독립 검증

- Windows, Full/HIGH, 대화형, local/now-js-refac. 기준 및 검증 당시 HEAD는 `db65efb189df1fb19aa1cb068641c8839b128fb1`이다. 검증 후보 트리 `29fe07f0e1b9f1b311b193f70aecb05208a99c7e`와 구현 커밋 `dbe30f2ba8a1f96433d30807cc8cfbf903883bb2`의 트리가 일치한다.
- 구현 미참여 검증자 `/root/verify`가 최종 후보 44개 파일을 대조한 1회차 판정은 PASS다. 인덱스와 작업 파일이 검증 전후 동일했다. 단위·템플릿·타입 검사와 Vite 관리자 메모리 빌드를 직접 실행하고 Chrome 원본을 대조했다.
- 수정 전 단위 6건과 Chrome 2건에서 기대한 실패를 확인했다. 수정 후 `node --test` 191건, `node --disallow-code-generation-from-strings --test test/ui-template.test.mjs` 3건, 저장소의 `scripts/test/nowjs-templates.test.mjs` 5건을 통과했다. Windows의 CRLF와 LF 차이는 HTML 파서 기준으로 정규화했다.
- `tsc --noEmit`, Vite 독립 및 nowjs 빌드, `git diff --check`를 통과했다. 등록된 품질 도메인에 해당하지 않아 `waterfall.py scope`와 별도로 해당 패키지 검사를 실행했다.
- [Chrome 실행기](../../../now-ui/now-js/browser/run.mjs)로 개발과 미리보기 각각 76건을 통과했다. 기존 원본 비교는 검색 시 첫 페이지 복귀, 회사명 필터 연결, 서버 키 접두사와 보완 번역을 기대값에 명시했다. [회사 선택](../../../now-ui/now-js/browser/list.cjs)은 실제 화면 스크립트와 모의 GraphQL 응답으로 확인했다.
- 로컬 임시 로그는 `nowjs-refac-*.log`의 full, rerun, final-dev, preview, company, performance에 있다. 독립 화면에서 같은 방식으로 JS 요청을 합산하면 16개 2,322,256바이트에서 14개 1,777,812바이트로 줄었다. 파일별 gzip 추정 합계는 585,517바이트에서 452,471바이트로 줄었다. 관리자 기본 로딩과 운영 성능 수치는 별개다.

## 남은 제약과 복구

- 기준 커밋에서도 `scripts/export-a2ui-catalog.mjs`가 참조하는 `now-ui/now-js/src/a2ui/registry.ts`가 없어 전체 문서 검사가 중단됐다. 수정한 문서 두 건은 같은 검사기의 페이지 검사로 링크 160개와 메타데이터를 확인했다.
- 대량 데이터에 대한 운영 서버의 전체 조회 동작과 성능은 검증하지 않았다. 큰 청크 경고가 남으며 전체 JS 엄격 검사 전환은 후속 범위다.
- [독립 실행 안내](../../../docs/architecture/now-js.md)에 따라 지연 로딩 화면에서는 엔진 사용 전 prepare()를 기다린다. 문제가 있으면 지연 로딩 표시를 제거하거나 구현 커밋을 되돌려 기준 번들을 재배포한다. 데이터 복구는 필요 없다. Graphify 갱신은 통합 시 수행한다.
