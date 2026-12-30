# #213 최종 결과보고서 v1 — MVC 오류 상태와 공개 응답 계약 보완

## 1. 작업 기준과 판정

- [GitHub NowOne/now-msa #213](https://github.com/NowOne/now-msa/issues/213) · `m2`(V1.0.0) · `HIGH` · `local/task213` · 기준 `36e51d981`.
- 범위: `now-cm-webmvc-boot` 공통 오류 처리, 오류 메시지 번들의 다국어 대체 문구, 관리자 서버 `Ui25dApiController`의 REST 어드바이스 선택. #211의 기본 오류 서비스, 컨트롤러 업무 로직, 인가 정책, 운영 설정과 DB는 변경하지 않았다.
- **승인된 구현 범위와 신규 계약 검증은 완료했다.** 최종 선택 실행은 기존 관리자 인가 테스트 실패 2건으로 종료 1이다. 신규 실패는 없지만 전체 검증 통과 또는 운영 적합으로 판정하지 않는다. 이 보고서와 작업 결과는 **최종 승인 대기**다.

## 2. 단계별 결과와 로컬 커밋

| 단계 | 결과 | 보고서 · 커밋 |
|---|---|---|
| 1 | 공개 오류는 승인된 코드·문구만 사용한다. 공통 오류 로그는 서버 생성 상관 ID와 공개 오류 코드를 기록하고 예외 상세를 넘기지 않는다. | [Stage 1](../../working/2026_12/task_m2_213_stage1.md) · `31f294215` |
| 1 보완 | `CmErrorCode.PUBLIC_ERROR_FALLBACK`을 기본·한국어·영어 메시지 번들에 등록했다. 같은 언어의 호환 사본도 일치시켰다. 메시지 선택에만 사용하며 공개 오류 ID는 바꾸지 않았다. | [Stage 1 보완](../../working/2026_12/task_m2_213_stage1_v2.md) · `b146205dc` |
| 2 | REST HTTP 상태와 기존 본문 `statusCode`를 맞췄다. HTML은 아직 전송되지 않은 응답에만 상태를 적용하고, Boot 기본 오류 속성은 숫자 상태와 옵션을 보존한다. | [Stage 2](../../working/2026_12/task_m2_213_stage2.md) · `2549853a7` |
| 3 | 기존 관리자 REST 선택에 `Ui25dApiController`를 타입으로 추가했다. 정상 장면 응답, 403·404·500의 JSON 실패 봉투, 대상 밖 HTML 오류 뷰를 격리 검증했다. | [Stage 3](../../working/2026_12/task_m2_213_stage3.md) · `12affd857` |

- 직접 승인 구간: 수행계획서 v1, 구현계획서 v1과 Stage 1, v2 범위와 Stage 1 보완, Stage 1 보완 결과 및 Stage 2, Stage 2 결과 및 Stage 3, Stage 3 결과 및 최종 보고서 작성·로컬 커밋. Batch 자동 승인 단계는 없다.
- `java-coding-standards`, `verification-planning`, Hyper-Waterfall·Skill Router를 적용했다. 별도의 전체 저장소 코드 리뷰나 전체 빌드를 실행한 것은 아니다.

## 3. 최종 상태의 검증 증거

최종 소스 커밋 `12affd857`에서 별도 코드 변경 없이 Stage 3 선택 실행의 XML과 로그를 다시 대조했다. 정확한 Gradle 명령, 테스트 선택, 제외한 UI 생성 태스크는 [Stage 3 검증 명령](../../working/2026_12/task_m2_213_stage3.md#검증-명령)에 기록했다.

| 검증 | 결과 |
|---|---|
| `WebMessageBundleContractTest` | 4/4 통과 |
| `WebMvcErrorContractTest` | 26/26 통과 |
| `GlobalErrorAdviceContractTest` · `Ui25dApiControllerTest` | 각각 4/4 · 17/17 통과 |
| `SecurityConfigAuthorizationTest` | 11건 중 9건 통과. `addRolesUrls_shouldIncludeHiPatterns`, `getRolesUrls_shouldIncludeAllProtectedUrls` 두 실패는 착수 기준선과 동일 |
| 결합 실행 | 종료 1. **62건 중 60건 통과, 기존 실패 2건, 신규 실패·오류·건너뜀 0**. `task213-stage3-test.log`와 두 모듈 `build/test-results/test/TEST-*.xml` 대조 |
| 포맷과 범위 | 관리자 및 공통 모듈 Spotless 통과. `git diff --check 36e51d981..HEAD` 종료 0. 승인 범위 파일만 변경 |
| Graphify | `GRAPHIFY_VIZ_NODE_LIMIT=0`의 `graphify update .` 종료 0. HTML 미생성, 산출물 미커밋. 일부 SQL 파서 누락과 파일 추출 경고는 `task213-stage3-graphify.log`에 기록 |

Gradle 로그는 OpenCode 임시 디렉터리에 있다. `--offline`과 테스트 클래스 필터를 사용했으며 공유 DB·외부 서비스·GenTest·UI 리소스 재생성은 실행하지 않았다.

## 4. 남은 위험과 다음 결정

- **기존 관리자 인가 기준선 2건:** 이 이슈에서 원인을 수정하지 않았다. 통합 전에 담당자가 이를 후속 조치할지, 현재 기준선으로 명시적으로 수용할지 결정해야 한다.
- **운영 검증 한계:** 실제 배포의 서버·보안 필터 전체, 관리자 자체 `/error`, 프록시 응답, 운영 로그 수집 경로는 검증하지 않았다. 대표 컨트롤러의 자체 샘플 해석 로그는 이번 공통 어드바이스 변경 밖에 있다. 운영 로그 전체의 민감정보 비노출을 주장하지 않는다.
- **되돌리기:** 스키마와 저장 데이터 변경이 없다. 필요하면 승인 절차를 거쳐 의존 순서의 역순으로 관련 Stage 커밋을 되돌리는 방안을 검토한다. 기존 이력은 재작성하지 않는다.
- **승인 상태:** Stage 3 결과 및 이 보고서 작성·로컬 커밋은 승인됐다. 보고서 최종 승인, 원본 `local/devel`과의 통합, push, Issue 종료, Worktree 정리는 승인되지 않았다. 원본의 현재 브랜치·미커밋 작업과의 충돌은 통합 게이트에서 새로 확인한다.
