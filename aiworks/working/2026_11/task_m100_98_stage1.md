# CMS 콘텐츠 DTO 평탄화 및 add/edit 계약 복구 Stage 1 완료보고서

## 1. 작업 식별·승인 상태

| 항목 | 내용 |
| --- | --- |
| Issue | [#98](https://github.com/NowOne/now-msa/issues/98) `[CMS] 콘텐츠 DTO 평탄화 및 add/edit 계약 복구` |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 작업 브랜치 | `local/task98` (2026-11-07 02:02, `local/task94` HEAD `8d1388804` 에서 신규 생성) |
| 현재 단계 | `STAGE_IMPLEMENTING` (stage 1) → 완료 후 `STAGE_REVIEW_PENDING` |
| 승인 상태 | 수행계획 v1 **APPROVED** · 구현계획 v1 **APPROVED** · Stage 1 **APPROVED** (작업지시자 지시 "local/task98 브랜치 만들고 진행해줘") |
| 이전 커밋 | `4780a0b29` (수행계획) · `1d48103f1` (구현계획) · `8d1388804` (todo) |

## 2. Stage 목표

`CmsContent.DTO` / `Input` 에 `now_cms_cnt_rev` 의 본문·SEO 컬럼 9개를 추가해, 콘텐츠 메타와 리비전 본문을 하나의 DTO 로 다룰 수 있게 한다. 충돌하는 `cntTitle` / `cntSummary` / `versionNo` / `cntOid` 는 추가하지 않는다.

## 3. 변경 내용

### 3.1 `CmsContent.DTO` 에 추가한 9개 필드

| 필드 | 출처 컬럼 | 용도 |
| --- | --- | --- |
| `bodyFormat` | `now_cms_cnt_rev.body_format` | 본문 포맷 (`HTML`/`MARKDOWN`/`JSON`) |
| `cntBody` | `now_cms_cnt_rev.cnt_body` | 콘텐츠 본문 |
| `metaJson` | `now_cms_cnt_rev.meta_json` | 메타데이터 JSON |
| `seoTitle` | `now_cms_cnt_rev.seo_title` | SEO 제목 |
| `seoDescription` | `now_cms_cnt_rev.seo_description` | SEO 설명 |
| `canonicalUrl` | `now_cms_cnt_rev.canonical_url` | 정규 URL |
| `robots` | `now_cms_cnt_rev.robots` | robots 메타 |
| `ogImageMediaOid` | `now_cms_cnt_rev.og_image_media_oid` | OG 이미지 미디어 OID |
| `changeNote` | `now_cms_cnt_rev.change_note` | 리비전 변경 메모 |

- 각 필드에 **출처 컬럼을 명시한 JavaDoc** 를 붙였다. DTO 클래스 JavaDoc 에 "이 9개 필드는 `now_cms_cnt` 에 대응 컬럼이 없고, 영속성 계층은 쓰지도 읽지도 않으며 `service-default` 가 리비전에서 채운다"는 사실을 고정했다.
- `CmsContent.Input` 에 동일 9개 필드를 추가하고 `Input.toDTO()` 가 이들을 변환하도록 갱신했다.
- `Input.toDTO()` 의 주석 오타(`Input을 DTO로 변경` 앞 공백 2개)도 함께 정리했다.

### 3.2 추가하지 않은 값과 근거

| 값 | 제외 사유 |
| --- | --- |
| `cntTitle` / `cntSummary` | `now_cms_cnt` 와 `now_cms_cnt_rev` **양쪽에 존재**한다. 메타 값으로 유지한다. 저장 경로가 두 값에 같은 값을 기록하므로 수행계획 D2 의 정합성이 성립한다 |
| `versionNo` | 서버가 발급하는 파생값. 클라이언트가 보낼 이유가 없다 |
| `cntOid` | 자기참조(콘텐츠 자신의 OID). 의미가 없다 |

### 3.3 테스트

`CmsContentDraftTest` → **`CmsContentDtoTest`** 로 이름 변경(`git mv`)하고 4개 테스트를 추가했다.

| 테스트 | 검증 내용 |
| --- | --- |
| `리비전_본문과_SEO_9개_필드를_DTO로_변환한다` | 9개 필드가 `Input.toDTO()` 를 통과해 보존되는지 |
| `리비전_9개_필드는_메타_컬럼과_이름이_겹치지_않는다` | `cntTitle`/`cntSummary` 는 메타 값으로 남고 포인터는 비어 있는지 |
| `변환한_DTO는_변경_가능한_입력과_독립적이다` | 변환 후 입력 변경이 DTO 에 영향을 주지 않는지 (불변 DTO 계약) |
| `DTO의_리비전_필드는_빌더로_생성할_수_있다` | 9개 필드 전체를 포함한 빌더 생성 |

기존 `DraftInput` 계약 테스트 4건은 **그대로 유지**했다 (`DraftInput` / `DraftDTO` 는 Stage 4 에서 제거한다).

## 4. 구현계획서 대비 조정 사항 (1건)

| 항목 | 계획서 원안 | 조정 | 사유 |
| --- | --- | --- | --- |
| `DraftInput` / `DraftDTO` 제거 시점 | Stage 1 | **Stage 4 로 이동** | 두 타입은 서비스(2개) · GraphQL 서비스(2개) · 컨트롤러(2개) · 테스트(4개)에서 참조한다. Stage 1 에서 제거하면 하위 모듈 8개가 컴파일 불가 상태로 끝나 **"각 단계 종료 시 빌드·테스트 통과"** 원칙을 깨뜨린다. Stage 4 (GraphQL 계약 교체)에서 제거하면 모든 단계가 green 으로 끝난다 |

이 조정은 **검증 가능성을 높이는 방향**이며 승인 범위(공개 계약·동작)를 벗어나지 않는다. Stage 4 진입 시 실제 제거한다.

## 5. 검증 결과

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 02:08 | `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-cmm:compileTestJava` | BUILD SUCCESSFUL (1m 19s) |
| 2026-11-07 02:09 | `./gradlew :now-cms:now-cms-cmm:test` | BUILD SUCCESSFUL — `CmsContentDtoTest` **8건 통과, 실패 0** |
| 2026-11-07 02:11 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | **BUILD SUCCESSFUL — 74건 통과, 실패 0** (기준선 70건 + 신규 4건) |
| 2026-11-07 02:12 | `./gradlew :now-cms:now-cms-cmm:spotlessApply` | 적용 완료. 범위 밖 파일 `CmsContentRevision.java` 가 자동 재포맷되어 **HEAD 로 복원**했다 |
| 2026-11-07 02:12 | `git diff --check` | PASS (exit 0) |

- 기준선(now-cms 70건) 대비 **신규 실패 0건**. `CmsContentDtoTest` 는 4건 → 8건으로 늘었다.
- `graphify update .` 는 **미실행**이다. 소스 변경이 1개 모듈에 국한되고 Stage 5 통합 시점에 한 번에 실행한다.

## 6. 변경 파일

| 파일 | 변경 |
| --- | --- |
| `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsContent.java` | `DTO` · `Input` 에 9개 필드 추가, `Input.toDTO()` 갱신, JavaDoc 보강 |
| `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/dto/CmsContentDtoTest.java` | `CmsContentDraftTest` 에서 `git mv` + 신규 4개 테스트 추가 |

## 7. 위험·미해결 사항

1. **DTO ↔ 테이블 1:1 대응 붕괴**: `CmsContent.DTO` 에 대응 컬럼이 없는 9개 필드가 생겼다. DTO JavaDoc 에 명시했고, Stage 2 에서 어댑터에도 동일 JavaDoc 을 고정한다. **Stage 2 착수 전까지는 어댑터가 이 필드를 명시적으로 무시하는지 확인해야 한다.**
2. **검색 필터 함정**: `AbstractJPAAdapter.resolvePath()` 가 Entity 속성을 찾으므로 이 9개 필드는 검색 컬럼으로 쓸 수 없다. Stage 4 의 UI `itemsInfo` 에 `filter` 를 지정하지 않는다.
3. **기존 `DraftInput` / `DraftDTO` 잔존**: Stage 4 까지 남아 있다. 현재는 두 경로가 공존하지만 저장 로직은 Stage 2 에서 단일 private 메서드로 합쳐 중복을 만들지 않는다.
4. **미해결 (이번 Stage 범위 밖)**: 목록 조회의 본문 채우기, `item_status` NOT NULL 갭, 이벤트 리스너 빈 등록, `CmsGraphqlSchemaTest` 의 `#74~#82` 단언 정리 — 모두 별도 이슈다.

## 8. Skill Router 결과

```yaml
phase: STAGE_N
classification:
  taskTypes: [NEW_FEATURE, REFACTOR, TEST]
  risk: MEDIUM
  rationale: 'DTO 필드 추가와 테스트 변경만으로 공개 동작·계약 변경 없음'
selectedSkills:
  - name: java-coding-standards
    phase: STAGE_N
    reason: '명시적 타입·JavaDoc 필수·Palantir 포맷 준수 (spotlessApply 로 검증)'
    verifiedInstalled: true
  - name: tdd
    phase: STAGE_N
    reason: '9개 필드 round-trip 계약을 테스트로 먼저 고정'
    verifiedInstalled: true
requiredChecks:
  - 'cmm 모듈 컴파일·테스트 통과'
  - 'now-cms 5개 모듈 회귀 74건 통과'
  - 'spotlessApply 부작용 복원 확인'
approvalGate: STAGE_APPROVAL
missingSkills: []
notes:
  - 'tdd 는 신규 4개 테스트를 먼저 작성한 뒤 구현하는 순서로 적용했다'
  - 'Router 출력은 제안이며 승인 증거가 아님'
```

## 9. 다음 단계 진입 조건

Stage 2 (쓰기 경로) 에 진입하려면:

1. 본 Stage 1 결과에 대한 작업지시자 승인
2. Stage 2 범위: `now-cms-service` · `now-cms-service-default` · `now-cms-persistence-jpa` 의 쓰기 경로 (`add` / `edit` 실제 구현, `saveWithRevision` 위임 전환, `CmsContentGuard.validateSaveCommand(CmsContent.DTO)`, 어댑터 JavaDoc)

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: `CmsContent.DTO` / `Input` 에 리비전 9개 필드 추가 · `Input.toDTO()` 갱신 · `CmsContentDraftTest` → `CmsContentDtoTest` (`git mv`) + 신규 4개 테스트 · `local/task98` 브랜치 신규 생성.
- **검증**: now-cms 5개 모듈 **74건 통과, 실패 0** (기준선 70건 + 신규 4건). 컴파일·`spotlessApply`·`git diff --check` 통과. 범위 밖 파일 1개 재포맷은 HEAD 복원.
- **미실행**: `graphify update .` (Stage 5 에서 일괄 실행), 관리자 서버 테스트 (SDL 미변경이라 Stage 4 에서 실행), push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING`. 소스 수정 승인은 Stage 2 범위로 확장해야 한다.

### 요청할 승인

1. **Stage 1 결과 승인** — 9개 필드 추가와 테스트 4건, 그리고 §4 의 조정(`DraftInput` / `DraftDTO` 제거를 Stage 4 로 이동)을 확인해 주십시오.
2. **Stage 2 소스 수정·커밋 허용** — 범위는 `now-cms-service` · `now-cms-service-default` · `now-cms-persistence-jpa` 와 해당 테스트로 한정합니다. 이 범위 안의 소스 수정과 커밋을 허용해 주십시오.
