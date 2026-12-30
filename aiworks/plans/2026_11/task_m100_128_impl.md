# #128 구현계획서 v1 — Object·Sprite·캐릭터 이동 및 WORLD 깊이 정렬

- [Issue #128](https://github.com/NowOne/now-msa/issues/128) · `m100` · `local/task128` · 기준 `e1b8dbff3` · 2026-11-30.
- [수행계획서 v1](task_m100_128.md)은 작업지시자의 `승인`으로 승인됐다. Batch를 명시하지 않았으므로 실행은 **Interactive**이며, 원본 수행계획서의 front matter는 승인 대상 이력으로 보존한다.
- 작업 1~4단계 모두 제품 설계상 **Stage 2**다. 수정 범위는 수행계획 §5를 따른다.

## 1. 구현 계약

### 정의와 렌더링

- `/page/ui25d-test?runtime=stage2`에만 Stage 2 진입 스크립트를 연결한다. `GET /adm/api/ui25d/scenes/stage2`는 기존 `/adm/**` 인증·권한을 사용하여 검증된 읽기 전용 샘플만 공급한다. 요청의 임의 파일·Asset URL·캐릭터 JSON을 받지 않는다. 기존 Stage 0·1 페이지와 Stage 1 Scene 응답 형식을 유지한다.
- 기존 `schemaVersion: "1.0"`의 image 형태를 그대로 받는다. Stage 2에서는 로컬 `spritesheet`와 `visual.type: "sprite"` 및 유한한 양수 `motion.speed`를 추가로 검증한다. 서버와 브라우저가 등록 Asset ID·종류·버전·경로, 프레임 번호 및 허용 키를 확인한다. 샘플은 검증된 로컬 `walker.png`만 사용한다. 표는 32×40px 단위, 방향별 3프레임(정지 1, 보행 2) × 4방향을 기본안으로 한다.
- `CmObjectFactory`가 정의에서 image/sprite를 생성하고 AssetManager는 기존 소유권·캐시·리스너 계약을 재사용한다. `CmTransform`을 `x/y/z` 논리 위치의 단일 작성자로 두고 Visual이 현재 위치를 읽어 화면에 반영한다. 방향별 `idle`/`walk`에는 고정 프레임 대응을 사용한다. Scene 간 전역 애니메이션 키를 공유하거나 남기는 방식은 피한다.

### 이동과 화면 순서

- `moveTo(x, y)`는 직선, `movePath([{x,y}, …])`는 지정 순서대로 이동한다. 입력 경로를 복제·검증하고 새 명령은 기존 이동을 취소한다. `delta`(ms)를 초로 바꿔 프레임당 논리 거리 예산을 계산하고 최대 100ms로 제한한다. 같은 위치의 waypoint는 건너뛰고 남은 거리 예산은 다음 구간에 적용한다. 이동은 `z`를 쓰지 않는다.
- 방향은 절대값이 큰 논리 축의 부호로 결정하고 동률은 X축 우선이다. 이동 시 `walk`, 도착·정지·취소 시 마지막 방향의 `idle`을 적용한다. 이동 소유권은 명령 단위로 바뀌며 취소·객체 제거·씬 종료 시 즉시 무효화한다. 이전 명령 또는 애니메이션 완료가 이후 상태를 덮어쓰지 못한다.
- WORLD 표현은 `groundY = project({x,y,z:0}).y`와 등록 순번으로 비교한다. 정렬이 필요한 경우만 갱신하고, 정렬 결과를 실제 Phaser 표시 목록에 반영한다. 피킹은 같은 목록의 위쪽 대화형 객체를 선택한다. 높이 `z`와 외형 애니메이션은 깊이 키를 바꾸지 않는다. 순번은 Scene 내부에서만 생성하며 JSON에 기록하지 않는다.

## 2. 단계별 변경과 수락 기준

| 작업 단계 | 변경 범위 및 판정 |
| --- | --- |
| **1. 정의·렌더링 기반** | 서버 샘플·검증과 브라우저 Registry에서 기존 image 및 새 sprite 계약을 처리한다. Factory·Transform·Visual을 연결한다. 대상 JUnit/Node에서 미등록, 버전·종류 불일치, 음수·범위 밖 프레임을 거부한다. 인증된 `/page/ui25d-test?runtime=stage2`에서 이미지 및 sprite가 보이고 기존 Stage 1 기본 동작과 인증 경계를 유지하는지 확인한다. |
| **2. 이동·방향·애니메이션** | Motion·Direction·Animation을 Phaser 프레임 루프에 연결한다. 같은 총 시간의 다른 delta 분할, 0 길이 구간, 여러 waypoint를 한 번에 지나는 경우, 4방향과 동률, walk/idle 전환을 Node에서 고정 입력으로 검사한다. 실제 페이지에서도 명령 전후 논리 위치와 프레임 전환을 관찰한다. |
| **3. 깊이·입력·생명주기** | 바닥 접점과 최초 등록 순번 정렬, 포인터 선택, 취소·제거·씬 종료 연동을 완성한다. 실제 Chromium에서 교차·동률 복귀·`z` 변경마다 픽셀과 클릭 결과를 대조한다. 겹친 객체 제거 후 남은 객체가 선택되고, 이전 명령과 지연 콜백이 Transform/Animation을 바꾸지 않는지 확인한다. |
| **4. 통합 검증·보고** | 관리자 `bootJar`, Node 및 대상 JUnit, 기존 Chrome Stage 0·1 smoke, 새 Stage 2 Chrome·Edge smoke, 엄격한 로컬 CSP를 확인한다. 공식 지원 브라우저 중 미실행 범위를 구분해 보고한다. |

## 3. 검증·정리

1. JDK 25와 `C:\gh2` 오프라인 캐시를 우선 사용한다. `bootJar`와 `:now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dApiControllerTest'`를 대상으로 `-x :now-cm:now-cm-webui:minifyJS`를 적용한다. 먼저 `--dry-run`에서 압축·clean·GenTest가 없음을 확인한다. 승인 Java 파일에만 Palantir 포맷터를 적용한다.
2. `node --check`, `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage2.test.cjs`, `node now-cm/now-cm-webui/src/test/js/ui25d-stage2-smoke.cjs`를 사용한다. localhost 관리자 테스트 서버·인메모리 H2와 Chrome/Edge의 임시 프로필·loopback CDP를 사용한다. 인증은 기존 로컬 테스트 세션으로 처리하며 증거에서 자격증명과 쿠키를 제외한다.
3. 실제 검증은 1280×720 데스크톱, 필요시 DPR 2 보조 조건과 고정 포인터·애니메이션 입력을 사용한다. 기존 콘솔·CSP 및 Stage 0·1 회귀에 새 실패가 없어야 한다. Safari와 실제 모바일은 실행 환경이 확보된 경우에만 통과 판정을 내린다.
4. 증거는 `.scratch/ui25d/128/`, 결과는 `aiworks/working/2026_11/task_m100_128_stage{N}.md`에 남긴다. 소스 변경 후 HTML 없이 Graphify를 갱신한다. 각 단계의 롤백 단위는 해당 커밋이고, 미완료 단계는 커밋하지 않는다.

## 4. 승인 요청

현재 요청은 **구현계획서 v1 및 작업 1단계 소스 수정·로컬 검증 승인**이다. Interactive이므로 작업 1단계 완료 후 다음 단계 승인을 요청한다. 작업지시자가 수행계획 v1의 범위를 **Batch 모드로 별도 명시 승인**하면 그 승인 범위에서만 자동 진행한다. 최종 승인·통합·Issue 종료는 별도다.
