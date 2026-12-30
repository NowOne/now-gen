# 구현 계획서 — JPA Entity 기반 DBML 현행화 — #68 (구현)

본 문서는 `task_m100_68.md` (수행 계획서)에 정의된 작업을 **단일 통합 1단계**로 구체화한 **구현 계획서**입니다.

## 0. 매핑

| 수행 계획서 | 본 구현 계획서 |
|---|---|
| §1 기본 정보 | 동일 |
| §2 작업 목표 | §1 단계별 목표 |
| §3 작업 범위 | §2 단계별 작업 단위 |
| §3.6 수락 기준 | §4 단계별 완료 기준 |
| §4 설계 및 제약 | §3 단계별 상세 절차 (디자인 정책) |
| §5 구현 단계 개요 | §3 단계별 상세 절차 (작업 순서) |
| §6 검증 계획 | §5 단계별 검증 |
| §7 리스크 | §6 단계별 리스크 |

## 1. 단계별 목표

| 단계 | 핵심 목표 | 산출물 | 비고 |
|---|---|---|---|
| Stage 1 | 8개 도메인의 JPA Entity(46개)를 분석하여 8개 DBML 파일(`docs/db/dbml/*.dbml`)을 1:1 거울 수준으로 현행화 | 8개 DBML 파일 | Ref/Index/Default/Note/AbstractEntity 상속 컬럼/헤더 표준 형식 모두 반영 |
| 최종 | 최종 보고서 + todo 갱신 | `aiworks/report/2026_10/task_m100_68_report.md`, `aiworks/todos/2026_10/todo_20261020.md` | `git status` 미커밋 0건 |

## 2. 단계별 작업 단위

### 2-A. Stage 1 — 8개 도메인 × 8개 DBML

대상: `docs/db/dbml/{am,corp,ct,flm,hr,login,share,sync}.dbml` (8개)

#### 2-A-1. `am.dbml` (10 entity)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | `share.dbml` 표준 형식(도메인 책임 / 관련 문서 / 엔티티 매핑 / 컨벤션 / 외부 노출) 적용 |
| 10개 Table | 각 entity(`AmRoleEntity`/`AmRoleSubjectEntity`/`AmRolePermEntity`/`AmPermEntity`/`AmPermSubjectEntity`/`AmPermSubjectCondEntity`/`AmResourceEntity`/`AmPermHashEntity`/`AmPermHashListEntity`/`AmEntityHashEntity`)와 1:1 대조, 컬럼 누락 보정 |
| 상속 컬럼 | 모든 Table에 `AbstractEditEntity`+`AbstractEntity` 상속 컬럼(`insert_user/insert_time/update_user/update_time/item_status/delete_user/delete_time`) 누락 여부 검증 |
| Ref | 기존 9개 Ref 검증 + 누락 Ref 보강 (필드명이 `xxxOid`이고 Java 타입이 다른 Entity인 경우 추가) |
| Index | entity `@Table(indexes=…)`와 DBML `Indexes { … }` 정합 |
| 마지막 | "문서 이력" 표 추가 (1.0 / 2026-10-20 / AI 현행화) |

#### 2-A-2. `corp.dbml` (3 entity, multi-tenant)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | 표준 형식 적용. multi-tenant entity 분리(`now-corp-persistence-jpa-entity`, `…-entity-schema`) 명시 |
| 3개 Table (`now_corp_company`, `now_corp_group`, `now_corp_schema`) | 두 모듈의 entity를 union으로 통합 컬럼 집합 산출. 한쪽에만 있는 컬럼은 `[note: '… 한정']` 표기 |
| 상속 컬럼 | 모든 Table에 `AbstractEditEntity`+`AbstractEntity` 상속 컬럼 검증 |
| Ref | 기존 3개 Ref 검증 + 누락 Ref 보강 |
| Index | entity ↔ DBML 정합 |
| 마지막 | "문서 이력" 표 추가 |

#### 2-A-3. `ct.dbml` (3 entity)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | 표준 형식 적용 |
| 3개 Table (`CtClientEntity`, `CtClientUriEntity`, `CtClientUserEntity`) | 1:1 대조, 컬럼 보정 |
| 상속 컬럼 | 검증 |
| Ref | 기존 2개 Ref 검증 + 보강 (예: `client_oid` cross-domain은 제외) |
| Index | 정합 검증 |
| 마지막 | "문서 이력" 표 추가 |

#### 2-A-4. `flm.dbml` (8 entity)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | 표준 형식 적용 |
| Table 수 불일치 처리 | 기존 DBML은 11 Table이지만 entity는 8개. 매핑 불가 Table 식별 후 작업지시자에게 보고, 현행화 대상에서 제외하고 `[현행화 미대상]` note 추가 |
| 8개 Table | entity 1:1 대조, 컬럼 보정 |
| 상속 컬럼 | 검증 |
| Ref | 기존 6개 Ref 검증 + 보강 |
| Index | 정합 검증 |
| 마지막 | "문서 이력" 표 추가 |

#### 2-A-5. `hr.dbml` (5 entity)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | 표준 형식 적용 |
| 5개 Table (`HrGroupEntity`/`HrGroupMetaEntity`/`HrGroupUserEntity`/`HrUserEntity`/`HrUserMetaEntity`) | `HrGroupEntity`는 `AbstractTreeEntity` 상속 → `parent_oid/full_path/sort_order/node_depth` 4개 컬럼 검증 |
| 상속 컬럼 | `AbstractEditEntity`+`AbstractEntity` + `AbstractTreeEntity` 컬럼 검증 |
| Ref | 기존 5개 Ref 검증 + 보강. `HrGroupEntity.parent_oid` → self Ref 정의 |
| Index | 정합 검증 |
| 마지막 | "문서 이력" 표 추가 |

#### 2-A-6. `login.dbml` (5 entity, multi-tenant)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | 표준 형식 적용. multi-tenant entity 분리 명시 |
| 5개 Table | `now-login-persistence-jpa-entity`와 `…-entity-schema` 모듈의 entity를 union으로 통합. 한쪽에만 있는 컬럼은 출처 note 명시. **build 폴더 entity는 무시** |
| 상속 컬럼 | 검증 |
| Ref | 기존 3개 Ref 검증 + 보강 |
| Index | 정합 검증 |
| 마지막 | "문서 이력" 표 추가 |

#### 2-A-7. `share.dbml` (9 entity)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | (이미 표준 형식 적용됨) — 현행화 일자/내용만 갱신 |
| 9개 Table | entity(`ShareConfigEntity`/`ShareCodeEntity`/`ShareGroupEntity`/`ShareAuthCodeEntity`/`ShareServerKeyEntity`/`ShareIpFilterEntity`/`ShareHistoryEntity`/`ShareDbCacheEntity`/`ShareSolidCacheEntity`)와 1:1 대조 |
| `AbstractTreeEntity` 상속 | `ShareGroupEntity` → `parent_oid/full_path/sort_order/node_depth` 컬럼 검증 |
| `AbstractSolidCacheEntity` 상속 | `ShareDbCacheEntity`, `ShareSolidCacheEntity` → `cache_id/key_hash/cache_key/cache_group/cache_value/byte_size/expires_at` 컬럼 검증 |
| Ref | 기존 8개 Ref 검증 + 보강. `ShareGroupEntity.parent_oid` → self Ref 정의 |
| Index | 정합 검증 |
| 마지막 | "문서 이력" 표 추가 (현행화 일자만 갱신) |

#### 2-A-8. `sync.dbml` (3 entity)

| 변경 위치 | 작업 내용 |
|---|---|
| 헤더 | 표준 형식 적용 |
| 3개 Table (`SyncConnectorEntity`/`SyncRunEntity`/`SyncSourceMappingEntity`) | 1:1 대조, 컬럼 보정 |
| 상속 컬럼 | 검증 |
| Ref | **신규 정의**. entity 필드명 `xxxOid` 패턴 + Java 타입이 다른 Entity인 경우 모두 추가. cross-domain(`compOid` 등)은 제외 |
| Index | 정합 검증 |
| 마지막 | "문서 이력" 표 추가 |

### 2-B. 최종 — 보고서 및 todo

| 산출물 | 위치 | 내용 |
|---|---|---|
| 최종 보고서 | `aiworks/report/2026_10/task_m100_68_report.md` | 작업 요약, 도메인별 결과, AC 충족 현황, 발견 이슈, 후속 작업 제안 |
| 오늘 할일 갱신 | `aiworks/todos/2026_10/todo_20261020.md` | 이슈 #68 행의 "상태" 컬럼 = "완료", 비고에 보고서 경로/브랜치/커밋 해시 추가 |

## 3. 단계별 상세 절차

### Stage 1 상세 절차 (8개 도메인)

| 순서 | 작업 | 산출/검증 |
|---|---|---|
| 1-1 | `am` 도메인: 10 entity 읽기 → 컬럼/Index/Ref 매핑 → `am.dbml` 현행화 | `grep "^Table " docs/db/dbml/am.dbml` = 10 |
| 1-2 | `corp` 도메인: entity + entity-schema union → `corp.dbml` 현행화 (출처 note 명시) | Table 3, Ref ≥ 3 |
| 1-3 | `ct` 도메인: 3 entity → `ct.dbml` 현행화 | Table 3, Ref ≥ 2 |
| 1-4 | `flm` 도메인: 8 entity → `flm.dbml` 현행화. 매핑 불가 Table 식별 후 작업지시자 보고 | Table ≥ 8, 매핑 불가 Table 식별 |
| 1-5 | `hr` 도메인: 5 entity → `hr.dbml` 현행화. `AbstractTreeEntity` 컬럼 검증 | Table 5, Ref ≥ 5 |
| 1-6 | `login` 도메인: entity-schema 우선 union → `login.dbml` 현행화 (출처 note 명시, build 폴더 제외) | Table 5, Ref ≥ 3 |
| 1-7 | `share` 도메인: 9 entity → `share.dbml` 정합성 검증 (헤더 형식은 이미 표준) | Table 9, Ref ≥ 8 |
| 1-8 | `sync` 도메인: 3 entity → `sync.dbml` 현행화 (Ref 신규 정의) | Table 3, Ref ≥ 1 |
| 1-9 | 8개 DBML 전체 검증 (grep AC) | AC-1 ~ AC-13 |
| 1-10 | UTF-8 손실 검사 (8개 파일 모두) | `python3 -c "...count U+FFFD..."` = 0 |
| 1-11 | Stage 1 보고서 작성 (`aiworks/working/2026_10/task_m100_68_stage1.md`) | AC-14 |
| 1-12 | 작업지시자 승인 요청 | 승인 대기 |
| 1-13 | 승인 후 커밋 (`local/task68` 브랜치) | AC-15 |

### 최종 절차

| 순서 | 작업 | 산출/검증 |
|---|---|---|
| F-1 | `aiworks/report/2026_10/task_m100_68_report.md` 작성 | 파일 존재 |
| F-2 | `aiworks/todos/2026_10/todo_20261020.md` 상태 갱신 | grep "완료" |
| F-3 | `git status --short` 확인 (수정 파일만 표시, 신규 파일 0건) | AC-15 |
| F-4 | 작업지시자 최종 승인 요청 → 승인 후 커밋 | 승인 |

## 4. 단계별 완료 기준

### Stage 1 완료 기준

#### 공통 (모든 DBML 파일)

- [ ] 헤더에 `도메인 책임` / `관련 문서` / `엔티티 매핑` / `컨벤션` / `외부 노출` 5블록 존재
- [ ] 모든 Table에 `Note: '…'` (테이블 설명)이 존재
- [ ] 모든 Table의 PK 컬럼(`oid`)이 `[pk]`로 명시
- [ ] 모든 Table이 `AbstractEditEntity`+`AbstractEntity` 상속 컬럼(`insert_user/insert_time/update_user/update_time/item_status/delete_user/delete_time`) 보유
- [ ] 계층형 entity(`AbstractTreeEntity` 상속)는 `parent_oid/full_path/sort_order/node_depth` 보유
- [ ] 모든 unique 인덱스가 `[unique, name: 'uk_…']`로, 일반 인덱스는 `[name: 'idx_…']`로 표현
- [ ] `not null` 컬럼은 `[not null]`로 명시 (entity `nullable = false` 기준)
- [ ] 컬럼 길이(`length`)가 `varchar(N)`으로 반영
- [ ] `default` 값은 `[default: …]`로 반영 (`@ColumnDefault` 또는 `columnDefinition`)
- [ ] Ref 정의(`Ref: … > …`)는 JPA 매핑과 1:1 일치 (sync.dbml은 신규 정의, 나머지는 보강)
- [ ] 파일 끝에 "문서 이력" 표 존재 (1.0 / 2026-10-20 / AI)
- [ ] UTF-8 손실 문자(U+FFFD) 0건

#### 도메인별

- [ ] `am.dbml`: Table 10, Ref ≥ 9
- [ ] `corp.dbml`: Table 3, Ref ≥ 3, 출처 note 명시
- [ ] `ct.dbml`: Table 3, Ref ≥ 2
- [ ] `flm.dbml`: Table ≥ 8, 매핑 불가 Table 식별 후 보고
- [ ] `hr.dbml`: Table 5, Ref ≥ 5
- [ ] `login.dbml`: Table 5, Ref ≥ 3, 출처 note 명시, build 폴더 제외
- [ ] `share.dbml`: Table 9, Ref ≥ 8
- [ ] `sync.dbml`: Table 3, Ref ≥ 1 (신규 정의)

### 최종 완료 기준

- [ ] `task_m100_68_report.md` 작성 완료
- [ ] `todo_20261020.md`의 이슈 #68 행 "상태" 컬럼 = "완료"
- [ ] `git status --short` 결과 8개 DBML 수정 + 보고서/plan/impl 신규 파일 (커밋 직전 상태)
- [ ] `git diff --stat docs/db/dbml/` 결과 비어있지 않음 (실제 변경 발생)
- [ ] AC-11, AC-12, AC-14, AC-15 충족

## 5. 단계별 검증

### Stage 1 검증 명령

```bash
# 8개 파일에 대해 공통 검증
for f in docs/db/dbml/{am,corp,ct,flm,hr,login,share,sync}.dbml; do
  echo "=== $f ==="
  grep -c "^Table " "$f" | xargs echo "Table:"
  grep -c "^Ref:" "$f" | xargs echo "Ref:"
  grep -c "문서 이력" "$f" | xargs echo "문서이력:"
  grep -c "도메인 책임" "$f" | xargs echo "헤더:"
done

# AbstractEntity 상속 컬럼 (모든 Table에 존재해야 함)
for col in "insert_user" "insert_time" "update_user" "update_time" "item_status" "delete_user" "delete_time"; do
  for f in docs/db/dbml/{am,corp,ct,flm,hr,login,share,sync}.dbml; do
    cnt=$(grep -c "$col varchar" "$f")
    if [ "$cnt" -lt 1 ]; then
      echo "MISSING: $col in $f"
    fi
  done
done

# UTF-8 손실 검사
for f in docs/db/dbml/{am,corp,ct,flm,hr,login,share,sync}.dbml; do
  python3 -c "import sys; data=open(sys.argv[1],'rb').read(); print('$f:', data.count(b'\xef\xbf\xbd'))" "$f"
done
```

### 최종 검증 명령

```bash
git status --short
git diff --stat docs/db/dbml/
ls aiworks/report/2026_10/task_m100_68_report.md
ls aiworks/plans/2026_10/task_m100_68*.md
ls aiworks/working/2026_10/task_m100_68_stage1.md
```

| 검증 항목 | 검증 방법 |
|---|---|
| 8개 도메인 모두 수정 발생 | `git diff --stat docs/db/dbml/` |
| PK 일관성 (`oid varchar(50) [pk]`) | grep |
| Ref 정합성 | 도메인별 grep |
| 문서 이력 추가 (8개 모두) | grep |
| 헤더 표준 형식 | grep `도메인 책임` |
| AbstractEntity 상속 컬럼 | grep 루프 |
| 신규 파일 0건 (DBML) | git status |
| UTF-8 무결성 | python3 |

## 6. 단계별 리스크

| 단계 | 리스크 | 영향 | 대응 |
|---|---|---|---|
| Stage 1 | `flm` DBML의 Table 11개 ↔ entity 8개 불일치 | 매핑 불가 Table 발생 | 작업지시자에게 즉시 보고, 현행화 대상에서 제외하고 note 표시 |
| Stage 1 | `corp`/`login` multi-tenant entity-schema와 entity 중복 정의 | 컬럼 누락 또는 잘못된 출처 | entity-schema 우선, 한쪽에만 있는 컬럼은 출처 note 명시 |
| Stage 1 | `AbstractEntity` 상속 컬럼이 누락된 Table 발견 | 표준 위반 | 모든 Table에 상속 컬럼 7개를 강제 검증 |
| Stage 1 | `AbstractTreeEntity` 상속 컬럼 누락 | 트리 구조 표준 위반 | `HrGroupEntity`, `ShareGroupEntity` 등 트리 entity 검증 |
| Stage 1 | `sync.dbml` Ref 신규 정의 시 cross-domain FK 포함 | 도메인 DBML 경계 침범 | `compOid`/`clientOid` 등 cross-domain FK는 Ref 정의에서 제외 |
| Stage 1 | 컬럼 정렬/공백 차이로 diff noise 과다 | 리뷰 어려움 | 기존 정렬 스타일 유지, 신규 컬럼은 가장 긴 컬럼명에 맞춰 정렬 |
| Stage 1 | UTF-8 손실 문자(`U+FFFD`) 발생 (한글 주석) | 문서 손상 | edit 도구 사용 후 `python3` 검증, 손실 발견 시 즉시 복구 |
| Stage 1 | 작업 중 plan에 없는 entity 추가/변경 발견 | 누락 | 작업 중단, 작업지시자 보고, stage 보고서에 "추가 발견 사항" 기록 |
| 최종 | 커밋 시 메시지 컨벤션 위반 | 히스토리 관리 | `[docs] task_m100_68: ...` 형식 사용 |

## 7. 작업 순서 요약 (체크리스트)

```
□ Stage 1
  □ 1-1 am.dbml (10 entity)
  □ 1-2 corp.dbml (3 entity, multi-tenant)
  □ 1-3 ct.dbml (3 entity)
  □ 1-4 flm.dbml (8 entity, Table 불일치 처리)
  □ 1-5 hr.dbml (5 entity, AbstractTreeEntity)
  □ 1-6 login.dbml (5 entity, multi-tenant)
  □ 1-7 share.dbml (9 entity, AbstractTreeEntity/AbstractSolidCacheEntity)
  □ 1-8 sync.dbml (3 entity, Ref 신규 정의)
  □ 1-9 전체 검증 (grep/git)
  □ 1-10 UTF-8 손실 검사
  □ 1-11 Stage 1 보고서 작성 (aiworks/working/2026_10/task_m100_68_stage1.md)
  □ 1-12 작업지시자 승인 요청
  □ 1-13 승인 후 커밋

□ 최종
  □ F-1 task_m100_68_report.md 작성
  □ F-2 todo_20261020.md 갱신
  □ F-3 git status --short (신규 파일 0건)
  □ F-4 작업지시자 최종 승인
  □ F-5 승인 후 커밋
```

---

**작성일**: 2026-10-20
**작성자**: AI Agent
**상태**: 작업지시자 승인 대기