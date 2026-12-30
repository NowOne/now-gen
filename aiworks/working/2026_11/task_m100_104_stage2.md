# Stage 2 완료보고서 — [#104] [CMS] 콘텐츠 미디어 참조 구현

- Issue: https://github.com/NowOne/now-msa/issues/104 · Milestone `m100`
- 브랜치: `local/task104` · Stage 2 / 5
- 실행 모드: Interactive (Stage별 승인)

---

## 1. Stage 2 목표

`now_cms_cnt_media_ref` 의 업무 규칙을 서비스 계층에 구현한다. 모든 조회는 `SearchParam` 으로 수행하고, 리비전 귀속 판정은 기존 `CmsContentGuard` 를 재사용한다.

---

## 2. 변경 내용

| # | 작업 | 파일 |
|---|---|---|
| 2.1 | 검증 가드 신설 — 필수 식별자·필드 키 길이(≤100)·미디어 OID 길이(≤50)·정렬 값 | `now-cms/now-cms-service-default/.../util/CmsContentMediaRefGuard.java` (신규) |
| 2.2 | 서비스 구현 — `connect`·`unlink`·`reorder`·`listByContent`·`listByRevision`·`listByMedia`·`listByField` 및 `add`·`edit`·`remove` 위임 | `now-cms/now-cms-service-default/.../impl/DefaultCmsContentMediaRefService.java` |
| 2.3 | 테스트 신규 (13 케이스) | `now-cms/now-cms-service-default/src/test/.../DefaultCmsContentMediaRefServiceTest.java` (신규) |

### 2.1 구현된 규칙 (GLOSSARY §5.9)

| 규칙 | 구현 | 오류 |
|---|---|---|
| 리비전 귀속 | `CmsContentGuard.assertRevisionBelongsTo(revision, cntOid, compOid)` **재사용** — 콘텐츠·리비전·회사 3중 검사 | 미존재 `DATA_NOT_FOUND`, 타 콘텐츠/타 회사 `ACCESS_DENIED` |
| 콘텐츠 직렬화 | `cmsContentRepository.getForUpdate(cntOid)` 로 행 잠금 후 검증 | — |
| 미디어 소유권 | `CmsMediaValidator` 포트로 존재·소유 회사 확인. **포트가 없으면 외부 검증만 생략**. 존재만으로 통과시키지 않고, 소유 회사를 확인할 수 없으면 통과로 보지 않음 | 미존재 `DATA_NOT_FOUND`, 타 회사 `ACCESS_DENIED` |
| `og_image` 일치 | `field_key='og_image'` 이면 리비전 `og_image_media_oid` 와 일치 필수 | 스냅샷 없음/불일치 `DATA_VALIDATE_ERROR` |
| 중복 | `(comp_oid, cnt_oid, rev_oid, field_key, media_oid)` 사전 검사(`sort_order` 제외). 같은 미디어의 **다른 필드 키는 허용** | `ALREADY_REGISTERED_VALUE` |
| 불변성 | `edit` 에서 `cnt_oid`/`rev_oid` 변경 시도 거부. 변경 가능 = `field_key`/`media_oid`/`sort_order` | `INVALID_STATUS` |
| 수정 중복 | `edit` 시 자기 자신을 제외한 활성 중복 조합 재검사 | `ALREADY_REGISTERED_VALUE` |
| 비활성화 | `unlink` 은 물리 삭제 없이 `item_status=DISABLED` | — |
| 재연결 | 동일 조합의 비활성 행 중 **`insert_time` 최신 1건만** 재활성화(멱등). `insert_time DESC → oid ASC` 정렬로 대상 행을 고른다 | — |
| 정렬 | `sort_order` → `insert_time` → `oid` (콘텐츠 범위는 `rev_oid` → `field_key` → `sort_order` → `insert_time` → `oid`) | — |
| 이벤트 | 신규 = `ADD`, 복구·수정·비활성화·정렬 변경 = `EDIT` (물리 삭제 `REMOVE` 없음) | — |

### 2.2 조회 구현 (SearchParam)

파생 쿼리 메서드를 추가하지 않았다. `CmRepository.list`·`getFirst` 가 그대로 실행한다.

| 메서드 | 조건 | 정렬 |
|---|---|---|
| `listByContent` | `cntOid` + `itemStatus=ENABLED` | `revOid`→`fieldKey`→`sortOrder`→`insertTime`→`oid` |
| `listByRevision` | `cntOid` + `revOid` + `itemStatus=ENABLED` | `sortOrder`→`insertTime`→`oid` |
| `listByMedia` | `mediaOid` + `itemStatus=ENABLED` | `sortOrder`→`insertTime`→`oid` |
| `listByField` | `cntOid` + `revOid` + `fieldKey` + `itemStatus=ENABLED` | `sortOrder`→`insertTime`→`oid` |
| 중복 사전 검사 | `cntOid`+`revOid`+`fieldKey`+`mediaOid` (+`itemStatus`) | (조회 전용) |
| 재활성화 대상 선택 | 동일 4키 | `insertTime DESC`→`oid ASC` |

### 2.3 Stage 1 봉쇄 해제

Stage 1 에서 `UNSUPPORTED_OPERATION` 으로 막았던 `add`·`edit`·`remove` 와 신규 7개 메서드를 모두 실제 구현으로 교체했다.

---

## 3. 테스트 (13 케이스, 신규)

| 케이스 | 검증 내용 |
|---|---|
| `연결은_실제_리비전을_전제로_한다` | 리비전 귀속, 기본 정렬 0, `comp_oid` 는 콘텐츠 값 복사 |
| `존재하지_않는_리비전과_콘텐츠는_거부한다` | `DATA_NOT_FOUND` |
| `다른_콘텐츠의_리비전은_거부한다` | `ACCESS_DENIED` |
| `활성_중복_조합은_거부한다` | `ALREADY_REGISTERED_VALUE`, 다른 필드 키는 별개 참조 |
| `해제와_재연결은_같은_행을_재사용한다` | `DISABLED` 전환 + 물리 행 유지(1건) + 재연결 시 같은 OID 복구 |
| `존재하지_않는_참조의_해제는_거부한다` | `DATA_NOT_FOUND` |
| `정렬_값_검증을_적용한다` | 음수 `DATA_VALIDATE_ERROR`, null `REQUIRED_ERROR` |
| `OG_이미지는_리비전_스냅샷과_일치해야_한다` | 일치 성공 / 불일치·스냅샷 없음 `DATA_VALIDATE_ERROR` |
| `외부_미디어_소유권을_검증한다` | 타 회사 `ACCESS_DENIED`, 미존재 `DATA_NOT_FOUND` (포트 mock) |
| `검증_포트가_없으면_외부_검증만_생략한다` | 포트 부재 시 생성 허용 + 다른 규칙은 유지 |
| `수정은_식별자를_바꿀_수_없다` | `cnt_oid`/`rev_oid` 변경 `INVALID_STATUS`, 나머지 3개 필드 변경 성공 |
| `조회는_결정적_순서를_유지한다` | `sortOrder`→`insertTime`→`oid` 결정성, 4종 목록 조회 |
| `필수_식별자를_구별한다` | `REQUIRED_ERROR` 4종 |

테스트는 실제 H2·JPA 어댑터·선언적 트랜잭션 프록시로 구성했다(형제 `DefaultCmsContentTaxonServiceTest` 와 동일 방식). 검증 포트는 Mockito mock 을 `ObjectProvider` 로 주입했다.

---

## 4. 검증 결과

| 시각 | 명령 | 결과 | 근거 |
|---|---|---|---|
| 2026-11-09 | `./gradlew :now-cms:now-cms-service-default:test --tests "*DefaultCmsContentMediaRefServiceTest*"` | **PASS** | 13건 / 실패 0. 최초 실행에서 소유권 테스트의 mock 이 `exists=true` 로 설정되어 실패 → 포트 계약(소유 불일치면 false)에 맞게 수정 후 통과 |
| 2026-11-09 | `now-cms` 5개 모듈 회귀 | **PASS** | cmm 28 · persistence-jpa 33 · **service-default 191 (기존 178 + 신규 13)** · graphql-service-default 3 · graphql-service-default-controller 63 = **318건 / 실패 0** |
| 2026-11-09 | `spotlessApply` 5개 모듈 + 재테스트 | **PASS** | BUILD SUCCESSFUL, service-default 재실행 통과 |

**미실행**: `:now-cm:now-cm-gen:test`(금지), 루트 `build`/`test`(금지), `now-cm-webui` `dist/` 재생성(금지), 실제 브라우저 E2E(#107·#108), 운영 DDL.

---

## 5. 위험·미해결

1. **`CmsMediaValidator` 구현이 아직 없다.** 현재 검증은 포트 미제공 경로(외부 검증 생략)로 동작한다. Stage 3 에서 `FlmMediaValidator` 어댑터를 넣는다.
2. **DB UNIQUE 부재로 동시 요청 중복 가능** — Stage 1 결정 D1 의 잔여 위험. 서비스 사전 검사만 방어선이다.
3. **비활성 행이 여러 개일 수 있다**(DB UNIQUE 부재). 재연결은 `insert_time` 최신 행 1건만 재활성화하며, 나머지 비활성 행은 남는다.
4. `sort_order` 의 DB 기본값 0 은 JPA 가 설정하지 않으므로 **서비스가 `CmsConst.MediaRef.DEFAULT_SORT_ORDER` 로 명시**한다.
5. `listByContent` 의 정렬에 `rev_oid` 를 포함했다. 리비전 간 대소 비교는 문자열 비교이므로 도메인적 의미는 없다. 결정성을 위한 정렬 키로만 사용한다.

---

## 6. 다음 단계 진입 조건

Stage 3 (now-flm 검증 어댑터):
1. 본 Stage 2 보고서 승인
2. Stage 3 승인 범위 = `now-cms-webmvc-server`(main·test) · `now-cms-service-default`(main·test) · `aiworks/working/2026_11/task_m100_104_stage3.md`
3. `FlmFileInterService.getFile(fileOid)` → `FlmFile.DTO.getCompOid()` 비교. 소유 회사를 확인할 수 없으면 통과로 보지 않는다.
