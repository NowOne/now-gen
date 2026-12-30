---
mode: INTERACTIVE
---

# 관리자 두 메뉴의 JSON 전환 검증 결과

공통 코드와 부서 사용자 중 하나를 직접 열면 Thymeleaf가 빈 화면 양식을 본문 밖에 한 번 제공한다. 시험 서버에서 `now.a2ui.menu-pages=share-code,hr-dept-user`로 두 메뉴를 허용하고 공통 코드 → 부서 사용자 → 공통 코드 → 뒤로 → 앞으로 순서로 이동했다. 각 이동에서 페이지 POST 응답은 JSON 한 건이었고, 원본은 동일한 요소로 남았다. 업무 데이터 조회와 화면별 JS 번들은 별도 요청이다.

[작업 계획](PLAN.md) · [활성화와 복구](../../../docs/manual/a2ui/README.md) · [실제 메뉴 시험](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs) · [오류 회귀 시험](../../../now-ui/now-js/test/menu-response.test.mjs) · [응답 계약 시험](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/A2uiAdminViewTest.java)

## 수락 조건과 관찰

| 조건 | 변경 전 관찰 | 변경 후 관찰 |
|---|---|---|
| AC1 | 직접 진입한 공통 코드에 보관된 공통 원본이 0개였다. | 두 메뉴에 원본이 각각 1개다. 원본에 초기 데이터·선택 화면·시작 표시가 없고, 실제 화면의 양식 복제본은 위젯 생성 후 분리된다. |
| AC2 | 지원 헤더를 넣어도 HTML 뷰 이름이 반환됐다. | 전용 응답은 허용한 초기값만 싣고 `no-store`를 설정했다. 구 클라이언트, 비대상, 401·403 상태, Classic과 편집 경로는 유지했다. |
| AC3 | 클라이언트 연결 전에는 대상 메뉴도 HTML 응답을 받았다. 빈 문자열 JSON을 성공한 HTML처럼 적용하는 문제도 재현했다. | 최초 추가 메뉴 POST와 기존 WebJar admin.js 직접 요청은 0회였다. 왕복과 이력 이동마다 활성 Surface 1개를 유지하고 이전 초기값과 부서 선택을 제거했다. 소속 등록 창에 값을 입력한 채 이동하고 재진입해 미저장 값·배경·열린 모달이 남지 않음을 확인했다. 필수 양식 누락과 잘못된 버전·뷰·초기값·빈 문자열을 거부한 뒤 HTML 재시도에 성공했다. |

[A2uiAdminView](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/A2uiAdminView.java)가 기존 화면 선택까지 마친 뒤 다음 조건에 따라 메뉴 응답을 결정한다.

| 입력 | 기존 | 변경 후 |
|---|---|---|
| 두 대상 메뉴의 일반 최초 GET | 위젯 양식이 각 본문에 포함 | 바깥에 공통 원본 1개, 본문에서는 복제본 사용 |
| 허용 메뉴 POST, `X-Now-Page: a2ui-v1` | HTML 조각 | JSON을 검사하고 등록된 화면 모듈과 양식을 준비한 뒤 본문만 교체 |
| 지원 헤더가 없거나 허용하지 않은 정상 메뉴 POST | HTML 조각 | 기존 HTML 조각 |

## 검사와 복구

변경 전 기준 `12ae1df907f753221b2b5f6a9a1e404715814733`에서 분기한 `local/task-a2ui-menu`의 대화형 Full · HIGH 작업이다. 번호 없는 내부 요청으로 원격 작업을 하지 않았다. 변경 전용 폴더는 `D:/nowworks/wt/task-a2ui-menu/now-msa`다.

- 구현 커밋은 공통 원본 `30a527bef`, 서버 계약 `5b4f803bf`, 메뉴 전환 `423ee98b7`, 양식·모달 보완 `3d2472efb`다.
- Kotlin·Java 업무 소스 생성 없이 오프라인 Gradle과 루프백 H2, Chrome을 사용했다. 단계별 최초 실패와 수정 결과는 작업 폴더 `build/red1.log`~`red3.log`, `green1.log`~`green3.log`에 기록했다.
- now-js 타입 검사, Node 277건, 개발 모드 브라우저 20건, 배포 미리보기 21건을 통과했다. 해시 청크 지연·실패 시험은 미리보기에서만 실행한다. 브라우저 원본은 `build/vite-browser3.log`다. 관리자 서버에서 56개 화면과 재시작 뒤 권한 회수도 검사했다. 문서 링크 확인은 `python -B scripts/check-docs.py`로 진행했다.
- 전 도메인 격리 기준선 583건이 통과했다. 첫 단계 검사에서 E2eData.java의 줄바꿈 오류를 발견해 Spotless로 수정했다. 보완한 최종 소스에서 Gate 583건, 경계 11건, 아키텍처 3건을 통과했다. 원본은 `aiworks/quiality/2026-12-25/hyper-waterfall/12-30-39_all`의 단계별 evidence.json이다.
- 설정을 빼고 재시작하면 기존 A2UI HTML 응답으로 복구한다. 공통 양식 자체를 되돌릴 때는 서버와 WebJar를 이전 빌드로 함께 복구한다. 설정을 바꾸지 않은 배포에서는 JSON이 기본 비활성이다. 원본 없는 문서와 비대상 화면은 기존 HTML 경로를 유지한다.
- 재전송 여부와 요청 수를 확인했다. 실제 전송량·체감 속도 개선 수치를 측정하지 않았으며, 다른 메뉴로 확대하지 않았다. 통합 후 Graphify로 소스 그래프를 갱신했다.

## 검증 1회차 · FINAL

- 검증 HEAD 423ee98b74beab785b4b51995728a4cdc46d8192 · 트리 a2443e299520436e5ad2290440c7763e992567bb
- 판정 FAIL

독립 검증자가 2026-12-25 12:54:03~12:59:57 KST에 작업 폴더와 Git 트리를 대조하고 Node 20건과 H2·Chrome 및 서버 시험 9건을 재실행했다. 모든 자동 시험이 통과했지만 별도 재현에서 필수 양식이 없는 부서 사용자 응답이 본문 교체를 허용했다. 모달을 열고 떠났다가 다시 여는 경우와 지원 헤더를 보낸 401 응답도 검사가 부족했다.

`node --test now-ui/now-js/test/menu-response.test.mjs`에서 SimpleTree 양식이 없어도 응답이 처리되는 실패를 확인했다(`build/red4.log`). 공통 원본과 등록된 화면 컴포넌트의 양식을 본문 교체 전에 검사하도록 수정했다. 첫 모달 시험은 숨겨진 버튼을 직접 눌러 열기를 기다리다 실패해 기존 업무 시험의 등록 액션을 재사용했다. 401과 403 상태를 유지하는지와 원래 뷰를 보존하는지도 함께 검사했다.

모달을 연 채 공통 코드로 이동하자 `body.modal-open` 또는 `.modal-backdrop`이 10초 뒤에도 남았다(`build/modal-backdrop.log`). A2UI가 위젯을 제거하기 전에 세션 종료 시점에 그 화면의 모달을 닫도록 [기존 정리 함수](../../../now-ui/now-js/src/lib/ui/common/modal.js)를 재사용했다. 모달이 있던 메뉴를 이력으로 다시 열고 두 번째 이탈까지 확인했다.

### 수정 후 재현 명령

관리자 서버 시험에서 Playwright 모듈 경로를 `NODE_PATH`에 지정하고 `A2UI_E2E=true`로 실행했다. Vite 시험은 설치된 Chrome을 `CHROME_PATH`에 지정한다.

```powershell
pnpm.cmd --dir now-ui/now-js typecheck
pnpm.cmd --dir now-ui/now-js test
pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership layout
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiBrowserTest' --tests '*A2uiAdminViewTest' --rerun
python -B scripts/worktree.py waterfall stage --base $(git rev-parse 12ae1df90) --domain all --risk HIGH --offline
python -B scripts/worktree.py waterfall final --base $(git rev-parse 12ae1df90) --domain all --risk HIGH --offline
```

관리자 서버 시험과 동시에 실행한 Vite 재검사에서 부서 사용자 시험 2건이 시간 초과됐다. 변경 전 코드로 돌던 해당 검사를 종료한 다음 같은 검사 그룹을 최신 소스에서 별도로 재실행했다. 최종 근거는 `build/node6.log`, `build/green6.log`, `build/vite-browser3.log`, `build/stage3.log`, `build/final2.log`에서 확인할 수 있다.

## 검증 2회차 · FINAL

- 검증 HEAD 3d2472efb2d4ad8dbf6a12ffe5e929c601ee004c · 트리 a69239895c9a0b43eb4524cdf967485e421778d3
- 판정 PASS

독립 검증자가 2026-12-25 13:09:32~13:15:35 KST에 기준 커밋부터의 전체 변경과 이전 회차의 실패 원인을 재검사했다.

| 조건 | 독립 확인 내용 |
|---|---|
| AC1 | 관리자 시험 원본에서 미저장 값 입력 후 이탈, 배경 정리, 재진입과 빈 입력 확인, 두 번째 이탈을 대조했다. |
| AC2 | 헤더가 있어도 401과 403 모의 응답을 유지하는 서버 시험과 JSON 초기값 결과를 대조했다. |
| AC3 | 별도 재현에서 두 화면의 공통 원본과 위젯 중 하나가 빠진 일곱 경우를 거부하고 정상 두 경우를 처리했다. 응답이 늦으면 새 이력 이동을 유지하고 빈 초기값과 재요청의 예시 값도 구분했다. |

직접 수행한 Node 핵심 시험은 20건 모두 통과했다. 추가 모의 시험에서 지원 헤더와 새 요청 우선 처리를 확인했다. 두 시범 메뉴의 실제 전환 응답은 빈 초기값이었다. 별도 초기값은 서버 및 클라이언트 모의 시험으로 확인했으며 실제 업무 데이터로 첫 조회 조건을 바꾸는 시험은 포함하지 않았다.

검증 전후의 HEAD와 트리, 인덱스, 작업 파일이 일치했다. 이번 회차에서는 브라우저를 다시 실행하지 않고 새 H2·Chrome 실행 원본 9건과 Node·Vite 결과, `13-08-49_stage`의 실행 트리를 대조했다. `13-15-26_final/evidence.json`과 `build/final2.log`에서 전체 1,131건, 계약 11건, 추가 검사 71건의 통과를 확인했다. 도메인별 최종 집계는 통과 1,150건, 실패 0건, 건너뜀 0건이다. 추가 차단 결함은 없었다.

## 최종 승인 및 로컬 통합

2026-12-25 작업지시자가 검증 결과를 최종 승인하고 `local/devel` 통합을 요청했다. 승인한 보고서 커밋은 `14aaafc92dbfb4cf633103a72dfcda6104e25c68`이며, 검증한 구현 이후에는 이 결과 문서만 추가됐다.

`local/devel`을 `12ae1df90`에서 `14aaafc92`로 충돌 없이 fast-forward했다. 검증한 구현과 통합된 세 모듈의 차이가 없음을 확인했다. 같은 환경에서 전체 검사 결과를 재사용하고 아래 명령으로 핵심 시험 43건을 다시 실행했다. 실패와 건너뜀은 없었다.

```powershell
node --test now-ui/now-js/test/menu-response.test.mjs now-ui/now-js/test/page-loader.test.mjs now-ui/now-js/test/page-scope.test.mjs now-ui/now-js/test/web.test.mjs
```

다른 메뉴로의 확대와 운영 환경 활성화는 이번 통합에 포함하지 않았다.
