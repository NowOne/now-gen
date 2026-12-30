# #201 기존 PBKDF2 인코더 정리 — 구현계획서 v4

> 2026-12-06 · GitHub `NowOne/now-msa#201` · `m2` · `local/task201` · `HIGH` · **Interactive**
>
> [수행계획 v5](task_m2_201_v5.md)의 방향은 승인됐다. 현재 문서는 구현 승인 대기 상태다. 소스 수정, 로컬 커밋, 통합은 승인되지 않았다.

## 1. 시작 기준과 허용 범위

- 기준은 작업 브랜치 `c9b624665`다. 추적 파일 내용이 1차 통합점 `2f7a327d3`과 같고, 기존 PW-01 혼합 읽기 구현은 현재 트리에 없다. 이 후속 작업은 별도 브랜치 전환 없이 보존된 Worktree에서 진행한다.
- 운영 코드: `now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/impl/PBKDF2PasswordEncoder.java`만 수정한다.
- 테스트: `now-cm/now-cm-passwd/src/test/java/com/nowone/cm/passwd/PasswordEncoderTest.java`에만 추가한다. 새 Java 파일을 만들지 않는다.
- 문서와 로컬 상태: 이 수행·구현계획, `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/working/2026_12/task_m2_201_stage1_v3.md`~`task_m2_201_stage3_v3.md`, `aiworks/report/2026_12/task_m2_201_report_v3.md`, 커밋 대상이 아닌 Workflow 상태 파일.
- 상위 인코더, 인터페이스, 기본 인코더 Bean, KDF 저장·이관 경로, 의존성 및 저장 형식은 변경하지 않는다. 범위 밖 파일 수정 필요 시 중단하고 먼저 승인받는다.

## 2. Stage 1 — 보호된 알고리즘 조회값 보정

1. 기존 테스트 클래스 안의 전용 하위 클래스로 상속된 `getAlgorithm()`을 확인할 수 있게 한다. 기본 생성자의 `PBKDF2WithHmacSHA512`와 사용자 지정 `PBKDF2WithHmacSHA256`의 조회값을 각각 검증한다. 실제 계정·비밀번호는 사용하지 않는다.
2. `PBKDF2PasswordEncoder.getAlgorithm()`을 `protected`로 재정의하고, 현재 실제 키 유도에 사용되는 생성자 검증 후의 `algorithm` 필드를 그대로 반환한다. 기존 필드의 타입·가시성, 생성자, 해시 계산에서 참조하는 필드는 그대로 둔다. 서브클래스가 조회 메서드를 재정의하더라도 그 값으로 기존 키 유도 동작을 바꾸지 않는다.
3. `:now-cm:now-cm-passwd:test --tests com.nowone.cm.passwd.PasswordEncoderTest`와 `:now-cm:now-cm-passwd:spotlessJavaCheck`를 오프라인으로 확인한다. 고정 해시 및 기존 검증 회귀도 같은 테스트 클래스에서 함께 실행한다. 단계를 보고하고 다음 단계 승인을 받는다.

## 3. Stage 2 — PBKDF2 Javadoc 보강

- 클래스와 생성자: 기본 파라미터(600,000회·256비트·PBKDF2-HMAC-SHA512), 지원 알고리즘, 8비트 배수의 키 길이, 양의 반복 횟수 및 설정 검증 예외를 기록한다.
- `encode`·`matches`의 두 오버로드: salt 없는 `encode`의 예외와 salt 없는 `matches`의 `false`를 구분한다. salt는 비어 있지 않은 Base64URL이며 일반 단회 해시의 평문 접두사 salt와 다른 계약임을 설명한다. 저장 해시의 패딩 없는 정규 Base64URL 출력, 입력·저장값 불일치의 `false`, 암호 서비스 오류 전파를 기술한다.
- `getAlgorithm()`, salt 디코딩·결과 변환 및 입력 보존 훅: 역할과 호출자 책임을 명시한다. `CharBuffer`는 논리 범위만 읽고 위치·한계·내용을 보존하며 호출자가 원본 소거를 관리한다. 인코더가 지우는 것은 소유한 임시 배열임을 밝힌다. 기존 동작이나 salt 허용 범위를 문서화하면서 새 제약을 추가하지 않는다.
- 대상 모듈 `javadoc`과 포맷 검사를 실행한다. `build/docs/javadoc/com/nowone/cm/passwd/impl/PBKDF2PasswordEncoder.html`에서 새 설명이 생성되었는지 확인한다. 모듈에 이미 있던 문서 경고가 나오면 새 오류와 구분하고 다른 파일을 고치지 않는다. 단계를 보고하고 다음 단계 승인을 받는다.

## 4. Stage 3 — 최종 검증과 범위 대조

- 최초 소스 변경 전에 `.\gradlew.bat :now-cm:now-cm-passwd:build :now-cm:now-cm-passwd:javadoc --dry-run --offline --console=plain`으로 대상 그래프를 확인한다. 생성기, 소스 쓰기 또는 다른 모듈 테스트가 나오면 그대로 실행하지 않는다.
- 마지막 단계에서 `.\gradlew.bat :now-cm:now-cm-passwd:build :now-cm:now-cm-passwd:javadoc --rerun-tasks --offline --console=plain`을 실행한다. 기준점의 기존 모듈 테스트 37개와 신규 회귀가 실제 실행되어 실패·오류가 없는지 JUnit XML을 확인한다. 단계별 실행 명령, 종료 코드, 생성된 Javadoc 및 회귀 근거를 남긴다.
- 소스가 정착한 상태에서 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`로 Worktree 그래프를 갱신한다. HTML은 생성하지 않고 산출물은 커밋하지 않는다. Git diff로 운영 코드·테스트 범위와 기존 기본 SHA-512 + salt의 미변경을 확인한다.
- 각 단계의 로컬 커밋은 승인된 범위에서만 한다. Stage별 승인과 최종 승인, 통합·push·이슈 종료는 서로 대체하지 않는다. 이번 문서 단계에는 빌드·테스트·Graphify 갱신을 실행하지 않았다.
