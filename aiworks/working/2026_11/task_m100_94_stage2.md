# CMS 콘텐츠 메타·리비전·draft/live 포인터 구현 Stage 2 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#94](https://github.com/NowOne/now-msa/issues/94), 마일스톤 `V1.0.0`(`m100`), 브랜치 `local/task94`
- 수행계획서: `aiworks/plans/2026_11/task_m100_94.md` v1 — 승인 완료
- 구현계획서: `aiworks/plans/2026_11/task_m100_94_impl.md` v1 — 승인 완료
- Stage 1 결과 승인 + **Stage 2 착수·소스 수정·커밋 허용**: 작업지시자 `승인`(2026-11-06)
- 이전 단계 커밋: `8dfd3401f`(Stage 1), 기준점 `8037d45dd`
- Stage 3 착수·커밋은 **별도 승인 전에는 진행하지 않는다.**

## 2. Stage 2 산출물

### 2.1 수정 파일 (기존 소스 10개)

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms-persistence-jpa/.../entity/CmsContentEntity.java` | DBML 복합 인덱스 4종을 `@Table(indexes=...)` 로 반영 |
| `now-cms-persistence-jpa/.../entity/CmsContentRevisionEntity.java` | `@Table(uniqueConstraints=...)` 로 `(cnt_oid, version_no)` UNIQUE, 인덱스 1종 반영, `version_no` 에 `nullable=false` |
| `now-cms-persistence-jpa/.../repository/CmsContentJPARepository.java` | `@Lock(PESSIMISTIC_WRITE)` + `@Query` 로 `findByOidForUpdate` 추가 |
| `now-cms-persistence-jpa/.../repository/CmsContentRevisionJPARepository.java` | `findByCntOidOrderByVersionNoAsc`(버전 오름차순 이력), `findMaxVersionNoByCntOid`(최대 버전) 추가 |
| `now-cms-persistence-jpa/.../CmsContentJPAdapterRepository.java` | `getForUpdate`·`updateDraftRevision`·`publishLiveRevision` 구현, `remove` 를 **논리 삭제**로 교체 |
| `now-cms-persistence-jpa/.../CmsContentRevisionJPAdapterRepository.java` | `listByContent`·`findMaxVersionNo` 구현 |
| `now-cms-persistence/.../CmsContentRepository.java` | SPI 3종 추가(잠금 조회·draft 포인터 이동·live 전환) |
| `now-cms-persistence/.../CmsContentRevisionRepository.java` | SPI 2종 추가(이력 조회·최대 버전 조회) |
| `now-cms-persistence-jpa/src/test/.../CmsJpaTestSupport.java` | Spring Data 리포지토리 생성 지원 추가 |
| `now-cms-persistence-jpa/src/test/.../CmsContentSchemaBaselineTest.java` | `version_no` 단언을 NOT NULL 로 전환, 갭 목록 갱신 |

### 2.2 신규 파일 (테스트 3개)

| 파일 | 검증 대상 | 건수 |
| --- | --- | --- |
| `CmsContentRevisionConstraintTest.java` | `(cnt_oid, version_no)` UNIQUE 위반, `version_no` NOT NULL 위반, 이력 정렬·최대 버전·콘텐츠 분리 | 6 |
| `CmsContentRepositoryLockTest.java` | 행 잠금 조회, 동시 저장 경합에서 버전 중복 미커밋 | 3 |
| `CmsContentAdapterRepositoryTest.java` | draft 포인터 이동이 live 를 바꾸지 않음, 발행 전환이 live+상태를 함께 변경, 논리 삭제와 포인터·이력 보존, 없는 대상은 null | 4 |

## 3. DBML 대응표 (Stage 2 반영 결과)

| DBML 정의 | 엔티티 매핑 | 반영 |
| --- | --- | --- |
| `now_cms_cnt` PK `oid` | `@Id @Column(oid, nullable=false)` | 기존 대응 |
| `now_cms_cnt` `(comp_oid, cnt_type, cnt_status, update_time)` 인덱스 | `@Index(idx_now_cms_cnt_comp_type_status_update_time)` | **Stage 2 반영** |
| `now_cms_cnt` `(comp_oid, cnt_status, update_time)` 인덱스 | `@Index(idx_now_cms_cnt_comp_status_update_time)` | **Stage 2 반영** |
| `now_cms_cnt` `(comp_oid, owner_user_oid, update_time)` 인덱스 | `@Index(idx_now_cms_cnt_comp_owner_update_time)` | **Stage 2 반영** |
| `now_cms_cnt` `(comp_oid, cnt_title)` 인덱스 | `@Index(idx_now_cms_cnt_comp_title)` | **Stage 2 반영** |
| `now_cms_cnt_rev` `(cnt_oid, version_no)` UNIQUE | `@UniqueConstraint(uq_now_cms_cnt_rev_cnt_oid_version_no)` | **Stage 2 반영** |
| `now_cms_cnt_rev` `(comp_oid, cnt_oid, insert_time)` 인덱스 | `@Index(idx_now_cms_cnt_rev_comp_cnt_insert_time)` | **Stage 2 반영** |
| `now_cms_cnt_rev.version_no` `not null` | `@Column(name="version_no", nullable=false)` | **Stage 2 반영** (Stage 1 에서 갭으로 확인) |
| `now_cms_cnt_rev.cnt_oid` → `now_cms_cnt.oid` 참조 | 컬럼 참조만, 물리 FK 없음 | **물리 FK 미사용.** DBML 도 FK 를 정의하지 않고 주석으로만 기술한다. 소속 정합성은 Stage 3 서비스 검증으로 막는다 |
| `now_cms_cnt.draft_rev_oid` / `live_rev_oid` → 리비전 참조 | String 컬럼, 연관관계 매핑 없음 | 기존 대응. 참조 정합성은 Stage 3 서비스 검증 |
| `item_status` `not null` (전 테이블) | 공통 `AbstractEntity` 매핑에 `nullable=false` 없음 | **미반영 — #94 범위 밖**(`now-cm` 공통 모듈 수정 필요). Stage 1 기준 테스트에 현재 상태로 고정 |

- DBML `body_format` 기본값 `HTML` 은 서비스 계층 기본값으로 처리한다(Stage 3). 엔티티 `@Column` 기본값은 DDL 생성 용도이며 JPA 스키마를 생성하지 않는 현재 구조에서는 서비스 기본값이 실제 DB 값이 된다.

## 4. 구현 계약

### 4.1 persistence SPI (신규)

```java
// CmsContentRepository
CmsContent.DTO getForUpdate(String oid);
CmsContent.DTO updateDraftRevision(String oid, String draftRevOid);
CmsContent.DTO publishLiveRevision(String oid, String liveRevOid);

// CmsContentRevisionRepository
List<CmsContentRevision.DTO> listByContent(String cntOid);
Integer findMaxVersionNo(String cntOid);
```

- `getForUpdate` 은 `PESSIMISTIC_WRITE` 로 콘텐츠 행을 잠근다. 버전 할당과 draft 포인터 이동은 이 잠금을 획득한 상태에서 수행해야 한다.
- `updateDraftRevision` 은 **작업중 포인터만** 움직인다. 서비스중 포인터와 콘텐츠 상태는 건드리지 않는다.
- `publishLiveRevision` 은 **서비스중 포인터와 `cnt_status = PUBLISHED` 를 함께** 갱신한다. 같은 트랜잭션 경계다.
- `findMaxVersionNo` 는 리비전이 없으면 `null` 을 돌려준다.

### 4.2 논리 삭제

- `CmsContentJPAdapterRepository.remove(String oid)` / `remove(String oid, String deleteUser)` 로 물리 삭제(`entityManager.remove`)를 대체했다.
- `item_status = 'DELETED'`, `delete_user`, `delete_time`, `update_time` 을 기록하고 **행은 유지**한다.
- `draft_rev_oid`·`live_rev_oid` 와 리비전 이력은 보존된다(테스트로 확인).
- 기존 `remove(CmsContent.DTO dto)` 는 `dto.getUpdateUser()` 를 삭제자로 넘긴다.

## 5. 검증 결과

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-06 22:42 | `./gradlew :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava` | BUILD SUCCESSFUL (18s) |
| 2026-11-06 22:45 | `./gradlew :now-cms:now-cms-persistence-jpa:test` | **BUILD SUCCESSFUL** — `CmsContentAdapterRepositoryTest` 4/4, `CmsContentRepositoryLockTest` 3/3, `CmsContentRevisionConstraintTest` 6/6, `CmsContentSchemaBaselineTest` 3/3 = **16건 통과, 실패 0** |
| 2026-11-06 22:46 | `./gradlew :now-cms:now-cms-persistence-jpa:test --rerun-tasks` (2회 연속) | BUILD SUCCESSFUL (38s, 26s) — 동시 저장 테스트 **재현성 확인** |
| 2026-11-06 22:47 | `./gradlew` now-cms 8개 모듈 `compileJava` | BUILD SUCCESSFUL (7s) |
| 2026-11-06 22:47 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test` | BUILD SUCCESSFUL — **총 25건 통과, 실패 0** (CMM 4 + persistence-jpa 16 + service-default 5) |
| 2026-11-06 22:48 | `git diff --check` / `git status --short` | PASS (exit 0) — 의도한 파일 외 변경 없음 |

### 5.1 동시 저장 검증 결과

- 2개 스레드가 `CyclicBarrier` 로 동시에 시작해 콘텐츠 행을 잠그고 `max(version_no) + 1` 로 리비전을 저장한다.
- **관측 결과: 두 저장 모두 성공했고 커밋된 버전은 `{1, 2, 3}` 이었다.** 즉 `PESSIMISTIC_WRITE` 잠금이 H2 인메모리 DB 에서 실제로 직렬화했다.
- 임시 프로브(`assertEquals(2, succeededVersions.size())`)로 확인한 뒤 제거했다. 남은 단언은 "중복 미커밋"이라는 항상 성립하는 불변식과, 두 건 모두 성공한 경우의 `{2, 3}` 순차성이다.
- **한계**: H2 인메모리 DB 의 잠금·UNIQUE 동작이 운영 DB 와 동일하다고 단정하지 않는다. 운영 DB 호환 환경에서의 추가 검증이 필요하다.

### 5.2 미실행·사전 실패 항목

- `:now-cm:now-cm-gen:test`, 루트 `build`/`test`, GenTest 재실행 — 금지 규칙.
- `:now-mvc-server:now-admin-mvc-server:test` — Stage 2 는 GraphQL·UI 변경이 없어 수행하지 않음(Stage 4 에서 기준선과 비교).
- `spotlessCheck` — Stage 1 에서 확인한 **사전 존재 위반**이 그대로 남아 있다. Stage 2 에서 실제 수정한 6개 파일에는 palantir 포맷을 적용했고, 나머지 위반 파일은 건드리지 않았다.
- `graphify update .` — Stage 5 에서 수행.

## 6. 부작용·원복 기록

- `spotlessApply` 가 Stage 2 대상 파일 6개에 palantir 포맷을 적용했다. 이 파일들은 이번 Stage 에서 **실제로 수정하는 파일**이므로 포맷 적용이 정공법이다. Stage 1 에서 되돌린 미대상 파일(4개 service-default 파일 포함)은 여전히 미포맷 상태로 남아 있다.
- `now-cm-webui` `dist/js/nowjs.*.min.js` 재생성 부작용은 **발생하지 않았다**(이번 검증 명령은 now-cms 모듈만 대상). Stage 4·5 의 관리자 서버 검증에서 발생 가능하므로 구현계획 §5.4 의 복원 절차를 적용한다.
- 그 외 빌드 부작용 없음.

## 7. 남은 사항·한계

1. `item_status` NOT NULL 갭은 `now-cm` 공통 모듈 수정이 필요해 #94 범위 밖이다.
2. `body_format` 기본값 `HTML` 과 `cnt_status` 기본값 `DRAFT` 은 Stage 3 서비스 계층에서 서버 소유 값으로 채운다.
3. `draft_rev_oid`·`live_rev_oid`·`cnt_oid` 는 물리 FK 가 없어 DB 차원 참조 무결성이 보장되지 않는다. 소속 정합성 검증은 Stage 3 서비스 책임이다.
4. Stage 2 는 저장소 계층만 다루므로 리비전 **append-only**(직접 쓰기 차단)와 저장 원자성은 아직 구현되지 않았다. Stage 3 대상이다.
5. 동시성 검증은 H2 인메모리 DB 기준이다.

## 8. 다음 Stage 진입 조건·승인 요청

- **Stage 3 착수 승인**을 요청한다. Stage 3 범위는 구현계획 §4 Stage 3 대로다.
  1. `CmsContentService`·`CmsContentRevisionService` operation 추가(저장·이력·발행 전환), `CmsContentGuard` 확장
  2. `DefaultCmsContentService.saveWithRevision(...)` — 최초/수정 분기, 버전 할당, draft 이동, live 보존, 충돌 거부, 필수값 검증, 서버 소유 값 결정
  3. `DefaultCmsContentService.publishRevision(...)` — 발행 전환 계약(호출자 트랜잭션 참여)
  4. `DefaultCmsContentRevisionService` 의 직접 `add`/`edit`/`remove` 를 `UNSUPPORTED_OPERATION` 으로 차단해 append-only 보장
  5. `DefaultCmsContentServiceTest`(단위)·`CmsContentTransactionIntegrationTest`(부분 실패 롤백·버전 미소비·동시 저장 충돌) 추가
- **Stage 3 소스 수정·커밋 허용 범위**도 함께 지정해 주십시오.
- Stage 3 결과는 `aiworks/working/2026_11/task_m100_94_stage3.md` 에 기록하고, Stage 4 착수는 별도 승인 후 진행한다.
- merge·push·Issue 종료는 수행하지 않는다.
