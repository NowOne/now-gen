# task_m100_42 Stage 2 완료 보고서

## 1. 단계 개요

- 이슈: `#42`
- 단계: Stage 2 - AM 요청 접근 정책 계약 및 조회 경로 추가
- 대상: `AmModelInterService`, `DefaultAmModelInterService`, `AmResourceService`, `DefaultAmResourceService`

## 2. 완료 내용

- `CmAccessChecker`에 `check(String userOid, String requestPath)` 계약을 추가했다.
- `AmResourceService`에 `getByResUrl(String resUrl)` 조회 메서드를 추가했다.
- `DefaultAmResourceService`에서 `SearchParam`의 `resUrl` 컬럼 조건으로 `getFirst`를 사용해 리소스를 조회하도록 구현했다.
- `DefaultAmModelInterService`에 `AmPermHashService`를 주입하고, 다음 정책으로 접근 가능 여부를 판단하도록 구현했다.
  - userOid 또는 requestPath가 비어 있으면 거부
  - `resUrl`에 해당하는 리소스가 없거나 `useYn != 'Y'`면 거부
  - `permHashOid`가 비어 있으면 로그인한 관리자 공용으로 허용
  - 사용자 퍼미션 목록과 리소스 권한 해시 목록의 교집합이 있으면 허용
  - 그 외에는 거부

## 3. 변경 파일

- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java`
- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java`
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmResourceService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java`

## 4. 검증 결과

- `:now-am:now-am-inter-default:compileJava` 빌드 성공
- `:now-am:now-am-service-default:compileJava` 빌드 성공
