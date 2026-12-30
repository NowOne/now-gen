# now-js 관리자 업무 화면

개발자의 자연어 요구를 AI가 구현하고 검증한다. [개발 안내](../../docs/now-gen/web.md)와 [화면 목록](../../docs/now-gen/ref/ui.md)을 따른다.

- 화면의 색상, 글꼴, 간격과 선택 표시는 [관리자 디자인 기준](../../DESIGN.md)을 따른다. [공통 테마](src/styles/nowjs.css)의 값을 바꾸면 디자인 문서의 해당 값도 갱신한다.
- 화면은 [선언](src/data/screens.json)과 [타입](src/schema.ts)으로 정의한다. [Express 컴파일러](tools/compile.mjs)가 A2UI 1.0 메시지를 만든다. 생성한 surfaces.json을 직접 수정하지 않는다.
- 단순 목록은 pnpm screen ask, plan, apply로 확인한다. 로컬 모델 실행은 [추론](tools/ai.mjs)을 따른다. 사용자에게 코드나 JSON 작성을 요구하지 않는다.
- React 공통 UI는 src/ui.tsx와 src/Panel.tsx에 둔다. 업무 동작은 src/domain, 요청은 src/network, 허용한 데이터 계약은 src/data에 둔다. 모델 입력으로 요청 주소, 권한, 임의 스크립트 또는 GraphQL을 허용하지 않는다.
- 호출 권한과 테넌트는 서버에서 확인한다. pnpm test, pnpm build, pnpm test:browser와 실제 관리자 검사를 실행한다. 배포 권한과 메뉴 변경을 자동으로 추론하지 않는다.
