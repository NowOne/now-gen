# #324 · M1-02 공개 진입점과 실행 예제

- local/task324 · Full HIGH BATCH · 승인 범위 이내. M1-01 단계 커밋 fb02a690f 이후 공개 패키지 루트, 선언 빌드, JavaScript·TypeScript 소비 예제 및 개발자/AI 안내를 추가했다. 공개 함수는 createSampleSource, 타입은 DepartmentUserSource다.
- RED: 변경 전 Node ESM에서 @nowone/now-js import는 ERR_MODULE_NOT_FOUND였다. GREEN: `pnpm test:consumer`가 npm tarball을 새 임시 소비 디렉터리에 설치해 JS·TS의 6→1→0 결과를 실제 실행했다. 내부 경로는 ERR_PACKAGE_PATH_NOT_EXPORTED 및 TS 경로 오류로 거부됐고 잘못된 타입은 TS2345였다.
- Node 24.24.0/pnpm 10.34.10, 동결 설치·typecheck·lint·format·test 2/2·build(앱 및 d.ts)·소비 검사 모두 통과. 실제 Chrome Playground에서 조회와 HMR(193ms), 콘솔 오류 0, 화면 선택 유지 확인. 실행 근거 build/324/dev/dev.json과 stage2-*.log.
- 전체 품질 stage all PASS(quick·gate·boundaries·architecture). 근거 aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/2026-12-18_10-21-55_stage/evidence.json. Graphify는 누적 변경 후 갱신한다.
- 공개 범위·실제 타입·README와 AI 안내 대조. 이후 M1-03 선택 빌드 분리와 실제 JAR 검증으로 진행.
