# now-mvc-server · 관리자 서버

도메인 구현과 공통 웹 자원을 한 애플리케이션으로 조립한다.

[하위 프로젝트와 소스 경로](../../docs/now-gen/ref/now-mvc-server.md) · [설치와 실행](../../docs/now-gen/run.md) · [관리자 서버 구성](../../docs/now-gen/architecture.md)

[전체 모듈](../../docs/now-gen/ref/index.md) · [프로젝트 위키](../../docs/now-gen/README.md)

## HR 포함 최소 서버 실행

`minimalBootJar`는 HR, 계정·권한, 공통 구성으로 관리자 실행 JAR를 만든다. 기본 프로필은 로컬 H2 데모다.

```powershell
.\gradlew.bat :now-admin-mvc-server:minimalBootJar
java -jar solutions/admin/build/libs/now-admin-mvc-server-1.0.0-SNAPSHOT-minimal.jar --server.address=127.0.0.1
```

조립과 로그인·보호된 HR 조회, 화면에 필요한 스크립트 제공을 확인하려면 다음 명령을 사용한다. 검증 프로세스는 루프백 임의 포트와 메모리 H2에서 실행하고, 시험용 비밀번호를 생성해 사용한다.

```powershell
python -B tools/verification/check-hr-minimal-server.py solutions/admin/build/libs/now-admin-mvc-server-1.0.0-SNAPSHOT-minimal.jar
```

전체 관리자 배포에는 기존 `bootJar`를 사용한다.

독립 프로젝트에서 같은 HR 포함 최소 서버를 조립하는 방법은 [소비 빌드](../../tools/verification/minimal-server-consumer/README.md)를 참조한다.
