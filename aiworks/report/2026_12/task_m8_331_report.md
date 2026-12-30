# #331 M8 업무별 확대 결과보고서 (Full HIGH · BATCH)

[#331](https://github.com/NowOne/now-msa/issues/331)은 #320 전체 마이그레이션 및 #334 R1~R5 보완을 기준으로 HR·AM·회사·Client·공통·CMS 선택 앱을 확대했다. 작업지시자가 승인한 FLM 문서·블록·청크 제거와 기존 서버 정책 유지 범위를 적용했다. 최종 품질 및 독립 FINAL 2회차가 PASS했다. local/devel 통합과 병합 SHA의 추가 검증 승인을 요청한다.

## 수행 결과

| 단계 | 검증 결과와 업무 범위 | 변경 근거 |
| --- | --- | --- |
| HR | 사용자·일반 소속·부서·그룹·VG, 대표 소속 보존, 이동 제약, 부분 수정, 기본 화면 복귀 | 6be57f57e |
| FLM | 활성 문서·블록·청크 구현 및 UI 제거, 후속 설계 분리; 파일·첨부와 활성 모델 5개 | bdf6951d3, 453202614 |
| AM | 10개 관리 화면, 역할·권한·자원·조건, 두 탭의 권한 회수·복구 및 직접 GraphQL 거부 | 693d67233 |
| 회사·Client | 10개 화면, 현재 회사 격리, Client URI·기존 계정 연결 변경 및 원복, 기존 회사와 CT 로더 | 19e1f4e83 |
| 공통 | 9개 화면, 코드·설정·IP 변경/복원, 캐시·인증·감사 비밀 제외 | 970fdbeeb |
| CMS | 13개 화면, 초안/게시/검토·Revision 분리, 이전 버전 복원, 토큰 발급/폐기, 별도 검토자와 일반 계정 | 7751ce8d8 |
| 재검증 | FLM 품질 등록 및 3개 계약 시험, 기존 번들 고정 재빌드, CT 경로와 390px 실제 앱, CMS 권한 부정 사례 | db1ebd703, f8a33c3af |

## 검증

- now-js Vitest 128/128, #334 R1~R5 Chrome 회귀 26/26, typecheck/lint/format/app+lib+sample/consumer PASS.
- 선택 JAR 핵심 HR·AM·회사·공통 및 CMS 각각 PASS, `build/331/final-repair-core-5/jar.json`, `build/331/final-repair-cms-6/jar.json`. 기존 회사 A 렌더링, 고정 Handlebars 번들 LF SHA-256 동일, CT 직접·메뉴 POST 및 로더. 개별 CT 경로는 메뉴·개별 JS 호출 0, GET 500·POST 403. CMS 조회 전용 일반 계정의 proof 403·직접 URL 500·GraphQL content/revision ACCESS_DENIED·비공개 행 0, 별도 검토자 조회/승인 성공. 실제 HR·AM·CT·공통·CMS 390px, 키보드 선택·초점·ko/en.
- 공식 E2E HR·tenant·CMS·A2UI 4/4 PASS, CMS 서비스 57/57, Share 캐시/감사 19/19, A2UI 163/163 및 59개 화면, 최소 JAR 조립 및 HR 인증·접근 거부·로그아웃·퇴직 검증 PASS.
- 문서 234페이지·7664링크 오류 0, 품질 도구 85/85 PASS. 기존 기준 1128/1128, FLM 품질 등록 복구 후 기준 1131/1131 PASS. 최초 FINAL 1회차 FAIL과 품질 BLOCKED를 보고서에 보존했다. 결함 수락 재검증 및 단계 품질 PASS.
- 누적 FINAL PASS. 11개 도메인 전체 1131/1131 PASS 두 회, 계약 14/14, 아키텍처 경계 11/11, 표본 71/71, 실패·건너뜀 0, 품질 Python 85/85. FLM 대표 클래스 명령 49/49 및 변이 6/6 검출. 근거 `aiworks/quiality/2026-12-19/hyper-waterfall/16-32-47_all/2026-12-19_17-06-58_final/evidence.json`. 독립 FINAL 2회차 PASS. 별도 검증자 직접 FLM 3/3와 CMS 서비스 57/57, 실제 HR+CMS 관리자 JAR 1/1 및 frontend·문서·품질 도구·고정 Handlebars 독립 재빌드 PASS. 최초 기준 diff --check 0 및 검증 전후 HEAD/tree 일치.

## 승인된 미구현·후속 이슈

- [#335](https://github.com/NowOne/now-msa/issues/335) 기존 메뉴/직접 URL/A2UI와 GraphQL 권한 판정 및 CMS 직접 URL 오류 응답의 정합성.
- [#336](https://github.com/NowOne/now-msa/issues/336) Client URI·IP 실제 허용/거부 서버 검사.
- [#337](https://github.com/NowOne/now-msa/issues/337) 제품 Sync 실행기·중복 실행 방지·제어 계약.
- [#338](https://github.com/NowOne/now-msa/issues/338) 공개 미리보기 토큰 검증 및 draft 렌더링 엔드포인트.
- CMS 전문 편집·첨부는 [#332 M9](https://github.com/NowOne/now-msa/issues/332) 의존 범위. SSO 실서버, 외부 AI 및 운영 데이터는 기존 후속 조건이다. 기존 서버 범위에 해당하는 위 작업은 실제 PASS 집계에서 제외하여 추적한다.

## 작업 후보 및 통합

- 작업 브랜치 local/task331, 검증 HEAD f8a33c3af203721beb982883d9f067d896b5a4cc, tree d5d086eabc3547e8b2b63006bdadf689ebfd13fa.
- 최초 기준과 전체 변경 검토, 일반 소속 orgYn=N, 750파일·60커밋·900분 승인 및 서버 정책 유지 결정을 계획에 기록했다.
- [독립 검증 보고서](../../working/2026_12/task_m8_331_verify.md), [수행계획](../../plans/2026_12/task_m8_331.md), [단계6](../../working/2026_12/task_m8_331_stage6.md).
- 승인 후 local/devel squash 통합 및 병합 SHA에서 성공·실패 및 소비자 회귀 검증을 수행하고, 종료 승인 후 #331을 닫는다.

## local/devel 통합 및 병합 SHA 검증

작업지시자는 Telegram 승인 요청 ce836267-9a51-4bef-8d86-1fa14a70346e에 `승인`으로 답했다. 통합 커밋 14f5235a7afc8dd9e41f7c39a952e1e0dc8b2042, 트리 9aca31a88418fd817fa91eaff7b3ebe451b3b093. 승인된 작업 브랜치 10dd76568과 Git 트리 동일. 원본 저장소의 사용자 변경 AGENTS.md와 Telegram 브리지 경로는 별도 사용자 변경으로 보존했다.

- 병합 기준 qualityFull 1131/1131, 147 테스트 클래스 결과 XML의 실패·오류·건너뜀 0. 품질 도구 85/85 PASS. 문서 234페이지·7664링크 오류 0.
- 병합 기준 now-js 단위 128/128, typecheck/lint/format, app/lib/sample build, 독립 소비자, #334 Chrome 26/26 PASS. 첫 codegen 확인은 checkout CRLF로 실패해 Git의 LF 원본과 일치하도록 27개 파일을 복원했다. 소스 Git diff 0 확인 뒤 정상 재실행했다.
- 선택 JAR 핵심 및 CMS 2/2 PASS, `build/331-integration/core/jar.json`, `build/331-integration/cms/jar.json`. 제거 FLM 타입·자산 0, 활성 파일·첨부 항목 168. JAR SHA-256 74690ba04a4f059389eb9261da487cad62d9ef85018ea36054458248c1017a7f.
- 최소 JAR 조립·격리 HR 로그인/접근 거부 10종/로그아웃/퇴직 PASS. 공식 E2E HR·tenant·CMS·A2UI 4/4 PASS, 실패·누락·건너뜀 0. 근거 `build/test-evidence/20261219-171941-3815b6c1/summary.json`, `20261219-172015-a272ce64/summary.json`, `20261219-172057-3854c413/summary.json`, `20261219-172131-ea8f87dd/summary.json`. 원본 로그 `build/331-integration/`.
- 사용자 승인 범위의 로컬 통합 검증 완료. 후속 이슈 4건 OPEN 유지, #331 종료 승인은 별도 요청한다.

## 종료

작업지시자 Telegram 종료 승인 e2c1521c-09e1-457f-8e87-b03eca5fbffc. #331 CLOSED/COMPLETED 확인, [통합 검증 종료 코멘트](https://github.com/NowOne/now-msa/issues/331#issuecomment-7863852863). #320 OPEN 및 승인 범위 11/13 단계 완료 갱신, #335~#338 OPEN 확인. 10개 업무의 승인 범위를 완료하고 M8-04c는 #337에 이관했다. 작업 브랜치와 검증 증거를 보존한다.
