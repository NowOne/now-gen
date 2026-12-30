# [now-js 2.0][P0] 회귀 기준선 확보와 src·test 폴더 분리

Status: ready-for-agent

[공식 이슈 #390](https://github.com/NowOne/now-msa/issues/390) · [승인된 계획](../REFACTORING.md)

**선행** #384 · **최종 판정** #387 보류

기존 관리자·SPA·선택 앱을 동일한 계정·회사·입력·브라우저로 비교할 기준을 먼저 남긴다. 시험 이동은 별도 변경으로 분리한다.

## P0-1 · 이동 전 기준
- 기준 SHA 3e8e3cf32와 #384의 결과를 구분한다. HR 조회·쓰기, 메뉴, 키보드·모바일, ko/en·테마, 회사 전환을 재현하고 마스킹한 결과·JAR·자산 해시·네트워크 기록을 보관한다.
- 고정 HTML 대입 13곳, 로컬 HTML 대입 3곳, 외부 렌더러 대입 1곳, DOM 생성 156곳, 외부 상대 import 18곳을 재집계한다. 신규 위반부터 차단한다.
- [ ] 연구소 6행, 직무 joboid05 1행, 불일치 0행의 소속 ID와 최초·반복 요청 수, 전송량, 시간, 자원 수를 기록한다.

## P0-2 · 테스트 파일 분리
- P0-1에서 이동 전 테스트 파일·케이스 이름·단언과 실행 결과를 보존한다. P0-2에서 now-ui/now-js/src 아래 *.test.ts 28개와 *.test.js 1개를 같은 프로젝트의 test/로 분리한다. src와 test는 형제 폴더다. 예를 들어 src/domains/hr/membership.test.ts는 test/domains/hr/membership.test.ts로 옮긴다.
- 상대 import·모의 모듈·문서 링크·CI 경로를 보정한다. 시험 전용 입력과 공통 보조 코드는 test/fixtures와 test/helpers에 둔다. 공개 소비 예제와 examples/verify-* 실행 경로, 저장소 공통 scripts/test는 유지한다. P5에서 시험의 외부 자료 의존까지 해소한다.
- tsconfig.json에 test의 TS와 JS를 포함하고 strict·checkJs를 유지한다. ESLint의 src 한정 전역 설정을 시험 환경별로 검토하고 Vitest 수집·형식 검사 경로를 확인한다. tsconfig.lib.json은 제품 진입점만 포함한다.
- [ ] 이동 전후 원래 29파일 176건의 이름과 단언을 대조한다. 누락·중복·신규 skip·단언 완화 0건, src 내 시험 파일 0건. 신규 케이스는 따로 집계한다.
- [ ] test에만 넣은 임시 타입 오류가 검사에서 검출되는지 확인하고 제거 후 전체 UI 검사를 통과한다. 제품 코드에서 test를 참조하지 않으며 앱·SPA·라이브러리·배포 패키지에 시험 코드와 시험 전용 데이터가 포함되지 않는다.

## 변경 범위와 복원
시험 파일·검사 설정·문서만 이동한다. 제품 기능·서버·라우팅 변경 0건. 이동과 설정을 함께 되돌려도 기준선은 보존한다. DBML·GraphQL 스키마 변경 0건.

## 검증 근거
변경 전후 동일 조건의 결과와 SHA, 실패 재현 방법, 미검증 범위를 기록한다. Node 24.24.0과 pnpm 10.34.10에서 `python -B scripts/worktree.py ui`를 실행한다. 기준 문서는 docs/architecture/now-js.md 및 docs/manual/webui/now-js-migration.md다.
