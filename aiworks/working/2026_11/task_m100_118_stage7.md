# Stage 7 완료보고서 — 목록 조회 N+1 제거 (fetch join 허용)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | #118 (github / NowOne/now-msa) · Milestone m100 (V1.0.0) |
| 작업 브랜치 | `local/task118` (커밋 `4a08f52ba` 위에 추가) |
| 작업 유형 / 위험도 | `PERFORMANCE` / `LOW` (CMS 영속 어댑터 1곳, 공통 모듈 무변경) |
| 선행 문서 | `aiworks/working/2026_11/task_m100_118_stage6.md` |

## 2. 현재 단계와 승인 상태

- Hyper-Waterfall: `STAGE_IMPLEMENTING` → `STAGE_REVIEW_PENDING` (구현·측정·회귀 검증 완료)
- 승인 상태: 작업지시자 지시("적용")에 따라 N+1 개선안 적용. **커밋·통합·push·Issue 종료는 승인 대기**.

## 3. 문제 (측정 근거)

`listWithPageByTaxon`·`listWithPageCmsContentTaxon` 은 매핑 루트에 콘텐츠를 JOIN 하되 **fetch join 이 아니어서**,
EAGER 연관(`CmsContentTaxonEntity.cmsContent`) 초기화가 행마다 별도 SELECT 로 일어나고 있었다.

관리자 서버 SQL 로그(`show_sql`) 기준, 매핑 목록 10건 조회 1회:

```
1) select ... from now_cms_cnt_taxon join now_cms_cnt on ... where ... offset ? rows fetch first ? rows only
2) select ... from now_cms_cnt where oid=?      ← 10건 → 10회 반복 (N+1)
3) select count(ccte1_0.oid) ...                ← 페이지가 꽉 찰 때만
```

## 4. 변경 내용

| 파일 | 내용 |
|---|---|
| `CmsContentTaxonJPAdapterRepository.java` | `allowFetchJoin(SearchParam, CriteriaQuery)` override 추가 — 항상 `true` 반환. 매핑→콘텐츠는 ManyToOne(to-one)이라 fetch join 해도 행이 늘지 않아 페이징과 함께 안전하다. **공통 모듈(`AbstractJPAAdapter`)은 변경하지 않았다** |

`AbstractJPAAdapter` 의 기본 정책은 페이징 시 fetch join 을 금지한다(컬렉션 fetch 시 위험). 이 어댑터의
fetch 대상은 to-one 하나뿐이라 해당 어댑터에서만 허용하는 것이 최소 변경이다.

## 5. 검증

### 5.1 SQL 문수 (관리자 서버, 동일한 조회 1회 기준 · 권한 확인 쿼리 포함)

| 조회 | 변경 전 | 변경 후 |
|---|---|---|
| 매핑 목록 10건 (`listWithPageCmsContentTaxon`) | **13** (목록 1 + 콘텐츠 N+1 10 + 카운트 1 + 권한 1) | **3** (목록 1 + 카운트 1 + 권한 1) |
| taxon 콘텐츠 목록 (`listWithPageByTaxonCmsContent`) | 4 (권한 1 + 목록 1 + 콘텐츠 N+1 1 + 분류 조회 1) | 3 (권한 1 + 목록 1 + 분류 조회 1) |

카운트 쿼리는 페이지가 꽉 찰 때만 실행되며(to-one JOIN 이므로 `DISTINCT` 불필요), 변경 후에도 동일하다.

### 5.2 회귀 검증 (관리자 서버 재기작 후)

| 항목 | 결과 |
|---|---|
| 화면 진입 · 트리 자동 선택 | 정상 |
| taxon 필터 | `전체 분류` 선택 → `회사 소개` 1건 / `서비스` 선택 → `기술 블로그` 1건 ✓ |
| 등록 (통합 입력) | `addCmsContentTaxon` 1회 호출 → 등록 직후 목록에 노출 ✓ |
| 매핑 모달 | 행 표시(oid·revOid·taxonOid·sortOrder·상태) 및 Unlink·Change Sort Order 버튼 정상 ✓ |
| 테스트 데이터 정리 | 콘텐츠 `DELETED`, 매핑 `DISABLED` ✓ |

### 5.3 빌드·테스트

| 항목 | 결과 |
|---|---|
| `:now-cms:now-cms-persistence-jpa:test` | BUILD SUCCESSFUL |
| `:now-cms:now-cms-service-default:test` | BUILD SUCCESSFUL |
| `scripts/verify-cms-webui.sh` | PASS 14 / FAIL 0 (웹UI 무변경) |

## 6. 남은 개선 후보 (미적용)

| ID | 내용 | 처리 |
|---|---|---|
| S7-1 | 매핑 모달이 닫혀 있어도 connect/unlink/reorder 성공 시 매핑 그리드를 reload → 불필요한 목록 쿼리 1회 | 작업지시자 지시 대기 |
| S7-2 | "분류 연결 추가" 모달을 열 때마다 활성 분류 전체 재조회 | 분류 수가 적어 영향 미미. 대기 |
| S7-3 | 신규 등록 경로에서 방금 insert 한 콘텐츠·리비전을 재조회(위조 방어) | PK 조회 2회. 유지 권장 |

## 7. 남은 승인 게이트

- Stage 7 완료 승인(본 보고)
- 통합(`local/task118` → `local/devel` → `devel`)·push·Issue #118 종료는 별도 승인
