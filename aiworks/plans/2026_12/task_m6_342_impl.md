# #342 S1 구현계획

[수행계획](task_m6_342.md) · 설계 18bd09eab · [통합 기준](../../report/2026_12/task_m6_339_report.md)

1. Vite 모드 spa에서만 경로를 분리한다. 상대 자산 링크는 실제 HTML을 패키징할 때 Context Path로 해석하고 동적 청크는 모듈 기준으로 로드한다. Playground의 /_nowjs_backend 프록시와 app·lib·sample 산출물은 유지한다. pnpm install --frozen-lockfile, typecheck, lint, format:check, test 및 빌드별 목록 대조로 확인한다.
2. 기존 registerBuild에 독립 출력을 추가한다. 생성 HTML이 있을 때만 /adm/spa/hr-dept-user를 등록한다. 미인증·권한 없음은 기존 세션 증명의 오류를 유지한다. 관리자 서버 Gradle test --tests '*AdminSpaControllerTest'와 spotlessJavaCheck, 기본·선택·병행 bootJar 자산 검사로 확인한다.
3. NowJsViteJarTest의 임시 H2·ADMIN과 브라우저를 재사용한다. Playwright로 Vite와 서버의 동일한 #app, CSS 변경 후 선택, 인증 전달과 API 오류, GET·POST 및 200 자산을 검증한다. 비밀값은 보관하지 않는다. Vite 종료 후 JAR 재검사와 기본 빌드 복원, python -B scripts/check-docs.py 및 Graphify 갱신으로 확인한다.

서버 권한 경로와 정적 자산 경계를 분리한다. 임의 요청 경로를 HTML에 넣지 않는다. 문제가 있으면 nowJsSpa를 해제하고 보존한 기본 또는 기존 앱 실행 JAR로 복귀한다. DB·GraphQL 변경은 없다.
