# now-hr 사용자 캐시 암호문 기반 원본 복호화 구현 계획서

## 1. 개요

`#41` 작업은 사용자 캐시 DTO가 암호화 컬럼을 함께 보유하도록 확장하고, `DefaultHrUserInfoInterService#get(oid, true)`에서 캐시된 암호문을 복호화하여 원본 값을 반환하도록 구현하는 작업이다.

## 2. 구현 원칙

- `HrUserService#get(oid)`는 계속 기본 조회로 유지한다.
- 캐시에 복호화된 평문 개인정보를 저장하지 않는다.
- 복호화는 `isOrigin=true` 요청 결과를 만들 때만 수행한다.
- `StaticKeyCryptor`와 `EncodeType.BASE64URL`을 기존 JPA 저장소 암복호화 방식과 동일하게 사용한다.

## 3. 단계별 구현 계획

### Stage 1: DTO 및 JPA 변환 변경

**작업 대상**

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java`
- `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java`

**세부 내용**

- DTO/Input에 `userEmailEnc`, `personalEmailEnc`, `handPhoneEnc`, `homePhoneEnc` 필드를 추가한다.
- `Input#toDTO()`에 신규 필드 매핑을 추가한다.
- `convertToDTO(entity, false)`에서 엔티티의 암호문을 DTO에 설정한다.
- `convertToDTO(entity, true)`는 기존처럼 원본 값을 복호화하고 암호문은 반환하지 않는다.

### Stage 2: Inter Service 원본 조회 API 추가

**작업 대상**

- `now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrUserInfoInterService.java`
- `now-hr/now-hr-inter-default/build.gradle`
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`

**세부 내용**

- 인터페이스에 `get(String oid, boolean isOrigin)`을 추가한다.
- 구현체 생성자에 `StaticKeyCryptor`를 주입한다.
- 기본 `get(String oid)`는 `get(oid, false)`로 위임한다.
- 캐시 미스 시 `hrUserService.get(oid)`로 마스킹 값과 암호문을 포함한 DTO를 조회해 캐시에 저장한다.
- `isOrigin=true`일 경우 캐시 DTO를 `toBuilder()`로 복사해 암호문 필드별 복호화 결과를 원본 필드에 설정한다.

### Stage 3: 테스트 및 검증

**작업 대상**

- `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterServiceTest.java`

**세부 내용**

- 기본 캐시 미스/히트 조회가 마스킹 값과 `*Enc`를 유지하는지 검증한다.
- `get(oid, true)`가 캐시된 암호문을 복호화하고 서비스/메타 재조회는 하지 않는지 검증한다.
- LSP diagnostics, 집중 테스트, 관련 모듈 빌드를 수행한다.

## 4. 롤백 계획

- `HrUser.DTO/Input`의 `*Enc` 필드와 매핑을 제거한다.
- `HrUserInfoInterService#get(String, boolean)`과 구현체 복호화 로직을 제거한다.
- `DefaultHrUserInfoInterService` 생성자와 Gradle crypto 의존성을 이전 상태로 되돌린다.
