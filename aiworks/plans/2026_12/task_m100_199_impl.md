# #199 HTTP 요청 바인딩·로그인 후처리 계약 — 구현계획 v1

- **Issue / 브랜치:** [NowOne/now-msa #199](https://github.com/NowOne/now-msa/issues/199), `m100`, `local/task199`, 기준 `d0b985a65dc1c89646264eceb9da874078c4d934`.
- **입력:** 2026-12-05 작업지시자 “batch 모드로 승인”으로 [수행계획 v1](task_m100_199.md)의 D1~D4 및 Stage 1~3 사전 승인. 이 문서는 별도 구현계획 v1이며 소스 수정·지정 검증·파일 한정 포맷·로컬 커밋은 아직 미승인이다.
- **경계:** 수행계획 §5의 파일만 변경한다. Java 규칙과 Palantir 포맷을 따른다. 소비자는 검토·컴파일만 수행한다. 외부 서비스, 실제 로그인, 공유 DB, 생성 작업, 운영 설정, 배포는 사용하지 않는다.

## 0. 구현 전 기준선과 작업 그래프

아래 `$g` 명령은 Worktree 루트에서 실행한다. `--dry-run`을 먼저 실행해 실제 작업 그래프를 기록하고 GenTest, 소스 생성·게시·배포·범위 밖 쓰기가 나타나면 진행하지 않는다. 뒤 단계에서 옵션·대상 태스크를 바꾸면 해당 조합도 실행 전에 작업 그래프를 확인한다.

```powershell
$g = '.\gradlew.bat'
$h = ':now-cm:now-cm-http-service'
$c = @(':now-cm:now-cm-webmvc:compileJava', ':now-inter:security-impl:compileJava', ':now-inter:web-common-impl:compileJava')
& $g --offline --console=plain --dry-run "${h}:build" "${h}:javadoc" "${h}:spotlessJavaCheck" @c
& $g --offline --console=plain "${h}:build" --rerun-tasks
& $g --offline --console=plain "${h}:javadoc"
```

변경 전 build 종료 0을 요구한다. `test NO-SOURCE`는 기준선 0건으로 기록한다. 독립 Javadoc이 기존 태그 오류로 실패하면 로그를 기준선에 남겨 Stage 2의 수정 대상으로 삼는다. 예상과 다른 실패를 기준선으로 승인하지 않는다. 명령·종료 코드·로그·테스트 XML 위치를 `.scratch/workflow/task199-*.log`와 단계 보고서에 남긴다.

## Stage 1 — 요청 입력 계약과 회귀 기반

1. `HttpParam.java`: 기존 `bind(Class<T>, boolean)`은 호출자가 입력 전용 DTO를 전달해야 한다고 명시한다. `<T> T bindAllowed(Class<T> clazz, boolean isValidate, Set<String> allowedFields)` 기본 메서드를 추가한다. 이 메서드를 구현하지 않는 기존 구현체는 `UnsupportedOperationException`으로 실패하며 제한 없는 경로를 호출하지 않는다. 파라미터 첫 값·전체 값·읽기 전용 맵과 세션 읽기·제거·설정의 기존 동작을 문서화한다.
2. `AbstractHttpParam.java`: 먼저 허용 목록의 null·빈 목록·null/공백/패턴/복합 경로 등 잘못된 이름을 거부한다(`IllegalArgumentException`). 단순 최상위 이름(`^[A-Za-z_][A-Za-z0-9_]*$`)과 정확한 대소문자를 계약으로 삼고, 새 경로에는 요청 맵에서 목록과 정확히 일치하는 입력만 전달한다. 목록에 적힌 이름이 쓰기 가능한 프로퍼티가 아니면 호출자 설정 오류로 거부한다. 기존 경로는 원래 요청 맵을 사용한다. 두 경로의 객체 생성·바인딩·검증은 공통 내부 메서드에서 수행한다. `DataBinder.bind` 직후 오류를 검사하고, 바인딩 성공 후에만 `isValidate && validator != null`일 때 업무 검증과 후속 오류 확인을 수행한다. 기존 `CmException(new BindException(...))` 형태를 두 오류에 유지한다.
3. **회귀 테스트:** `AbstractHttpParamTest`에 중립적 테스트 DTO와 Mockito Servlet 대역을 사용한다. 검증 플래그·검증기 유무 4조합의 변환 실패, 누락 시 기본값 유지, 정상 값 변환, 업무 검증의 실행·실패 분기, 허용 필드만 반영됨을 확인한다. 허용 목록 누락·잘못된 설정은 실패하고 기존 어댑터는 새 제한 메서드를 지원하지 않으면 명시적으로 실패하는지도 확인한다. 요청 속성과 세션 동작, 파라미터 맵의 첫 값·불변성은 공개 메서드에서 확인한다. `AbstractHttpActionRegistryTest`에 원본 별칭 변경과 내부 사본 분리, 미등록 이름·검증기의 기본 조회를 넣는다. 운영 요청·데이터는 사용하지 않는다.
4. Servlet API가 테스트 컴파일·런타임에 이미 공급되지 않으면 `build.gradle`에 `testImplementation "jakarta.servlet:jakarta.servlet-api:${jakartaServletVersion}"`만 추가한다. 루트에서 제공하는 JUnit·Mockito·AssertJ를 사용한다. 운영 의존성과 버전은 변경하지 않는다.

```powershell
& $g --offline --console=plain "${h}:test" `
    --tests 'com.nowone.web.cm.http.action.abst.AbstractHttpParamTest' `
    --tests 'com.nowone.web.cm.http.action.abst.AbstractHttpActionRegistryTest'
& $g --offline --console=plain "${h}:spotlessJavaCheck"
```

오케스트레이터가 두 테스트 XML과 변경 범위를 확인하고 `task_m100_199_stage1.md`를 작성한다. 검증 통과 및 승인 범위 확인 후에만 Stage 1 로컬 커밋을 남긴다.

## Stage 2 — 로그인 후처리와 Javadoc

1. `AbstractHttpLoginSuccessService.java`: `userInfo` null이면 첫 훅 전에 `NullPointerException`으로 중단한다. `doHandle` 결과가 null이면 고정 메시지를 가진 `IllegalStateException`으로 중단한다. 정상 시 `beforeHandle → doHandle → afterHandle` 순서를 유지하며 후처리와 호출자에 동일한 결과 객체를 전달한다. 훅 예외를 포장하거나 삼키지 않는다. 요청·응답에 새로운 null 제한을 두지 않는다.
2. `HttpLoginSuccessService.java`와 `HttpLoginFailService.java`: 실제 인자명·null 전제·반환과 예외 태그를 맞춘다. 성공 포트의 `CmException` 참조를 올바른 타입으로 해석되게 하고, 템플릿의 계약 위반 예외를 설명한다. 실패 포트의 `void` 반환 태그를 제거한다.
3. `AbstractHttpLoginSuccessServiceTest`에서 정상 순서·반환 객체, null 응답 허용, null 입력·결과에서 중단되는 지점, 훅별 예외 전파·이후 훅 미실행을 테스트 대역으로 확인한다.

```powershell
& $g --offline --console=plain "${h}:test" `
    --tests 'com.nowone.cm.http.service.abst.AbstractHttpLoginSuccessServiceTest'
& $g --offline --console=plain "${h}:javadoc"
& $g --offline --console=plain "${h}:spotlessJavaCheck"
```

`build/docs/javadoc/com/nowone/cm/http/service/`의 성공·실패 포트 문서가 생성됐는지 확인하고 `task_m100_199_stage2.md`에 기록한다. 해당 검증 종료 0과 범위 확인 후에만 Stage 2 로컬 커밋을 남긴다.

## Stage 3 — 최종 검증 및 보고

1. 직접 소비 계약은 `DefaultHttpParam`의 상속, `DefaultHttpLoginSuccessService.doHandle`의 사용자 반환, `SecurityAuthenticationProvider`의 `response=null` 전달 및 후속 권한 구성으로 확인한다. 현 저장소의 타입 참조·호출 검색에서 기존 `HttpParam.bind`를 직접 사용하는 소비자는 확인되지 않았으나 외부 소비자는 미검증이다. 범위 밖 이행이 필요하다는 사실이 발견되면 자동 변경하지 않고 중단한다.
2. 오케스트레이터가 쓰기 담당을 모두 조정한 뒤 대상 모듈 전체 테스트 포함 build, 독립 Javadoc, 포맷 및 소비자 컴파일을 최종 확인한다. 실행 도중 파일을 바꾸면 해당 증거를 다시 확보한다. 독립 검토에서 표준과 수락 조건을 확인하고 차단 지적이 남으면 커밋하지 않는다.

```powershell
& $g --offline --console=plain "${h}:build" "${h}:javadoc" "${h}:spotlessJavaCheck" @c
$env:GRAPHIFY_VIZ_NODE_LIMIT = '0'
graphify update .
git diff --check
```

JUnit XML에서 기대 클래스 모두 실행·실패/오류/건너뜀 0, Javadoc 파일 생성, 각 Gradle 작업과 Graphify 종료 0, HTML 미생성, 실제 변경 파일이 수행계획 §5에 속하는지 확인한다. `task_m100_199_stage3.md`, `task_m100_199_report.md` 및 todo에 검증과 미검증 범위를 기록한다. Stage 3 커밋과 최종 승인 요청까지만 진행하며 통합·push·Issue 종료·작업 트리 정리는 별도다.

## 실행 통제

- 각 Stage는 소스와 보고서를 같은 로컬 커밋으로 보존한다. 포맷 수정은 §5에 나열된 해당 Stage의 변경 Java 파일로 한정한다. 계획서·todo는 별도 계획 커밋 또는 해당 Stage/최종 보고 커밋에 경로를 지정해 포함한다. 전체 추가·전체 재포맷 금지.
- 실행 시작 시각·변경 파일 집계·커밋 개수를 상태 문서에 기록한다. 상한은 120분·30파일·6커밋이다. 7개 강제 중단 조건 적용, 실패·범위 초과·미결 설계 발생 시 `hold=BLOCKED`로 기록하고 미완료 Stage는 커밋하지 않는다. 승인 범위 밖 가정으로 우회하지 않는다.
- 현 단계에서 실행한 것은 공식 이슈/브랜치·파일과 소비 경로 확인뿐이다. 실제 기준선·빌드·테스트·Javadoc·Graphify는 미실행이며 승인 뒤 §0부터 확인한다.
