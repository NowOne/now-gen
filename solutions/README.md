# 독립 솔루션 실행과 확장

두 앱을 실행해 보면 동일한 접근 정책에 업무 기능을 선택해서 붙이는 방법을 확인할 수 있다. 저장소 루트에서 Java 25와 Gradle Wrapper를 사용한다. Spring Boot 버전은 [루트 빌드](../build.gradle)에서 관리한다.

| 목적 | 시작점 | 포함하는 기능 |
|---|---|---|
| 인증만 필요한 HTTP 앱 | [now-minimal](minimal/src/main/java/com/nowone/solutions/minimal/MinimalApplication.java) | 본인 확인, 편집자 전용 상태 조회. DB와 업무 모듈은 필요 없다. |
| 단일 회사의 자료실 API | [now-content](sample/src/main/java/com/nowone/solutions/content/ContentApplication.java) | 같은 인증 정책에 CMS 게시판과 파일 폴더의 생성·조회를 추가한다. |
| 조직·인사·파일·CMS가 있는 관리자 화면 | [기존 관리자 앱](../solutions/admin/build.gradle) | 회사별 격리와 기존 업무별 권한, GraphQL, 관리자 화면을 사용한다. |

`now-cm-access`는 앞의 두 앱에서 함께 쓰는 라이브러리다. 인사 계정이나 관리자 서버를 기동할 필요가 없다. 기존 관리자 앱의 HR 포함 최소 배포판은 별도 구성이다. [플랫폼 조립 원칙](../docs/design/architecture.md#solution-assembly)도 함께 참고한다.

## 1. 빌드와 HTTP 통합 시험

```sh
./gradlew :now-cm-access:build :now-minimal:build :now-content:build
```

테스트는 임시 계정과 임의 포트를 직접 준비한다. 빌드에 별도 계정 설정이 필요하지 않다. 계정 공급자 교체는 [SolutionAccountsTest](../platform/security/access/src/test/java/com/nowone/solutions/access/SolutionAccountsTest.java), 익명·독자·편집자 접근은 [MinimalApplicationTest](minimal/src/test/java/com/nowone/solutions/minimal/MinimalApplicationTest.java), 자료실 생성과 롤백은 [ContentApplicationTest](sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java)를 읽는다.

## 2. 직접 실행

기본 계정은 없다. 다음은 macOS 또는 Linux의 `htpasswd`로 편집자 비밀번호를 터미널에서 입력받아 해시만 설정하는 예다. 이 명령은 계정 파일을 만들지 않는다.

```sh
export SOLUTION_ACCESS_ACCOUNTS_0_USERNAME=editor
export SOLUTION_ACCESS_ACCOUNTS_0_ROLE=EDITOR
export SOLUTION_ACCESS_ACCOUNTS_0_PASSWORD="$(htpasswd -nBC 12 editor | cut -d: -f2)"
```

사용자 이름은 영문 소문자 또는 숫자로 시작하며 소문자·숫자·마침표·밑줄·하이픈을 20자까지 쓴다. 추가 계정은 번호를 1부터 이어서 지정한다. 조회만 허용할 때는 역할을 `READER`로 설정한다. 해시도 소스나 로그에 남기지 않는다.

같은 터미널에서 아래 명령 중 하나를 선택한다. 기본 주소는 `127.0.0.1:8080`이다. 앱을 바꿀 때는 실행 중인 앱을 종료하거나 실행 인수에 `--server.port=8081`을 추가한다.

```sh
java -jar solutions/minimal/build/libs/now-minimal-1.0.0-SNAPSHOT.jar
```

```sh
java -jar solutions/sample/build/libs/now-content-1.0.0-SNAPSHOT.jar --spring.profiles.active=demo
```

자료실의 `demo` 프로필은 프로세스마다 새 메모리 H2를 사용한다. 종료하면 자료가 사라진다. 기본 프로필은 `CONTENT_DATABASE_URL`과 준비된 CMS·파일 스키마를 요구하고 스키마 일치 여부를 검증한다. DB에 맞는 JDBC 드라이버는 [앱 빌드](sample/build.gradle)에 추가한다. 기본 JAR에는 H2 드라이버가 들어 있다. 단일 회사 전용 DB를 전제로 하며 여러 회사가 같은 DB를 공유하는 구성은 이 예제의 범위에 포함되지 않는다.

## 3. 요청과 결과

다른 터미널에서 실행한다. HTTP Basic 요청마다 `curl`이 비밀번호를 묻는다. 외부에 서비스할 때는 HTTPS를 사용한다.

```sh
base=http://127.0.0.1:8080
curl -i "$base/api/me"
curl -i --user editor "$base/api/manage/status"
```

첫 요청은 401, 두 번째는 200이다. 독자 계정으로 관리 상태를 조회하면 403을 받는다.

자료실 앱에서는 아래와 같이 본인 조회 응답의 세션 쿠키와 CSRF 헤더를 같은 사용자의 쓰기 요청에 돌려준다.

```sh
cookies=$(mktemp)
csrf=$(curl -sS --user editor --cookie-jar "$cookies" -D - -o /dev/null "$base/api/me" |
  awk 'tolower($1) == "x-csrf-token:" { sub(/\r$/, "", $2); print $2 }')
curl -i --user editor --cookie "$cookies" -H "X-CSRF-TOKEN: $csrf" \
  -H 'Content-Type: application/json' --data '{"name":"개발 자료"}' "$base/api/manage/spaces"
rm -f "$cookies"
unset csrf cookies
```

성공하면 201과 `Location` 헤더가 온다. 아래 경로의 `<oid>`를 응답에 담긴 값으로 바꾼다.

```sh
curl -i --user editor "$base/api/spaces/<oid>"
```

| 조건 | 결과 |
|---|---|
| 등록 후 편집자 또는 독자가 자료실 조회 | 200, `oid`·`name`·`folderOid` 반환 |
| 인증된 독자가 등록 시도 또는 CSRF 토큰 누락 | 403, 저장 없음 |
| 이름이 비어 있거나 250자를 초과 | 400, 저장 없음 |
| 같은 이름으로 두 요청이 동시에 등록 | 한 건은 201, 다른 한 건은 409. 게시판과 폴더 한 쌍만 남는다. |
| 기존 동명 폴더를 새 게시판에 연결하려는 경우 | 409, 게시판과 폴더 변경을 함께 롤백 |
| 자료실이 없거나 두 레코드의 상태·소유자가 맞지 않는 경우 | 404 |

## 4. 새 앱에 적용하는 방법

1. [최소 앱의 의존성](minimal/build.gradle)을 기준으로 Spring Boot 진입점에서 [SolutionAccess](../platform/security/access/src/main/java/com/nowone/solutions/access/SolutionAccess.java)를 가져온다. `/api/manage/**`는 편집자 전용이다. 별도 사용자 디렉터리가 있으면 앱에서 Spring Security의 `UserDetailsService` 빈을 제공한다. [기본 계정 구성](../platform/security/access/src/main/java/com/nowone/solutions/access/SolutionAccounts.java)은 해당 빈이 없을 때만 설정 계정을 사용한다.
2. [ContentComponents](sample/src/main/java/com/nowone/solutions/content/ContentComponents.java)에서 [@EnableCmsBoards](../components/content/api/src/main/java/com/nowone/cms/config/EnableCmsBoards.java)로 게시판을 선택한다. 앱은 now-cms-api만 컴파일하고 now-cms-application과 now-cms-persistence-jpa를 실행 시 연결한다. 게시판 서비스와 JPA 등록은 CMS가 맡는다. 선택된 서비스는 공통 ID 발급기와 Spring 이벤트 발행기를 사용한다.
3. [SpaceController](sample/src/main/java/com/nowone/solutions/content/SpaceController.java)는 입력과 인증 사용자를 전달한다. [SpaceService](sample/src/main/java/com/nowone/solutions/content/SpaceService.java)는 `CmsBoardService`와 `FlmFileFolderService` 계약만 호출한다. 자료실 전용 규칙인 게시판과 폴더의 OID 일치, 기존 폴더 재사용 금지도 여기서 처리한다. 두 저장이 한 트랜잭션 안에 있어 두 번째 저장이 거부되면 첫 번째 저장도 취소된다.
4. 업무 범위를 확장할 때 앱에서 필요한 계약과 검증을 추가한다. 이 예제는 게시판과 첨부 폴더를 묶는 자료실의 생성과 조회까지 제공한다. 파일 업로드·다운로드, 게시글 편집과 발행은 관리자 앱을 참고한다.

## 5. 플랫폼 소스 없이 별도 저장소에서 빌드하기

[플랫폼 검증용 Maven 저장소 만들기](../docs/design/architecture.md#solution-assembly)의 첫 발행 명령으로 임시 디렉터리를 준비하거나, 사용할 버전이 이미 올라간 사내 HTTPS 저장소를 지정한다. 아래는 macOS·Linux용 로컬 검증 예다. JDK 25와 원본의 Gradle Wrapper를 사용하고 업무 라이브러리는 복사한 프로젝트가 파일 저장소에서 받는다.

```sh
work=$(mktemp -d)
mkdir -p "$work/repo" "$work/app"
./gradlew -I tools/verification/minimal-server-consumer/staging.init.gradle \
  "-PconsumerVerificationRepository=$work/repo" publishAllPublicationsToConsumerVerificationRepository
cp solutions/*.gradle "$work/app/"
mkdir -p "$work/app/test-support"
cp -R tools/verification/http/build.gradle tools/verification/http/src "$work/app/test-support/"
for app in minimal sample; do
  mkdir -p "$work/app/$app"
  cp -R "solutions/$app/build.gradle" "solutions/$app/src" "$work/app/$app/"
done
./gradlew -p "$work/app" "-PplatformRepository=$work/repo" -PplatformVersion=1.0.0-SNAPSHOT build
```

복사 없이 원본에서 배포 좌표를 시험하려면 위의 파일 저장소를 준비한 뒤 `./gradlew -p solutions "-PplatformRepository=$work/repo" -PplatformVersion=1.0.0-SNAPSHOT build`로 실행한다. 이 경우 HTTP 시험 도구는 `tools/verification/http`에서 가져온다. 별도 저장소에서는 Gradle 9.1.0으로 마지막 명령을 실행한다. [설정](settings.gradle)은 `com.nowone`만 지정 저장소에서 받도록 제한한다. 원본에서는 [루트 빌드](../build.gradle)가 직접 프로젝트를 연결한다. [독립 빌드](build.gradle)의 `platformModule`은 독립 저장소에서 `now-platform`의 버전을 따른다. `test-support`는 두 앱의 HTTP 테스트에서만 사용하며 실행 JAR에는 포함하지 않는다. 인증이 필요한 저장소는 사용자 Gradle 설정의 `platformRepositoryUsername`과 `platformRepositoryPassword`를 사용한다.
