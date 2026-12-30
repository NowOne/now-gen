# 단계별 완료 보고서 - #45 Stage 3

## 작업 현황

| 항목 | 내용 |
|------|------|
| **이슈** | #45 - now-am 권한 기간 기본값 및 SQL 계약 정리 |
| **단계** | Stage 3: SQL 계약 보완 및 DB 스키마 검토 |
| **완료일** | 2026-06-22 |

---

## 1. SQL 계약 분석 결과

### 1.1 SQL 기간 조건 현황

`nowone.query.common.xml`에서 확인된 6개 권한 산정 쿼리는 모두 동일한 패턴 사용:

```sql
AND rs.start_time <= nt.now_ms
AND rs.end_time   >= nt.now_ms
```

(or `rp.start_time`, `rp.end_time`)

### 1.2 SQL 키 목록

| SQL 키 | 용도 |
|--------|------|
| `query.am.role.with.user.all` | 전체 사용자별 역할 산정 |
| `query.am.role.perm.with.user.all` | 전체 사용자별 역할 기반 퍼미션 산정 |
| `query.am.perm.cond.with.user.all` | 사용자별 퍼미션 조건 산정 |
| `query.am.resource.with.user` | 단일 사용자 리소스 조회 |
| `query.am.menu.public` | 공개 메뉴 조회 |
| `query.am.menu.with.perm.list.public` | 통합 메뉴 조회 |

### 1.3 SQL 정책 검토

**현재 상태**: 
- SQL은 `end_time >= now_ms`와 `start_time <= now_ms`를 사용
- `NULL` 값은 `NULL >= 값`에서 참이 아니므로 제외됨

**서비스 변경 후 상태**:
- ✅ `endTime` null → `END_TIME`(9999999999999L)으로 보정
- ✅ `startTime` null → `START_TIME`(0L)으로 보정
- ✅ null 값이 DB에 저장될 가능성 원천 차단

**결론**: 서비스에서 null 방지가 완료되었으므로 SQL 수정 불필요.

---

## 2. DB 스키마 검토

### 2.1 현재 스키마

```sql
-- AmRoleSubjectEntity
@Column(name="start_time") 
private Long startTime;

@Column(name="end_time") 
private Long endTime;
```

- 컬럼은 nullable (JPA default)
- DB 스키마 파일 (`db-schema.sql`)은 now-am 테이블 없음 (bds_user 등 다른 테이블만 있음)

### 2.2 스키마 변경 필요성

| 항목 | 필요성 | 결정 |
|------|--------|------|
| NOT NULL 제약 | `normalizeTimeFields()`로 서비스에서 보정 → DB 레벨까지 강제하면 안전 | 다음 버전 고려 |
| CHECK 제약 | `start_time <= end_time` | 다음 버전 고려 |
| 기본값 | `start_time DEFAULT 0`, `end_time DEFAULT 9999999999999` | 다음 버전 고려 |

**현재 결정**: 서비스 레벨 보정으로 충분. DB 스키마 변경은 별도 이슈로 분리.

---

## 3. SQL 계약 문서화

### 3.1now-am SQL 계약

| 컬럼 | 계약 | 설명 |
|------|------|------|
| `start_time` | `NOT NULL`, `start_time <= now_ms` | 0L = 즉시 시작 |
| `end_time` | `NOT NULL`, `end_time >= now_ms` | 9999999999999L = 무기한 |
| `use_yn` | `NOT NULL`, `use_yn = 'Y'` | 사용 여부 |

### 3.2 계약 위반 시 동작

| 위반 | 결과 |
|------|------|
| `start_time` null | 서비스에서 `START_TIME`(0L)으로 보정 |
| `end_time` null | 서비스에서 `END_TIME`(무기한)으로 보정 |
| `start_time > end_time` | `IllegalArgumentException`, 저장 거부 |
| `use_yn` null | 기존 서비스 로직에 따름 |

---

## 4. 리스크 및 대응

| 리스크 | 확률 | 대응 |
|--------|------|------|
| 기존 `end_time IS NULL` 데이터 존재 | 중간 | 별도 마이그레이션 이슈 생성 검토 |
| SQL 직접 INSERT (서비스 우회) | 낮음 | DB NOT NULL 제약 고려 |
| `END_TIME` 값(9999999999999) 오버플로우 | 없음 | Long.MAX_VALUE보다 작음 |

---

## 5. 변경 없음 확인

이 단계에서는 SQL이나 DB 스키마 변경이 필요 없음을 확인했습니다.

**서비스 보정 로직으로 SQL 계약이 자동으로 충족됨**:
- `endTime` null이 DB에 저장되지 않음
- `startTime` null이 DB에 저장되지 않음
- 기간 역전은 저장 전에 차단됨

---

## 6. 다음 단계 (Stage 4)

1. 기간 기본값 테스트 추가/수정
   - `endTime` null → `END_TIME` 보정 테스트
   - `startTime` null → `START_TIME` 보정 테스트
   - `startTime > endTime` → 예외 테스트
2. 빌드 검증
3. 최종 보고서 작성

---

**상태**: ✅ Stage 3 검토 완료 (변경 불필요)  
**다음**: Stage 4 승인 대기
