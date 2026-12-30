# task_m100_41 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: `#41`
- 단계: Stage 1 - DTO 및 JPA 변환 보강
- 대상: `HrUser.DTO`, `HrUser.Input`, `HrUserJPAdapterRepository`

## 2. 완료 내용

- `HrUser.DTO`에 `userEmailEnc`, `personalEmailEnc`, `handPhoneEnc`, `homePhoneEnc` 필드를 추가했다.
- `HrUser.Input`에도 동일한 `*Enc` 필드를 추가하고 `toDTO()` 매핑을 보강했다.
- `HrUserJPAdapterRepository.convertToDTO(entity, false)`가 엔티티의 암호화 컬럼을 DTO의 `*Enc` 필드에 담도록 변경했다.
- `isOrigin=true` 경로는 기존처럼 원본 값을 복호화하여 일반 필드에 설정하고, 캐시용 암호문 필드는 기본 조회 경로에서만 운반하도록 분리했다.

## 3. 변경 파일

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java`
- `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java`

## 4. 검증 결과

- `now-hr-cmm`, `now-hr-persistence-jpa` 관련 모듈 빌드 성공
