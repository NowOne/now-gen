---
mode: INTERACTIVE
---

# 로컬 now-js 후속 개선 10~20번 결과 · Full HIGH

이전 화면이 늦게 받은 스크립트가 새 본문에서 실행되지 않도록 본문과 이력 변경을 함께 보류한다. 앞 화면의 스크립트가 모두 실행되거나 실패해야 다음 본문으로 넘어간다. 동시 조회는 각 요청이 끝날 때 자기 로딩 표시만 해제한다. 운영 서버의 대량 조회 성능과 실제 데이터는 검증하지 않았다.

## 변경 동작

| 항목 | 확인한 결과 |
| --- | --- |
| 10, 11, 17 | A의 지연 스크립트가 A에서 실행되고, B의 본문과 이력은 그 뒤 적용됐다. 진행 중 뒤로 가기는 이전 요청을 취소했다. 일부 스크립트의 실패 뒤에도 마지막 대기 화면만 적용했다. |
| 12, 13, 18 | 빈 응답, 누락 인자, 변환 예외와 UI 종료 후 늦은 응답을 확인했다. 두 요청 중 하나만 응답하면 로딩이 유지됐다. |
| 14 | 10건씩 보던 목록이 41건에서 40건으로 줄었을 때 0 기준 4페이지에서 3페이지를 다시 받아 한 번 그렸다. |
| 15 | 준비 전 초기화를 거부한 복합 트리에서 그리드를 중복 생성하지 않고 준비 후 같은 객체로 재시도했다. |
| 16, 19 | 최상위 및 하위 설정, 로컬 표시, 한도 초과, 검색 캐시를 검사했다. 그리드와 아코디언 1만 건, 트리 10만 건을 기본으로 한다. 서버의 무제한 조회를 피하기 위해 0페이지와 `needPage: true`를 사용한다. |
| 20 | 페이지, 로딩, GraphQL, 원격 콜백과 그리드 데이터에 엄격 검사를 추가하고 옵션 타입의 잘못된 입력을 확인했다. |

[검증 계획](../../plans/2026_12/task_local_now-js-lifecycle.md)과 [화면 및 조회 정책](../../../docs/architecture/now-js.md)을 따른다. 전체 조회에는 총건수를 제공하는 표준 목록 쿼리를 사용한다. 화면별 한도는 `uiInfo.maxFullListSize`로 조정한다.

권한 대상 조건 입력 화면의 `AmPermSubjectCond` 메타데이터와 쿼리를 Node에서 불러와 확인했다. `initFetchData: false`로 최초 요청을 건너뛴 뒤 3페이지 요청이 `listWithPageAmPermSubjectCond`의 0페이지, 10,000건, `needPage: true`로 변환됐다. 페이지와 정보 표시도 꺼졌다.

## 검사 근거

- [회귀 검사](../../../now-ui/now-js/browser/lifecycle.cjs)에서 수정 전 네 건 모두 실패했다. 단위 검사에서도 빈 응답, 변환 실패, 페이지 축소, 페이징 옵션과 전체 조회 제한 실패를 확인했다.
- `now-ui/now-js`에서 `node --test` 200건, `node --disallow-code-generation-from-strings --test test/ui-template.test.mjs ../../scripts/test/nowjs-templates.test.mjs` 8건을 통과했다. `tsc --noEmit`과 `vite build --mode nowjs --outDir dist/check`도 통과했다. 빌드에는 기존 500kB 초과 청크 경고가 있다. 관리자 WebJar는 덮어쓰지 않았다.
- `node browser/run.mjs dev`와 `node browser/run.mjs preview`로 Chrome 개발 및 독립 빌드 각각 80건을 통과했다. 건너뛴 검사는 없다. 업무 화면의 GraphQL 응답은 모의 데이터다. 로컬 로그는 임시 폴더의 `nowjs-lifecycle-*.log`와 저장소 `build/nowjs-lifecycle-*.log`에 있다.
- `git diff --check`를 통과했다. `python -B scripts/quality/waterfall.py scope --base 3dc7285e1 --risk HIGH`는 등록된 검사 도메인이 없어 별도 패키지 검사를 적용했다. `python -B scripts/check-docs.py`는 기준 커밋에도 없는 `src/a2ui/registry.ts`를 카탈로그 검사기가 참조해 중단됐다. 같은 검사기로 변경한 개발 문서의 링크 93개를 확인했다.
- 독립 검증 1회차 FINAL은 PASS다. 구현에 참여하지 않은 `/root/verify_lifecycle`이 후보 35개 파일의 검증 전후 동일성을 확인했다. 단위, 템플릿, 타입, 두 빌드와 문서 링크를 직접 재검사하고 Chrome 원본에서 기존 76건과 신규 4건이 모두 유지됨을 대조했다. 동시 로딩 타이머가 따로 만료되는 동작과 동기 전송 예외도 확인했다.

## 승인 및 복구

검증 기준은 `local/now-js-refac`의 `3dc7285e1c9a2946c267e3938f511b1169f1f5c4`이며 별도 인덱스로 만든 후보 트리는 `0960a6c36962f2e119fa0a32f1bd7ff96ae4a05c`다. 작업지시자가 검증 결과를 확인한 뒤 현재 브랜치의 로컬 커밋을 요청했다. 이슈 변경, 원격 푸시, 배포 및 데이터 변경은 없다. 문제가 있으면 이번 변경만 제외한 기준 번들을 사용한다. Graphify 갱신은 통합 시 수행한다.
