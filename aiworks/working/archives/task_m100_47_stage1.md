# 단계 1 완료 보고서: 소스 상세 분석 및 정책 결정

## 1. 작업 정보

| 항목 | 내용 |
|------|------|
| **이슈 번호** | #47 |
| **단계** | 단계 1: 소스 상세 분석 및 정책 결정 |
| **상태** | 완료 |
| **브랜치** | `local/task47` |

---

## 2. 분석 대상 소스

### 2.1 SQL 쿼리 (`now-cm/now-cm-webmvc-boot/src/main/resources/dbquery/nowone.query.common.xml`)

#### `query.am.resource.with.user`
- **목적**: 사용자별 리소스 조회
- **조건**:
  - `res.use_yn = 'Y'`
  - `phl.perm_oid IN (:permOidList)` OR `res.perm_hash_oid IS NULL`
- **특징**: `client_oid` 조건이 주석 처리되어 있음
- **공개 메뉴 포함 여부**: 포함 (`perm_hash_oid IS NULL`)

#### `query.am.resource.with.perm.list`
- **목적**: 퍼미션 기반 리소스 조회
- **조건**:
  - `p.use_yn = 'Y'`
  - `r.use_yn = 'Y'`
  - `phl.perm_oid IN (:permOidList)`
- **특징**: `perm_hash_oid IS NULL` 조건 없음
- **공개 메뉴 포함 여부**: 미포함

#### `query.am.menu.public`
- **목적**: 공개 메뉴 전용 조회
- **조건**:
  - `r.use_yn = 'Y'`
  - `r.res_type = 'MENU'`
  - `r.perm_hash_oid IS NULL`
- **특징**: `client_oid` 조건이 주석 처리되어 있음
- **공개 메뉴 포함 여부**: 전체 (공개 메뉴 전용)

#### `query.am.menu.with.perm.list.public`
- **목적**: 공개 메뉴 + 퍼미션 메뉴 통합 조회
- **조건**:
  - 공개 메뉴 파트: `r.use_yn = 'Y'`, `r.res_type = 'MENU'`, `r.perm_hash_oid IS NULL`
  - 퍼미션 메뉴 파트: `p.use_yn = 'Y'`, `r.use_yn = 'Y'`, `r.res_type = 'MENU'`, `p.oid IN (:permOidList)`
- **결합 방식**: `UNION ALL`
- **특징**:
  - `client_oid` 조건이 주석 처리되어 있음
  - `DISTINCT` 없음 → 중복 가능성 있음
- **정렬**: `ORDER BY sort_order`

---

### 2.2 Java 서비스 (`DefaultAmResourceService.java`)

#### `savePermList(String oid, List<String> permList)` 메서드
```java
if(permList == null || permList.isEmpty()) {
    if(StringCheck.isNotEmpty(permHashOid, true)) {
        // perm hash가 있었다가 모두 지웠을 경우 빈문자열 입력 
        dto = dto.toBuilder()
                .permHashOid("")
                .build();
        return edit(dto);
    }
}
```

- **동작**: `permList`가 비어있고 이전에 `permHashOid`가 설정되어 있었다면 빈 문자열(""")로 설정
- **DB 저장**: JPA에서 빈 문자열은 NULL로 저장될 가능성이 높음 (DB 설정에 따라 다름)
- **의미**: 퍼미션 목록이 비어있으면 공개 메뉴로 전환

#### `listMenuByPerms()` 메서드
- `repository.listMenuByPerms(perms)` 호출
- `repository.listMenuByPerms(clientOid, perms)` 호출
- 납독적인 `query.am.menu.with.perm.list.public` SQL 실행

---

### 2.3 퍼미션 해시 서비스

#### `DefaultAmPermHashService.java`
- `save()` 메서드에서 퍼미션 목록의 해시 코드 생성
- `getByHashCode()`로 중복 퍼미션 조합 방지
- 공개 메뉴(`perm_hash_oid IS NULL`)와는 직접적인 관련 없음

#### `DefaultAmPermHashListService.java`
- 퍼미션 해시 목록 관리
- 공개 메뉴와는 직접적인 관련 없음

---

## 3. 정책 확정

### 3.1 공개 메뉴 정의

| 항목 | 확정 내용 |
|------|-----------|
| **정의** | `perm_hash_oid IS NULL`인 리소스를 공개 메뉴로 간주 |
| **생성 방법** | 관리자가 리소스의 퍼미션 목록을 비워 저장하면 공개 메뉴로 전환 |
| **전환 로직** | `DefaultAmResourceService.savePermList()`에서 `permList`가 비어있으면 `permHashOid`를 빈 문자열로 설정 |

### 3.2 `useYn` 조건 적용 여부

| 항목 | 확정 내용 |
|------|-----------|
| **적용 여부** | **적용** |
| **조건** | `use_yn = 'Y'` |
| **의미** | 비활성(`use_yn = 'N'`)인 공개 메뉴는 조회 결과에서 제외 |
| **SQL 적용 현황** | 모든 공개 메뉴 관련 SQL에 적용됨 |

### 3.3 `clientOid` 조건 적용 여부

| 항목 | 확정 내용 |
|------|-----------|
| **적용 여부** | **미적용 (주석 처리)** |
| **현재 상태** | 모든 공개 메뉴 SQL에서 `client_oid` 조건이 주석 처리되어 있음 |
| **의미** | 현재는 회사별 클라이언트 구분 없이 모든 공개 메뉴가 조회됨 |
| **노트** | 필요 시 별도 이슈로 `client_oid` 조건 활성화 검토 |

### 3.4 공개 메뉴와 퍼미션 메뉴 중복 처리

| 항목 | 확정 내용 |
|------|-----------|
| **중복 가능성** | **있음** |
| **원인** | `query.am.menu.with.perm.list.public`에서 `UNION ALL` 사용 (DISTINCT 없음) |
| **시나리오** | 공개 메뉴가 퍼미션 메뉴와 동시에 존재할 수 있음 |
| **정책** | 중복 메뉴는 `oid` 기준으로 제거하여 하나만 반환 |

### 3.5 통합 정렬 기준

| 항목 | 확정 내용 |
|------|-----------|
| **정렬 기준** | `sort_order` ASC |
| **적용 SQL** | `query.am.menu.with.perm.list.public` |
| **의미** | 공개 메뉴와 퍼미션 메뉴를 통합하여 `sort_order` 순으로 정렬 |

### 3.6 SQL 계약 요약

| SQL 키 | 입력 파라미터 | 공개 메뉴 조건 | `useYn` | `clientOid` | 중복 처리 |
|--------|--------------|----------------|---------|-------------|-----------|
| `query.am.resource.with.user` | `:permOidList` | `perm_hash_oid IS NULL` | `use_yn = 'Y'` | 주석 처리 | DISTINCT |
| `query.am.resource.with.perm.list` | `:permOidList` | 미포함 | `use_yn = 'Y'` | 주석 처리 | DISTINCT |
| `query.am.menu.public` | 없음 | `perm_hash_oid IS NULL` | `use_yn = 'Y'` | 주석 처리 | 없음 |
| `query.am.menu.with.perm.list.public` | `:permOidList` | `perm_hash_oid IS NULL` | `use_yn = 'Y'` | 주석 처리 | UNION ALL (중복 가능) |

---

## 4. 확인 사항

### 4.1 `am_issue_04.md`와의 충돌 여부

- `am_issue_04.md`에서 다루는 기간(`startTime`, `endTime`) 정책은 리소스 테이블(`now_am_resource`)에 직접 적용되지 않음
- 리소스는 `use_yn`으로 활성/비활성을 관리하므로 충돌 없음
- ✅ **충돌 없음**

### 4.2 주의사항

1. **빈 문자열 vs NULL**: `DefaultAmResourceService.savePermList()`에서 빈 문자열(""")로 설정하지만, DB에 실제로 NULL로 저장되는지는 DB 설정 및 JPA 구현체에 따라 다를 수 있음
2. **중복 메뉴**: `query.am.menu.with.perm.list.public`에서 `UNION ALL` 사용으로 인해 동일 메뉴가 중복될 수 있음
3. **client_oid 미적용**: 현재 공개 메뉴는 회사별 구분 없이 전체 조회됨

---

## 5. 다음 단계

단계 2에서 다음 문서를 작성합니다:
1. `docs/reference/now-am/public-menu.md` - 공개 메뉴 운영 정책 문서
2. `docs/reference/now-am/public-menu-sql.md` - 공개 메뉴 SQL 계약 문서

---

## 6. 승인 요청

단계 1 분석 결과와 확정된 정책을 검토하신 후 승인 부탁드립니다. 승인 후 단계 2(문서 작성)를 진행하겠습니다.
