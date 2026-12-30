# #213 Stage 1 — 공개 오류 문구와 내부 진단 분리

- `m2`(V1.0.0) · `local/task213` · Interactive · [구현계획서 v1](../../plans/2026_12/task_m2_213_impl.md).
- Stage 1 소스·검증·로컬 커밋은 작업지시자의 명시적 승인 범위다. Stage 2 및 통합은 포함하지 않는다.

## 변경

- `AbstractExceptionHandler`: 명시적으로 허용된 기존 오류 코드와 메시지만 선택한다. 번역 조회는 예외 인자를 사용하지 않으며 유효한 문구를 얻지 못하면 일반 문구를 표시한다. 일반 로그에는 서버 생성 상관 ID와 승인된 오류 코드만 전달하고 예외 원문·스택·인자를 전달하지 않는다.
- `AbstractGlobalRestExceptionHandler`: 실패 봉투 및 HTTP 500 상태는 유지하고 메시지 값만 안전한 조회 결과로 만든다. `AbstractGlobalExceptionHandler`: 기존 오류 뷰·모델 키를 유지하고 공통 공개 문구를 사용한다. 허용 목록 밖의 도메인 오류 코드는 공개 서버 오류로 분류된다.
- `WebMvcErrorContractTest`: 격리된 대역으로 REST 실패 봉투, HTML 뷰와 모델, 공개 메시지 대체 규칙 및 로그 필드를 확인한다. 관리 서버 조립·인가 설정·HTTP 상태 정책·기본 오류 속성은 변경하지 않았다.

## Stage 1 검증

| 검증 | 결과 및 증거 |
|---|---|
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:spotlessJava "-PspotlessIdeHook=<Stage 1 Java 4개 절대 경로를 쉼표로 결합>"` | 종료 0. 지정한 파일 4개만 Palantir 포맷. `task213-stage1-format.log`. |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:test --tests 'com.nowone.web.mvc.spring.config.WebMessageBundleContractTest' --tests 'com.nowone.web.mvc.spring.exception.WebMvcErrorContractTest' :now-cm:now-cm-webmvc-boot:spotlessJavaCheck` | 종료 0. 기존 4건과 신규 10건 모두 통과. 실패·오류·건너뜀 0. `task213-stage1-test.log`, 대상 모듈 `build/test-results/test/TEST-*.xml`. |
| `git diff --check` 및 변경 목록 | 종료 0. 변경 파일은 수행계획서 §5 범위 안이다. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0` 환경의 `graphify update .` | 이 Worktree에서 HTML 없이 실행 요청. 완료 결과는 로컬 Workflow State와 `task213-stage1-graphify.log`에서 확인하며, 생성물은 커밋하지 않는다. |

로그는 OpenCode 임시 디렉터리에 보관했다.

## 기준선 및 범위 제한

- 공통 모듈 기준선: 기존 `WebMessageBundleContractTest` 4건, 실패·오류·건너뜀 0.
- 관리자 별도 기준선은 UI 리소스 생성 태스크를 제외하고 실행했다. 기존 `Ui25dApiControllerTest` 17건 통과; `SecurityConfigAuthorizationTest` 11건 중 `addRolesUrls_shouldIncludeHiPatterns`, `getRolesUrls_shouldIncludeAllProtectedUrls` 2건 실패. 결합 실행 종료 1(`task213-verification-baseline.log`); 관리자 인가 파일은 이번 변경 범위 밖이며 두 실패는 Stage 3 전에 검토할 기존 기준선이다.
- 운영 서버·로그 수집 시스템·공유 데이터베이스는 사용하지 않았다. 실제 관리자 조립과 HTTP 상태 정합성은 후속 단계이며 이 결과로 통과를 추정하지 않는다.

## 적용 및 다음 게이트

- Hyper-Waterfall·Skill Router, `java-coding-standards`, `verification-planning`에 따라 Stage 1 범위에서 작업했다.
- 다음: Stage 1 결과 승인과 Stage 2 소스 변경·검증·로컬 커밋의 별도 승인.
