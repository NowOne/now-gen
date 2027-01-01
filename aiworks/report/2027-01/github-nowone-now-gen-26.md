# GitHub #26 · MFA 기본 연동 인터페이스

2027-01-01 · [NowOne/now-gen #26](https://github.com/NowOne/now-gen/issues/26) · [REQ-024 검증 근거](../../../docs/requirements/coverage.md#req-024) · local/task26 작업 트리(최초 시험 e7c0a7c, 통합 기준 94990b7)

## 2027-01-01 · 기존 계약으로 통합한 후속 수정

기존 [TwoFactorInterService](../../../adapters/integration/common/src/main/java/com/nowone/common/inter/TwoFactorInterService.java)만 사용한다. 자체 로그인과 업무 서비스는 CmmDTO.Holder를 전달하고, 관리자 앱은 같은 계약을 SecurityAuthenticationProvider에 주입한다. 필수 인증은 checkValue가 true인 경우에만 통과한다. 기본 모의 구현은 입력만으로 인증하지 않는다. 실제 제공자 연결과 실패 사유별 결과 타입은 없다.

local/devel 7532b8d 이후 작업 트리에서 common의 컴파일·실행·테스트 컴파일·테스트 실행 클래스패스 모두 Spring Security 의존성 0개를 확인했다. common 2건, security-impl 6건, common-impl 55건, 관리자 앱 21건이 통과했다. 로그인 설정과 인증 처리 코드는 94990b7의 단일 호출 경로와 같다.

## 최초 통합본 검증 기록 (7532b8d)

| 수락 조건 | 확인 결과 |
|---|---|
| 독립성 | OpenJDK 25에서 세 계약 소스를 java.base만 허용해 컴파일했다. jdeps 결과도 java.base다. login-support의 compileClasspath, runtimeClasspath, testCompileClasspath, testRuntimeClasspath에서 org.springframework.security 모듈은 모두 0개다. |
| 자체 호출과 업무 보호 | 최초 별도 계약 시험 3건 통과. 회사·사용자·작업 누락을 거부하고 실패·만료·미연결 시 시험용 프로필을 변경하지 않았다. |
| 선택 소비자 | security-impl 7건 통과. SecurityMfaTest에서 생성자 주입, 미요청, 명시적 성공, 실패·만료·미연결·응답 누락 차단, 기존 검증기 호출을 확인했다. |
| 기존 동작 | common-impl 55건과 관리자 앱의 CompanyLoginTest, AmAuthorizationWiringTest, AdminClientAdmissionTest 21건 통과. 변경 전 문자 배열만으로 통과했던 모의 구현의 거절 시험을 포함한다. |
| 문서와 형식 | 4개 모듈 Spotless, 검증표 회귀 8건, 문서 검사 통과. 후속 범위 유지, 실제 제공자 검증은 제외했다. |

## 후속 수정 재현 명령

```powershell
.\gradlew.bat :common:test :security-impl:test :common-impl:test :now-admin-mvc-server:test --tests "*CompanyLoginTest" --tests "*AmAuthorizationWiringTest" --tests "*AdminClientAdmissionTest"
.\gradlew.bat :common:dependencies
python -B -X utf8 tools/verification/acceptance.py
```

## 범위와 제약

실제 인증 제공자, 인증값 발급·검증, 역할별 강제 정책을 추가하지 않았다. 계약은 Java 기본 타입과 직접 호출을 사용하고 리플렉션이나 신규 런타임 의존성을 추가하지 않았다. GraalVM Native Image 도구가 없어 네이티브 빌드와 실행은 검증하지 않았다.
