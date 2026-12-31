# 독립 CMS 설치와 브라우저 인수 시험

[GitHub #11](https://github.com/NowOne/now-gen/issues/11) · [REQ-040.12](../../../docs/requirements/cms-v110.md) · [REQ-180](../../../docs/requirements/release.md#cms-release-evidence) · 2027-01-01

## 결과와 적용 범위

#11의 독립 설치·복구와 격리 브라우저 시나리오를 통과했다. 사용자 기능을 바꾸지 않고 시험과 증거를 추가했다. 아래 수치는 준비한 원고로 Chrome 159.0.8154.113을 자동 조작한 한 번의 실행값이다. 작성자가 글 목록에서 새 글 쓰기를 시작해 게시 완료 후 목록으로 돌아올 때까지 측정했다. 로그인과 원고 준비는 제외했다.

| 작업 | 목표 | 독립 설치 실측 |
|---|---|---|
| 공지 | 60초 이내 | 13.45초. 자동 저장을 기다리고 복원과 미리보기를 포함했다. |
| 이미지 뉴스 | 180초 이내 | 1.31초. 준비한 파일을 선택하고 즉시 게시했다. |
| 게시 중단 | 목록에서 2회 이내 | 게시 중단과 중단 확정 각 1회 |

### 독립 설치에서 확인한 동작

- AC-07·08·09 — [운영자 시나리오](../../../tools/verification/test/accept-editor.cjs)에서 공개 게시판을 새로 등록했다. 실제 공지와 뉴스는 사이트에 연결된 notice와 news에 게시했다. 소식 분류와 세 파일을 선택하고 [초안 복원](cms11/02-draft.png) 후 1280px와 [320px 미리보기](cms11/03-preview-320.png)를 확인했다. 방문자 검색, 공개 주소, 공유 제목·이미지와 파일 원본을 대조했다.
- AC-04·08 — 별도 관리자 계정이 공식 페이지를 [반려](cms11/06-rejected.png)하고 수정·재요청 후 승인했다. 메뉴에서 이동해 로그아웃 상태의 PC와 모바일 너비 두 세션에서 [수정 전](cms11/07-before-1.png), [검토 중](cms11/08-pending-1.png), [승인 후](cms11/09-approved-1.png) 같은 주소의 원고와 파일을 비교했다. 검토 중에는 이전 공개본이 유지됐다.
- AC-12 — Windows, Java 25.0.1, Gradle 9.1.0, Spring Boot 4.1.2에서 [플랫폼 모듈 77개](cms11/platform-runtime.txt)를 고정했다. 실행 JAR의 SHA-256은 `2b8b5333699d1539857066b49d75fa679b23b31e76d84971cfb55ed1aaaa96ac`이다. 한국 시각 2027-01-01 00:59:45에 서버 종료 후 H2 파일 한 개와 업로드 파일 17개를 복사했다. 별도 설치에서 01:00:07에 로그인하고 [복구 전](cms11/04-notice.png)과 [복구 후](cms11/10-restored.png) 같은 포트와 공지 주소에서 본문을 읽고 세 파일의 SHA-256을 확인했다. [주소와 원본 해시](cms11/public.json) · [첫 실행](cms11/editor.json) · [복구 실행](cms11/restore.json)

## 재현 조건

제품 코드 기준은 local/devel의 afba80e이며 local/task11에서 시험을 추가했다. 고정 버전 1.0.0-verify.11은 로컬 파일 저장소만 사용한다. 테스트 데이터는 실행마다 새로 만든다. 실제 계정 정보와 DB 백업은 보고서에 포함하지 않는다.

1. [독립 소비 프로젝트](../../../tools/verification/minimal-server-consumer/README.md)의 Gradle 파일 두 개를 체크아웃 외부 빈 디렉터리로 복사한다. 먼저 `.\gradlew.bat --offline :now-admin-mvc-server:testClasses`로 브라우저 의존성을 준비한다. 아래에서 `$repo`는 빈 로컬 Maven 저장소, `$app`은 외부 프로젝트 절대 경로다. 다른 Gradle 빌드와 출력 폴더를 공유하지 않는다.
2. [설치 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsInstallAcceptanceTest.java)이 파일 H2와 로그인 자료를 준비한다. 회사 A에 공지·뉴스·FAQ, 분류 ‘소식’, 작성 관리자와 별도 검토 관리자를 둔다. 각 로그인은 별도 브라우저 컨텍스트를 사용한다.
3. 독립 JAR를 127.0.0.1의 임의 포트에서 test-db와 http-upload로 실행한다. 외부 설정으로 회사와 게시판, H2 파일, 업로드 경로를 지정한다. 시작 시 스키마는 validate, SQL 초기화는 never다. 설치용 DB는 시험 앱의 JPA로 최초 생성한다.
4. 서버 종료 후 DB 파일과 업로드 트리를 백업한다. 별도 디렉터리에 같은 JAR와 백업을 복사하고 각 파일을 바이트 단위로 대조한다. 같은 포트에서 재시작한 뒤 새 브라우저로 로그인하고 원래 URL을 조회한다.

```powershell
$version = '1.0.0-verify.11'
.\gradlew.bat --offline -I tools/verification/minimal-server-consumer/staging.init.gradle "-PconsumerVerificationRepository=$repo" "-PconsumerVerificationVersion=$version" publishAllPublicationsToConsumerVerificationRepository
.\gradlew.bat --offline -p $app "-PplatformRepository=$repo" "-PplatformVersion=$version" -PwithCms=true bootJar
$env:CHROME_PATH = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
$env:NODE_PATH = (Resolve-Path ui/runtime/node_modules).Path
$env:NOW_CMS_JAR = Join-Path $app 'build/libs/now-msa-minimal-consumer.jar'
$env:NOW_CMS_ACCEPT = 'installed'
.\gradlew.bat --offline :now-admin-mvc-server:test --rerun --tests '*CmsInstallAcceptanceTest'
```

### 같은 소스의 격리 시험

브라우저에서는 관리 화면과 직원 화면으로만 작성·검토·발행·삭제한다. 시험 계정과 초기 데이터, 오류 유도, DB 사후 판정은 사용자 단계와 분리했다. 아래 시험은 독립 JAR 복구 결과와 구별한다. 결과 XML을 다른 실행과 분리해 보관하고, 예약 시각은 실행 때마다 달라진다.

```powershell
$env:NOW_CMS_BOUNDARY = 'true'
$env:NOW_CMS_SITE_BROWSER = 'true'
$env:NOW_CMS_ACCEPTANCE = 'true'
$env:NOW_CMS_ATTACHMENT_BROWSER = 'true'
$env:NOW_CMS_PUBLICATION_BROWSER = 'true'
$env:NOW_DRAFT_BROWSER = 'true'
python -B project-test e2e tenant
python -B project-test e2e cms
.\gradlew.bat --offline :now-admin-mvc-server:test --rerun --tests '*CmsStaffAcceptanceTest' --tests '*CmsBoundaryBrowserTest' --tests '*CmsRecoveryAcceptanceTest' --tests '*CmsAttachmentBrowserTest' --tests '*CmsAttachmentNoticeIntegrationTest' --tests '*CmsPreviewAccessTest' --tests '*CmsEditorialIntegrationTest' --tests '*CmsSiteTest.fixedTenant' --tests '*CmsSiteTest.searchAndShare' --tests '*CmsPublicationBrowserTest' :now-cms-application:test --tests '*CmsContentTransactionIntegrationTest'
```

| 기준 | 관찰한 결과와 근거 |
|---|---|
| AC-04 | [직원 시나리오](../../../tools/verification/test/accept-staff.cjs)에서 관리자가 자유·개발팀 게시판을 설정했다. 별도 일반 계정인 개발팀 가가 두 게시판에 썼다. 영업팀 다는 자유게시판에, 개발팀 나는 부서 게시판에 댓글을 달고 가가 답했다. [부서 대화](cms11/team-peer.png)와 [부서 밖 차단](cms11/team-denied.png)을 확인했다. 익명과 타 부서에서는 글·댓글·첨부를 읽지 못했다. 타인 변경 제어가 없고 수정 주소가 차단됐다. 본인 항목 수정·삭제, 삭제된 부모의 답글 보존, 답글 깊이, 권한 네 조합과 기존 공지도 확인했다. 회사 A·B 로그인, 같은 식별자의 회사별 공지와 메뉴 확인은 tenant 브라우저 시험으로 분리했다. |
| AC-07·10 | [두 탭 시험](../../../tools/verification/test/accept-boundary.cjs)에서 첫 저장 후 다른 탭의 [입력은 유지](cms11/conflict.png)됐다. 첨부 요청 한 건에 연결 단절을 모의해 재시도했다. 서버 세션을 무효화한 뒤 저장하면 편집기가 잠겼다. 다시 로그인해 첫 저장본이 유지됐음을 화면과 DB에서 확인했다. |
| AC-08 | [예약 시험](../../../tools/verification/test/accept-recovery.cjs)에서 한국 시각 00:52 예약을 00:51:34.914에 취소하고 같은 시각으로 다시 예약했다. H2 제약으로 00:52:00.886에 첫 발행이 실패했다. 제약을 제거하고 00:52:01.797에 운영자가 재시도해 00:52:01.939에 한 번만 게시됐다. [예약 기록](cms11/schedule.txt)과 [실패 화면](cms11/failure.png)을 대조했다. |
| AC-08·09 | v1과 v2를 각각 게시했다. 게시 중단, 휴지통, 비공개 복구, v1을 새 초안으로 복원한 직후마다 목록·검색 0건, 기존 주소와 이미지·첨부 404였다. 재게시하면 원래 주소의 제목·본문·파일이 v1과 일치하고 [새 이력 v3](cms11/history.png)가 남았다. [단계별 결과](cms11/recovery.txt) |

CMS 트랜잭션 16건과 서버 회귀 13건이 모두 통과했다. 파일 엔드포인트가 없는 구성의 글 저장, 있는 구성의 첨부 확정과 원본 조회, 미리보기 권한 회수, 발행 워커, 임시 저장과 공개 검색을 포함한다. 미리보기의 권한 변경과 시각은 시험 대역을 썼다. [업로드 재시도](cms11/upload.png) · [세션 종료](cms11/expired.png) · [자유게시판](cms11/free-sales.png) · [읽기 전용](cms11/team-readonly.png)

## 실패 기록과 후속 검증

- 초기 병렬 빌드가 중간 파일을 공유해 컴파일이 실패했다. 손상된 JAR를 다시 만들고 후보 빌드는 별도 소스 복사본에서 실행했다. 404 응답을 확인하는 브라우저 탭과 버전 목록의 순서 가정을 고친 뒤 해당 시험을 다시 통과했다. 재현 시 빌드·시험을 차례로 실행한다.
- #12는 실제 비개발자 관찰, #13은 공개 정책과 장애 주입, #14는 부하, #15는 두 솔루션 조립을 이 후보와 비교한다. 새 빌드라면 해시가 같은지 먼저 확인한다. 이번 자동화 시간으로 사용자 관찰을 대신하지 않는다.
- 시험 범위는 로컬 독립 설치와 동일 후보 백업 복구다. 운영 DB 이관, 이전 버전으로의 복귀, 운영 장애 요청 ID 추적, 모바일 실기기, Native Image는 검증하지 않았다. AC 전체와 #15의 조립 결과를 확인하기 전까지 REQ-180 출시 판정은 보류한다.
