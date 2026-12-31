---
name: a2ui-page
description: now-msa 관리자 업무 화면을 추가·수정하거나 기존 화면을 A2UI로 옮길 때 사용한다. Express 배치, 페이지 등록, 업무 어댑터, 공용 설정과 검증을 연결한다.
---

# A2UI 관리자 화면 작성

[프로젝트 규칙](../../../AGENTS.md)과 [WebUI 구조](../../../docs/now-gen/web.md)를 확인한다. 로그인과 비밀번호 변경 화면은 적용 대상에서 제외한다.

## 사용자 동작에서 시작하기

1. 메뉴 주소와 입력, 권한, 관찰할 결과를 정한다. 예를 들어 부서 B를 선택하면 소속 검색 조건과 신규 소속의 `groupOid`가 모두 B의 ID여야 한다. 계약 변경은 실패 테스트로 재현한다.
2. [등록부](../../../ui/runtime/src/data/screens.json)에서 비슷한 화면을 찾는다. 목록은 [공통 코드](../../../docs/now-gen/ref/ui.md#share-code), 트리와 하위 목록은 [부서별 사용자](../../../docs/now-gen/ref/ui.md#hr-dept-user)를 먼저 본다. [카탈로그](../../../ui/catalog/a2ui-admin.express.md)에서 위젯 종류와 액션, 데이터 원본과 관계를 확인한다.
3. Studio에서 저장할 조회 화면을 요청받으면 [독립 페이지 규격](../../../docs/now-gen/web.md)과 사용자의 권한별 카탈로그를 따른다. 코드로 배포할 관리자 화면은 아래 절차를 따른다.

## 관리자 메뉴 연결하기

- [페이지 작성 절차](../../../docs/now-gen/web.md)에 따라 [매핑 목록](../../../ui/runtime/tools/mappings.mjs)에서 관리자 또는 CMS 스타터의 XML을 찾는다. `ttpl.admin.<route>`의 뷰 ID와 화면 선언의 `view`, 메뉴의 `route`를 대조한다. 화면별 HTML·JS 매핑과 Vite 진입점은 추가하지 않는다.
- [화면 선언](../../../ui/runtime/src/data/screens.json)에 주 위젯, 조회 작업, 보조 위젯과 선택 관계를 둔다. [Express 컴파일러](../../../ui/runtime/tools/compile.mjs)가 만드는 배치를 확인한다. 생성된 Surface 파일은 직접 편집하지 않는다.
- 공통 CRUD와 [필드](../../../ui/runtime/src/data/fields.json), [쿼리](../../../ui/runtime/src/data/operations.json)를 재사용한다. 업무별 입력·표시 규칙은 [정책](../../../ui/runtime/src/domain/policy.ts)에서, 특수 명령은 [실행 코드](../../../ui/runtime/src/domain/Actions.tsx)에서 연결한다.
- 서버가 로그인과 접근 권한을 확인한다. 모델이나 편집 JSON에 권한, 임의의 요청 주소, 실행 코드를 넣지 않는다. 공통 API, 데이터 모델과 권한 변경은 승인 범위를 먼저 확인한다.

## 확인과 보고

저장소 루트에서 화면 정의 변경에 따라 `node tools/verification/export-a2ui-catalog.mjs --write`로 카탈로그를 갱신하고 변경 내용을 검토한다. `node tools/verification/export-a2ui-catalog.mjs --check`, `pnpm --dir ui/runtime test`, `pnpm --dir ui/runtime build`와 [브라우저 검사](../../../docs/now-gen/transition.md)를 실행한다. 메뉴가 추가되면 예상 화면 수와 등록 검증도 맞춘다.

최초 GET, `POST /adm/api/a2ui/pageinfo`, 권한 거부, 빈 결과, 재방문과 늦은 응답을 확인한다. 저장 기능은 재조회까지 검사한다. 결과에 메뉴 주소와 뷰 ID, 변경한 정의와 어댑터, 실행 결과와 미검증 조건을 남긴다.
