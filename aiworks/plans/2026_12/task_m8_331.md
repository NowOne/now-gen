---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m8_331.md §2'
  budget: {max_minutes: 900, max_files: 750, max_commits: 60}
  forbidden: '운영 DDL · 승인 범위 밖 Issue 조작 및 병합 · 승인 범위 밖 서버 Java/DB/Schema 및 기존 base 변경 · dist/js 직접 수정'
quality:
  domains: [all]
---
# #331 M8 업무별 확대 수행계획

## 1. 최초 승인과 기준

작업지시자 요청 “#320과 #334 통합 검증 결과를 참고해서 #331 M8을 BATCH 모드로 진행해줘.” 2026-12-19 KST. [#331](https://github.com/NowOne/now-msa/issues/331) OPEN, Full HIGH, 11개 작업. [#320](https://github.com/NowOne/now-msa/issues/320) M0~M7 10/13 및 [#334 통합 검증](https://github.com/NowOne/now-msa/issues/334#issuecomment-7859896078) R1~R5 5/5 완료. 기준 local/devel 243faf1581467af433617158005205504e0f1e1c에 #334 통합 b7da3048c5bc14a66d4c12175f8b85f318bf92c8이 포함됨을 확인했다. 이후 FLM 재적용이 있으므로 전체 기준선을 새로 실행한다.

## 2. 허용 범위

- 신규 화면의 업무별 소스·테스트·다국어·GraphQL 조회 계약은 now-ui/now-js/src/domains 내 HR, AM, 회사·CT·로그인, 공통·동기화, CMS에 한정한다. 기존 app.ts, main.js, session/session.ts, network/transport.ts, route/state.ts, a2ui 및 ui/tree·grid의 재사용 경로는 수락 조건에 필요한 변경만 포함한다.
- 선택 화면 진입은 기존 관리자 템플릿의 별도 선택 분기를 재사용한다. 서버 수정이 필요하면 영향과 파일을 확인하고 추가 승인을 받는다. 신규 WebUI JS 원본, 운영 데이터와 DB, 권한 정책 자체의 변경은 제외한다.
- 이 계획과 구현계획, 오늘 할 일, aiworks/working/2026_12/task_m8_331_stage1~6.md, 동일 접두사의 독립 검증 문서, probe.cjs와 결과보고서, PRD STATUS의 수락 상태 기록, 로컬 상태·실행 출력.
- 각 업무는 기존 메뉴·직접 URL·A2UI의 조회·편집·필터를 대조한 뒤 구현하며, 실제 변경 전 구체적 파일 목록·수락 조건·테스트를 확정한다. 750파일·60커밋·900분을 초과할 전망이거나 외부 계약이 필요할 경우 보류한다.

## 3. 단계와 검증

| 단계 | 수락 조건 | 실측과 복원 |
|---|---|---|
| 1 | M8-01a,b HR 사용자·소속·DEPT/VG | 다중 소속 일부 필드 변경, 이동 금지/허용, 관계 OID 및 계정 보존, 화면별 기본 복귀 |
| 2 | FLM 문서·블록·청크 잔여 제거 | 활성 코드·UI·계약·문서·이슈 정합, 파일·첨부 회귀 |
| 3 | M8-02a,b 메뉴·자원·역할 | 메뉴·URL·GraphQL·A2UI 동일 계정 비교, 두 탭 권한 회수/복구 |
| 4 | M8-03a,b 회사·Client·로그인 | 회사 이전 상세와 캐시 차단, CT 기존 JS 사용처/URI/계정 검증, 고정 Handlebars 번들 대조 |
| 5 | M8-04a,b,c 설정·캐시·IP·동기화 | 격리 변경·원복·감사 및 중복 실행 방지 |
| 6 | M8-05a,b CMS | 초안·게시·검토·Revision 분리, 격리 복원·토큰·웹훅. M9 편집/첨부 의존이 확인되면 해당 작업 보류 |

실제 JAR 키보드·초점·390px·재진입·ko/en, 공식 HR·A2UI·tenant·CMS E2E, 기본/표본/선택 JAR과 기존 자산 해시 비교. R1~R5 회귀 26건, Vitest 109건, 전체 품질 1,128건 및 실제 JAR 13건은 비교 근거이며 신규 기준선을 대신하지 않는다. 알려진 제한 HR HTML 500과 비루트 favicon 404, SSO 실서버 후속 검증, 모의 AI의 실제 환경 미검증을 보존한다.

waterfall.py baseline → 단계별 stage → final → report. fixture 격리와 실제 실행 결과를 구분하고 독립 FINAL PASS 전 최종 승인 요청·통합을 진행하지 않는다.

## 4. 기준선 형식 수정 추가 승인

2026-12-19 12:30 KST 기존 FLM 재적용 커밋의 관리자 모듈 FileHttpContractTest.java 형식 위반에 대해 사용자가 “허용하고 BATCH 계속”으로 승인했다. 허용 범위는 now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java 단일 파일의 Spotless 형식 수정과 기준선 재검사다. 업무 로직·테스트 계약은 그대로 둔다. 첫 시도는 계획 문서를 실행 중 기록하면서 후보 변경으로 BLOCKED였다. JUnit 1128/1128은 통과했으며 관리자 spotlessJavaCheck 실패는 직접 재현했다.
검증된 형식 복구 커밋 2c30d0123095e7a8e55673c0cc07156def962542을 실제 재수집 기준으로 고정한다. 변경 전 제품 소스 차이는 0이며 FileHttpContractTest의 테스트 판정은 동일하다.


## 5. 후속 승인과 HR 구현 범위

- 12:35 KST 사용자 승인 “orgYn=N으로 일반 소속 등록, 대표 부서 변경은 기존 명시 업무로 유지 (권장)”. 모든 신규 일반 소속은 N으로 등록하고 대표 소속의 해제를 전송하지 않는다.
- 12:43 KST 사용자 승인 “최대 80파일·8커밋으로 확대하고 BATCH 계속 (권장)”. 120분 기준은 유지한다.
- HR 선택 연결: 기존 adminHrGroupUser.html, adminHrVugroupUser.html 및 nowjs-vite.gradle 생성 조각의 페이지별 선택·복귀 경로, 코드 생성 스크립트와 GraphQL 메모 타입, scripts/test/nowjs-vite.cjs의 격리 JAR 회귀를 사용한다. 기존 WebUI 기본 JS, DB·스키마·서버 업무 코드 변경은 없다.

## 6. 최신 FLM 병합 및 재검증

작업지시자 승인 “devel/local에 이미 되어 있을 꺼야. devel/local merge 해봐.” local/devel 93621e85086bcd6bea3a23a5e654b68b0549b115의 FLM 의존성 추가를 병합한 f1450c72376f5aa6bbc91d9af11005177b9f9922에서 기준선을 다시 수집했다. PASS, 증거 aiworks/quiality/2026-12-19/hyper-waterfall/12-48-52_all/2026-12-19_12-50-52_baseline/evidence.json. 임시 보존한 M8 파일 20개를 복원 후 원본과 대조했다.

## 7. FLM 문서 분리 및 BATCH 재개

작업지시자 “local/devel에 FLM 수정 반영했어. 다시 merge하고 통합 검증 후 #331 BATCH 계속 진행해줘.” 2026-12-19 13:13 KST. local/devel bb8d17cab을 62424eaee323312901bfbf1508786c8dfb2ca43a로 병합하고, 변경 전 전체 기준선 PASS를 재수집했다. 근거 aiworks/quiality/2026-12-19/hyper-waterfall/13-14-31_all/2026-12-19_13-16-41_baseline/evidence.json. 보존한 HR 변경 20개 복원 및 내용 일치 확인.

## 8. FLM 모델·문서 기준 복구 승인

2026-12-19 13:23 KST 사용자 “승인, 후속 모델을 별도 보존하고 #331 BATCH 계속”. 현재 런타임에 없는 여섯 모델은 기존 관계를 포함한 원본 전체를 docs/db/design/flm-document-future.dbml에 옮겨 보존했다. 활성 docs/db/dbml/flm.dbml의 테이블은 다섯 개로 정합화했다. docs/modules/now-flm.md, docs/modules/README.md, docs/architecture/admin-runtime.md, docs/reference/graphql/domains.md, docs/db/README.md를 현재 코드의 참조와 동기화했다. 운영 DDL은 실행하지 않았다. 문서 검사 234페이지·7,681링크·오류 0, A2UI 카탈로그 검사 PASS.

## 9. 잔여 FLM 제거 및 예산 승인

사용자는 문서·블록·청크의 활성 구현을 모두 제거하고 이슈와 문서를 함께 정리하도록 명시했다. 150파일·12커밋·180분 확대 후 “자원 모두 5배 확대 승인”에 따라 750파일·60커밋·900분으로 변경한다. 별도 보관한 후속 설계와 현재 파일·첨부 기능을 유지하며, 승인된 FLM 코드·UI·설정·검증 및 #320·#331·#332 문서/이슈를 정리한다.

## 10. M8-02 권한 정책 결정

기존 서버 권한 정책 유지 및 후속 이슈 [#335](https://github.com/NowOne/now-msa/issues/335) 등록을 사용자가 승인했다. M8-02의 직접 URL·A2UI·메뉴와 GraphQL 판정 차이 실측을 보존하고 신규 앱 권한 회수·재부여 및 데이터 폐기를 수락 조건으로 검증한다. 품질 검사와 실제 JAR PASS에 따라 다음 M8-03으로 진행한다.

## 11. M8-03b Client URI·IP 검사 결정

기존 서버 범위 유지 및 별도 후속 이슈 등록을 사용자 승인했다. [#336](https://github.com/NowOne/now-msa/issues/336)은 `DefaultClientCheckInterService.checkClient`의 URI·IP 검사 구현을 추적한다. M8은 현재 지원되는 관리 UI 계약, URI·계정 연결, 회사 격리 및 기존 로그인 경로의 회귀를 검증한다.

## 12. M8-04c 제품 동기화 결정

사용자 승인 “후속 이슈로 등록하고 M8 계속”. 제품 동기화 실행기 및 실행 제어 계약은 [#337](https://github.com/NowOne/now-msa/issues/337)에서 후속 구현한다. M8은 현 서버에 존재하는 공통 관리 및 감사·CMS 기능의 선택 UI와 회귀를 수행한다.

## 13. M8-05b 공개 미리보기 및 렌더링 계약 결정

사용자 승인 “기존 서버 유지, 공개 엔드포인트는 후속 이슈로 등록하고 M8 계속”. 관리자 JAR에 없는 공개 토큰 검증·draft 렌더링 엔드포인트는 [#338](https://github.com/NowOne/now-msa/issues/338)에서 후속 구현한다. M8에서 현재 관리자 UI 및 서버의 리비전·게시·토큰 발급/폐기와 서비스 만료·경로 검증을 수행한다. 편집·첨부 전문 UI는 #332 M9의 해당 작업 기준에 연결한다.

## 14. 독립 FINAL 1회차 결함 복구

7751ce8d88a4dbdb448db65c348d3d120c7c1b71 독립 FAIL 및 final 품질 BLOCKED (16:33:54). FLM 선행 등록 누락을 제품 로직 변경 없이 격리 기준 커밋 db1ebd703900534ae950e8c1c6e198edd9fc32e3에서 품질 도메인·파일/첨부 계약 시험으로 복구했다. 새 기준선 1131/1131 PASS, 증거 aiworks/quiality/2026-12-19/hyper-waterfall/16-32-47_all/2026-12-19_16-38-37_baseline/evidence.json. 원복 가능성을 위해 최초 기준과 기존 1128건 결과를 보존한다. 이 기준을 작업 브랜치에 병합하고 기존 공백 위반 및 수락 증거 결함을 재검증한다.
