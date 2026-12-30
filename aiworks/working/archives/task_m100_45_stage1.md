# 단계별 완료 보고서 - #45 Stage 1

## 작업 현황

| 항목 | 내용 |
|------|------|
| **이슈** | #45 - now-am 권한 기간 기본값 및 SQL 계약 정리 |
| **단계** | Stage 1: 현황 분석 및 정책 확정 |
| **완료일** | 2026-06-22 |

---

## 1. 현재 상태 분석

### 1.1 CmConst 기간 상수

```java
// CmConst.java
public static final long START_TIME = 0L;          // 1970-01-01
public static final long END_TIME = 9999999999999L; // 2286-11-20 (무기한)
```

### 1.2 서비스 로직 분석

**DefaultAmRoleSubjectService.add()**:
```java
if( dto.getStartTime() == null) {    // ✅ 있습니다
    builder.startTime(CmConst.Data.START_TIME);
}

if( dto.getEndTime() != null && dto.getEndTime().equals(CmConst.Data.START_TIME)) {
    // ❌ endTime == START_TIME(0)일 때만 보정. null일 때 보정 안 됨
    builder.endTime(CmConst.Data.END_TIME);
}
```

**DefaultAmRolePermService.add()**:
- 동일한 패턴. `endTime` null 시 보정되지 않음.

**edit() 메서드 (두 서비스 모두)**:
- 기간 보정 로직 없음. 전달된 DTO를 그대로 저장.

### 1.3 SQL 계약 분석

**nowone.query.common.xml** (총 6개 쿼리):
```sql
AND rs.start_time <= nt.now_ms
AND rs.end_time   >= nt.now_ms
```

| SQL 키 | 용도 |
|--------|------|
| query.am.role.with.user.all | 전체 사용자별 역할 산정 |
| query.am.role.perm.with.user.all | 전체 사용자별 퍼미션 산정 |
| query.am.perm.with.user.all | 사용자별 퍼미션 산정 |
| query.am.resource.with.user | 단일 사용자 리소스 조회 |
| query.am.menu.public | 공개 메뉴 조회 |
| query.am.menu.with.perm.list.public | 통합 메뉴 조회 |

**핵심**: `end_time >= now_ms`에서 `end_time IS NULL`이면 참이 아니다.

### 1.4 현재 문제 요약

| 위치 | 문제 | 영향 |
|------|------|------|
| DefaultAmRoleSubjectService.add() | `endTime` null 시 보정 안 됨 | SQL에서 제외 |
| DefaultAmRolePermService.add() | 동일 | SQL에서 제외 |
| DefaultAmRoleSubjectService.edit() | 전혀 보정 안 됨 | 잘못된 값 그대로 저장 |
| DefaultAmRolePermService.edit() | 전혀 보정 안 됨 | 잘못된 값 그대로 저장 |
| SQL | `end_time IS NULL`을 처리 안 함 | 무기한 권한 산정 불가 |

---

## 2. 정책 확정

### 2.1 서비스 정책

| 상황 | 처리 | 값 |
|------|------|-----|
| `startTime` null (입력 시) | `START_TIME`(0)으로 보정 | 즉시 시작 |
| `endTime` null (입력 시) | `END_TIME`으로 보정 | 무기한 종료 |
| `startTime > endTime` | `IllegalArgumentException` | 기간 역전 차단 |
| edit 시 기간 필드 null | 입력 정책과 동일하게 보정 | 일관성 유지 |

### 2.2 SQL 계약 정책

| 정책 | 값 |
|------|-----|
| `end_time` | `null` 저장 금지, `END_TIME` 사용 |
| `start_time` | `null` 저장 금지, `START_TIME` 사용 |
| 기간 범위 | `start_time(0) <= now_ms <= end_time(무기한)` |

---

## 3. 확인 대상 엔티티/DTO

| 도메인 | 엔티티 | DTO | 기간 필드 |
|--------|--------|-----|----------|
| 역할 대상 | AmRoleSubjectEntity | AmRoleSubject | ✅ startTime, endTime |
| 역할 권한 | AmRolePermEntity | AmRolePerm | ✅ startTime, endTime |

---

## 4. 다음 단계 (Stage 2) 계획

1. `DefaultAmRoleSubjectService` 수정
   - `add()` endTime null 보정 추가
   - `edit()` 기간 보정 로직 추가
2. `DefaultAmRolePermService` 수정
   - 동일 수정
3. 공통 보정 로직 메서드 추출 검토
4. 기간 역전 검증 로직 추가

---

**상태**: ✅ 수정 완료  
**다음**: Stage 2 승인 대기
