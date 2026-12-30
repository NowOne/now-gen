---
mode: INTERACTIVE
---

# 부서별 행 동작과 상세 및 화면 전환 처리 · Full HIGH

부서 B로 바꾼 후 잠시 남은 부서 A의 기본 행 버튼을 눌러도 편집 ID가 바뀌거나 삭제 요청이 전송되지 않는다. [계획](../../plans/2026_12/task_local_now-js-actions.md)에 따라 재현한 세 가지 동작만 수정했다. 실제 서버와 데이터는 변경하지 않았다.

| 항목 | 수정 전 | 수정 후 |
| --- | --- | --- |
| 46 | 이전 소속의 상세와 삭제가 실행되고 수정 대상 ID와 모드가 바뀌었다. | [행 버튼](../../../now-ui/now-js/src/lib/ui/grid/grid-events.js)과 [삭제 확인](../../../now-ui/now-js/src/lib/ui/base/crud.js)에서 기존 선택 매핑을 확인한다. 상세 응답의 소속이 다르면 사용자 콜백에도 전달하지 않는다. |
| 52 | 상세 응답에서 null의 item 접근으로 전송 실패가 발생했다. | [상세 처리](../../../now-ui/now-js/src/lib/ui/base/crud-gql.js)에서 기존 빈 항목 안내를 사용한다. 일반 GraphQL 응답 판정과 저장 검사는 변경하지 않았다. |
| 55 | 메뉴 콜백 예외가 나면 종료된 화면이 남았다. | [페이지 교체](../../../now-ui/now-js/src/lib/web/page.js)에서 콜백 예외를 기록하고 새 본문과 페이지 데이터, 스크립트를 적용한다. |

## 검증

- `now-ui/now-js`에서 `node --test test/ui-compound.test.mjs test/ui-crud.test.mjs test/web.test.mjs` 37건, `node --test` 228건, `node --disallow-code-generation-from-strings --test test/ui-template.test.mjs ../../scripts/test/nowjs-templates.test.mjs` 8건 통과. 항목별 실패와 성공 원본은 `build/nowjs-actions-*.log`에 있다.
- `tsc --noEmit`, `vite build --mode nowjs --outDir ../../build/nowjs-actions-admin` 통과. 기존 500 kB 초과 청크 경고는 유지된다. 공통 품질 도구의 등록 도메인 밖이라 패키지 검사를 수행했다.
- `node browser/run.mjs all membership lifecycle view`로 관련 Chrome 검사를 개발 및 미리보기에서 각각 20건 통과했다. 추가 로컬 Chrome 검사는 처음에 모의 행의 날짜·상태 등이 빠져 버튼을 찾지 못했다. 표시 필드를 채운 후 B 목록을 지연시키면 A 버튼이 무시되고 B의 두 조회와 삭제만 발생했다. 메뉴 예외 뒤 본문 B와 오류 기록을 확인했다. 원본은 `build/nowjs-actions-hr-probe2.log`다.
- 46번은 기존 `toGrid.edit`와 행에 포함된 소속 키를 사용한다. 업무 화면이 별도 구현한 버튼이나 서버 권한 정책은 변경하지 않았다.

`local/now-js-refac` HEAD `0999ea663e90faa47606a718599ec2bdd4edba2f` 기준이다. 기존 미커밋 조회 작업의 트리 `a79816640a2f28adec4cdde692ee1824912092a8`와 이번 후보 `4f20fb3a9b64534d66056cd62ca044a596a57cfe`를 비교했다. 기본 인덱스와 기존 작업은 유지했고 커밋하지 않았다.

독립 검증 1회차 FINAL은 PASS다. 구현에 참여하지 않은 `/root/verify_actions`가 관련 37건과 타입 검사를 직접 실행했고 나머지 검사는 원본을 대조했다. 기존 225건이 그대로 유지되었으며 후보와 작업 트리 일치 및 `git diff --check`를 확인했다. 이후 사용자가 이 대화에서 “모두 커밋”을 지시해 46·52·55번과 GraphQL 응답 처리 변경의 로컬 커밋을 승인했다.
