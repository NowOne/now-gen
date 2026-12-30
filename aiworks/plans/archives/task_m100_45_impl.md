# 구현 계획서 - now-am 권한 기간 기본값 및 SQL 계약 정리

## 1. 개요

| 항목 | 내용 |
|------|------|
| **이슈 번호** | #45 |
| **수행 계획서** | `aiworks/plans/task_m100_45.md` |
| **대상 도메인** | `now-am` |

## 2. 구현 단계

### 단계 1: 현재 상태 상세 분석 및 정책 확정

**목표:** 기존 서비스 코드와 SQL의 기간 처리 현황을 파악하고 정확한 정책을 확정한다.

**작업 내용:**
1. `DefaultAmRoleSubjectService`의 `add`, `edit` 메서드에서 `startTime`, `endTime` 처리 로직 분석
2. `DefaultAmRolePermService`의 `add`, `edit` 메서드에서 `startTime`, `endTime` 처리 로직 분석
3. `nowone.query.common.xml`에서 관련 SQL 키의 기간 조건 확인
   - `query.am.role.with.user.all`
   - `query.am.role.perm.with.user.all`
   - `query.am.perm.with.user.all`
   - `query.am.menu.with.perm.list.public`
4. DB 스키마 (`now_am_role_subject`, `now_am_role_perm`) 컬럼 정의 확인
5. 정책 확정 문서 작성
   - `startTime` 미입력 → `0` (또는 `START_TIME` 상수)
   - `endTime` 미입력 → `END_TIME` 상수 (예: `9999999999999` 또는 `Long.MAX_VALUE`)
   - 기간 역전 → `IllegalArgumentException`

**산출물:**
- 단계별 완료 보고서: `aiworks/working/task_m100_45_stage1.md`

---

### 단계 2: 서비스 기본값 보정 로직 구현

**목표:** 역할 대상과 역할 권한의 등록/수정 시 기간 기본값을 보정하고, 기간 역전을 방지한다.

**작업 내용:**
1. `DefaultAmRoleSubjectService` 수정
   - `add` 메서드: `startTime`이 `null`이면 `START_TIME`(0)으로 보정
   - `add` 메서드: `endTime`이 `null`이면 `END_TIME`으로 보정
   - `add` 메서드: `startTime > endTime`이면 예외 발생
   - `edit` 메서드: 동일한 보정 로직 적용 (또는 별도 메서드 추출)
2. `DefaultAmRolePermService` 수정
   - 위와 동일한 보정 로직 적용
3. 공통 정책 상수 정의 (필요시 `now-am-cmm` 또는 서비스 내부)
   - `public static final long START_TIME = 0L;`
   - `public static final long END_TIME = 9999999999999L;` (또는 적절한 무기한 값)
4. 기존 테스트 파일(`DefaultAmRoleSubjectServiceTest`, `DefaultAmRolePermServiceTest`) 업데이트

**변경 대상 파일:**
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRolePermService.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRoleSubjectServiceTest.java`
- `now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRolePermServiceTest.java`

**산출물:**
- 단계별 완료 보고서: `aiworks/working/task_m100_45_stage2.md`

---

### 단계 3: SQL 계약 보완 및 DB 스키마 정리

**목표:** 서비스 기본값과 SQL 조건이 일치하도록 SQL을 검토하고, 필요시 보완한다.

**작업 내용:**
1. `nowone.query.common.xml`의 기간 관련 SQL 검토
   - `end_time >= now_ms` 조건이 `endTime` 기본값과 모순되지 않는지 확인
   - `start_time <= now_ms` 조건 확인
2. SQL 주석 또는 문서에 기간 계약 명시
   - "`end_time`은 `null`이 아닌 값으로 저장되어야 함"
3. DB 스키마 (`db-schema.sql`) 검토
   - `now_am_role_subject`, `now_am_role_perm` 테이블의 `start_time`, `end_time` 컬럼에 적절한 기본값이나 제약 조건 추가 검토
   - (선택) `CHECK (start_time <= end_time)` 제약 고려

**변경 대상 파일:**
- `now-cm/now-cm-webmvc-boot/src/main/resources/dbquery/nowone.query.common.xml`
- `now-am/now-am-webmvc-server/src/main/resources/sql/h2/db-schema.sql`
- `now-mvc-server/now-admin-mvc-msa-server/src/main/resources/dbquery/nowone.query.common.xml`

**산출물:**
- 단계별 완료 보고서: `aiworks/working/task_m100_45_stage3.md`

---

### 단계 4: 통합 테스트 및 회귀 검증

**목표:** 기간 기본값 보정 로직과 SQL 계약이 올바르게 동작하는지 검증한다.

**작업 내용:**
1. 단위 테스트 작성/수정
   - `endTime` 미입력 시 `END_TIME`으로 보정되는지 테스트
   - `startTime` 미입력 시 `START_TIME`으로 보정되는지 테스트
   - `startTime > endTime` 시 예외 발생 테스트
   - 기간 만료 데이터(`endTime` 과거)가 권한 산정에서 제외되는지 테스트
2. SQL 테스트
   - `end_time`이 `END_TIME`인 데이터가 권한 산정에 포함되는지 확인
   - `end_time`이 과거인 데이터가 제외되는지 확인
3. 빌드 검증
   - `./gradlew :now-am:now-am-service-default:test`
   - `./gradlew build` (전체 빌드)

**산출물:**
- 단계별 완료 보고서: `aiworks/working/task_m100_45_stage4.md`
- 최종 보고서: `aiworks/report/task_m100_45_report.md`

## 3. 검증 체크리스트

| 단계 | 항목 | 완료 기준 |
|------|------|----------|
| 1 | 서비스 코드 분석 | `DefaultAmRoleSubjectService`, `DefaultAmRolePermService`의 기간 처리 로직 파악 완료 |
| 1 | SQL 분석 | 관련 SQL의 기간 조건 확인 완료 |
| 2 | 서비스 구현 | `add`, `edit` 메서드에 기본값 보정 및 역전 검증 로직 추가 완료 |
| 2 | 빌드 통과 | `./gradlew :now-am:now-am-service-default:build` 성공 |
| 3 | SQL 검토 | SQL 계약과 서비스 기본값 일치 확인 완료 |
| 4 | 단위 테스트 | 모든 신규/수정 테스트 통과 |
| 4 | 회귀 테스트 | 기존 기능에 영향 없음 확인 |

## 4. 리스크 및 대응

| 리스크 | 영향 | 대응 방안 |
|--------|------|----------|
| 기존 `end_time IS NULL` 데이터 존재 | 권한 산정 누락 | 별도 마이그레이션 이슈 생성 검토 |
| `END_TIME` 상수 값 결정 | 데이터 일관성 | 팀 내 합의 또는 `Long.MAX_VALUE` 사용 |
| 기존 테스트 실패 | 회귀 | 테스트 케이스 업데이트 및 원인 분석 |

## 5. 참고 문서

- `aiworks/plans/task_m100_45.md`
- `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md`
- `docs/specs/now-am/permission-requirements.md`

---

**작성일**: 2026-06-22  
**작성자**: AI Assistant  
**상태**: 승인 대기
