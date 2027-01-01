# now-msa

[플랫폼 1.0.0 릴리즈 노트](RELEASE_NOTES.md)

Java 25와 Spring Boot 4.1.2 기반의 공통 컴포넌트와 실행 앱을 제공한다. [개발자 가이드](docs/manual/now-gen.html)에서 실행 구성을 선택하면 포함되는 기능과 빌드 명령을 확인할 수 있다.

## 소스 찾기

[전체 설계도와 코드 위치](docs/design/architecture.md#source-layout) · [디렉터리별 Gradle ID](gradle/modules.json) · [화면과 데이터 검증](docs/review/checks.md)

| 경로 | 개발할 내용 |
|---|---|
| [platform](platform/) | 여러 앱이 공유하는 데이터·인증·트랜잭션·이벤트·캐시·웹 계약과 기본 구현 |
| [components](components/) | 로그인, 권한, 인사, 회사, 클라이언트, 파일, 콘텐츠, 기준정보 |
| [adapters](adapters/) | JPA·메시징·파일 업로드와 업무 간 연동 |
| [ui](ui/) | 화면 실행기, 카탈로그와 공통 화면 자원 |
| [solutions](solutions/README.md) | 실제 앱의 의존성 선택과 실행 |
| [tools](tools/) | 소스 생성, 아키텍처와 회귀 검사 |
| [docs](docs/guide/README.md) | 개발 지식과 업무별 구현·테스트 색인 |

## 시작할 앱 선택

저장소 루트에서 JDK 25와 Gradle Wrapper 9.1.0을 사용한다. Windows PowerShell에서는 `./gradlew`를 `.\gradlew.bat`으로 바꾼다.

| 필요한 기능 | 빌드 명령 | 실행과 검증 |
|---|---|---|
| DB 없는 인증·역할 확인 | `./gradlew :now-minimal:build` | [계정 설정과 접근 검사](solutions/README.md) |
| 인증과 CMS·파일 기반 자료실 | `./gradlew :now-content:build` | [등록·조회·동시 요청](solutions/README.md) |
| CMS를 제외한 인사·권한·파일 관리자 | `./gradlew :now-admin-mvc-server:minimalBootJar` | [최소 관리자 구성](tools/verification/minimal-server-consumer/README.md) |
| CMS 포함 관리자 | `./gradlew :now-admin-mvc-server:bootJar` | [설치와 실행](docs/guide/run.md) |

기존 관리자 앱은 `./gradlew :now-admin-mvc-server:bootRun`으로 시작한다. 기본 주소는 [localhost:8021/adm](http://localhost:8021/adm)이다.

## 개발할 때

- [솔루션 조립과 이전 방법](docs/design/architecture.md#solution-assembly)에서 업무별 계약과 구현, 저장소, API, 스타터의 역할을 확인한다.
- [구현 경로](docs/design/patterns.md)에서 변경할 위치를 찾고 [검증 기준](docs/review/checks.md)에 따라 테스트한다. `./gradlew checkComponents`로 모듈 의존 방향을 검사한다.
- [전체 위키](docs/guide/README.md) · [기여 절차](docs/guide/workflow.md) · [AI 작업 공간](aiworks/README.md)
