# #126 구현계획서 v1 — UI25D Stage 0 검증

- Issue: [NowOne/now-msa#126](https://github.com/NowOne/now-msa/issues/126) · `m100` · `local/task126` · 기준 커밋 `d91eae7ec`
- 승인 근거: [수행계획서 v1](task_m100_126.md)에 대해 2026-11-29 사용자 메시지 `승인`에 이어 `Batch  승인`으로 작업 1~4단계를 사전 일괄 승인했다. 이 구현계획서 및 소스 수정 승인은 대기 중이다.
- 아래 1~4단계는 모두 제품 설계상 **Stage 0**이다. 실행 승인 후 단계 검증·커밋·허용 범위·중단 조건을 확인하여 자동 진행한다.

## 1. 검증 환경과 착수 조건

1. 관리자 서버의 로컬 loopback 주소와 기존 인메모리 H2 구성을 사용한다. 기동 전에 활성 프로필·외부 서비스 설정·데이터소스·포트·실제 CSP 출처를 확인한다. 인증이 필요하면 기존 로그인과 로컬 테스트 세션을 사용한다. 접근 불가 시 보안 설정이나 역할을 바꾸지 않는다.
2. JDK 경로 `C:\dev\jdk\jdk25`(Temurin 25.0.2), Node.js 26.13.0, Chrome 158.0.8127.38을 확인했다. PATH의 기본 Java는 21이므로 현재 검증 프로세스에서만 `JAVA_HOME`과 PATH를 지정한다. Edge 158.0.4370.45는 교차 검증 후보로 기록한다. 실제 모바일 확인은 장비 및 버전이 확보되면 별도로 수행한다.
3. 조사한 로컬 Gradle 캐시에서 Phaser 4.2.1 JAR을 찾지 못했다. 이는 아티팩트 부재 확정이 아니다. 승인 후 실제 오프라인 해석 결과를 기록한다. 누락이 확인되면 허용된 저장소를 통한 의존성 확보 또는 해당 아티팩트 제공을 별도 요청한다. 의존성 버전을 변경하지 않는다.
4. 서버 기본 CSP(`CmCspFilter`)는 `object-src 'none'`만 지정한다. 이 상태에서 브라우저가 잘 실행되어도 `unsafe-eval` 불필요를 입증할 수 없다. 운영 정책과 동등한 `script-src` 또는 `default-src`가 강제된 응답에서 반드시 재확인한다. 정책 원본을 확인하지 못하면 F02의 운영 동등성은 미검증으로 기록한다. CSP를 완화하거나 브라우저 보안을 비활성화하지 않는다.

## 2. 검증 명령과 판정 방식

후보 태스크는 다음과 같다. JDK 25를 지정하고, 먼저 `--dry-run` 결과에서 생성 테스트, `clean`, WebUI minify 또는 그 하위 태스크가 없음을 확인한 뒤 동일한 태스크를 실행한다. `dist/` 원본은 빌드 전후 변경 여부를 대조한다.

```powershell
$env:JAVA_HOME = 'C:\dev\jdk\jdk25'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat --offline :now-mvc-server:now-admin-mvc-server:bootJar -x :now-cm:now-cm-webui:minifyJS --dry-run
.\gradlew.bat --offline :now-mvc-server:now-admin-mvc-server:bootJar -x :now-cm:now-cm-webui:minifyJS
```

생성된 실행 JAR의 경로를 확인한 뒤, 기존 인메모리 H2가 활성인 로컬 설정에서만 `java -jar <실행 JAR> --server.address=127.0.0.1 --server.port=<비어 있는 포트>`로 기동한다. 실제 응답과 브라우저에서 증거를 수집하고 기동한 프로세스만 종료한다. 오프라인 해석·기동이 실패하면 종료 코드와 원인을 기록한다.

`node --check`로 변경 JS를 확인하고, 브라우저 검증은 Chrome의 임시 프로필 및 loopback 디버깅 연결에서 기존 Node WebSocket으로 수집한다. 드라이버는 고정 입력과 페이지 관측값을 비교하고 실패나 timeout을 비정상 종료로 처리한다. 보존 로그에는 인증 쿠키, 자격 증명, 내부 비밀을 남기지 않는다. 자동 확인에 필요한 인증 세션을 확보하지 못하면 Interactive 확인으로 범위를 구분하고 미증명 항목을 명시한다.

## 3. 작업 단계

| 단계 | 허용 범위와 작업 | 완료 기준 |
| --- | --- | --- |
| **1. WebJar·CSP·최소 실행** | `cfg.template.mappings.xml`에 `phaser: 4.2.1`을 등록한다. 기존 `test.html`·`ui25dlayout.html`은 로딩과 컨테이너에 한해 필요시 수정한다. `pagejs/test.js`에 최소 Canvas fixture 초기화를 둔다. 수집 자동화가 필요하면 승인 범위 내 `src/test/js/ui25d-stage0-smoke.cjs`를 작성한다. | 같은 서버 요청에서 `/page/ui25d-test`, 버전 경로의 Phaser WebJar, nowJS/pagejs 로드 순서, HTTP 200과 JS 응답, `Phaser.VERSION`, Canvas 생성, 페이지 오류/CSP를 확인한다. 서버나 정책이 준비되지 않은 경우 증거 범위를 명시하고 다음 단계 승인을 기다린다. |
| **2. 좌표·입력** | 기존 페이지·pagejs·검증 스크립트에서 고정 투영/화면 fixture와 관측값을 제공한다. | 알려진 논리 좌표로부터 계산한 예상값과 실제 화면·DOM·선택 결과를 비교한다. zoom 0.5/1/2, scroll/viewport offset/resize, DPR 1/2, origin/scale/z/offset, 타일·중첩·동일 depth 복귀를 확인한다. 오차 ≤ 1 CSS px, 중복 입력 0. 모달·HTML 소비, 드래그 무클릭, 선택 불가 전경 통과를 확인한다. |
| **3. 종료·전환** | pagejs와 검증 스크립트의 테스트용 Scene 두 개와 실패 주입으로 확인한다. 업무 호출 및 운영 Runtime을 추가하지 않는다. | 20회 이상 생성·종료하고 이전 Scene 유지/복원, 준비·활성 실패 및 취소와 공유 Asset 소유권을 확인한다. 입력 Scene 최대 1개, 소유 리스너·타이머·DOM·lease 잔존 0, 화면·포커스·입력 복원. timeout은 일반 실패 및 늦은 정리와 구분한다. |
| **4. 측정 및 게이트 판정** | 기존 자동화에서 수집 가능한 최소 측정만 추가하고 단계·최종 보고서를 작성한다. | 환경·측정 기간·횟수·fixture와 FPS, p95 frame time, 메모리 관측 방법 및 한계를 기록한다. F01~F24를 개별 판정하고 PoC 33/33과 실제 통합 실행을 구분한다. 미실행 필수 게이트와 이관 후보는 위험·담당 설계 Stage·승인 상태를 남긴다. |

각 단계에서 변경 파일을 수행계획서 §5와 대조한다. 증거는 `.scratch/ui25d/126/`에, 요약·명령·종료 코드·잔여 위험은 `aiworks/working/2026_11/task_m100_126_stage{1..4}.md`에 기록한다. 소스 변경 후 HTML 없이 Graphify를 갱신한다. 동일 구현·조건·환경에서 이미 확보한 증거는 재사용하고, 변경된 경계만 재검증한다.

## 4. 정리·롤백·승인

- 공통 Gradle 의존성, 추적 `dist/`, Spring Security, DBML, 공개 API, 운영 Runtime, 설계 원본은 변경 범위 밖이다. 허용 목록 밖 수정을 필요로 하면 범위 변경 승인을 받는다.
- 롤백 단위는 검증 단계 커밋이다. 미완료 단계는 커밋하지 않고 확인한 결과를 보존한다. 종료 시 이번 작업의 서버·브라우저 프로세스를 정리한다.
- 현재 요청은 **구현계획서 v1 및 승인된 작업 1~4단계의 소스 수정·로컬 검증 승인**이다. 승인 후 수행계획 §4의 자동 전이 조건을 충족한 단계만 자동 승인한다. 필수 검증 실패, 미결 결정, 예산 초과, 범위 위반 등 강제 중단 조건에는 `hold=BLOCKED`로 기록하고 후속 단계를 실행하지 않는다. 최종 보고 승인, 설계상 Stage 1 진입, 통합·Issue 종료는 각각 별도다.
