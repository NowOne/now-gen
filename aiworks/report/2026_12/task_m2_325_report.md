# #325 M2 공통 기반과 실제 전송 BATCH 결과보고

[#320](https://github.com/NowOne/now-msa/issues/320)과 [#325](https://github.com/NowOne/now-msa/issues/325) 원문 및 댓글을 확인하고, #324 M1 통합 근거에 따라 네 세부 작업을 실시했다. 실제 권한·오류 전달, 구독 수명, 소유자별 선택적 캐시와 한·영 표시 갱신을 확인했다. 자체 단계 4/4, 전체 품질 및 독립 FINAL 검증 근거를 연결한다. 독립 FINAL PASS를 확인하여 작업지시자 최종 승인 대기 상태로 전환한다.

## 승인과 대상

- 최초 승인: “그럼 #320과 #325 이슈의 본문과 코멘트를 확인하고 #325를 BATCH 모드로 진행해줘.” Full HIGH, BATCH, 자동 예산 120분·35파일·6커밋. [수행계획](../../plans/2026_12/task_m2_325.md), [구현계획](../../plans/2026_12/task_m2_325_impl.md).
- 기준 `d06594bb53881549d914a913d179e8c696056e2d`, 검증 HEAD `7531b84ad56a8765a4136c4e0b528cbaacd0d8da`, 트리 `7fcaaef452a64a57cd5ec0eaf998e2faf4f25480`. 브랜치 `local/task325`.
- #324 CLOSED 및 통합 `89b60d8aa` 확인. #320·#325는 열림, 조회 시 각각 댓글 0건이었다.

## 단계별 결과

| 단계 및 커밋 | 실제 검증 결과 | 판정 |
| --- | --- | --- |
| [M2-01](../../working/2026_12/task_m2_325_stage1.md) `b62b28a1f` | 0·빈 값·누락 구분, 이중 종료·재진입 이벤트 1회와 잔존 0, 소비 예제 독립 실행 | PASS |
| [M2-02](../../working/2026_12/task_m2_325_stage2.md) `fee6a7bfd` | 정상 빈 목록·누락·부분 오류·403·만료·취소 및 역순 응답 구분. 실제 제한 계정 API 직접 검사와 CSRF 확인 | PASS |
| [M2-03](../../working/2026_12/task_m2_325_stage3.md) `c87e2ae42` | 소유자별 키, 만료 경계, 오염·저장 차단 복구, 범위별 삭제. 기존 테마·탭·언어·다른 업무 캐시 유지 | PASS |
| [M2-04](../../working/2026_12/task_m2_325_stage4.md) `7531b84ad` | 기존 실제 공통·HR 키, 치환 값, ko/en 및 코드 표시. 필터·선택·행 원문, 진행 중 요청 유지 | PASS |

## 실제 전송과 거부 확인

```text
[현재 화면 요청] → [동일 출처 Fetch + 기존 CSRF] → [HTTP 상태 및 GraphQL 오류 검사]
                                                         ↓ 정상 목록
[구독 수명 내 최신 요청] ← [업무 응답 계약 확인] ←────────┘
```

| 격리 H2 시험 실제 입력 | 실제 관찰 |
| --- | --- |
| ADMIN 정상·빈 조회 | HTTP 200, 6행/0행, GraphQL errors 없음 |
| DENIED 직접 관리자 GET | HTTP 500, 접근 거부 표시, 표본 루트 0 |
| DENIED 직접 부서·소속 GraphQL | HTTP 200, ACCESS_DENIED, 목록 없음 |
| 세션 제거 | HTTP 200, NOT_LOGIN, 목록 없음 |
| 비test 보안 프로필 정상 CSRF | HTTP 200, 6행 |
| 비test 보안 프로필 헤더 제거 | HTTP 403, CSRF_TOKEN_IS_INVALID, 목록 없음 |
| 대역 역순/이전 요청 선행 완료 | 최신 1행·이전 0행, 후속 요청 로딩 유지 |
| 실제 관리자 ko/en 전환 | 공통/HR 키 일치, 선택 및 필터와 원본 행 내용 동일 |

기존 GET 500의 원인은 `AbstractTemplateHttpService.processForbiddenHtml`의 ACCESS_DENIED 예외가 `CmException` 기본 상태 500을 가지고 `AbstractGlobalExceptionHandler.applyErrorStatus`에서 적용되는 것이다. 클라이언트는 일반 500과 공개 `ACCESS_DENIED` GraphQL 오류를 별도로 처리한다. 기존 경로 및 직접 GraphQL 인가가 유효해 서버 변경이 필요하지 않았다.

실제 JAR SHA256 `17564971472d2be3655ba80681c72d0d4153ceb366bd117097afaf1306245661`. `build/325/run-2907065006590330696/{app,csrf}.json`, 독립 재실행 `build/325/run-11618829286501716138/{app,csrf}.json`. 세션·CSRF 원문이나 업무 행 ID는 증거에 저장하지 않았다.

## 품질과 독립 검증

- 기준선 qualityFull 1115/1115, 네 단계 각각 quick 320/320, gate 567/567, boundaries 10/10, architecture 3/3. Python 품질 검사 85/85, 전체 FINAL full1/full2 각각 1115/1115, contracts 14/14, boundaries 10/10, probes 68/68. 신규 실패·건너뜀 0.
- 최초 기준선 중 파일 변동으로 후보 불일치가 감지되어 기준 소스를 다시 고정하여 실행했다. 이후 기준선과 각 단계는 종료 코드 0으로 통과했다.
- 8개 프런트엔드 명령, Vitest 21/21, 독립 패키지 JS·TS 소비, 내부 import·잘못된 타입 거부. 문서 232페이지·7613링크 오류 0, Graphify 갱신(53129노드, 132874엣지).
- 기존 base 536개 및 기존 JS 4개, HR 템플릿 및 페이지 JS 해시 일치. 4개 sourcemap은 작업 트리 절대 경로를 동일 접두로 정규화하면 전체 JSON이 일치한다.
- 품질 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/12-30-27_all/2026-12-18_12-51-49_final/evidence.json`. [독립 검증 보고](../../working/2026_12/task_m2_325_verify.md).

- 독립 검증자 `verify_324_final`은 12:49:42~12:59:12 KST에 구현 미참여로 검사했다. 격리 M2AuthorizationTest 1/1, 기존 NowJsViteJarTest 앱·Context Path·표본·기본 4/4, HR E2E 1/1 통과. 신규 sample 및 기본 JAR 빌드 2/2. 관리자 Java 및 격리 Runner 사본 Spotless 모두 PASS. 외부 fixture init script를 함께 적용한 첫 Spotless는 프로젝트 경계 제약 때문에 시작하지 못했고 정상 검사 및 격리 사본으로 재실행했다. 차단 결함과 필수 누락 0건.
- 독립 JAR sample SHA256 `5c0f093ff46ec964bf4ff992854c5d42646521460a9a6602b35715fa169c06e0`, 기본 `aaefa962283ee2104fa1f93931115207ccb1aa703905f1000fae746a1a3774fa`. 기본 관리자·A2UI 6→1, 메뉴 POST 200. 비루트 기존 로그인 favicon 404는 기존 기준과 동일하며 신규 오류 0건. `build/325/verify-jar-identities.json`, `build/test-evidence/20261218-125723-5574ddf0/summary.json`.

## Batch 예산

- 시작 Issue 조회 12:26:21 KST, 독립 검사 종료 12:59:12 KST, 승인 대기·외부 수동 단계 없음. 총 실행 구간 약 34분, 29파일(검증 및 결과보고 포함), 5커밋(결과기록 포함)으로 기본 예산 이내.
- 통합 브랜치는 작업 중 `5bc4518ecd10dfa3060036bde5459f46f5f721f2`로 진행되었다. 통합 시 해당 최신 기준의 변경 영향과 #278을 재검증한다.

## 복원 및 후속

- 일반 캐시는 현재 회사·사용자·업무 영역만 삭제한다. 실제 HR 목록은 서버가 매 요청의 원본이며 업무 캐시 연결과 실제 회사 컨텍스트 전환은 후속 M4·M7 범위다.
- 서버 암호화 전송의 상세 이전은 M7-01 범위이다. 실제 M2 전송은 기본 서버 설정과 기존 CSRF/인증에 따라 확인했다.
- 작업지시자 최종 승인 이후 최신 `local/devel`과의 차이 및 #278 영향을 대조해 통합 검증한다. #325 공식 종료 및 #320 체크는 통합 검증 뒤 진행한다.

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

2026-12-18 작업지시자는 #278 반영 최신 local/devel에 #325를 병합하고 변경 영향까지 검증한 뒤 #325 종료·코멘트 및 #320 현황 갱신을 승인했다. 최신 기준 `5bc4518ecd10dfa3060036bde5459f46f5f721f2`는 독립 검증 기준 `d06594bb5` 이후 #278 통합 보고 및 REQ-018 진행 기록만 추가했다. 자동 squash 통합 29파일 및 승인 후보 대조를 완료했다.

- 통합 커밋 `6938df9d6de5af2ba6e80e10266a6edbb181399a`, 트리 `3b5798b85dfdef214427c960795179355969e567`. 검증 완료 후 동일 커밋으로 `local/devel`을 전진시켰다.
- Node/pnpm 패키지 8개 검사, 단위 21/21 및 독립 소비 PASS. 실제 M2AuthorizationTest 1/1 PASS 및 비test CSRF의 헤더 누락 403, 정상 6행·빈 0행, 제한 직접 API ACCESS_DENIED, 세션 제거 NOT_LOGIN, 역순/취소와 언어·필터·선택·원문 유지. 근거 `build/325/run-17944592264481819667/{app,csrf}.json`, `authorization.xml`.
- #278 직접 단위/통합 HrLoginAccessTest 9/9, CompanyIsolationTest 4/4, CompanyLoginTest 6/6 PASS. 선택 앱·기본·최소 JAR의 HTTP/Chrome/ERROR 총 9/9 PASS로 신규 로그인 HR 검사, 저장 접근 상태 기반 기존 세션 검증, 회사별 접속 한도, 명시적 연장 및 원격 종료, 거부 후 기존 접속 유지 확인. 근거 `build/325/278-*.log`, `TEST-*`.
- JAR 신규 앱 SHA256 `5a91018fd8a948dd1ead23686779e0aaa31bfaa4d70352b513a4487271799531`, 표본 `54ca96edd8afc93683f7dff7df54c2aa799a64342d827b4115187f9e1b35efb9`, 기본 `7145e814a6f8f40709b7282bb908850e151b2db2110c3c71f23aa04eae61761c`, 최소 `9737d3ce276d80addfe8fd57ef812c622a6b3464fa6eaeb1a06a6aa41858ac60`. 기존 base 536개 및 dist/js 4개, HR 템플릿 및 페이지 JS, 공통 설정 해시 일치. 신규 앱 Context Path/기존 표본/기본 NowJsViteJarTest 3/3 PASS와 JAR 직접 GET 자산 해시 일치. 기본 관리자·A2UI 6→1 및 메뉴 POST 200. HR E2E 1/1 PASS, 실행 `build/test-evidence/20261218-131938-e6fc4bc2/summary.json`.
- qualityFull 1115/1115, 실패·오류·생략 0, 품질 근거 `aiworks/quiality/2026-12-18/gate/13-12-59_all_qualityFull/summary.json`. qualityArchitecture PASS, 문서 232페이지·7614링크 오류 0, Graphify 갱신 완료. 소스 생성 시험 없음. 초기 #278 시험 dry-run의 zsh 변수 표기를 정정해 실제 검사 완료.
- 원본 저장소의 현재 `login_session` 브랜치와 미커밋 문서/미추적 보고서를 보존했다. 통합 검증은 격리된 작업 트리에서 수행했고 원격 브랜치 push는 수행하지 않았다.
- 공식 이슈 [#325](https://github.com/NowOne/now-msa/issues/325#issuecomment-7830048950) CLOSED/COMPLETED, 네 세부 작업 체크 및 완료 코멘트 확인. 상위 [#320](https://github.com/NowOne/now-msa/issues/320) M2 완료 및 통합 근거를 갱신했으며 2026-12-18T13:21:55+09:00 재조회로 검증했다. #326이 다음 단계이며 전체 REQ-041 완료 여부는 나머지 수락 조건을 검증한 뒤 판정한다.
