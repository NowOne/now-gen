---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_396.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 배포·기본 전환·데이터 정정·통합·원격 작업'
---

# [#396](https://github.com/NowOne/now-msa/issues/396) 정적 배포와 복원

## 1. 승인 범위

#393·#394·#395 통합 후 Batch 계속 지시. 기준 7c8861c87. 공통 배포 경계 Full HIGH. 로컬 격리 환경만 사용한다.
now-ui/now-js의 Vite 설정·SPA 시작 문서와 선택기, scripts의 정적 배치 도구와 JAR 브라우저 시험, docs/manual/webui/now-js-migration.md, 이 계획과 결과보고서를 대상으로 한다.

## 2. 한 단계 구현과 검증

- AC-01 내장 자산 조합을 유지한다. 선택 설정에서만 Spring 정적 경로의 버전별 JS·CSS를 활성 Manifest로 전환한다. 고정 JAR에서 이전 탭의 지연 로딩과 직전 Manifest 복원을 확인한다.
- AC-02 이전·신규 문서와 신규 자산, 이전 조합 복원, 미지원 계약과 청크 누락을 확인한다. 재로드 루프와 저장 재전송을 차단한다.
- AC-03 P0의 연구소 6행 기준으로 최소·관리자의 전송 바이트와 응답 수 및 시간을 비교한다. 앱 크기와 전송량을 구분한다.
- AC-04 후보와 설정·문서·템플릿·자산·JAR 해시 및 보류 범위를 결과보고서에 남긴다. #387은 보류한다.

전환 전 실패를 확인하고 UI 전체 검사, 실행 JAR과 Chrome, 문서·도구 회귀를 수행한다. 버전 혼합 위험은 불변 디렉터리와 포인터 원자 교체로 줄인다. 실패 시 직전 포인터 또는 기존 JAR과 설정으로 복구한다. 검증 후 aiworks/report/2026_12/task_m6_396_report.md에 기록한다.
