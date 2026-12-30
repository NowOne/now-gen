---
mode: BATCH
---
# #348 단일 업무 화면
최초 요청 “#348 이슈 전체 작업 새 세션에서 batch 모드로 진행해줘.” 기준 fa78920e1, #342·#345 포함. Full HIGH 공통 진입·이력 변경. 기본 120분, 35파일, 6커밋. 통합·원격·종료 제외.
1. now-ui/now-js/src/application/start.ts와 테스트에서 제품→고정 세션·회사→허용 메뉴→환경→탭당 한 번 시작, 거부 시 조회 차단.
2. 같은 폴더 router.ts와 테스트에서 최신 준비만 채택, 중복·취소·실패와 해제 확인.
3. src/main.ts, spa.css, spa/*.ts, spa.html, examples의 브라우저 검사와 docs/prd/now-msa/STATUS.md. 등록 HR 문서와 메모 Page 연결. 서버 경로 유지, 메뉴 쿼리로 직접 진입. 두 탭과 복제·재진입, ko/en, 테마, 390/1280, 키보드, MVC 왕복, 이력별 복원, 저장 중복 및 콘솔 검사.
각 단계 Vitest 실패→통과, waterfall stage와 diff 대조. 기준·최종 패키지 테스트, 최종 타입·린트·포맷·소비자·제품·앱/표본/SPA 빌드와 해시, Chrome, 문서 검사·그래프 갱신, 독립 verify. 서버·스키마·생성 제외. 실패 시 현 화면 유지, 승인 후 단계별 역순 복구와 MVC 선택. 최종 aiworks/report/2026_12/task_m6_348_report.md.
