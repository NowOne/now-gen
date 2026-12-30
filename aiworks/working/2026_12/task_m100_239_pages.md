# #239 관리자 A2UI 페이지별 GraphQL 검증 결과

61개 화면의 최초 조회와 A2UI 새로고침을 실제 브라우저에서 수행했다. 표의 건수는 격리된 H2 테스트 데이터에서 반환된 주 조회의 결과다. 트리·그리드 조합의 경우 최초 선택 기준이 되는 왼쪽 목록의 건수다. 목록이 0건인 경우에도 GraphQL 응답 객체와 숫자 필드가 있어야 통과한다. 각 경로에 `?ui=a2ui`를 붙인다.

`[관리자 로그인] → 매핑별 GET → [A2UI Surface] → 첫 조회 → [건수 대조] → refresh → [응답 재검사]`

| 경로 | 화면 | 주 GraphQL 작업 | 첫 조회 | 재조회 |
|---|---|---|---:|---:|
| `/adm/tree` | 트리 | `listWithPageHrGroup` | 15 | 15 |
| `/adm/select-company` | 회사 선택 | `listWithPageCorpCompany` | 22 | 22 |
| `/adm/test1` | 관리자 메뉴 | `listWithPageAmResource` | 67 | 67 |
| `/adm` | 파일 업로드 | `listWithPageFlmAttach` | 1 | 1 |
| `/adm/corp-company` | 회사 | `listWithPageCorpGroup` | 2 | 2 |
| `/adm/corp-company-view` | 회사 정보 | `getCorpCompany` | 1 | 1 |
| `/adm/corp-group` | 회사 그룹 | `listWithPageCorpGroup` | 2 | 2 |
| `/adm/corp-schema` | 회사 스키마 | `listWithPageCorpSchema` | 0 | 0 |
| `/adm/share-config` | 환경 설정 | `listWithPageShareGroup` | 12 | 12 |
| `/adm/share-serverkey` | 서버 키 | `listWithPageShareServerKey` | 2 | 2 |
| `/adm/share-code` | 공통 코드 | `listWithPageShareCode` | 58 | 58 |
| `/adm/share-ipfilter` | IP 필터 | `listWithPageShareIpFilter` | 0 | 0 |
| `/adm/share-authcode` | 인증 코드 | `listWithPageShareAuthCode` | 0 | 0 |
| `/adm/share-group` | 공통 그룹 | `listWithPageShareGroup` | 20 | 20 |
| `/adm/share-history` | 변경 이력 | `listWithPageShareHistory` | 0 | 0 |
| `/adm/share-solidcache` | 고정 캐시 | `listWithPageShareSolidCache` | 4 | 4 |
| `/adm/share-dbcache` | DB 캐시 | `listWithPageShareDbCache` | 2 | 2 |
| `/adm/ct-client` | 클라이언트 | `listWithPageCtClient` | 12 | 12 |
| `/adm/hr-user` | 사용자 | `listWithPageHrUser` | 24 | 24 |
| `/adm/hr-dept` | 부서 | `listWithPageHrGroup` | 13 | 13 |
| `/adm/hr-dept-user` | 부서 사용자 | `listWithPageHrGroup` | 13 | 13 |
| `/adm/hr-vugroup` | 가상 그룹 | `listWithPageHrGroup` | 2 | 2 |
| `/adm/hr-vugroup-user` | 가상 그룹 사용자 | `listWithPageHrGroup` | 2 | 2 |
| `/adm/hr-group` | 그룹 | `listWithPageHrGroup` | 15 | 15 |
| `/adm/hr-group-user` | 그룹 사용자 | `listWithPageHrGroup` | 15 | 15 |
| `/adm/am-role` | 역할 | `listWithPageShareGroup` | 4 | 4 |
| `/adm/am-role-subject` | 역할 대상 | `listWithPageShareGroup` | 4 | 4 |
| `/adm/am-role-perm` | 역할 권한 | `listWithPageShareGroup` | 4 | 4 |
| `/adm/am-perm` | 권한 | `listWithPageAmPerm` | 6 | 6 |
| `/adm/am-perm-subject` | 권한 대상 | `listWithPageShareGroup` | 4 | 4 |
| `/adm/am-resource` | 리소스 | `listWithPageAmResource` | 3 | 3 |
| `/adm/am-menu` | 메뉴 | `listWithPageAmResource` | 67 | 67 |
| `/adm/am-menu-perm` | 메뉴 권한 | `listWithPageAmResource` | 67 | 67 |
| `/adm/am-resource-perm` | 리소스 권한 | `listWithPageAmResource` | 3 | 3 |
| `/adm/am-entity-hash` | 엔티티 해시 | `listWithPageAmEntityHash` | 0 | 0 |
| `/adm/login-user-info` | 로그인 사용자 | `listWithPageLoginUserInfo` | 23 | 23 |
| `/adm/login-alk` | 자동 로그인 키 | `listWithPageLoginAlk` | 1 | 1 |
| `/adm/login-history` | 로그인 이력 | `listWithPageLoginHistory` | 1 | 1 |
| `/adm/login-inuser` | 접속 사용자 | `listWithPageLoginInUser` | 0 | 0 |
| `/adm/login-config` | 로그인 설정 | `listWithPageLoginConfig` | 41 | 41 |
| `/adm/flm-attach` | 첨부 파일 | `listWithPageFlmAttach` | 1 | 1 |
| `/adm/flm-file-folder` | 파일 폴더 | `listWithPageFlmFileFolder` | 5 | 5 |
| `/adm/flm-file-manager` | 파일 관리 | `listWithPageFlmFileFolder` | 5 | 5 |
| `/adm/flm-document` | 문서 | `listWithPageFlmDocument` | 1 | 1 |
| `/adm/block-chunk-inspector` | 문서 블록·청크 검사 | `listWithPageFlmDocument` | 1 | 1 |
| `/adm/sync-connector` | 동기화 커넥터 | `listWithPageSyncConnector` | 1 | 1 |
| `/adm/sync-run` | 동기화 실행 | `listWithPageSyncRun` | 0 | 0 |
| `/adm/sync-source-mapping` | 동기화 소스 매핑 | `listWithPageSyncSourceMapping` | 0 | 0 |
| `/adm/cms-content` | 콘텐츠 | `listWithPageCmsContent` | 10 | 10 |
| `/adm/cms-board` | 게시판 | `listWithPageCmsBoard` | 10 | 10 |
| `/adm/cms-content-board` | 게시판 글 | `listWithPageCmsBoard` | 10 | 10 |
| `/adm/cms-content-media-ref` | 콘텐츠 미디어 | `listWithPageCmsContentMediaRef` | 10 | 10 |
| `/adm/cms-content-pub-event` | 발행 이벤트 | `listWithPageCmsContentPubEvent` | 10 | 10 |
| `/adm/cms-content-review` | 콘텐츠 검토 | `listWithPageCmsContentReview` | 10 | 10 |
| `/adm/cms-content-revision` | 콘텐츠 버전 | `listWithPageCmsContentRevision` | 10 | 10 |
| `/adm/cms-preview-token` | 미리보기 토큰 | `listWithPageCmsPreviewToken` | 10 | 10 |
| `/adm/cms-content-taxon` | 콘텐츠 분류 | `listWithPageCmsTaxon` | 10 | 10 |
| `/adm/cms-route` | 콘텐츠 경로 | `listWithPageCmsRoute` | 10 | 10 |
| `/adm/cms-taxon` | 분류 | `listWithPageCmsTaxon` | 10 | 10 |
| `/adm/cms-webhook` | 웹훅 | `listWithPageCmsWebhook` | 10 | 10 |
| `/adm/cms-webhook-event` | 웹훅 이벤트 | `listWithPageCmsWebhookEvent` | 10 | 10 |

## 실행 근거

[브라우저 테스트](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs)는 응답의 작업명과 HTTP 성공, GraphQL 오류, 데이터와 화면 건수를 확인한다. 기대값은 각 실행의 실제 응답에서 계산한다. 기존 관리자 업무 스크립트가 로드되면 실패한다. 부서 사용자 등록·수정·비활성화 및 원본 데이터 불변 조건은 [테스트 서버](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java)에서도 확인한다.

```powershell
$env:NODE_PATH=(Resolve-Path 'build/a2ui-tools/node_modules').Path
node --test now-cm/now-cm-webui/src/test/js/a2ui.test.cjs now-cm/now-cm-webui/src/test/js/a2ui-pages.test.cjs
$env:A2UI_E2E = 'true'
.\gradlew.bat --offline -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:spotlessCheck :now-cm:now-cm-webui:processResources :now-mvc-server:now-admin-mvc-server:bootJar :now-mvc-server:now-admin-mvc-server:test --tests '*A2ui*Test' --tests '*CmsTemplateRenderingTest' --tests '*AmAuthorizationWiringTest' --tests '*CmsMenuAccessTest' --rerun --console=plain
```

Gradle의 `--offline`은 이 환경에서 의존성이 캐시돼 있어 사용했다. 최초 준비는 [사용법](../../../docs/manual/a2ui/testing.md)을 따른다. Graphify는 코드 그래프를 갱신했으나 일부 JavaScript와 Gradle 파일의 심벌을 추출하지 못해 파일, 번들 로드와 실행 검사로 교차 확인했다.
