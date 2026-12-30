# CMS 콘텐츠 메타·리비전·draft/live 포인터 구현 Stage 6 완료보고서 (정정 단계)

## 1. 작업 식별·승인 상태

- 이슈: [#94](https://github.com/NowOne/now-msa/issues/94), 마일스톤 `V1.0.0`(`m100`), 브랜치 `local/task94`
- 승인: 작업지시자 지시 **"CmsContentDraft를 CmsContent.DraftInput CmsContent.DraftDTO 로 합치면"** (2026-11-07). 최종 보고서 승인 후 확정된 정정이며, 범위는 본 Stage 에 기재한 타입 통합으로 한정한다.
- 이전 커밋: `8dfd3401f`(S1) · `af62038c4`(S2) · `9e2a67b58`(S3) · `22ac7e166`(S4) · `056a35470`(S5) · `2c299fe90`(승인 기록)
- 본 Stage 는 **동작·공개 계약을 바꾸지 않는 내부 타입 통합**이다. GraphQL SDL·UI 쿼리·DBML·테스트 기대 결과는 변경하지 않는다.

## 2. 변경 목적

저장소 공통 규칙(#90 "행위·결과 DTO를 도메인별 정적 중첩 클래스로 정리")에 맞춰, 콘텐츠 도메인의 결합 입력 타입을 `CmsContent` aggregate 하위에 정적 중첩으로 통합한다.

| 이전 | 이후 |
| --- | --- |
| `CmsContentDraft`(최상위 클래스) | `CmsContent.DraftInput` |
| `CmsContentDraft.DTO` | `CmsContent.DraftDTO` |

## 3. 변경 내용

### 3.1 타입 이동

- `now-cms-cmm/.../dto/CmsContent.java` 에 `DraftInput`(결합 입력 + `toDTO(compOid, userOid)`)과 `DraftDTO`(불변 저장 명령) 중첩 타입을 추가했다.
- `now-cms-cmm/.../dto/CmsContentDraft.java` 를 **삭제**했다.

```java
public static class DraftInput implements Serializable {
    private CmsContent.Input content;
    private CmsContentRevision.Input revision;
    private String expectedDraftRevOid;
    public DraftDTO toDTO(String compOid, String userOid) { ... }
}

public static class DraftDTO implements Serializable {
    private CmsContent.DTO content;
    private CmsContentRevision.DTO revision;
    private String expectedDraftRevOid;
}
```

### 3.2 참조 갱신 (12개 파일)

| 계층 | 파일 | 변경 |
| --- | --- | --- |
| service | `CmsContentService.java`, `DefaultCmsContentService.java`, `CmsContentGuard.java` | `saveWithRevision(CmsContent.DraftDTO)`, `validateSaveCommand(CmsContent.DraftDTO)` |
| graphql-service | `CmsContentGqlService.java`, `DefaultCmsContentGqlService.java` | `saveWithRevision(CmsContent.DraftDTO)` |
| graphql-controller | `CmsContentMutationGqlController.java` | `@Argument(name="input") CmsContent.DraftInput input` |
| graphql-controller | `CmsContentGraphQlInput.java` | `createCommand`/`updateCommand`/`command`/`requireContent` 시그니처를 `CmsContent.DraftInput`·`CmsContent.DraftDTO` 로 |
| 테스트 | `CmsContentDraftTest`, `DefaultCmsContentServiceTest`, `CmsContentTransactionIntegrationTest`, `CmsContentGqlControllerTest` | 타입 참조 갱신 |

### 3.3 함께 사라진 것

- `CmsContentDraft` 의 중첩 `Request`/`Response` 두 타입이 함께 삭제되었다. **사용 곳이 0건**이었고, `CmsContent` aggregate 의 `Request`/`RequestInput`/`Response`/`ResponseInput` 이 이미 동일한 역할을 담당한다.

### 3.4 바뀌지 않은 것 (공개 계약 동일)

| 대상 | 상태 |
| --- | --- |
| GraphQL SDL `input CmsContentDraftInput` | **변경 없음.** GraphQL 타입 이름은 Java 클래스 이름과 독립적이다 |
| UI 쿼리 등록(`CmsContentDraftInput!`) | **변경 없음** |
| `CmsContentDraftTest` 클래스 이름 | 유지. 삭제된 클래스 이름이 아니라 "draft 입력 계약"을 뜻한다 |
| DBML·엔티티·테스트 기대 결과 | 변경 없음 |

## 4. 검증 결과

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 00:15 | `./gradlew` now-cms 6개 모듈 `compileJava` | BUILD SUCCESSFUL (18s) |
| 2026-11-07 00:17 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | **BUILD SUCCESSFUL** (49s) — **70건 통과, 실패 0** (기존과 동일) |
| 2026-11-07 00:20 | `:now-admin-mvc-server:test --tests CmsContentGraphQlContractTest --tests CmsGraphqlSchemaTest` | 10건 중 2건 실패 — **기준선과 동일**. 계약 테스트 6/6 통과 |
| 2026-11-07 00:20 | `node scripts/export-cms-queries.cjs` | exit 0, 등록 쿼리 79건 (변경 없음) |
| 2026-11-07 00:21 | `git diff --check` | PASS (exit 0) |

- **잔여 `CmsContentDraft` 참조는 2건뿐**이다: 테스트 클래스 이름 `CmsContentDraftTest`, 그리고 SDL 타입 이름 `CmsContentDraftInput` 를 확인하는 계약 테스트의 문자열. 둘 다 의도된 것이다.
- 부작용: `spotlessApply` 가 범위 밖 파일 4개(`CmsContentRevision`, `CmsContentRevisionQueryGqlController`, 이벤트 리스너 2개)를 자동 재포맷 → **HEAD 로 복원**했다. 관리자 서버 테스트가 재생성한 `dist/js/nowjs.*.min.js` 8개도 **HEAD 로 복원**했다.

## 5. 남은 사항·한계

- 최종 보고서의 미해결 10건과 잔존 실패 2건은 **그대로 변하지 않는다**(본 Stage 가 해결하는 범위가 아니다).
- `CmsContent.DraftInput` 은 `CmsContent` aggregate 의 정적 중첩 타입이므로 `CmsContentRevision` 을 참조한다. `CmsContentRevision` 은 `CmsContent` 를 참조하지 않아 상호 의존이 생기지 않는다.

## 6. 다음 게이트

- 최종 결과보고서를 v2 로 개정해 본 정정을 반영했다. **최종 승인 재확인은 본 Stage 가 공개 계약·동작을 바꾸지 않으므로 불필요하다고 판단했으나**, 승인 범위를 다시 확인하고 싶으면 지정해 주십시오.
- merge·push·Issue #94 종료는 여전히 **별도 승인 대기**다.
