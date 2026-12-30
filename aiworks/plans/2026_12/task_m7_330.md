---
mode: BATCH
batch:
  scope: '이 문서 §2'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DDL · Issue 조작 · push/merge'
quality:
  domains: [all]
---

# #330 M7 세션과 화면 전환 수행계획

## 1. 최초 승인 및 기준

- 작업지시자 “#320을 참고하여 #330 BATCH 모드 실행”. 추가 지시 “now-js javascript dependency 는 최신버전으로 바꿔줘.”, “datatables.net, i18next, wunderbaum 버전도 최신으로 변경”.
- [#320](https://github.com/NowOne/now-msa/issues/320) M0~M6 9/13 진행 및 [#330](https://github.com/NowOne/now-msa/issues/330) OPEN 확인. 선행 M6-02/03b는 [#329 통합 결과](../../report/2026_12/task_m6_329_report.md#local-devel-integration) PASS.
- 기준 커밋 667f237f3, Worktree D:/nowworks/wt/task330/now-msa, local/task330. Full HIGH BATCH. 기존 base/dist/js, 서버 정책, 업무 DB 및 Schema 보존.

## 2. 범위와 시행 순서

- 선행 의존성 갱신: now-ui/now-js의 package.json, pnpm-lock.yaml 및 README.md. npm 공식 latest 태그를 조회하고 peer 호환성·고정 설치·빌드·기존 실제 화면을 확인한다.
- M7-01a·01b: 로그인·재인증·권한 재확인, 복제 탭·로그아웃 전파 및 데이터 재사용 차단.
- M7-02a·02b: Context·요청·권한·캐시 교체, 회사·사용자별 설정 격리와 Client 경계.
- M7-03a·03b: Route·이력·Draft 복원, 실행 전 자산 실패에만 안전한 복귀, 중복 실행·권한 우회 방지.
- 허용 제품 경로: now-ui/now-js/src/의 세션·라우트·저장소·전송·앱 및 관련 테스트와 기존 공개 계약. 서버·DB·Schema 및 기존 base/dist/js 변경은 승인 범위 밖. M7-03b 자산 실행 전 복귀 검증에 필요한 now-cm/now-cm-webui/nowjs-vite.gradle의 선택 빌드 생성 브리지·fragment만 포함한다. 검증 전용 aiworks/working/2026_12/task_m7_330/ 및 단계별 보고서, 계획·TODO·최종보고·STATUS를 포함하며 한도 35개 파일을 적용한다.

## 3. 검사 기준

변경 전 같은 환경의 프런트 테스트·도메인 기준선, 단계별 RED/GREEN 및 quality stage, 최종 quality final과 구현 미참여 검증자 전체 FINAL을 수행한다. 실제 선택·기본·표본 JAR, 루트·비루트, 공식 HR·A2UI·tenant E2E, 자산 및 문서·카탈로그를 대조한다. 실제 권한 및 두 회사의 fixture와 로그아웃·직접 URL·AJAX·뒤로 이동·재진입·ko/en·좁은 화면을 수락 기준에 따라 확인한다. 검증 보고서는 aiworks/working/2026_12/task_m7_330_verify.md. 독립 FINAL과 최종 승인 후 통합 및 공식 이슈 종료를 별도로 진행한다.
