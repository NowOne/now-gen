---
type: Guide
title: "개발 환경에서 실행하기"
description: "개발 환경의 JDK와 Gradle 준비부터 구성별 빌드 및 테스트 실행 명령까지 안내한다."
tags: [개발환경, Gradle, 실행]
---
# 01 · 개발 환경에서 실행하기

[목차](contents.md) · [macOS와 Windows에서 PostgreSQL 준비와 데이터 이동](local-deploy.md) · [빌드 입력과 문서 정리](../design/transition.md)

## 준비와 첫 검증

루트에서 PowerShell을 사용한다. [공통 빌드](../../build.gradle)가 Java 25 도구 체인, UTF-8, Spring Boot 4.1.2, JUnit Platform, Spotless를 설정한다. [Wrapper](../../gradle/wrapper/gradle-wrapper.properties)는 Gradle 9.1.0이다. Gradle을 전역 설치할 필요가 없다. 색인과 검증 도구는 Python 3.11 표준 라이브러리와 Git을 사용한다.

```powershell
git status -sb
java -version
.\gradlew.bat --version
python -X utf8 -B docs/tools/atlas.py
python -X utf8 -B docs/tools/prove.py
.\gradlew.bat :now-ct-application:test --tests 'com.nowone.ct.service.impl.DefaultCtClientServiceTest'
```

첫 실행에는 Wrapper와 의존성 다운로드가 필요할 수 있다. 사내 저장소·프록시 설정은 해당 환경을 따른다. `--offline`은 필요한 의존성이 모두 있을 때 사용한다. `prove.py` 기본 실행은 기준표와 소스 연결만 확인한다. 실제 회귀는 `--run`으로 선택한다.

## Eclipse와 Spring Tools에서 프로젝트 열기

`File → Import → Gradle → Existing Gradle Project`에서 [settings.gradle](../../settings.gradle)이 있는 `now-msa` 루트를 선택한다. Gradle Wrapper와 JDK 25를 사용한다. 전체 프로젝트를 개발할 때는 `solutions`나 업무별 폴더를 각각 가져오지 않는다.

### 모듈 이동 후 동기화 오류 복구

`Missing Gradle project configuration file` 또는 `Cannot remove nature`와 함께 `.project is out of sync`가 표시되면 오류가 난 **하위 프로젝트**의 `Properties → Resource → Location`을 [모듈 등록부](../../gradle/modules.json)와 비교한다. 예를 들어 `common`의 현재 위치는 [adapters/integration/common](../../adapters/integration/common/build.gradle)이다.

- 위치가 맞으면 해당 하위 프로젝트에서 `Refresh`를 실행한 뒤 루트 `now-msa`에서 `Gradle → Refresh Gradle Project`를 실행한다.
- `common`이 `now-inter/common`처럼 이전 위치에 등록되어 있으면 아래 순서로 **같은 워크스페이스에서** 해당 프로젝트를 다시 연결한다.

1. 편집 중인 파일을 저장한다. 여러 모듈이 이동했다면 Eclipse를 종료하고 워크스페이스의 `.metadata`를 백업한 뒤 같은 워크스페이스를 연다.
2. 프로젝트 탐색기에서 **이전 경로를 가리키는 프로젝트만** 선택한다. `Delete` 대화상자에서 **Delete project contents on disk를 선택하지 않은 상태**로 워크스페이스 등록만 해제한다. 루트 `now-msa`와 이미 올바른 경로로 연결된 프로젝트는 유지한다.
3. `now-msa`에서 `Refresh` 후 `Gradle → Refresh Gradle Project`를 실행한다. 루트 자체가 등록되지 않았다면 위의 Gradle 가져오기 절차를 사용한다.
4. `common`의 위치가 `adapters/integration/common`인지 확인하고 `Problems`에서 동기화 오류가 사라졌는지 확인한다.

Buildship이 관리하는 `.settings`는 Git에 포함하지 않는다. 루트와 하위 프로젝트는 연결 경로가 다르므로 루트 설정 파일을 하위 폴더에 복사하지 않는다.

## 독립 실행 앱

[인증과 자료실 예제](../../solutions/README.md)는 관리자 서버 없이 실행한다. `.\gradlew.bat :now-minimal:build :now-content:build`로 두 앱의 HTTP 테스트와 패키징을 실행한다. 편집자 계정과 자료실 DB는 직접 실행할 때 설정한다.

## 독립 채팅과 시험 호스트

기존 DB에서는 업그레이드 전에 각 회사 스키마의 `now_chat_message`에 NULL을 허용하는 `sent_at BIGINT` 열을 추가한다. 신규 메시지는 서버 시각을 Unix 밀리초로 기록한다. 이전 기록은 시각을 추정하지 않는다.

채팅 호스트의 `now.chat.brand=teal`로 청록색을 지정할 수 있다. 생략하거나 잘못 지정하면 기본 보라색을 사용한다. 밝기 설정은 브라우저의 출처·앱 경로·회사·사용자별로 유지하며 기본은 시스템 설정이다.

답장·전달·반응을 적용할 때는 각 회사 스키마에 [채팅 DBML](../../database/dbml/chat.dbml)의 `reply_to`, `forwarded_from` 열과 `now_chat_reaction` 테이블도 먼저 반영한다. 답장에는 원문 키만 저장하고 열람 범위 안에서 요약을 다시 조회한다. 전달은 일반 텍스트와 본인이 업로드한 파일만 허용한다. 카드는 원래 방에서만 처리한다.

[독립 앱](../../solutions/chat/build.gradle)은 `/chat/`, [시험 호스트](../../solutions/chat-host/build.gradle)는 `/desk/`에서 같은 채팅 화면과 스타터를 사용한다. 각 앱에서 공통 계정 설정 `solution.access.accounts`에 username, BCrypt password와 role을 제공하고 `now.chat.companies[PUBLIC]=a,b`처럼 해당 회사의 직원 ID를 설정한다. 회사 키는 DB 스키마와 대소문자가 일치해야 한다. 기본 H2 파일의 PUBLIC 이외에는 [채팅 테이블](../../database/dbml/chat.dbml)과 제약을 해당 스키마에도 먼저 준비한다. 운영 계정과 암호를 소스에 넣지 않는다.

[채팅 React 진입점](../../ui/runtime/chat/main.tsx)은 관리자와 Node.js·pnpm 버전 및 잠금 파일을 공유한다. `./gradlew :now-chat-ui:jar`는 `buildNowJsChat`에서 채팅 전용 TypeScript 검사와 Vite 빌드를 실행하고 상대 경로의 HTML·JS·CSS를 `ui/chat/build/libs/now-chat-ui-*.jar`에 넣는다. 관리자 WebJar와 Node.js는 채팅 실행 시 필요하지 않다.

화면 개발 중에는 로컬 앱을 기동하고 저장소 루트에서 `pnpm --dir ui/runtime dev:chat`을 실행한다. 기본 연동 주소는 `http://127.0.0.1:8080/chat/`이다. 다른 포트나 경로는 실행 전에 `CHAT_DEV_URL`에 로컬 앱의 전체 주소를 지정한다. 같은 브라우저에서 해당 앱에 로그인한 뒤 Vite가 표시하는 하위 경로를 연다. 채팅 API와 WebSocket은 이 앱으로 전달된다.

저장소 루트에서 두 JAR을 빌드한 뒤 [공통 브라우저 시험](../../tools/verification/test/chat.cjs)을 실행한다. Chrome과 UI 잠금 파일의 playwright-core가 필요하다. 시험은 임시 파일 DB와 전용 계정, 로컬 임의 포트를 쓴다.

```powershell
.\gradlew.bat :now-chat:bootJar :now-chat-host:bootJar
$env:NODE_PATH = (Resolve-Path ui/runtime/node_modules).Path
node tools/verification/test/chat.cjs
```

### 선택 연동

기존 DB에는 회사별로 [참여자의 세 순번 컬럼과 첨부 테이블](../../database/dbml/chat.dbml)을 추가한다. 기존 참여자에 대해서는 read_seq, visible_after, joined_change의 초깃값이 모두 0이다. 업무 호스트는 `now.chat.hr=true`에서 조직을 조회한다. 공지 게시 결재에는 결재 테이블과 now_desk_notice_draft를 준비하고 `now.chat.approval.company`와 `now.chat.approval.reviewer`에 회사와 결재자 OID를 지정한다.

두 서버는 회사별로 같은 DB를 보도록 구성하고 각 서버에 `now.chat.cluster=true`를 설정한다. 현재 연결은 2초 간격으로 저장소의 방 변경 순번을 확인한다. 기본 로그인 세션은 서버 로컬이므로 동일 세션의 HTTP·WebSocket 요청을 같은 인스턴스로 라우팅한다. 인스턴스 전환 시 다시 인증하고 푸시도 재등록한다.

브라우저 푸시는 HTTPS에서만 운영한다. 서버 비밀 설정에 `now.chat.push.private-key`(P-256 PKCS#8 DER의 Base64), `now.chat.push.public-key`(비압축 공개 키의 패딩 없는 Base64url), `now.chat.push.contact`(mailto 주소)를 함께 지정한다. 키는 로그나 저장소에 남기지 않는다. [VAPID](https://www.rfc-editor.org/rfc/rfc8292.html)와 [Web Push](https://www.rfc-editor.org/rfc/rfc8030.html)를 사용한다. FCM, Mozilla, Apple의 지정된 HTTPS 호스트만 허용한다. 발신자와 본문 없이 전송하고 서비스 워커가 세션·참여 및 미확인 상태를 재검사한 후 일반 문구를 표시한다. 로그아웃과 만료로 해당 세션의 등록이 무효가 된다.

실기기 시험은 별도 시험 계정 두 개와 모바일 브라우저로 수행한다. 알림 받기를 켜고 백그라운드에서 다른 계정으로 발송한다. 잠금 화면의 일반 문구와 클릭 후 해당 방 진입을 확인한다. 기기 구독 갱신, 알림 해제, 로그아웃, 퇴장 후 차단과 다른 회사에서의 차단을 대조한다. 기기·OS·브라우저·제공자별로 전송 응답과 실수신 시각을 분리해서 기록한다. `p100`은 두 JVM과 시험용 제공자를 사용하므로 실기기 전달 증거에 포함하지 않는다.

### PostgreSQL 채팅 부하와 복구

두 앱에는 PostgreSQL JDBC 드라이버가 포함된다. 기본 DB는 H2다. PostgreSQL의 회사 스키마 이름은 설정의 대소문자와 일치시킨다. 메시지 본문은 `text`를 사용한다. 기존 PostgreSQL에서 `body`가 대형 객체의 `oid`인 경우 배포 전 백업과 별도 변환, 한글 검색 및 행 수 대조가 필요하다. OID 숫자를 문자로 바꾸는 것만으로 본문이 복원되지 않는다.

아래 채팅 인수 시험 환경에서 Docker와 `postgres:17.12-bookworm` 이미지를 준비하고 `node tools/verification/test/chat.cjs p111`을 실행한다. 이 명령은 임의 이름과 암호로 루프백에 임시 DB를 만들고 시험 후 해당 컨테이너를 종료한다. 외부 DB를 지정하지 않는다. 단일 앱 실행 후 업무 호스트를 추가한다. 동시 접속 2명·4명이 동일 방 또는 각자 다른 방에서 4회씩 6개 요청을 보내는 고정 작업량 시험이다. 실제 시간은 단계마다 측정한다. `result`와 `operations`는 순서대로 요청 수, 초당 요청, p50·p95·p99 밀리초다. `peak`는 100ms 간격 표본의 최대 연결·활성·잠금 대기 연결 수다. 짧은 대기는 놓칠 수 있다. 이 회귀 한계는 운영 SLA가 아니다.

### 채팅 인수 시험

기본 앱 두 개에는 시험용 클래스가 없다. 계측용 `probeJar`만 로컬 시험에서 별도 실행한다. `swap`은 이 시험 JVM을 커밋 직후 종료하고 같은 임시 DB로 재시작한다. 다른 브라우저나 서버를 종료하지 않는다. 저장 지연은 H2 WRITE_DELAY=0으로 설정한다.

```powershell
.\gradlew.bat :now-chat:bootJar :now-chat-host:bootJar :now-chat-host:probeJar
python -B tools/verification/check-chat-artifacts.py
$env:NODE_PATH = (Resolve-Path ui/runtime/node_modules).Path
foreach ($mode in 'hosts','ui','swap','history','cards','security','extension','trio','p94','p95','p96','p97','p98','searchBench','p99','p100') {
    node tools/verification/test/chat.cjs $mode
    if ($LASTEXITCODE) { throw $mode }
}
.\gradlew.bat :now-chat-application:test :now-chat-starter:test :now-chat-persistence-jpa:test
.\gradlew.bat checkArchitectureLayout checkComponents :now-quality:qualityArchitecture "-Pdomain=all"
```

| 모드 | 확인하는 조건 |
|---|---|
| hosts | S11 · 두 앱의 로그인, 대화, 실패와 재시도, 복구, 카드와 재방문 |
| ui | 두 앱에서 방 선택 순서, 목록 자동 갱신, 첫 조회 복구와 취소, 새로고침 후 동일 요청 재전송, 과거 기록과 카드 응답의 동시 도착 |
| swap | S12 · 기본과 교체 전달로 S01~S07 반복. 기본만 볼 때는 writes와 recovery를 각각 실행한다. |
| history | S14 · 10만 건의 양방향 구간과 브라우저 위치 |
| cards | S08 · 응답 실패와 충돌, 과거 원문의 동기화 |
| security | S09·S10 · 회사 전환, 직접 접근 거절과 구독 만료 |
| extension | S13 · 카드 처리기와 표시 정의 설치·제거 |
| trio | S15 · 세 참여자의 송수신과 비참여자 거절 |

## UI와 서버

[Gradle의 UI 태스크](../../ui/components/nowjs-vite.gradle)는 Node 24.24.0, pnpm 12.30.1을 준비한다. 독립 개발은 [JS 프로젝트](../../ui/runtime/package.json)에서 같은 버전과 잠금 파일을 사용한다.

```powershell
Push-Location ui/runtime
try {
    pnpm install --frozen-lockfile
    pnpm run typecheck
    pnpm run catalog:check
    pnpm run test
} finally { Pop-Location }
```

UI만 보려면 해당 디렉터리에서 `pnpm run dev`를 사용한다. 인증과 데이터 검증에는 서버 연결이 필요하다. `processResources → minifyJS → buildNowJsAdmin`이 UI 번들을 연결한다. 이 경로는 일부 Java 테스트에서 생략되므로 UI 변경 시 별도로 확인한다.

[서버 설정](../../solutions/admin/src/main/resources/application.yml)의 기본 `test` 그룹은 `test-db`와 `http-upload`를 함께 켠다. 기본 포트 8021, 관리자 `/adm`, GraphQL `/graphql`, 개발 도구 `/gpiq`다. 실제 접속 경로는 환경 오버라이드와 접근 정책을 확인한다.

**테스트 전 주의** · `test-db`는 메모리 H2, `ddl-auto=create`와 초기 SQL을 사용한다. 외부 설정이 공유 DB를 가리키면 기동하지 않는다. 로컬 테스트 페이지도 기본 사용자 디렉터리와 분리한다.

```powershell
.\gradlew.bat :now-admin-mvc-server:bootRun '--args=--server.address=127.0.0.1 --now.a2ui.directory=build/local-a2ui'
```

기동 로그에서 활성 프로필, 실제 포트, 스키마 매핑 보고서와 SQL 초기화 오류를 확인한다. 서버를 종료하면 메모리 DB는 사라진다. 파일에 저장한 화면은 별도다. 이 기동 예시는 이번 문서 검증에서 실행하지 않았다.

## 배포 단위

[서버 빌드](../../solutions/admin/build.gradle)에서 패키지별 구성을 확인한다.

| 목적 | Gradle 태스크 | 확인할 결과 |
|---|---|---|
| 전체 관리자 | `:now-admin-mvc-server:bootJar` | 실행 JAR의 의존 모듈, CMS 런타임, 정적 번들 |
| HR 포함 최소 서버 | `:now-admin-mvc-server:minimalBootJar` | minimal 분류자, 기본 스타터 7개와 각 업무 스키마, 선택형 알림 스타터 포함, CMS 스타터·스키마·설정·초기 데이터 제외 |
| 최소 의존성 | `:now-admin-mvc-server:minimalServerProjectDependencies` | 최소 런타임의 실제 프로젝트 목록 |
| 포맷 검사 | `:now-hr-application:spotlessCheck` | 해당 모듈 위반 목록. 자동 수정은 코드 변경으로 취급 |

산출물은 서버 모듈의 `build/libs`에서 확인한다. 배포 전 동일 설정의 분리 환경에서 로그인, 권한 거절, 핵심 조회, 저장 후 재조회, 롤백을 확인한다. 운영 주소·키·데이터베이스 설정은 저장소의 개발 기본값으로 결정할 수 없다.

### 같은 버전으로 소스와 파일 Maven 비교

저장소 루트에서 JDK 25로 다음 명령을 실행한다. 버전은 검증용이며 매번 새 임시 폴더를 사용한다. 실제 사내 저장소로 전송하지 않는다. [소비자 설정](../../tools/verification/minimal-server-consumer/settings.gradle)은 플랫폼 소스와 저장소 중 하나만 받는다.

```sh
work=$(mktemp -d)
version=0.9.0-verify.1
consumer="$PWD/tools/verification/minimal-server-consumer"
mkdir -p "$work/source" "$work/maven" "$work/repo"
for dir in source maven; do
  cp "$consumer/build.gradle" "$consumer/settings.gradle" "$work/$dir/"
done
./gradlew -I "$consumer/staging.init.gradle" \
  "-PconsumerVerificationRepository=$work/repo" "-PconsumerVerificationVersion=$version" \
  publishAllPublicationsToConsumerVerificationRepository
./gradlew -p "$work/source" -I "$consumer/staging.init.gradle" \
  "-PconsumerVerificationRepository=$work/repo" "-PconsumerVerificationVersion=$version" \
  "-PplatformCheckout=$PWD" "-PplatformVersion=$version" bootJar
./gradlew -p "$work/maven" "-PplatformRepository=$work/repo" "-PplatformVersion=$version" bootJar
cmp "$work/source/build/reports/platform-runtime.txt" "$work/maven/build/reports/platform-runtime.txt"
for dir in source maven; do
  python -B tools/verification/check-hr-minimal-server.py "$work/$dir/build/libs/now-msa-minimal-consumer.jar"
done
```

각 단계가 성공해야 다음으로 진행한다. `cmp`는 플랫폼 의존 좌표의 차이를 찾는다. 생성한 두 JAR은 별도 프로세스에서 로그인과 HR 접근, 로그아웃과 퇴직 후 접속 차단을 시험한다. [독립 솔루션 빌드](../../solutions/README.md)에도 같은 파일 저장소와 버전을 지정할 수 있다.

### 독립 콘텐츠 앱의 H2 설치와 복구

기본 앱은 `CONTENT_DATABASE_URL`의 스키마를 검증한다. 새로 만든 **빈 H2 파일**에만 최초 기동 인수로 `--spring.sql.init.mode=always --spring.sql.init.schema-locations=classpath:db/h2/V001__content.sql,classpath:db/h2/V002__staff_board.sql,classpath:db/h2/V003__staff_comment.sql`을 추가한다. [초기 스크립트](../../solutions/sample/src/main/resources/db/h2/V001__content.sql), [게시판 열 추가](../../solutions/sample/src/main/resources/db/h2/V002__staff_board.sql), [댓글 테이블 추가](../../solutions/sample/src/main/resources/db/h2/V003__staff_comment.sql)가 끝나면 `content_schema_history`에 버전 1·2·3과 실행 시각이 남는다. 재기동 때는 두 인수를 빼고 `ddl-auto=validate`를 유지한다. 기존 데이터의 업그레이드나 다른 DB로의 이관에는 이 스크립트를 사용하지 않는다.

```sh
python -B tools/verification/check-solution-runtime.py "$candidate" --recover --trace --previous "$previous"
```

`candidate`와 `previous`는 각각 새 JAR과 이전 JAR의 경로다. 격리된 새 H2에서 입력과 충돌 응답의 요청 ID를 확인하고 프로세스 종료 후 복사한 DB를 다른 경로에서 이전 버전으로 연다. 로그인·권한 검사와 기존 자료 재조회까지 통과해야 복구 성공이다.

## 독립 앱 Native Image와 복구 시험

[선택 빌드](../../gradle/native.gradle)는 지정한 앱 하나에만 Spring AOT를 적용한다. 일반 JAR 빌드에는 GraalVM이 필요 없다. 아래는 macOS ARM64에서 GraalVM Community JDK 25, C 도구 체인, Python 3.12와 `htpasswd`를 사용한 명령이다. `GRAALVM_HOME`은 `bin/native-image`가 있는 JDK 홈으로 지정한다.

```sh
./gradlew -PnativeApp=now-minimal :now-minimal:nativeCompile
python -B tools/verification/check-solution-runtime.py solutions/minimal/build/native/now-minimal
./gradlew -PnativeApp=now-content :now-content:nativeCompile
python -B tools/verification/check-solution-runtime.py --recover --trace solutions/sample/build/native/now-content
```

독립 최소 앱은 `nativeHints`에서 로그인과 역할별 접근을 확인한다. 콘텐츠 앱은 같은 태스크에서 임시 계정과 파일 H2를 사용해 AOT JVM의 생성·조회·충돌·복구 경로를 실제로 실행한다. GraalVM 에이전트가 수집한 접근 정보는 모듈의 `build/native/metadata`에 둔다. 런타임 바이트코드 생성용 서비스는 포함하지 않는다. 새 JDBC 공급자나 저장 경로가 추가되면 해당 경로를 시험에 포함하고 필요할 때 `-PnativeMetadata=디렉터리`로 추가 정보를 제공한다. 실행 파일과 같은 폴더에 생성된 공유 라이브러리를 함께 유지한다.

[복구 시험](../../tools/verification/check-solution-runtime.py)은 실행 파일 대신 JAR도 받는다. 생성·중복 저장의 응답과 로그에서 `X-Request-ID`와 `requestId`를 대조하고 프로세스를 정상 종료한 뒤 새 경로로 DB를 복제한다. 새 프로세스는 스키마 검증 모드에서 기존 자료를 재조회한다. 이전 후보를 지정하려면 새 JAR의 실행 명령에 `--recover --trace --previous 이전파일`을 붙인다. 외부 DB와 기존 계정은 사용하지 않는다. 실서비스에서는 DB별 백업 절차와 이행 이력을 먼저 확인해야 한다.

관리자 Native Image는 1.0 이후에 다시 검토한다. 현재 관리자 실행과 검증에는 위의 JVM 경로를 사용한다. 환경별 결과는 [아키텍처 가이드](../design/architecture.md)를 참조한다.
