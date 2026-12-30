# #213 구현계획서 v1 — MVC 오류 상태와 공개 응답 계약 보완

## 1. 기준과 승인 범위

- [GitHub NowOne/now-msa #213](https://github.com/NowOne/now-msa/issues/213) · `m2`(V1.0.0) · `HIGH` · `local/task213` · 기준 `36e51d981`.
- [수행계획서 v1](task_m2_213.md)의 목표와 범위 승인 확인. 응답에 Batch 승인이 명시되지 않아 실행 방식은 **Interactive**다. Stage 1~3은 실행 순서이며 자동 승인 범위가 아니다.
- 이번 요청 범위는 구현계획서와 **Stage 1 소스 수정·검증·로컬 커밋**이다. Stage 1 완료 보고 이후 Stage 2의 소스 변경·로컬 커밋을 별도로 승인받는다. 최종 승인·통합·push·Issue 종료는 별도다.

## 2. 유지할 계약과 설계

| 경계 | 구현 방향 |
|---|---|
| 공개 메시지 | 승인된 기존 오류 코드·번들 문구를 정해진 분류에서만 조회한다. 예외 원문, 동적 메시지 인자, 원인 체인, 로그용 진단값을 공개 형태로 복사하지 않는다. 신뢰할 수 있는 공개 문구 조회가 실패하면 일반 오류 문구로 대체한다. |
| 일반 로그 | 기존 로거에서 서버가 생성·관리하는 상관 ID, 공개 오류 분류·상태 등 승인된 메타데이터만 남긴다. 신규 공용 헤더나 응답 필드, 운영 채널, 본문·예외 원문 수집을 추가하지 않는다. |
| REST | `CmmDTO.Response` 필드명·성공 응답·기존 등록 범위를 유지한다. 실패 봉투는 안전한 공개 값만 명시적으로 작성하고, `CmException` 전체를 변환하는 생성자(`CmmDTO.java:240–248`)로 내부 메시지나 인자를 복사하지 않는다. Stage 2에서 이미 있는 `statusCode`를 실제 HTTP 오류 상태와 맞춘다. |
| 상태 결정 | 프레임워크/도메인이 지정한 유효한 4xx·5xx만 보존하고, 그 밖의 실패는 500으로 분류한다. HTML은 기존 뷰와 모델 키를 유지하며 미커밋 응답에서 오류 상태만 일치시킨다. Boot 기본 속성은 프레임워크가 계산한 숫자 상태와 옵션을 그대로 유지한다. 기존 보호·공개 시그니처는 제거하지 않는다. |
| 관리자 소비 | `Ui25dApiController`만 기존 REST 어드바이스 선택 조건에 추가한다. 요청 경로, 인증·인가 규칙, 화면 뷰, 다른 REST 컨트롤러 범위와 관리자 서버의 고유 `/error` 서비스는 변경하지 않는다. 완료 증거는 격리된 MVC 처리에 한정한다. |

## 3. 구현 단계 및 파일 책임

모든 경로는 수행계획서 §5 허용 목록에 속한다. `J/`는 `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/exception/`이다.

| 단계 | 변경 파일 및 작업 | 수락 증거 |
|---|---|---|
| 1. 공개 오류·진단 분리 | `J/AbstractExceptionHandler.java`, `J/AbstractGlobalRestExceptionHandler.java`, 필요한 경우 `J/AbstractGlobalExceptionHandler.java`의 공개 문구 선택 호출부만 수정한다. `WebMvcErrorContractTest.java`에 메시지 선택·로그 메타데이터 계약을 추가한다. 테스트 대역·기존 관리 버전 의존성이 불가피한 경우만 모듈 `build.gradle`의 테스트 범위 변경을 사용한다. 관리자 선택 범위와 상태 결정은 이 단계에서 변경하지 않는다. | 합성 데이터만으로 공개 문구와 로그의 필드 제한, 상관 ID 기록, DTO 필드명·오류 뷰 유지, 기존 번들 계약 통과를 확인한다. |
| 2. 오류 상태 정합성 | `J/AbstractGlobalRestExceptionHandler.java`, `J/AbstractGlobalExceptionHandler.java`, `J/AbstractCmErrorAttributes.java`의 상태 처리를 정리한다. 같은 공통 테스트 파일에 유효 오류 상태·일반 500·Boot 기본 404와 메시지 옵션 계약을 추가한다. | REST HTTP 상태와 기존 `statusCode`의 일치, HTML 뷰와 상태, 기본 오류의 숫자 상태·프레임워크 옵션 유지. |
| 3. 관리자 조립·회귀 | 관리자 서버 `GlobalErrorRestExceptionHandler.java`와 신설 `GlobalErrorAdviceContractTest.java`. 기존 예외 처리기와 실제 대표 컨트롤러를 테스트 대역으로 최소 조립하고 선택 결과까지 확인한다. `Ui25dApiController.java`는 수정하지 않는다. | 대표 403·404·일반 500, JSON 형식과 봉투, 정상 응답, 기존 HTML 범위 유지. 기존 선택 테스트와 대상 포맷 검사, 최종 범위 리뷰. |

각 단계에서 해당 `aiworks/working/2026_12/task_m2_213_stage{N}.md`와 승인된 파일만 같은 로컬 커밋에 넣는다. 단계 3 이후 결과보고서와 todo 갱신, 최종 승인, 통합 판단을 분리한다.

## 4. 실행과 검증

Windows PowerShell, JDK 25, Gradle 9.1.0. 아래 검증은 Worktree 루트에서만 수행한다. 소스 변경은 향후 승인 범위에서만 실행한다.

**공통 단계 검증**

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:test `
  --tests 'com.nowone.web.mvc.spring.config.WebMessageBundleContractTest' `
  --tests 'com.nowone.web.mvc.spring.exception.WebMvcErrorContractTest' `
  :now-cm:now-cm-webmvc-boot:spotlessJavaCheck
```

**Stage 3 관리자 최소 조립과 기존 계약**

```powershell
.\gradlew.bat --offline --console=plain :now-mvc-server:now-admin-mvc-server:test `
  --tests 'com.nowone.web.mvc.controller.Ui25dApiControllerTest' `
  --tests 'com.nowone.web.mvc.spring.config.SecurityConfigAuthorizationTest' `
  --tests 'com.nowone.web.mvc.spring.exception.GlobalErrorAdviceContractTest' `
  :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck `
  -x ':now-cm:now-cm-webui:minifyJS'
```

**착수 전 근거**

- 신설 테스트 제외 상태의 두 모듈 드라이런 종료 0. `task213-verification-dry.log`에서 대상 테스트 두 태스크만 포함되고 `minifyJS`·생성 태스크가 포함되지 않음을 확인했다. 드라이런은 컴파일·테스트 성공의 증거가 아니다.
- 동일 Worktree의 기존 테스트 기준선은 신설 테스트를 제외하고 같은 오프라인 의존성·격리 조건으로 따로 기록한다. 실제 실행 종료 코드와 각 모듈 테스트 XML로 점검한다. 로컬 평가의 원본 Worktree 결과를 대체 근거로 삼지 않는다.
- `test` 필터는 실행 클래스만 제한하며 모든 기존 테스트 소스의 컴파일 오류를 피하지 못한다. 전체 서버, 공유 DB·외부 서비스, 생성 테스트, UI 산출물 재생성 및 오프라인 캐시 해결을 위한 외부 접근은 검증 범위 밖이다.
- 각 단계에서 태스크 그래프 또는 환경이 달라졌으면 드라이런을 재확인한다. 로그, XML 테스트 수·실패·건너뜀, 변경 경로 및 `git diff --check` 결과를 기록한다. 소스 변경 후 Graphify의 HTML 없는 갱신 정책을 적용하되 산출물은 승인 없이 커밋하지 않는다.

## 5. 위험·중단 및 롤백

- 소비자가 특정 비표준 실패 상태 또는 뷰를 의도적으로 요구하거나, 신규 공개 필드·공용 헤더·로그 채널 또는 범위 밖 의존성이 필요하면 중단하고 작업지시자에게 변경 범위를 요청한다.
- 기준선 실패는 환경·기존 소스·신규 회귀를 구분한다. 검증을 통과시키기 위해 승인되지 않은 소스·설정·의존성 버전 변경을 하지 않는다. UI 생성 제외가 필요한 리소스까지 제거한다면 Stage 3 실행 전에 격리 경로를 재승인받는다.
- 저장 데이터 변경이 없으므로 롤백은 승인된 로컬 Stage 커밋 단위로 검토한다. 현재 계획서로 통합·push·Issue 조작·워크트리 삭제를 승인받지 않는다.

## 6. 적용 Skill

- Hyper-Waterfall·Skill Router: `IMPL_PLAN`에서 `HIGH` 승인 게이트, 코드 및 계약 테스트의 책임·순서를 확정했다.
- `verification-planning`: 실행 그래프와 격리 성공 조건을 정했다. `java-coding-standards`·`tdd`·`code-review`는 소스 및 리뷰 단계에서 적용할 후보이며 이번에는 소스를 구현하지 않았다.
