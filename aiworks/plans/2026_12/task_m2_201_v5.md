# #201 후속 수행계획서 v5 — 기존 PBKDF2 인코더 내부 계약과 Javadoc

> 2026-12-06 · GitHub `NowOne/now-msa#201` · `m2` (V1.0.0) · 담당자 `NowOne` · `local/task201` · `HIGH` · Interactive 제안
>
> 이번 승인 범위는 수행계획서 작성까지다. 이전 Batch 승인이나 되돌린 PW-01 구현을 재사용하지 않는다.

## 1. 확인한 문제와 목표

`PBKDF2PasswordEncoder`는 하위 클래스의 `algorithm` 필드를 키 유도에 사용한다(`:11,36,82`). 그러나 상위 클래스에서 물려받은 `getAlgorithm()`은 상위 `algorithm` 필드를 반환하며, PBKDF2 생성자가 상위를 초기화할 때 이 필드에는 SHA-512가 들어간다(`AbstractPasswordEncoder.java:37–39,104–106`). 따라서 **키 유도 결과가 틀린 것은 아니지만**, 보호된 알고리즘 조회 결과와 실제 사용 알고리즘이 다르다. 저장소 안에서 해당 보호 메서드를 쓰는 별도 소비자는 확인하지 못했다.

기존 PBKDF2 구현의 설정 조회를 실제 동작과 일치시키고, 이미 존재하는 메서드의 사용 계약을 한국어 Javadoc으로 설명한다.

## 2. 변경할 범위와 제외 사항

- `PBKDF2PasswordEncoder`에 보호된 `getAlgorithm()` 재정의를 넣어 생성 시 검증된 PBKDF2 이름을 반환한다. 기존 필드·생성자·보호 메서드 시그니처와 키 유도 경로는 유지한다. 상위 클래스나 범용 인코더는 변경하지 않는다.
- 클래스·생성자·공개 오버로드의 Javadoc에 기본/지원 알고리즘, 비트 단위 키 길이, 반복 횟수, 비어 있지 않은 Base64URL salt, 패딩 없는 Base64URL 저장 출력, salt가 없을 때의 예외 또는 `false`, 예상하지 못한 암호 서비스 예외 전파를 명시한다. `CharBuffer`의 논리 범위와 커서·내용 보존, 임시 복사본과 호출자 입력의 소거 책임도 설명한다. 문서화 과정에서 허용 형식이나 오류 처리를 새로 제한하지 않는다.
- **새 Java 파일을 추가하지 않는다.** 기존 테스트 파일에만 회귀를 추가한다. `CryptoConfig`, `DefaultPasswordInterService`, 기본 SHA-512 + salt, DB·저장 포맷, 운영 설정은 변경하지 않는다. 신규 KDF 저장 활성화와 기존 해시 이관은 계속 보류한다.

## 3. 단계 개요

| 단계 | 작업 | 완료 증거 |
|---|---|---|
| 1 | 보호된 알고리즘 조회값 보정과 회귀 테스트 | 기존 테스트 파일에서 기본 SHA-512 계열 PBKDF2 설정과 사용자 지정 SHA-256 계열 PBKDF2 설정의 조회값 확인. 기존 고정 해시 회귀 유지 |
| 2 | Javadoc 보강 | 변경 메서드·클래스 설명과 구현의 일치 검토. 안전한 태스크 그래프 확인 뒤 대상 모듈 Javadoc 생성 |
| 3 | 두 변경의 최종 검증 및 결과 기록 | 대상 모듈 빌드·포맷·JUnit XML 및 Graphify 결과, 승인 범위 밖 변경 없음 |

## 4. 예상 영향과 검증

| 역할 | 파일 |
|---|---|
| 운영 코드 | `now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/impl/PBKDF2PasswordEncoder.java` |
| 회귀 테스트 | `now-cm/now-cm-passwd/src/test/java/com/nowone/cm/passwd/PasswordEncoderTest.java` |

- 구현계획 승인 뒤 `.\gradlew.bat :now-cm:now-cm-passwd:build :now-cm:now-cm-passwd:javadoc --dry-run --offline --console=plain`으로 생성기나 다른 모듈 테스트가 없는지 확인한다. 안전성이 확인된 명령만 실행한다.
- 기존 `PasswordEncoderTest`에서 로컬 테스트용 하위 클래스로 보호된 조회 결과를 확인한다. 고정 해시와 기존 정상·오류·버퍼 계약 테스트를 함께 재실행한다. 모듈의 `build`·`javadoc` 결과와 JUnit XML로 판정한다. 변경과 무관한 Javadoc 오류는 별도 기록하고 허용 범위 밖으로 고치지 않는다.
- 소스 변경 후에는 저장소 기준대로 HTML 없이 Graphify를 갱신한다. 개발·검증에는 합성 데이터만 사용한다. 현재 문서 단계에서는 빌드나 테스트를 실행하지 않았다.

## 5. 승인 게이트

공통 암호 모듈 변경이므로 수행계획과 구현계획을 분리한다. 수행계획 승인 후 구현계획을 작성하고, 별도 소스 변경 승인 뒤 승인된 단계만 수행한다. 기존 `local/devel`의 1차 통합과 PW-01 되돌림 이력은 보존한다. 커밋·통합·push·이슈 종료는 각 승인 범위 밖에서 하지 않는다.
