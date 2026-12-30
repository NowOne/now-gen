# #342 2단계 · S1-02 선택 WebJar와 업무 GET

마일스톤 6 · local/task342 · [승인 계획](../../plans/2026_12/task_m6_342.md) · Full HIGH. nowJsSpa 옵션 → WebJar dist/spa → Vite HTML의 첫 자산 링크를 Thymeleaf Context Path로 변환 → 템플릿이 있을 때만 AdminSpaController를 등록한다. 기존 관리자 역할과 /adm/hr-dept-user 업무 권한이 모두 필요하다. 일반 요청은 새 경로가 처리하지 않는다.

- Hyper-Waterfall·Skill Router·tdd·java-coding-standards 적용. RED는 변경 전 -PnowJsSpa=true bootJar에서 node scripts/test/nowjs-spa-jar.cjs spa 실행 시 SPA HTML 부재로 실패했다.
- GREEN은 JDK 25.0.1·Gradle 9.1.0 --offline으로 :now-mvc-server:now-admin-mvc-server:bootJar를 아래 순서로 실행해 build/342에 복사한 뒤 node scripts/test/nowjs-spa-jar.cjs로 확인했다. build/342/jars.log에 전체 목록과 SHA-256이 있다.

| JAR | 옵션 | SHA-256 |
|---|---|---|
| base | 없음 | DE3EC55ADA57477B8920BC398AD73711244774AE086416BB86777F005DA9DDF2 |
| spa | nowJsSpa | 27D0CE6EF3F45FAF3313AC14881E356B5B2D8EDCE596619299AC3E1B0EB0F235 |
| both | nowJsSpa·nowJsApp·nowJsVite | DF0F576CE63CCE3B088FA394BC6D77D57C0E0B4CEAB7A06FA6BFFA389CC477F7 |
| restored | 없음 | DE3EC55ADA57477B8920BC398AD73711244774AE086416BB86777F005DA9DDF2 |

- 기본과 복원에 SPA 파일 0개, JAR 해시 동일. 선택과 병행의 SPA 목록·해시 일치, 앱·기존 표본 공존 확인. 기존 JS 4개는 [#339](task_m6_339_stage2.md)와 모두 일치했다.
- 관리자 test --tests '*AdminSpaControllerTest' --tests '*AdminSessionControllerTest' 7/7 PASS. 초기 spotlessJavaCheck 줄바꿈과 체인 형식을 수동 교정하고 재실행 PASS. 권한 없는 관리자, 미인증·역할 없음, 미등록 GET, POST와 API·정적 경로를 검사했다.
- 전체 도메인 기준선 1,131건 PASS. 1단계와 동일한 대시보드의 23-16-58 단계 quick·gate·boundaries·architecture PASS. Graphify 갱신 시 nowjs-vite.gradle 추출 경고가 있어 원문과 실제 JAR을 대조했다. 품질 후보 1af98865695c482f5e40605960ca00ce8ce3ceb1에 이 보고서만 추가한다.
- 자체 PASS. 실제 HTTP와 개발 프록시는 3단계에서 확인한다. 복원은 SPA 옵션 해제 후 기본 JAR로 재시작한다.
