# task_m100_41 Stage 2 완료 보고서

## 1. 단계 개요

- 이슈: `#41`
- 단계: Stage 2 - Inter Service 원본 조회 API 추가
- 대상: `HrUserInfoInterService`, `DefaultHrUserInfoInterService`

## 2. 완료 내용

- `HrUserInfoInterService`에 `get(String oid, boolean isOrigin)` 메서드를 추가했다.
- `DefaultHrUserInfoInterService#get(String oid)`는 `get(oid, false)`로 위임하도록 정리했다.
- 캐시 미스 시 `hrUserService.get(oid)`를 호출하여 기본 조회 결과(마스킹 값 + `*Enc`)를 캐시에 저장하도록 유지했다.
- `get(oid, true)` 요청에서는 캐시된 DTO의 `*Enc` 필드를 `StaticKeyCryptor`로 복호화하여 일반 필드에 설정한 복사 DTO를 반환하도록 구현했다.
- `now-hr-inter-default` 모듈에 `now-cm-crypto` 의존성을 추가했다.

## 3. 변경 파일

- `now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrUserInfoInterService.java`
- `now-hr/now-hr-inter-default/build.gradle`
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`

## 4. 검증 결과

- `DefaultHrUserInfoInterServiceTest` 집중 테스트 성공
- `now-hr-inter-default` 모듈 빌드 성공
