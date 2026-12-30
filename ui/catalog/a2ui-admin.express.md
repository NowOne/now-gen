# 관리자 A2UI Express

[개발 안내](../../../docs/now-gen/web.md)와 [화면 선언](../src/data/screens.json)을 기준으로 변경한다.
[Express 카탈로그](a2ui-admin.express.catalog.json)는 [컴파일러](../tools/compile.mjs)가 읽는 컴포넌트 계약이다.
화면별 배치는 [생성된 Surface](../src/data/surfaces.json)에서 확인한다.

`pnpm screen ask "부서 사용자"`로 대상 화면을 찾고 `pnpm screen plan 변경.json`으로 검토한다.
`pnpm screen apply 변경.json`으로 반영하고 `pnpm catalog:check`, `pnpm test`, `pnpm build`를 실행한다.
신규 경로의 서버 메뉴, 업무 권한과 저장 결과는 별도 확인한다.
