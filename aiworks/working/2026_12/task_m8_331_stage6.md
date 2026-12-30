# #331 M8 6단계 CMS 관리·게시·복원

- CMS 선택 앱 13개 화면을 기존 관리자 경로 및 GraphQL 계약에 연결했다. 리비전·검토·게시 작업·Route 관계를 조회하고 토큰 해시, 웹훅 비밀/Payload/응답 원문은 조회 범위에서 제외한다.
- 실제 관리자 JAR에서 이전 리비전의 HTML/TEXT 저장 필드를 새 초안으로 복원하고 기존 라이브 포인터와 게시 본문 보존, 토큰 발급 및 폐기, 예약 게시와 실행, 별도 검토자 승인 후 복원 초안 게시를 확인했다. 결과 `build/331/cms-jar-final/jar.json` PASS (13 화면). 실제 H2 격리 데이터 및 별도 검토자 계정 사용.
- 서버 서비스 통합 57/57 PASS, 실패·건너뜀 0. CmsContentTransactionIntegrationTest 11, CmsPreviewTokenIntegrationTest 13, CmsRouteResolveIntegrationTest 13, CmsWebhookDeliveryIntegrationTest 6, CmsPubEventWorkerIntegrationTest 8, CmsWebhookWorkerIntegrationTest 6. `build/331/cms-services.log` 및 모듈 JUnit XML.
- 사용자 승인에 따라 공개 토큰 검증 REST 및 draft 렌더링 #338을 별도 추적한다. CMS 편집·첨부 전문 UI는 #332 M9 의존 범위다. 기존 서버 조립 및 동작 계약을 유지한다.
- now-js typecheck, lint, format, 128/128 Vitest, app/lib/sample build, 독립 JS/TS consumer PASS. 소비자 최초 환경의 오프라인 캐시 누락을 D 드라이브 temp의 기존 캐시로 재실행하여 해소했다. #334 R1~R5 Chrome 모의 응답 26/26 PASS, `build/331/final-r1-r5.log`. 문서 234페이지·7664링크 오류 0.

- 누적 선택 JAR HR·AM·회사·Client·공통 관리 동시 회귀 PASS (build/331/final-jar-core/jar.json). 최초 실행은 환경 변수 NOWJS_TEST_JAR 누락으로 1건 SKIP였으며 실제 JAR 경로 지정 후 실행 1/1 PASS를 확인했다. 최소 JAR 조립 및 격리 HR 로그인·거부 10종·로그아웃·퇴직 차단 PASS. Graphify 갱신 54,776 노드·140,100 엣지.

- 공식 E2E HR, tenant, CMS, A2UI 각 PASS, 총 4/4, 실패·누락·건너뜀 0. 근거 build/test-evidence의 20261219-161933-148fe5f2, 20261219-162010-777988db, 20261219-162054-93bf6056, 20261219-162129-9d108ec8 summary.json.

## 단계 판정

전체 도메인 stage PASS, 후보 516843c67a798f97b4cc36cd1f551cffecdc95f0. 근거 aiworks/quiality/2026-12-19/hyper-waterfall/13-14-31_all/2026-12-19_16-26-05_stage/evidence.json. 검사 후 결과 보고만 추가했다.

## FINAL 1회차 재검증 보강

- 독립 FINAL 1회차 FAIL, 원본 보고 `task_m8_331_verify.md`. 최종 누적 품질 BLOCKED (`16-33-54_final/evidence.json`) 원인은 누락된 FLM 품질 등록이다. 최초 1128건의 두 번 회귀, 계약, 경계는 PASS였다. 기존 제품 기준의 파일·첨부 테스트 3건 및 품질 도메인을 별도 기준 커밋 db1ebd703에서 복구했고 1131/1131 기준선 PASS. 검사 도구 85/85 PASS, 기준 이외 소스 변화는 없다. 병합 유입 공백 위반 복구 후 최초 기준 diff --check PASS.
- 회사 Handlebars 버전 1.0.14, JSON Logic 5.0.7, esbuild 0.25.5 고정 재빌드. Git 줄바꿈 정규화 SHA-256 eaa6bda56902af87edc063379014005575088f18266422b8203fda8b90bc083c 동일. 실제 기존 회사 화면에서 getCorpCompany의 회사 A/oid, 렌더링, escaping, 기존 번들 HTTP 200 확인. CT 상위 직접 GET, 메뉴 POST, page-js-path 및 스크립트 로딩 200/304 확인. 개별 URI·계정 4개 경로 후보는 메뉴 0, GET 500/POST 403, 개별 JS 호출 0. 선택 CT 화면의 URI·계정 연결 및 원복은 PASS. 원본 추적 문서 정합화.
- 실제 JAR HR 사용자, AM 역할, CT Client, 공유 코드, CMS 콘텐츠의 390px 키보드 선택·초점·한영 전환·재진입 확인. HR 데이터/보호 필드와 나머지 영역 회귀 유지. `build/331/final-repair-core-5/jar.json` PASS.
- CMS 일반 조회 계정의 세션 증명 403·선택 직접 URL 500, 콘텐츠 및 이전 리비전 직접 GraphQL ACCESS_DENIED, 비공개 표시 행 0. 별도 검토자가 동일 문서 및 이전 리비전 조회와 승인·게시 성공. `build/331/final-repair-cms-5/jar.json` PASS. 기존 직접 URL의 500 판정은 사용자 승인 기존 서버 계약에 따라 [#335 추가 근거](https://github.com/NowOne/now-msa/issues/335#issuecomment-7863473157)로 추적한다.

- 최종 보강 후보 동일 CMS JAR 재실행 build/331/final-repair-cms-6/jar.json PASS, HR·CMS 접근성 및 일반 계정/검토자 동일 대조. 문서 검사 234페이지·7664링크 오류 0 및 품질 도구 85/85 PASS.

- 결함 복구 후보 681aec2ac3d7c476ee7a0f4042c3b13807bb4e82, 새 기준 db1ebd703 품질 단계 PASS. 근거 aiworks/quiality/2026-12-19/hyper-waterfall/16-32-47_all/2026-12-19_17-00-40_stage/evidence.json. 결과 기록만 보강했다.
