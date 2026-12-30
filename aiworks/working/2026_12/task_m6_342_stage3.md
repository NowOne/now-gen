# #342 3단계 · 개발 프록시와 실제 JAR 통합

마일스톤 6 · local/task342 · Full HIGH Batch. [수행계획](../../plans/2026_12/task_m6_342.md)과 [시험 절차](../../../docs/manual/webui/now-js-playground.md#spa-진입과-선택-배포) 기준이다. 개발 서버와 JAR 모두 같은 spa.html의 #app에서 시작해 부서 사용자 지연 화면을 열었다. 제품 DB·GraphQL·인증 정책 변경은 없다.

## 요청별 관찰

H2 E2eData.openJarFixture HR 자료와 Fixture.Account.ADMIN, JDK 25.0.1, Gradle 9.1.0, Node 24.24.0, pnpm 10.34.10, Playwright Core 1.56.1, Chrome 159.0.8154.108을 사용했다. [NowJsViteJarTest](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/NowJsViteJarTest.java)의 packagedSpaUsesRegisteredGet을 조합별로 --rerun했다. 기존 시험 메서드는 기존 경로로 실행한다.

| build/342 하위 증거 폴더 | HTML GET·새로고침 | 진입·지연 JS/CSS | 연구소·직무 | 기존 MVC POST |
|---|---|---|---|---|
| checked-spa-root 개발 프록시 | 200·200 | 소스 모듈 로드, HMR 유지 | 각각 6·1 | 200 |
| checked-spa-root Vite 종료 후 | 200·200 | 두 번 모두 4/4 HTTP 200 | 각각 6·1 | 200 |
| checked-spa-ctx | 200·200 | 두 번 모두 4/4 HTTP 200 | 각각 6·1 | 200 |
| checked-both-root | 200·200 | 두 번 모두 4/4 HTTP 200 | 각각 6·1 | 200 |
| checked-both-ctx | 200·200 | 두 번 모두 4/4 HTTP 200 | 각각 6·1 | 200 |
| checked-base-root | 비활성 500 | SPA 파일 0 | 대상 밖 | 200 |
| checked-restored-ctx | 비활성 500 | SPA 파일 0 | 대상 밖 | 200 |

root는 루트, ctx는 /nowjs-check다. 각 spa.json의 방문·요청 배열과 jar-browser.log, 조합별 Gradle 로그를 대조했다. JS와 CSS는 spa-CwYRyLnz.js, spa-DF6N3gCD.css, department-users-CYl-nXnO.js, department-users-B47m2iMK.css다. [2단계](task_m6_342_stage2.md)의 네 JAR을 재빌드해 pre-review.json과 reviewed.json의 해시가 모두 일치했다.

- RED는 개발 프록시 /adm → /mng/login 절대 리다이렉트에서 백엔드 포트로 이탈했다. 리다이렉트만 재작성하면 로그인 POST 403이었다. SPA 전용 프록시가 Host를 보존하도록 하고 로그인 전후 원점 일치를 단언했다. 초기 검색 결과 전환과 응답 처리 경합은 최종 상태 문구 및 네트워크 완료 대기로 교정했다.
- GREEN은 개발·실제 화면의 세션과 GraphQL 쿠키, 세션 응답의 CSRF 헤더·값 일치, 로그인·부서·직무 조회다. HMR은 별도 복사본의 CSS만 변경해 실제 deptoid0002·6행과 문서 문맥을 유지했다. 기존 /_nowjs_backend 경유 세션도 200이다. reg-app과 reg-sample은 기존 JAR 시험 메서드로 병행 JAR에서 각각 통과했다.
- 메뉴 API /adm/api/menus는 후속 제안이며 미등록 API와 같이 기존 500이 전달된다. A2UI 게시 목록·세션은 200이다. 미등록 SPA는 Vite 404, 실제 서버 500, 없는 JS는 모두 404다. 기본의 500을 포함해 오류가 SPA 성공 HTML로 대체되지 않았다. 오류 코드 정규화는 별도 서버 계약이다.
- Hyper-Waterfall·Skill Router·Java 규칙·tdd 적용. 고정 도구로 typecheck·lint·format:check·test 133건·build·test:consumer, 네 출력 교대·HMR과 관리자 spotlessJavaCheck PASS. 문서 검사 234페이지·7,746링크 오류 0. Graphify 갱신 완료. 임시 복사본은 회귀 대상에서 분리하고 원본 20개 시험 파일을 모두 실행했다.
- 전체 도메인 기준 1,131건 실패·누락 0. 23-55-44 단계 quick·gate·boundaries·architecture PASS. 후보 b6f8968ceb3035a4538b923a26bcd05455d025c0에 이 보고서만 추가하고 실제 커밋을 대조한다. 다음은 전체 후보 final과 독립 verify다.

## Standards

코드 검토자는 ESM 반환 타입과 여러 줄 메서드 공백을 지적했다. spaEntry의 JSDoc에 Vite Plugin 반환 타입을 추가하고 두 메서드 앞에 공백을 넣었다. 모드별 경로 분기가 반복된다는 의견을 반영해 input과 output을 한 쌍으로 결정한다.

## Spec

기존 Playground 경유 세션 200만으로는 실제 조회를 입증할 수 없다는 지적을 반영했다. 개발 모드의 /?data=server를 같은 로그인 문맥의 새 탭에서 열었다. 첫 검사기의 탭 생성 오류를 고친 후 pgcheck2에서 관리자 HTML 200 뒤 GraphQL 403을 재현했다. 기존 경로 재작성은 유지하고 Host 보존을 양쪽에 적용했다. pgcheck3와 checked-spa-root에서 /_nowjs_backend/adm 3회와 /_nowjs_backend/graphql 3회 모두 200, 매 요청 쿠키와 CSRF 일치, 6행·1행을 확인했다.

표준 지적 2건과 설계 의견 1건, 사양 검증 부족 1건을 반영했다. 가장 큰 항목은 각각 ESM 타입과 기존 Playground 조회였다.
