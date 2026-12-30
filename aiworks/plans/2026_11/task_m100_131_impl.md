# #131 구현계획서 v1 — UI25D Stage 5 Preset·Plugin

[수행계획서 v1](task_m100_131.md) · [GitHub #131](https://github.com/NowOne/now-msa/issues/131) · `m100` · `local/task131`(`1a242d066`).
작업지시자가 수행계획 v1과 Batch Stage 1~4를 승인했다. 이 문서는 구현계획 초안이다. 소스 수정·로컬 검증·단계 커밋은 아직 승인되지 않았다.

## 1. 구성 계약

- **입력과 참조.** Stage 5 샘플 JSON에는 고정된 구성 버전, Preset 목록, 두 Scene 정의를 둔다. Preset 정의는 `{id, version, extends?, config}`, 인스턴스는 `{id, preset, overrides?}`, 참조는 `{id, version}` 형식이다. `extends`는 단일 상위 Preset을 가리킨다. ID와 버전은 길이가 제한된 문자열로 검증하고 정확한 쌍으로만 등록·조회한다. 같은 ID의 다른 버전은 허용하되 같은 쌍을 중복 등록할 수 없다. Framework Default는 현재 구성 버전에 고정하며 해석에 필요한 버전이 없으면 실패한다.
- **해석.** `CmPresetResolver`가 JSON 검사, 전체 상속 그래프 검증, 부모 우선 병합, 독립 결과 생성을 담당한다. 순환과 미등록 부모는 사용하지 않는 Preset에서도 검출한다. 입력은 예측 가능한 깊이·노드 수·등록 개수 한도를 적용하고, 모든 중첩에서 예약 키와 JSON으로 표현할 수 없는 값을 거부한다. 배열은 전체를 교체하며 상속 메타데이터와 Runtime 상태는 병합하지 않는다. 병합 결과는 호출자 간 상태를 공유하지 않는 읽기 전용 데이터다.
- **등록과 메타데이터.** `CmRegistry`에 `has`를 추가하고 기존 `register/get` 의미는 유지한다. `CmPluginRegistry`는 애플리케이션별 인스턴스로, 배포 코드만 식별자·버전·factory·지원 Schema/표시 조합을 등록할 수 있다. 등록 완료 후 객체는 수정할 수 없고, 메타데이터 조회에는 factory를 노출하지 않는다. 첫 범위는 `renderer`/`canvas`/`WORLD`/`single` 조합이다. Schema는 선언형 타입·필수 여부·열거·범위·nullable만 사용하고 알 수 없는 필드를 거부한다. 예제 renderer는 제한된 색상·글자 크기와 선택적 접두어를 사용한다. 상속에서 Renderer 종류를 바꿔 호환되지 않는 설정이 남으면 최종 검증이 실패한다.
- **로딩과 실행 분리.** `CmApplication`에 Stage 5 전용 진입을 추가한다. 동일 출처의 고정 WebJar JSON 경로만 허용하고, 기존 관리자 Scene URL 검사를 완화하지 않는다. Stage 5 진입 스크립트가 배포 Plugin을 등록·동결한 뒤 두 고정 Scene 키만 선택한다. JSON은 스크립트 경로나 함수를 공급하지 않는다. 기존 기본 Scene 데이터와 Plugin 콘텐츠는 분리해 전자는 기존 검증기로, 후자는 Preset 해석과 Registry Schema로 검증한다. Plugin 콘텐츠 ID를 기본 객체·콘텐츠와 중복 사용할 수 없다. Stage 5 예제에서는 고정된 단일 텍스트 Source와 WORLD 좌표만 지원하며, 서버 API·Scene Action을 추가로 열지 않는다.
- **렌더링 연결.** 검증된 설정과 잠긴 Registry를 Scene 수명에 전달한다. `CmContentPresentation`의 기존 WORLD 표시 지점이 등록 factory와 만나는 확장 지점이다. 전체 Scene 유효성 확인 후에만 factory를 호출한다. 등록 renderer가 만든 Phaser 표시 객체는 기존 WORLD 컨테이너와 Scene scope가 소유한다. 교체·실패·종료 경로에서 기존 Scene의 동작과 자원 정리를 유지한다. Stage 5 두 구성은 같은 등록 ID/버전으로 다른 Preset과 덮어쓰기 결과를 보여준다. Stage 0~4에는 이 구성 형식이나 Plugin을 주입하지 않는다.

## 2. 실행 단계 및 검증 책임

아래 경로는 [수행계획 §5](task_m100_131.md#5-예상-영향-범위--허용-파일-목록)의 접두 경로 기준이다. 담당자는 자기 단계의 대상 검사와 증거를 남기고, 총괄은 모든 변경을 대조한 후 최종 통합 검증을 수행한다.

| Stage | 작업 범위와 산출물 | 전이 전에 확인할 증거 |
| --- | --- | --- |
| 1. Preset 해석 | `core/cm.preset.resolver.js`, 필요 시 `core/cm.registry.js`, `ui25d-stage5.test.cjs`, Stage 1 보고 | 수정 전 기존 Node와 Chrome 회귀 기준선. 대상 Node에서 병합 순서·배열·생략·명시적 `null`, 메타데이터 제외, 버전 격리, 원본 불변, 잘못된 타입·키·참조·순환·깊이 제한 확인. |
| 2. Plugin·Schema | `core/cm.plugin.registry.js`, 필요 시 `ui25d.js` 및 Stage 1의 Registry/테스트 파일, Stage 2 보고 | 대상 Node에서 중복·미등록·버전 오류·늦은 등록·미지원 조합·필드·잘못된 `null`을 거부하고, 메타데이터의 불변성과 거부 경로의 factory 호출 0건 확인. |
| 3. Runtime과 예제 | `core/cm.application.js`, 필요 시 `core/cm.registry.js`, `scene/cm.scene*.js`(수행계획에 명시된 두 파일만), `content/cm.content.presets.js`, `content/cm.content.renderer.js`, `content/cm.content.presentation.js`, `test.html`, `pagejs/stage5.js`, `samples/stage5-renderer.js`, `samples/stage5-scene.json`, Stage 5 테스트·스모크 및 Stage 3 보고 | 대상 Node에서 허용 경로, 구성 검증 선행, 기존 Scene과의 격리, 종료 확인. 로컬 Chrome에서 동일 엔진·Plugin을 사용하는 두 고정 구성의 실제 Canvas 렌더 객체와 설정 차이, 전환 후 이전 표시의 제거, 콘솔/CSP 오류 부재 확인. |
| 4. 통합 회귀 | Stage 4 보고, 최종 보고, todo 갱신. 통합 검증과 허용 파일 대조. | Node Stage 1~5, 로컬 Chrome Stage 0~5, 승인된 파일과 커밋 대조. Graphify 갱신으로 HTML이 생성되지 않았는지 확인. 최종 보고 승인 요청. |

## 3. 명령·환경과 중단 기준

- **Node:** 저장소 루트에서 `$d = 'now-cm/now-cm-webui/src/test/js'`; 기준선 `node --test (1..4 | ForEach-Object { "$d/ui25d-stage$_.test.cjs" })`, 단계 대상 `node --test "$d/ui25d-stage5.test.cjs"`, 최종 `node --test (1..5 | ForEach-Object { "$d/ui25d-stage$_.test.cjs" })`. Node 파일을 명시해 전체 테스트 및 GenTest를 실행하지 않는다.
- **로컬 브라우저:** Windows의 JDK 25 및 Chrome을 사용한다. 현재 셸 기본 Java는 21이므로 `JAVA_HOME`과 `PATH`를 JDK 25로 지정한 뒤 `java -version`을 확인한다. `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:bootJar --offline --dry-run`에서 생성 테스트·`clean`·`dist/` 재생성 작업이 없을 때만 `--dry-run`을 제거한다. 루프백 관리자 서버와 임시 테스트 계정·격리 H2, 루프백 Chrome CDP 및 임시 프로필을 사용한다. 기존 엄격한 CSP 로컬 옵션을 쓰고 공통/운영 설정은 건드리지 않는다. `UI25D_CDP_PORT`, `UI25D_TEST_ID`, `UI25D_TEST_PASSWORD`를 사용하는 각 `node "$d/ui25d-stage<N>-smoke.cjs"` 명령으로 확인한다. 브라우저 기준선은 Stage 0~4, 신규 확인은 Stage 5, 최종 회귀는 Stage 0~5다. #130의 macOS 로그는 현 Windows 환경의 기준선으로 대체하지 않는다.
- **증거:** 명령마다 종료 코드, 테스트 건수·실패, Chrome 체크 결과, 변경 목록을 `.scratch/ui25d/131/`에 저장한다. 자격 증명은 쓰지 않는다. Graphify는 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`로 갱신하되 무시된 산출물 외 변경을 커밋하지 않는다. 외부 환경·타 브라우저·부작용이 있는 관리자 테스트는 미실행으로 기록한다.
- **자동 전이와 롤백:** 각 단계에서 종료 0, 신규/기준선 초과 실패 0, §5 허용 파일·예산 준수, 단계 보고 및 커밋을 확인한다. 필수 기준선이나 검증을 마련하지 못하거나 실행 실패·범위 초과·미결 설계·외부 연동·사용자 변경 충돌이 발생하면 `hold=BLOCKED`를 기록하고 해당 단계는 커밋하지 않는다. 성공 단계의 커밋을 롤백 단위로 삼는다. Stage 4가 끝나면 최종 보고 및 이후 통합·Issue 종료를 각각 승인받는다.

## 4. 승인 요청

`#131 구현계획서 v1과 Stage 1~4 소스 수정·로컬 검증·단계 커밋을 승인`해 주면, 승인된 Batch 범위에서 Stage 1을 시작한다. 최종 결과보고, merge·push 및 Issue 종료는 포함하지 않는다.
