---
type: Playbook
title: "기대 데이터와 완료 판정"
description: "요구별 기대 데이터를 먼저 고정하고 구현 결과와 부수효과를 검증하는 방법을 안내한다."
tags: [검증, 기대값, 완료]
---
# 기대 데이터와 완료 판정

[시작점](../guide/README.md) · [구현 경로](../design/patterns.md) · [차트로 보기](../manual/now-gen.html)

## 구현 전 한 줄씩 고정

`요구 ID | 사전 상태·회사·권한·시각 | 입력 | 응답·오류 | 저장 후 상태 | 이벤트·캐시 | 금지 결과 | 테스트 | 실제값·판정`

- 요청의 동사와 조건을 전부 ID로 나눈다. 각 ID에 성공, 경계, 거절을 연결한다. 관련 없는 경우는 이유를 적는다. 구현이 반환한 값으로 기대값을 만들지 않는다.
- 시간·난수·식별자·정렬을 고정한다. 값 자체를 고정할 수 없으면 유일성, 순서, 참조 일치 등 지켜야 할 조건을 쓴다. 실패 경로에는 허용되지 않는 저장과 발행도 적는다.
- 수정 전에 실패하는 테스트를 실행해 원인을 확인한다. 기존 동작 보존은 수정 전후에 같은 테스트를 통과해야 한다. 테스트 오류나 환경 실패는 재현 성공에 포함하지 않는다.
- 실패하면 가장 먼저 다른 관찰값에서 역추적한다. 기대값 변경은 요구가 바뀐 근거를 남긴다. 테스트를 삭제하거나 허용 범위를 넓혀 통과시키지 않는다.

## 실제 예제 · 소속 집계

[조회 통합 테스트](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java)와 [중복 방지 테스트](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java)의 기존 단언을 사용했다. 아래 각 행은 독립된 테스트 데이터다.

| ID | 입력 | 고정한 기대값 | 메서드 |
|---|---|---|---|
| H1 | u1 일반 소속 first=A [100,200), next=B [200,300), disabled=B [100,200) 비활성 | 99→`{}`, 100·199→`{A:1}`, 200→`{B:1}`, 300→`{}`. 이력 ID는 정렬 후 disabled, first, next | `appliesHalfOpenPeriodsAndKeepsDisabledHistory` |
| H2 | 시작 100인 A의 종료 null, B의 종료 0 | END_TIME 직전 A·B 각 1, END_TIME에는 빈 결과. B의 시작을 null로 바꾸면 150에 A만 1 | `appliesLegacyEndTimeAndExcludesMissingStart` |
| H3 | 두 독립 DB에 동일 키 same, 기간 [100,400). 첫 DB에서만 200에 종료 | 저장된 종료 시각은 각각 200과 400. 첫 DB의 200 집계는 빈 결과 | `keepsMembershipPeriodsSeparateAcrossCompanySchemas` |
| H4 | user-1, vg-1, [100,200), 저장소가 중복 1건을 반환 | `periodOverlap`, 인자 user-1·vg-1, 저장소 add 호출 0회 | `add_shouldIdentifyUserAndGroupWhenRejectingOverlap` |
| H5 | 서로 다른 사용자 두 명, oid 오름차순, 첫 페이지 크기 1·2 | ID [a]·[a,b], 전체 2. 목록 SQL ≤1, 페이지 SQL ≤3·4. 두 번째 페이지 크기 2는 빈 목록 | `comparesListAndPageQueries` |

[집계 쿼리](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)는 활성 그룹·활성 관계에서 그룹별 사용자를 중복 제거한다. H1은 일반 소속의 규칙이다. 대표 소속에는 별도 조건이 있다. 테스트의 고정 시각은 저장소 `findUserCount`에 직접 전달한다. 서비스의 현재 시각 경로와 구분한다.

## 선택 실행

업무 8개와 공통·연동의 대표 사례는 [실행 기준표](baseline.md)에 있다. `python -X utf8 -B docs/tools/prove.py --run`으로 실제 테스트를 실행한다. 추가 기능은 해당 요구의 실패 테스트부터 별도로 확인한다.

저장소 루트의 PowerShell 기준이다. 예제 환경은 JDK 25, Gradle Wrapper 9.1.0, Node 26.15.0이며 `--offline`은 로컬 의존성이 준비된 경우에 쓴다.

```powershell
.\gradlew.bat --offline --console=plain :now-hr-application:test --tests 'com.nowone.hr.service.impl.HrGroupUserQueryIntegrationTest' --tests 'com.nowone.hr.service.impl.HrGroupUserPeriodOverlapTest' --rerun
pnpm --dir ui/runtime test
```

| 변경 | 먼저 실행 | 맞닿은 경로 확인 |
|---|---|---|
| 정책·검증 | 수정한 메서드의 단위 테스트 | 등록·수정·일괄 처리·실패 후 상태 |
| 저장·쿼리 | 실제 어댑터가 포함된 통합 테스트 | 같은 키의 타 회사, 롤백·동시성, 사용 DB별 쿼리·스키마 |
| GraphQL | 스키마·컨트롤러와 서비스 | 실제 요청·응답, 접근 거절, 누락 필드, JS 호출 |
| UI | Express, 바인딩과 어댑터 | 실제 브라우저에서 최초 진입·재진입·저장·실패 복구와 영향받는 다른 화면 |
| 공통 모듈 | 직접 테스트와 공개 계약 | 역참조한 도메인의 회귀, 공통 빌드·설정 변경은 전체 영향 범위로 확대 |

추가 검사 예시다. 아래 명령은 이번 문서 검증 횟수에 포함하지 않았다.

```powershell
.\gradlew.bat qualityQuick -Pdomain=now-hr
.\gradlew.bat qualityQuick -Pdomain=solutions
.\gradlew.bat checkComponents
.\gradlew.bat :now-quality:qualityArchitecture -Pdomain=now-hr
```

[품질 태스크](../../gradle/quality.gradle)는 [등록된 표본](../../gradle/quality-domains.json)을 사용한다. `qualityFull`도 등록 범위가 정해져 있다. 일반 `test`와 품질 태스크는 별도 호출한다. 도메인 인자를 생략하면 기본값은 `now-am`이다. 빈 주입 검사는 선택한 도메인의 호출자만 검사하며 다른 모듈에 선언된 `@Bean` 반환 타입도 컴파일 의존성에서 읽는다. 기본 시험과 별도 아키텍처 시험은 이 클래스 경로를 공유한다. UI는 [package.json](../../ui/runtime/package.json)의 `test` 대상과 `test/*.test.ts`, `test/js/a2ui-e2e.cjs`, 브라우저 실행 범위를 따로 확인한다.

## 구조 변경 확인

[아키텍처](../design/architecture.md#source-layout)와 코드의 일치 여부를 먼저 확인한다. `./gradlew checkArchitectureLayout`은 필수 경로, 실제 빌드 파일, 모듈 등록부와 소스 디렉터리를 대조한다. `./gradlew checkComponents`는 이 검사에 모듈 의존 방향과 순환 검사까지 포함한다. 새 업무가 들어오면 해당 업무의 계약을 등록한 다음 구현과 어댑터를 추가한다. 기존 8개 업무와 새로 추가하는 업무의 역할 검사 범위는 [검사 코드](../../gradle/component-check.gradle)에서 확인한다.

[도메인 등록표](../../gradle/quality-domains.json)에서 각 모듈은 한 도메인에만 속한다. [변경 영향](../../tools/verification/quality/domains.py)에는 소비자도 포함한다. 예를 들어 `adapters/integration/chat-web`은 `now-inter`가 소유하며 변경하면 `solutions`도 검사한다. `ui/chat`과 번들 소스 `ui/runtime/chat`은 `solutions`를 선택한다. 채팅 앱을 기동하는 [두 호스트 인수 시험](../guide/run.md#채팅-인수-시험)은 별도로 실행한다.

## 실행 앱과 화면 회귀 재현

저장소 루트에서 다음 순서로 검사한다. 생성기 테스트는 임시 경로를 사용한다. 전체 빌드와 표본 검사는 일부 테스트가 겹치므로 통과 수를 합산하지 않는다.

```sh
./gradlew -Pdomain=all --continue build :now-admin-mvc-server:minimalBootJar
./gradlew -Pdomain=all qualityFull qualityArchitecture
node --test tools/verification/test/*.test.mjs
pnpm --dir ui/runtime run test
bash tools/verification/verify-cms-webui.sh
```

- [CMS 화면 계약](../../tools/verification/test/cms-screen.test.mjs)은 현재 메뉴·위젯과 회사 필드 숨김, 콘텐츠 저장과 리비전 조회를 확인한다.
- [화면과 템플릿 연결](../../tools/verification/test/nowjs-templates.test.mjs)은 각 화면의 기본 위젯과 대화상자, 번들 종류·중복을 검사한다. [화면 동작](../../ui/runtime/test/templates.test.ts)은 오류 문구 이스케이프, 로그인 양식, 읽기 전용 상태의 변경 요청 차단을 검사한다.
- 기본 Java 시험에서 조건부로 제외되는 브라우저·회사 환경·Google 공개 설정 검사는 별도로 실행한다. [화면과 SSO 검증](../design/web.md)을 참고한다. 실제 사용자의 외부 계정으로 인증하는 시험은 포함하지 않는다.
- [자료실 예제](../../solutions/README.md)의 DB는 단일 회사용이다. 회사별 격리는 관리자 앱에서 확인한다. 외부 소비자는 [파일 저장소로 의존성 확인](../design/architecture.md#solution-assembly) 후 앱을 별도 폴더에서 빌드한다.

### 로컬 품질 검사

저장소 루트에서 [품질 검사](../../tools/verification/quality/gate.py)를 실행한다.

```sh
python -B tools/verification/quality/gate.py qualityGate --domain all --offline
```

출력 첫 줄의 폴더에서 `summary.json`과 `gradle.log`를 한 쌍으로 보관한다. 필수 태스크가 누락되거나 실행 중 입력 파일이 바뀌면 검사가 실패한다. 선택 검사를 건너뛴 사유는 `summary.json`의 `optional`에서 확인한다. `--output`으로 결과 상위 디렉터리를 지정할 수 있다.

### 조건부 시험과 검증표 대조

관리자 브라우저 시험은 [웹 검증 환경](../design/web.md)을 먼저 준비한다. `A2UI_E2E=true`, `NOW_DRAFT_BROWSER=true`, `NOW_CODE_BROWSER=true`, `NOW_CMS_ATTACHMENT_BROWSER=true`, `NOW_NOTICE_BROWSER=true`가 각각 화면, 초안, 공통 코드, 첨부, 알림을 켠다. `NOW_TEST_MODE`는 `hr`, `cms`, `tenant`를 따로 실행한다. 환경만 바꿨을 때는 `:now-admin-mvc-server:test --rerun`을 지정하고 매번 `solutions/admin/build/test-results/test`의 XML을 별도 빈 디렉터리에 보관한다.

`python -B tools/verification/acceptance.py --results`에 같은 후보의 별도 XML 디렉터리마다 `--reports 경로`를 추가한다. 미실행 시험의 연결은 성공으로 집계하지 않는다.

## 종료 조건

요구 ID마다 예상한 사례 집합과 실제 실행된 사례 집합을 대조한다. **누락 0, 실패·오류 0, 필수 사례 건너뜀 0, 금지 결과 0**이고 영향받는 기존 동작도 통과해야 한다. XML의 테스트명·횟수와 Node의 pass, fail, skipped, cancelled를 확인한다. 이전 빌드 결과나 필터 0건을 성공으로 세지 않는다. 실행 불가 시 영향과 미검증 항목을 명시한다.
