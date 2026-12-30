# #129 구현계획서 v1 — UI25D Stage 3

- [GitHub #129](https://github.com/NowOne/now-msa/issues/129) · `V1.0.0`(`m100`) · `local/task129` · 기준 `ef910cfbd` · 2026-11-30.
- [수행계획서 v1](task_m100_129.md)은 작업지시자의 “#129 수행계획서 v1을 Batch 모드로 승인”으로 승인됐다. 아래 작업 1~4단계의 허용 파일과 실행 예산은 수행계획서 §5 및 front matter를 따른다.

## 1. Stage 3 진입·입력·Hotspot

- `/page/ui25d-test?runtime=stage3`에서만 추가 스크립트와 `GET /adm/api/ui25d/scenes/stage3` 샘플을 연결한다. 동일 샘플 진입점에서 허용된 `sceneId`로 기본 장면과 전환 대상 장면을 선택한다. 서버가 로컬 파일과 허용 ID를 결정한다. Stage 0 기본 URL과 Stage 1·2의 JSON·스크립트 로딩 계약은 유지한다.
- 서버와 브라우저는 사물·Hotspot·Behavior 참조의 존재·중복, 유한한 좌표·양수 크기, 등록된 Action·Window·API·Scene 참조 및 허용 속성을 검증한다. Hotspot은 투영된 시작점을 기준으로 한 사각형 Phaser Hit Area를 사용한다. 사물과 같은 WORLD 표시 순서에 참여시키며, 선택하지 못했을 때만 배경으로 넘긴다.
- `CmInputManager`는 현재 선택 정책을 Phaser에 위임하고 클릭 자격만 관리한다. 포인터 ID, 시작 좌표, 시작 대상, 활성 Scene을 묶는다. CSS 화면 좌표에서 시작점과의 거리가 8px 이상이거나 다른 포인터가 참여하면 해당 제스처의 클릭을 폐기한다. 같은 대상에 대한 주 포인터의 정상 종료만 선택으로 전달한다. `pointercancel`, 캡처 상실, 모달 열림, Scene 비활성화·종료는 진행 중 제스처와 hover를 지운다. Modal과 DOM 창의 입력은 배경 선택보다 먼저 소비한다. 기존 Stage 2 `onSelect`의 호출 계약을 보존한다.

## 2. 순차 실행·소유권·Scene Commit

- 호출자는 Action 목록을 검증해 `CmActionExecutor`에 전달하고 `completed`, `failed`, `canceled`, `ignored` 중 하나로 확정되는 결과를 받는다. 등록된 Stage 3 시연 범위는 `moveTo`, `lookAt`, `playAnimation`, `wait`, `emitEvent`, `openWindow`, `closeWindow`, `requestApi`, `changeScene`이다. `changeScene`은 마지막에만 허용한다. 성공한 단계의 다음 Action만 시작하며, 의존 대상 제거·범위 종료·명령 교체는 즉시 대기와 늦은 쓰기를 차단한다.
- 기존 `CmResourceScope`를 재사용한다. Scene에서 실행·대상 수명을 관리하고 객체 제거는 렌더링 해제 전에 연결된 실행과 리소스를 닫는다. 전체 실행의 중복 키는 소유 인스턴스와 실행 키, 대상 제어 채널은 Scene·대상 인스턴스·채널의 조합이다. 동일 실행은 기본 `ignore`, 이동·방향·애니메이션은 기본 `replace`를 적용한다. 독립된 조회만 제한적으로 병행한다. 이번 샘플에는 별도 대기열을 열지 않는다.
- 채널 취득과 반환은 소유 토큰과 일치할 때만 유효하다. `wait:false`에서 다음 Action이 진행되더라도 작업 핸들은 대상·소유 Scope에 남아 실제 완료·교체·취소 시 해제된다. 기존 Motion 티켓으로 현재 명령만 취소하고 Transform 갱신은 객체 프레임 경로에 유지한다. 객체의 명시적 애니메이션 소유권이 있는 동안 자동 walk/idle을 보류하고 종료 시 현재 Motion 상태로 복귀한다.
- Scene EventBus에서 같은 루트 실행 ID와 카운터를 파생 이벤트 및 비동기 경계에 전달한다. 샘플의 상한은 시퀀스 Action 64개, 루트 연쇄 64회, 동기 재귀 깊이 16, Scene 프레임당 시작 64회, 동시 API 조회 8개다. 등록된 처리기는 종료 또는 유한 시간 초과 후 자원을 정리한다. Scene 준비 대기는 기존 Scope 시간 제한을 재사용하며, 조회는 3초로 제한한다. 예산 초과는 해당 연쇄를 실패시키고 새 Action을 막는다.
- `CmSceneManager`의 기존 `load()` 반환 계약을 유지한다. Stage 3 전환은 App 소유로 준비하며 Commit 전까지 요청 취소를 전달한다. 후보 Scene은 표시/준비와 별개로 입력·Action을 차단한다. App 활성·취소 여부와 현재 전환 요청을 Commit 직전에 확인한다. 활성 Scene 참조 교체 및 전환 Action의 성공 확정 후 새 입력을 열고 이전 주소의 Scope를 닫는다. 이전 Scope 취소는 이미 확정된 성공을 바꾸지 않는다. Commit 전 실패·취소는 새 Scene을 정리하고 기존 입력을 복원하며, 중복 전환은 `ignored`로 처리한다. Commit 후 해제 오류는 기록하고 새 Scene을 유지한다.

## 3. nowJS ContentWindow와 서버 조회

- `base/ui/cm/cm.content.window.js`는 Phaser나 `ui25d`에 의존하지 않는다. 등록된 화면 ref, 소유 범위, 호출 요소를 받아 단일 모달을 열고 닫는 인터페이스를 제공한다. Stage 3에서만 이를 로드해 등록된 기존 `/adm/corp-company-view`를 같은 출처의 프레임으로 연다. 페이지의 기존 서버 인가와 CSP를 적용하고, 로그인이나 거부로 끝난 경우 정상 업무 화면 로딩으로 간주하지 않는다.
- 모달은 제목·접근 가능한 닫기 버튼과 Escape 닫기를 제공한다. 창에 포커스를 가두고 키 입력·포인터가 배경으로 흐르지 않게 한다. 닫을 때 살아 있는 호출 요소 또는 현재 활성 Scene의 입력 표면에 포커스를 돌려준다. 중복 열기는 기존 창을 사용하고 Scene 소유 창만 전환에서 정리한다. 브라우저 검증에는 기존 화면의 렌더링, 실제 포커스, 닫기 후 배경 클릭 횟수를 포함한다.
- `Ui25dReadApiRegistry`의 첫 엔트리는 `stage3-object-summary`다. `GET /adm/api/ui25d/queries/{ref}?objectId=…`에서 샘플에 등록된 `objectId` 하나만 받아 같은 샘플 데이터의 ID와 표시 이름을 반환한다. Spring Security의 기존 `/adm/**` 관리자 규칙과 호출 시 서버 측 관리자 권한을 사용한다. 등록되지 않은 ref는 404, 누락·중복·추가·유효하지 않은 파라미터는 400, 권한 부족은 기존 인증 필터 정책에 따라 거부한다. 운영 데이터·외부 URL 전달 및 변경 호출은 구현하지 않는다. 브라우저는 ref와 응답 형식을 확인하고 Signal과 3초 제한을 적용하며 로그인 리다이렉트를 조회 성공으로 처리하지 않는다.

## 4. 단계별 산출물과 검증

| Stage | 변경과 검증 |
| --- | --- |
| 1. 입력·Hotspot·Scene 공급 | 기존 Application·Registry·Scene·Layer 및 새 입력·Hotspot, 샘플·템플릿 연결. 신규 Node와 대상 JUnit에서 기존 정의 호환, 잘못된 정의와 참조, 겹침·드래그·멀티터치·취소·비활성 상태를 검증한다. |
| 2. Action·Scope·전환 | Executor·EventBus·객체 수명·Scene 전환을 연결한다. Node에서 단계 순서, 이중 실행·경합, 작업 수명, 가짜 시간 및 제어된 응답을 사용한 예산, Commit 전후와 정리 실패를 검증한다. |
| 3. ContentWindow·조회 | 독립 Window, Stage 3 데모 진입과 조회 Registry를 연결한다. Node·대상 JUnit에서 잘못된 ref·파라미터, 차단된 변경, 인가·취소를 검사하고 로컬 인증 Chrome에서 기존 화면·포커스 스모크를 확인한다. |
| 4. 브라우저 통합·회귀 | 동일 패키지로 인증 Chrome·Edge에서 Stage 3 전체 경로를 실행하고 기존 Stage 0~2 smoke를 수행한다. 문서·프레임 응답, CSP, 클릭 집계, 포커스, 전환·실패 결과를 남긴다. 단계 보고서를 커밋한 뒤 최종 보고서 승인으로 넘어간다. |

- 기준선 Node 19건이 확인됐다. 구현 착수 시 `JAVA_HOME=$(/usr/libexec/java_home -v 25)`를 사용하고, 아래 Gradle 명령을 먼저 `--dry-run`으로 확인한다. `GenTest`, `clean`, `dist/` 재생성 작업이 있으면 실행하지 않는다. 승인 Java 파일에서만 저장소의 Palantir 포맷을 적용한다.

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./gradlew --offline \
    :now-mvc-server:now-admin-mvc-server:bootJar \
    :now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dApiControllerTest' \
    -x :now-cm:now-cm-webui:minifyJS
  node --test now-cm/now-cm-webui/src/test/js/ui25d-stage{1,2,3}.test.cjs
  ```

- 브라우저 스모크는 테스트 프로필 H2, `localhost:8021`, 격리된 loopback CDP를 사용한다. Stage 0~2 기존 스모크와 새 `ui25d-stage3-smoke.cjs`를 `UI25D_CDP_PORT`, `UI25D_TEST_ID`, `UI25D_TEST_PASSWORD`로 실행하고 보고서에 자격증명을 남기지 않는다. macOS에서 JDK 25·Node·Chrome은 확인했다. Stage 4의 Edge 실행 환경은 현 작업기에서 아직 확인되지 않았다. Stage 4에서 Edge를 검증하지 못하면 그 단계의 Batch 통과를 기록하지 않고 보류한다.
- 각 Stage에서 `git diff --check`와 수행계획서 §5 범위를 대조한다. 명령·종료 코드·신규/회귀 실패를 `.scratch/ui25d/129/`와 단계 보고서에 남긴다. 소스 변경 후 HTML 없이 Graphify를 갱신한다. 단계별 커밋이 롤백 단위이며, 강제 중단 사유가 발생하면 현재 단계의 커밋을 생성하지 않는다.

## 5. 승인 요청

현재 요청은 **구현계획서 v1과 Stage 1~4 소스 수정·로컬 검증·단계 커밋 승인**이다. 앞선 Batch 사전 승인은 이 승인 후 적용되며, 수행계획서의 범위·예산·중단 조건을 충족하는 단계만 자동 전이한다. 최종 보고, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
