---
type: Guide
title: "macOS와 Windows에서 로컬 배포 준비하기"
description: "두 PC에 같은 PostgreSQL 환경을 만들고 개발 데이터를 옮기는 방법과 관리자 앱의 실DB 배포 조건을 정리한다."
tags: [로컬배포, PostgreSQL, Docker, macOS, Windows]
---
# macOS와 Windows에서 로컬 배포 준비하기

[실행과 패키징](run.md) · [Compose 예시](examples/postgres/compose.yaml) · [출시 기준](../requirements/release.md)

**처음 사용하는 PC에서는 1~3절을 한 번씩 진행한다.** 같은 소스로 개발할 때는 각 PC의 DB를 독립적으로 쓴다. 이전 PC에서 입력한 자료가 필요할 때만 4절을 따른다. Git으로 소스를 맞춰도 DB와 첨부 파일은 동기화되지 않는다.

| 목적 | 현재 범위 |
|---|---|
| 관리자 화면과 업무 기능 확인 | [기존 실행 절차](run.md#ui와-서버)로 메모리 H2에서 실행한다. 종료하면 DB 내용은 사라진다. |
| 실제 DB 환경 준비 | 이 문서의 Compose 예시로 PostgreSQL만 기동한다. 아래에서 만드는 두 DB는 처음에는 비어 있다. |
| 관리자 JAR과 PostgreSQL 연동 | `local-db` 프로필로 연결하며, 기동하려면 Hibernate 검증을 통과하는 스키마가 필요하다. 기본 `test` 프로필은 메모리 H2를 사용한다. |

## 1. 두 PC의 개발 도구 맞추기

| 항목 | macOS | Windows |
|---|---|---|
| 셸과 소스 경로 예시 | zsh, `~/src/now-gen` | PowerShell, `C:\src\now-gen` |
| Docker | [Docker Desktop for Mac](https://docs.docker.com/desktop/setup/install/mac-install/)에서 Apple Silicon 또는 Intel 선택 | [Docker Desktop for Windows](https://docs.docker.com/desktop/setup/install/windows-install/)에서 WSL 2 기반 Linux 컨테이너 사용 |
| 빌드 | Git, OpenJDK 25, `./gradlew --version` | Git, OpenJDK 25, `.\gradlew.bat --version` |
| DB 작업 폴더 | `$HOME/now-gen-db` | `$HOME\now-gen-db` |

두 PC에 같은 저장소를 체크아웃하고 Docker Desktop을 시작한다. Windows 명령은 PowerShell 기준이다. 한 PC에서 Windows와 WSL의 작업 경로를 섞지 않는다. 저장소 루트에서 다음 명령을 한 줄씩 실행한다.

```sh
git status -sb
git rev-parse HEAD
java -version
docker version
docker compose version
```

두 PC의 커밋 ID와 미커밋 변경을 대조한다. Java와 위 표의 Gradle Wrapper가 JDK 25를 가리키고 Docker는 Client와 Server가 모두 표시되어야 한다. Compose v2 이상을 사용한다. Gradle 캐시와 빌드 결과는 각 PC에서 새로 만든다.

관리자 실행 JAR을 확인하려면 저장소 루트에서 macOS는 `./gradlew :now-admin-mvc-server:bootJar`, Windows는 `.\gradlew.bat :now-admin-mvc-server:bootJar`를 실행한다. 첫 빌드에는 의존성과 UI 도구를 내려받을 네트워크가 필요하다. DB만 준비할 때는 생략한다.

## 2. PostgreSQL 기동

저장소 루트에서 [Compose 예시](examples/postgres/compose.yaml)를 저장소 밖의 새 폴더에 복사한다. 이미 환경을 만들었다면 복사를 생략하고 해당 폴더로 이동한다. 두 PC 모두 같은 예시 파일을 사용한다. 기존 설치를 갱신할 때는 복사본과 저장소의 이미지 버전, 포트와 볼륨 이름을 비교한다.

**macOS · zsh**

```sh
mkdir -p "$HOME/now-gen-db"
cp -n docs/guide/examples/postgres/compose.yaml "$HOME/now-gen-db/compose.yaml"
cd "$HOME/now-gen-db"
```

**Windows · PowerShell**

```powershell
$DbDir = Join-Path $HOME 'now-gen-db'
New-Item -ItemType Directory -Path $DbDir -Force | Out-Null
if (!(Test-Path "$DbDir\compose.yaml")) {
    Copy-Item .\docs\guide\examples\postgres\compose.yaml -Destination $DbDir
}
Set-Location $DbDir
```

작업 폴더에 UTF-8 텍스트 파일 `.env`를 만든다. Windows에서 확장자가 `.txt`로 붙지 않았는지 확인한다. 첫 줄의 등호 뒤에 비밀번호 관리자로 만든 PC별 임의의 긴 영숫자 값을 넣는다. 빈 값이면 설정 검사가 실패한다. 파일을 Git에 추가하거나 다른 PC에 복사하지 않는다.

```dotenv
NOW_PG_PASSWORD=
NOW_PG_PORT=5432
```

이후 4절까지의 Docker 명령은 두 셸에서 동일하다. **DB 작업 폴더**에서 실행한다. 각 명령이 성공한 뒤 다음으로 넘어간다.

```sh
docker compose config --quiet
docker compose pull db
docker compose up -d db
docker compose ps
```

`db`가 `healthy`가 되면 다음 절로 이동한다. 예시는 [PostgreSQL 공식 이미지](https://github.com/docker-library/docs/blob/master/postgres/README.md)의 17.12 Bookworm 버전, UTF-8, C 로캘, UTC와 이름 있는 볼륨 `now-gen-pg_pgdata`를 사용한다. 두 PC에서 이미지 버전을 함께 관리한다. 운영 대상이 정해지면 해당 DB 버전과 정렬 규칙으로도 검사한다.

## 3. 개발용과 배포 시험용 DB 분리

**새 볼륨에서 최초 한 번만** 실행한다. 첫 명령이 묻는 `now_dev` 비밀번호는 관리자용 `NOW_PG_PASSWORD`와 다르게 설정한다. 이 계정은 로컬 시험 DB 소유자다. 운영 계정으로 사용하지 않는다.

```sh
docker compose exec db createuser -U postgres --pwprompt --no-superuser --no-createdb --no-createrole now_dev
docker compose exec db createdb -U postgres -O now_dev now_local
docker compose exec db createdb -U postgres -O now_dev now_deploy
docker compose exec db psql -h 127.0.0.1 -U now_dev -W -d now_local -c "SELECT current_database(), current_user, current_setting('server_version'), current_setting('TimeZone')"
```

마지막 명령에 `now_dev` 비밀번호를 입력한다. 결과가 `now_local`, `now_dev`, 17.12 계열, `UTC`인지 확인한다. DBeaver를 사용한다면 호스트 `127.0.0.1`, 포트 `NOW_PG_PORT`의 값, 사용자 `now_dev`로 아래 두 연결을 만든다.

| 연결 | 용도 | PC에서 접속할 JDBC 주소(기본 포트) |
|---|---|---|
| now_local | IDE 개발과 디버깅 | `jdbc:postgresql://127.0.0.1:5432/now_local` |
| now_deploy | 배포본 설치와 재기동 검증 | `jdbc:postgresql://127.0.0.1:5432/now_deploy` |

평소 종료는 `docker compose stop db`, 다음 기동은 `docker compose up -d db`를 사용한다. 다시 `healthy`가 되면 두 연결을 재확인한다. **`docker compose down -v`는 DB 볼륨까지 지우므로 실행하지 않는다.**

## 4. PC를 바꿀 때 작업 데이터 이어받기

이 절은 한 PC에서만 쓰고 다른 PC가 이어받는 경우에 사용한다. 양쪽에서 변경한 DB가 자동으로 병합되지는 않는다. 소스 커밋, DB 이름, 스키마 버전과 확인할 대표 레코드 ID를 함께 적는다. 첨부 파일이 있으면 같은 시점의 파일도 별도로 보관한다.

**보내는 PC**에서 앱과 다른 쓰기 작업을 멈추고 DB는 켜 둔다. 예시의 `now_local`을 실제 작업 DB로 바꾸고 `handoff_01`은 매번 새 이름을 쓴다. 덤프는 [pg_dump](https://www.postgresql.org/docs/17/app-pgdump.html)로 컨테이너 안에서 만든 뒤 파일로 복사한다. 이 방식은 PowerShell의 바이너리 출력 변환을 피한다.

```sh
docker compose exec db pg_dump -U postgres -d now_local -Fc -f /tmp/handoff_01.dump
docker compose cp db:/tmp/handoff_01.dump ./handoff_01.dump
```

신뢰할 수 있는 경로로 덤프만 받는 PC의 DB 작업 폴더에 전달한다. 운영 데이터와 비밀번호는 옮기지 않는다. macOS는 `shasum -a 256 ./handoff_01.dump`, Windows는 `Get-FileHash .\handoff_01.dump -Algorithm SHA256`으로 양쪽 파일의 해시가 같은지 확인한다.

**받는 PC**에서 3절까지 준비한 뒤 [pg_restore](https://www.postgresql.org/docs/17/app-pgrestore.html)로 새 DB에 복원한다. 아래 예시는 소유자를 `now_dev`로 통일하며 원본 권한은 복제하지 않는다. 여러 역할이나 별도 확장을 쓰는 DB는 먼저 해당 구성을 확인한다.

```sh
docker compose cp ./handoff_01.dump db:/tmp/handoff_01.dump
docker compose exec db createdb -U postgres -O now_dev -T template0 now_restore_01
docker compose exec db pg_restore -U postgres --role=now_dev --no-owner --no-privileges --single-transaction -d now_restore_01 /tmp/handoff_01.dump
docker compose exec db psql -U now_dev -d now_restore_01 -c "SELECT current_database(), current_user"
```

`createdb`가 실패하면 복원을 중단한다. 기존 DB와 이름이 겹치면 새 이름을 정한다. DBeaver에서 원본과 복원본의 업무 테이블 건수와 대표 ID를 대조한 뒤 작업 연결을 `now_restore_01`로 바꾼다. 다음에 반대로 옮길 때는 이 DB가 덤프 원본이다. Docker 볼륨 자체를 PC 간에 복사하지 않는다.

## 5. 관리자 앱의 실제 배포 시험 계획

[기본 설정](../../solutions/admin/src/main/resources/application.yml)의 `test`는 `test-db`를 켠다. `test-db`는 테이블을 다시 만드는 `ddl-auto=create`와 H2 초기 SQL을 사용한다. **보존할 DB의 접속 정보는 `local-db`에만 지정한다.** 아래 표는 PostgreSQL 배포 검증의 단계다.

| 단계 | 구성 | 확인할 결과 |
|---|---|---|
| 1. 단일 서버 | OpenJDK 25, 관리자 실행 JAR, PostgreSQL 단일 스키마 | 로그인, HR 조회·저장, 권한 거절, 재기동 후 재조회 |
| 2. 배포 재현 | Compose에 앱과 Nginx 추가, 로컬 도메인과 HTTPS 구성 | Playwright로 로그인부터 파일 업로드·재조회까지 확인하고 백업 복원 시험 |
| 3. 회사 분리 | 회사별 스키마와 연결 풀 | 같은 ID로 A사와 B사를 번갈아 조회해 타사 자료 노출과 연결 반환 후 스키마 잔류 검사 |
| 4. 분산 시험 | 앱 2개와 필요 시 Redis | 서버 전환 시 세션, 캐시 무효화와 동시 갱신 검사 |
| 5. 성능 측정 | k6, Prometheus, Grafana | 데이터 건수와 동시 사용자 수를 고정하고 p95, 처리량, 오류율 비교 |

첫 단계에서 다음 항목을 준비한다.

1. 관리자 실행 JAR에는 PostgreSQL JDBC 드라이버가 포함된다. `local-db`는 [QueryDSL](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/QueryDslConfig.java)의 PostgreSQL 방언을 선택한다. [DB별 SQL 로딩 설정](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CommonSettingConfig.java)과 캐시 갱신 등 실제 업무 쿼리는 별도로 검증한다.
2. `--spring.profiles.active=local-db`로 [프로필](../../solutions/admin/src/main/resources/application.yml)을 선택한다. 기본 접속은 `jdbc:postgresql://127.0.0.1:5432/now_deploy`, 사용자 `now_dev`다. `NOW_DEV_PASSWORD` 환경 변수에 3절에서 설정한 `now_dev` 비밀번호를 넣는다. 포트를 바꿨거나 `now_local`을 사용한다면 `NOW_LOCAL_DB_URL`에 전체 JDBC 주소를 지정한다. `NOW_LOCAL_DB_USER`와 `NOW_LOCAL_EXTERNAL_CONFIG`로 사용자와 외부 설정 파일 위치를 바꿀 수 있다.
3. 빈 DB의 초기 스키마는 [DBML 기반 PostgreSQL DDL](../../database/postgres/schema.sql)로 준비한다. SQL 조회를 시험할 때는 빈 스키마에 [해온물류 합성 데이터](../../database/postgres/local-test-data.sql)를 `psql -X -v ON_ERROR_STOP=1 --single-transaction -f local-test-data.sql`로 한 번 적재한다. 이 데이터에는 로그인에 사용할 자격 증명이 없다. Flyway 연결과 앱 기동에 필요한 초기 데이터는 별도로 준비한다. Hibernate는 `ddl-auto=validate`, Spring SQL 초기화는 `spring.sql.init.mode=never`로 두고 빈 DB 설치와 두 번째 기동을 각각 검사한다.
4. [관리자 JAR](run.md#배포-단위)을 빌드해 로컬에서 먼저 시험한다. 기존 기본 포트는 8021, 관리자 경로는 `/adm`이다. 이후 앱을 같은 Compose 네트워크로 옮기면 DB 주소는 `jdbc:postgresql://db:5432/now_deploy`를 쓴다. 컨테이너의 `127.0.0.1`은 해당 컨테이너 자신을 가리킨다.

이전 `schema.sql`로 만든 로컬 DB에는 [스키마 보정 SQL](../../database/postgres/align-local-db-schema.sql)을 먼저 적용한다. 기존 데이터는 유지하며 인증 코드의 수정 감사 열과 회사 그룹의 깊이 타입을 JPA 매핑에 맞춘다. 새 DB에는 최신 `schema.sql`만 적용하면 된다.

## 문제 해결

| 증상 | 확인할 항목 |
|---|---|
| Docker Server가 보이지 않음 | Docker Desktop 기동과 `docker context show` 결과를 확인한다. 로컬 엔진을 사용한다. |
| 5432 포트 충돌 | 해당 PC의 `.env`에서 `NOW_PG_PORT=15432`로 변경하고 2절의 기동 명령을 다시 실행한다. PC 연결 포트도 바꾼다. |
| 비밀번호 변경이 반영되지 않음 | 공식 이미지의 초기 설정은 빈 볼륨에서 적용된다. 기존 볼륨의 계정과 최초 비밀번호를 확인한다. |
| DB 준비 실패 | `docker compose logs --tail 80 db`로 첫 오류를 확인한다. 기존 볼륨을 유지한다. |
| DB는 정상이나 관리자 데이터가 없음 | 3절은 빈 DB 두 개를 만든다. 현재 관리자 기본 실행은 H2를 사용한다. 5절의 연동 상태를 확인한다. |
