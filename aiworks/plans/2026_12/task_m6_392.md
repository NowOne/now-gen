---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_392.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영·원격·통합·스키마·권한 정책 변경'
---

# [#392](https://github.com/NowOne/now-msa/issues/392) 선택 HR 본문과 라우터

#391 통합 검증 후 작업지시자가 Batch 진행을 승인했다. 9dd0c5f74 기준 Full HIGH이며 MVC 응답과 브라우저의 세션·화면 수명 경계가 위험 지점이다. 29파일 176건 통과. 같은 제품 SHA의 기존 JAR로 GET과 CSRF POST를 재현한 뒤 기존 주소에서 전환한다.

## 1. 허용 파일

- now-mvc-server/now-admin-mvc-server의 A2uiAdminView 및 대응 테스트
- now-cm/now-cm-webui의 nowjs-vite.gradle과 templates/a2ui의 선택 HR 템플릿
- now-ui/now-js/src 내 main.ts, application의 start와 router, session/access.ts, spa의 HR 조각 및 주소 모듈, domains/hr의 대화상자 상태, 관련 test와 examples/verify-* 검사
- scripts/test의 nowjs-spa-browser.cjs와 HR 조각 검사, docs/manual/webui/now-js-migration.md, 이 계획과 aiworks/report/2026_12/task_m6_392_report.md

## 2. 설계와 검사

한 단계로 기존 권한 처리 성공 후 HR에만 ui=nowjs 선택을 적용한다. SSR 본문은 #391과 같은 원본을 사용한다. GET의 초기 본문을 소비하고 재진입 시 기존 frag-content와 세션 CSRF를 사용한다. 임의 모듈 경로를 받지 않는다. 실패 시 선택자를 제거하면 기존 전체 화면으로 복원한다.

- AC-01 · 루트와 /nowjs-check에서 직접 GET과 새로고침의 초기 본문 POST 0회, 기존 JS 차단, 메뉴와 뒤로 가기, 연구소 6행·직무 1행. 기존 SPA와 A2UI 선택은 유지한다.
- AC-02 · 동일 출처·화면·버전·구조만 허용한다. 로그인·실행 코드·미등록 모듈·중복 루트·오래된 응답은 거부한다. 교체 이전 화면 정리로 새 DOM이 사라지지 않아야 한다.
- AC-03 · 미저장 취소 시 입력 보존, 세션 만료·권한 회수·회사 전환 시 보호 데이터 제거, 타 업무에 HR 사전 조회 강제 금지. 새 콘솔 오류 0건.

Java 뷰와 브라우저 계약부터 검사한다. python -B scripts/worktree.py ui, Gradle 오프라인 관리자·WebUI 전체 test 및 Spotless, 독립 표본·소비자, 실행 JAR의 NowJsViteJarTest, python -B scripts/check-docs.py와 git diff --check를 실행한다. 동일한 실패만 기준선으로 비교하고 신규 실패를 해소한다. 후보와 커밋을 대조하고 verify 누적 FINAL 후 승인을 요청한다.

## 3. 변경 전 검사

20시 35분 분기. 기존 JAR의 기본·ui=a2ui·ui=nowjs 모두 GET 문서와 CSRF POST 본문이 200이며 새 표식은 없었다. 기존 주소를 재사용한다. 전체 관리자 검사에서 CmsTemplateRenderingTest의 adminCmsContent param.nowJsApp 표현식 실패 1건을 build/392/baseline-tests에 보존했다. 새 URL 단위 검사는 함수 부재로 실패했다. 공통 빌드 입력에 대한 전체 도메인 HIGH 기준선은 기준 커밋 격리 복제본에서 수집한다.
