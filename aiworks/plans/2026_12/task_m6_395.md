---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_395.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '서버·스키마·라우팅·생성물 변경, 통합·원격·운영 작업'
---

# [#395](https://github.com/NowOne/now-msa/issues/395) 단독 빌드

## 1. 승인 범위

작업지시자가 #390 반영 후 #395 Batch 계속을 지시했다. 기준 9dd0c5f74에 #390의 cd47cfa5b와 #391이 포함된다. 공통 입력 경계 변경으로 Full HIGH를 적용한다.
now-ui/now-js의 app.ts와 SPA 두 소비자, test/a2ui 시험 7개와 fixtures, examples의 consumer·renderer·studio 검사, 입력 묶음, codegen 설정, README, 형식 설정, scripts의 원본 검사·worktree UI 실행기 및 이 계획과 결과보고서만 변경한다.

## 2. 수락 조건과 구현 순서

- AC-01 구조 허용 목록에서 외부 18건을 제거해 실패를 확인한 뒤 제품·시험·표본 입력을 분리한다. test의 TS·JS 검사와 기존 29파일 176건을 유지한다.
- AC-02 관리자 SDL을 정렬한 한 파일로 고정한다. 소유자·버전·SHA-256을 기록하고 단독 검사에서 변조, 저장소 UI 검사에서 원본 불일치를 거부한다. 줄바꿈은 LF로 통일한다.
- AC-03 Node 24.24.0과 pnpm 10.34.10으로 python -B scripts/worktree.py ui 및 격리 복사본의 고정 오프라인 설치, 코드 생성 일치·타입·린트·형식·시험·앱·SPA·라이브러리·소비자 검사를 수행한다. exports와 CSS 경로 유지 및 배포 시험 유출 0건을 확인한다.

위 작업은 입력과 소비자를 함께 전환하는 한 단계로 진행한다. 원본 누락·변조와 시험 노출을 검사하고 실패 시 입력과 소비자를 직전 검증 버전으로 함께 복원한다. 독립 검증 후 aiworks/report/2026_12/task_m6_395_report.md에 기록한다.
