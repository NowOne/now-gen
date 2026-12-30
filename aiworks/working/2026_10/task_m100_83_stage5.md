# #83 단계 5 검증 진행 보고서

## 상태

구현·자동 검증·핵심 관리자 업무 E2E를 수행했다. 아래 최종 재검증 결과를 최신 상태로 보며, 검증하지 않은 시나리오를 구분해 최종 검수를 요청한다. 커밋·push·이슈 종료는 수행하지 않았다.

## 검증 책임과 증거

검증 수행자는 본 작업 에이전트이며, 각 검증의 범위를 다음과 같이 구분한다.

| 주장 | 증거 | 한계 |
| --- | --- | --- |
| CMS 회귀 동작 유지 | CMS 대상 6모듈 테스트, 전체 XML 집계 673개 통과 | 실제 외부 전달·운영 DB 환경은 제외 |
| SDL·등록 문서 정합성 | `CmsGraphqlSchemaTest` 4개, 실제 Node 팩토리 출력 138개 문서 검증 | resolver 실행·입력 변수의 실제 업무 유효성은 별도 |
| 개발용 CMS 메뉴 권한 연결 | `CmsMenuAccessTest` 1개, 실제 JPA 스키마·H2 시드·기존 검사기로 URL 13개 허용/거부 | HTTP 필터·운영 DB는 제외 |
| 화면 fragment 구성 | `CmsTemplateRenderingTest` 1개, Thymeleaf 13템플릿 조립·wrapper·중복 ID 확인 | 전체 관리자 layout·시각·브라우저 이벤트 제외 |
| 상태별 UI 계약·오류 | Node 테스트 7개 | UI 어댑터 mock, 실제 Grid/Tree 제외 |
| UI 파일·URL 대응 | 정적 검사 PASS 14 / FAIL 0 | 실행 증거와 구분 |
| dialog·submit 변수 생성 | 실제 브라우저 jQuery·CMS 모듈, 입력 화면 7종 | UI/전송 어댑터 대체, 실제 저장 제외 |

## 실행 명령

```bash
node --test scripts/test-cms-page.cjs
bash scripts/verify-cms-webui.sh
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest --tests com.nowone.web.mvc.spring.config.CmsMenuAccessTest --tests com.nowone.web.mvc.spring.config.CmsTemplateRenderingTest --console=plain
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-webmvc-server:test --console=plain
```

GenTest·루트 build/test는 실행하지 않았다. Gradle의 기존 minify 태스크가 갱신한 추적 산출물은 보존했다.

## 실제 관리자 실행과 남은 검증

1. 기본 classpath 템플릿 실행에서는 로그인 경로 `/admin/loginForm` 해석 오류가 발생한다. 공통 로그인 소스를 변경하지 않았다.
2. 검증용 `bootRun`에만 파일 기반 Thymeleaf prefix를 지정해 `http://localhost:8021/mng/login` 로그인 화면을 표시했다. 기본 배포 설정의 문제가 해결됐다는 뜻은 아니다.
3. 테스트 관리자 계정 또는 로그인된 관리자 세션이 없어 실제 인증 후 13개 화면·작성→검토→발행→매핑·다른 회사·권한 없는 사용자 흐름은 아직 수행하지 않았다. 비밀번호를 추측하거나 기존 계정을 변경하지 않았다.
4. 공통 관리자 테스트의 기존 `/hi/**`, `/api/hi/**` 관련 실패 2건은 선행 기록의 기반 문제이며 이번 대상 테스트 통과를 전체 관리자 테스트 통과로 확대하지 않는다.
5. `graphify update .` 완료: AST 3,639파일, 노드 66,029개·간선 120,989개·커뮤니티 5,516개. `graph.json`·`GRAPH_REPORT.md` 갱신. 기존 추출 데이터의 필수 label 누락 등 경고 225건이 있으며 노드 수 제한으로 HTML 생성은 생략됐다. 코드 AST 갱신이며 문서 의미 추출 완료를 의미하지 않는다.

## 2026-10-27 인증 세션 확인

- 작업지시자가 브라우저 로그인을 완료했다. 관리자 홈에 표시된 사용자 이름은 `Test(테스트)`이며 회사 선택 표시는 `나우원`이다.
- 같은 인증 세션으로 CMS URL 13종을 GET한 결과 모두 `접근이 거부 되었습니다.` 오류 화면이었다. HTTP 상태는 403이 아니라 200으로 반환됐다. 상태 코드 개선은 공통 오류 처리 범위이므로 이번 작업에서 변경하지 않았다.
- 이 결과는 현재 로그인한 계정의 접근 거부 증거다. 관리자 허용이나 실제 화면 업무 흐름 성공의 증거는 아니다.
- 계정 권한을 임의 부여하거나 접근 검사기를 우회하지 않았다. 허용 시나리오 검증에는 CMS 화면 관리 권한이 있는 테스트 관리자 세션이 필요하다.

최종 결과보고서: `aiworks/report/2026_10/task_m100_83_report.md`. 아래 재기동 전 기록과 최종 재검증을 구분한다.

## 2026-10-27 bandisso 로그인 이후 업무 검증

### 실제 실행 서버에서 확인한 결과

- 시스템 관리자 `bandisso`로 CMS URL 13종 모두 접근이 허용됐다. 앞선 `test` 계정은 같은 URL 13종 모두 접근 거부됐다. 공통 오류 화면은 여전히 HTTP 200으로 반환된다.
- Grid 화면 9종은 실제 DataTables 초기화와 브라우저 console 오류 부재를 확인했다.
- UI에서 `CMS E2E #83 20261027` 콘텐츠를 작성하고 저장 결과를 조회했다. 콘텐츠 OID `NOW01M5XE2GP8EY2AT09WDDQC5JFS`, 작업중 리비전 OID `NOW01M5XE2GP9EBYTMWV6C8BPSDQ2`, 회사 `corpcompany0001`, 소유자 `sysuseroid`였다.
- 검토 요청 후 목록이 DRAFT→REVIEW로 바뀌고 승인/반려 버튼이 노출됐다. 작성자 자신의 승인 요청은 서버에서 접근 거부됐고 오류가 dialog에 표시됐다. 다른 검토자의 승인·발행 완료는 검증하지 않았다.
- 리비전·리뷰 페이지에 콘텐츠 OID를 전달해 실제 이력을 조회했다. 각각 리비전 1건과 SUBMIT 리뷰 1건을 표시했으며 행 동작은 상세만 제공했다.
- 실제 UI로 발행 이벤트를 다음 날로 예약한 뒤 취소했다. SCHEDULED→CANCELED가 반영됐고 취소 후 명령 버튼이 사라졌다. 실제 공개 발행·외부 웹훅 전달은 실행하지 않았다.
- 실제 UI로 `ko` locale의 `/cms-e2e-83-20261027` 라우트를 저장했다.

### Tree 초기화 결함과 수정

- 기존 배포물의 Tree 2종·복합 2종에서 `CmDatePicker.init`의 `Cannot convert undefined or null to object`를 재현했다.
- `cmTree` fragment에는 Grid 검색 폼이 없는데, 생성된 항목의 날짜 filter가 초기화됐다. `filter=false`만으로는 공통 `initFilterForm`이 항목별 위젯 생성을 중단하지 않는 점도 확인했다.
- CMS Tree에 한정해 `filter=false`와 항목별 `filter=null`을 함께 설정했다. 공통 Grid/Tree 클래스를 수정하지 않았다. 범용 Create 버튼 역시 도메인 dialog를 우회하지 않도록 `toolbar.compShow.add=false`로 설정했다.
- Node 회귀 테스트를 먼저 실패시킨 뒤 수정했다. `node --test scripts/test-cms-page.cjs`: 최신 8개 통과.
- 재기동 전 브라우저에서는 동일한 수정 설정을 현재 UI 인스턴스 생성 경계에 적용해 검증했다. Tree 2종은 트리 1개, 복합 2종은 트리 1개+DataTables 2개로 초기화됐고 이후 console 오류가 없었다. **수정된 배포 JAR 자체를 새로 로드한 결과와 구분한다.**
- 이 설정으로 게시판 UI 저장 및 트리 반영을 확인했다. 분류 fixture는 기존 GraphQL 경로로 생성했고, 실제 복합 UI의 콘텐츠·리비전·분류 선택→연결 저장→연결 목록 반영까지 확인했다.

### 토큰 발급의 실제 저장 결함과 수정

- 라우트를 준비한 뒤 실제 토큰 발급 UI를 실행했으나 서버에서 `CmsPreviewTokenEntity ... must be manually assigned before calling persist()` 오류가 발생했다. 토큰 발급 성공으로 처리하지 않는다.
- 원인은 `DefaultCmsPreviewTokenService.issue()`가 OID 없는 DTO를 `super.add()`에 전달하는 것이었다. `super.add()`는 ID를 생성하지 않고 repository로 위임한다.
- `issue_shouldAssignIdentifierBeforeRepositoryAdd` 회귀 테스트를 추가해 repository에 전달된 OID가 null임을 먼저 재현했다. DTO 생성 시 `.oid(newOid())`를 설정한 뒤 해당 테스트와 전체 토큰 서비스 테스트가 통과했다.
- 추가된 테스트는 서비스→repository 입력 계약을 검증한다. 수정 후 실제 JPA 발급·폐기 성공은 재기동된 배포물에서 재검증해야 한다.

### 재기동과 최신 자동 검증

- 실행 중인 검증 서버를 종료한 뒤 관리자 대상 테스트 6개 및 CMS 대상 6모듈 테스트를 다시 실행했다. 생성 테스트·루트 build/test는 실행하지 않았다.
- 수정된 서비스와 WebUI JAR를 생성했고 파일 템플릿 prefix를 사용하는 검증 서버를 다시 기동했다. 재기동으로 로그인 세션·인메모리 테스트 데이터가 초기화되므로 재로그인이 필요할 수 있다.
- 재기동 전 사용한 테스트용 정적 파일 서버는 종료했다. CSP 설정은 변경하지 않았다.
- 남은 핵심 검증은 새 배포물의 Tree/복합 화면 초기화, 실제 JPA 토큰 발급·폐기, 별도 검토자·다른 회사 시나리오다. 완료·커밋·이슈 종료로 처리하지 않는다.

## 2026-10-27 수정 배포물 최종 재검증

- 재기동 후 인증 상태가 유지돼 별도 재로그인은 필요하지 않았다. 인메모리 업무 테스트 데이터는 초기화된 것을 확인했다.
- **실제 새 배포 JAR**로 CMS 13종을 다시 열었다. Grid 9종은 각각 DataTables 1개, Tree 2종은 각각 실제 트리 1개, 복합 2종은 각각 실제 트리 1개·DataTables 2개로 초기화됐다. 각 페이지 console 오류와 CMS 오류 메시지가 없었다. 범용 Create 버튼은 13종 모두 노출되지 않았다. 재기동 전의 임시 UI 설정 변경을 사용하지 않은 결과다.
- 새 콘텐츠·라우트 fixture를 기존 공통 GraphQL 경로로 작성하면서 `compOid='foreign-company-e2e'`를 전달했다. 두 응답의 회사는 로그인 회사 `corpcompany0001`로 고정됐고 콘텐츠 소유자는 `sysuseroid`였다. 다른 회사 데이터 조회 차단까지 검증한 것은 아니다.
- 실제 UI에서 토큰 발급에 성공했고 발급 응답에 OID와 원문 토큰이 있었다. 원문은 보고서·도구 출력에 기록하지 않았다. 목록에는 토큰 해시가 없었다. 이어 UI에서 폐기했고 DISABLED 반영·폐기 버튼 제거·dialog 닫힘을 확인했다.
- 새 배포물의 게시판·분류 UI에서 각각 테스트 항목을 작성했다. 저장 성공과 실제 트리에 항목이 표시되는 것을 확인했다.
- 두 복합 화면에서 콘텐츠·대상 선택(분류는 리비전 포함)→연결→연결 목록 반영→연결 해제를 실제 UI로 수행했다. 연결 후 도메인 명령 버튼이 보였고 해제 후 목록에서 사라졌다.
- 최신 자동 검증: CMS 674개·관리자 대상 6개·Node 8개, 실패·오류 0. 정적 검사 PASS 14 / FAIL 0, `git diff --check` 통과.
- 별도 검토자의 승인·실제 발행 완료, 다른 회사 데이터 읽기/쓰기 격리 전체, 외부 미디어·웹훅 전달, 전체 반응형/접근성 감사는 미검증이다. 기본 classpath 로그인 템플릿 문제와 공통 HTTP 오류 상태 200 문제도 변경하지 않았다.
- 최신 `graphify update .` 완료: AST 3,644파일, 노드 66,060개·간선 121,029개·커뮤니티 5,541개. 기존 label 누락 등 경고 225건과 HTML 노드 수 제한은 유지된다. 문서 의미 추출은 수행하지 않았다.
- 검증용 브라우저 sessionStorage 키를 정리하고 콘텐츠 관리 화면으로 복귀했다. 최종 상태는 검수 대기이며 커밋·push·이슈 종료는 수행하지 않았다.
