# [#324](https://github.com/NowOne/now-msa/issues/324) · M1 개발 기반과 선택 빌드 결과

기존 JavaScript 표본과 TypeScript 소비 예제를 같은 검사 환경에서 실행하고, 공개 진입점과 선택 Gradle/JAR 앱을 구축했다. 기존 `-PnowJsVite=true` 표본과 신규 `-PnowJsApp=true` 앱을 독립적으로 패키징하며 기본 JAR 복귀에서 선택 산출물 잔여 0건을 확인했다.

## 결과와 재현

| 단계 | 주요 변경 | 검증 | 커밋 |
|---|---|---|---|
| [M1-01](../../working/2026_12/task_m1_324_stage1.md) | JS·TS strict 검사, TS ESLint 및 동일 표본 | 타입·린트 실패 주입/복구, JS·TS 2/2 | fb02a690f |
| [M1-02](../../working/2026_12/task_m1_324_stage2.md) | 공개 패키지 루트 및 실제 JS·TS 소비 | 새 설치 6→1→0, 내부 경로·잘못된 타입 거부, Playground HMR | 2ed1a8de1 |
| [M1-03](../../working/2026_12/task_m1_324_stage3.md) | dist/app·Manifest, Thymeleaf Context Path, 선택 자산 격리 | 5종 JAR·브라우저·기존 관리자/ A2UI·HR E2E·포맷 | 7b4846120 |

[개발 패키지 README](../../../now-ui/now-js/README.md) · [개발 및 배포 매뉴얼](../../../docs/manual/webui/now-js-playground.md) · [JAR 비교 도구](../../working/2026_12/task_m1_324/compare_jars.py).

- 고정 Node 24.24.0/pnpm 10.34.10. 동결 설치, typecheck, lint, format:check, test, build, build:sample, test:consumer 통과. 기존 의존성 버전 차이 0, TypeScript lint용 개발 의존성 1개 추가.
- 기존/선택/동시 선택/기본 복귀 5개 실제 JAR에서 기존 base 535파일 및 dist/js 4개 해시와 설정 일치. 기본 시작·복귀 JAR SHA256 d0dd246d15afae92deae374abb54a9929f3943416e666393af7d069684f1c908 동일. 신규 앱 JAR ba57848dd3890e940326bd5d931957a701406134f08c9f3730253568318eeb48.
- 신규 앱 루트 및 /nowjs-check Context Path에서 두 번 방문할 때 6→1 GraphQL 결과, 앱 루트 1개, JS/CSS 200과 JAR 응답 해시, 기존 HR JS 200 확인. 기본 복귀 기존 관리자 메뉴 POST 200, 두 화면 6→1, 공식 HR E2E 1/1. 기존 기본·선택 비루트 A2UI 타임아웃/404 관찰은 비교 근거로 남겼다. 비루트 로그인 /favicon.ico 404는 기본/선택 JAR에서 동일했으며 앱 진입 후 신규 오류 0이다.
- #323의 선행 JAR 통합 재검사 1/1, run-5920390562658082396. 문서 232개·7605링크 오류 0, 관리자 Spotless Java 통과. Graphify 증분 갱신 완료(52858노드/132278간선; 기존 AST 추출 경고 보존).

## 빌드 식별자

최종 검증 커밋 `7b4846120fea2296f8f37917a60619a5c798783f`과 트리 `6dc44f939b7387812db181dce0ab9c5dd8dff3e2`에서 별도 검증자가 모든 JAR을 다시 빌드했다. 다섯 JAR의 전체 해시가 자체 빌드와 같으며 검증자의 `build/324/verify-jar-identities.json`에 Git SHA, 트리, JAR·WebUI 내부 전체 파일·설정·Manifest·자산 해시가 함께 보존된다. 자체 실행의 전체 JSON도 아래에 연결한다.

| 빌드 | JAR SHA256 전체 | 상세 해시 |
|---|---|---|
| 기본 시작 | `d0dd246d15afae92deae374abb54a9929f3943416e666393af7d069684f1c908` | `build/324/default-start.json` |
| 기존 표본 | `f9eca215417ac9c10127b969fd2c51266f3467add9085899ae1a2e80769e264c` | `build/324/legacy-sample.json` |
| 신규 앱 | `ba57848dd3890e940326bd5d931957a701406134f08c9f3730253568318eeb48` | `build/324/new-app.json` |
| 동시 선택 | `1990754dcea819e1e8d0968538371cef5f89c94b98dadaa5235883c0421117d6` | `build/324/combined.json` |
| 기본 복귀 | `d0dd246d15afae92deae374abb54a9929f3943416e666393af7d069684f1c908` | `build/324/default-return.json` |

- 자체 브라우저 실행: `build/324/browser-context-login-baseline/jar.json`, `browser-app-context-verified/jar.json`, `browser-legacy-sample/jar.json`, `browser-new-app/jar.json`, `browser-combined/jar.json`, `browser-default-return/jar.json`(같은 build/324 아래). 각 실행의 HTTP 응답·자산 SHA256과 GraphQL 요청 횟수, 기본 복귀의 메뉴 POST 및 연구소 6→1을 확인했다.
- 격리 HR 공식 회귀 실행 ID `20261218-104210-d4339ae2`. 독립 HR E2E 실행 ID `20261218-110526-6fc8edd6`. 독립 브라우저 6건과 JAR 별 실행 ID는 `build/324/verify-jar-identities.json` 및 독립 검증보고서에 연결한다.

## 누적 검증 및 독립 판정

- 기준 5d786c1a0c131ba90246ca6821da3757d3476f5c의 품질 baseline 1,115통과, 실패·건너뜀 0. 단계별 전체 도메인 quick 320, gate 567, boundaries 10, architecture 3 모두 PASS.
- 첫 FINAL은 기존 macOS 임시경로 심볼릭 링크로 Python 품질 테스트 두 건 오류(BLOCKED)였고 full1/full2·contracts·boundaries·probes 자체는 모두 PASS했다. /private/tmp/now-js-324-quality-tmp를 TMPDIR로 하여 동일 전체 FINAL을 반복한 결과 Python 85/85, full1·full2 각각 1,115/1,115, 계약 14, 아키텍처 10, 측정 68 모두 PASS, 신규 실패·건너뜀 0이다. 제품 코드 수정 없이 환경만 복구했다.
- 최초 차단 근거 aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/2026-12-18_10-52-37_final/evidence.json, 최종 aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/2026-12-18_10-55-36_final/evidence.json.
- 구현 및 검증 후보 HEAD 7b4846120fea2296f8f37917a60619a5c798783f, 트리 6dc44f939b7387812db181dce0ab9c5dd8dff3e2.
- 독립 검증: [독립 FINAL PASS](../../working/2026_12/task_m1_324_verify.md). 별도 검증자가 동일 후보의 실제 JAR 5/5, 브라우저 6/6, HR E2E 1/1 및 전체 품질 FINAL을 독립 재실행했다. 최신 증거는 `aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/2026-12-18_11-09-14_final/evidence.json`이며 모든 검사 PASS다..

### 표준(Standards)

독립 읽기 리뷰에서 명시적인 프로젝트 표준 위반 0건, 유지보수 판단 사항 2건이다. 로그인 테스트의 공통 헬퍼와의 일부 유사 코드는 Context Path 검증의 요구 차이로 유지했고, Gradle의 두 빌드 등록 매개변수는 호출처 2개와 역할이 명확하여 현 범위에서 유지한다. 기본 JAR에서 선택 빌드 전용 인자를 사용하는 경우의 안전한 화면 선택은 M7에서 함께 검토할 잔여 범위다.

### 요구사항(Spec)

핵심 M1-01~03 누락·범위 이탈·잘못된 동작 0건. 증거 연결 보완 1건으로 최종 구현 커밋/트리와 JAR 전체 해시 JSON·실행 ID를 본 보고서 및 독립 검증에 연결한다.


## 승인 범위

최초 승인 원문은 “그럼 #320과 #324 이슈의 본문과 코멘트를 확인하고 #324를 BATCH 모드로 진행해줘.”이다. 공식 #320·#324 원본과 댓글 각 0건을 읽고 수행계획 v1의 범위 안에서 local/task324를 기준으로 실행했다. 전체 이슈 검증 후 작업지시자의 최종 결과 승인, 별도 로컬 통합 및 종료 승인을 기다린다. 운영 서버·DB·Schema 및 GitHub 이슈 상태는 변경하지 않았다. 사용 예산과 작업 상태에는 독립 검증 결과 및 정확한 커밋·트리 근거를 남긴다.

## 통합 시 재검증

작업 중 local/devel이 27231ee4265b9076afbf042c760e758ccf449286(#278 기기별 접속 한도와 세션 수명)으로 이동했다. 두 이슈는 todo 및 STATUS 문서 변경이 중첩되고, #278은 공통 관리자 레이아웃, 로그인·세션 정책과 base/pagejs/session.controls.js 원본 추가가 있다. 이번 FINAL은 고정 분기 기준의 실제 535개 원본과 후보에 유효하다. 최종 승인·통합 전에 최신 local/devel의 합쳐질 후보에서 원본 집합·로그인/세션·기존 관리자·A2UI·선택 빌드 및 품질 검사 영향을 재평가하고 필요한 통합 재검증을 수행한다. 선택 빌드 해제 복원은 두 선택 플래그 없는 JAR이며, 검증된 단계 커밋 단위로 개발 변경을 복원할 수 있다.

## 실행 예산과 최종 승인

- BATCH 기본 상한 120분·35파일·6커밋. 작업 트리 생성 10:08:32부터 독립 검증 종료 11:09:24까지 60분 52초였으며 착수 확인 및 최종 보고 시간도 포함해 누적 적극 실행시간을 분 단위로 올려 기록한다. 검증 시점 추적 30파일이며 최종 결과·독립 보고서 추가 후 32파일, 상태 기록 포함 33파일이다. 세 단계 커밋과 최종 보고 기록을 포함한 4/6커밋이다.
- 전체 이슈 독립 FINAL PASS, 사용자 최종 결과 승인 및 로컬 통합·종료는 대기한다. 품질 대시보드는 `aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/index.html`이다.

<a id="local-devel-integration"></a>

## local/devel 통합 및 최종 검증

2026-12-18 작업지시자는 #324 최종 결과, #278이 반영된 최신 local/devel 병합, 변경 영향 통합 검증 후 #324 종료·코멘트와 #320 진행 현황 갱신을 승인했다.

- 승인 후보 `cf30d908f8c9cfcc9d0df5b6de87d23dcbd1dce6` (독립 FINAL 제품 후보 `7b4846120fea2296f8f37917a60619a5c798783f`).
- 최초 통합 기준 `a1d2980ddfdc20065feaea6782020b90198a0a22`에서 할 일 문서 충돌은 #278·#324 기록 모두 보존했고 STATUS도 양쪽 진행 현황을 보존했다. 최초 통합 후보 `4f8b2de297b60fa77c8b41ad6fbab8a220c58f39`에서 패키지, 5종 JAR, #324 브라우저 6건, HR E2E 1건, #278 독립 HTTP·Chrome·ERROR 8건이 통과했다.
- 검증 중 #278 로그인 세션 인터페이스 분리 `70d908a3c8760242b6c8df465e1f68aca26439fa` 및 완료 기록이 통합되어 최종 기준을 `4edf4f4548241a9b0514165f91cc058932081077`로 갱신했다. 이전 증거는 `build/324-a1d2980dd/`에 보존했다.
- 통합 커밋 `89b60d8aa87fcb4f69b31b58a5154b493f0c2454`, 트리 `c605dea89de70d806940a5b0d356ca6acfafbcab`. 승인 코드에서 추가로 변경한 부분은 기존 기록 보존과 실제 Git base 536개를 검증하는 비교 도구 보완(POSIX 경로 정규화)이다. #278 서비스 소스는 최신 기준과 동일하다.
- 이전 M0 원본 535개는 동일하고 #278의 `base/pagejs/session.controls.js` 1개가 더해졌다. 이전·최신 통합 후보의 각 WebUI 묶음 해시 및 기존 dist/js 네 파일은 일치했다. 최신 품질·브라우저 결과는 아래에 기록한다.

| 최신 통합 검증 | 결과 |
|---|---|
| pnpm 잠금 설치, 타입·린트·포맷·단위·앱/표본 빌드·독립 소비 | 8명령 PASS, JS/TS 2/2 |
| 5종 JAR 및 최소 JAR | 6빌드 PASS, 기본 시작/복귀 SHA256 동일, 536개 base와 기존 4번들 일치 |
| 실제 브라우저 NowJsViteJarTest | 6/6 PASS, Context Path app JS/CSS 및 HR 페이지 JS HTTP 200·해시 일치, 기존/신규/동시 선택 및 기본 복귀 기존·A2UI 6→1, 메뉴 POST 200 |
| 공식 HR E2E | 1/1 PASS, 실행 ID 20261218-115459-8bbe3277 |
| 관리자 전체 및 Spotless | 236/240 통과, 실패·오류 0, 기존 선택 시험 4건 생략, Spotless PASS |
| 전체 도메인 qualityFull 및 qualityArchitecture | 1,115/1,115 통과, 실패·오류·생략 0, architecture PASS |
| 독립 #278 영향 검증 | /root/integration_278_impact의 최신 후보 HTTP·Chrome·ERROR 총 8/8 PASS, 독립 패키지·JAR 5종 재확인 PASS |
| 문서 검사·Graphify | 232페이지·7613링크 오류 0. 실제 local/devel Graphify 53,009노드·132,687간선으로 갱신 완료(기존 AST 추출 경고 보존) |

검증 JAR과 로그는 통합 작업 트리 `build/324/` 및 품질 출력 폴더에 남겼다. 원본 저장소의 사용자 수정 문서와 미추적 보고서는 내용 보존을 확인했다. 원격 push는 수행하지 않았다.

### GitHub 반영

공식 [#324](https://github.com/NowOne/now-msa/issues/324)는 CLOSED/COMPLETED로 종료했고 [통합 검증 코멘트](https://github.com/NowOne/now-msa/issues/324#issuecomment-7828622530)를 등록했다. [상위 #320](https://github.com/NowOne/now-msa/issues/320)의 #322·#324 완료 체크를 갱신하고 M1 통합 근거를 추가했다. #323은 로컬 복원·선행 재검증 완료 및 공식 OPEN 상태를 함께 기록했다. 각 원격 본문·상태·코멘트를 다시 조회해 일치를 확인했다.

통합 검증의 고정 작업 트리 `/Users/nowone/.codex/worktrees/task324-integration/now-msa`에서 테스트했다. 품질 실행 ID `11-56-10_all_qualityFull` 및 독립 검사 로그, JAR 전체 해시 JSON을 보존했다.
