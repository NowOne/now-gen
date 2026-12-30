# #342 1단계 · S1-01 HTML과 Vite

마일스톤 6 · local/task342 · Full HIGH Batch · [계획](../../plans/2026_12/task_m6_342.md). 별도 spa.html → src/main.ts → 지연 모듈로 기존 부서 사용자 조회를 연결했다. 일반 Playground와 앱·라이브러리의 진입은 유지했다. 서버 코드는 바꾸지 않았다.

- Hyper-Waterfall·Skill Router·tdd 적용. Node 24.24.0, pnpm 10.34.10, Vite 8.4.4. 빈 전용 트리 pnpm install --offline --frozen-lockfile 성공. 기준 Vitest 20파일 133건, 전체 도메인 baseline 1,131건 실패·누락 0. 최초 인덱스 불일치는 계획과 할 일을 준비하고 소스 변경 전 재검사했다.
- RED node scripts/test/nowjs-spa-build.cjs는 build:spa 미등록으로 실패했다. GREEN은 spa → app → sample → lib → spa의 HTML·Manifest·해시 JS/CSS·동적 청크와 타 출력 해시 일치다. 목록은 build/342/build1.log다.
- src/main.ts가 기존 JS import를 가려 TS2305가 발생했다. 기존 구현을 playground.js로 분리해 main.js는 재노출하고 app.ts가 직접 참조한다. 기존 코드와 동일한 본문을 유지했다. 생성 계약의 CRLF는 Git 원본 LF 바이트와 대조 후 작업 트리에서만 복원했다. 생성기 실행과 계약 변경은 없다.
- node scripts/test/nowjs-spa-dev.cjs로 직접 GET·새로고침, CSS 변경 후 같은 문맥과 deptoid0003·6행 유지, 미등록·API·누락 자산 404 확인. 임시 복사본의 테스트 중복 수집은 복사 필터와 dist/dev-* 한정 제외로 교정했다. pnpm typecheck, lint, format:check, test 133/133, build, test:consumer 모두 통과. 소비 검사 임시 폴더는 오프라인 저장소가 있는 D 드라이브로 설정했다.
- Graphify 갱신 성공. Gradle 등 기존 파일 일부 구문 추출 경고는 직접 읽기로 보완했다. 품질 기준 aiworks/quiality/2026-12-19/hyper-waterfall/22-59-17_all 아래 23-03-32 기준선, 23-10-57 단계 quick·gate·boundaries·architecture PASS. 후보 4c458ca5e08a3f61c70ce9fc4e2b09e93d217bfd에 단계보고만 추가한다.
- 자체 PASS. 다음은 선택 WebJar와 GET이다. 인증 쿠키·CSRF의 실제 서버 프록시 검사는 3단계에서 수행한다.
