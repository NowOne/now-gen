# task_m100_41 최종 결과 보고서

## 1. 이슈 정보

- 이슈: `#41`
- GitHub: `https://github.com/NowOne/now-msa/issues/41`
- 제목: `[FEATURE] 사용자 캐시에서 가져올때 암호화 컬럼 복호화 해서 가져오는 기능`
- 브랜치: `local/task41`

## 2. 작업 개요

사용자 캐시에는 기본 조회 결과인 마스킹 값과 암호화 컬럼(`*Enc`)을 저장하고, `DefaultHrUserInfoInterService#get(oid, true)` 호출 시 캐시된 암호문을 복호화하여 원본 값을 반환하도록 구현했다. 기존 `HrUserService#get(oid)`는 복호화 원본을 반환하지 않는 기본 조회 경로로 유지했다.

## 3. 주요 변경 사항

### 3.1 DTO 암호화 필드 추가

- `HrUser.DTO`에 `userEmailEnc`, `personalEmailEnc`, `handPhoneEnc`, `homePhoneEnc`를 추가했다.
- `HrUser.Input`과 `Input#toDTO()`에도 동일 필드 매핑을 추가했다.

### 3.2 JPA 기본 변환 암호문 주입

- `HrUserJPAdapterRepository.convertToDTO(entity, false)`에서 엔티티의 암호화 컬럼을 DTO `*Enc` 필드에 설정하도록 변경했다.
- `isOrigin=true` 경로는 기존처럼 복호화된 원본 값을 일반 필드에 설정한다.

### 3.3 사용자 캐시 원본 조회 API 추가

- `HrUserInfoInterService#get(String oid, boolean isOrigin)`을 추가했다.
- `HrUserInfoInterService#getByUserId(String userId, boolean isOrigin)`을 추가했다.
- `DefaultHrUserInfoInterService` 기본 조회는 캐시에 마스킹 값과 암호문을 저장한다.
- `isOrigin=true` 조회는 캐시된 DTO를 복사한 뒤 `*Enc` 필드를 복호화하여 `userEmail`, `handPhone`, `personalEmail`, `homePhone`에 설정한다.
- `now-hr-inter-default`에 `now-cm-crypto` 의존성을 추가했다.

## 4. 변경 파일 목록

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java`
- `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java`
- `now-hr/now-hr-inter/src/main/java/com/nowone/hr/inter/HrUserInfoInterService.java`
- `now-hr/now-hr-inter-default/build.gradle`
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`
- `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterServiceTest.java`
- `now-hr/now-hr-cmm/src/test/java/com/nowone/hr/cmm/dto/HrUserTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
- `now-hr/now-hr-graphql-service-default/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlServiceTest.java`
- `aiworks/plans/task_m100_41.md`
- `aiworks/plans/task_m100_41_impl.md`
- `aiworks/working/task_m100_41_stage1.md`
- `aiworks/working/task_m100_41_stage2.md`
- `aiworks/working/task_m100_41_stage3.md`
- `aiworks/todos/todo_20260618.md`

## 5. 검증 결과

```bash
./gradlew :now-hr:now-hr-inter-default:test --tests 'com.nowone.hr.inter.impl.DefaultHrUserInfoInterServiceTest'
./gradlew :now-hr:now-hr-cmm:test --tests 'com.nowone.hr.cmm.dto.HrUserTest' :now-hr:now-hr-service-default:test --tests 'com.nowone.hr.service.impl.DefaultHrUserServiceTest' :now-hr:now-hr-graphql-service-default:test --tests 'com.nowone.hr.graphql.service.impl.DefaultHrUserGqlServiceTest' :now-hr:now-hr-inter-default:test --tests 'com.nowone.hr.inter.impl.DefaultHrUserInfoInterServiceTest'
./gradlew :now-hr:now-hr-cmm:build :now-hr:now-hr-persistence-jpa:build :now-hr:now-hr-inter-default:build
./gradlew :now-hr:now-hr-cmm:build :now-hr:now-hr-persistence-jpa:build :now-hr:now-hr-service-default:build :now-hr:now-hr-graphql-service-default:build :now-hr:now-hr-inter-default:build
graphify update .
```

- 수정 Java 파일 LSP diagnostics 확인
- 집중 테스트 및 관련 계약 테스트 성공
- 관련 모듈 빌드 성공
- graphify 코드 그래프 업데이트 성공

## 6. TODO 갱신

- `aiworks/todos/todo_20260618.md`의 `#41` 상태를 `완료`로 갱신했다.

## 7. 후속 검토 사항

- 기존 캐시에 `*Enc` 없는 이전 DTO가 남아 있으면 원본 복호화가 불가능하므로 배포 시 사용자 캐시 무효화를 권장한다.
- 원본 개인정보는 캐시에 평문 저장하지 않고 요청 결과 DTO에서만 복호화된다.

## 8. 결론

`#41` 요구사항인 사용자 캐시 암호화 컬럼 기반 원본 복호화 기능을 구현했다.
