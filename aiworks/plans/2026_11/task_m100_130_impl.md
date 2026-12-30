# #130 구현계획서 v1 — UI25D Stage 4 공간 콘텐츠와 기업 홈페이지 MVP

- [GitHub #130](https://github.com/NowOne/now-msa/issues/130) · `V1.0.0`(`m100`) · `local/task130` · 기준 `a079b9e89` · 2026-11-30.
- [수행계획서 v1](task_m100_130.md)은 작업지시자의 “#130 수행계획서 v1을 Batch 모드로 승인”으로 승인됐다. 기업 홈페이지 샘플, Chrome 고정 부하와 내부 작업 1~4단계의 범위는 그 문서 §2~§5를 따른다.

## 1. 정의·배포 인터페이스

- `/page/ui25d-test?runtime=stage4`에만 추가 리소스를 연결한다. `GET /adm/api/ui25d/scenes/stage4`는 `stage4-home`과 같은 기업 안내 샘플의 전환용 `stage4-lobby`만 읽는다. Scene ID, WebJar 경로 및 배치 설정은 체크인한 샘플에서 결정한다. Stage 0 기본 진입, Stage 1~3 서버 경로·응답과 #129의 회사 정보 iframe 계약을 유지한다.
- Stage 4 `contents`는 겹치지 않는 ID, `preset`, `source`, `renderer`, `layout`, `presentation`을 명시한다. 고정 호환표는 `board / text(canvas) / single / WORLD`, `shelf / card(canvas) / row / WORLD`, `bubble / text(dom) / single / ANCHORED`다. 서버와 Runtime이 이 표와 필수 키·수치·사물 및 에셋 참조·Source ref를 각각 검사한다. Stage 4에서만 `contents`를 허용하며 이전 응답에는 필드를 내보내지 않는다.
- WORLD 배치 좌표는 기존 논리 좌표계, ANCHORED는 등록된 사물 ID와 투영 픽셀 단위 오프셋을 사용한다. Canvas 카드의 이미지는 선언된 기존 에셋 ID만 사용할 수 있다. 샘플은 Scene당 콘텐츠 최대 64개, 행 최대 8개 항목, 문자열 최대 200자를 사용한다. 임의 HTML·URL 및 미등록 타입을 거부하고 서버 샘플 바이트 상한을 유지한다.

## 2. Source·렌더링·Scene 소유 범위

- `static`은 정의에 포함된 텍스트·카드 데이터만 반환한다. `api`는 서버의 허용 목록 `stage4-corporate-notice`에 등록된 안내 항목을 `GET /adm/api/ui25d/contents/{ref}?itemId=…`에서 읽는다. `itemId`는 등록 값인 `welcome`으로 고정하고, 잘못된·중복·추가 파라미터와 미등록 ref를 각각 400·404로 거부한다. `/adm/**` 정책과 호출 시 서버 관리자 역할을 확인한다. 응답은 샘플 텍스트에 한정하고 `no-store`를 적용한다.
- Source는 Scene 인스턴스 내에서만 동일 ref·파라미터의 **진행 중 요청**을 병합한다. 결과를 다른 Scene 또는 세션에 재사용하지 않는다. 해제 함수로 소비자만 제거하되 마지막 소비자나 Scene 종료가 남은 네트워크를 취소한다. 타임아웃은 3초로 제한하고, 인가 거부·오류·취소에서는 기존 텍스트를 지우며 늦은 응답을 반영하지 않는다. 서버의 구독 채널과 영속 캐시는 도입하지 않는다.
- Renderer는 텍스트·카드의 표시 자원을, Layout은 single·row 오프셋을, Presentation은 표시·정리 및 좌표 변환을 맡는다. Preset은 세 책임의 등록 조합이다. WORLD 콘텐츠는 기존 WORLD 컨테이너와 바닥 접점 정렬 규칙을 쓰고 선택 이벤트를 소비하지 않는다. DOM Bubble은 `textContent`와 입력을 소비하지 않는 Overlay를 사용한다.
- ANCHORED는 기존 객체 Transform·Visual과 최종 카메라 행렬을 읽고 Canvas CSS rect 및 Overlay 원점을 함께 적용한다. Phaser 렌더링에 맞춰 위치를 갱신하고 별도 게임 루프를 도입하지 않는다. 이전 Scene은 Commit에서 Overlay를 비활성화하고 종료에서 요청·DOM·리스너를 해제한다. 후보 Scene은 Commit 전에 조회·구독·DOM 표시를 시작하지 않는다.

## 3. MVP 통합과 측정

- 기업 홈페이지에서 카메라 이동과 제한된 확대/축소(0.5~2배)를 기존 `CmCamera`에 위임한다. Stage 3에서 구현한 `CmActionExecutor`, 객체 직선 이동, `CmApiRegistry`, nowJS ContentWindow를 재사용한다. Stage 4 페이지는 샘플에 필요한 Action과 UI 이벤트만 연결한다.
- Chrome 스모크는 사물과 Hotspot 선택, 등록 조회, `?ui25d=1` 회사 정보 실데이터 표시, Escape·모달 닫기 및 포커스 복귀를 검증한다. Board·Shelf·Bubble의 실제 Canvas 및 DOM 위치를 비교하고 0.5/1/2배·scroll·resize·DPR 1/2에서 Anchor 오차 ≤1 CSS px를 확인한다. 별도 브라우저 프로필의 권한 없는 요청과 Spring 계약 테스트의 비관리자 역할을 권한 분리 증거에 포함한다.
- 성능 부하는 Stage 4 스모크가 같은 Runtime에 조립하는 로컬 검증 fixture로만 제공한다. 승인된 정적 객체 100·이동 캐릭터 10·Canvas 콘텐츠 30·HTML Anchor 10·동시 창 1개·Scene 전환 20회를 사용한다. 워밍업 뒤 120프레임을 3회 채집하고, FPS는 총 프레임 간격으로, p95는 표본 간격으로 계산한다. 초기 로딩·전환 시간과 종료 전후 Texture·DOM·요청·구독·리스너를 함께 기록한다. 절대 FPS는 비교 지표이고, 시나리오 완주·자원 회수·회귀 성공을 판정 조건으로 삼는다.

## 4. 작업 단계별 검증과 복구

| 작업 단계 | 산출물 및 통과 조건 |
| --- | --- |
| 1. 콘텐츠 정의·샘플 공급 | 서버와 브라우저의 Stage 4 호환표, 잘못된 조합·Source·대상·경로 거부. 기존 Stage 1~3 응답과 Node 회귀 유지. |
| 2. 표현·생명주기 | Board·Shelf·Bubble, Scene 소유 요청·구독·DOM 해제. 고정 Promise의 취소·늦은 완료, 동일 Scene 병합과 Scene 간 불공유 및 서버 역할·입력 검사. |
| 3. MVP | 기업 안내 샘플에서 카메라→직선 이동→피킹→REST→회사 정보 모달을 인증 Chrome으로 검증. 권한 없는 별도 프로필·Anchor 위치·Scene 종료를 확인. |
| 4. 회귀·성능 | 같은 패키지·엄격한 로컬 CSP로 Chrome Stage 0~4와 고정 부하를 실행한다. 단계 결과와 최종 보고 작성. Edge·Safari·실기기·운영은 미실행으로 명시. |

- 구현 착수 시 `JAVA_HOME=$(/usr/libexec/java_home -v 25)`와 오프라인 Gradle 캐시로 다음 대상의 `--dry-run`을 먼저 확인한다. 생성 테스트, `clean`, `dist/` 재생성이 있으면 실행하지 않는다. 승인된 Java 파일에만 저장소 Palantir 포맷을 적용한다.

  ```bash
  JAVA_HOME=$(/usr/libexec/java_home -v 25) ./gradlew --offline \
    :now-mvc-server:now-admin-mvc-server:bootJar \
    :now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dApiControllerTest' \
    -x :now-cm:now-cm-webui:minifyJS
  node --test now-cm/now-cm-webui/src/test/js/ui25d-stage{1,2,3,4}.test.cjs
  ```

- 브라우저는 인메모리 H2와 임시 테스트 계정, `127.0.0.1`에 바인딩된 관리자 서버 및 Chrome CDP를 사용한다. 로컬 서버 실행 옵션으로 `http.csp.header=script-src 'self'; object-src 'none'`를 지정하며 운영 또는 공통 CSP 파일은 변경하지 않는다. 인증 스모크에는 기존 `UI25D_CDP_PORT`, `UI25D_TEST_ID`, `UI25D_TEST_PASSWORD` 인터페이스를 사용하고 보고서에 자격 증명을 남기지 않는다.
- 기존 Node 기준선은 26건이다. 서버·브라우저 기준선을 착수 후 같은 환경에서 확인한다. 로그는 `.scratch/ui25d/130/`, 단계 보고는 `aiworks/working/2026_11/`에 남긴다. 검증 종료 코드 0·신규 실패 0·범위 일치 및 단계 커밋을 확인한 후 자동 전이하고, 강제 중단 사유가 발생하면 미완료 단계는 커밋하지 않는다. 소스 변경 뒤 HTML 없이 Graphify를 갱신한다.

## 5. 승인 요청

**구현계획서 v1과 작업 1~4단계 소스 수정·로컬 검증·단계 커밋 승인**을 요청한다. 승인 후 수행계획서의 Batch 범위와 중단 규칙으로 실행한다. 최종 결과보고서, 통합·push, Issue 종료 승인은 각각 별도다.
