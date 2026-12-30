# #201 구현계획서 v2 — 모듈 복구와 인코더 계약

> [1차 수행계획 v2](task_m2_201_v2.md) 기준 · Batch Stage 1~3 · 실행 미승인

## 1. 단계별 변경

1. **런타임 복구:** `now-cm-passwd/build.gradle`의 SLF4J API 의존성을 소비 런타임에 전이시키는 `implementation`으로 바꾼다. 버전 변경, provider 번들, 루트·암호 모듈 Gradle 변경은 하지 않는다. 기존 테스트가 실제 실행되는지 확인한다.
2. **회귀 기준 확보:** `PasswordEncoderTest.java`에서 출력 위주의 시험을 assertion으로 바꾼다. 합성 입력의 결정적인 SHA-512/PBKDF2 정상값, 오답 거부, 팩토리의 기본 등록·방어 복사·복수 등록의 미정의 키 거부를 고정한다. 새 계약의 수정 전 실패 테스트는 다음 단계 변경과 같이 넣어 이 단계 종료 시 성공 상태를 유지한다.
3. **인코더 계약 보정:** 두 인코더에서 `CharBuffer`의 `position..limit`만 사용하고 커서를 변경하지 않는다. 일반 인코더는 기존 쓰기 가능 버퍼의 소거 의도를 논리 범위 안에서만 유지하며 읽기 전용 버퍼와 PBKDF2 입력은 호출자가 소거를 관리한다. 임시 배열은 인코더가 정리한다. HEX만 대소문자를 정규화하고 Base64 계열은 정확 비교한다. PBKDF2는 정규 저장 표현을 비교할 때 `MessageDigest.isEqual`을 사용한다. 미지원 알고리즘·형식과 유효하지 않은 KDF 수치는 생성 시 거부하고, 검증 입력의 누락·형식 오류는 거부 결과로 일관되게 처리한다. 기존 공개 시그니처·지원되는 정상 형식·레거시 기본 정책은 유지하고, salt·버퍼 소유권·오류 계약은 인터페이스에 문서화한다.

## 2. 검증

- 안전 확인: `.\gradlew.bat :now-cm:now-cm-passwd:build --dry-run --offline --console=plain`을 실행했다(종료 0). 대상 모듈의 테스트와 포맷 검사, 공통·암호 모듈 컴파일/JAR만 확인됐으며 생성기·다른 모듈 테스트는 실행 목록에 없었다. dry-run은 테스트 성공 근거가 아니다.
- 실행 승인 후 수정 전 `.\gradlew.bat :now-cm:now-cm-passwd:build --rerun-tasks --offline --console=plain`으로 기준선을 확인한다. XML에서 평가의 기존 2개 SLF4J 초기화 실패와 일치하는지 확인하고 그 외 실패는 조사 후 중단한다. 같은 명령을 각 Stage 종료에 사용하며 종료 0과 테스트 건수·실패 0의 XML을 요구한다.
- Stage 1에서는 `.\gradlew.bat :now-cm:now-cm-passwd:dependencyInsight --dependency slf4j-api --configuration runtimeClasspath --offline --console=plain`으로 실제 runtime 구성을 확인한다. 해당 런타임 JAR와 모듈 main 클래스로 별도 JVM을 띄워 synthetic 입력만 인코딩하고 초기화 성공 여부만 기록한다. JVM에 테스트 프레임워크·로깅 provider를 추가하지 않는다.
- Stage 3에서는 full/wrap/slice/read-only/direct 버퍼의 논리 결과, 커서와 범위 밖 데이터, 지원 출력 형식, 잘못된 저장값 및 설정, 기존 정상 해시와 PBKDF2 값을 각각 assertion으로 검증한다. 평가의 기준값은 합성 값만 사용한다.
- 각 단계에서 허용 파일 대조, 보고서와 커밋 확인을 거친다. 소스 변경 후 Graphify는 Worktree 내부에서 HTML 없이 갱신하며 커밋에는 포함하지 않는다. 검증 실패·범위/예산 초과·미결 설계·외부 연동·파괴적 조작·사용자 변경 충돌은 `BLOCKED`로 처리한다. 미완료 단계는 커밋하지 않는다.
