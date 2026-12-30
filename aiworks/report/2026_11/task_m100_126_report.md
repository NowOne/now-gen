# #126 최종 결과보고서 — UI25D Stage 0 로컬 통합 검증

## 판정

승인된 Batch 작업 1~4단계의 **로컬 검증 절차와 보고서 작성 완료**. 실제 now-msa 관리자 서버에서 배포·렌더링·좌표·입력·Scene 수명 측정 경로를 확인했다. F01~F24는 **PASS 8, PARTIAL 14, CONTRACT 2**다. 운영 정책 동등성·실제 기기·미구현 계약 등 잔여 항목의 처리와 제품 설계상 Stage 1 착수는 작업지시자 결정이 필요하다.

- Issue [#126](https://github.com/NowOne/now-msa/issues/126), 마일스톤 `m100`, 브랜치 `local/task126`
- 기준: [설계 v0.5 §24](../../../docs/prd/ui25d/ui25d-design-v0.5.md#24-단계별-개발-계획), [수행계획 v1](../../plans/2026_11/task_m100_126.md), [구현계획 v1](../../plans/2026_11/task_m100_126_impl.md)
- 초기 커밋의 `ui25d.js`와 `pagejs/test.js`는 모두 빈 파일이었다. 이번 변경은 기존 `/page/ui25d-test`의 검증용 소스에만 해당한다. 운영 Runtime, 공통 CSP, 공개 API, Gradle 의존성 버전, DBML을 변경하지 않았다.

## 1. 실제 검증 증거

| 작업 | 증거 |
| --- | --- |
| [1. 배포·CSP·최소 실행](../../working/2026_11/task_m100_126_stage1.md) | `da02ecba7`. 인증된 페이지 및 Phaser·pagejs 각 HTTP 200, Phaser 4.2.1, `640×360` Canvas에서 예상 픽셀, 로컬 `script-src 'self'; object-src 'none'`에서 콘솔 경고·오류 0 |
| [2. 좌표·입력](../../working/2026_11/task_m100_126_stage2.md) | `46458e225`. DPR 1/2 × 확대율 0.5/1/2 전부 통과. scroll·viewport offset·CSS 크기 변경, Anchor 오차 0 CSS px, 타일 선택·Depth·모달·HTML 입력·드래그 검증 |
| [3. 종료·전환](../../working/2026_11/task_m100_126_stage3.md) | `8018280e0`. Scene 전환 20회, 준비·활성 오류와 취소 3종, 의도적 timeout 1회 구분, 활성 입력 Scene 최대 1, 소유 자원 0 및 포커스 복원 |
| [4. 성능 측정 절차](../../working/2026_11/task_m100_126_stage4.md) | Chrome 158 Headless/Windows 11/DPR 2, 120개 frame 간격, 59.95 FPS, p95 16.9ms. 힙 및 DOM·리스너 관측 경로 확보. 부하 한계나 누수 부재의 보장은 아님 |

처음에는 오프라인 캐시의 Spring Boot 플러그인 해석 실패, 인증된 페이지의 스크립트 누락, CSS 직접 변경 후 입력 좌표 불일치로 각각 보류했다. 승인 후 같은 의존성으로 캐시를 보강하고, Thymeleaf fragment 안으로 스크립트를 옮기고, Phaser ScaleManager로 UI 크기를 변경한 뒤 각각 재검증했다. 재검증 로그는 `.scratch/ui25d/126/`의 `gradle-dry-run-resumed.txt`, `gradle-bootjar-pagejs.txt`, `chrome-stage2-retry.txt`, `chrome-stage3.txt`, `chrome-stage4.txt`에 있다. 이전 실패 로그도 같은 경로에 남겼다.

## 2. F01~F24 판정 및 잔여 검증

`PASS`는 이 이슈에서 실행한 최소 검증 범위의 통과다. `PARTIAL`은 일부 증거, `CONTRACT`는 문서 계약만 있음이다. 설계 v0.5의 독립 Node.js·Python·SQLite PoC 33/33은 기존 증거이며 이번 테스트 합계에 중복 산입하지 않는다. 아래 이관은 모두 **제안·미승인**이다.

| ID | 판정 | 근거 및 잔여 범위 | 후속 검증 제안 |
| --- | --- | --- | --- |
| F01 | PARTIAL | Phaser 4.2.1 고정·Chromium 실행. 실제 모바일/최소 브라우저 지원 미확정 | Stage 0 종료 전 지원 범위 승인 |
| F02 | PARTIAL | 엄격한 로컬 스크립트 정책 통과. 작업지시자가 CSP 통과를 보고했으나 운영 설정 원본과 동등성은 독립 확인하지 못함 | Stage 0 종료 전 운영 증거 확인 |
| F03 | PASS | 설계 PoC 왕복과 실제 등각 바닥 입력으로 투영 확인 | Stage 1에서 Runtime 회귀 |
| F04 | PASS | 확대율·scroll·viewport offset·CSS 크기 변경 조합 | Stage 1, 실제 회전은 이후 |
| F05 | PASS | origin·scale·높이 fixture, 중첩 객체·타일·모달·드래그·HTML 입력 | Stage 2~3에서 실서비스 입력과 터치 |
| F06 | PASS | 앞뒤 전환과 동일 깊이 복귀 시 픽셀·선택 일치 | Stage 2, 복합 가림 Stage 6 |
| F07 | PASS | DPR 1/2에서 DOM Anchor 오차 0 CSS px | Stage 1에서 페이지 통합 회귀 |
| F08 | PASS | 최소 fixture의 부분 준비 실패·Scene 반복 종료 및 잔존 정리 | Stage 1에서 실제 관리자 계약 회귀 |
| F09 | PARTIAL | 의도적 deadline·지연 완료 관찰. 자식 deadline 경쟁 및 전체 Scope 미검증 | Stage 1, 순환 대기·부분 종료 위험 |
| F10 | PARTIAL | 전환 전 취소 복원과 과거 Node abort PoC. 실제 I/O/Tween 취소·지연 콜백 미검증 | Stage 1·3, 종료 이후 상태 변경 위험 |
| F11 | PARTIAL | 과거 순차 실행 PoC. 전체 Action 동시성 정책과 실패 전파 통합 없음 | Stage 3, 중복 동작 위험 |
| F12 | PARTIAL | 기존 Preset 병합 PoC. 실제 등록과 병합 전체 검증 없음 | Stage 1, 잘못된 정의 해석 위험 |
| F13 | PARTIAL | 기존 Python 최소 Schema. 전체 작성·최종 Schema, 참조·Java 검증 없음 | Stage 1·7, 클라이언트/서버 판정 차이 |
| F14 | CONTRACT | 서버 Registry 구현·응답 계약·호출 인가 미실행 | Stage 3, 실제 등록 API만 활성화 |
| F15 | CONTRACT | 이번 로그인은 페이지 접근 확인. Registry·테넌트·CSRF 통합은 미검증 | Stage 3·7, 인가 및 데이터 경계 |
| F16 | PARTIAL | 기존 SQLite 실험만 확인. 실제 DB·동시 요청·만료·외부 부작용 미검증 | 변경 API 도입 전, 중복 업무 위험 |
| F17 | PASS | 관리자 `bootJar`와 실제 WebJar HTTP 200·일반 Script 로딩 | Stage 1 배포 회귀 |
| F18 | PARTIAL | 기존 정의 불변·독립 상태 PoC, Phaser fixture 정리. Component 관리자 미구현 | Stage 1~2, 부분 초기화 누수 |
| F19 | PARTIAL | Phaser `postrender`와 실제 Anchor 일치. Runtime 단일 작성자·dirty·전체 pipeline 미구현 | Stage 1~2, 상태 불일치 |
| F20 | PARTIAL | 실제 Scene fixture 전환·오류 복원. 앱 종료 경쟁·비동기 준비 충돌·깜빡임 미검증 | Stage 1, 전환 경쟁과 화면 손실 |
| F21 | PARTIAL | 기존 토큰/lease PoC. 실제 Action·Tween·대상 제거 통합 미검증 | Stage 3, 늦은 쓰기 및 제어권 충돌 |
| F22 | PARTIAL | 실제 Phaser 공유 Texture lease 정리. AssetManager 로더·실제 cache 경합 미검증 | Stage 1, 공유 자산 조기 해제 |
| F23 | PARTIAL | 실제 HTML/Canvas 입력 소비 및 이전 Renderer/Event 예산 PoC. 운영 EventBus/Content 통합 미검증 | Stage 3~4, 이벤트 중복·순환 위험 |
| F24 | PASS | 최소 fixture의 FPS·p95·힙·DOM 카운터 측정 절차 확인. 처리량 기준·운영 예산은 미확정 | 각 기능 Stage에서 부하 시험과 허용치 확정 |

## 3. 재현

1. JDK 25로 `.\gradlew.bat --offline :now-mvc-server:now-admin-mvc-server:bootJar -x :now-cm:now-cm-webui:minifyJS`를 실행한다. 캐시를 확보한 환경이 전제다. 생성 테스트를 실행하지 않는다.
2. 생성 JAR을 기존 `test`/인메모리 H2 프로필, `--server.address=127.0.0.1 --server.port=8021`로 기동한다. 로컬을 검증할 때 프로세스에 `HTTP_CSP_HEADER`를 `script-src 'self'; object-src 'none'`으로 지정할 수 있다.
3. 설치된 Chrome을 임시 사용자 프로필과 loopback CDP로 기동한다. 예: `--headless --remote-debugging-address=127.0.0.1 --remote-debugging-port=0 --user-data-dir=<임시 디렉터리> about:blank`. `DevToolsActivePort` 첫 행을 `UI25D_CDP_PORT`에, 테스트 자격증명은 `UI25D_TEST_ID`·`UI25D_TEST_PASSWORD`에 프로세스 환경 변수로 지정한다.
4. `node now-cm/now-cm-webui/src/test/js/ui25d-stage0-smoke.cjs`를 실행한다. 종료 코드 `0`에서 6개 좌표/입력 조건, Scene 정리 결과, 성능 측정 JSON을 확인한다. 측정값 자체에는 성공 임계값을 적용하지 않는다.

## 4. 승인 요청

Batch 작업 1~4단계는 승인된 수행계획 v1에 따라 자동 승인했다. **이 보고서의 최종 승인** 및 F별 잔여 검증·이관 판단을 요청한다. 제품 설계상 Stage 1 진입, 통합(merge·push), Issue 종료는 각각 별도 승인 사항이다.
