# #112 compOid 컬럼 제거 및 테넌트=스키마 원칙 재정립 구현계획서

작성일: 2026-11-13 / 대응 수행계획서: `aiworks/plans/2026_11/task_m100_112.md`

## 1. 단계 구성 (3단계)

| Stage | 범위 | 산출물 |
| --- | --- | --- |
| Stage 1 | 선행 작업 정리(DBML·엔티티·리포지토리·서비스·GenTest·GraphQL·UI) + 잔여 코드 정리(공통 트리 서비스, H2 DDL·초기 데이터, 공통 SQL, flm·sync 검색 조건, cms 잔여 인덱스·주석·테스트) | 소스 변경 |
| Stage 2 | 문서 반영(`AGENTS.md` §5, `docs/architecture/multi-tenant.md`, `now-cms/GLOSSARY.md`) + 수행/구현 계획서·todos | 문서 변경 |
| Stage 3 | 컴파일·테스트 검증 + 단계별/최종 결과보고서 | 검증 결과·보고서 |

## 2. Stage 1 — 소스 정리

### 2.1 이미 반영된 항목(선행 커밋 `069e0600` 및 미커밋 작업 트리)

- DBML 전 도메인 `comp_oid` 제거(예외: corp·ct·login)
- am·cms·flm·hr·share·sync 엔티티 `compOid` 필드 제거
- 리포지토리·서비스 `compOid` 인자·검색 조건 제거
- GenTest(am·cms·flm·hr·share) 갱신, GraphQL 스키마(am·hr·share) `compOid` nullable化, UI JS compOid 고정 필터 제거
- H2 `init-<domain>-data.sql` 갱신

### 2.2 잔여 정리(이번 Stage)

| 파일 | 변경 |
| --- | --- |
| `now-cm-gen/.../sync/mvc/Sync*GenTest.java` (3) | `compOid` 필드 정의 삭제 |
| `now-cm-service/.../AbstractTreeService.java` | 미사용 `compOid` 오버로드 2종 삭제(제거된 컬럼 참조) |
| `now-admin-mvc-server/.../sql/h2/db-schema.sql` | `now_hr_user.comp_oid` 삭제 |
| `now-admin-mvc-server/.../dbquery/db.query.common.xml` | `now_hr_user/now_hr_group.comp_oid` 참조 삭제 |
| `now-admin-mvc-server/.../sql/h2/init-data.sql`, `now-corp-webmvc-server/.../sql/h2/*` | 비예외 테이블 INSERT 의 `comp_oid` 컬럼·값 삭제, `now_hr_user.comp_oid` 삭제 |
| `now-flm-service-default/.../DefaultFlmFileService.java` | `addColumn("compOid", …)` 삭제 |
| `now-sync-service-default/.../SyncFlmDocumentSynchronizer.java` | `addColumn("compOid", …)` 삭제 |
| `now-cms-persistence-jpa/.../CmsTaxonEntity.java` | `@Index` 컬럼 목록의 `comp_oid` 제거 |
| cms 서비스·유틸·컨트롤러 주석 | 제거된 컬럼 기준 문장으로 수정 |
| cms 테스트 3종 | 스키마 기대값을 `comp_oid` 없는 기준으로 수정 |

## 3. Stage 2 — 문서

| 파일 | 변경 |
| --- | --- |
| `AGENTS.md` §5 | "테넌트 변경은 항상 스키마 변경" + "테넌트 격리용 `comp_oid` 컬럼 금지(예외 3 도메인)" 항목 추가 |
| `docs/architecture/multi-tenant.md` | §1·§2·§3.2·§4.3(테넌트 변경 처리 절차)·§5.0(예외 도메인)·§5.1·§5.3·§5.6·§11·§12·§13 갱신 |
| `now-cms/GLOSSARY.md` | #112 개정 박스 추가, §4 소유 데이터·§6 테넌트 경계·제약 조합(UNIQUE·인덱스) 현행화 |

## 4. Stage 3 — 검증

```bash
./gradlew compileJava compileTestJava --continue
./gradlew :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test \
          :now-am:now-am-service-default:test :now-hr:now-hr-service-default:test \
          :now-share:now-share-service-default:test :now-sync:now-sync-service-default:test \
          :now-flm:now-flm-service-default:test :now-cm:now-cm-service:test
grep -rn 'comp_oid' --include='*.java' --include='*.sql' --include='*.xml' --include='*.dbml' . | grep -v 'now-corp\|now-ct\|now-login'
```

- **미검증(검증 범위 외)**: 스키마 전환·회사별 라우팅·운영 DB 잠금(`multi-tenant.md` §10)
- **기존 결함**: `now-*-webmvc-server` 의 `DataFetcherExceptionResolverAdapter` 미존재 컴파일 오류는 본 작업과 무관한 기존 결함이며, 해당 모듈 테스트는 실행 불가로 기록한다.
