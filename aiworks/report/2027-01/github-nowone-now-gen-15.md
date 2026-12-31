# 같은 CMS로 기업 홈페이지와 사내 포털 조립

[GitHub #15](https://github.com/NowOne/now-gen/issues/15) · [REQ-040.16](../../../docs/requirements/cms-v110.md) · REQ-008·088~089·178~180 · 2027-01-01

**두 소비 프로젝트의 독립 조립과 로컬 회귀 시험을 통과했다. [REQ-180 출시 판정](../../../docs/requirements/release.md#cms-release-evidence)은 보류한다.** 운영 배포·이전 버전 복구, 실제 사용자·기기 접근성 시험이 남아 있다. [#14 부하 시험](github-nowone-now-gen-14.md)의 동시 조회 목표도 미달했다.

## 구성과 검증

- 기준은 `4c3318e`에서 시작한 `local/task15`와 [#11 설치 후보](github-nowone-now-gen-11.md)다. 로컬 파일 Maven의 `1.0.0-verify.11`만 사용했다. [체크섬 대조](cms15/hashes.json)에서 A의 실행 파일 전체 SHA-256이 #11과 일치했다. B는 [문서 접근 정책](../../../tools/verification/minimal-server-consumer/portal/com/nowone/portal/PortalAccess.java)만 추가했고 두 앱의 중첩 JAR 203개가 모두 동일했다. 이 중 플랫폼 모듈은 77개다. `git diff 4c3318e -- components platform solutions/admin/src/main` 변경은 0건이다. A와 B의 차이를 위해 수정해야 했던 공통 모듈은 없다.
- **홈페이지 A** — [운영자 시험](cms15/editor.json)에서 작성 권한이 있는 운영자가 즉시 게시했다. 익명 방문자가 공지와 공개 파일을 확인했고 게시 중단한 뉴스는 404였다. 별도 검토자가 공식 페이지를 반려한 후 수정본을 승인했다. 최초 승인 이후 수정 검토 중에는 기존 공개본이 유지됐다.
- **포털 B** — A를 정지하고 파일 H2와 업로드를 함께 복사했다. 같은 경로와 CMS가 [승인한 문서](cms15/official15.json)를 사용했다. `now.portal.reader-board=reader15`를 주입하고 포털 전용 MVC 인터셉터에서 회사, 현재 직원 접근권과 부서 게시판 유형을 확인한다. 공개 정책과 저장소는 공통 구현을 그대로 쓴다. 시험 DB 준비와 인사 변경만 시험 코드에서 SQL로 수행했다.
- [포털 역할별 결과](cms15/portal15.json)에서 개발팀은 홈·목록·검색·상세·대표 이미지·본문 이미지·PDF·썸네일 모두 200이었다. [승인 문서](cms15/portal-approved.png)의 원본 파일 3개는 A와 해시가 일치했다. 영업팀·익명·소속이 회수된 작성자는 8개 모두 403이었다. 같은 세션의 부서 게시판 목록·글·댓글은 403, 첨부는 404였고 다른 개발팀 직원은 계속 접근했다. 전보 뒤에도 자유게시판 접근이 유지됐다. [직원 시험](../../../tools/verification/test/portal15.cjs)에서 기존 화면으로 글·댓글·답글 작성과 수정을 확인했다.
- 처음에 B의 관리자 트리에서 신규 자유게시판을 찾지 못해 시간 초과가 발생했다. 최종 조립 시험은 설정된 게시판 세 곳을 준비해 직원 사용과 회수를 검증했다. B의 관리자 화면을 통한 게시판 신규 등록은 미확인이다.
- **B 이후 회귀** — [A 복구 결과](cms15/restore.json)에서 원래 공지 주소와 파일을 재확인했다. 새 공지 게시 직후 200, 중단 직후 404였다. [최소판](cms15/minimal.txt)은 72개 플랫폼 모듈이며 CMS·AI·Redis·브로커 없이 로그인, 권한 있는 HR 조회와 선택 메뉴 제외를 확인했다. 별도 [텍스트 시험](../../../tools/verification/minimal-server-consumer/text-test.gradle)은 A의 배포 라이브러리에서 파일 모듈을 제외했다. 첨부 요청 거부 후 텍스트 한 건 저장·조회가 성공했다. 이 결과는 CMS 서비스 시험이다.
- [A 권한과 추적](cms15/home.txt) 및 최소판에서 동일 역할의 개별 거부 우선, HR 화면 정보와 직접 API 차단, 휴직·복직 후 별도 잠금 유지와 퇴직 후 두 세션·재로그인 차단을 검증했다. 로컬 Tomcat 접근 로그와 403 요청 ID를 대조했다. 운영 장애 추적이나 이기종 복구는 수행하지 않았다.

## 출시 근거 대조

[기존 출시 검증표](../../../docs/requirements/release.md)와 [전체 조건 색인](../../../docs/requirements/coverage.md)을 참조했다. 기존 시험은 이번 고정 후보로 재실행한 범위와 구분한다.

| 조건 | 근거 | 미확인 범위 |
|---|---|---|
| AC-01 | 이번 최소판 72개 좌표와 설치·로그인·HR·메뉴 검사 | 운영 패키지 저장소 |
| AC-02 | 기존 생성·재생성 거부 시험 | 이번 후보에서 생성기 미실행 |
| AC-03 | [#13](github-nowone-now-gen-13.md) 타사 세션과 [#14](github-nowone-now-gen-14.md) 다중 스키마 | 운영 연결 풀과 분산 캐시 |
| AC-04 | 이번 A·최소판 거부 및 잠금, B의 직원 접근 회수 | 운영 권한 전체 매핑 |
| AC-05 | 기존 Client별 진입 경로·권한 검사 | 고정 후보 전체 Client 조합 |
| AC-06 | 기존 설정·감사 이력과 마스킹 시험 | 운영 외부 수신처 |
| AC-07 | 기존 CRUD 및 [#12](github-nowone-now-gen-12.md) 편집·오류 시험 | 실기기·화면 읽기·참여자 |
| AC-08 | [#11](github-nowone-now-gen-11.md)과 A의 공개본 분리, [#13](github-nowone-now-gen-13.md) 복원·중복 방지 | 운영 배포본 |
| AC-09 | B 직접 다운로드 회수와 [#13](github-nowone-now-gen-13.md) 파일 롤백 | 이번 후보의 알림 재전송 전 범위 |
| AC-10 | [#11](github-nowone-now-gen-11.md) 초안, [#13](github-nowone-now-gen-13.md) 두 탭 충돌 | 재인증 조합 전체 |
| AC-11 | 기존 회사별 프로필·연락처 시험 | 실제 외부 발송, 동일 후보 재검증 |
| AC-12 | 이번 별도 소비 프로젝트, 403 요청 추적과 동일 후보 백업 복구 | 실제 운영 설치·DB 이관·이전 버전 복귀 |

## 조립 재현

Windows, JDK 25.0.1, Gradle 9.1.0, Spring Boot 4.1.2, Chrome에서 실행했다. 저장소 루트에서 [#11 준비 단계](github-nowone-now-gen-11.md)의 `$repo`와 후보 경로 `$candidate`를 지정한다. 체크아웃 밖의 빈 디렉터리 `$base`에서 세 프로젝트를 분리한다.

```powershell
$src = 'tools/verification/minimal-server-consumer'
foreach ($edition in @('A','B','minimal')) {
    $app = (New-Item -ItemType Directory (Join-Path $base $edition)).FullName
    Copy-Item "$src/build.gradle","$src/settings.gradle" -Destination $app
    if ($edition -eq 'B') { Copy-Item "$src/portal" $app -Recurse }
    $cms = $edition -ne 'minimal'
    $portal = $edition -eq 'B'
    .\gradlew.bat --offline -p $app "-PplatformRepository=$repo" '-PplatformVersion=1.0.0-verify.11' "-PwithCms=$cms" "-Pportal=$portal" bootJar
}
python -B tools/verification/check-cms-assembly.py $candidate $base
$env:NOW_CMS_JAR = "$base/A/build/libs/now-msa-minimal-consumer.jar"
$env:NOW_PORTAL_JAR = "$base/B/build/libs/now-msa-minimal-consumer.jar"
$env:NOW_CMS_ASSEMBLY = 'true'
$env:CHROME_PATH = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
$env:NODE_PATH = (Resolve-Path ui/runtime/node_modules).Path
.\gradlew.bat --offline :now-admin-mvc-server:test --rerun --tests '*CmsInstallAcceptanceTest.assembly'
python -B tools/verification/check-hr-minimal-server.py $env:NOW_CMS_JAR --edition admin --access-regression
python -B tools/verification/check-hr-minimal-server.py "$base/minimal/build/libs/now-msa-minimal-consumer.jar" --access-regression
```

파일 없는 시험은 별도 빈 프로젝트로 두 Gradle 파일을 다시 복사하고 build.gradle 끝에 text-test.gradle을 추가한다. 기존 CmsContentTransactionIntegrationTest.java를 해당 프로젝트 src/test/java에 그대로 복사하고 같은 저장소·버전 옵션에 `"-Pcandidate=$env:NOW_CMS_JAR" test --tests "*CmsContentTransactionIntegrationTest.savesWithoutAttachmentModule"`을 지정한다.
