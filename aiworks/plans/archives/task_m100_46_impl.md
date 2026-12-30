# 구현 계획서 - now-am 역할 대상 subjectType 허용값 및 검증

## 1. 개요

| 항목 | 내용 |
|------|------|
| **이슈 번호** | #46 |
| **마일스톤** | V1.0.0 (m100) |
| **대상 도메인** | `now-am` |
| **수행 계획서** | `aiworks/plans/task_m100_46.md` (승인 완료) |

## 2. 구현 방침

- **GraphQL 스키마는 `String` 유지**, 서비스 계층에서 검증
  - enum 변경 시 기존 클라이언트 하위호환성 깨짐 위험
  - 서비스 계층 검증으로 충분히 방어 가능
- **`USER`, `GROUP`만 허용**, 그 외는 명시적 예외
- **상수 클래스 도입**으로 하드코딩된 문자열 제거
- **`AmRoleSubjectJPAdapterRepository` fallback 제거** — 명확한 책임 분리

## 3. 구현 단계

### Stage 1: 상수 정의 및 서비스 계층 검증 구현

**목표**: `subjectType` 허용값 상수화 + `DefaultAmRoleSubjectService`에 저장 전 검증 추가

**변경 파일**:
1. `now-am/now-am-cmm/.../constant/AmConst.java`
   - `SubjectType` 내부 클래스 추가 (`USER`, `GROUP`)
   - `allSubjectTypes()` 메서드 추가
2. `now-am/now-am-service-default/.../impl/DefaultAmRoleSubjectService.java`
   - `normalizeTimeFields()` 이후 `validateSubjectType()` 호출 추가
   - `validateSubjectType()` 메서드 구현: null/빈문자열/미지원값 검증
   - `IllegalArgumentException` 발생 (메시지: "Unsupported subjectType: {value}. Allowed: USER, GROUP")

**검증 시나리오**:
- `subjectType=null` → 예외
- `subjectType=""` → 예외
- `subjectType="USER"` → 정상 통과
- `subjectType="GROUP"` → 정상 통과
- `subjectType="TEAM"` → 예외

---

### Stage 2: JPA 어댑터 저장 분기 정리 및 fallback 제거

**목표**: `AmRoleSubjectJPAdapterRepository`의 모호한 fallback 제거

**변경 파일**:
1. `now-am/now-am-persistence-jpa/.../AmRoleSubjectJPAdapterRepository.java`
   - `add()` 메서드: `else` → `else if("GROUP".equals(subjectType))`로 명시화
   - 그 외 값: `throw new CmException(CmErrorCode.INVALID_PARAMETER)` 또는 `IllegalArgumentException`
   - `convertToEntity()`: `"USER"` 외 `"GROUP"`만 허용, 그 외 예외
   - 하드코딩된 `"USER"`, `"GROUP"` → `AmConst.SubjectType.USER`, `AmConst.SubjectType.GROUP`로 교체
2. `now-am/now-am-persistence-jpa/.../AmRoleUserJPAdapterRepository.java`
   - `"USER"` 하드코딩 → 상수 참조
3. `now-am/now-am-persistence-jpa/.../AmRoleGroupJPAdapterRepository.java`
   - `"GROUP"` 하드코딩 → 상수 참조

**검증 시나리오**:
- `subjectType="USER"` → `AmRoleUserEntity` 생성
- `subjectType="GROUP"` → `AmRoleGroupEntity` 생성
- `subjectType="UNKNOWN"` → 예외 발생 (저장 시도조차 안 됨)

---

### Stage 3: GraphQL 스키마 및 컨트롤러 검토

**목표**: GraphQL 계층에서의 추가 방어 및 enum 적용 가능성 검토

**변경 파일**:
1. `now-cm/now-cm-webmvc-boot/.../graphqlall/am/am.rolesubject.graphqls`
   - `subjectType` 필드에 주석 추가: `# Allowed values: USER, GROUP`
2. `now-am/now-am-webmvc-server/.../graphql/mvc.AmRoleSubject.graphqls`
   - 동일 주석 추가

**고려사항** (실제 변경 여부는 Stage 3 검증 후 결정):
- GraphQL enum 타입 `SubjectType` 신규 정의 vs String 유지
- enum 적용 시 기존 클라이언트 영향도 파악

**결정 기준**:
- 만약 기존 클라이언트가 `String`으로 하드코딩되어 있다면 → enum 변경, 클라이언트 동시 수정
- 클라이언트 수정이 어렵다면 → String 유지 + 서비스 검증으로 방어

---

### Stage 4: 단위 테스트 작성

**목표**: `DefaultAmRoleSubjectService`의 `subjectType` 검증 로직 단위 테스트

**변경 파일**:
1. `now-am/now-am-service-default/.../impl/DefaultAmRoleSubjectServiceTest.java`
   - `add_subjectTypeNull_throwsException()`
   - `add_subjectTypeEmpty_throwsException()`
   - `add_subjectTypeUser_succeeds()`
   - `add_subjectTypeGroup_succeeds()`
   - `add_subjectTypeUnknown_throwsException()`

**테스트 방식**:
- Mockito로 `repository`, `eventPublisher` mocking
- `AmRoleSubject.DTO` 빌더로 테스트 데이터 생성
- 예상 예외: `IllegalArgumentException`

---

### Stage 5: 통합 검증 및 빌드

**목표**: 전체 모듈 빌드 및 기존 기능 회귀 테스트

**수행 내용**:
1. `./gradlew :now-am:build` 실행
2. 기존 `DefaultAmRoleSubjectServiceTest` 실행 확인
3. 변경된 파일 LSP diagnostics 확인
4. `now-am` 모듈 전체 컴파일 성공 확인

---

## 4. 파일 변경 요약

| 단계 | 파일 | 변경 유형 |
|------|------|----------|
| 1 | `AmConst.java` | 추가 (상수 클래스) |
| 1 | `DefaultAmRoleSubjectService.java` | 수정 (검증 로직 추가) |
| 2 | `AmRoleSubjectJPAdapterRepository.java` | 수정 (fallback 제거, 상수화) |
| 2 | `AmRoleUserJPAdapterRepository.java` | 수정 (상수화) |
| 2 | `AmRoleGroupJPAdapterRepository.java` | 수정 (상수화) |
| 3 | `am.rolesubject.graphqls` | 수정 (주석 추가) |
| 3 | `mvc.AmRoleSubject.graphqls` | 수정 (주석 추가) |
| 4 | `DefaultAmRoleSubjectServiceTest.java` | 추가/수정 (테스트 케이스) |

## 5. 수용 기준

| 시나리오 | 기대 결과 |
|----------|----------|
| `subjectType="USER"` 저장 | `AmRoleUserEntity`로 저장, 예외 없음 |
| `subjectType="GROUP"` 저장 | `AmRoleGroupEntity`로 저장, 예외 없음 |
| `subjectType=null` 저장 | 서비스 계층에서 `IllegalArgumentException` 발생 |
| `subjectType=""` 저장 | 서비스 계층에서 `IllegalArgumentException` 발생 |
| `subjectType="UNKNOWN"` 저장 | 서비스 계층에서 `IllegalArgumentException` 발생 |
| 기존 `USER`, `GROUP` 저장 로직 | 동작 변화 없음 (회귀 테스트 통과) |

## 6. 리스크 및 완화

| 리스크 | 완화 방안 |
|--------|----------|
| 기존 암묵적 fallback에 의존하는 코드 | Repository에서 명시적 예외로 대체, 충분한 테스트로 검증 |
| 상수 클래스 변경 시 다른 도메인 영향 | `AmConst`는 `now-am` 전용이므로 영향 범위 제한됨 |
| 테스트 부재로 인한 회귀 | Stage 4에서 단위 테스트 필수 작성 |

## 7. 의존 관계

- **병행 가능**: 없음 (단일 도메인 내부 변경)
- **선행**: 수행 계획서(`task_m100_46.md`) — 완료
- **후속**: 최종 보고서 작성 (`task_m100_46_report.md`)
