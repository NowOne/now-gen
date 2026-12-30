---
mode: BATCH
batch:
  scope: '이 문서 §2'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DDL·운영 DB·서버 및 Schema 변경·원격 push·merge·Issue 조작'
---
# #328 M5 소속 변경과 해제 수행계획

## 1. 최초 승인 및 기준

작업지시자 원문 “#320을 참고하여 #328 BATCH 모드 실행”. 2026-12-18 공식 [#320](https://github.com/NowOne/now-msa/issues/320) 및 [#328](https://github.com/NowOne/now-msa/issues/328) 본문과 코멘트를 확인했다. #327 M4 4/4 최종 통합 `42fe5ca2b`, 공식 CLOSED/COMPLETED 및 M0~M4 7/13 완료. 최신 `local/devel` 기준 `16355617a07614a62ac729a1262dea91652742bf`의 전용 `local/task328` Worktree. Full HIGH, BATCH로 120분·35파일·6커밋 기본 상한을 적용한다.

## 2. 허용 경로

- `now-ui/now-js/src/domains/hr/`의 소속 조회·선택·상세·편집·해제 계약과 테스트, `src/generated/graphql/membership.ts`, `codegen.config.js`, 선택 앱 진입점 `src/app.ts`, `src/style.css`, 필요한 HR 메시지와 `README.md`.
- 실제 격리 JAR 검증의 `aiworks/working/2026_12/task_m5_328/` 및 승인된 기존 회귀 스크립트의 필요한 최소 검사 보강.
- 수행·구현계획, TODO, 단계별 보고, 독립 검증 보고 `aiworks/working/2026_12/task_m5_328_verify.md`, 최종 보고, `docs/prd/now-msa/STATUS.md`.
- 기존 base 535개 및 dist/js 4개, 서버·DB 계약의 보존. 실제 쓰기는 임시 H2 JAR 시험 데이터에서만 실행한다.

## 3. 수락 조건과 단계

1. M5-01: 허용 사용자를 기존 GraphQL 읽기 계약으로 선택. 취소·재열기·확정·초점 복귀와 상세 `userOid` 전달. 연구소 6→1→0→6 및 권한 거부·기존 조회 회귀.
2. M5-02a: 신규 소속은 선택 부서의 `groupOid`, 확정한 `userOid`, 기본 orgYn 및 필수값으로 등록. 수정은 관계 `oid`로 한정, 사용자 고정. 서버 권한·중복 검사. 이중 클릭 및 응답 유실 후 서버 재조회, 자동 재전송 0. 저장값·감사·이벤트 및 다른 소속·계정 대조.
3. M5-02b: 해제는 관계 `oid`에 한정. 취소, 거부, 응답 유실, 재클릭. 동일 계정 두 소속 중 한 건만 해제한 근거와 시험 데이터 복구.

## 4. 검증

Node 24.24.0 / pnpm 10.34.10 및 Java 25. 변경 전 Vitest 및 `python -B scripts/quality/waterfall.py baseline --base 16355617a07614a62ac729a1262dea91652742bf --domain all --offline`. 단계별 RED/GREEN, typecheck, lint, format:check, test, build, 동일 범위 quality stage. 실제 루트·앱 컨텍스트 JAR, 키보드·좁은 화면·ko/en·재진입·권한과 M0 복원, HR/A2UI 기존 기능 회귀. 최종 quality final, Graphify 갱신, 별도 구현 미참여 검증자의 FINAL과 보고, 최종 승인 후 통합.
