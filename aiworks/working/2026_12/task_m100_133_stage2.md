# #133 Stage 2 완료 보고서 — 미리보기·인가·테넌트 격리

- Issue: [GitHub #133](https://github.com/NowOne/now-msa/issues/133) — `[UI25D] Stage 7 — now-cms 저장·리비전·미리보기·발행`
- Milestone: `m100`(V1.0.0) · 작업 브랜치: `local/task133`(Worktree `../wt/task133/now-msa`)
- Hyper-Waterfall 상태: `STAGE_IMPLEMENTING`(Stage 2 완료) · Batch 모드(Stage 1~4 사전 일괄 승인)
- 구현 근거: [구현계획서 v1 §2 Stage 2](../../plans/2026_12/task_m100_133_impl.md) · 설계서 v0.5 §18·§22.1·§22.2
- 기준선: Stage 1 최종(5개 모듈 종료 코드 0, 499건 통과)

## 1. 변경 파일

| 파일 | 구분 | 내용 |
|---|---|---|
| `now-cms-service-default/.../DefaultCmsPreviewTokenService.java` | 수정 | `validate()` 에 SCENE 실행용 재검증 통합(+저장소 2개 생성자 주입, +헬퍼 1개) |
| `now-cms-service-default/.../PreviewTokenTestSupport.java` | 수정 | 실제 어댑터 조립에 콘텐츠·리비전 저장소 추가(`CmsContentRevisionEntity` 등록 포함) |
| `now-cms-service-default/.../DefaultCmsPreviewTokenServiceTest.java` | 수정 | SCENE 3건 추가(실행가능만 허용·비 SCENE 미검증·변조 거부) |
| `now-cms-service-default/.../CmsPreviewTokenIntegrationTest.java` | 수정 | 실DB 통합 3건 추가(실행가능 SCENE 미리보기 OK·실행불가 거부·타 스키마 토큰 거부) |
| `now-cms-webmvc-server/.../CmsPreviewTokenValidateControllerTest.java` | 수정 | Scene 실행불가 오류 전달 케이스 1건 추가 |

### 통합 설계

- **미리보기 실행용 재검증**: `DefaultCmsPreviewTokenService.validate()` 의 토큰·scope·경로 검증 통과 후, 대상 콘텐츠가 `cnt_type='SCENE'` 이면 **작업중 리비전** 본문으로 `CmsSceneValidator.validateRuntime()` 을 재수행한다. 실행 불가 정의는 `DATA_VALIDATE_ERROR`(본문 JSON 경로 인자)로 거부되어 토큰 상태 오류(`ACCESS_DENIED`)와 구분된다. 발급(`issue`)·폐기·목록 로직은 수정하지 않았다(최소 통합).
- **조회 방식**: 저장소 직접 조회(`CmsContentRepository.get`·`CmsContentRevisionRepository.get`)를 사용해 기존 `DefaultCmsContentService` 와 동일한 의존 계층을 유지했다. 콘텐츠·리비전이 없거나 SCENE 이 아니면 재검증을 건너뛰어 기존 동작(비 SCENE 콘텐츠)에 영향이 없다. 테넌트는 스키마로 구분되므로 회사 비교를 추가하지 않았다(AGENTS.md 멀티테넌트 원칙).
- **인가·테넌트 격리 검증 방식**:
  - 미인가(변조 토큰) 요청은 SCENE 재검증 **이전** 토큰 검증에서 `ACCESS_DENIED` 로 차단됨을 단위·통합 테스트로 고정했다(본문 조회가 일어나지 않음을 `verify(never())` 로 증명).
  - 테넌트 격리는 스키마 분리가 원천이므로, `PreviewTokenTestSupport` 인스턴스 2개(별도 H2 스키마 = 타테넌트)로 **다른 스키마에서 발급된 토큰이 이 스키마에서 거부됨**을 실제 어댑터 경로로 검증했다. `comp_oid` 기반 격리 코드는 추가하지 않았다.
  - 기존 Guard(`CmsContentGuard`·`CmsPreviewTokenGuard`)는 유형 무관 규칙이므로 코드 변경 없이 SCENE 에 동일 적용된다(경로·scope·소유 검증 테스트가 그대로 통과).

## 2. 검증 명령과 결과

```bash
./gradlew :now-cms:now-cms-cmm:spotlessApply :now-cms:now-cms-service-default:spotlessApply :now-cms:now-cms-webmvc-server:spotlessApply -q
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test
```

| 시점 | 종료 코드 | 결과 |
|---|---|---|
| 기준선(Stage 1 최종) | 0 | 499건 통과 |
| Stage 2 최종 | 0 | cmm 52 · service-default **314**(+6) · persistence-jpa 36 · graphql-controller 89 · webmvc-server **15**(+1) = **506건, 실패 0, 스킵 0** |

- 신규 실패 0 · 기준선 초과 실패 0. `spotlessApply` 는 변경 3개 모듈 한정, 포맷 결과가 허용 목록 내 파일에만 반영됨을 `git status` 로 확인했다.
- 중간 과정: 1차 실행에서 변조 토큰 단위 테스트의 mock 이 변조된 해시 조회까지 통과시켜 실패 → "변조 해시는 행 조회 실패"로 수정 후 통과.
- WebUI `dist/*.min.js.map` 재생성은 이번 실행에서 발생하지 않았다(발생 시 커밋 전 복원 규칙 유지).

## 3. 미실행 항목(NOT_RUN)

| 항목 | 사유 |
|---|---|
| WebUI `dist/` 재생성·관리자 서버 부작용 테스트 | §8 검증 정책상 Batch 검증 제외 |
| GraphQL 스키마 수정 | Stage 2 범위 밖(기존 `cms.*.graphqls` 재사용) |
| `graphify update .` | Stage 4 통합 시점 일괄 실행 예정 |

## 4. 상태 갱신

- `.scratch/workflow/state/task_github_133.md`: `workflow.stage: 2`, 검증 결과 행(Stage 2 최종), Stage 2 자동 승인 증거(출처: 사전 일괄 승인(계획서 v1 §6 승인)) 추가. state 는 `STAGE_IMPLEMENTING` 유지. `.scratch` 는 `.gitignore` 대상이라 커밋하지 않는다(Stage 1 과 동일 취급).
- `aiworks/todos/2026_12/todo_20261201.md`: #133 섹션에 Stage 2 완료 항목 추가.

## 5. 위험·미해결 사항

1. 미리보기 재검증 대상은 **작업중(draft) 리비전** 본문이다. 발행 본문 고정·발행 재검증은 Stage 3 범위이며, 미리보기 정의가 Stage 3 결과와 어긋나지 않는지 Stage 4 통합에서 확인한다.
2. 검증 대상 본문이 비어 있으면(리비전 행 없음·본문 없음) 재검증을 건너뛴다. 미리보기 화면(Stage 4 샘플)에서 빈 본문 렌더링 동작과 함께 최종 확인할 사항이다.
3. 테넌트 격리 증명은 H2 인메모리 스키마 2개 기반이다. 운영 DB 의 스키마 라우팅 자체는 `now-cm-multi-tenant` 계층의 검증 범위(본 Issue 밖).
4. 다음 단계: Stage 3(발행·버전 고정·Route 실행) — 본 보고서의 검증 통과로 Batch 자동 진행 조건(§3.1.2) 충족.
