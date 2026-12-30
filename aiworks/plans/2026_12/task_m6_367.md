---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_367.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영·외부 모델 호출, 스키마·의존성 변경, 삭제, Issue 변경, push/merge'
---
# S9 선택 AI로 Studio 초안 생성·수정

[공식 #367](https://github.com/NowOne/now-msa/issues/367) 전체, 2026-12-20 13:47 KST 확인. #364를 포함한 c5c343dce 기준. 공통 모듈과 권한 경계 때문에 Full HIGH, Batch §3 기본 상한을 적용한다.

## 1. 허용 파일과 복구

이 계획과 aiworks/report/2026_12/task_m6_367_report.md, docs/manual/a2ui/generation.md, docs/prd/now-msa/STATUS.md, now-ui/now-js 아래 src/a2ui/ai.ts, ai-plan.ts, ai.test.ts, studio-panel.ts, examples/verify-studio.mjs, src/app.ts에 한정한다.
한 단계에서 S9-01의 기존 서버 권한 카탈로그와 검증 API, 지연 설치 함수를 재사용하고 모델용 공개 속성을 선별한다. S9-02는 선택 실행기용 계획과 문서 및 열 재배치를 공통 검증기에 연결한다. 비밀키와 실제 모델은 서버 제공자 책임이다. 해제 후 수동 편집과 기존 게시본을 사용하고 승인 시 단계 커밋으로 복구한다.

## 2. 수락 조건과 검사

1. 모델 대역에는 프롬프트와 허용된 규격만 보인다. 행·GraphQL·인증·세션·금지 ID를 제외한다.
2. 꺼진 제공자 호출은 0건이며 재설치·시간 초과·종료·취소 후 늦은 결과를 폐기한다.
3. 부서 조회 계획과 기존 열 순서 변경을 검증하고 경로·코드만 한 번 교정한다. 재실패 시 초안과 게시본을 유지한다.
4. 임의 코드·주소·미등록 동작을 거부하고 성공해도 미리보기만 실행한다.
5. 모의 API에서 수동 편집과 업무 조회가 유지되고 자동 게시·업무 변경은 없다.
6. 기준선 169건과 최종 회귀 및 독립 FINAL을 같은 후보에서 연결한다.

Vitest RED/GREEN, typecheck·lint·format:check·build·build:spa·소비자, Chrome Studio 및 게시, 문서 검사. 비동기 사례는 두 번 실행한다. 커밋 후 checks.py로 vitest/build/browser를 수집하고 report_preview.py와 P4를 사용한다. 실제 모델은 설정된 시험 환경에서 별도로 평가한다.
