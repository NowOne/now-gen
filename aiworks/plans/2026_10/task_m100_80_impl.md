# CMS 콘텐츠 미디어 참조 구현 계획서

- GitHub 이슈: [#80](https://github.com/NowOne/now-msa/issues/80)
- 브랜치: `local/task80`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_80.md` (승인 완료)
- 단계 수: 5단계

## 단계 요약

| 단계 | 내용 | 산출물 |
| --- | --- | --- |
| 1 | 계약·상수 및 persistence 기반 | `CmsConst.MediaRef`, `CmsMediaValidator` 포트, SPI/Entity/Repository/Adapter |
| 2 | 서비스 도메인 규칙 | `CmsContentMediaRefService` operation, `DefaultCmsContentMediaRefService` |
| 3 | flm 어댑터·GraphQL·InterService·REST 연결 | `FlmMediaValidator`, graphql service/controller, inter, persistence-rest, `cms.graphqls` |
| 4 | 테스트 및 검증 | 단위·통합·컨트롤러·어댑터 테스트 + 회귀 |
| 5 | 단계별·최종 보고서 및 문서 반영 | `GLOSSARY.md`, 보고서, todo 갱신 |

---

## 단계 1: 계약·상수 및 persistence 기반

### 1.1 `now-cms-cmm` — `CmsConst.MediaRef`

```java
public static final class MediaRef {
    public static final int MAX_FIELD_KEY_LENGTH = 100;   // DBML VARCHAR(100)
    public static final int MAX_MEDIA_OID_LENGTH = 50;    // DBML VARCHAR(50)
    public static final String OG_IMAGE_FIELD_KEY = "og_image";
}
```

### 1.2 `now-cms-service` — `CmsMediaValidator` 포트 (신규)

`now-cms-service`에 flm 의존 없이 정의한다. `now-cms-service-default`는 이 포트만 알고, flm 구현은 알지 않는다.

```java
public interface CmsMediaValidator {
    /** 미디어가 존재하고 주어진 tenant 소유인지 판정한다. */
    boolean exists(String compOid, String mediaOid);

    /** 미디어의 소유 tenant OID를 반환한다. 미디어가 없으면 null. */
    String findOwnerCompOid(String mediaOid);
}
```

- `now-cms-service`는 이미 `spring-context`를 의존하므로 `ObjectProvider` 사용이 가능하다.
- 구현은 실행 모듈(`now-cms-webmvc-server`)에 배치한다.

### 1.3 `now-cms-persistence` — `CmsContentMediaRefRepository` SPI 추가

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | 콘텐츠 범위 활성 매핑, 정렬 순 |
| `listByRevision(compOid, cntOid, revOid)` | 리비전 범위 활성 매핑, 정렬 순 |
| `listByField(compOid, cntOid, revOid, fieldKey)` | 필드 범위 활성 매핑, 정렬 순 |
| `listByMedia(compOid, mediaOid)` | 미디어 범위 활성 매핑 |
| `existsByRef(compOid, cntOid, revOid, fieldKey, mediaOid, excludeOid)` | 중복 사전 검사 |
| `getForUpdate(compOid, oid)` | row lock 조회 |

정렬 기준은 `sort_order` → `insert_time` → `oid` (결정적).

### 1.4 `now-cms-persistence-jpa`

**엔티티 인덱스** (`CmsContentMediaRefEntity`에 신규 반영)

```java
@Table(name="now_cms_cnt_media_ref",
    indexes = {
        @Index(name = "idx_now_cms_cnt_media_ref_comp_rev_sort",
            columnList = "comp_oid,cnt_oid,rev_oid,sort_order"),
        @Index(name = "idx_now_cms_cnt_media_ref_media",
            columnList = "media_oid"),
        @Index(name = "idx_now_cms_cnt_media_ref_field",
            columnList = "field_key")
    })
```

**Repository 쿼리 7종** (`CmsContentMediaRefJPARepository`)

| method | 비고 |
| --- | --- |
| `findByCompOidAndOidForUpdate` | `@Lock(PESSIMISTIC_WRITE)` |
| `findAllActiveByCompOidAndCntOid` | `sort_order, insert_time, oid` |
| `findAllActiveByCompOidAndCntOidAndRevOid` | 동일 정렬 |
| `findAllActiveByCompOidAndCntOidAndRevOidAndFieldKey` | 동일 정렬 |
| `findAllActiveByCompOidAndMediaOid` | 동일 정렬 |
| `countByCompOidAndCntOidAndRevOidAndFieldKeyAndMediaOid` | 중복 검사 |
| (기존 `findById`/`findAll`) | 상속 |

**어댑터** (`CmsContentMediaRefJPAdapterRepository`) — SPI 7종 구현.

- `existsByRef`는 `item_status` 무관하게 검사한다. (비활성 행 재활성화 경로에서 필요)

### 1.5 검증

- `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava`
- 엔티티 인덱스와 DBML 대조
- 모든 쿼리의 tenant 조건 포함 여부 검토

---

## 단계 2: 서비스 도메인 규칙

### 2.1 `now-cms-service` — `CmsContentMediaRefService` operation 추가

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | 콘텐츠 범위 활성 매핑 |
| `listByRevision(compOid, cntOid, revOid)` | 리비전 범위 활성 매핑 |
| `listByField(compOid, cntOid, revOid, fieldKey)` | 필드 범위 활성 매핑 |
| `listByMedia(compOid, mediaOid)` | 미디어 범위 활성 매핑 |
| `add(dto)` | 참조 등록 (검증 포함) |
| `edit(dto)` | 참조 수정 (rev/cnt 변경 불가) |
| `disable(compOid, oid)` | 비활성화 |
| `enable(compOid, oid)` | 활성화 |
| `reorder(compOid, oid, sortOrder)` | 정렬 순서 변경 |

### 2.2 `now-cms-service-default` — `DefaultCmsContentMediaRefService`

**생성자**

```java
public DefaultCmsContentMediaRefService(
    IdGenerator idGenerator,
    CmsContentMediaRefRepository repository,
    CmsContentRepository contentRepository,
    CmsContentRevisionRepository revisionRepository,
    ObjectProvider<CmsMediaValidator> mediaValidatorProvider,
    EventPublisher eventPublisher)
```

- `ObjectProvider`로 포트를 주입받아 **포트가 있으면 검증, 없으면 통과**한다.
- `ObjectProvider`가 단위 테스트에서不便하면 `Optional`/`@Nullable` 형태의 보조 생성자를 함께 둔다.

**`add(dto)`** 순서

1. 필수값 검증: `compOid`, `cntOid`, `revOid`, `fieldKey`, `mediaOid` → `REQUIRED_ERROR`
2. 길이 검증: `fieldKey` ≤ 100, `mediaOid` ≤ 50 → `DATA_VALIDATE_ERROR`
3. `sortOrder` 음수 → `DATA_VALIDATE_ERROR`
4. 콘텐츠 조회 → 미존재 `DATA_NOT_FOUND`, tenant 불일치 `ACCESS_DENIED`
5. 리비전 조회 → 미존재 `DATA_NOT_FOUND`, `comp_oid`/`cnt_oid` 불일치 `ACCESS_DENIED`
6. `fieldKey`가 `og_image`이면 리비전의 `ogImageMediaOid`와 일치 검증 → 불일치 `DATA_VALIDATE_ERROR`
7. 미디어 검증(포트가 있을 때만)
   - `exists(compOid, mediaOid)`가 false → `DATA_NOT_FOUND`
   - `findOwnerCompOid(mediaOid)`가 `compOid`와 다름 → `ACCESS_DENIED`
8. 중복 검사: 활성 행이 있으면 `ALREADY_REGISTERED_VALUE`
   - 비활성 행이 있으면 **재활성화**(가장 최근 `insert_time` 1건) → idempotent connect
9. 저장 + 이벤트 발행

**`edit(dto)`**

1. 기존 행 조회 → 미존재 `DATA_NOT_FOUND`
2. `cntOid`/`revOid` 변경 시도 → `INVALID_STATUS` (참조 안정성)
3. `fieldKey`/`mediaOid` 변경 시 1~7번 검증 재실행
4. `sortOrder` 검증
5. 저장 + 이벤트 발행

**`disable`/`enable`** — `item_status` 전환, tenant 검증.

**`reorder`** — `sort_order` 갱신, tenant 검증.

### 2.3 검증

- `./gradlew :now-cms:now-cms-service-default:compileJava`
- 서비스 단위 테스트:
  - 필수값 5종 누락, 길이 초과, 음수 sortOrder
  - 콘텐츠 미존재 / tenant 불일치
  - 리비전 미존재 / 다른 콘텐츠의 리비전 / tenant 불일치
  - `og_image` 불일치 거부, `og_image` 아닌 필드는 통과
  - 미디어 미존재 거부 / 다른 tenant 미디어 거부
  - **포트 미제공 시 통과** (단독 CMS 서버)
  - 활성 중복 거부, 비활성 행 재활성화
  - `cntOid`/`revOid` 변경 거부, `fieldKey`/`mediaOid`/`sortOrder` 변경 허용
  - disable/enable, reorder

---

## 단계 3: flm 어댑터·GraphQL·InterService·REST 연결

### 3.1 flm 어댑터 (`now-cms-webmvc-server`)

```java
@Component
public class FlmMediaValidator implements CmsMediaValidator {
    protected final FlmFileInterService flmFileInterService;

    @Override
    public boolean exists(String compOid, String mediaOid) { ... }

    @Override
    public String findOwnerCompOid(String mediaOid) {
        FlmFile.DTO file = flmFileInterService.getFile(mediaOid);
        return file == null ? null : file.getCompOid();
    }
}
```

- `FlmFileInterService.getFile`은 tenant 스코프가 없으므로, `FlmFile.DTO.getCompOid()`를 CMS tenant와 비교해 판정한다.
- `now-cms-webmvc-server/build.gradle`에 `project(":now-flm:now-flm-inter")` 의존 추가.
- `now-cms-webmvc-server`에 `@SpringBootApplication` 스캔 경로가 flm inter-default 빈을 포함하는지 확인하고, 필요하면 `now-flm-inter-default`도 추가한다.

### 3.2 GraphQL

- `CmsContentMediaRefGqlService`에 operation 추가 (get/listByContent/listByRevision/listByField/listByMedia/disable/enable/reorder).
- `DefaultCmsContentMediaRefGqlService`에 서비스 위임 구현.
- `CmsContentMediaRefQueryGqlController` / `CmsContentMediaRefMutationGqlController`에 필드 매핑.
  - tenant은 `LoggedInfoService.loginUser()`로 서버 소유 값 주입. `inputToDTO`에서 클라이언트 `comp_oid` 무시.
- `cms.graphqls`에 `CmsContentMediaRef`, `CmsContentMediaRefInput`, `CmsContentMediaRefPageResult`, `CmsContentMediaRefQuery`, `CmsContentMediaRefMutation` 타입과 `Query`/`Mutation` 연결 추가.

### 3.3 InterService

`CmsContentInterService`에 다음 추가:

- `listMediaRefs(compOid, cntOid)`
- `listMediaRefsByRevision(compOid, cntOid, revOid)`
- `listMediaRefsByField(compOid, cntOid, revOid, fieldKey)`
- `listMediaRefsByMedia(compOid, mediaOid)`

`DefaultCmsContentInterService`에 구현.

### 3.4 persistence REST

- `CmsContentMediaRefRestRepository`에 SPI 구현 7종, Controller에 대응 endpoint 7쌍 추가.

### 3.5 검증

- controller/inter delegation 테스트
- `./gradlew :now-cms:now-cms-graphql-service:compileJava :now-cms:now-cms-graphql-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava :now-cms:now-cms-webmvc-server:compileJava`

---

## 단계 4: 테스트 및 검증

### 4.1 테스트 작성

- `DefaultCmsContentMediaRefServiceTest` (`now-cms-service-default`) — §2.3의 전 항목.
- `CmsContentMediaRefPersistenceTest` (`now-cms-persistence-jpa`) — tenant 범위 조회, 정렬 결정성, 중복 검사, row lock, 인덱스 반영.
- `CmsContentMediaRefGqlControllerTest` (`now-cms-graphql-service-default-controller`) — 서버 소유 tenant 주입.
- `DefaultCmsContentInterServiceTest` (`now-cms-inter-default`) — 미디어 capability 위임 추가.
- `FlmMediaValidatorTest` (`now-cms-webmvc-server`) — 파일 없음 / 다른 tenant / 정상 판정.

### 4.2 회귀 검증

- 기존 CMS 테스트 전체 수행(#74~#79 회귀 확인).
- `git diff --check`
- `graphify update .`

### 4.3 명령

- 14개 모듈 `compileJava`
- `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test :now-cms:now-cms-webmvc-server:test`

`:now-cm:now-cm-gen:test` 전체 실행 금지.

---

## 단계 5: 보고서 및 문서 반영

- `now-cms/GLOSSARY.md` 갱신.
  - §5.9 미디어 참조 신설 (참조 단위·검증 규칙·정렬·참조 안정성·flm 연동 방식·정리 전략).
  - §8 외부 도메인 의존성의 `now-flm` 행에 실제 연동 방식(`CmsMediaValidator` 포트 + 실행 모듈 어댑터) 반영.
  - §13.2 검증 표에 `Media Reference` 행 보강.
  - §15 질문 6번 확장(정리 전략 보류), 신규 질문 등록(중복 UNIQUE 부재, field_key 정규식, 본문 등재 검증, DBML 주석 정정 여부).
- `aiworks/working/2026_10/task_m100_80_stage1.md` 단계별 완료보고서 작성 → 승인 요청.
- `aiworks/report/2026_10/task_m100_80_report.md` 최종 결과보고서 작성.
- `aiworks/todos/2026_10/todo_20261026.md` #80 상태 갱신.
- `git commit`과 `gh issue close 80`은 각각 작업지시자 승인 후 수행한다.
