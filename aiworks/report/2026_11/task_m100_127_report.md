# #127 최종 결과보고서 — UI25D Stage 1 Core Runtime

Batch 작업 1~4단계를 완료했다. 기존 관리자 환경에서 검증된 정적 Scene을 로딩·렌더링·전환·종료할 수 있다. [#127](https://github.com/NowOne/now-msa/issues/127), `m100`, `local/task127`. 수행계획 및 허용 파일은 [Batch 계약 v2](../../plans/2026_11/task_m100_127_v2.md), 실행 기준은 [구현계획 v1](../../plans/2026_11/task_m100_127_impl.md)에 있다.

## 구현 및 수락 조건

| 조건 | 결과 |
| --- | --- |
| 검증된 Scene 로딩·정적 렌더링·종료 | `/page/ui25d-test?runtime=stage1`에서 `GET /adm/api/ui25d/scenes/stage1`의 Resolved Definition 사용. 인증 200·익명 302, `no-store`, WebJar SVG 200. Phaser 4.2.1 Canvas에 샘플 이미지 픽셀 1,160개를 확인했고 종료 후 Canvas가 제거됐다. |
| 잘못된 정의 거부 | 누락·알 수 없는 속성·중복 ID·Preset 순환·잘못된 Asset 경로·종류·참조·버전을 검사한다. Node에서 잘못된 Resolved 응답 시 Phaser를 만들지 않음을 확인했다. |
| Scene 전환 상태 | 실제 Chrome·Edge에서 각각 20회 전환과 중복 무시, 이전 Scene 제거, 활성 참조 일치를 확인했다. 준비 및 활성 실패 복원·종료 이후 늦은 콜백 차단은 결정적 Node 주입 테스트로 확인했다. |
| 취소 및 리소스 | 개별 공유 Asset 취소·마지막 lease 회수와 늦은 로딩을 Node에서 검증했다. 실제 브라우저 반복 전환 후 Texture 제거, 대상 Loader 리스너 0, 활성 Scene 없음, Canvas 제거를 확인했다. |
| 배포·CSP·회귀 | 관리자 `bootJar`, JUnit 5건과 Node 9건 통과. Chrome·Edge의 엄격한 로컬 CSP에서 미처리 JS 예외·CSP 위반 0. Stage 0 기본 주소와 기존 Chrome smoke를 보존했다. |

샘플 서버는 읽기 전용 클래스패스 데이터에 한정한다. CMS·DB 스키마·공통 인증/CSP·의존성 버전은 변경하지 않았다.

## 검증 환경 및 남은 범위

- Windows 11, JDK 25, Node 26, Chrome Headless 158.0.8127.38 및 Edge Headless 158.0.4370.45. 데스크톱 1280×720·1920×1080, 모바일 360px 에뮬레이션을 확인했다.
- Safari 17+/macOS Ventura+, 실제 iOS 16+와 Android 12+, 최근 2년 내 Chrome/Edge의 나머지 버전은 미실행이다. 운영 CSP 통과는 선행 작업의 사용자 보고이며, 이번 직접 증거는 `script-src 'self'; object-src 'none'`의 로컬 관리자 환경이다.
- 실제 서버 업무 승인, 장시간 메모리 시험, 운영 CMS 경로 및 비동기 I/O 실패 주입의 실제 브라우저 재현은 이 이슈의 검증을 별도로 확장해야 한다.

## 단계 및 재현

| 단계 | 결과 |
| --- | --- |
| [1. 샘플 공급](../../working/2026_11/task_m100_127_stage1.md) | `780ef4709`. Gradle worker와 오프라인 캐시 문제는 사용자 승인 후 기존 저장소를 통한 캐시 보강으로 해결했다. |
| [2. 정적 Runtime](../../working/2026_11/task_m100_127_stage2.md) | `aa894cc12`. Node 테스트의 브라우저 전역 초기화를 고친 뒤 5건 통과, 실제 Canvas 출력·종료 확인. |
| [3. 전환·정리](../../working/2026_11/task_m100_127_stage3.md) | `49b9dff3e`. 범위 내 Node 9건 및 Chrome Scene 교체 20회·정리 통과. |
| [4. 통합 회귀](../../working/2026_11/task_m100_127_stage4.md) | Chrome·Edge 실제 서버 smoke 및 기존 Stage 0 전체 smoke 통과. |

1. JDK 25와 의존성이 준비된 캐시에서 `.\gradlew.bat --offline :now-mvc-server:now-admin-mvc-server:bootJar :now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dApiControllerTest' -x :now-cm:now-cm-webui:minifyJS`로 검증한다. GenTest는 실행하지 않는다.
2. `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage1.test.cjs`를 실행한다.
3. localhost `8021`의 관리자 H2 테스트 서버, 임시 브라우저 프로필 및 loopback CDP에서 `UI25D_CDP_PORT`, `UI25D_TEST_ID`, `UI25D_TEST_PASSWORD`를 프로세스 환경에 설정한다. `node now-cm/now-cm-webui/src/test/js/ui25d-stage1-smoke.cjs`와 `ui25d-stage0-smoke.cjs`를 별도 깨끗한 브라우저 프로필에서 실행한다.

단계별 증거는 `.scratch/ui25d/127/`에 보관했다. 작업 1~4단계의 승인은 수행계획 v2에 대한 사전 일괄 승인으로 처리했다. **최종 결과 승인, 통합·push, Issue 종료는 별도 승인 대상이다.**
