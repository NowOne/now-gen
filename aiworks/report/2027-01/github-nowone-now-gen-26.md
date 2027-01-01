# GitHub #26 · MFA 기본 연동 인터페이스

2027-01-01 · [NowOne/now-gen #26](https://github.com/NowOne/now-gen/issues/26) · [REQ-024 검증 근거](../../../docs/requirements/coverage.md#req-024) · local/task26 작업 트리(최초 시험 e7c0a7c, 통합 기준 94990b7)

## 사용 방법

실행 앱은 [MfaInterService](../../../platform/security/login-support/src/main/java/com/nowone/common/inter/MfaInterService.java)를 생성자로 주입한다. 호출자가 추가 인증이 필요하다고 판단한 경우 확인된 회사·사용자 OID와 작업명을 MfaRequest로 전달한다. 제공자가 없는 독립 구성은 MfaInterService.UNAVAILABLE을 사용한다. 필수 인증은 MfaResult.SUCCESS일 때만 진행한다.

관리자 앱은 선택 빈을 기존 SecurityAuthenticationProvider에 주입한다. 추가 인증 미요청 시 기존 로그인 흐름을 유지한다. 새 빈을 등록하지 않은 기존 구성은 TwoFactorInterService 호출 경로를 유지하며 기본 모의 구현은 입력만으로 성공을 반환하지 않는다. 새 빈의 실패 결과는 기존 검증기로 재시도하지 않는다.

## 검증 결과

| 수락 조건 | 확인 결과 |
|---|---|
| 독립성 | OpenJDK 25에서 세 계약 소스를 java.base만 허용해 컴파일했다. jdeps 결과도 java.base다. login-support의 compileClasspath, runtimeClasspath, testCompileClasspath, testRuntimeClasspath에서 org.springframework.security 모듈은 모두 0개다. |
| 자체 호출과 업무 보호 | MfaInterServiceTest 3건 통과. 회사·사용자·작업 누락을 거부하고 실패·만료·미연결 시 시험용 프로필을 변경하지 않았다. |
| 선택 소비자 | security-impl 7건 통과. SecurityMfaTest에서 생성자 주입, 미요청, 명시적 성공, 실패·만료·미연결·응답 누락 차단, 기존 검증기 호출을 확인했다. |
| 기존 동작 | common-impl 55건과 관리자 앱의 CompanyLoginTest, AmAuthorizationWiringTest, AdminClientAdmissionTest 21건 통과. 변경 전 문자 배열만으로 통과했던 모의 구현의 거절 시험을 포함한다. |
| 문서와 형식 | 4개 모듈 Spotless, 검증표 회귀 8건, 문서 검사 통과. 후속 범위 유지, 실제 제공자 검증은 제외했다. |

## 재현 명령

```powershell
.\gradlew.bat :login-support:test :security-impl:test :common-impl:test :now-admin-mvc-server:test --tests "*CompanyLoginTest" --tests "*AmAuthorizationWiringTest" --tests "*AdminClientAdmissionTest"
.\gradlew.bat :login-support:dependencies
python -B -X utf8 tools/verification/acceptance.py
```

## 범위와 제약

실제 인증 제공자, 인증값 발급·검증, 역할별 강제 정책을 추가하지 않았다. 계약은 Java 기본 타입과 직접 호출을 사용하고 리플렉션이나 신규 런타임 의존성을 추가하지 않았다. GraalVM Native Image 도구가 없어 네이티브 빌드와 실행은 검증하지 않았다.
