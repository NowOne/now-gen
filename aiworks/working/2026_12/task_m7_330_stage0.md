# #330 선행 의존성 갱신 결과

작업지시자 추가 승인에 따라 now-js의 직접 런타임 및 개발 의존성을 npm 공식 latest 태그로 갱신했다. datatables.net 및 datatables.net-dt 3.1.4→3.1.8, i18next 25.0.2→27.2.15, wunderbaum 0.14.1→0.15.0. datatables.net-select 4.1.1은 최신 상태다. TypeScript ESLint 8.76.0은 TypeScript >=4.8.4 <6.1.0의 공식 peer를 요구하므로 TypeScript 7.1.2 대신 최신 호환 안정판 6.0.3으로 고정했다. 나머지 직접 의존성은 latest와 일치한다.

- 변경 전 Vitest 84/84, 변경 후 Vitest 5.1.2의 84/84 PASS. typecheck, lint, format:check, build app/lib, build:sample, test:consumer PASS.
- pnpm frozen-lockfile 오프라인 + strict-peer-dependencies PASS. pnpm outdated 재조회에서 TypeScript 호환 예외 외 최신 직접 패키지와 차이 없음.
- 실제 선택 관리자 JAR bootJar PASS. 격리 H2에서 M6 HR Binding·소속 추가/수정/해제·권한 거부, 좁은 화면·ko/en, Studio 충돌 및 게시/Revision 복원, AI 선택 설치 및 종료 후 반영 차단 PASS. 증거 build/330/dependency-m6/m6.json 및 dependency-m6.log.
- A2UI 카탈로그 검사 PASS. 기존 source 동작 변경 없이 package.json, pnpm-lock.yaml, README.md만 수정했다. 앱 빌드 616.25kB/gzip 147.42kB로 기존 Vite 크기 안내 유지.
- #330 공식 여섯 세부 수락 조건은 이후 M7 구현·검증에 따라 판정한다.
