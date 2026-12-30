# HR 포함 최소 서버의 독립 소비 빌드

이 Gradle 프로젝트를 플랫폼 체크아웃 밖에 복사해 실행한다. Gradle 9.1.0과 JDK 25를 사용한다. Spring Boot 의존 버전은 실행 JAR 플러그인의 BOM에 맞춘다. now-msa 플랫폼의 소비 좌표는 `com.nowone:now-admin-mvc-server-minimal` 하나이며, 필수 HR 모듈은 런타임 의존성으로 함께 해결된다.

## 사설 Maven에 있는 지정 버전으로 빌드

```powershell
$gradleHome = Join-Path $env:TEMP ("now-msa-consumer-home-" + [Guid]::NewGuid())
gradle --gradle-user-home $gradleHome bootJar `
  -PplatformVersion=1.0.0-SNAPSHOT `
  "-PplatformRepository=$env:NOW_MSA_MAVEN_URL"
```

`NOW_MSA_MAVEN_URL`에는 해당 버전을 제공하는 승인된 사설 Maven 주소를 지정한다. 인증이 필요하면 Gradle 프로젝트 속성 `platformRepositoryUsername`과 `platformRepositoryPassword`를 안전한 환경 설정으로 공급한다. 소비 프로젝트는 `com.nowone`을 지정 저장소에서만 찾고, 공개 의존성을 Maven Central에서 찾는다. 배포 저장소에는 HTTPS를 사용한다. 승인된 HTTP 시험 저장소를 확인할 때만 `-PallowInsecurePlatformRepository=true`를 추가한다.

오류 메시지에는 조회한 버전과 누락된 모듈 좌표가 표시된다. 빌드가 성공하면 `build/reports/platform-runtime.txt`에서 해결한 플랫폼 구성 전체를 확인한다. `1.0.0-SNAPSHOT`은 현재 플랫폼 버전이다. 시점 간 동일한 게시물을 다시 써야 하는 배포에는 사설 저장소의 불변 릴리스 버전을 지정한다.

```powershell
java -jar build/libs/now-msa-minimal-consumer.jar --server.address=127.0.0.1
```

별도로 실행 JAR 검증이 필요하면 플랫폼의 [HTTP 검증 스크립트](../check-hr-minimal-server.py)에 만들어진 JAR의 경로를 넘긴다. 검증 프로세스가 임의 포트와 메모리 H2를 쓰고, 기존 HR 연결 기본 계정으로 로그인한 뒤 보호된 HR 조회를 실행한다.

## CMS를 추가한 서버로 빌드

같은 소비 프로젝트의 `bootJar` 명령에 `-PwithCms=true`를 추가한다. 로컬 소스와 Maven에서 모두 사용할 수 있다. 기본 구성에서는 CMS가 없어야 하며, 확장 구성에서는 CMS 스타터와 서비스·저장소·GraphQL 컨트롤러가 함께 있어야 빌드가 통과한다. [HTTP 검증 스크립트](../check-hr-minimal-server.py)에는 확장 JAR 경로 뒤에 `--edition admin`을 붙인다.

아래의 `stageMinimumServer`는 최소판 의존성만 제공한다. CMS까지 시험할 때는 [전체 검증용 저장소 구성](../../../docs/now-gen/architecture.md#solution-assembly)에 따라 모든 모듈을 같은 파일 저장소에 준비한다. 오프라인 빌드는 외부 라이브러리에 한해 로컬 Maven 캐시도 사용한다.

## 같은 버전의 로컬 소스로 빌드

```powershell
gradle bootJar -PplatformVersion=1.0.0-SNAPSHOT "-PplatformCheckout=$env:NOW_MSA_SOURCE"
```

`NOW_MSA_SOURCE`에 해당 버전의 플랫폼 체크아웃을 지정한다. 이 경우 Gradle 복합 빌드로 같은 최소 서버 구성을 선택한다. 소비 프로젝트의 소스와 설정은 그대로 사용한다.

## 격리 저장소에 게시해 재현

플랫폼 체크아웃에서 수행한다. 검증용 init 스크립트는 파일 Maven 저장소에서만 게시를 허용한다.

```powershell
$run = Join-Path $env:TEMP ("now-msa-consumer-" + [Guid]::NewGuid())
$repository = Join-Path $run 'maven'
$inventory = Join-Path $run 'platform-projects.txt'
New-Item -ItemType Directory -Path $repository | Out-Null
.\gradlew.bat -q :now-admin-mvc-server:minimalServerProjectDependencies |
  Set-Content $inventory
.\gradlew.bat -I tools/verification/minimal-server-consumer/staging.init.gradle stageMinimumServer `
  "-PconsumerVerificationRepository=$repository" "-PconsumerVerificationProjects=$inventory"
```

격리 저장소 경로를 `-PplatformRepository`로 지정하고, 새 Gradle 홈에서 위 독립 빌드를 실행한다.
