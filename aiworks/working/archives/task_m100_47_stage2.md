# 단계 2 완료 보고서: 문서 초안 작성

## 1. 작업 정보

| 항목 | 내용 |
|------|------|
| **이슈 번호** | #47 |
| **단계** | 단계 2: 문서 초안 작성 |
| **상태** | 완료 |
| **브랜치** | `local/task47` |

---

## 2. 작성 문서

### 2.1 공개 메뉴 운영 정책 문서

| 항목 | 내용 |
|------|------|
| **파일 경로** | `docs/reference/now-am/public-menu.md` |
| **목적** | 공개 메뉴의 운영 정책, 생성 방법, 주의사항 정리 |

**주요 내용:**
- 공개 메뉴 정의: `perm_hash_oid IS NULL`
- 생성 방법: 관리자가 퍼미션 목록 비우기
- `useYn` 조건: `use_yn = 'Y'` 적용
- `clientOid` 조건: 미적용 (주석 처리)
- 중복 처리: `UNION ALL`로 인한 중복 가능성
- 정렬 기준: `sort_order` ASC
- 관리자/개발자/운영 주의사항

### 2.2 공개 메뉴 SQL 계약 문서

| 항목 | 내용 |
|------|------|
| **파일 경로** | `docs/reference/now-am/public-menu-sql.md` |
| **목적** | 관련 SQL 쿼리의 입력·출력 계약 정의 |

**주요 내용:**
- 4개 SQL 키 상세 분석:
  - `query.am.resource.with.user`
  - `query.am.resource.with.perm.list`
  - `query.am.menu.public`
  - `query.am.menu.with.perm.list.public`
- 각 SQL의 입력 파라미터, WHERE 조건, 결과셋 정의
- SQL 계약 요약표
- 테스트 기대값 4가지 시나리오 정의

---

## 3. 테스트 기대값 확정 (am_issue_10.md용)

| 시나리오 | 조건 | SQL | 기대 결과 |
|----------|------|-----|-----------|
| 시나리오 1 | 메뉴 A: `perm_hash_oid IS NULL`, `use_yn = 'Y'` | `query.am.menu.public` | 메뉴 A 포함 |
| 시나리오 2 | 메뉴 B: `perm_hash_oid IS NULL`, `use_yn = 'N'` | `query.am.menu.public` | 메뉴 B 제외 |
| 시나리오 3 | 메뉴 C: 공개+퍼미션 중복 | `query.am.menu.with.perm.list.public` | 중복 가능 (2번 나타남) |
| 시나리오 4 | 메뉴 D: 퍼미션 메뉴 | `query.am.menu.with.perm.list.public` | 메뉴 D 포함 |

---

## 4. 다음 단계

단계 3에서 다음 작업을 수행합니다:
1. 작성된 문서의 정책 일관성 검토
2. `am_issue_04.md`와의 충돌 여부 최종 확인
3. 문서 최종 확정

---

## 5. 승인 요청

단계 2 문서 작성을 완료했습니다. 검토 후 승인 부탁드립니다. 승인 후 단계 3(문서 검토 및 확정)을 진행하겠습니다.
