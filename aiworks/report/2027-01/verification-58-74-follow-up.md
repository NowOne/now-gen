# #58~#74 후속 검증과 검사 오류 교정

2027-01-02 · [앞선 검증](verification-58-74.md) · 최초 기준 `1502be7d` · 전체 재실행 기준 `0ac0d60b` · Windows, OpenJDK 25, H2, Chrome

**앞서 미실행으로 남은 조건부 시험 27건을 모두 실행해 통과했다.** 이전 JUnit XML에서 건너뛴 33개 메서드를 기준으로 클래스와 메서드명을 대조했다. 이전에 별도 실행했던 6건도 다시 확인했다. 사용성 시험 한 건이 직원과 관리자 두 가지로 펼쳐져 이번 조건부 실행 결과는 34개다. 재시도는 중복 집계하지 않았다.

## 조건부 시험 27건

| 시험 클래스 | 메서드 수 | 확인한 동작 |
|---|---:|---|
| CmsBoundaryBrowserTest | 1 | 두 탭의 편집 충돌, 업로드 중단 및 세션 만료 후 저장본 보존 |
| CmsDeploymentFixtureTest | 1 | 격리 H2에서 PostgreSQL 설치용 합성 데이터와 계정 자료 생성 |
| CmsEditorialIntegrationTest | 1 | 수동·자동 저장한 초안 복원 |
| CmsInstallAcceptanceTest | 4 | 설치와 복구, 두 역할의 사용성, 모바일 브라우저, CMS와 포털 조립 |
| CmsPolicyAcceptanceTest | 1 | 공개 버전의 화면·검색·파일 일치 |
| CmsPublicationBrowserTest | 2 | 예약 비활성화와 게시 관리 |
| CmsRecoveryAcceptanceTest | 2 | 복원과 재게시, 예약 취소·발행 실패 후 재시도 |
| CmsSiteTest | 6 | 사이트 탐색·글쓰기·복구·미리보기·메뉴·미디어 |
| CmsStaffAcceptanceTest, CmsStaffBoardTest | 2 | 직원 게시판 설정, 글과 대화 |
| CompanyBrowserTest | 1 | 두 회사와 별도 클라이언트에서 공지·메뉴 격리 |
| GoogleSsoDiscoveryTest | 1 | Google 공개 설정 조회, 인가 URL 생성, 로컬 동의 취소 후 로그인 및 연결 이력 보존 |
| NoticeDeliveryIntegrationTest | 1 | 알림 수신과 재연결 |
| NowBrowserTest | 1 | 관리자 CMS 시나리오 |
| StaffPostsBrowserTest | 3 | 직원 게시글·댓글 및 권한 회수 |

[CMS 설치 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsInstallAcceptanceTest.java)은 [소비 프로젝트](../../../tools/verification/minimal-server-consumer/build.gradle)를 현재 소스에 연결하고 CMS와 포털 JAR을 각각 빌드해 실행했다. `NOW_CMS_ACCEPT=installed`, `NOW_CMS_USABILITY=working`, `NOW_CMS_MOBILE=browser`, `NOW_CMS_ASSEMBLY=true`를 사용했다. 백업을 별도 경로로 복구하고 원래 공개 URL과 첨부 바이트를 대조했다. 직원·관리자 사용성은 현재 작업 트리에서 확인했다. 모바일은 Chrome 터치 모의 환경에서 두 역할 각각 320·360·390·412·768px로 총 10개 조합을 확인했다.

`NOW_TEST_MODE`는 회사 시험에서 `tenant`, 일반 관리자 시험에서 `cms`로 나눠 실행했다. Google 시험은 첫 실행에 시험용 클라이언트가 누락돼 [SSO 시험 설정](../../../docs/design/web.md)을 갖춰 다시 실행했다. 외부에는 공개 설정만 요청했다. CMS 경계 시험은 첫 화면을 여는 과정에서 12초 제한을 초과해 같은 제한과 단언을 유지한 채 다시 확인했다. 운영 데이터·실제 사용자 계정·외부 배포 환경·모바일 실기기는 사용하지 않았다.

## 검사 오류 두 건

- [빈 의존성 검사](../../../tools/architecture/src/test/java/quality/BeanDependencyTest.java)에서 AM만 선택하면 공통 `GqlService`의 선언을 읽지 못해 인터페이스 주입 16건을 구현체 직접 주입으로 판정했다. [검사 태스크](../../../gradle/quality.gradle)의 공통 시험 런타임에 프로젝트 컴파일 의존성을 추가했다. 호출자는 선택한 도메인으로 제한했다. 제네릭 인수로 구현체를 직접 주입할 때만 거절하는 회귀 시험을 추가했다.
- [도메인 등록표](../../../gradle/quality-domains.json)에서 `chat-web`의 소유자를 `now-inter` 한 곳으로 정리하고 누락된 `ui/chat`을 `solutions`에 등록했다. [영향 판정](../../../tools/verification/quality/domains.py)은 채팅 웹 변경 시 두 도메인을, UI 모듈과 번들 원본 변경 시 솔루션을 선택한다. 연동 도메인 컨트롤러에도 영속성 경계 검사를 유지했다. 두 채팅 앱의 기동은 별도 인수 시험이다.

## 전체 독립 검증

구현에 참여하지 않은 검증자 두 명이 조건부 시험과 품질 검사를 나눠 검토했다. 이전 미실행 목록과 시험별 XML을 대조하고 도메인 선택, 인터페이스와 구현체 구별, 기존 단언 보존 여부를 확인했다.

- 전체 Gradle 시험은 이미 설치한 UI 의존성을 사용해 `gradlew.bat --offline --build-cache --console=plain --max-workers=4 -x installNowJsDependencies test --rerun -Pdomain=all --continue`로 다시 실행했다. 112개 모듈 중 68개에서 시험을 실행했고 44개는 시험 소스가 없었다. XML 3,538건 중 3,512건이 통과했고 실패·오류는 없었다. 이 실행에서 건너뛴 26개 메서드는 별도 조건에서 27회 통과했다. 직원과 관리자 두 역할을 따로 세어 **JUnit 합계 3,539회 통과, 미실행 0건**이다. 앞선 보고서 이후 추가된 #58 양식 계약 시험 2건과 빈 의존성 회귀 시험 1건을 포함한다.
- `checkArchitectureLayout`과 `checkComponents`에서 모듈 112개, BOM 104개, 참조 331개를 확인했다. `:now-quality:test` 기본값과 `:now-quality:qualityArchitecture -Pdomain=now-am`은 각각 3건, `-Pdomain=all`은 도메인 15건과 빈 의존성 2건이 통과했다. 이 결과는 전체 시험과 중복 집계하지 않았다.
- UI 타입 검사와 단위 시험 84건, Chrome 미리보기 58개 화면이 통과했다. H2 관리자 서버에서 58개 화면을 열어 실패 0개, 빈 목록 18개를 확인했다. 등록·수정·삭제와 재조회 21개 시나리오, 재기동 후 권한 회수, 첨부 재시도와 취소 후 접근 거부도 통과했다.
- `python -B tools/verification/check_workflow.py --all`에서 Python 시험 244건을 통과했다. 요구 181개와 세부 조건 233개의 연결을 검사했고 문서 오류는 0건이었다.
- 전체 실행과 별도로 `local/devel`에 병행 통합된 채팅 변경도 `d59f43e9`에서 확인했다. 8개 모듈 중 시험이 있는 4개 모듈의 12건과 채팅 UI 빌드가 통과했다. 이 수치는 위 합계에 더하지 않았다.

전체 시험 중 [관리자 JAR 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/NowJsViteJarTest.java)에서 Windows 자식 프로세스 종료 직후 H2 파일을 다시 열면 기대한 5행 중 3행만 남는 현상도 발견했다. 이 시험의 파일 DB에만 `WRITE_DELAY=0`을 적용했다. 행 수, 취소 상태, 실제 파일 수에 대한 단언은 유지했고 단독 실행과 전체 재실행 모두 통과했다. 관리자와 품질 모듈의 Spotless 검사도 통과했다.

이번 수정은 품질 검사와 시험 환경, 문서에 한정했다. 서비스 코드와 운영 DB 설정은 그대로 유지했다. 원격 푸시와 배포는 하지 않았다.
