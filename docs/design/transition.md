---
type: Reference
title: "빌드 입력과 개발 문서의 경계"
description: "제품 빌드 입력과 개발 문서 및 색인의 원본 경계를 구분하고 변경 위치를 안내한다."
tags: [빌드, 문서, 경계]
---
# 10 · 빌드 입력과 개발 문서의 경계

[목차](../guide/contents.md) · [색인 유지](../guide/maintenance.md) · [실행 환경](../guide/run.md)

**제품 빌드와 테스트는 저장소 루트의 `docs` 없이 실행한다.** 새 AI 색인과 설명서는 `docs/**`, 개발자 차트는 `docs/manual/now-gen.html`에 있다. 이전 문서만 정리할 때는 이 두 경로를 보존한다.

## 수정할 원본 찾기

| 작업 | 원본과 검사 기준 | 바뀌는 곳 |
|---|---|---|
| DB 테이블 | `database/dbml/*.dbml` 9개. [예시](../../database/dbml/ct.dbml) | [생성기](../../tools/ai/src/main/java/com/nowone/cm/gen/source/SourceGenMain.java)는 도메인 파일명이나 테이블명으로 찾는다. [테스트](../../tools/ai/src/test/java/com/nowone/cm/gen/DbmlGenerationTest.java)와 영속성 검사를 함께 실행한다. |
| 설계안과 비교 | [FLM 설계안](../../database/design/flm-document-future.dbml) · [기준선](../../database/dbml-gen-baseline.json) | 설계안은 기본 검색에서 제외한다. 기준선은 과거 비교용이다. 경로 이동만으로 현재 모델을 덮어 기록하면 원래의 차이가 사라진다. |
| 화면·위젯 | [화면 등록](../../ui/runtime/src/data/screens.json) · [안내 템플릿](../../ui/runtime/tools/compile.mjs) | [내보내기](../../tools/verification/export-a2ui-catalog.mjs)가 `ui/catalog/`의 JSON 2개와 Markdown 1개, [서버 JSON](../../solutions/admin/src/main/resources/a2ui/a2ui-admin.catalog.json)을 대조한다. 변경 시 `pnpm --dir ui/runtime catalog:generate` 실행 후 차이를 검토한다. |
| 화면 저장·복구 | `ui/runtime/test/fixtures/a2ui/`의 [부서](../../ui/runtime/test/fixtures/a2ui/hr-dept-user.page.json) · [독립](../../ui/runtime/test/fixtures/a2ui/independent.page.json) · [작업 공간](../../ui/runtime/test/fixtures/a2ui/workspace.page.json) | 브라우저와 관리자 서버가 같은 입력을 읽는다. [기본 구성 검사](../../tools/verification/test-a2ui.ps1)도 이 세 파일을 별도 폴더에 복사한다. |
| 수락 조건 | [전체 ID](../../tools/verification/test/conditions.json) · [테스트 연결](../../tools/verification/test/requirements.json) | [실행기](../../tools/verification/test/project_test.py)는 전체 ID와 연결된 ID를 따로 센다. 이관 시 234개 중 20개 연결, 214개 미연결이다. ID 목록에는 요구 본문이 없다. |
| 회귀 기준 | `tools/verification/contracts/*.jsonl`의 cache, modules, runtime, graphql, queries, skills | [검사기](../../tools/verification/docs_contracts.py)가 모듈·캐시·GraphQL·등록 목록을 실제 선언과 비교한다. 각 행은 한 가지 검증값이다. 기대 동작을 먼저 확정하고 변경한 행만 검토한다. |

## 독립성 재검증

기존 파일을 삭제하지 않고 검증하려면 저장소의 추적 파일과 무시되지 않은 새 파일을 별도 작업 폴더에 복사한다. 루트 `docs/`와 빌드 산출물은 제외한다. 과거 커밋을 조회하는 품질·보고서 테스트를 위해 Git 이력을 유지한다. [Python 패키지](../../tools/verification/docs-requirements.txt), Gradle 캐시, 로컬 Chrome과 `playwright-core`가 필요하다.

```powershell
if (Test-Path -LiteralPath docs) { throw '검증 사본에 문서가 남아 있습니다' }
.\gradlew.bat --offline build :now-admin-mvc-server:minimalBootJar
.\gradlew.bat --offline :now-cm-gen:previewSources '-Ptable=now_ct_client' '-PoutputDir=build/preview'
python -B -X utf8 tools/verification/check_workflow.py --all
node tools/verification/export-a2ui-catalog.mjs --check
Push-Location ui/runtime
try { node --test 'test/*.test.mjs' 'test/*.js' } finally { Pop-Location }
./tools/verification/test-a2ui.ps1 -CoreOnly
./tools/verification/test-a2ui.ps1 -Full -Offline
```

- [빌드](../../solutions/admin/build.gradle) 후 `build/libs`에서 기본 실행 JAR, `-minimal.jar`, `-plain.jar`가 서로 다른 파일인지 본다. 두 실행 파일에 관리자 진입점, HR, 보안 라이브러리와 카탈로그가 있어야 한다. CMS는 전체판에만 들어간다.
- [검사 결과](../../tools/verification/check-docs.py)에서 `pages=0`은 문서 없는 사본에서 정상이다. 모듈·GraphQL·테이블·예제가 사라지거나 오류가 발생하면 실패다. 새 설명서가 있으면 [문서 검사](../tools/audit.py)도 실행한다.
- 테스트 수는 Gradle의 필터 실행이 이전 XML을 덮어쓰기 전에 기록한다. 기본 빌드에서 환경 변수로 제외된 브라우저 테스트는 별도로 실행한다. 재실행을 전체 건수에 중복 합산하지 않는다.
- [제품 요구와 도메인 조건](../requirements/README.md)은 번호별로 조회한다. 이관 전의 전체 설계·검토 이력은 Git 기준점 `0b74b8604`에서 확인할 수 있다. 개발과 검증에 과거 위키를 복원할 필요는 없다.

## 이관 검증 기록

`now_gen`의 `0b74b8604`에 이관 변경을 적용한 작업 사본 기준이다. 루트 `docs`를 처음부터 제외했다. 빌드가 끝난 뒤에도 해당 디렉터리가 생기지 않았다. 아래 숫자는 당시 비교값이며 이후 개발에서 유지할 고정 개수는 아니다.

| 비교 대상 | 확인한 결과 |
|---|---|
| 원본과 사본 | 문서 외 파일 5,316개 누락 0개. 수정·신규 파일 내용 일치. 제품 요구 181개와 수락 조건 234개를 대조한 후 기존 Markdown 235개를 삭제 |
| DBML 동기화 | 양쪽 도구의 테이블 56개와 과거 기준선 대비 차이 434건이 이관 전과 일치. 파일 경로만 정규화해 비교 |
| 생성기 | `now_ct_client` 자동 검색으로 미리보기 20개, 충돌 0개. 기본값·인덱스 관련 별도 반영 경고는 유지. 실제 소스 생성은 실행하지 않음 |
| 계약 검사 | 모듈 135개, 실행 모델 테이블 53개와 직접 선언 컬럼 526개, GraphQL 필드 104개, 화면 56개, 예제 3개. 문서 유무에 따른 차이 없음 |
| Gradle | 전체 빌드 성공. XML 351개에서 2,877건 통과, 회사 분리 1건은 동일 클래스와 메서드를 별도 모드에서 확인. 실행 JAR 2종과 일반 JAR의 무결성·내용 대조 |
| 별도 검사 | Python 263건, JS 279건, A2UI 브라우저 포함 166건 통과. 기본 구성에서는 122건 통과, 확장 전용 44건 제외 |
| 실제 서버 | 관리자 화면 56개 오류 0건. 재시작 후 저장본 복원, 권한 회수, 파일 업로드·취소, HR 조회, 실행 JAR의 하위 경로에서 번들 로딩 확인 |

## 기본 빌드에서 제외되는 브라우저 5건

별도 PowerShell에서 실행한다. 작업 디렉터리는 문서 없는 저장소 루트다. 브라우저는 임시 H2를 사용한다. `NODE_PATH`는 실제로 설치한 `playwright-core`의 상위 `node_modules` 폴더로 지정한다. 위의 `-Full` 실행으로 [A2uiBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) 2건을 확인한다. 나머지 3건은 아래와 같다.

```powershell
$env:CHROME_PATH = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
$env:NOW_EVIDENCE = "$PWD/build/isolated-browser"
$env:NOW_UPDATE_BASELINE = 'no'
# build.gradle의 현재 버전에 맞춰 전체판 하나만 지정한다. 이전 버전이나 최소판을 함께 선택하면 경로가 깨진다.
$env:NOWJS_TEST_JAR = (Resolve-Path -LiteralPath 'solutions/admin/build/libs/now-admin-mvc-server-1.0.0-SNAPSHOT.jar').Path
$env:NOWJS_TEST_EVIDENCE = "$PWD/build/isolated-jar"
$env:NOWJS_TEST_VARIANT = 'admin'
$env:NOWJS_TEST_CONTEXT_PATH = '/adminapp'
$env:NOW_TEST_MODE = 'hr'
.\gradlew.bat --offline :now-admin-mvc-server:test --tests '*NowBrowserTest' --tests '*NowJsViteJarTest' --rerun
if ($LASTEXITCODE) { throw 'HR 또는 JAR 검증 실패' }
$env:NOW_TEST_MODE = 'tenant'
.\gradlew.bat --offline :now-admin-mvc-server:test --tests '*CompanyBrowserTest' --rerun
```

파일 관리까지 확인할 때는 위 환경에서 다음 명령을 실행한다. `files`는 기본 관리자 검사에 [파일 관리 화면](../../tools/verification/test/admin-files.cjs)과 [임시 첨부 검사](../../ui/runtime/test/js/a2ui-files.cjs)를 추가한다. 전체판 JAR 경로와 브라우저 환경은 기본 검사와 같다.

```powershell
$env:NOWJS_TEST_VARIANT = 'files'
$env:NOWJS_TEST_EVIDENCE = "$PWD/build/isolated-jar-files"
.\gradlew.bat --offline -I tools/verification/quality/jar-check.gradle :now-admin-mvc-server:bootJar :now-admin-mvc-server:test --tests '*NowJsViteJarTest' --rerun
```

| 기대 결과 | 관찰 방법 |
|---|---|
| 부서 조회 6명, 직무 필터 1명, 이전 링크로 다시 열어도 트리 1개 | [HR 검사](../../tools/verification/test/browser.cjs)에서 이전 북마크 2개의 GET과 현재 메뉴 전환 시 POST의 `path` 확인 |
| 전체판 JAR에서 화면 3종 로드, 번들·폰트·스타일 검사 성공 | [JAR 검사](../../tools/verification/test/nowjs-vite.cjs)와 `build/isolated-jar/jar.json`의 `result` 확인 |
| 파일 관리에서 업로드 후 다시 연 목록에 파일이 남고 취소한 첨부의 지연 전송은 409로 거절됨 | `build/isolated-jar-files/jar.json`의 `files`와 [JAR 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/NowJsViteJarTest.java)의 H2·저장 폴더 단언 확인 |
| 회사별 조회에서 다른 회사 자료가 노출되지 않음 | [회사 검사](../../tools/verification/test/company.cjs)와 `build/isolated-browser/tenant/trace.json`의 마지막 단계 확인 |

## 성능 측정

[단일 서버 조회 측정](../requirements/release.md#단일-서버-조회-측정)에서 최소 서버 JAR과 격리 H2로 단건·목록 조회를 검증한다. `./project-test req REQ-179.2 --offline`은 트리 조립 시험과 서버 부하 측정을 함께 실행한다.

개발 속도는 [전체 작업 시간 비교](../review/analysis.md)를 사용한다.
