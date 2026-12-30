# #129 구현계획서 v3 초안 — 회사 정보 모달의 CSP 호환

[GitHub #129](https://github.com/NowOne/now-msa/issues/129) · `m100` · `local/task129` · 2026-11-30. [구현계획서 v1](task_m100_129_impl.md)과 [Edge 제외 v2](task_m100_129_impl_v2.md)에 대한 작업 4단계 변경안이다. 진단 검토만 승인됐으며 아래 소스 변경은 승인 대기 중이다.

## 1. 원인과 선택

- 승인된 `script-src 'self'; object-src 'none'`에서 Chrome Stage 0~2는 통과했다. Stage 3의 모달은 기존 `/adm/corp-company-view`를 열었지만 `CmView` 초기화가 `CmHtmlUiTpl`을 거쳐 Handlebars 런타임 컴파일에서 `EvalError` 2건을 발생시켰다. 재현: 인증된 로컬 서버에서 `node now-cm/now-cm-webui/src/test/js/ui25d-stage3-smoke.cjs`; 로그 `.scratch/ui25d/129/stage4-csp-chrome3.log`.
- 저장소의 `handlebars-jle-1.0.14.min.js`는 `interpreted: true`로 빌드됐고 기존 `Handlebars.compile(template)(data)` 인터페이스를 제공한다. 문자열 코드 생성을 차단한 Node VM에서 `cmTpl.html`의 입력 필드 3종과 상세보기 1종을 비교했다. 기존 엔진에서는 8개 입력 조합 모두 실패했고 해석 번들은 8개 모두 기존 엔진의 정상 HTML과 같았다. 번들에 포함된 이스케이프가 `<`, `>`, 따옴표가 든 입력도 동일하게 처리했다. 실제 Chrome 연결은 구현 후 검증한다.
- 회사 정보 화면을 별도 템플릿으로 복제하면 기존 조회·라벨·표시 설정이 분기된다. 모든 관리자 페이지의 Handlebars를 교체하면 이 Issue 밖의 화면까지 검증해야 한다. 이미 포함된 해석 번들을 **UI25D에서 열리는 회사 정보 문서에만** 적용하는 안을 선택한다.

## 2. 변경 방식과 범위

1. `pagejs/stage3.js`의 등록된 회사 정보 화면 경로에 고정 쿼리 `ui25d=1`을 지정한다. 이 값은 표시 모드이며 기존 서버 인가와 회사 선택 방식은 그대로 사용한다.
2. `adminCorpCompanyView.html`의 GET 응답은 `ui25d=1`일 때만 이미 패키징된 해석 번들을 회사 정보 초기화 스크립트보다 먼저 로드한다. 같은 응답에 표시 모드를 전달해 `admin.corp.company.view.js`에서 해당 문서의 `CmView`를 조회 전용(`inputform: false`)으로 초기화한다. 기존 관리자 직접 진입과 POST에 이 분기를 적용하지 않는다.
3. `ui25d-stage3-smoke.cjs`에서 iframe URL뿐 아니라 회사 정보의 실제 표시값(`nowone`, `나우원`), 편집 버튼 비노출 및 기존 브라우저 오류 검사를 확인한다. CSP 완화, 공통 관리자 레이아웃 변경, 의존성 추가 또는 번들 재생성은 범위 밖이다.

기존 [수행계획서 v1](task_m100_129.md) §5와 v2의 문서에 아래 세 경로를 추가한다. 작업 전체 파일 상한을 **30개에서 33개**로 변경한다(소스 2개, 변경계획서 1개). 시간·커밋 상한과 나머지 Batch 범위는 유지한다.

| 추가 파일 | 변경 |
| --- | --- |
| `now-cm/now-cm-webui/src/main/resources/templates/admin/adminCorpCompanyView.html` | UI25D GET 응답에서 해석 번들 및 표시 모드 연결 |
| `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/pagejs/corp/admin.corp.company.view.js` | UI25D 문서만 조회 전용으로 초기화 |
| `aiworks/plans/2026_11/task_m100_129_impl_v3.md` | 이 변경과 승인 범위 기록 |

## 3. 검증 및 재개 조건

- 경로와 화면 인가가 바뀌지 않았는지 확인한다. 브라우저 검증에 패키징된 해석 번들 HTTP 200 및 기존 관리자 직접 진입에서의 비적용을 포함한다.
- Node, 대상 JUnit, 오프라인 관리자 `bootJar`, 동일 로컬 CSP의 Chrome Stage 0~3을 실행한다. Stage 3에서는 회사 정보 렌더링·읽기 전용 표시, 사물·Hotspot, 모달 포커스·입력 차단, Scene 전환 및 미처리 예외 0건을 확인한다. Edge는 v2의 승인대로 제외한다.
- `git diff --check`, 변경 파일 대조, HTML 없이 Graphify 갱신을 확인한 뒤 성공한 작업 4단계만 커밋한다. 실패·범위 초과 시 `hold=BLOCKED`로 기록한다. 롤백 단위는 작업 4단계 커밋이다.

**승인 요청:** 구현계획서 v3의 소스 수정·검증·작업 4단계 커밋 및 파일 상한 33개를 승인받은 뒤 재개한다. 최종 보고 승인, 통합과 Issue 종료는 별도다.
