# 최종 결과 보고서: now-am 공개 메뉴 정책 및 SQL 계약 확정

## 1. 기본 정보

| 항목 | 내용 |
|------|------|
| **이슈 번호** | #47 |
| **마일스톤** | V1.0.0 (m100) |
| **대상 도메인** | `now-am` |
| **작업 유형** | 운영 정책 확정 및 문서화 |
| **브랜치** | `local/task47` |
| **상태** | 완료 |

---

## 2. 작업 요약

`now-am` 도메인의 공개 메뉴(`perm_hash_oid IS NULL`) 정책과 SQL 계약을 확정하고 문서화했습니다. 관리자가 의도치 않게 메뉴를 공개하는 것을 방지하기 위한 운영 정책과 SQL 조건을 명확히 정의했습니다.

---

## 3. 수행 단계 및 산출물

| 단계 | 내용 | 산출물 | 상태 |
|------|------|--------|------|
| **단계 1** | 소스 상세 분석 및 정책 결정 | `aiworks/working/task_m100_47_stage1.md` | 완료 |
| **단계 2** | 문서 초안 작성 | `docs/reference/now-am/public-menu.md`, `docs/reference/now-am/public-menu-sql.md` | 완료 |
| **단계 3** | 문서 검토 및 확정 | `aiworks/working/task_m100_47_stage3.md` | 완료 |

---

## 4. 최종 산출물

### 4.1 공개 메뉴 운영 정책 문서

**파일**: `docs/reference/now-am/public-menu.md`

**주요 내용**:
- 공개 메뉴 정의: `perm_hash_oid IS NULL`
- 생성 방법: 관리자가 퍼미션 목록 비워 저장
- 운영 정책: `useYn`, `clientOid`, 중복 처리, 정렬 기준
- 관리자/개발자/운영 주의사항

### 4.2 공개 메뉴 SQL 계약 문서

**파일**: `docs/reference/now-am/public-menu-sql.md`

**주요 내용**:
- 4개 SQL 키 상세 계약:
  - `query.am.resource.with.user`
  - `query.am.resource.with.perm.list`
  - `query.am.menu.public`
  - `query.am.menu.with.perm.list.public`
- 입력 파라미터, WHERE 조건, 결과셋 정의
- 테스트 기대값 4가지 시나리오

---

## 5. 확정된 핵심 정책

### 5.1 공개 메뉴 정의

| 항목 | 확정 내용 |
|------|-----------|
| **조건** | `perm_hash_oid IS NULL` |
| **리소스 유형** | `res_type = 'MENU'` |
| **생성 방법** | 관리자가 퍼미션 목록 비워 저장 |

### 5.2 운영 정책

| 항목 | 정책 | 적용 SQL |
|------|------|----------|
| **`useYn`** | `use_yn = 'Y'` 적용 | 전체 |
| **`clientOid`** | 미적용 (주석 처리) | 전체 |
| **중복 처리** | `UNION ALL`로 중복 가능 | `query.am.menu.with.perm.list.public` |
| **정렬** | `sort_order` ASC | `query.am.menu.with.perm.list.public` |

### 5.3 SQL 계약 요약

| SQL 키 | 공개 메뉴 | `useYn` | 중복 처리 | 정렬 |
|--------|----------|---------|-----------|------|
| `query.am.resource.with.user` | 포함 | 적용 | DISTINCT | `res_type`, `res_ref_oid` |
| `query.am.resource.with.perm.list` | 미포함 | 적용 | DISTINCT | `sort_order` |
| `query.am.menu.public` | 전체 | 적용 | 없음 | 없음 |
| `query.am.menu.with.perm.list.public` | 포함 | 적용 | UNION ALL | `sort_order` |

---

## 6. 테스트 기대값 (am_issue_10.md용)

| 시나리오 | 조건 | 기대 결과 |
|----------|------|-----------|
| **시나리오 1** | `perm_hash_oid IS NULL`, `use_yn = 'Y'` | 결과셋에 포함 |
| **시나리오 2** | `perm_hash_oid IS NULL`, `use_yn = 'N'` | 결과셋에 제외 |
| **시나리오 3** | 공개+퍼미션 메뉴 중복 | 2번 나타날 수 있음 |
| **시나리오 4** | 퍼미션 메뉴 | 결과셋에 포함 |

---

## 7. 수용 기준 충족 여부

| 수용 기준 | 충족 여부 | 산출물 |
|-----------|----------|--------|
| 공개 메뉴 생성 조건과 운영 의미 문서화 | 충족 | `docs/reference/now-am/public-menu.md` |
| 공개 메뉴 관련 SQL 계약 정의 | 충족 | `docs/reference/now-am/public-menu-sql.md` |
| 공개 메뉴와 퍼미션 메뉴 중복 처리 정책 결정 | 충족 | 중복 가능성 문서화 |
| `am_issue_10.md` 테스트 기대값 확정 | 충족 | 4가지 시나리오 정의 |
| `am_issue_04.md`와 충돌 없음 | 충족 | 기간 정책과 무관함 확인 |

---

## 8. 의존 관계

- **선행**: `am_issue_04.md`와 충돌 없음 확인
- **후속**: `am_issue_10.md`에서 테스트 기대값 사용

---

## 9. 리스크 및 권장사항

### 9.1 확인된 리스크

| 리스크 | 영향 | 권장 대응 |
|--------|------|-----------|
| 관리자 설정 실수로 공개 메뉴 생성 | 보안 | UI에서 공개 메뉴 전환 시 경고 메시지 표시 (별도 UI 이슈) |
| `UNION ALL`로 인한 중복 메뉴 | 데이터 일관성 | 서비스 레이어에서 `oid` 기준 중복 제거 |
| 빈 문자열 vs NULL | DB 의존성 | DB 스키마에서 `perm_hash_oid` NULL 처리 방식 확인 |

### 9.2 후속 권장사항

1. **UI 개선**: 관리자 화면에서 공개 메뉴 상태를 명확히 표시하고, 퍼미션 목록 비울 시 경고 메시지 표시
2. **중복 제거**: `DefaultAmResourceService.listMenuByPerms()`에서 중복 메뉴 제거 로직 추가 검토
3. **clientOid 적용**: 필요 시 별도 이슈로 `client_oid` 조건 활성화 검토
4. **캐시 무효화**: 공개 메뉴 상태 변경 시 사용자별 메뉴 캐시(`MENU_LIST_`) 무효화 로직 추가 검토

---

## 10. 문서 이력

| 버전 | 날짜 | 작성자 | 변경 내용 |
|------|------|--------|-----------|
| 1.0 | 2026-06-23 | AI | 초안 작성 |

---

## 11. 승인 요청

본 최종 결과 보고서를 검토하신 후 승인 부탁드립니다. 승인 후 Git 커밋을 진행하겠습니다.

---

**참조 문서**:
- `aiworks/plans/task_m100_47.md` - 수행 계획서
- `aiworks/plans/task_m100_47_impl.md` - 구현 계획서
- `aiworks/working/task_m100_47_stage1.md` - 단계 1 완료 보고서
- `aiworks/working/task_m100_47_stage2.md` - 단계 2 완료 보고서
- `aiworks/working/task_m100_47_stage3.md` - 단계 3 완료 보고서
- `docs/reference/now-am/public-menu.md` - 공개 메뉴 운영 정책
- `docs/reference/now-am/public-menu-sql.md` - 공개 메뉴 SQL 계약
