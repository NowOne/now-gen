# #331 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- GitHub NowOne/now-msa [#331](https://github.com/NowOne/now-msa/issues/331), 공식 원본 build/331/issue.json 및 #320/#334 참조. Full HIGH, BATCH, 6단계 종료 후보. 업무 구현에 참여하지 않은 별도 검증자 independent_final, 2026-12-19 16:27~16:29 KST.
- D:/nowworks/wt/task331/now-msa, local/task331. 최초 기준 243faf1581467af433617158005205504e0f1e1c, 형식 복구 2c30d0123095e7a8e55673c0cc07156def962542, 최신 병합·재수집 품질 기준 62424eaee323312901bfbf1508786c8dfb2ca43a. HEAD 7751ce8d88a4dbdb448db65c348d3d120c7c1b71, 트리 19e17940bd7bd0d3d65b5da2cef55a96638f383d. 시작/종료 동일, 인덱스와 작업 파일 diff quiet 0, 미추적 파일 0.
- 승인 범위는 orgYn=N, 문서/block/chunk 폐기, #335 기존 권한 정책, #336 URI/IP 서버 검사, #337 제품 동기화, #338 CMS 공개 preview 계약 후속 이관을 포함한다. 규칙 .agents/skills/verify/SKILL.md, AGENTS.md, aiworks/agents/hyper-waterfall/verification.md 및 계획 확인. 제품 소스·기존 테스트·계획·상태·Git 변경 없음.

### 2. 수락 조건과 설계 검토

| ID | 원본 요구사항·설계 | 코드·테스트 위치 | 확인 방법과 실제 결과 | 판정 |
| --- | --- | --- | --- | --- |
| M8-01a,b | 다중 소속과 그룹 유형·이동 | domains/hr, scripts/test/nowjs-vite.cjs checkM8Groups/checkM8HrManagement | 실제 JAR 근거 final-jar-core/jar.json PASS 확인, 독립 단위 검사 PASS | 부분 검증 |
| FLM | 활성 문서/block/chunk 제거 | 최신 품질 기준→HEAD 삭제 목록, 활성 DBML와 후속 설계 분리 | 승인된 24개 삭제 및 연계 변경 범위 확인. A2UI 문서 검사기 단언 제거는 폐기 동작에 해당 | 부분 검증 |
| M8-02a,b | 권한 회수와 기존 정책 차이 | domains/am, checkM8Am, 단계3 | 최종 JAR 두 탭의 권한 회수/회복 근거 PASS 확인. 기존 정책 차이는 #335 승인으로 분리 | 부분 검증 |
| M8-03a,b | 회사 격리 및 Client, M0 입력/산출물/로더 실측 | domains/management/company.ts, checkM8Company, docs/reference/now-js-migration.md:141-142,192 | 회사별 field/compOid 계약 확인, JAR 10개 화면과 링크 원복 PASS 근거 확인. Handlebars 고정 재빌드·회사 정보 렌더링 및 기존 CT 개별 JS 직접 GET/menu POST/로딩 대조 근거 없음 | FAIL |
| M8-04a,b,c | 설정·감사·동기화 | domains/management/share.ts, checkM8Share | 최종 JAR 공통 변경·원복 3건 PASS 증거 확인. 기존 서버 URI/IP 및 Sync 실행 공백은 #336/#337 승인 분리 | 부분 검증 |
| M8-05a,b | 검토자/일반 사용자, 초안 비노출, 게시·복원 | checkM8Cms, scripts/test/browser.cjs cms, CmsMenuAccessTest | 최종 CMS JAR PASS 및 CMS 공식 E2E PASS 증거 확인. 일반 계정의 동일 문서/이전 Revision GraphQL 실제 거부 시험 없음. 공개 endpoint #338은 승인 분리 | FAIL |
| 공통 | 실제 JAR 키보드·초점·좁은 화면·ko/en | scripts/test/nowjs-vite.cjs | ko-KR context만 생성, M8 신규 업무 화면 실제 JAR 키보드·초점·좁은 화면·양 언어 검증 증거 미확인 | FAIL |

### 3. 검사와 회귀 비교

| 구분 | 실제 명령·방법 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 | 근거·판정 |
| --- | --- | --- | --- | --- | --- | --- |
| 필수 | git diff --check 최초 기준 HEAD | 2 | - | 1 | 0 | build.gradle:253 trailing whitespace, 최초 기준→최신 병합 기준에 이미 유입 |
| 필수 | git diff --check 최신 병합 기준 HEAD | 0 | 전체 후보 | 0 | 0 | #331 자체 변화 공백 위반 없음 |
| 필수 | pnpm run typecheck, lint, format:check | 0 | 3 | 0 | 0 | 독립 직접 실행, Node 도구 경로 task328, 기존 오프라인 캐시 |
| 필수 | pnpm run test | 0 | 128 | 0 | 0 | Vitest 19 파일, 128 사례, 16:28:36 실행 |
| 필수 | waterfall final (주관자 실행 결과 직접 열람) | 비정상 | 84 | 1 | 0 | build/331/final-gate.log, test_domains.DomainTests.test_registry_covers_every_domain_root_and_loads_explicit_test_sources, 미등록 now-flm |
| 증거 대조 | 최종 선택 JAR 및 CMS JAR JSON, CMS 공식 E2E summary | - | 3 | 0 | - | result/status PASS 확인, 독립 재실행은 아님 |

### 4. 결함과 재검증

| 결함 ID | 심각도·차단 여부 | 위치와 재현 방법 | 기대값·실제값 | 이전 회차 대비 결과 |
| --- | --- | --- | --- | --- |
| DEF-01 | 차단 | git diff --check 최초 기준 HEAD | 공백 위반 0, 실제 build.gradle:253 1개. 사용자 승인 병합으로 유입 확인 | 신규 |
| DEF-02 | 차단 | scripts/quality/test_domains.py:18, final-gate.log | 모든 활성 루트 registry 등록, now-flm 누락으로 85 중 1 실패 | 신규 |
| DEF-03 | 차단 | checkM8Company 및 단계4 보고·M0 추적 문서 대조 | 고정 Handlebars 재빌드 및 회사 렌더링, CT 개별 JS GET/menu POST·로더 근거 필요. 선택 앱 관리 회귀만 관측 | 신규 |
| DEF-04 | 차단 | checkM8Cms 및 scripts/test/browser.cjs | 검토자와 일반 사용자 동일 CMS 문서/Revision 확인, 현재 admin 및 reviewer 성공만 실제 시험 | 신규 |
| DEF-05 | 차단 | nowjs-vite.cjs 및 단계 보고 대조 | 신규 업무 실제 JAR 키보드·초점·좁은 화면·ko/en 근거 필요, 현재 확인되지 않음 | 신규 |

### 5. 추가 테스트와 미검증 항목

독립 frontend 검사 직접 실행 완료. Gradle과 JAR 독립 재실행은 주관자 누적 게이트와 충돌 방지 지시 및 결함 해소를 위해 보류했다. #335~#338 사용자 승인 후속의 서버 동작은 해당 이슈 범위다. 위 명시 수락 조건과 품질 registry 결함 해소 뒤 새 HEAD/트리로 전체 대상 재검증이 필요하다.

### 6. 회차 판정

- 검증 HEAD 7751ce8d88a4dbdb448db65c348d3d120c7c1b71 · 트리 19e17940bd7bd0d3d65b5da2cef55a96638f383d
- 판정 FAIL

필수 자체 누적 품질 검사 실패 및 원본 수락 조건의 미확인 근거가 있어 최종 승인 요청 전에 주관자가 보강하고 새 후보로 재검증해야 한다.
## 검증 2회차 · FINAL

### 1. 대상과 독립성

- GitHub NowOne/now-msa [#331](https://github.com/NowOne/now-msa/issues/331), 공식 원문 build/331/issue.json, #320/#334 통합 참조. Full HIGH, BATCH, 6단계 종료 후 재검증. 구현 미참여 별도 검증자 independent_final, 2026-12-19 17:01~17:10 KST.
- D:/nowworks/wt/task331/now-msa, local/task331. 최초 기준 243faf1581467af433617158005205504e0f1e1c, 최신 병합 기준 62424eaee323312901bfbf1508786c8dfb2ca43a, 재수집 품질 기준 db1ebd703900534ae950e8c1c6e198edd9fc32e3(트리 4a81daf0fb8bc2c0c80be98e5219550bb5dbea2c). 마지막 기준 변경은 품질 도메인과 FLM 샘플 시험 2개 파일, 제품 변경 0. 검증 HEAD f8a33c3af203721beb982883d9f067d896b5a4cc, 트리 d5d086eabc3547e8b2b63006bdadf689ebfd13fa. 시작·종료 해시 일치, 인덱스·실제 파일 diff quiet 0, 미추적 파일 0.
- 이전 회차 7751ce8… 이후 9개 파일 보강(테스트·품질·문서와 공백 복구). 사용자 승인 FLM 정리, orgYn=N, #335 권한, #336 URI/IP, #337 Sync, #338 공개 preview 후속 범위를 적용했다. .agents/skills/verify/SKILL.md 및 검증 규정에 따라 검토·직접 검사했으며 제품·기존 테스트·상태·계획·Git 변경을 수행하지 않았다.

### 2. 수락 조건과 설계 검토

| ID | 요구·설계 | 확인 위치 | 관측 결과 | 판정 |
| --- | --- | --- | --- | --- |
| M8-01a,b | 다중 소속·그룹 유형·이동·보호 | domains/hr, checkM8Groups, checkM8HrManagement | 선택 JAR 독립 재실행에서 그룹 유형·이동·메모·보호 필드, HR 390px 키보드/초점/ko/en PASS | PASS |
| FLM | 문서/block/chunk 제거와 파일·첨부 유지 | 최신 병합→HEAD 삭제 범위, 활성 DBML와 후속 설계, DefaultFlmFileInterServiceTest | 신규 파일/첨부 3개 테스트 직접 실행 PASS; 이전 제거 근거 및 현재 품질 등록 일치 | PASS |
| M8-02a,b | 메뉴·자원·권한 회수/회복 | checkM8Am, final-repair-core-5/jar.json | 2탭 데이터 제거, GraphQL 읽기/쓰기 거부, 재부여 2탭 회복, fixture 복원 true. 정책 차이는 승인 #335 | PASS |
| M8-03a,b | 회사 격리·Client, Handlebars/CT 이전 계약 | checkLegacyCompanyAndCt, checkM8Company, migration reference | 실제 회사 A/oid 렌더링, escaping, 상위 CT GET/menu POST/loader 200, 개별 4 후보 GET500 POST403 메뉴0 script0. 링크 2개 및 이름 변경 원복. 고정 esbuild 독립 재빌드와 원본 해시 동일 | PASS |
| M8-04a,b,c | 설정·감사/캐시·IP와 Sync 이관 | checkM8Share, final-repair-core-5/jar.json | 공통 코드·감사 설정·IP 메타데이터 3건 변경 원복 확인, 기존 Share 캐시·감사 회귀와 사례 근거 확인. 서버 URI/IP·제품 Sync 이행은 승인 #336·#337 | PASS |
| M8-05a,b | CMS 조회·검토·게시·복원, 비공개 노출 0 | checkM8Cms, 독립 JAR JSON 및 CMS 서비스 결과 | 13 화면, 일반계정 case proof403/selected500 및 동일 문서/진행 전 revision GraphQL 모두 ACCESS_DENIED/행0. 별도 reviewer 동일 문서/이전 revision 읽기·승인, 초안과 live 보존/발급·폐기/게시/복원 PASS. 공개 검증 endpoint #338 및 M9 편집·첨부 의존을 승인대로 유지 | PASS |
| 공통 | 실제 JAR 키보드·초점·390px·ko/en·재진입 | checkManagementAccessibility, 두 최신 JAR JSON, independent-final-cms/jar.json | AM 역할, CT Client, Share code, CMS content 모두 390px·Enter/Space·focus·heading 양 언어·재진입, HR 390px 키보드/초점/한영 대조 PASS | PASS |

### 3. 검사와 회귀 비교

| 구분 | 실제 명령·방법 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 | 근거 |
| --- | --- | --- | --- | --- | --- | --- |
| 독립 | git diff --check 최초 기준 HEAD 및 트리 확인 | 0 | 범위 일치 | 0 | 0 | 최초 기준 공백 위반 해소 및 시작/종료 후보 일치 |
| 독립 | pnpm run typecheck; lint; format:check; test | 0 | 3 검사 및 Vitest 128/128 (19 파일) | 0 | 0 | Node 도구 task328, 오프라인 기존 cache, 17:02:18 실행 |
| 독립 | python -B -m unittest discover -s scripts/quality -p test_*.py | 0 | 85/85 | 0 | 0 | FLM registry 포함 |
| 독립 | python -B scripts/check-docs.py | 0 | 234페이지, 7664 링크 | 0 | 0 | 출력 오류 0 |
| 독립 | esbuild 0.25.5 고정 입력·옵션으로 격리 재빌드 | 0 | 동일 SHA-256 | 0 | 0 | build/331/handlebars-bundle/independent-final.min.js/원본 LF 정규화 eaa6bda56902af87edc063379014005575088f18266422b8203fda8b90bc083c, 입력 ce345d2bb9b1db1e3807059f15449a0e20f82562a393157c87a1d8b3a145d6e7 일치 |
| 독립 | Gradle FLM 및 CMS 지정 테스트 --rerun --offline | 0 | 60/60 | 0 | 0 | build/331/independent-final-services.log 및 JUnit XML. DefaultFlmFileInterServiceTest 3; CmsContentTransactionIntegrationTest 11; CmsPreviewTokenIntegrationTest 13; CmsRouteResolveIntegrationTest 13; CmsWebhookDeliveryIntegrationTest 6; CmsPubEventWorkerIntegrationTest 8; CmsWebhookWorkerIntegrationTest 6 |
| 독립 | 실제 선택 app JAR NowJsViteJarTest --rerun, NOWJS_M8_GROUPS/CMS true | 0 | 1/1 (packagedViteSampleUsesExistingDepartmentQueries(Path)) | 0 | 0 | build/331/independent-final-cms.log 및 independent-final-cms/jar.json; 위 HR·CMS 실제 시나리오/접근 부정 확인 |
| 비교 | 누적 품질 기준선 및 final 증거 직접 대조 | 0 | 기준 1131/1131; final full1 1131/1131, full2 1131/1131, contracts 14/14, boundaries 11/11, probes 71/71 | 0 | 0 | aiworks/quiality/2026-12-19/hyper-waterfall/16-32-47_all/2026-12-19_16-38-37_baseline/evidence.json 및 2026-12-19_17-06-58_final/evidence.json; final commit/tree 일치, trend PASS |
| 비교 | 실제 선택 core/CMS 보강 및 공식 E2E 근거 | 0 | core PASS, CMS PASS, HR·tenant·CMS·A2UI 4/4 | 0 | 0 | final-repair-core-5/jar.json, final-repair-cms-6/jar.json, 단계 6 기록 및 build/test-evidence 공식 summary.json |

### 4. 결함과 재검증

| ID | 1회차 결함 | 재검증 결과 |
| --- | --- | --- |
| DEF-01 | 최초 기준 diff --check 공백 | 전체 diff check 0, 해결 |
| DEF-02 | FLM registry 누락 및 품질 도구 실패 | 품질 도구 85/85, FLM 3/3, 누적 final 모든 run PASS, 해결 |
| DEF-03 | Handlebars·CT 실측 누락 | 고정 재빌드 독립 해시 일치, legacy 회사와 CT 직접 GET/menu POST/script 대조, 개별 4 후보 미등록 근거 확인, 해결 |
| DEF-04 | 일반 사용자 CMS 문서/이전 revision 실제 거부 부족 | 독립 JAR 재실행에서 일반 계정 GraphQL content/revision 모두 거부와 privateRows0, reviewer 동일 콘텐츠 및 이전 revision 읽기 성공, 해결 |
| DEF-05 | 실제 JAR 접근성·언어·재진입 근거 부족 | 새 테스트 단언과 core/CMS 실제 JSON 확인, 독립 HR/CMS 재실행 PASS, 해결 |

### 5. 추가 검사 및 미검증 항목

독립 검증은 기존 JAR 선택 경로와 격리 H2 데이터를 사용했다. 사용자 승인에 따라 기존 URL과 GraphQL 권한 판정 차이(#335), Client URI/IP 검사(#336), 제품 Sync 실행기(#337), 공개 CMS preview 검증·렌더링(#338)을 각 후속 이슈 범위로 유지한다. 이 서버 기능 미구현을 PASS로 집계하지 않았다. 외부 SSO 서버·운영 데이터와 M9 전문 편집/첨부 기능은 해당 범위의 후속 검증으로 남긴다. 일반 계정 CMS 직접 URL 500과 CT 없는 개별 경로 GET500/POST403은 현 서버의 실측 결과로 기록했으며, 사용자 승인 서버 정책을 준수했다.

### 6. 회차 판정

- 검증 HEAD f8a33c3af203721beb982883d9f067d896b5a4cc · 트리 d5d086eabc3547e8b2b63006bdadf689ebfd13fa
- 판정 PASS

1회차 차단 결함 5개 해결, 회귀 기준선 및 누적 최종 품질 검사 PASS, 독립 직접 검사와 증거 대조에서 새 차단 결함을 확인하지 않았다. 이 판정은 검증한 후보 및 승인된 범위에 효력이 있으며 최종 승인과 통합은 작업 주관자가 처리한다.
