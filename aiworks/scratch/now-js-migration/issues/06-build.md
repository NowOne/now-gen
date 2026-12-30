# [now-js 2.0][P5] 카탈로그·GraphQL 입력 분리와 단독 빌드 검증

Status: ready-for-agent

[공식 이슈 #395](https://github.com/NowOne/now-msa/issues/395) · [승인된 계획](../REFACTORING.md)

**선행** P0 · **최종 판정** #387 보류

app.ts 및 spa의 카탈로그·예제, P0에서 이동한 test의 입력, examples/verify-*의 파일 읽기와 codegen.config.js의 MVC SDL 직접 참조를 분리한다. 원본 소유자·버전·체크섬을 기록하고 CI에서 원본 불일치를 차단한다.

- [ ] 제품 4곳과 시험 14곳의 프로젝트 외부 상대 import 및 저장소 외부 입력에 대한 직접 파일 읽기 의존을 없앤다. 타입 검사에 test의 TS·JS가 계속 포함된다.
- [ ] now-js와 고정한 의존성·입력만 격리 복사해 오프라인 설치 후 codegen:check, 타입, 린트, 형식, 단위 시험, 앱·SPA·라이브러리 빌드와 소비자 검사를 통과한다.
- [ ] 잘못된 체크섬 또는 원본 불일치는 실패한다. 공개 exports와 style.css 경로를 유지하고 시험 파일 유출 0건을 확인한다.

## 변경 범위와 복원
입력 전달·시험·빌드 설정에 한정한다. 서버 코드·라우팅 변경 0건. 생성 소스 수동 수정과 저장소 분리는 제외한다. 직전 입력 버전으로 복원한다. DBML·GraphQL 스키마 변경 0건.

## 검증 근거
변경 전후 동일 조건의 결과와 SHA, 실패 재현 방법, 미검증 범위를 기록한다. Node 24.24.0과 pnpm 10.34.10에서 `python -B scripts/worktree.py ui`를 실행한다. 기준 문서는 docs/architecture/now-js.md 및 docs/manual/webui/now-js-migration.md다.
