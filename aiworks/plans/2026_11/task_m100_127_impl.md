# #127 구현계획서 v1 — 최소 Core Runtime과 샘플 Scene 공급

- [Issue #127](https://github.com/NowOne/now-msa/issues/127), `m100`, `local/task127`, 기준 `dbea297e4`.
- [Batch 수행계획 v2](task_m100_127_v2.md) §5의 파일만 수정한다. 이 문서의 작업 1~4단계는 제품 설계상 Stage 1이다.

## 1. 구현 결정

1. 샘플은 클래스패스 `ui25d/stage1-scene.json`에 저장한다. 기존 `Ui25dApiController`의 `GET /adm/api/ui25d/scenes/stage1`에서만 제공한다. 이 경로는 기존 `/adm/**` 역할 확인을 사용한다. 임의 파일·사용자 JSON·가변 Scene 식별자를 받지 않는다. 본문에는 활성 페이지 URL의 context path를 고려한 동일 출처 Asset 주소만 전달한다. 캐시는 사용하지 않는다.
2. 서버는 현재 지원하는 `schemaVersion: "1.0"`의 좁은 작성 형태를 검증한다. 제한된 필드와 크기, 안정된 ID 및 중복 여부, 유한한 논리 좌표, 양의 투영 크기, 선언된 이미지와 버전, 시각 설정을 확인한다. 기본값→Preset 상속→Object override 순서, 존재하지 않는·순환 참조 및 위험 키를 확인하고 병합 결과를 다시 검증한다. 오류는 내부 파일 경로나 원문을 노출하지 않는 5xx 표준 응답으로 처리한다. 인증 실패는 기존 서버 정책을 그대로 따른다.
3. `CmApplication.loadScene`은 URL로 받은 Resolved Definition만 소비한다. 등록된 타입·버전·참조·필수 필드를 Runtime 생성 전에 다시 확인하고 복제 후 동결한다. 기동은 기존 Script 로딩 순서를 따른다. `/page/ui25d-test` 기본은 기존 Stage 0 검증 화면이고 `?runtime=stage1`에서만 Stage 1 Script와 Runtime을 선택한다. 기존 Stage 0 검증 코드는 수정하지 않는다.
4. 준비 중 Scene은 화면과 입력을 소유하지 않는다. 이미 전환 중이면 중복 요청을 무시한다. 준비·활성 실패 또는 종료 취소 시 후보만 정리하고, 성공 시에만 Root를 교체한다. 이전 정리 오류는 성공한 신규 Scene을 되돌리지 않는다. 대기 지연은 명시된 fixture에서 제한한다.
5. Asset 공유는 Application 단위로 Phaser 로더와 Texture 캐시를 사용한다. 키는 종류·버전·ID 조합이며 같은 키의 다른 정의를 거부한다. 로딩을 공유하되 소비자 취소는 개별 lease로 처리한다. 참조 0 및 객체 종료 후 텍스처를 회수하며 지연된 완료도 해당 인스턴스만 정리한다. ResourceScope는 역순 종료, 즉시 취소, 중복 dispose 일관성을 검증한다.

## 2. 단계별 변경과 합격 기준

| 단계 | 작업 | 자동 판정 |
| --- | --- | --- |
| 1. 서버 공급·검증 | 기존 컨트롤러, 샘플 JSON, 작성·실행 계약 검증과 범위가 좁은 서버 테스트 | 정상 Resolved 응답, invalid·누락·중복·버전·순환·위험 키 거부. 비인가 및 의도하지 않은 경로 접근이 기존 보안 경계를 우회하지 않음. |
| 2. Scene 생성·종료 | Runtime의 Registry·ResourceScope·Projection·Camera·Layer·정적 Object, 페이지 진입과 WebJar 로딩 | 최소 JS 단위 테스트와 인증된 localhost Chrome에서 1개 Scene 표시·종료. invalid Resolved는 생성 전 거부, 원본·Resolved 불변, 기존 Stage 0 진입 보존. |
| 3. 전환·공유 Asset | 동일 Root의 준비·활성 전환, 중복·취소·앱 종료, 공유 로딩 및 리소스 소유권 | 성공·실패·중복·종료 취소, 지연 콜백, 개별 취소와 최종 lease·Texture 해제, 부분 초기화 및 반복 종료 후 소유 자원 0. |
| 4. 통합·증거 | 엄격한 로컬 CSP 하의 인증 경로, Stage 0 smoke 회귀, 테스트 로그와 최종 보고 | 실제 공급 응답·Canvas·WebJar·CSP 통과 및 Stage 0 회귀, 지원 브라우저와 미실행 환경 명시, 승인 범위 대조. |

## 3. 실행 및 중단

- JDK 25 및 검증된 오프라인 캐시를 사용한다. 관리자 `bootJar`와 `Ui25dApiControllerTest` 대상을 각각 `--dry-run`해 `minify`·생성 테스트·부작용 있는 작업이 없는지 확인한다. 실제 `bootJar`는 `-x :now-cm:now-cm-webui:minifyJS`, 대상 테스트는 `:now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dApiControllerTest'`에 같은 제외를 적용한다. 루트 전체 테스트는 실행하지 않는다.
- `node --check`, `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage1.test.cjs`와 Chrome CDP의 `ui25d-stage1-smoke.cjs`를 사용한다. 서버는 loopback·테스트 H2, 테스트 로그인과 Node의 기존 WebSocket을 쓴다. 회귀에는 #126의 `ui25d-stage0-smoke.cjs`를 그대로 사용한다.
- 기존 빌드·브라우저로 결정적 결과를 얻을 수 없다면 실행 전에 중단한다. 구체 증거와 상태는 `.scratch/ui25d/127/`, 추적되는 요약은 표준 단계 보고서에 남긴다. Graphify는 HTML 없이 갱신한다.
- 각 단계는 검증 통과 후에만 보고서와 함께 커밋한다. 최종 보고 승인, 통합·push, Issue 종료는 별도다.
