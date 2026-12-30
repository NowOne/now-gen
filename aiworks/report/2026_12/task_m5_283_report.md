# 기본 Client 설정 이전 검증 결과

[NowOne/now-msa #283](https://github.com/NowOne/now-msa/issues/283) · local/task283 · HIGH · Full · 대화형

작업지시자는 새 키만 사용하도록 정하고 구현·검사와 통과 조건부 이슈 종료를 요청했다. 이후 수락 검사와 독립 검증이 통과하면 로컬 통합 후 종료하도록 승인했다. 로컬 기준 커밋은 8113eca378e6b90270703715d99164480d2f292c다. #282의 앱별 이동 경로와 출시 판정은 이 기록의 범위에서 제외했다.

## 검증 1회차 · STAGE

- 판정 FAIL

독립 검증자가 SNS 시작 경로에서 선택한 앱이 콜백에서 사라지는 경우를 발견했다. 저장값이 없는 상태에서는 콜백이 기본 앱을 선택했다. DefaultSnsAuthHttpActionTest의 인증 시작 테스트로 실패를 재현했다. 시작 요청의 매핑 OID를 인증 상태에 보존하고 콜백에서 재검증했다. 이전 GraphQL 미등록 앱 허용은 AmAuthorizationWiringTest에서 구현 전 실패를 확인했다.

## 검증 2회차 · FINAL

- 검증 HEAD 3917649c6b7e3a903b2db95548ac663bff127604 · 트리 21d5a6c544e6300d7dadc6594f39de47c7a416b3
- 판정 PASS

독립 검증자 /root/verify283이 Git 차이, GitHub 이슈 원문과 사용자 결정, JUnit XML, 원본 품질 결과와 두 번째 앱의 CT 저장소 검증을 대조했다. SNS 매핑 보존, 호스트 대소문자와 경로 경계도 별도 실행했다. 구현자와 검증자가 다르며 첫 회차 결함을 해소했다.

|수락 조건|재현과 관찰 결과|
|---|---|
|REQ-094.1|ClientResolutionTest에서 `ssx.default.client.oid`에 client0002를 지정해 AM 리소스 조회와 SNS 로그인에서 client0002를 확인했다. GraphQL은 해당 앱의 접근 심사를 거쳐 역할을 검사했다.|
|REQ-094.2|신구 키를 모두 생략하면 client0001을 선택한다. 미등록·사용 중지·권한 부재 시 거부하며 등록된 사용자에게만 제한 앱을 허용했다.|
|REQ-094.3|운영 cfg.server.settings.xml 복사본의 해당 항목만 client0001에서 client0002로 변경해 Spring 컨텍스트를 재시작했다. 세 경로에서 두 번째 값을 관찰했다.|
|REQ-094.4|동일한 요청과 사용자 조건에서 AM·GraphQL·SNS 세 경로를 각각 호출했다. 역할과 메뉴·리소스 검사를 유지하며 구 키만으로 앱을 선택하지 않는다.|
|REQ-094.5|구 키만 있으면 client0001, 두 키가 충돌하면 새 키의 client0002를 사용했다. 호환 기간은 없다.|
|REQ-094.6|서버 매핑 우선, 경로 구간, SNS 인증 시작부터 콜백까지 미등록 앱 거부, 비활성·기간 외·사용자 권한 없음, 로그인·회사별 메뉴 격리를 확인했다. 잘못 지정한 앱에서 기본값으로 재시도하지 않았다.|

## 실행 근거

Windows · 관리자 서버 · Gradle Wrapper · 격리 H2 · 외부 SNS 공급자는 테스트 대역을 사용했다. [설정 변경과 복구 절차](../../../docs/adr/now-msa/0006-now-msa-client-entry.md)를 따른다. 운영 배포 시 기본 앱이 client0001과 다르면 재시작 전에 새 키를 지정한다.

- `python -B scripts/quality/waterfall.py`의 baseline --isolated, stage, final을 --domain all --risk HIGH --offline으로 실행했다. 기준선 1,111건을 모두 포함했다. Gate·경계·아키텍처, 전체 1,115건 두 차례, 계약 11건, 추가 검사 73건 통과. 근거는 aiworks/quiality/2026-12-27/hyper-waterfall/21-47-13_all의 baseline, stage, final 원본이다. 첫 최종 실행은 동시 빌드로 결과가 누락되어 보류했고 같은 후보를 단독 실행해 판정했다.
- `python -B scripts/worktree.py gradle --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --tests '*CompanyIsolationTest' --tests '*CompanyLoginTest' --tests '*CmsMenuAccessTest' --tests '*ClientResolutionTest' --tests '*AmAuthorizationWiringTest' --tests '*FileHttpContractTest' --tests '*SnsCallbackSecurityTest' :now-am:now-am-inter-default:test :now-inter:common-impl:test :now-inter:security-impl:test :now-inter:web-admin-impl:test :now-inter:web-common-impl:test --rerun-tasks -x :now-cm:now-cm-webui:minifyJS` 실행 후 관리자 서버 58건과 공통 웹 15건, 공통 구현 35건, AM 54건이 통과했다. 실패·오류·생략은 0건이다. 서버 검사끼리 중복되는 사례는 합산하지 않는다.
- 보조 `project-test changed`의 HR 이전 예제 POST 타임아웃과 A2UI 816px 행 오른쪽 간격 470.328125px 오류는 기준 커밋을 별도 체크아웃해 같은 단계에서 재현했다. 화면 목록은 A2UI 검사 중단으로 수집되지 않았다. 이슈 대상의 설정과 로그인·인가 소비자에서 새 회귀는 발견하지 못했다.
- `git diff --check`와 `python -B scripts/check-docs.py` 검사 결과 오류 0건. 사용자 승인 시점에 수락 조건 통과 및 독립 검증을 로컬 통합과 이슈 종료의 조건으로 정했다.

## 최초 독립 검증 기록 보존

원래 독립 검증 문서 `aiworks/working/2026_12/task_m5_283_verify.md`의 본문을 아래에 보존한다. [경로를 정정한 통합계획](../../plans/2026_12/task_m5_283.md)과 이 보고서가 GitHub 마일스톤 5의 공식 문서다. 이전 계획은 커밋 `3917649c6b7e3a903b2db95548ac663bff127604`에서 확인할 수 있다. 동일 경로의 이전 결과보고서 초안과 독립 판정 원문, 작업 상태와 이전 실행 증거의 SHA-256은 작업 트리의 `aiworks/.scratch/workflow/evidence/283/original/manifest.json`에 보존했다.

> # GitHub #283 독립 검증 원본 대조
>
> ## 검증 1회차 · STAGE
>
> - 판정 FAIL
>
> 독립 검증자가 SNS 시작 경로에서 선택한 앱이 콜백에서 사라지는 경우를 발견했다. 저장값이 없는 상태에서는 콜백이 기본 앱을 선택했다. DefaultSnsAuthHttpActionTest의 인증 시작 테스트로 실패를 재현했다. 시작 요청의 매핑 OID를 인증 상태에 보존하고 콜백에서 재검증했다. 이전 GraphQL 미등록 앱 허용은 AmAuthorizationWiringTest에서 구현 전 실패를 확인했다.
>
> ## 검증 2회차 · FINAL
>
> - 검증 HEAD 3917649c6b7e3a903b2db95548ac663bff127604 · 트리 21d5a6c544e6300d7dadc6594f39de47c7a416b3
> - 판정 PASS
>
> 독립 검증자 /root/verify283이 Git 차이, GitHub 이슈 원문과 사용자 결정, JUnit XML, 원본 품질 결과와 두 번째 앱의 CT 저장소 검증을 대조했다. SNS 매핑 보존, 호스트 대소문자와 경로 경계도 별도 실행했다. 구현자와 검증자가 다르며 첫 회차 결함을 해소했다.
>
> - 기준선과 후보를 검증 전후 대조하고 작업 파일·인덱스 차이가 없음을 확인했다.
> - 검증자 별도 재실행에서 SNS 인증 시작 앱 보존과 도메인 대소문자·경로 경계를 확인했다.
> - ClientResolutionTest 12건과 관리자 소비자 46건의 JUnit XML을 대조했다. 기존 브라우저 실패 2건은 기준선과 후보에서 재현됐다.
> - HIGH Full 1차와 2차가 각각 1,115건을 통과했다. 계약 11건 및 추가 검사 73건에 실패가 없다.

## 경로 정정 후 재검사

사용자가 원본 이력 보존, 경로 정정, 재검사 통과 후 local/devel 통합과 #283 종료를 승인했다. 최초 계획에서 버전 문자열을 마일스톤으로 사용해 합본 대조가 차단되었다. 새 계획은 GitHub 마일스톤 5와 대화형 모드를 사용한다. 승인 원문과 기존 검증 트리, 원래 품질 결과를 대조했고 구현·리소스·테스트 차이는 0건이었다. 검증 자료를 보존하고 경로를 바로잡은 뒤 후보를 다시 검증했다.

- 기준 `8113eca378e6b90270703715d99164480d2f292c` HIGH 단계 검사 `2026-12-27_22-41-38_stage` 에서 Gate, 도메인 경계, 아키텍처 검사를 다시 통과했다.
- 최종 원본 `aiworks/quiality/2026-12-27/hyper-waterfall/21-47-13_all/2026-12-27_22-49-05_final/evidence.json`. 모든 도메인에 대해 `python -B scripts/quality/waterfall.py final --base 8113eca378e6b90270703715d99164480d2f292c --domain all --risk HIGH --offline`을 단독 실행했다.
- full1 1115건 PASS, full2 1115건 PASS, contracts 11건 PASS, probes 73건 PASS. 기존 기준선의 회귀 사례와 신규 사례를 대조했다.
- 별도 모듈 재검사는 Gradle `--rerun-tasks`로 수행했다. XML의 실패·오류·생략은 모두 0건이다. 관리자 서버의 설정과 매핑 검사, AM·GraphQL 인가, SNS 시작과 콜백, 로그인·메뉴·격리·파일 계약 및 소비자 모듈 합계 162건이다.
- 기본 설정 소비자별 시험과 복구 방법은 앞의 REQ-094.1~6 및 ADR-0006을 따른다. 기준선에도 있는 별도 브라우저 결함은 위 원문에 남겼다. 검증했던 소스·테스트·설정과 같은 입력이므로 이번 재실행은 서버와 경로 정정에 집중했다.


## 검증 3회차 · FINAL

- 검증 HEAD e2a1ada21befdf4fb76f55ad8560e771cd21c4eb · 트리 3b1c6470f822128cba4cf5070462e2f320e58071
- 판정 PASS

구현에 참여하지 않은 /root/verify283이 이전 버전과 새 후보를 대조하고 신규 검증 근거를 확인했다. 사용자 대화에서 “기존 검증 이력은 보존하고 계획서랑 검증 기록 경로 정정해줘. 다시 검증해서 통과하면 local/devel에 통합하고 #283 닫아줘.”라고 승인한 범위에 따라 합본 보고서를 대조한다. 최초 판정과 새 판정은 각 후보에만 적용한다.
