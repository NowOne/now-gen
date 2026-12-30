# CMS 콘텐츠 메타·리비전·draft/live 포인터 구현 Stage 1 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#94](https://github.com/NowOne/now-msa/issues/94), 마일스톤 `V1.0.0`(`m100`), 브랜치 `local/task94`
- 수행계획서: `aiworks/plans/2026_11/task_m100_94.md` v1 — **승인 완료**
- 구현계획서: `aiworks/plans/2026_11/task_m100_94_impl.md` v1 — **승인 완료**
- Stage 1 착수 승인: 작업지시자 `승인`(2026-11-06). 범위 = **Stage 1 착수 + Stage 1 소스 수정·커밋 허용**
- 기준 커밋: `8037d45dd`(`local/devel`), 브랜치 기준점 `local/devel@8037d45dd`
- Stage 2 착수·커밋은 **별도 승인 전에는 진행하지 않는다.**

## 2. Stage 1 산출물

| 구분 | 파일 | 내용 |
| --- | --- | --- |
| 신규(main) | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/CmsContentGuard.java` | 콘텐츠 상태 전이·포인터 소유권 판정 헬퍼 |
| 신규(test) | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/CmsContentGuardTest.java` | 위 헬퍼 규칙 5개 검증 |
| 신규(test) | `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsJpaTestSupport.java` | H2 + Hibernate 인메모리 스키마 테스트 기반 |
| 신규(test) | `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsContentSchemaBaselineTest.java` | 콘텐츠·리비전 엔티티가 만드는 실제 스키마 기준 증거 |
| 수정 | 없음 | 기존 소스는 변경하지 않았다(§6 부작용 참조) |
| 문서 | `aiworks/working/2026_11/task_m100_94_stage1.md` | 본 보고서 |

## 3. 확정한 계약

### 3.1 재사용 입력 계약 `CmsContentDraft` (`now-cms-cmm`, 2026-11-03 #94 Stage 1 산출물)

리버트에서 살아남은 채 **그대로 재사용**한다. 새로 만들지 않는다.

| 필드 | 타입 | 역할 |
| --- | --- | --- |
| `content` | `CmsContent.Input` | 콘텐츠 메타 입력 |
| `revision` | `CmsContentRevision.Input` | 저장할 새 리비전 입력 |
| `expectedDraftRevOid` | `String` | 편집 시작 시 읽은 draft. 동시 수정 충돌 감지 기준 |

`toDTO(compOid, userOid)`가 **복사하지 않는 값**: `compOid`(서버 소유), `ownerUserOid`(서버 소유), `insertUser`/`updateUser`/`loginOid`(서버 소유), `draftRevOid`/`liveRevOid`(포인터), `cntStatus`(상태), `itemStatus`, `insertTime`/`updateTime`/`deleteUser`/`deleteTime`, 리비전 `oid`/`cntOid`/`versionNo`.

`toDTO`는 `content`/`revision` 중 하나라도 없거나 `compOid`/`userOid`가 비면 `CmException(DATA_VALIDATE_ERROR)`을 던진다. `CmsContentDraftTest` 4건이 이 계약을 검증한다.

### 3.2 상태 전이 판정 (`CmsContentGuard`)

기준은 `now-cms/GLOSSARY.md` §5.2 와 `CmsConst.ContentStatus.ALLOWED_TRANSITIONS` 다.

| 메서드 | 규칙 | 근거 |
| --- | --- | --- |
| `canStartNewDraft(current)` | `DRAFT` 또는 `PUBLISHED` 에서만 true | 자기 전이는 전이 맵에 없으므로 별도 판정. `PUBLISHED → DRAFT` 는 GLOSSARY §5.2 가 허용하는 "새 작업" |
| `canPublish(current)` | `isAllowedTransition(current, PUBLISHED)` → **`REVIEW` 에서만 true** | GLOSSARY §5.2. `DRAFT → PUBLISHED` 는 전이 맵에 없음 |
| `assertLivePointerUnchanged(before, after)` | live 포인터 변경 시 `CmException(DATA_VALIDATE_ERROR)` | 일반 저장 경로는 `live_rev_oid` 를 변경할 수 없음 |

**이번 Stage에서 확정 해석한 사항**: GLOSSARY §5.2 의 전이 맵에는 `REVIEW → DRAFT`(리뷰 반려)와 `ARCHIVED → DRAFT`(복구/재작성)도 들어 있다. 이 두 전이는 각각 리뷰 이력(#75)과 복구 전용 operation 의 몫이므로 **일반 저장 경로에서는 수행하지 않는다**. 일반 저장이 같은 전이를 수행하면 리뷰 이력 없이 리뷰가 취소되고 보관 상태가 조용히 해제되기 때문이다. 이 해석은 구현계획 §2.4 의 승인 내용과 일치하며, Stage 5 의 `now-cms/GLOSSARY.md` 현행화에서 명시한다.

## 4. 기준 증거: 엔티티가 만드는 실제 스키마

`CmsJpaTestSupport`로 H2 인메모리 스키마를 만들고 JDBC 메타데이터로 컬럼·널 가능성을 확인했다.

| 테이블 | 컬럼 수 | 확인된 사실 |
| --- | --- | --- |
| `now_cms_cnt` | 16 | DBML 9개 + 공통 감사 7개. `draft_rev_oid`/`live_rev_oid` 는 NULL 허용, `comp_oid`/`cnt_type`/`cnt_status`/`cnt_title`/`owner_user_oid`/`oid` 는 NOT NULL |
| `now_cms_cnt_rev` | 22 | DBML 15개 + 공통 감사 7개. `cnt_oid`/`cnt_title`/`body_format`/`cnt_body`/`oid`/`comp_oid` 는 NOT NULL |
| 포인터 구분 | - | `draft_rev_oid`·`live_rev_oid` 존재, 구(舊) `rev_oid`·`head_oid` 부재 → DBML v1.4 구조와 일치 |

### 4.1 확인된 DBML 대응 갭 2건

| # | 갭 | DBML | 현재 엔티티 매핑 | 처리 |
| --- | --- | --- | --- | --- |
| 1 | `now_cms_cnt_rev.version_no` | `not null` | `@Column(name="version_no")` 에 `nullable=false` 없음. `@NotNull` 은 Bean Validation 제약이라 DDL 널 가능성에 반영되지 않음 | **Stage 2에서 `persistence-jpa` 엔티티에 반영.** baseline 테스트의 해당 단언을 NOT NULL 로 바꾼다 |
| 2 | `item_status` (전 테이블) | `not null` | 공통 기반 `now-cm-data-jpa` `AbstractEntity` 의 `@Column(name="item_status", length=20)` 에 `nullable=false` 없음 | **#94 범위 밖.** 정정에 `now-cm` 공통 모듈 수정이 필요해 모든 도메인 DDL에 영향을 준다. baseline 테스트에 현재 상태로 고정하고 보고 |

`version_no` 는 서비스 계층에서 항상 서버가 결정해 저장하므로 런타임 NULL 가능성은 낮지만, DB 제약으로 보장하지 못한다는 점이 Stage 2 반영 대상이다.

### 4.2 아직 반영되지 않은 항목 (Stage 2 대상)

- `(cnt_oid, version_no)` UNIQUE `uq_now_cms_cnt_rev_cnt_oid_version_no`
- `now_cms_cnt` 복합 인덱스 4종, `now_cms_cnt_rev` 인덱스 1종
- `body_format` 기본값 `HTML` (서비스 계층 기본값으로 처리)

## 5. 검증 결과

| 시각 | 명령 | 결과 | 근거 |
| --- | --- | --- | --- |
| 2026-11-06 22:16 | `./gradlew :now-cms:now-cms-persistence-jpa:spotlessApply :now-cms:now-cms-service-default:spotlessApply` | BUILD SUCCESSFUL (3s) | 신규 4개 파일 Palantir Java Format 2.100.0 적용 |
| 2026-11-06 22:21 | `./gradlew :now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.dto.CmsContentDraftTest" :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test` | **BUILD SUCCESSFUL** (12s) | `CmsContentDraftTest` 4/4, `CmsContentSchemaBaselineTest` 3/3, `CmsContentGuardTest` 5/5 — **총 12건 통과, 실패 0** |
| 2026-11-06 22:23 | `./gradlew :now-cms:now-cms-persistence-jpa:spotlessCheck :now-cms:now-cms-service-default:spotlessCheck` | BUILD FAILED (기존 위반) | **사전 존재 위반**: `now-cms-persistence-jpa` 6개 + `now-cms-service-default` 4개 생성 파일이 palantir 미포맷. 신규 파일 위반 없음 |
| 2026-11-06 22:24 | `git status --short` / `git diff --check` | PASS (exit 0) | Stage 1 신규 파일 외 변경 없음 |

- 테스트 결과 원본: `now-cms/now-cms-cmm/build/test-results/test/TEST-com.nowone.cms.cmm.dto.CmsContentDraftTest.xml`(tests=4, failures=0), `now-cms/now-cms-persistence-jpa/build/test-results/test/TEST-com.nowone.cms.persistence.jpa.CmsContentSchemaBaselineTest.xml`(tests=3, failures=0), `now-cms/now-cms-service-default/build/test-results/test/TEST-com.nowone.cms.service.impl.CmsContentGuardTest.xml`(tests=5, failures=0).
- **미실행**: `:now-cm:now-cm-gen:test`, 루트 `build`/`test`, GenTest 재실행(금지 규칙). `:now-mvc-server:now-admin-mvc-server:test` 기준선 재확인은 Stage 1에서 GraphQL·UI 변경이 없어 수행하지 않았으며 Stage 4에서 수행한다(§6 부작용 때문).
- `graphify update .` 는 소스 변경이 없어 **미실행**이다.

## 6. 부작용·원복 기록

`spotlessApply` 실행 시 `now-cms-persistence-jpa` 6개·`now-cms-service-default` 4개 **기존 파일이 자동으로 재포맷**되었다(495 insertions / 561 deletions, import 정렬·줄바꿈만 변경, 의미 변경 없음).

- 이 파일들은 Stage 2 대상이며 Stage 1 승인 범위를 벗어난다. **`git checkout --` 로 HEAD 상태로 되돌렸다.**
- 세션 시작 시점에는 작업 트리가 clean 했으므로 사용자 변경이 아니다.
- Stage 2 이후 해당 파일을 실제로 수정할 때는 그 시점에 포맷을 함께 맞추거나, 저장소 전체 포맷 정리를 별도 작업으로 분리한다.
- 참고: `now-cm-webui` `dist/js/nowjs.*.min.js` 재생성 부작용은 Stage 1 검증 명령에서는 발생하지 않았다(해당 모듈 태스크 미실행). Stage 4·5의 관리자 서버 검증에서 재발 가능하므로 구현계획 §5.4의 복원 절차를 적용한다.

## 7. 남은 사항·한계

1. `version_no` NOT NULL, UNIQUE, 인덱스 반영은 Stage 2 대상이다.
2. `item_status` NOT NULL 갭은 `now-cm` 공통 모듈 수정이 필요해 #94 범위 밖이다.
3. `CmsContentEventListener`/`CmsContentRevisionEventListener` 는 여전히 빈 등록이 없다. Stage 1은 이벤트 계약을 바꾸지 않는다.
4. `CmsGraphqlSchemaTest` 기존 실패 2건은 그대로 남아 있다(Stage 4에서 회귀 판정 기준선으로 사용).
5. 멀티테넌트는 Schema-per-Tenant이므로 Stage 1의 H2 검증은 테넌트 격리를 입증하지 않는다.

## 8. 다음 Stage 진입 조건·승인 요청

- **Stage 2 착수 승인**을 요청한다. Stage 2 범위는 구현계획 §4 Stage 2 대로다.
  1. `CmsContentEntity` 인덱스 4종, `CmsContentRevisionEntity` UNIQUE·인덱스·`version_no` NOT NULL 반영
  2. `CmsContentJPARepository` 비관적 잠금 조회, `CmsContentRevisionJPARepository` 이력·최대 버전 조회
  3. persistence SPI 확장과 JPA 어댑터 구현, 콘텐츠 논리 삭제(`item_status='DELETED'`) 반영
  4. `CmsContentRevisionConstraintTest`·`CmsContentRepositoryLockTest` 추가
- **Stage 2 소스 수정·커밋 허용 범위**도 함께 지정해 주십시오.
- Stage 2 결과는 `aiworks/working/2026_11/task_m100_94_stage2.md`에 기록하고, Stage 3 착수는 별도 승인 후 진행한다.
- merge·push·Issue 종료는 수행하지 않는다.
