---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_384.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---
# M6 독립 소비와 배포 후보

[공식 #384](https://github.com/NowOne/now-msa/issues/384) · #376·#381 통합 뒤 6cc79189c. 공개 경로와 공통 WebJar 변경으로 Full HIGH. 기존 앱과 SPA 경로 충돌 및 혼합 버전을 격리한다.

## 1. 승인 범위와 순서

1. S14-01 now-ui/now-js의 package.json, examples/verify-consumer.mjs와 제품 예제. 공개 CSS를 추가하고 고정 tarball에서 JS·TS·스타일, 내부 경로 거부, 최소·전체·교육의 메뉴·AI 후보·번들·공통 런타임 단일성을 확인한다.
2. S14-02 위 패키지를 기준으로 now-cm/now-cm-webui/nowjs-vite.gradle, scripts/test의 nowjs 배포·브라우저 검사, docs/manual/webui/now-js-migration.md. 기본·선택·병행·전환 후보 및 복귀 JAR의 자산과 설정을 대조한다. 루트·비루트 직접 진입과 로그인·지연 로딩, bridge 중복 0, 잔여물·내부 자료 노출 0, 누락·혼합 거부를 확인한다. 기본값 전환과 서버 코드·스키마 변경은 제외한다.
3. 이 계획과 aiworks/report/2026_12/task_m6_384_report.md. 단계별 실패 확인 후 구현, 회귀와 커밋. 독립 FINAL 및 보고 검사 후 최종 승인 대기.

## 2. 기준과 복원

worktree.py ui --install 기준 단위 176건과 기존 소비·빌드 통과. waterfall baseline 도메인 밖. 같은 UI 전체 검사와 격리 H2·Chrome 및 JAR 해시 대조, 문서 검사로 확인한다. 단계 커밋별 복구와 직전 패키지·JAR·설정 묶음 복원. 통합·원격 작업 제외.
