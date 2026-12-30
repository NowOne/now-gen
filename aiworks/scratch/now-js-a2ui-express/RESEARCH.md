# now-js 전체 페이지의 A2UI Express 적용 조사

**관리자 56개 화면은 공식 Express로 화면 구성을 표현할 수 있다.** 기존 페이지의 한국어·영어 정의 112건을 공식 SDK로 변환해 원본과 비교했다. 전체 업무를 Express만으로 구현할 수 있다는 뜻으로 확대하면 안 된다. 로그인, 장면 편집기, 사용자 정의 페이지는 실행 방식이 다르다. [작업 계획](PLAN.md)에 대상별 적용 방법과 승인 후 검증 범위를 정리했다.

## 공식 규격에서 Express가 동작하는 위치

[공식 추론 형식 설명](https://a2ui.org/concepts/inference-formats/)에 따르면 Express는 LLM이 화면을 기술하는 문법이다. 모델 응답에서는 `<a2ui>…</a2ui>`로 블록을 구분한다. [Agent SDK](https://a2ui.org/guides/agent-integration/)가 블록을 해석해 [A2UI 1.0 메시지](https://a2ui.org/specification/v1.0-a2ui/)로 변환한다. 통신 수단은 별도 선택 사항이다. Express.js 서버나 JSON을 대체하는 HTTP 통신 규약을 도입할 이유는 없다.

- 고정 화면은 검토한 Express 원문을 빌드 때 컴파일할 수 있다. 실행 중 LLM 호출이나 대화 세션이 필요 없다.
- 모델 응답은 공식 파서로 블록을 구분한다. 아래의 직접 컴파일 실험은 이미 분리된 순수 DSL 본문에 해당한다. 스트리밍, 모델 출력의 정확도와 비용은 시험하지 않았다.
- [공식 SDK 목록](https://a2ui.org/concepts/sdks/)과 [TypeScript Agent SDK](https://github.com/a2ui-project/a2ui/tree/main/typescript/agents/a2ui_agent)를 확인했다. 현재 Java 서버는 기존 문서와 권한을 담당하고, Node 빌드에서 공식 TypeScript 패키지를 쓰는 구성이 가장 적은 변경으로 가능하다.

예를 들어 공식 컴파일러에 다음 본문을 넣고 화면 ID로 `check`를 주면 `createSurface.components`의 체크박스 값은 `{"@path":"/title"}`이 되고 `dataModel.title`은 `false`가 된다.

```text
$/title = false
root = CheckBox(label="제목", value=$/title)
```

## 실험 환경과 확인 방법

- 기준은 `local/devel`의 `a9f8f6cef`다. Windows, Node 26.15.0, 로컬 Vite와 격리 Chrome을 사용했다. [현재 의존성](../../../now-ui/now-js/package.json)은 `@a2ui/lit` 0.17.3, `@a2ui/web_core` 0.19.1이다. 전용 작업 트리의 임시 폴더에서만 `@a2ui/agent` 0.4.1과 코어 0.19.1을 설치했다. Agent가 요구하는 코어 범위는 `^0.19.0`이며 같은 버전 한 개로 해석됐다.
- [등록부](../../../now-ui/now-js/src/a2ui/pages.js)의 각 뷰에 `loadPage(view)`를 호출한 뒤 `page.messages(true)`와 `page.messages(false)`를 추출했다. [메시지 생성 예시](../../../now-ui/now-js/src/a2ui/catalog/ai.catalog.js)와 같은 순서로 Surface 생성, 모델 갱신, 컴포넌트 갱신 메시지를 구성했다.
- [컴포넌트 정의](../../../now-ui/now-js/src/a2ui/components/core/base.component.js)가 `HTMLElement`를 상속하므로 Node에서 직접 등록하면 실패한다. 최종 실험은 브라우저에서 [실제 카탈로그](../../../now-ui/now-js/src/a2ui/catalog/now.catalog.js)를 등록해 `api.catalog.toJson()`을 추출했다. Node에서 `Catalog.fromJson`으로 복구한 결과 기본 18종과 추가 19종을 합해 37종이었다. 기존 [업무용 카탈로그](../../../docs/manual/a2ui/catalog/a2ui-admin.catalog.json)는 별도의 문서다.
- 다음은 비교의 핵심 부분이다. `messages`는 위 세 메시지 배열이고 `schema`는 브라우저에서 추출한 카탈로그다. 원본을 역변환하는 방식은 조사와 최초 이관용으로 한정한다.

```js
import { Catalog, ExpressCompiler, ExpressDecompiler } from '@a2ui/agent';
import assert from 'node:assert/strict';

const catalog = Catalog.fromJson(schema, '1.0');
const dsl = new ExpressDecompiler(catalog, '1.0').decompile(messages, true);
const output = new ExpressCompiler(catalog, '1.0')
    .compile(dsl, messages[0].createSurface.surfaceId);
const [message] = JSON.parse(JSON.stringify(output));
assert.equal(output.length, 1);
assert.equal(message.version, '1.0');
const surface = message.createSurface;
assert.equal(surface.surfaceId, messages[0].createSurface.surfaceId);
assert.equal(surface.catalogId, messages[0].createSurface.catalogId);
assert.deepEqual(surface.components, messages[2].updateComponents.components);
assert.deepEqual(surface.dataModel, messages[1].updateDataModel.value);
```

## 결과와 한계

| 검사 | 관찰 결과 | 판단 |
|---|---|---|
| 관리자 JSON → Express → JSON | 112/112건에서 버전, 화면·카탈로그 ID, 순서, 컴포넌트 전체 속성, 액션과 초기 모델 일치 | 기존 3개 메시지가 한 개의 `createSurface`로 합쳐졌다. 메시지 배열을 문자열로 비교하면 안 된다. |
| 모델 초기값과 화면 ID 선언을 제외한 컴포넌트 본문 | 56/56건에서 컴파일 시 ID를 전달해 동일한 컴포넌트 배열 복원 | 언어별 문구와 사용자 상태를 분리해 화면당 원문 한 개를 유지할 수 있다. |
| Chrome의 [공통 처리기](../../../now-ui/now-js/src/a2ui/runtime.js)와 [위젯 연결부](../../../now-ui/now-js/src/a2ui/catalog/component.registry.js) | 112회 액션 정의 검증·화면 생성·제목 확인·해제, 216개 위젯 위치에 대체 DOM 연결, 브라우저 오류 0건 | 실제 유형과 ID를 썼지만 업무 DOM은 빈 요소, 이벤트는 빈 함수였다. 실서버 조회·저장·권한·시각적 동일성은 미검증이다. |
| 한국어 56건의 UTF-8 본문 합계 | 공백을 제거한 기존 3개 메시지 JSON 90,380바이트, 키워드 인자를 사용한 Express 본문 53,963바이트 | 이 입력에서 약 40.3% 작았다. 토큰·네트워크 전송량·응답 시간·모델 성공률의 개선 수치로 사용할 수 없다. |
| 유효하지 않은 입력 | 모르는 컴포넌트와 속성은 컴파일러가 거절했다. 등록하지 않은 `Event("unlisted")`는 정상 컴파일됐다. | [업무 액션 검사](../../../now-ui/now-js/src/a2ui/catalog/action.catalog.js)와 서버 권한 검사가 필요하다. |
| [독립 체크리스트](../../../now-ui/now-js/src/a2ui/pagejs/checklist-page.js) | 원본과 역변환본에서 클릭 후 화면은 체크됐지만 `/title`은 false로 남았다. 모델 초기화도 화면에 반영되지 않았다. `@path`를 쓴 시험은 클릭 후 둘 다 true, 초기화 후 둘 다 false였다. | 기존 `{path: ...}` 표기를 1.0 바인딩으로 교정하고 3개 항목을 모두 재검사한다. 이번 조사에서는 수정하지 않았다. |

정적 화면에서 실제 사용한 사용자 정의 컴포넌트는 `A2GridUI`, `A2TreeUI`, `A2ListUI`, `A2ModalUI`, `A2ViewUI`, `A2UploadUI` 6종이었다. 나머지 13종은 개별 시험이 더 필요하다.

## 전체 페이지의 경계

| 진입점 | 조사 결과와 Express 적용 범위 |
|---|---|
| [관리자 공통 진입](../../../now-ui/now-js/src/a2ui/a2ui-admin.js) | 아래 56개와 별칭 `/adm/a2ui-test`가 대상이다. 별칭은 부서 사용자 화면과 중복 집계하지 않는다. |
| [미리보기·저장·게시](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageController.java) | `editor=json`, `editor=studio`, `/adm/a2ui/{slug}`, `/adm/spa/a2ui/{slug}`는 저장 문서와 실행 경로별로 검사한다. 사용자 생성 페이지 수는 배포마다 달라진다. [Studio](../../../now-ui/now-js/src/a2ui/pagejs/studio.js)는 위젯 선택, 참조 열과 조건을 별도로 계산한다. Express 본문만으로 원본 문서를 복원할 수 없다. |
| [체크리스트](../../../now-ui/now-js/src/a2ui/checklist.js) | `/page/a2ui-test`는 기본 카탈로그로 독립 적용할 수 있다. 전체 로드와 Ajax 재진입을 모두 검증한다. |
| [기존 관리자 스크립트](../../../now-ui/now-js/src/app.js) | `admin.*.js` 59개와 `page.empty.js` 1개는 로더가 고르는 모듈이다. [서버 매핑](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/config/cfg.template.mappings.xml)과 선택 모듈을 기준으로 판단한다. `ui=classic`, `ui=nowjs` 및 기존 SPA 진입은 복귀·비교용으로 보존한다. |
| 독립 경로 없는 파일 | [앞선 분류](../now-js-a2ui/PLAN.md)의 `admin.ct.clienturi.js`, `admin.ct.clientuser.js`, `admin.flm.file.js`, `admin.flm.fileasset.js`, `admin.flm.fileitem.js`는 이관 수에 더하지 않는다. 신규 경로나 권한도 만들지 않는다. |
| 인증 화면 | [관리자 로그인](../../../now-cm/now-cm-webui/src/main/resources/templates/admin/adminLoginForm.html), [공통 로그인](../../../now-cm/now-cm-webui/src/main/resources/templates/cm/loginForm.html), [비밀번호 변경](../../../now-cm/now-cm-webui/src/main/resources/templates/admin/changePasswordForm.html) 등은 서버 양식과 `auth.min.js`를 사용한다. 고정 문구와 외곽 배치는 별도 적용 가능하다. 입력·전송은 기존 인증 경계에 둔다. 로그인 관리 5개는 아래에 포함된다. |
| [UI25D](../../../now-ui/now-js/src/ui25d/stage.js) | test·editor·ai 템플릿과 stage0~6, 8~10 모듈을 확인했다. 장면을 감싸는 메뉴나 속성 패널은 전용 컴포넌트로 표현할 수 있다. Phaser·Spine 장면과 편집 루프는 유지한다. |
| [Vite 개발 시작점](../../../now-ui/now-js/src/main.js) | 업무 페이지와 별개다. 빈 문서 초기화와 불필요한 렌더러 로드 여부만 검사한다. |

## 관리자 전수 대조표

[등록부](../../../now-ui/now-js/src/a2ui/pages.js)에서 생성한 56개 화면이다. 각 행은 두 언어의 변환과 제한된 Chrome 시험을 통과했다. 위젯 수는 한 언어 기준이다. 단계 기호는 [전환 순서](PLAN.md)와 일치한다.

| 묶음 | 페이지 정의 | 경로 | 레이아웃 | 어댑터 | 위젯 수 |
|---|---|---|---|---|---:|
| A | [공통 코드](../../../now-ui/now-js/src/a2ui/pages/share/share-code.a2ui.js) | `/adm/share-code` | A2GridLayout | `standard` | 1 |
| A | [IP 필터](../../../now-ui/now-js/src/a2ui/pages/share/share-ipfilter.a2ui.js) | `/adm/share-ipfilter` | A2GridLayout | `standard` | 1 |
| A | [인증 코드](../../../now-ui/now-js/src/a2ui/pages/share/share-authcode.a2ui.js) | `/adm/share-authcode` | A2GridLayout | `standard` | 1 |
| A | [고정 캐시](../../../now-ui/now-js/src/a2ui/pages/share/share-solidcache.a2ui.js) | `/adm/share-solidcache` | A2GridLayout | `standard` | 1 |
| A | [DB 캐시](../../../now-ui/now-js/src/a2ui/pages/share/share-dbcache.a2ui.js) | `/adm/share-dbcache` | A2GridLayout | `standard` | 1 |
| A | [클라이언트](../../../now-ui/now-js/src/a2ui/pages/ct/ct-client.a2ui.js) | `/adm/ct-client` | A2GridLayout | `standard` | 1 |
| A | [권한](../../../now-ui/now-js/src/a2ui/pages/am/am-perm.a2ui.js) | `/adm/am-perm` | A2GridLayout | `standard` | 1 |
| A | [엔티티 해시](../../../now-ui/now-js/src/a2ui/pages/am/am-entity-hash.a2ui.js) | `/adm/am-entity-hash` | A2GridLayout | `standard` | 1 |
| A | [자동 로그인 키](../../../now-ui/now-js/src/a2ui/pages/login/login-alk.a2ui.js) | `/adm/login-alk` | A2GridLayout | `standard` | 1 |
| A | [로그인 이력](../../../now-ui/now-js/src/a2ui/pages/login/login-history.a2ui.js) | `/adm/login-history` | A2GridLayout | `standard` | 1 |
| A | [접속 사용자](../../../now-ui/now-js/src/a2ui/pages/login/login-inuser.a2ui.js) | `/adm/login-inuser` | A2GridLayout | `standard` | 1 |
| A | [로그인 설정](../../../now-ui/now-js/src/a2ui/pages/login/login-config.a2ui.js) | `/adm/login-config` | A2GridLayout | `standard` | 1 |
| B | [콘텐츠 미디어](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-media-ref.a2ui.js) | `/adm/cms-content-media-ref` | A2GridLayout | `standard` | 1 |
| B | [발행 이벤트](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-pub-event.a2ui.js) | `/adm/cms-content-pub-event` | A2GridLayout | `standard` | 1 |
| B | [콘텐츠 검토](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-review.a2ui.js) | `/adm/cms-content-review` | A2GridLayout | `standard` | 1 |
| B | [콘텐츠 버전](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-revision.a2ui.js) | `/adm/cms-content-revision` | A2GridLayout | `standard` | 1 |
| B | [미리보기 토큰](../../../now-ui/now-js/src/a2ui/pages/cms/cms-preview-token.a2ui.js) | `/adm/cms-preview-token` | A2GridLayout | `standard` | 1 |
| B | [콘텐츠 경로](../../../now-ui/now-js/src/a2ui/pages/cms/cms-route.a2ui.js) | `/adm/cms-route` | A2GridLayout | `standard` | 1 |
| B | [분류](../../../now-ui/now-js/src/a2ui/pages/cms/cms-taxon.a2ui.js) | `/adm/cms-taxon` | A2TreeLayout | `standard` | 1 |
| B | [웹훅](../../../now-ui/now-js/src/a2ui/pages/cms/cms-webhook.a2ui.js) | `/adm/cms-webhook` | A2GridLayout | `standard` | 1 |
| B | [웹훅 이벤트](../../../now-ui/now-js/src/a2ui/pages/cms/cms-webhook-event.a2ui.js) | `/adm/cms-webhook-event` | A2GridLayout | `standard` | 1 |
| C | [트리](../../../now-ui/now-js/src/a2ui/pages/common/tree.a2ui.js) | `/adm/tree` | A2AdminLayout | `explore` | 1 |
| C | [회사 선택](../../../now-ui/now-js/src/a2ui/pages/corp/select-company.a2ui.js) | `/adm/select-company` | A2AdminLayout | `select-company` | 1 |
| C | [관리자 메뉴](../../../now-ui/now-js/src/a2ui/pages/common/test1.a2ui.js) | `/adm/test1` | A2AdminLayout | `explore` | 1 |
| C | [파일 업로드](../../../now-ui/now-js/src/a2ui/pages/common/index.a2ui.js) | `/adm` | A2AdminLayout | `explore` | 1 |
| C | [회사](../../../now-ui/now-js/src/a2ui/pages/corp/corp-company.a2ui.js) | `/adm/corp-company` | A2TreeGridLayout | `corp-company` | 4 |
| C | [회사 정보](../../../now-ui/now-js/src/a2ui/pages/corp/corp-company-view.a2ui.js) | `/adm/corp-company-view` | A2AdminLayout | `corp-company-view` | 1 |
| C | [회사 그룹](../../../now-ui/now-js/src/a2ui/pages/corp/corp-group.a2ui.js) | `/adm/corp-group` | A2TreeLayout | `group-tree` | 1 |
| C | [회사 스키마](../../../now-ui/now-js/src/a2ui/pages/corp/corp-schema.a2ui.js) | `/adm/corp-schema` | A2GridLayout | `corp-schema` | 2 |
| C | [환경 설정](../../../now-ui/now-js/src/a2ui/pages/share/share-config.a2ui.js) | `/adm/share-config` | A2TreeGridLayout | `share-config` | 2 |
| C | [서버 키](../../../now-ui/now-js/src/a2ui/pages/share/share-serverkey.a2ui.js) | `/adm/share-serverkey` | A2GridLayout | `share-serverkey` | 1 |
| C | [공통 그룹](../../../now-ui/now-js/src/a2ui/pages/share/share-group.a2ui.js) | `/adm/share-group` | A2TreeLayout | `group-tree` | 1 |
| C | [변경 이력](../../../now-ui/now-js/src/a2ui/pages/share/share-history.a2ui.js) | `/adm/share-history` | A2GridLayout | `share-history` | 1 |
| C | [로그인 사용자](../../../now-ui/now-js/src/a2ui/pages/login/login-user-info.a2ui.js) | `/adm/login-user-info` | A2GridLayout | `login-user-info` | 3 |
| D | [사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-user.a2ui.js) | `/adm/hr-user` | A2GridLayout | `hr-user` | 4 |
| D | [부서](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept.a2ui.js) | `/adm/hr-dept` | A2TreeLayout | `hr-dept` | 2 |
| D | [부서 사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept-user.a2ui.js) | `/adm/hr-dept-user` | A2TreeGridLayout | `membership` | 4 |
| D | [가상 그룹](../../../now-ui/now-js/src/a2ui/pages/hr/hr-vugroup.a2ui.js) | `/adm/hr-vugroup` | A2TreeLayout | `group-tree` | 1 |
| D | [가상 그룹 사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-vugroup-user.a2ui.js) | `/adm/hr-vugroup-user` | A2TreeGridLayout | `membership` | 4 |
| D | [그룹](../../../now-ui/now-js/src/a2ui/pages/hr/hr-group.a2ui.js) | `/adm/hr-group` | A2TreeLayout | `group-tree` | 2 |
| D | [그룹 사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-group-user.a2ui.js) | `/adm/hr-group-user` | A2TreeGridLayout | `membership` | 5 |
| D | [역할](../../../now-ui/now-js/src/a2ui/pages/am/am-role.a2ui.js) | `/adm/am-role` | A2TreeGridLayout | `am-role` | 2 |
| D | [역할 대상](../../../now-ui/now-js/src/a2ui/pages/am/am-role-subject.a2ui.js) | `/adm/am-role-subject` | A2TreeListGridLayout | `am-role-subject` | 5 |
| D | [역할 권한](../../../now-ui/now-js/src/a2ui/pages/am/am-role-perm.a2ui.js) | `/adm/am-role-perm` | A2TreeListGridLayout | `am-role-perm` | 4 |
| D | [권한 대상](../../../now-ui/now-js/src/a2ui/pages/am/am-perm-subject.a2ui.js) | `/adm/am-perm-subject` | A2TreeListGridLayout | `am-perm-subject` | 6 |
| D | [리소스](../../../now-ui/now-js/src/a2ui/pages/am/am-resource.a2ui.js) | `/adm/am-resource` | A2GridLayout | `am-resource` | 1 |
| D | [메뉴](../../../now-ui/now-js/src/a2ui/pages/am/am-menu.a2ui.js) | `/adm/am-menu` | A2TreeLayout | `am-menu` | 1 |
| D | [메뉴 권한](../../../now-ui/now-js/src/a2ui/pages/am/am-menu-perm.a2ui.js) | `/adm/am-menu-perm` | A2TreeGridLayout | `am-menu-perm` | 3 |
| D | [리소스 권한](../../../now-ui/now-js/src/a2ui/pages/am/am-resource-perm.a2ui.js) | `/adm/am-resource-perm` | A2ListGridLayout | `am-resource-perm` | 3 |
| E | [첨부 파일](../../../now-ui/now-js/src/a2ui/pages/flm/flm-attach.a2ui.js) | `/adm/flm-attach` | A2GridLayout | `flm-attach` | 3 |
| E | [파일 폴더](../../../now-ui/now-js/src/a2ui/pages/flm/flm-file-folder.a2ui.js) | `/adm/flm-file-folder` | A2TreeLayout | `flm-file-folder` | 1 |
| E | [파일 관리](../../../now-ui/now-js/src/a2ui/pages/flm/flm-file-manager.a2ui.js) | `/adm/flm-file-manager` | A2TreeGridLayout | `flm-file-manager` | 4 |
| E | [콘텐츠](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content.a2ui.js) | `/adm/cms-content` | A2GridLayout | `cms-content` | 3 |
| E | [게시판](../../../now-ui/now-js/src/a2ui/pages/cms/cms-board.a2ui.js) | `/adm/cms-board` | A2TreeLayout | `cms-board` | 1 |
| E | [게시판 글](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-board.a2ui.js) | `/adm/cms-content-board` | A2TreeGridLayout | `cms-content-board` | 2 |
| E | [콘텐츠 분류](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-taxon.a2ui.js) | `/adm/cms-content-taxon` | A2TreeGridLayout | `cms-content-taxon` | 6 |
