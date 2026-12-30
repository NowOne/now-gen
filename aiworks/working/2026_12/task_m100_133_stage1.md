# #133 Stage 1 완료 보고서 — Scene 콘텐츠 유형·저장·리비전 검증

- Issue: [GitHub #133](https://github.com/NowOne/now-msa/issues/133) — `[UI25D] Stage 7 — now-cms 저장·리비전·미리보기·발행`
- Milestone: `m100`(V1.0.0) · 작업 브랜치: `local/task133`(Worktree `../wt/task133/now-msa`)
- Hyper-Waterfall 상태: `STAGE_IMPLEMENTING`(Stage 1 완료) · Batch 모드(Stage 1~4 사전 일괄 승인)
- 구현 근거: [구현계획서 v1 §2 Stage 1](../../plans/2026_12/task_m100_133_impl.md) · 설계서 v0.5 §16·§16.1·§22.2

## 1. 변경 파일

| 파일 | 구분 | 내용 |
|---|---|---|
| `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/constant/CmsConst.java` | 수정 | `ContentType.SCENE = "SCENE"` 상수 추가(+7줄, javadoc 갱신) |
| `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/util/CmsSceneValidator.java` | 신규 | Scene JSON 작성용·실행용 검증기(약 800줄) |
| `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/util/CmsSceneValidatorTest.java` | 신규 | 검증기 단위 테스트 17건 |
| `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java` | 수정 | SCENE 저장·REVIEW/PUBLISHED 전이 시 상태별 검증 분기(+헬퍼 3개) |
| `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentServiceTest.java` | 수정 | SCENE 저장 경로 테스트 6건 추가 |
| `now-cms/now-cms-webmvc-server/src/test/java/com/nowone/web/mvc/spring/media/FlmMediaValidatorTest.java` | 수정 | 기존 기준 실패 2건의 낡은 단언을 현행 계약(스키마 기반 테넌트 분리)에 맞게 갱신 |

### CmsSceneValidator 위치 선정 근거

`now-cms-cmm`(공통)의 `com.nowone.cms.cmm.util` 에 두었다. 이유는 다음과 같다.

1. `now-cm-cmm` 의 공용 `JsonUtil`(`api` 의존)에 접근할 수 있는 가장 낮은 계층이라 신규 의존성·순환 참조 없이 재사용 가능하다.
2. 기존 검증·경로 유틸(`CmsRoutePath`, `CmsBoardPath` 등)이 cmm util 에 있어 계층 관례와 일치한다.
3. Stage 2(미리보기 재검증)·Stage 3(발행 재검증)에서 service-default 외 경로(persistence·graphql-controller)도 재사용해야 하므로, 모든 now-cms 모듈이 의존하는 cmm 이 적합하다.

### 검증 설계(§16·§16.1 기준)

- **작성용(DRAFT 저장)**: JSON 구조·`schemaVersion`(1.0 고정)·`id` 계약(식별자 패턴), 알 수 없는 필드 거부(전 계층), Object/Asset/Window/Behavior ID 유일성(종류별 이름 공간 — 서로 다른 종류의 같은 ID 는 허용), 모든 깊이의 `__proto__`/`constructor`/`prototype` 키 차단. 불완전 초안(name·scene·컬렉션 누락)은 허용하고 하드 구조 오류만 거부한다.
- **실행용(REVIEW/PUBLISHED 대상)**: 작성용 + 필수 속성(name·scene.world/viewport/projection), `ref/type/version` 참조 계약(visual.asset→assets 정의, behavior.ref→behaviors 정의, openWindow target→windows 정의, Asset type 은 §14 유형 집합), 허용 조합(image visual 의 asset 필수, grid layout 의 columns/rows 필수, Object 는 preset 또는 컴포넌트 1개 이상). 실행 불가 정의는 거부한다.
- JSON 처리는 기존 `JsonUtil`(Gson) 재사용 — **신규 의존성 0건**(JSON Schema 라이브러리 미선정, §24.3 F13 기본안 대응).
- 예외 규약: 문법 오류 → 공통 `JSON_SYNTAX_ERROR`, 구조·계약 오류 → `DATA_VALIDATE_ERROR`(인자에 오류 JSON 경로)로 기존 `CmsContentGuard` 관례를 따른다.
- 제한: §16 예제에 스키마가 정의되지 않은 컴포넌트(motion·animation·direction 등)는 객체 형태·차단 키만 검사한다. 설계 확정 시 허용 필드 집합 확장 대상(위험 §5 참조).

### DefaultCmsContentService 통합

- `save()`(add/edit, 항상 새 DRAFT 리비전 생성): `cnt_type='SCENE'` 이면 작성용 검증. 본문 포맷 미지정 시 기본값을 `JSON` 으로 하고, 명시된 포맷이 JSON 이 아니면 `bodyFormat` 오류로 거부.
- `review()` 중 `SUBMIT`(→REVIEW)·`APPROVE`(→PUBLISHED): 작업중 리비전 본문을 실행용 검증(`REJECT` 는 DRAFT 복귀이므로 제외).
- `publishRevision()`: 발행 전환 직전 대상 리비전을 실행용 검증(발행 재검증 진입점, Stage 3 확장 기반).
- `DefaultCmsContentRevisionService` 는 직접 add/edit/remove 가 `UNSUPPORTED_OPERATION` 로 차단되어 있어 검증 통합 지점이 콘텐츠 저장 경로로 일원화된다(구현계획서 §2 Stage 1 의 "리비전 저장 시 동일 적용"은 이 일원화 경로로 충족).

### 기존 기준 실패 2건 수정(FlmMediaValidatorTest)

#112(compOid 제거·테넌트=스키마) 리팩터링에서 `FlmMediaValidator` 본문은 "회사 비교 없이 존재 여부만 판정"으로 바뀌었으나 테스트 2건이 구 계약(회사 비교)을 검증하던 **착수 시점 기존 실패**였다. 검증 게이트(종료 코드 0) 충족을 위해 현행 계약·AGENTS.md 멀티테넌트 원칙에 맞게 단언을 갱신했다. 허용 파일 목록(`now-cms/**`) 내이며 본문 구현 변경은 없다.

## 2. 검증 명령과 결과

명령(기준선·최종 동일):

```bash
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test
```

| 시점 | 종료 코드 | 결과 |
|---|---|---|
| 기준선(착수, 소스 변경 전) | 1 | `now-cms-webmvc-server` `FlmMediaValidatorTest` 2건 실패(기존 기준 실패, §1 기재). 나머지 4개 모듈 통과 |
| 최종(Stage 1 종료) | 0 | 5개 모듈 전부 통과 — cmm 52, service-default 308, persistence-jpa 36, graphql-controller 89, webmvc-server 14 (합계 499, 실패 0, 스킵 0) |

- 신규 실패 0 · 기준선 초과 실패 0(기준선 실패 2건은 본 Stage 에서 계약 갱신으로 해소).
- 중간 과정: 1차 실행에서 제 검증기 컴파일 오류(`name` 필수 인자 누락)·테스트 JSON 오타·과도한 실행용 필수 제약(windows/behaviors 컬렉션 무조건 필수 → 참조 시에만 필요하도록 완화)을 수정한 뒤 통과했다.
- `spotlessApply`(palantirJavaFormat)는 변경 3개 모듈에 한정 적용, 포맷 변경 파일이 허용 목록 내인지 `git status` 로 확인했다.

## 3. 미실행 항목(NOT_RUN)

| 항목 | 사유 |
|---|---|
| WebUI `dist/` 재생성 | §8 검증 정책상 Batch 검증 제외 |
| 관리자 서버 부작용 테스트 | 동일(Stage 4 통합 시에도 미실행 명시) |
| GraphQL 스키마 수정 | Stage 1 범위 아님(기존 `cms.*.graphqls` 수정 없음) |
| `graphify update .` | 수행계획서 §4 에 따라 소스 변경 후 갱신 대상이나 Stage 4 통합 시점에 일괄 실행 예정(증분 갱신 분량은 커밋 범위 내) |

## 4. 상태 갱신

- `.scratch/workflow/state/task_github_133.md`: `workflow.stage: 1` 유지(구현 완료·검증 기록 추가), 검증 결과 2행(기준선·최종) 및 Stage 1 자동 승인 증거(출처: 사전 일괄 승인(계획서 v1 §6 승인)) 추가. state 는 `STAGE_IMPLEMENTING` 유지(다음 단계는 작업지시자 확인 대기).
- `aiworks/todos/2026_12/todo_20261201.md`: Stage 1 완료 항목 추가.

## 5. 위험·미해결 사항

1. **미정의 컴포넌트 스키마**: motion·animation 등 §16 예제 밖 컴포넌트는 형태 검사에 그친다. UI25D 런타임 스키마 확정 시 `CmsSceneValidator` 허용 필드 집합 확장 필요(별도 작업).
2. **Preset/Asset 참조 버전 고정**: `version` 필드 형식(존재·비지 않음)만 검증하고 Registry 실재 확인은 Stage 3 발행 재검증·버전 고정 시점 과제다.
3. **FlmMediaValidatorTest 갱신**: 기존 기준 실패 해소 목적의 계약 갱신이므로 최종 승인 시 참고 필요(본문 구현 변경 없음).
4. **다음 단계 진입 조건**: Stage 2(미리보기·인가·테넌트 격리)는 본 보고서의 검증 통과와 함께 Batch 자동 진행 조건(§3.1.2)을 만족한다.
