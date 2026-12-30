# now-js 관리자 56개 화면 A2UI 기본 전환 결과

기존 메뉴와 북마크로 관리자 화면을 열면 배포된 경로에서 A2UI가 표시된다. 예를 들어 `/adm/hr-dept-user`에서 부서를 선택해 소속을 등록·수정할 수 있다. 상단 **기존 화면**으로 같은 업무에 복귀할 수 있다. [승인 계획](PLAN.md)의 전환 범위를 구현했다. 아래 표는 실제로 저장을 확인한 업무와 조회만 확인한 업무를 구분한다. 운영 배포, 기존 자산 종료와 통합은 실행하지 않았다.

## 사용과 복구

| 입력 | 기존 | 이번 후보 |
|---|---|---|
| `/adm/share-code` 또는 같은 주소의 메뉴 POST | 기존 화면 | 공통 코드 A2UI 전체 화면 또는 본문 조각 |
| `?ui=a2ui` | 명시적 A2UI | 유지 |
| `?ui=classic` | 기존 화면 | 기존 화면. A2UI 상단 링크에서도 사용 |
| `now.a2ui.default-pages=share-code,hr-dept-user` | 설정 없음 | 두 경로만 기본 전환. 다른 메뉴는 개별 설정을 따름 |
| `now.a2ui.default-pages=none` | 설정 없음 | 재시작하면 전체 기본값을 기존 방식으로 복구. 설정 생략 또는 `*`이면 전체 전환 |

[서버의 화면 결정](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/A2uiAdminView.java)은 컨트롤러가 선택한 뷰, 배포 XML, 카탈로그가 일치하는 경우에 적용한다. 인증 진입, 미등록 뷰, 오류 응답은 그대로 둔다. [기존 링크와 복구 안내](../../../docs/manual/a2ui/README.md)를 함께 참조한다. 데이터 변경은 화면 복귀로 취소되지 않으므로 오류가 나면 저장 상태부터 조회하고 동일 요청을 재전송하지 않는다.

## [수락 조건](PLAN.md)과 관찰 결과

| 조건 | 실제 입력과 결과 | 증거 |
|---|---|---|
| AC-01 | 전체 56개 기본 GET·POST, 기존 GET·POST와 기본 조회·재조회 확인. 최소 JAR 40개 첫 조회 성공, 선택 16개는 대상 A2UI 뷰 미노출 | [실서버 브라우저 검사](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs), `build/a2ui-mini2.log` |
| AC-02 | 부서 사용자와 공통 코드에서 Ajax 이동·뒤로 가기·재진입과 복귀 확인. 공통 코드 새로고침 후 Surface 1개. 부서 선택 요청 1건, 이전 부서의 지연 응답 무시 | [화면 선택 검사](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/A2uiAdminViewTest.java), 관리자 모듈 `build/a2ui-browser.log` |
| AC-03 | 56개 조회 결과와 별도 비교표, 등록·수정·취소·권한·복구의 업무별 증거는 아래 참조. 화면별 실제 변경·취소·오류와 조회 전용 동작을 구분했다 | [화면 카탈로그](../../../docs/manual/a2ui/catalog/a2ui-admin.catalog.json), 업무 표와 화면 표 |
| AC-04 | AI 확장 요청 0건. 390·1280px에서 공통 코드 실제 등록·수정·취소, 폼 초기화와 저장값 재조회. 저장 화면은 재시작 시 최신 JSON 복원, 원본 권한 회수 후 목록과 직접 경로 모두 차단 | `build/a2ui-return.log`, 관리자 모듈 `build/a2ui-reopened.log` |
| AC-05 | 전체 복귀와 공통 코드만 전환한 두 설정에서 각각 같은 DB에 기존 방식과 A2UI로 값을 저장했다. 매번 기본 주소로 돌아온 뒤 같은 수정값을 확인했다. 서버 설정별 DB는 별개이며 운영 DB 전환 연습과 자산 삭제 후 복원은 수행하지 않았다 | `build/a2ui-rollback.log`, `build/a2ui-return.log` |
| AC-06 | 기본 화면에서 기존 전용 스크립트 요청 0건. 어댑터 20개가 공용 이벤트 모듈을 사용한다. 기존 호출자는 재수출 경로 유지. 기존 자산 삭제 0건 | [공통 도우미](../../../now-ui/now-js/src/lib/ui/page-events.js), [호환 경로](../../../now-ui/now-js/src/pagejs/common.js), `build/a2ui-consumers7.log` |

### 업무별 결과와 한계

격리한 H2와 임시 저장 디렉터리, 로컬 Chrome을 사용했다. 실서버 E2E는 테스트 관리자와 비로그인 사용자, 추가 JAR 검사는 데모 관리자와 조회 권한만 남긴 별도 사용자를 사용했다. 검증용 메뉴 권한을 운영 데이터에 추가하지 않았다.

| 화면 | 조작과 보존 확인 | 근거 |
|---|---|---|
| 공통 코드 | 기존과 A2UI에서 등록 전 취소 후 입력 초기화, 직무 코드 등록·수정·검색. 기본 주소로 복귀 후 수정 이름을 확인했다 | `build/a2ui-return.log` |
| 부서 사용자 | 연구소 6건에서 소속 등록·수정·취소·비활성화를 수행했다. 취소 요청 0건, 활성 6건으로 복귀, 비활성 1건에 변경 메모 보존. 사용자 원본과 다른 소속 전체를 DB에서 대조했다 | [DB 단언](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) |
| 역할 권한 | 시스템 역할에 ‘모든 정보 조회’ 부여 후 재조회, 삭제 취소 후 행 유지, 회수 후 목록에서 제거 확인 | `build/a2ui-work.log`의 AM 구간 |
| 파일 업로드와 파일 관리 | 파일 선택 취소 후 폴더를 지정해 업로드했다. 201 응답과 화면에 표시된 파일·항목 ID를 목록과 비교했다. 첫 업로드 응답에 400을 주고 재시도 성공, 다운로드 본문 일치, 이동 후 원래 폴더에 없고 대상 폴더에 같은 ID가 있는지 확인했다 | `a2ui-browser.log`, `build/a2ui-move.log` |
| 콘텐츠·분류·게시 | 브라우저 검토 요청 후 상태가 초안에서 검토로 바뀌었다. 조회 전용 계정의 같은 변경은 GraphQL 오류로 거부되어 초안을 유지했다. 분류 연결·순서 15→20·해제 및 예약→게시 전환은 동일 세션의 GraphQL 호출로 재조회했다. 분류 연결·순서·해제는 추가로 버튼과 확인창을 통해 검사했다. 즉시 게시 전용 버튼은 해당 관리 목록에 없어 서버 호출과 화면의 게시 이벤트 편집을 구분했다 | `build/a2ui-cms2.log`, `build/a2ui-extra7.log` |
| 회사 선택·가상 그룹 | 회사 등록 시각이 동률인 데모에서 첫 10개 ID가 달랐다. 등록 시각을 구분하자 ID 순서와 선택 후 세션 값이 일치했다. 가상 그룹은 기존 16개 중 VG만 추린 두 ID가 A2UI의 고정 필터 결과와 일치했다 | `build/a2ui-compare2.log`, `build/a2ui-cms2.log`, `build/a2ui-mini2.log` |

56개 각 화면의 주 조회를 한 번 실패시킨 뒤 실제 서버에서 다시 조회했다. 전부 오류 전과 같은 건수로 돌아왔다. 이 과정에서 GraphQL 변경 요청과 처리되지 않은 브라우저 예외는 각각 0건이었다(`build/a2ui-errors.log`).

조회 권한만 남긴 테스트 계정으로 56개 GET과 POST를 두 방식에서 대조했다. 43개는 모두 200으로 열렸다. CMS 13개는 양쪽 모두 본문 접근이 거부됐다. **거부 시 직접 GET 500, Ajax POST 403**이 관찰됐다. 공통 예외 로그에 ACCESS_DENIED가 남았고 A2UI 뷰는 노출되지 않았다. 두 방식의 공통 오류 응답은 이번 전환에서 변경하지 않았다(`build/a2ui-access.log`).

직접 쓰기 거부는 CMS 초안 전환을 사용했다. 역할·데이터 조합별로 모든 API 권한을 다시 감사한 결과는 아니다. 동률인 목록의 정렬 규칙, API 권한과 DB 구조는 변경하지 않았다. 실제 운영 파일과 고객 계정은 사용하지 않았다.

### 저장 검사에서 발견한 오류와 수정

작업지시자는 최초 계획의 화면별 검증을 유지하고 기존 등록 서비스와 폼까지 수정·재검증하도록 승인했다. 공개 GraphQL 형식, DB 구조, 접근 권한 정책은 유지했다.

- [클라이언트 등록](../../../now-ct/now-ct-service-default/src/main/java/com/nowone/ct/service/impl/DefaultCtClientService.java)에서 비밀값이 비면 기존 생성기를 사용한다. 제공값 보존과 자동 생성을 [단위 검사](../../../now-ct/now-ct-service-default/src/test/java/com/nowone/ct/service/impl/DefaultCtClientServiceTest.java)로 확인했다. 비밀값은 보고서에 남기지 않았다.
- 엔티티 권한 연결은 원본 대상의 ID를 사용하고, 접속 사용자는 사용자·클라이언트 ID를 직접 입력한다. 편집할 때 식별자를 바꿀 수 없다. 회사 선택을 통한 테넌트 변경이나 새 권한 조회는 추가하지 않았다.
- 회사 구독은 Y/N을 저장한다. 회사 스키마는 선택한 회사의 ID와 이름을 반영한다. 초기 H2 그룹의 경로·깊이를 채워 하위 등록을 확인했다.
- [폼 변환](../../../now-ui/now-js/src/lib/ui/base/crud-values.js)은 명시된 GraphQL Int 필드에서만 범위 내 정수를 숫자로 전송한다. 앞자리 0이 있는 식별자는 문자열로 남긴다. 등록 폼에 있던 계약 밖의 감사 필드를 정리했다.
- CMS 검토·리비전의 등록 버튼은 폼이 열리지 않는 상태라 제거했다. 분류 순서 저장 뒤 입력창이 남아 다음 작업을 가리던 문제는 확인과 취소 때 닫히도록 고쳤다. 같은 입력창을 사용하는 검토 반려와 미리보기 경로에도 적용했다.

관리자 계정 관리의 비밀번호 초기화에서 계정 잠금 시점에 트랜잭션이 없어 실패했다. 작업지시자가 초기화·변경의 서비스 트랜잭션 보완과 재검증을 승인했다. [로그인 서비스](../../../now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java)의 두 외부 진입점에 쓰기 트랜잭션을 선언했다. 권한·비밀번호 정책과 공개 API는 유지했다. [회귀 검사](../../../now-login/now-login-service-default/src/test/java/com/nowone/login/service/impl/DefaultLoginUserInfoServiceTest.java)는 Spring이 두 메서드에 적용하는 트랜잭션 속성을 확인한다.

파일 관리에서 복사할 때 원본 항목을 읽는 [파일 저장소](../../../now-flm/now-flm-persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileJPAdapterRepository.java)가 필수 출처 유형을 누락해 사본 저장이 롤백됐다. 작업지시자가 복사 경로 수정과 사본 재검증을 승인했다. 현재 항목의 sourceType만 매핑에 추가했다. 사본의 신규 파일·항목 ID는 원본과 구분하고 외부 원본 ID는 기존 복사 규칙대로 초기화한다. [회귀 검사](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs)는 복사 전후 대상 폴더를 대조하고 두 파일을 내려받아 내용을 확인한다.

### 독립 경로가 없는 파일

관리자 XML과 기존 메뉴, 템플릿, 번들 및 저장소 내 참조를 확인했다. 아래 다섯 파일은 외부 소비자가 없음을 보장할 수 없어 유지한다. 새 권한이나 메뉴를 만들지 않았다.

| 기존 스크립트 | 판단 |
|---|---|
| `admin.ct.clienturi.js` | 클라이언트 URI 전용 메뉴와 독립 매핑이 없다. 클라이언트 화면은 `ct-client`에 유지한다. |
| `admin.ct.clientuser.js` | 클라이언트 사용자 전용 진입이 없다. 직접 사용 여부 확인 전 독립 경로를 신설하지 않는다. |
| `admin.flm.file.js` | 파일 관리가 폴더별 FlmFile 그리드와 변경을 제공한다. 기존 단독 그리드의 외부 사용 가능성이 남는다. |
| `admin.flm.fileasset.js` | 전용 페이지 매핑이 없다. 파일 자산 단독 화면의 외부 사용 여부가 미확정이다. |
| `admin.flm.fileitem.js` | 업로드 결과에서 항목 식별자를 사용한다. 파일 항목 단독 화면의 외부 사용 여부가 미확정이다. |

기존 HTML과 번들의 종료는 별도 승인, 소비자 참조 확인, 이전 서버·WebJar 확보 뒤 진행한다. 인증용 로그인·비밀번호 변경, UI25D 전용 화면과 Vite 개발 시작 화면은 관리자 56개에서 제외한다. 관리자 로그인 관리 5개는 포함한다.

## 검사와 재현

Windows 전용 작업 트리 `local/task-now-js-a2ui`에서 Node, Chrome과 격리된 H2를 사용했다. [테스트 매뉴얼](../../../docs/manual/a2ui/testing.md)에 따른 로컬 환경에서 실행한다. 실행 로그와 임시 스크립트는 해당 작업 트리의 빌드 산출물이며 Git에 포함하지 않는다. 최소 구성·접근·조회 비교와 각 업무별 검사는 해당 수정 단계에서 진행했다. 최종 커밋에 대해 전체 56개 주소의 GET·POST와 재조회, 파일 복사 및 서버 재시작을 두 번 반복하고 전체 도메인 검사를 실행했다.

```powershell
node scripts/export-a2ui-catalog.mjs --check
pnpm --dir now-ui/now-js test
pnpm --dir now-ui/now-js run build
pnpm --dir now-ui/now-js test:browser all a2ui
pnpm --dir now-ui/now-js test:browser all a2ui membership uploader pagejs ported layout page-scope crud view tree
./scripts/test-a2ui.ps1
$env:A2UI_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:bootJar :now-mvc-server:now-admin-mvc-server:minimalBootJar :now-mvc-server:now-admin-mvc-server:test --tests '*A2ui*Test' --rerun
```

| 검사 | 관찰값 | 로컬 근거 |
|---|---|---|
| 최초 실패 | 기본 주소 GET·POST의 A2UI 뷰 단언과 브라우저 초기화가 기존 구현에서 실패했다. 추가한 복귀·완료 결과 검사는 트리, 캐시 2개와 업로드 결과에서 실패했다 | `build/a2ui-red2.log`, `build/a2ui-duo.log` |
| 수정 후 | 트리 조각 이름과 따옴표, 두 캐시의 조각 경로를 수정했다. 업로드 파일명과 두 ID를 안전하게 텍스트로 표시한다. 테스트는 모달 종료 이벤트와 삭제 응답까지 확인한다 | [업로드 처리](../../../now-ui/now-js/src/a2ui/adapters/explore.js), [트리 템플릿](../../../now-cm/now-cm-webui/src/main/resources/templates/admin/adminTreeTest.html) |
| now-js | 단위 258건과 카탈로그 대조, Vite 빌드 통과. 개발·미리보기에서 소비자 49건씩 확인 | `build/a2ui-unit7.log`, `build/a2ui-consumers7b.log` |
| A2UI | 163건 통과. 액션 106개는 새로고침 56개·필터 28개·트리 22개의 계약을 검증한다. 쓰기 검증 건수로 합산하지 않는다 | `build/a2ui-suite7.log` |
| 실제 서버 | 후보에서 JUnit 47건씩 2회 통과, 오류·건너뜀 0건. 매 회차 서버 재시작, 56개 화면과 권한 회수 확인 | `build/a2ui-green9.log`, `build/a2ui-repeat9.log`, `build/a2ui-round3d-first.log`, 관리자 모듈 `build/a2ui-browser.log` |
| 품질 | 11개 도메인에서 단계 Gate 583건·경계 11건·아키텍처 3건, 전체 회귀 1,131건·계약 11건·추가 검사 71건 통과. 문서 검사 오류 0건 | `aiworks/quiality/2026-12-24/hyper-waterfall/22-09-04_all/`, `build/a2ui-stage9.log`, `build/a2ui-final9.log` |

초기 실패와 재실행을 구분한다. 회사 구독, 정수 변환, 등록 ID 및 클라이언트 비밀값은 각각 `build/a2ui-sub-red.log`, `build/a2ui-int-red.log`, `build/a2ui-am-red.log`, `build/a2ui-ct-red.log`에서 실패를 확인하고 수정했다. CMS 조회 전용 목록의 등록 표시와 순서 변경 후 입력창은 `build/a2ui-ro-red.log`, `build/a2ui-history.log`에서 확인했다. 개발 서버의 6초 로딩 제한에 한 번 걸린 상세 창은 같은 제한으로 단독 5건, 통합 49건씩 재실행했다. 비밀번호 초기화의 서버 오류와 두 서비스 메서드의 트랜잭션 누락은 `build/a2ui-login7.log`, `build/a2ui-txred.log`에서 재현했고 수정 후 대상 테스트·포맷 검사·두 JAR 빌드는 `build/a2ui-jar8.log`에서 확인했다. 파일 복사 실패는 `build/a2ui-ops8.log`와 서버의 `FlmFileItemEntity.sourceType` 필수값 검증에서 확인했다. `build/a2ui-jar9b.log`에는 수정 후 두 Java 모듈의 포맷 검사와 배포본 빌드 결과가 있다. 변경한 Java 파일의 Spotless는 네 모듈에서 `--rerun-tasks --no-build-cache`로 다시 돌렸다. `build/a2ui-spot9b.log`에서 8개 작업이 모두 실행되고 통과했다. 앞선 후보는 검사 중 다음 수정용 파일이 생겨 최종 판정에 쓰지 않았다.

### 56개 화면별 관찰값

첫 두 숫자 열은 같은 실행에서 주 조회의 총건수와 재조회 총건수다. 단건 조회는 존재 여부를 1과 0으로 기록한다. 최소 배포는 기본 40개다. 0건인 15개는 별도 모의 응답으로 행 또는 노드 표시를 확인했다. 합성 결과는 DB 저장 검증에서 제외했다.

‘기존과 비교’는 별도의 데모 JAR에서 첫 페이지의 주 조회명·건수와 응답에 있는 ID 집합을 비교한 값이다. 단건은 응답 존재 여부만 확인한다. 실습용 트리·메뉴와 업로드는 기존 진입에 같은 조회가 없다. 회사 선택은 동률 해소 후 선택값을 대조했다. 가상 그룹은 기존 결과에서 VG만 필터링했다. ‘입력 필드’는 등록 폼을 열고 취소할 때 대조한 이름 있는 필드 수다. — 표시는 비교 자료가 없다는 뜻이다. 첫 검사에서 제한 시간 내 닫히지 않은 폼은 대기 시간을 늘리고 순차적으로 다시 검사했다.

등록 오류 수정 전 기준으로 폼 32개에서 이름 있는 필드 목록이 일치했다. 빌드 폴더의 `a2ui-compare.log`, `a2ui-compare2.log`, `a2ui-synthetic.log`를 대조했다. 각 화면 링크는 페이지 정의로 연결된다.

괄호 안 이름은 전용 작업 트리의 `build/a2ui-이름.log`를 가리킨다. `browser`는 관리자 모듈에서 확인한다. 임시 브라우저 검사는 같은 이름의 `.cjs`와 `.py`에 실행 순서와 단언이 있다. 일부 초기 실행은 다른 화면에서 중단되어 해당 업무의 PASS 행만 사용했다. 예를 들어 게시판은 `biz` 실패 후 `trees`에서 성공했고, 트리 업무는 `treetest3`에서 다시 확인했다.

- **matrix** 25개 각각 최초 등록을 취소하고 다시 입력했다. 등록 요청 한 건에만 GraphQL 오류를 주고 표시된 필드가 유지되는지 확인했다. 이어서 실제 저장과 재조회로 반환 ID와 값을 대조했다. 로그인 이력을 제외한 24개는 값을 바꿔 다시 저장하고 삭제 취소 후 실제 삭제 또는 비활성 상태까지 확인했다.
- **treetest3** 9개는 상위 노드를 선택한 뒤 입력을 취소하고 재시도했다. 등록 실패 시 입력값 보존과 실제 저장 뒤 부모 ID를 확인했다. 8개에서 이름 변경 후 비활성화 취소·실행도 확인했다. 나머지 파일 폴더는 ops8에서 루트와 다른 하위 폴더의 편집·비활성화를 확인했다.
- **ops8** 일반 그룹과 가상 그룹에 같은 임시 사용자를 각각 추가했다. 그룹 ID와 메모, 소속 1건 증가, 취소와 실패 후 재시도를 확인했다.
- **login8** 격리된 테스트 인사 계정에 로그인을 등록했다. IP 입력창에서 같은 대상 ID를 확인하고 취소했다. 초기화와 직접 지정은 각각 취소하면 변경 시각이 유지됐고 실행 뒤 CHANGE_PW 상태와 시각 갱신을 확인했다. 삭제 취소 후 실제 삭제도 확인했다. 두 관리자 동작은 모두 `initPasswordLoginUserInfo`를 호출했다. 서비스의 별도 `changePassword` 메서드는 트랜잭션 속성 단위 검사로 확인했다. 일반 사용자 본인 비밀번호 변경 화면은 이 검사의 범위에 포함하지 않았다. 계정의 비밀번호와 토큰은 보고서에 기록하지 않았다.
- **extra7** 사용자 이력은 복원 가능한 테스트 행을 넣었다. 콘텐츠 검토에는 테스트 관리자가 소유하지 않은 초안을 사용했다. 분류 연결은 오류를 주고 기존 저장 상태를 확인한 후 다시 실행했다. 실제 파일·게시·키 처리는 격리된 H2와 임시 폴더에만 적용했다.

| 화면 | 주소 | 배포 | 주 GraphQL | 1회 조회 / 재조회 | 2회 조회 / 재조회 | 기존과 비교 | 수정 전 필드 | 개별 동작과 결과 |
|---|---|---|---|---:|---:|---|---:|---|
| [트리](../../../now-ui/now-js/src/a2ui/pages/common/tree.a2ui.js) | `/adm/tree` | 기본 | `listWithPageHrGroup` | 7 / 7 | 7 / 7 | 트리 실습 | — | 실습 노드 추가·입력·삭제, 저장 없음 (browser) |
| [회사 선택](../../../now-ui/now-js/src/a2ui/pages/corp/select-company.a2ui.js) | `/adm/select-company` | 기본 | `listWithPageCorpCompany` | 2 / 2 | 2 / 2 | 동률 해소 후 일치 | — | 회사 선택 후 세션 ID 대조 (cms2) |
| [관리자 메뉴](../../../now-ui/now-js/src/a2ui/pages/common/test1.a2ui.js) | `/adm/test1` | 기본 | `listWithPageAmResource` | 62 / 62 | 62 / 62 | 메뉴 예제 | — | 메뉴 링크 이동·뒤로 가기, 저장 없음 (extra7) |
| [파일 업로드](../../../now-ui/now-js/src/a2ui/pages/common/index.a2ui.js) | `/adm` | 기본 | `listWithPageFlmAttach` | 1 / 1 | 1 / 1 | 파일 전송 | — | 폴더 선택·취소·업로드 결과 ID 확인 (browser) |
| [회사](../../../now-ui/now-js/src/a2ui/pages/corp/corp-company.a2ui.js) | `/adm/corp-company` | 기본 | `listWithPageCorpGroup` | 1 / 1 | 1 / 1 | 일치 | 10 | 그룹 지정·구독 Y, 등록·수정·삭제 (matrix) |
| [회사 정보](../../../now-ui/now-js/src/a2ui/pages/corp/corp-company-view.a2ui.js) | `/adm/corp-company-view` | 기본 | `getCorpCompany` | 1 / 1 | 1 / 1 | 일치 | — | 회사명 취소·실패·수정·재조회 (extra7), 읽기 전용 (consumers7) |
| [회사 그룹](../../../now-ui/now-js/src/a2ui/pages/corp/corp-group.a2ui.js) | `/adm/corp-group` | 기본 | `listWithPageCorpGroup` | 1 / 1 | 1 / 1 | 일치 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [회사 스키마](../../../now-ui/now-js/src/a2ui/pages/corp/corp-schema.a2ui.js) | `/adm/corp-schema` | 기본 | `listWithPageCorpSchema` | 0 / 0 | 0 / 0 | 일치 | 6 | 회사 선택·등록·수정·삭제, schemaTitle 재조회 (matrix) |
| [환경 설정](../../../now-ui/now-js/src/a2ui/pages/share/share-config.a2ui.js) | `/adm/share-config` | 기본 | `listWithPageShareGroup` | 12 / 12 | 12 / 12 | 일치 | 8 | 기존 설정 취소·실패·수정 (biz), 신규 등록·수정·삭제 (extra7b) |
| [서버 키](../../../now-ui/now-js/src/a2ui/pages/share/share-serverkey.a2ui.js) | `/adm/share-serverkey` | 기본 | `listWithPageShareServerKey` | 2 / 2 | 2 / 2 | 일치 | 2 | 등록·활성·취소, 사용 중 폐기 거부·다른 키 전환 후 폐기 (crud6) |
| [공통 코드](../../../now-ui/now-js/src/a2ui/pages/share/share-code.a2ui.js) | `/adm/share-code` | 기본 | `listWithPageShareCode` | 59 / 59 | 59 / 59 | 일치 | 7 | 등록·수정·삭제, `codeName` 재조회 (matrix) |
| [IP 필터](../../../now-ui/now-js/src/a2ui/pages/share/share-ipfilter.a2ui.js) | `/adm/share-ipfilter` | 기본 | `listWithPageShareIpFilter` | 0 / 0 | 0 / 0 | 일치 | 9 | 등록·수정·삭제, `ipTitle` 재조회 (matrix) |
| [인증 코드](../../../now-ui/now-js/src/a2ui/pages/share/share-authcode.a2ui.js) | `/adm/share-authcode` | 기본 | `listWithPageShareAuthCode` | 0 / 0 | 0 / 0 | 일치 | 11 | 등록·수정·삭제, `userId` 재조회 (matrix) |
| [공통 그룹](../../../now-ui/now-js/src/a2ui/pages/share/share-group.a2ui.js) | `/adm/share-group` | 기본 | `listWithPageShareGroup` | 20 / 20 | 20 / 20 | 일치 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [변경 이력](../../../now-ui/now-js/src/a2ui/pages/share/share-history.a2ui.js) | `/adm/share-history` | 기본 | `listWithPageShareHistory` | 1 / 1 | 1 / 1 | 일치 | — | 복원 취소·사유와 원본 사용자명 복원·반복 거부 (extra7) |
| [고정 캐시](../../../now-ui/now-js/src/a2ui/pages/share/share-solidcache.a2ui.js) | `/adm/share-solidcache` | 기본 | `listWithPageShareSolidCache` | 5 / 5 | 5 / 5 | 일치 | 5 | 등록·수정·삭제, `cacheValue` 재조회 (matrix) |
| [DB 캐시](../../../now-ui/now-js/src/a2ui/pages/share/share-dbcache.a2ui.js) | `/adm/share-dbcache` | 기본 | `listWithPageShareDbCache` | 2 / 2 | 2 / 2 | 일치 | 5 | 등록·수정·삭제, `cacheValue` 재조회 (matrix) |
| [클라이언트](../../../now-ui/now-js/src/a2ui/pages/ct/ct-client.a2ui.js) | `/adm/ct-client` | 기본 | `listWithPageCtClient` | 3 / 3 | 3 / 3 | 일치 | 29 | 비밀값 미입력 등록·수정·삭제 (matrix, CT 단위) |
| [사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-user.a2ui.js) | `/adm/hr-user` | 기본 | `listWithPageHrUser` | 8 / 8 | 8 / 8 | 일치 | 19 | 등록·수정·삭제, `userName` 재조회 (matrix) |
| [부서](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept.a2ui.js) | `/adm/hr-dept` | 기본 | `listWithPageHrGroup` | 5 / 5 | 5 / 5 | 일치 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [부서 사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept-user.a2ui.js) | `/adm/hr-dept-user` | 기본 | `listWithPageHrGroup` | 5 / 5 | 5 / 5 | 일치 | 15 | 소속 등록·수정·취소·비활성, DB 대조 (browser) |
| [가상 그룹](../../../now-ui/now-js/src/a2ui/pages/hr/hr-vugroup.a2ui.js) | `/adm/hr-vugroup` | 기본 | `listWithPageHrGroup` | 2 / 2 | 2 / 2 | 가상 그룹 필터 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [가상 그룹 사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-vugroup-user.a2ui.js) | `/adm/hr-vugroup-user` | 기본 | `listWithPageHrGroup` | 2 / 2 | 2 / 2 | 일치 | 13 | 소속 등록 취소·실패·연결 (ops8), 수정 실패·저장·삭제 취소·비활성 (biz) |
| [그룹](../../../now-ui/now-js/src/a2ui/pages/hr/hr-group.a2ui.js) | `/adm/hr-group` | 기본 | `listWithPageHrGroup` | 7 / 7 | 7 / 7 | 일치 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [그룹 사용자](../../../now-ui/now-js/src/a2ui/pages/hr/hr-group-user.a2ui.js) | `/adm/hr-group-user` | 기본 | `listWithPageHrGroup` | 7 / 7 | 7 / 7 | 일치 | 15 | 소속 등록 취소·실패·연결 (ops8), 수정 실패·저장·삭제 취소·비활성 (biz) |
| [역할](../../../now-ui/now-js/src/a2ui/pages/am/am-role.a2ui.js) | `/adm/am-role` | 기본 | `listWithPageShareGroup` | 4 / 4 | 4 / 4 | 일치 | 10 | 등록·수정·삭제, `roleName` 재조회 (matrix) |
| [역할 대상](../../../now-ui/now-js/src/a2ui/pages/am/am-role-subject.a2ui.js) | `/adm/am-role-subject` | 기본 | `listWithPageShareGroup` | 4 / 4 | 4 / 4 | 일치 | — | 사용자 연결 실패·연결·회수 취소·회수 (am2) |
| [역할 권한](../../../now-ui/now-js/src/a2ui/pages/am/am-role-perm.a2ui.js) | `/adm/am-role-perm` | 기본 | `listWithPageShareGroup` | 4 / 4 | 4 / 4 | 일치 | — | 부여·회수 취소·회수 후 재조회 (work) |
| [권한](../../../now-ui/now-js/src/a2ui/pages/am/am-perm.a2ui.js) | `/adm/am-perm` | 기본 | `listWithPageAmPerm` | 6 / 6 | 6 / 6 | 일치 | 11 | 등록·수정·삭제, `permName` 재조회 (matrix) |
| [권한 대상](../../../now-ui/now-js/src/a2ui/pages/am/am-perm-subject.a2ui.js) | `/adm/am-perm-subject` | 기본 | `listWithPageShareGroup` | 4 / 4 | 4 / 4 | 일치 | — | 사용자 연결 실패·연결·회수 취소·회수 (am2) |
| [리소스](../../../now-ui/now-js/src/a2ui/pages/am/am-resource.a2ui.js) | `/adm/am-resource` | 기본 | `listWithPageAmResource` | 3 / 3 | 3 / 3 | 일치 | 14 | 등록·수정·삭제, `resName` 재조회 (matrix) |
| [메뉴](../../../now-ui/now-js/src/a2ui/pages/am/am-menu.a2ui.js) | `/adm/am-menu` | 기본 | `listWithPageAmResource` | 62 / 62 | 62 / 62 | 일치 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [메뉴 권한](../../../now-ui/now-js/src/a2ui/pages/am/am-menu-perm.a2ui.js) | `/adm/am-menu-perm` | 기본 | `listWithPageAmResource` | 62 / 62 | 62 / 62 | 일치 | — | 권한 2개 부여·회수 취소·2개 회수 (am2) |
| [리소스 권한](../../../now-ui/now-js/src/a2ui/pages/am/am-resource-perm.a2ui.js) | `/adm/am-resource-perm` | 기본 | `listWithPageAmResource` | 3 / 3 | 3 / 3 | 일치 | — | 권한 2개 부여·회수 취소·2개 회수 (am2) |
| [엔티티 해시](../../../now-ui/now-js/src/a2ui/pages/am/am-entity-hash.a2ui.js) | `/adm/am-entity-hash` | 기본 | `listWithPageAmEntityHash` | 0 / 0 | 0 / 0 | 일치 | 7 | RESOURCE 원본 ID로 등록·수정·삭제 (matrix) |
| [로그인 사용자](../../../now-ui/now-js/src/a2ui/pages/login/login-user-info.a2ui.js) | `/adm/login-user-info` | 기본 | `listWithPageLoginUserInfo` | 4 / 4 | 4 / 4 | 일치 | 9 | 상태 변경 실패·재시도 (crud5), 등록·IP 취소·암호 초기화와 변경·삭제 (login8) |
| [자동 로그인 키](../../../now-ui/now-js/src/a2ui/pages/login/login-alk.a2ui.js) | `/adm/login-alk` | 기본 | `listWithPageLoginAlk` | 0 / 0 | 0 / 0 | 일치 | 15 | 등록·수정·삭제, `alkNote` 재조회 (matrix) |
| [로그인 이력](../../../now-ui/now-js/src/a2ui/pages/login/login-history.a2ui.js) | `/adm/login-history` | 기본 | `listWithPageLoginHistory` | 1 / 1 | 1 / 1 | 일치 | 15 | 등록·message 재조회, 행은 상세만 제공 (matrix) |
| [접속 사용자](../../../now-ui/now-js/src/a2ui/pages/login/login-inuser.a2ui.js) | `/adm/login-inuser` | 기본 | `listWithPageLoginInUser` | 1 / 1 | 1 / 1 | 일치 | 27 | 사용자·클라이언트 ID로 등록·수정·삭제 (matrix) |
| [로그인 설정](../../../now-ui/now-js/src/a2ui/pages/login/login-config.a2ui.js) | `/adm/login-config` | 기본 | `listWithPageLoginConfig` | 41 / 41 | 41 / 41 | 일치 | 6 | 등록·수정·삭제, `configTitle` 재조회 (matrix) |
| [첨부 파일](../../../now-ui/now-js/src/a2ui/pages/flm/flm-attach.a2ui.js) | `/adm/flm-attach` | 선택 | `listWithPageFlmAttach` | 1 / 1 | 1 / 1 | 일치 | — | 등록·수정·삭제, `bizTitle` 재조회 (matrix) |
| [파일 폴더](../../../now-ui/now-js/src/a2ui/pages/flm/flm-file-folder.a2ui.js) | `/adm/flm-file-folder` | 선택 | `listWithPageFlmFileFolder` | 5 / 5 | 5 / 5 | 일치 | — | 하위 폴더 등록 취소·실패·재시도, 수정·비활성 취소·비활성 (ops8) |
| [파일 관리](../../../now-ui/now-js/src/a2ui/pages/flm/flm-file-manager.a2ui.js) | `/adm/flm-file-manager` | 선택 | `listWithPageFlmFileFolder` | 5 / 5 | 5 / 5 | 일치 | — | 업로드 재시도·원본 다운로드·이동 (move), 복사·두 파일 대조 (copy9, browser) |
| [콘텐츠](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content.a2ui.js) | `/adm/cms-content` | 선택 | `listWithPageCmsContent` | 2 / 2 | 2 / 2 | 일치 | 15 | 등록·수정·삭제 (matrix), 검토 요청·반려·재요청·승인 (extra7). 미리보기 잘못된 경로 거부 후 발급 (extra7b) |
| [게시판](../../../now-ui/now-js/src/a2ui/pages/cms/cms-board.a2ui.js) | `/adm/cms-board` | 선택 | `listWithPageCmsBoard` | 0 / 0 | 0 / 0 | 일치 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [게시판 글](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-board.a2ui.js) | `/adm/cms-content-board` | 선택 | `listWithPageCmsBoard` | 0 / 0 | 0 / 0 | 일치 | 8 | 게시판 선택·등록 실패·등록·수정·삭제 취소·비활성 (trees) |
| [콘텐츠 미디어](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-media-ref.a2ui.js) | `/adm/cms-content-media-ref` | 선택 | `listWithPageCmsContentMediaRef` | 0 / 0 | 0 / 0 | 일치 | 14 | 등록·수정·삭제, `fieldKey` 재조회 (matrix) |
| [발행 이벤트](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-pub-event.a2ui.js) | `/adm/cms-content-pub-event` | 선택 | `listWithPageCmsContentPubEvent` | 0 / 0 | 0 / 0 | 일치 | 20 | 등록·수정·삭제 (matrix), 예약 건 즉시 게시 (cms2, GraphQL) |
| [콘텐츠 검토](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-review.a2ui.js) | `/adm/cms-content-review` | 선택 | `listWithPageCmsContentReview` | 0 / 0 | 0 / 0 | 일치 | — | 조회 전용 상세, 등록·수정·삭제 없음 (extra7) |
| [콘텐츠 버전](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-revision.a2ui.js) | `/adm/cms-content-revision` | 선택 | `listWithPageCmsContentRevision` | 4 / 4 | 4 / 4 | 일치 | — | 조회 전용 상세, 등록·수정·삭제 없음 (extra7) |
| [미리보기 토큰](../../../now-ui/now-js/src/a2ui/pages/cms/cms-preview-token.a2ui.js) | `/adm/cms-preview-token` | 선택 | `listWithPageCmsPreviewToken` | 0 / 0 | 0 / 0 | 일치 | 14 | 등록·수정·삭제, `cntPath` 재조회 (matrix) |
| [콘텐츠 분류](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-taxon.a2ui.js) | `/adm/cms-content-taxon` | 선택 | `listWithPageCmsTaxon` | 0 / 0 | 0 / 0 | 일치 | 15 | 분류 연결 실패·재시도·순서 15→20·해제와 각 취소 (extra7) |
| [콘텐츠 경로](../../../now-ui/now-js/src/a2ui/pages/cms/cms-route.a2ui.js) | `/adm/cms-route` | 선택 | `listWithPageCmsRoute` | 1 / 1 | 1 / 1 | 일치 | 13 | 등록·수정·삭제, `cntPath` 재조회 (matrix) |
| [분류](../../../now-ui/now-js/src/a2ui/pages/cms/cms-taxon.a2ui.js) | `/adm/cms-taxon` | 선택 | `listWithPageCmsTaxon` | 0 / 0 | 0 / 0 | 일치 | — | 하위 등록 실패·등록·수정·삭제 취소·비활성 (treetest3) |
| [웹훅](../../../now-ui/now-js/src/a2ui/pages/cms/cms-webhook.a2ui.js) | `/adm/cms-webhook` | 선택 | `listWithPageCmsWebhook` | 0 / 0 | 0 / 0 | 일치 | 15 | 등록·수정·삭제, `webhookName` 재조회 (matrix) |
| [웹훅 이벤트](../../../now-ui/now-js/src/a2ui/pages/cms/cms-webhook-event.a2ui.js) | `/adm/cms-webhook-event` | 선택 | `listWithPageCmsWebhookEvent` | 0 / 0 | 0 / 0 | 일치 | 19 | 등록·수정·삭제, `responseBody` 재조회 (matrix) |

## 검증 1회차 · FINAL

- 검증 HEAD 1bd7380f9db643fd54993fecf68ade1eaf4f76f4 · 트리 3cee29ca6a6235021b0e6355808539a765b7ffb1
- 판정 BLOCKED

독립 검증자가 2026-12-24 22:38:59~22:41:42 KST에 기준 커밋 `e0d01d00a897f74ec38ae980ecdbb9a258452364` 대비 변경과 품질 결과를 대조했다. 직접 실행한 now-js A2UI 단위 3건과 카탈로그 검사는 통과했다. 인벤토리 단독 재실행은 Vite 임시 파일 쓰기가 제한되어 기존 성공 원본을 대조했다.

공통 코드 이동·복귀, 실제 모바일 저장, 같은 데이터 복귀, AM·FLM·CMS 변경과 조회 전용 권한 확인이 부족했다. 보완하면서 기존 화면 복귀 3건의 템플릿 오류를 재현·수정했다. 업로드 결과 표시와 기존 전용 스크립트를 검사하는 선택적 M8 테스트의 진입 방식도 수정했다. M8 전체 시나리오는 재실행하지 않았다.

## 검증 2회차 · FINAL

- 검증 HEAD 991cb5c43f689358910b1d4d999a0529cbc05f9e · 트리 9da8d7aa336473eee66f8a61b562dc9c24e1686d

- 판정 BLOCKED

독립 검증자가 2026-12-24 23:01:06~23:02:28 KST에 기준 대비 누적 43개 파일과 1회차 이후 6개 파일을 확인했다. 56행의 주 조회와 재조회, 설정 복구, 오류 재시도, 접근 비교 및 품질 근거는 일치했다. 설정 저장·두 그룹 소속 변경·게시판별 콘텐츠 등 개별 쓰기와 입력 보존 근거가 부족했다. 이에 따라 검증 기준을 그대로 유지하고 화면별 업무 검사를 추가했다.

## 검증 3회차 · FINAL

- 검증 HEAD 563a7821fc9400de319f3496a4efd6247ce0177b · 트리 4c59e2ea6a18f9b17d3e715d86b43c30fdb9dee5
- 판정 PASS

구현에 참여하지 않은 검증자 `/root/verify`가 2026-12-25 00:12:14~00:14:05 KST에 독립 검증을 수행했다. 승인된 [계획](PLAN.md)과 등록·폼, 로그인 트랜잭션, 파일 복사에 대한 추가 승인을 적용했다. Full · HIGH · INTERACTIVE, 작업 트리는 `D:/nowworks/wt/task-now-js-a2ui/now-msa`, 브랜치는 `local/task-now-js-a2ui`다. 기준 `e0d01d00a897f74ec38ae980ecdbb9a258452364` 대비 72개 파일, 2회차 이후 34개 파일을 검토했다. 검증 전후 HEAD와 트리가 동일했고 작업 파일·인덱스 차이와 미추적 파일이 없었다. `git diff --check`는 종료 코드 0이었다.

| 수락 조건 | 독립 검증자가 대조한 내용 | 판정 |
|---|---|---|
| AC-01·02 | 56행의 두 회차 수치가 일치했다. 두 실행 모두 `BROWSER 56 []`였다. 최소 40개 진입, 선택 16개 미노출, 기본·기존 GET과 POST, 메뉴·방문 기록·복귀 근거를 확인했다. | PASS |
| AC-03 | 2회차 보류 해소. 25개 등록과 24개 수정·삭제, 9개 트리 하위 등록과 편집·비활성화, 설정·두 그룹 소속·게시판 글·권한·검토와 분류·로그인·파일을 포함한 각 화면의 결과를 대조했다. 취소, 실패 후 입력값 보존과 조회 전용 동작도 확인했다. | PASS |
| AC-04·05·06 | AI 미연결, 390·1280px 저장과 취소, 재시작 복원과 권한 회수, 설정별 복귀와 동일 데이터 확인, 전용 스크립트 미요청과 미등록 5개 보존을 확인했다. | PASS |

**검증자 직접 실행**

Node 26.15.0에서 `node --test now-ui/now-js/test/a2ui.test.mjs now-ui/now-js/test/web.test.mjs` 26건이 실패·건너뜀 없이 통과했다. `node scripts/export-a2ui-catalog.mjs --check` 종료 코드는 0이었다.

**검증자가 대조한 실행 원본**

`2026-12-25_00-03-51_stage`와 `2026-12-25_00-11-42_final`의 후보와 전후 입력이 일치했다. 앞의 품질 검사 수치와 원본 판정이 일치했다. 단위·소비자·A2UI·관리자 반복 실행 결과와 클라이언트 1건, 로그인 2건의 테스트 XML 및 네 모듈의 Spotless 실행 결과를 확인했다. 관리자 암호 동작과 별도 서비스 메서드의 확인 방법을 구분했고, 실제 파일 복사와 두 차례 서버 검사에서 원본·사본의 ID와 내용도 대조했다.

**남은 제약**

조회 계정의 CMS 13개 접근 거부 시 두 방식 모두 GET 500과 POST 403이 반환되고 본문은 노출되지 않았다. 즉시 게시는 GraphQL로 직접 확인했다. 개별 업무용 임시 검사 파일은 전용 작업 트리의 build 폴더에 있다. 차단 결함이나 신규 회귀는 확인되지 않았다. 이 결과는 별도 최종 승인 전의 후보 검증이며 브랜치 통합, 운영 배포, 기존 자산 종료는 실행하지 않았다.
