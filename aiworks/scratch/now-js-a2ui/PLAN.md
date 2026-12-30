---
mode: INTERACTIVE
---

# now-js 관리자 전체 화면 A2UI 전환 계획

기존 즐겨찾기와 메뉴 주소를 유지한다. 전환 후에는 사용자가 `/adm/hr-dept-user`를 열면 A2UI에서 부서를 선택하고 소속을 변경할 수 있다. 기존 `?ui=a2ui` 링크도 계속 열린다. 전환 기간에는 문제가 생긴 화면만 기존 방식으로 되돌릴 수 있게 한다.

| 항목 | 기준 |
|---|---|
| 작성 기준 | 2026-12-24 · `e0d01d00a` · 승인된 내부 작업 계획 |
| 범위 | now-js 관리자 기본 40개와 선택 16개, 독립 경로가 없는 스크립트 5개의 처리 결정 |
| 구현 위험도 | Full · HIGH 예상. 관리자 공통 진입, 메뉴, 화면 수명 관리와 배포 번들에 영향 |
| 상태 | 2026-12-24 작업지시자가 계획 승인 및 구현 진행을 요청했다. 번호 없는 내부 작업으로 진행하며 운영 배포와 기존 화면 종료는 보류한다. |

## 1. 기준선과 목표

[기본 매핑](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/config/cfg.template.mappings.xml)과 [선택 매핑](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/config/optional/cfg.template.mappings.xml)의 활성 `admin/*` 뷰 56개가 [페이지 등록부](../../../now-ui/now-js/src/a2ui/pages.js)와 일치한다. 기존 조사에서 [실서버 브라우저 검사](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs)는 격리된 H2에서 `?ui=a2ui`로 56개 화면을 열어 조회·재조회를 통과했다(`BROWSER 56 []`). 부서 사용자 변경과 재시작 후 저장 화면 복원도 확인했다. **기본 주소로 진입하는 동작과 모든 화면의 쓰기 기능은 추가 검증 대상이다.**

- **전환 완료** — 배포본에 포함된 모든 관리자 경로에서 기본 주소와 Ajax 이동이 A2UI를 연다. 기존과 같은 권한으로 같은 업무 결과를 얻고, 기존 화면 전용 스크립트를 요청하지 않는다.
- **정리 완료** — 전환 결과와 복구 수단을 확인한 뒤 사용처가 사라진 기존 화면 전용 자산을 제거한다. 두 완료 시점을 분리해 기본 전환을 되돌릴 수 있게 한다.
- **유지할 것** — [공통 셸](../../../now-cm/now-cm-webui/src/main/resources/templates/a2ui/admin.html), 공용 Thymeleaf 위젯, `src/info`, `src/lib`, GraphQL 계약, A2UI 페이지 클래스와 업무 어댑터. [JSON 편집](../../../now-ui/now-js/src/a2ui/catalog/json.page.js)은 기존 업무 계약을 유지한다. 모든 작업을 JSON으로 표현하는 기능은 별도 과제다.
- **경계** — 인증용 로그인·비밀번호 변경, UI25D 전용 화면, Vite 개발 시작 화면은 56개에 포함되지 않는다. 관리자 로그인 관리 5개는 포함한다. 기존 A2UI 테스트·체크리스트, Studio, 게시 경로와 `ui=nowjs` 전용 진입은 회귀 검사에 포함한다.

## 2. 전환 순서와 전체 대상

아래 값은 `/adm/` 뒤의 경로다. `index`는 `/adm`으로 연다. A~B는 표준 21개, C~E는 어댑터를 쓰는 35개다. 선택 매핑을 제외하는 [최소 배포본](../../../now-mvc-server/now-admin-mvc-server/build.gradle)은 A·C·D만 대상으로 한다. 각 묶음에서 검증을 마친 경로만 기본값을 바꾼다.

| 순서 | 구성 | 수 | 경로 | 우선 확인할 업무 |
|---|---|---:|---|---|
| A | 기본 · 표준 | 12 | `share-code`, `share-ipfilter`, `share-authcode`, `share-solidcache`, `share-dbcache`, `ct-client`, `am-perm`, `am-entity-hash`, `login-alk`, `login-history`, `login-inuser`, `login-config` | 공통 코드부터 시작해 검색·정렬·페이징, 수정 가능 여부, 저장 후 재조회 비교 |
| B | 선택 · CMS 표준 | 9 | `cms-content-media-ref`, `cms-content-pub-event`, `cms-content-review`, `cms-content-revision`, `cms-preview-token`, `cms-route`, `cms-taxon`, `cms-webhook`, `cms-webhook-event` | 이력·상세·빈 목록, 허용 버튼과 읽기 전용 필드 |
| C | 기본 · 공통과 회사 | 8 | `tree`, `test1`, `index`, `select-company`, `corp-company`, `corp-company-view`, `corp-group`, `corp-schema` | 트리, 메뉴 이동, 업로드, 회사 전환 후 데이터와 선택값 초기화 |
| C | 기본 · 설정과 계정 | 5 | `share-group`, `share-config`, `share-serverkey`, `share-history`, `login-user-info` | 그룹 선택, 설정 저장, 이력과 계정 정보 노출 범위 |
| D | 기본 · HR | 7 | `hr-user`, `hr-dept`, `hr-dept-user`, `hr-vugroup`, `hr-vugroup-user`, `hr-group`, `hr-group-user` | 소속 선택·등록·수정·비활성화, 사용자 원본 보존 |
| D | 기본 · AM | 8 | `am-role`, `am-role-subject`, `am-role-perm`, `am-perm-subject`, `am-resource`, `am-menu`, `am-menu-perm`, `am-resource-perm` | 부여·회수, 다중 선택, 취소, 권한 없는 직접 요청 거부 |
| E | 선택 · FLM | 3 | `flm-attach`, `flm-file-folder`, `flm-file-manager` | 폴더별 파일 조회, 업로드·이동·다운로드, 실패 후 재시도 |
| E | 선택 · CMS 복합 | 4 | `cms-content`, `cms-board`, `cms-content-board`, `cms-content-taxon` | 게시판·분류 연결, 검토·게시, 버전과 공개 상태 재조회 |

각 경로마다 기존 기능 목록, 테스트 계정 권한, 초기 데이터, 요청과 결과, 저장 후 재조회, 실패 시 보존값, 증거 위치를 기록한다. 읽기 전용 화면은 변경 동작이 차단되는지 확인한다. 데이터가 없는 화면에는 검증용 표본을 넣고 빈 결과도 별도로 시험한다. `tree`, `test1`, `select-company`의 E2E 전용 권한을 운영 메뉴에 추가하지 않는다.

## 3. 구현 단계와 통과 조건

### 1단계 · 현재 동작 고정과 실패 테스트 작성

1. 구현 기준 커밋에서 XML 뷰·경로, A2UI 파일·어댑터, 서버 카탈로그, 메뉴 권한을 대조한다. 경로가 바뀌었으면 위 표와 차이를 먼저 기록한다.
2. [화면 인벤토리 검사](../../../now-ui/now-js/test/pagejs-inventory.test.mjs)와 [A2UI 검사](../../../now-ui/now-js/test/a2ui.test.mjs)에 전체·최소 구성의 누락, 중복, 잘못된 연결 검사를 추가한다. 경로 수만 같아도 연결이 틀리면 실패해야 한다.
3. 기존 화면과 A2UI를 같은 초기 데이터로 각각 실행해 업무별 기대값을 고정한다. 예를 들어 기존 인덱스는 모달 업로더를, A2UI는 인라인 업로더를 쓴다. 파일 선택만 확인하던 검사를 실제 업로드 결과와 파일 식별자·메타데이터 비교까지 확장한다.
4. 기본 GET과 Ajax POST에서 전환 대상이 A2UI로 열려야 하는 검사를 먼저 작성하고 현재 코드에서 실패 원인을 확인한다.

**통과 조건** — 기존 기준선의 결과와 새 요구 때문에 실패하는 테스트를 구분하고, 56개 경로를 빠짐없이 담당 검사에 연결한다.

### 2단계 · 진입 방식과 복구 동작 구현

[A2uiAdminView](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/A2uiAdminView.java)에서 기존 컨트롤러가 권한을 확인한 뒤 결정한 뷰를 사용한다. 서버의 배포 매핑과 카탈로그 양쪽에 있는 뷰만 전환한다. 전환 대상 목록은 서버 설정 한 곳에서 관리하고 빈 목록으로 기존 기본값을 복원할 수 있게 한다. 다음은 병행 운영 기간의 제안이다.

| 요청 조건 | 기대 결과 |
|---|---|
| 승인된 대상, `ui` 생략 | GET은 A2UI 전체 화면, Ajax POST는 동일 뷰의 `frag-content` |
| 아직 전환하지 않은 등록 화면, `ui` 생략 | 기존 화면 유지 |
| 등록된 화면의 `?ui=a2ui` | 기존 북마크대로 A2UI 열기 |
| 등록된 화면의 `?ui=classic` | 해당 주소에서 기존 화면 열기. 사용자 권한은 동일 |
| `ui=nowjs`, `ui25d=1`, 저장·게시 경로 | 기존 전용 진입 조건, 읽기 전용 제약, 원본 권한 검사 유지 |
| 비인가, 리다이렉트, 오류, 등록되지 않은 뷰 | 원래 응답을 유지하고 A2UI 모듈을 선택하지 않음 |

[관리자 헤더](../../../now-ui/now-js/src/a2ui/a2ui-admin.js)는 현재 `ui`를 제거해 기존 화면으로 돌아가고 메뉴에 `ui=a2ui`를 붙인다. 복귀 링크는 명시적으로 `ui=classic`을 사용한다. 일반 메뉴는 대상 경로의 기본값을 따르게 하여 미전환 화면까지 강제로 바뀌지 않게 한다. 검색 조건과 컨텍스트 경로를 보존하고 복귀 시 편집기 전용 인자는 제거한다.

**통과 조건** — `share-code`와 `hr-dept-user`에서 직접 진입, Ajax, 새로고침, 뒤로 가기, 기존 화면 복귀와 재진입을 검사한다. 중복 초기화·중복 변경 요청은 0건이며 설정을 되돌리면 기본 URL에서 기존 화면이 열린다.

### 3단계 · A~E 순차 전환과 업무 동등성 확인

- 각 묶음에서 먼저 기능 차이를 재현하는 테스트를 추가하고 기존 [페이지 정의](../../../now-ui/now-js/src/a2ui/pages)와 [어댑터](../../../now-ui/now-js/src/a2ui/adapters)를 최소한으로 보완한다. 공통 문제가 발견되면 같은 구성의 모든 소비 화면을 재검사한다.
- 트리와 목록은 첫 진입, 선택 해제, 빠른 재선택, 빈 결과를 비교한다. [소속](../../../now-ui/now-js/src/a2ui/pages/hr/membership.page.js)은 `oid → groupOid`, [파일](../../../now-ui/now-js/src/a2ui/pages/flm/flm-file-manager.a2ui.js)은 `oid → folderOid`, [게시판 글](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-board.a2ui.js)은 `oid → boardOid`가 조회 조건과 저장값에 같이 반영되어야 한다.
- [페이지 로더](../../../now-ui/now-js/src/lib/web/page-loader.js)와 화면 정리 동작을 확인한다. 이전 화면의 늦은 응답이 새 결과를 바꾸지 않아야 한다. 저장 오류 후 자동으로 기존 화면에 같은 요청을 다시 보내지 않는다.
- 외부 AI를 끄고 데스크톱과 좁은 화면에서 필수 입력·저장·취소에 접근할 수 있는지 확인한다. 관리자·조회 전용·접근 거부 계정으로 허용 범위를 비교한다.

**통과 조건** — 해당 묶음의 등록 경로, 적용 가능한 모든 업무 동작 및 이전 묶음 회귀가 통과해야 다음 묶음을 연다. 변경된 데이터와 변경되지 않아야 할 데이터를 각각 재조회한다. 미검증 항목은 통과로 집계하지 않는다.

### 4단계 · 공통 의존성 분리와 기존 자산 정리

1. [공통 도우미](../../../now-ui/now-js/src/pagejs/common.js)를 참조하는 A2UI 어댑터 파일 20개를 기준으로 실제 사용처를 재검사한다. 이벤트·모달 도우미를 `src/lib`의 기존 기능으로 대체하거나 이동하고 병행 기간에는 기존 호출부도 유지한다.
2. 다음 5개는 독립 경로가 없어 56개 집계에서 제외했다. 서버·템플릿·메뉴·소비 프로젝트의 직접 참조를 확인하고 파일별 결정을 기록한다.

| 스크립트 | 처리 제안 |
|---|---|
| `admin.ct.clienturi.js`, `admin.ct.clientuser.js` | 클라이언트 관리에서 필요한 독립 업무인지 확인한다. 사용 중이면 해당 권한과 화면 진입을 A2UI로 이관한다. |
| `admin.flm.file.js` | 파일 관리의 파일 그리드와 열·필터·변경 기능을 대조해 중복 여부를 판정한다. |
| `admin.flm.fileasset.js`, `admin.flm.fileitem.js` | 파일 자산·항목의 직접 사용처를 확인한다. 사용 근거가 불명확하면 보존하고 사유를 남긴다. |

3. 새 메뉴·권한·독립 경로가 필요하면 영향과 추가 범위를 제시한다. 기존 XML에 없다는 이유로 신규 메뉴를 노출하거나 파일을 삭제하지 않는다.
4. **기존 자산 제거 조건** — 전체 기본 전환과 복구 시험 통과, 외부 소비자 참조 확인, 기존 화면 종료 범위 승인, 이전 배포본 확보. 종료 전까지 `?ui=classic`을 유지한다.
5. 제거 시 기존 전용 HTML, XML의 스크립트 연결, [Vite 진입점](../../../now-ui/now-js/src/app.js), [고정 파일명 번들](../../../now-ui/now-js/vite.config.js), 대체 로딩, 관련 테스트를 함께 정리한다. 서버의 뷰 식별자와 공통 위젯은 보존한다. `ui=classic` 링크는 없애고 이전 북마크가 같은 업무의 A2UI로 열리는지 확인한다.

**통과 조건** — 제거한 파일의 빌드·런타임 참조 0건, 공통 도우미의 기존 경로 의존 0건, 미등록 5개 처리 근거 5건. 소비자 확인이 끝나지 않은 자산은 삭제를 보류한다.

## 4. 최종 검증과 복구

| ID | 최종 수락 조건 | 검증 근거 |
|---|---|---|
| AC-01 | 전체 56개와 최소 40개의 활성 매핑이 각 배포본의 기본 주소에서 A2UI로 열린다. 최소본에서 선택 16개가 노출되지 않는다. | 매핑 대조, 배포본별 브라우저 로그. 현재 56개 고정 검사는 구성별 예상 집합 비교로 확장 |
| AC-02 | 기존 링크, 메뉴, Ajax, 새로고침·뒤로 가기, 재진입에서 같은 업무와 권한이 유지된다. | GET·POST 응답, 네트워크 요청 횟수, 화면 해제 검사 |
| AC-03 | 화면별 조회·허용된 변경·취소·오류 처리 결과가 기준과 일치한다. 무권한 변경 및 중복 저장 0건 | 경로별 업무 비교표, 요청값과 저장 후 재조회 |
| AC-04 | AI 없이 좁은 화면과 넓은 화면에서 필수 동작을 수행한다. 저장 화면은 재시작 후 복원되며 원본 권한 회수 시 접근이 거부된다. | 브라우저·Studio·재시작 검사 |
| AC-05 | 병행 기간 중 경로별 복귀와 전체 설정 복구가 가능하다. 자산 정리 후 이전 배포본으로 복구할 수 있다. | 복구 전후 동일 URL과 데이터 비교, 배포본 식별자 |
| AC-06 | 전환 대상의 기존 전용 스크립트 요청과 삭제 파일 참조가 없고 외부 소비자의 공통 UI가 유지된다. | 번들 목록, 로딩 검사, 소비자 회귀 결과 |

### 실행과 증거 보관

아래는 구현 시 실행할 대표 검사다. [테스트 매뉴얼](../../../docs/manual/testing/README.md)과 [A2UI 검증 환경](../../../docs/manual/a2ui/testing.md)에 따라 동일한 입력과 후보에서 중복 실행을 피한다.

```powershell
# 저장소 루트
node scripts/export-a2ui-catalog.mjs --check
pnpm --dir now-ui/now-js test
pnpm --dir now-ui/now-js test:browser all a2ui
./scripts/test-a2ui.ps1 -Full
# 저장소의 문서 검사 의존성을 사용하는 경우
if (Test-Path build/docs-tools) { $env:PYTHONPATH = (Resolve-Path build/docs-tools).Path }
python -B scripts/check-docs.py
```

현재 전체 검사는 명시적 A2UI 주소를 사용한다. 기본 주소·최소 배포본·복구 검사를 추가해야 AC-01과 AC-05를 판정할 수 있다. 구현 시 [위험도별 검사](../../agents/hyper-waterfall/quality.md)에 따라 누적 변경과 소비자, 최종 Full 회귀를 확인한다. 구현에 참여하지 않은 검증자가 전체 결과를 확인한 뒤 최종 승인을 요청한다.

### 장애 시 조치

- **권한 불일치·잘못된 저장·중복 실행** — 다음 묶음 전환을 중단한다. 영향 경로를 전환 목록에서 빼고 공통 원인이면 목록 전체를 비운다. 실패한 쓰기 요청은 재전송하지 않고 실제 저장 상태부터 대조한다.
- **자산 제거 후 장애** — 직전 정상 서버와 WebJar를 같은 버전 조합으로 복원한다. 캐시된 청크, 직접 진입·Ajax·권한 거부와 저장 화면을 다시 확인한다. 화면 복구로 이미 저장된 업무 데이터가 되돌아가지는 않는다.
- **변경 경계** — 서버의 뷰 선택과 브라우저 로딩은 변경한다. DB 스키마, GraphQL 공개 계약, 권한 정책의 변경은 계획하지 않는다. 변경이 필요하면 영향도와 복구 방법을 다시 검토한다.

구현 시 [REQ-041·043·044·047 및 관련 수락 조건](../../../docs/prd/now-msa/ACCEPTANCE.md#req-41), [공통 완료 기준](../../../docs/prd/now-msa/DOD.md)을 대조한다. [진행 현황](../../../docs/prd/now-msa/STATUS.md#features)에는 실제 검증 근거와 미확인 범위를 기록하고, 최종 승인 전에는 완료로 표시하지 않는다. 전환 후 [A2UI 사용 안내](../../../docs/manual/a2ui/README.md)와 [WebUI 구조](../../../docs/architecture/webui.md)에 기본 진입·복구·신규 화면 등록 방식을 반영한다.
