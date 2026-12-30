# #326 M3 공통 UI와 스타일 BATCH 결과보고

[#320](https://github.com/NowOne/now-msa/issues/320)과 [#326](https://github.com/NowOne/now-msa/issues/326)의 최신 본문·코멘트 및 #325 종료 근거를 확인했다. 관리자 신규 루트와 전용 Dialog의 스타일 격리, 필수 검색·읽기 전용·한글 조합과 조회 취소·오류 재입력·빈 결과를 구현했다. 실제 관리자 JAR과 기존/A2UI 입력을 검사하고 승인된 Full HIGH BATCH의 최종 검증 결과를 기록한다.

## 승인과 대상

- 최초 요청 “그럼 #320과 #326 이슈의 본문과 코멘트를 확인하고 #326을 BATCH 모드로 진행해줘.” [수행계획](../../plans/2026_12/task_m3_326.md), [구현계획](../../plans/2026_12/task_m3_326_impl.md).
- #320·#326 OPEN, 각각 댓글 0건. #325 CLOSED/COMPLETED 및 [통합 코멘트](https://github.com/NowOne/now-msa/issues/325#issuecomment-7830048950) 확인.
- 작업 기준 `f22bc8e87e5fd3c004db7b4e8a25fd587f69338f`는 #278 원복까지 반영했다. M2의 실제 인증·CSRF·권한·언어 및 역순 응답 검사를 해당 기준에서 재실행해 선행 조건을 재확인했다.
- 브랜치 `local/task326`, 독립 검증 대상으로 고정한 HEAD `5edd533b09c8905dd3861c47fbf9ff460ee4fd6d`, 트리 `3d89b97fa35a040d1100383d9321f8e547ed9b8a`.

## 단계별 결과

| 단계 | 결과 |
| --- | --- |
| [M3-01](../../working/2026_12/task_m3_326_stage1.md) `5ddf61f93` | 390px·1280px 기존/신규 관리자 셸에서 헤더 스타일 일치, 루트 너비/스크롤 동일, 외부 Dialog 초점 복귀와 재진입 PASS |
| [M3-02](../../working/2026_12/task_m3_326_stage2.md) `90575ac70` / `58aab2bed` / `5edd533b0` | 필수 부서, 초기 읽기 전용, IME 중 제출 방지, 진행·취소·오류 재입력·빈 결과 및 기존/A2UI 입력 검증 PASS |

## 실제 사용자 흐름

- 새 CSS는 부서 사용자 루트와 전용 `dialog[data-nowjs-dialog="department-search"]`에서만 적용한다. 390px 루트 폭/스크롤 350/350, 1280px 832/832. Dialog는 문서 body에서 표시하고 Escape 및 닫기, 페이지 숨김/복귀 시 연결을 관리한다. 팀에서 별도 글꼴 요청을 추가하지 않고 시스템 글꼴을 사용한다.
- 실제 Context Path `/nowjs-check`에서 기존 관리자 `bootstrap-icons.woff` HTTP 200 및 `bootstrap-icons` 적용, 재방문 transferSize 0 확인. 기존 CSS 대체 경로 `base/extlib/css/fonts/bootstrap-icons.woff`는 직접 GET 404였으며 정상 주 경로가 사용된다. 키릴 및 확장 키릴 문자는 플랫폼 `.SF NS`로 표시, 두 키릴 웹폰트 요청 0.
- 부서를 선택하지 않고 검색 시 필수 안내와 입력 초점. 부서 선택 전 직무 필터는 읽기 전용으로 두며 선택 후 기존 자동 조회를 유지한다. 취소 버튼은 진행 중에만 활성화하고 취소 후 늦은 데이터를 버린다. 검색 조건은 보존하고 오류는 재입력 시 안내를 갱신한다.
- jQuery 없는 Playground에서 Chrome CDP 실제 IME 조합·Enter 후 6행 유지, 입력 확정 후 1행, 빈 결과 확인. 실제 JAR 대역에서 조합 중 요청 0, 명시적 요청 3, 취소된 이전 응답 0, 오류 후 재입력과 busy 해제 PASS.

## 기존 의존성 대조

| 화면 | 실제 호출 및 로드 경로 | 결과 |
| --- | --- | --- |
| 일반 `/cm/login`, 관리자 `/adm` 로그인 | 네이티브 invalid 이벤트 각 2회, `base/js/admin.sign.form.js` | 필수 입력 미충족으로 제출되지 않음, validate.js 요청 없음 |
| 기존 HR 및 A2UI HR 등록 폼 | `jquery-validation/1.21.0/dist/jquery.validate.min.js`, `.valid()` false | 필수 오류, mutation 0 |
| 기존·A2UI `share-history` 날짜 범위 | `flatpickr/4.6.13/dist/flatpickr.min.css`, `.flatpickr-calendar`·rangeMode | 기존 `.datepicker.dropdown-menu` 미일치, bootstrap5-datepicker.css 요청 없음 |

최종 실측 `build/326/run-6440786538837721635/{app,root}.json`, 비교 화면 `legacy-390.png`, `app-390.png`, `dialog-390.png`, `legacy-1280.png`, `app-1280.png`, `dialog-1280.png`. 독립 실행 증거는 별도 검증 보고에서 확인한다. 기존 기준 JAR `a6bd538dd6538b70cf52c4eb0a483da55a08926d78bdf21f8bbbeae43c62351b`, 최종 앱 `4b24cbfd802909689f559f78aef01acf33f29add4156f4b46056ce0760a859c9`. 기존 base 535개·dist/js 4개·설정 및 HR 템플릿·페이지 JS 해시 일치.

## 검사 및 추적

- 기준선 1115/1115 통과, 두 단계 각각 전체 quick 320/320, gate 567/567, boundaries 10/10, architecture 3/3 PASS. 전체 FINAL Python 품질 시험 85/85, full1/full2 각각 1115/1115, contracts 14/14, boundaries 10/10, probes 68/68, 신규 실패·누락·건너뜀 0. 패키지 8개 명령, 단위 21/21. M2 실제 권한·취소·응답 검사, NowJsViteJarTest Context Path 앱 및 공식 HR E2E 1/1 재검증. HR 실행 `build/test-evidence/20261218-142957-355411ee/summary.json`.
- 기존 소비자 검사 최초 접근 이름 조회 실패를 고유 ID 및 명시적 한·영 접근 이름으로 바로잡고 도움말 표시를 검색 버튼과 구분했다. 수정된 실제 M3 및 기존 앱 Context Path 회귀 통과. 기존 검증 코드의 단언 변경 없음.
- 독립 1회차에서 격리 Java 시험 Runner의 Palantir 포맷 줄바꿈 1건을 FAIL로 기록했다. 제품 소스·앱 JAR에 변화 없이 동일 표현의 줄바꿈을 수정해 두 번째 단계 품질과 전체 FINAL을 재실행했다. 2회차 포맷에서 추가 위반 한 건이 드러나 격리 사본 전체에 프로젝트 formatter 적용 및 재검사 PASS를 먼저 확인했다. 그 사본을 그대로 반영하여 3회차 단계·전체 품질과 독립 검증을 수행했다.
- 문서 232페이지·7606링크 오류 0, Graphify 53111노드·132124엣지 갱신 완료.
- 품질 FINAL 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/14-09-13_all/2026-12-18_14-55-05_final/evidence.json`.
- [독립 검증보고서](../../working/2026_12/task_m3_326_verify.md).

## 독립 FINAL 및 Batch 예산

- 1회차·2회차 실제 기능/회귀 PASS, Java 격리 Runner 포맷 각 FAIL. 포맷터 전체 적용 사본을 검증하여 제품 변경 없이 수정했다. 3회차 독립 FULL PASS, Runner 포맷 위반 0. 실제 M3ViewTest·M2AuthorizationTest·NowJsViteJarTest 각 1/1, HR E2E 1/1. 390/1280 실제 비교 이미지 및 실측은 `build/326/run-11489866298925491237/`에도 보존했다. 독립 로그 `build/326/independent-3/`, HR 실행 `20261218-145857-de8e445d`.
- 최초 이슈 확인 14:05:52 KST, 최종 독립 검증 14:59 KST. 승인 대기나 외부 수동 단계 대기 없이 약 55분 실행, 결과 기록 포함 18파일·5커밋. 기본 실행 예산 120분·35파일·6커밋 이내.
- 작업 트리의 실제 후보와 검증 전후 인덱스가 일치한다. 최종 승인 및 통합 대기상태이며 #326 OPEN, #320 M3 미체크 상태를 유지한다.

## 복원 및 후속

선택 앱 플래그와 신규 루트 적용을 해제해 기존 셸·검색·초점·폰트 요청으로 복귀한다. 회사 전체 전환/암호화, 정식 Grid·Tree·페이지 조합, A2UI 카탈로그 확장은 후속 범위이다. REQ-041 전체 수락 판정과 통합은 작업지시자 최종 결과 승인 후 진행한다. #326 및 #320의 공식 상태는 통합 검증 뒤 갱신한다.

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

2026-12-18 작업지시자는 최신 local/devel에 #326을 병합하고 변경 영향까지 검증한 뒤 #326 종료·코멘트 및 #320 현황 갱신을 승인했다. 최신 기준 `f22bc8e87e5fd3c004db7b4e8a25fd587f69338f`는 #278 원복을 포함하며 최초 및 독립 검증 기준과 일치한다.

- 통합 커밋 `9fcb65e65dd45ce48291caadcc077a7c265e5a4b`, 트리 `3ca5ec344a1a311c305544e6a2541e9f94c48e9f`. 승인 후보 `1396a92e3e2bb760e470ec9bdcdc8f518225f25f`와 동일 트리이며 검증 PASS 뒤 local/devel을 원자적으로 전진시켰다.
- 실제 M3ViewTest 1/1, jQuery 없는 Playground 실제 IME·required·readonly PASS. Context Path의 390/1280px 신규 루트 폭 350/832px와 스크롤 폭 일치, 기존 셸 유지, 외부 다이얼로그 초점 복원 및 재마운트 확인. 기존 primary icon 200, 기존 fallback URL 404, Cyrillic 시스템 폰트. 실제 일반·관리자 로그인 invalid 각 2회, 기존·A2UI HR jQuery Validation false 및 mutation 0, flatpickr CSS/DOM 확인. 근거 `build/326/run-8538975897199959266/{app,root}.json`, `build/326/m3.xml`, `build/326/standalone.json`.
- M2AuthorizationTest 1/1 PASS. 정상 6행·빈 0행, 제한 직접 GraphQL ACCESS_DENIED, 세션 제거 NOT_LOGIN, 비test CSRF 헤더 누락 403, 언어·선택·필터·역순 응답 확인. 제한 페이지 GET 500은 선행 검사와 동일. 근거 `build/325/run-11140402530766560532/{app,csrf}.json`, `build/326/m2.xml`.
- JAR 신규 앱 SHA256 `30928819cbb7f694fb70b1fbdc71d70d197d93c5f036ee07089fade972bcea70`, 표본 `06aa6778502ee443379b306a4cd9dc9ce59b02d7601c4b3836bfec86b9a068f0`, 기본 `1d049caa97999af321bb5f5709e824a086d00abfead2792ce89979950aa04555`. 세 JAR의 기존 base 535개 및 JS 번들 4개, 설정·HR 템플릿·페이지 JS 해시 일치. 신규 앱 자산 2개는 독립 검증 앱과 동일. 신규 앱 Context Path·기존 표본·기본 NowJsViteJarTest 3/3 및 브라우저 응답 해시 대조 PASS. 기본 기존 관리자·A2UI 6→1. HR E2E 1/1, 실행 `build/test-evidence/20261218-151147-85eceb72/summary.json`.
- 패키지 8개 명령, Vitest 21/21 및 독립 JS·TS 소비 PASS. qualityFull 1115/1115, 실패·오류·생략 0, 근거 `aiworks/quiality/2026-12-18/gate/15-10-24_all_qualityFull/summary.json`. qualityArchitecture PASS. 문서 232페이지·7606링크 오류 0, Graphify 53129노드·132145엣지 갱신 완료. 소스 생성 작업 없음.
- 격리된 통합 작업 트리에서 검증했고 원본 저장소의 `login_verify` 브랜치 및 미커밋 작업을 보존했다. 원격 브랜치 push 없음.
- 공식 [#326](https://github.com/NowOne/now-msa/issues/326#issuecomment-7832053067) CLOSED/COMPLETED, M3 두 항목 체크와 완료 코멘트 확인. [#320](https://github.com/NowOne/now-msa/issues/320) M3 완료 체크 및 통합 진행 근거 갱신을 재조회로 확인했다. #327은 다음 단계이며 REQ-041 전체 완료 판정은 후속 조건 검증과 승인 뒤 진행한다.

<a id="m0-m3-remediation-final"></a>

## M0~M3 전체 독립 재검증 개선 — 2026-12-18

작업지시자는 #327을 보류하고 이전 독립 평가의 V326-01~07을 모두 반영하는 BATCH 개선 및 전체 독립 재검증을 승인했다. 최신 `local/devel` `a614cf8c936145b6ad95c72a96144e0aa87f0f2e`에서 별도 `local/task326-remediation` 작업으로 수행했다. 제품·검증·문서 개선 및 공식 정합화 초안 완료, 구현 미참여 독립 FINAL PASS. **개선 후보에 대한 작업지시자 최종 통합·이슈 갱신 승인을 기다린다.**

| 개선 사항 | 적용 및 검증 결과 |
| --- | --- |
| V326-01 테마 대비 | 지정 관리자 테마 우선 및 OS 독립 실행. 실제 light/OS dark 제목·초점 대비 1.6464→6.7384, dark 테마 7.6733, Dialog와 모든 네 교차 조합 확인. |
| V326-02 메시지 설계 | i18next 25.0.2 독립 인스턴스, 공통·오류·HR 언어별 JSON 이름공간, 업무 번들 등록과 기존 키·치환·누락·원문 보존. 관련 단위와 실제 언어 전환 PASS. |
| V326-03 접근성 | 번역 제목을 루트 접근성 이름으로 참조하고 초기 문서 lang 갱신. 실제 관리자와 독립 Playground ko/en 이름, 선택·필터·응답 유지 확인. |
| V326-04 캐시 | 손실 없는 JSON 데이터 사본 저장, 함수·심볼·NaN·음의0·비표준 배열 및 기타 손실성 값 거부 후 기존값 보존. 소유자·업무·TTL·삭제 계약과 공개 소비 유지. |
| V326-05 A2UI 시험 | 서버 기본40/선택21 매핑과 정확한 레지스트리 집합·중복 단언. 기존 공식 FAIL→공식 PASS 61개, AI 요청0·재시작·접근 거부. |
| V326-06 이슈 추적 | #321 4/4, #322 5/5, #323 4/4, #324 3/3 정합화 본문 초안 및 #320 진행·#327 보류·관련 코멘트 초안 준비(`build/remediate326/issues/`). #323 정확한 독립 복원 PASS로 검증 근거 확보. 공식 변경은 최종 승인 후 실행한다. |
| V326-07 원본 추적 | [원본 후속 실측 5건](../../../docs/reference/now-js-migration.md#m3-observed) 및 [PRD 진행 기록](../../../docs/prd/now-msa/STATUS.md#ac-07) 연결. M0의 535개 원본 기록·트리 그대로 보존. |

### 전체 독립 검증

- [독립 검증 보고서 4·5회차](../../working/2026_12/task_m3_326_verify.md) 참조. 4회차 독립 검증에서 배열 하위 클래스·상속 toJSON, i18next 미등록 원문 nesting을 추가 발견해 FAIL. 같은 범위의 RED 3건, GREEN 및 실제 M2/M3 후 전체 FINAL 새 후보에서 재실행했다.
- 고정 제품 검증 커밋 `77311be80b689e4896f23d8d260638ca333f1eba`, 트리 `0251e03e887f60a0decd6893358fa16a73da6512`. 주관자 quality full1/full2 각 1115/1115, 계약14·경계10·프로브68, Python 85개 PASS, 단계 quick/gate/boundaries/architecture 전부 PASS. 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/16-08-10_all/2026-12-18_16-44-47_final/evidence.json`, 대시보드 report PASS. 초기 FINAL에서 별도 개선 단계보고 파일명의 결과 기록 차이를 도구가 허용하지 않아 BLOCKED가 발생했다. 커밋 후보의 단계 검사 반복과 검증보고 경로 정합화 후 재실행하여 해결했다.
- 구현 미참여 `independent_design_326`, `independent_m0_326`, `independent_runtime_326` 3명 전부 PASS. 고정 후보 전후 동일 및 독립 작업 트리 clean. 독립 프런트 8개 명령·Vitest 42/42·JS/TS 오류 검출과 독립 소비·HMR 57ms, 실제 JAR 5개 및 브라우저 7/7, M2/M3·HR·A2UI 각 1/1. 실제 M0 #322 및 정확한 #323 RollbackTest 각 1/1. 모든 기록은 [독립 보고서](../../working/2026_12/task_m3_326_verify.md)에 연결했다.
- 독립 검증 런타임 작업 트리 `task326-remediation-verify/now-msa`의 `build/remediate326-runtime-v2/`, `build/325/run-13771450471269882751/`, `build/326/run-12741320499706394358/`; M0/A2UI 작업 트리 `task326-remediation-a2ui/now-msa`의 `build/verify326-773/`, `build/322/run-13299354477447826260/`, `build/323/run-10208729035427730706/`. 공식 A2UI 새 실행 `20261218-164544-646dc0e8` 및 HR `20261218-165656-5f088db5`. 이전 복원 검사 XML 보존 한계도 정확한 클래스명과 XML 1/1로 해소했다.
- 최초·최종 기본 JAR 전체 해시 동일(`0ef8c0faa146624b510b772f43cdbdeb849facc47a7ed9569c716a30e44d1bf2`), 기존 base 535·JS 4·설정 및 HR 자산 해시 유지. 신규 JS 압축량 17.92KB로 i18next 도입에 따른 증가가 있다. 배포 선택과 기본 복원 방식은 유지한다.
- BATCH 적극 실행 구간 약 50분(16:08~16:58 KST, 승인 대기 제외), 최종 결과 기록 포함 35개 변경 파일·6개 커밋으로 기본 예산 이내. Graphify 53105노드·132676엣지 갱신, 문서 오류 0. 최종 결과 기록은 고정 후보와 코드 동일 여부를 대조한다. #327 작업 브랜치의 기준 SHA와 기존 사용자 작업 트리를 보존했다.

### 최종 승인 조건

개선 후보를 최신 local/devel에 통합하고 변경 영향까지 검증한 뒤, 사용자 승인에 따라 #321~#324 체크·#323 완료 종료·관련 검증 코멘트·#320 진행과 #327 보류 기록을 반영한다. 현 시점의 공식 이슈 상태는 기존 조회 결과를 유지하며 #327 구현은 보류한다. REQ-041 전체 완료는 후속 수락 조건 검증·승인 이후 판단한다.

<a id="m0-m3-remediation-local-devel-integration"></a>

## M0~M3 개선 최종 승인 및 최신 local/devel 통합

2026-12-18 작업지시자가 최신 `local/devel`에 개선을 병합하고 변경 영향까지 검증한 후 #321~#326 본문·코멘트 정리와 #323 종료, #320 진행·#327 보류 갱신을 최종 승인했다. **통합 및 공식 이슈 정합화 완료, 통합 검증 PASS.**

### 최신 기준과 변경 영향

- 최신 `local/devel` 기준 `04b9b494fddb635453a7e1c3e7a8ecf0659b0be6`에는 승인된 #278 기기별 접속·자동 세션 갱신의 Java 제품, 시험과 PRD 수락 기록이 추가되어 있었다. 기존 개선 독립 기준 `a614cf8c9`, 승인 후보 `5bcdf0b2e`; squash 통합 `e83453b25f7e8af018108f776cb90dceb949ba2e`, 트리 `160adae0e126ddc426ea97c94a7313630398cafc`.
- TODO의 병합 충돌은 #278 완료 이력과 M0~M3 개선 기록을 모두 보존해 해소했다. PRD STATUS도 두 이슈 근거를 포함한다. now-js·WebUI 개선 소스는 승인 후보와 동일, #278 Java 제품 및 테스트는 최신 기준과 동일. 원본 저장소의 미커밋 `docs/architecture/now-js.md` 및 미추적 `task_m0_202612180953_report.md`는 통합 전후 내용 해시가 동일했다. 원격 브랜치 push 없음.

### 통합 검사 근거

- now-js 패키지 8개 검사·42/42, 독립 JS/TS·고의 타입 오류·HMR 및 단독 테마·IME PASS. qualityFull 1115/1115, 실패·오류·생략 0, `aiworks/quiality/2026-12-18/gate/17-17-20_all_qualityFull/summary.json`, qualityArchitecture PASS, 문서 검사 오류0, Graphify 53177노드·132755엣지.
- 실제 관리자 JAR 5개 빌드 및 앱 Context Path·표본·기본 최초/최종·동시 선택 앱/표본/양 플래그 브라우저 7/7. 최초/최종 기본 SHA256 `e9b5e43c96a01204623566f69cb800a2b61aa80c3c81e2d0a55d4b9a6fb9ab81` 동일. 앱 `38eefc36ce851c2e466851ddcfa66a1e92e5340b1803f8dd0f10593a4855d5d8`, 표본 `3128c373cb61fc1f36485bcc8b3d2e84d1c7f873926854f4d4cb0f86dde87f13`, 동시 `7ba14fb047b5d3d2fb08f1f6ac9f47eca84714153e0f2f5ea0856606f189f227`. 기존 base535·JS4·설정·HR 및 승인 신규 자산/Manifest 해시 일치, 실제 GET 해시 대조 PASS.
- 실제 M2/M3 각1/1, HR E2E1/1 실행 `20261218-173011-b042ee90`, 공식 A2UI1/1 `20261218-171727-6eaf611f` (61개·AI 요청0·재기동/권한회수), #322 HrBaselineTest1/1 `run-15833497060239118083`, #323 RollbackTest1/1 `run-14693503231949741624` 및 두 보관 JAR identity PASS. #323 exact XML 보존 및 3단계 복원·조회6→1→0·거부·JS4·문서이력 동일.
- #278 직접 31/31(CompanyLoginTest10, SecurityConfigAuthorizationTest11, SnsCallbackSecurityTest10), 관리자 전수 225/229, 실패·오류0, 기존 선택 브라우저 4건은 별도 tenant·HR·A2UI·JAR 실행 모두 PASS. 최소 및 관리자 JAR 실제 HTTP 2/2, 10종 거부와 로그인·HR·현재/전체 로그아웃·퇴직 차단. tenant E2E1/1 `20261218-172500-cd901b56`로 두 회사·두 앱 실제 로그인 및 데이터 격리 PASS. 소스 생성 실행 없음.
- [독립 통합 회귀](../../working/2026_12/task_m3_326_verify.md)의 최신 검증자 세 명은 구현 미참여이며 고정 후보 전후 SHA/tree 및 작업 파일 일치. 실제 증거는 `task326-remediation-verify/now-msa/build/remediate326-integration-runtime/`, `task326-remediation-a2ui/now-msa/build/verify326-integration/`, `task326-remediation-integration-278/now-msa/build/remediate326-integration-278/` 및 주관자 `build/remediate326-integration/`에 보존했다. 기존과 신규 범위 회귀 없음으로 통합 후보를 원본 local/devel에 fast-forward했다.

### 공식 이슈 상태 정합화

| 이슈 | 상태 및 완료 조건 | 공식 코멘트 |
| --- | --- | --- |
| #321 | CLOSED/COMPLETED · 4/4 | [재검증](https://github.com/NowOne/now-msa/issues/321#issuecomment-7835037853) |
| #322 | CLOSED/COMPLETED · 5/5 | [재검증](https://github.com/NowOne/now-msa/issues/322#issuecomment-7835038891) |
| #323 | CLOSED/COMPLETED · 4/4 · 이번 종료 | [복원 근거 및 종료](https://github.com/NowOne/now-msa/issues/323#issuecomment-7835039880) |
| #324 | CLOSED/COMPLETED · 3/3 | [재검증](https://github.com/NowOne/now-msa/issues/324#issuecomment-7835041086) |
| #325 | CLOSED/COMPLETED · 4/4 | [개선 통합](https://github.com/NowOne/now-msa/issues/325#issuecomment-7835042188) |
| #326 | CLOSED/COMPLETED · 2/2 | [개선 통합](https://github.com/NowOne/now-msa/issues/326#issuecomment-7835043423) |
| #320 | OPEN · M0~M3 여섯 이슈 체크 완료·M4 보류 | [진행 갱신](https://github.com/NowOne/now-msa/issues/320#issuecomment-7835068282) |
| #327 | OPEN/보류 · M4 0/4 유지 | [보류 갱신](https://github.com/NowOne/now-msa/issues/327#issuecomment-7835065782) |

공식 본문과 새 코멘트 모두 재조회하여 작성 내용·체크·상태 일치를 검증했다. M0~M3 개선과 이전 독립 감사의 7건 정합화를 완료했다. #327은 최신 local/devel을 기준으로 다시 대조할 수 있도록 작업지시자의 재개 지시를 기다린다. REQ-041 전체 완료 판정은 후속 수락 조건 검증과 승인 뒤 진행한다.
