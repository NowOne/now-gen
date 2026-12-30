---
mode: BATCH
batch:
  scope: '이 문서 §2'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DDL·운영 DB·서버 및 Schema 변경·원격 push·merge·Issue 조작'
---
# #329 M6 A2UI와 AI 도구 수행계획

## 1. 최초 승인 및 기준

작업지시자 요청 “#320을 참고하여 #329 BATCH 모드 실행”, 저장소 위치 변경 “D:\nowworks\now-msa 로 바뀌었어”. 2026-12-18 공식 [#320](https://github.com/NowOne/now-msa/issues/320)과 [#329](https://github.com/NowOne/now-msa/issues/329) 본문 및 코멘트를 비교했다. M0~M5 8/13 통합 완료, #328 통합 1bae0ab58 및 종료 기록 090e6a702를 기준으로 local/task329 Worktree를 생성했다. Full HIGH, BATCH 기본 상한을 적용한다.

## 2. 허용 경로

- now-ui/now-js/src/a2ui/의 문서·실행기·Binding·Studio·AI 도구와 테스트, src/domains/hr/의 관련 화면 연결 및 시험, src/app.ts, src/style.css, src/index.ts, 기존 i18n 메시지, README.md.
- 검증 표본 aiworks/working/2026_12/task_m6_329/ 및 계획·TODO·단계·독립·최종 보고 문서, docs/prd/now-msa/STATUS.md와 필요한 호환·이전 근거 문서.
- 기존 base 535개, dist/js 4개와 서버·DB 계약을 보존한다. 실제 쓰기 검증은 임시 H2 JAR 시험 데이터로 한정한다.

## 3. 수락 조건 및 단계

1. M6-01a: 공식 카탈로그와 저장 문서에서 허용 필드·등록 동작·관계 및 변환을 검사하고 중복 ID·끊긴 참조·미등록 Action을 경로와 오류 코드로 판정한다.
2. M6-01b·02: 검증 후 실행하며 종료 및 오류 경계를 연결한다. HR Tree 선택 oid를 동일 조회·편집 groupOid에 전달하고 해제, 지연 응답, 재진입 및 기존 61개 A2UI 매핑을 검증한다.
3. M6-03a·03b: 미리보기·검증·저장·게시·이력을 분리한다. 동일 Revision을 연 두 편집기 충돌에서 초안과 게시본을 보존하고 권한·이전 Revision 복원 및 신·구 실행기 호환 여부를 검증한다.
4. M6-04: AI 선택 설치, 모의 모델 생성·검증·재시도·미리보기에서 권한 확대·임의 코드·자동 게시와 종료 후 결과를 거부한다. 실제 모델 평가는 별도 기록한다.

## 4. 검증

고정 Node 24.24.0, pnpm 10.34.10, 사전 Vitest 65/65. 모든 도메인 quality baseline, 단계 RED/GREEN 및 typecheck, lint, format:check, test, build, consumer, quality stage. 공식 카탈로그 검사, hr/a2ui E2E, 선택/기본/표본 JAR과 키보드·초점·좁은 화면·ko/en, 권한 거부 및 재진입. 최종 quality final, Graphify 갱신, 독립 FINAL 보고 후 최종 승인 요청.
