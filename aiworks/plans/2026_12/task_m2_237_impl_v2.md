---
provider: github
project: NowOne/now-msa
issue: 237
milestone: m2
version: 2
mode: BATCH
risk: HIGH
status: IMPL_PLAN_APPROVED
---

# #237 구현계획 v2 — EXTERNAL 분류 및 Stage 5 재개

## 1. 기존 계획과의 관계

[구현계획 v1](task_m2_237_impl.md)의 Stage 1~4 결과·모든 보안/호환/통신/단회 소비·create-only 계약은 유지한다. [수행계획 v3](task_m2_237_v3.md)의 일반 외부회원 정책을 적용하기 위해 아래 파일만 추가 허용한다. 사용자 `승인`으로 본 v2·수행계획 v3 및 남은 Stage 5 수정·검증·보고·로컬 커밋을 사전 일괄 승인받아 재개한다.

## 2. 추가·재수정 허용 파일

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/constant/UserDivisionType.java` | 끝에 EXTERNAL(일반 외부회원) 추가. 기존 이름/순서/변환 API 유지 |
| `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrUserValidator.java` | 기존 SYSTEM+INIT 거부는 그대로 유지하고 EXTERNAL+INIT도 명시적 거부. 기존 오류 코드 사용 |
| `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/validator/HrUserValidatorTest.java` | 실제 검증기로 EXTERNAL/ACTIVE 허용, EXTERNAL/INIT 거부, 기존 EMPLOYEE/CONTRACTOR INIT 및 SYSTEM 제한·미지 STAFF 거부 회귀. enum 변환·기존 순서 보존도 검증 |
| `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultSnsInterService.java` | 신규 사용자 division을 `UserDivisionType.EXTERNAL.name()`으로 수정. ACTIVE·키·회사·create-only 계약 유지 |
| `now-inter/common-impl/src/test/java/com/nowone/common/service/impl/DefaultSnsInterServiceTest.java` | 신규 사용자 기대 분류 EXTERNAL 및 기존 가입/연결 회귀 |
| `now-hr/now-hr-service-default/build.gradle` | 필요한 경우에만 기존 BOM의 테스트 로깅 runtime 추가. 제품 의존성·버전 변경 금지 |
| `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java` | 기존 허용된 격리 JPA 테스트, EXTERNAL/ACTIVE 실저장 확인 포함 |
| `docs/specs/now-hr/GLOSSARY.md`, `docs/adr/0004-now-hr-user-status-transition-policy.md` | 부모가 일반 외부회원 용어·canonical·기존 INIT 정책 보존을 기록 |

계획/TODO/WSM·기존 운영 매뉴얼·단계/최종 보고의 갱신은 부모가 계속 소유한다. UI/번들·DBML/운영 DDL·기존 데이터·추가 enum 별칭은 변경하지 않는다.

## 3. 재개 순서와 증거

1. 사용자 범위 승인 후 canonical enum·검증기·SNS 기본 분류 및 단위 회귀를 수정한다.
2. HR의 새 검증기 테스트·공통 enum을 사용하는 관련 소비자 테스트를 먼저 실행하고 포맷을 확인한다. 실제 검증기를 우회하지 않는다.
3. 기존 계획 Stage 5의 임시 H2/최소 JPA 컨텍스트에서 실제 HR→Login→ALK 쓰기, 암호화/해시, 분류 저장값을 검증한다.
4. 쓰기 전 사전 거부와 쓰기 후 롤백을 구분한다. 실제 메서드 위임을 유지하는 테스트 동기화 seam으로 late owner 충돌/DB unique 경합을 제어하고 별도 연결 JdbcTemplate으로 최종 행을 확인한다.
5. 모든 writer 정착 후 관련 최종 검사·리뷰·Graphify·문서 정합·로컬 Stage 5 커밋. 원격 작업은 하지 않는다.

초기 집중 명령(승인 후 실행, 현재 미실행):

```powershell
.\gradlew.bat :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.validator.HrUserValidatorTest :now-inter:common-impl:test --tests com.nowone.common.service.impl.DefaultSnsInterServiceTest --offline --console=plain
```

해당 명령의 생성/부수효과 미포함을 먼저 dry-run으로 확인한다. admin 집중 테스트는 기존처럼 minifyJS 및 네 하위 minify 태스크를 `-x`로 제외한다. 기존 CryptoConfig 포맷 baseline은 수정하지 않고 실제 변경 파일의 검사 증거를 남긴다. 로그/XML은 외부 `sns-task237/stage5/`에 보존한다.

## 4. 제한·승인

기존 공통 enum 순서는 보존하고 운영 데이터 변환은 하지 않는다. 일반 외부회원에게 임직원·계약직·시스템 지위나 관리자 권한을 새로 부여하지 않는다. HR 전체 입사/부서/UI 정책을 재설계하지 않는다.

승인 요청: 본 구현계획 v2와 수행계획 v3, 남은 Stage 5의 위 수정·집중/최종 검증·보고·로컬 커밋을 사전 일괄 승인. 최신 범위 승인이 확인되기 전 소스 수정하지 않는다.
