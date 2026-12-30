---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_345.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '서버·스키마 변경, 생성, 통합, 원격 반영, 이슈 조작'
---
# M6 #345 제품 조합과 화면 확장

## 1. 범위

[원문](https://github.com/NowOne/now-msa/issues/345) 전체 Batch 지시. local/task345 기준 a972a32eb. #339·342 반영 확인. 공개 API 변경으로 Full HIGH. now-ui/now-js의 src/application, src/domains, src/index.ts, src/main.ts, src/spa/department-users.ts, examples와 이 계획 및 aiworks/report/2026_12/task_m6_345_report.md만 변경한다.

## 2. 구현 및 검증

단일 공개 진입점과 동일한 소비 빌드를 검증하는 한 단계로 묶는다. 실패 테스트 후 S2-01 의존 그래프·종류별 충돌·공개 Action 교체 계약을 구현하고 S2-02 화면 수명·공개 위치·노출 및 실행 검사를 연결한다. 설정만으로 업무 코드를 제외할 수 없어 제품별 정적 import를 사용한다. 서버 권한 검사는 유지한다.

Vitest modules/extensions로 양쪽 출처, 교체 호환성, 설치 경쟁·취소·순서·권한을 확인한다. 최소 SPA와 독립 전체 예제의 등록 및 배포 코드를 대조한다. 도메인 목록 밖의 TS 패키지에서 기준 및 최종 전체 테스트, 타입·린트·포맷·빌드·패키지 소비, 문서와 그래프, waterfall 단계 판정 후 독립 FINAL을 수행한다. 실패 시 등록을 제거하고 직전 조합으로 재빌드한다. 예산은 Batch 기본값이다.
