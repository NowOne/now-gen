# #211 구현계획서 v1 — 기본 MVC 오류 계약 및 회귀 검증

- [GitHub #211](https://github.com/NowOne/now-msa/issues/211) · `m2`(V1.0.0) · `HIGH / Full` · `local/task211` · 기준 `c09d2ff0e`.
- 상위 계약: [수행계획서 v1](task_m2_211.md) §4·§5. Stage 1~3의 Batch 사전 일괄 승인은 확보했다. 이 문서의 구현계획·소스 변경·로컬 커밋 승인은 별도이며 아직 대기 중이다.

## 1. 구현 계약

변경은 `defaultErrorHttpService` 빈에만 적용한다. URL 설정 키와 기본값, GET·POST 매핑, 서비스 메서드 시그니처, 소비 서버의 기존 `302` 및 추상 클래스의 동작은 유지한다.

| 진입 경로 | 상태 | 뷰와 공개 데이터 |
|---|---|---|
| `/error`, `/error/state` | Servlet의 `RequestDispatcher.ERROR_STATUS_CODE`가 정수 400~599이면 사용한다. 그 외에는 응답의 기존 상태가 400~599이면 유지하고, 아니면 `500`을 사용한다. | `403/404/500`은 각각 `error/403`, `error/404`, `error/500`. 그 외에는 `error/error`. `/error/state`는 동일 계약을 공유하며 별도 리다이렉트는 하지 않는다. |
| `/error/denied` | `403` | `error/403`. 소비자의 기존 리다이렉트 대상 URL은 그대로 둔다. |
| `/error/userlock` | `403` | `error/userlock`. 잠금 여부를 판정하거나 상태를 저장하지 않는다. |

- 네 경로에서 기존 버전 모델과 `status`, `message` 호환 키를 제공한다. 일반 오류 뷰의 `error_msg`에는 고정 안내 문구만 사용한다. 공개 문구와 숫자 상태는 버전 모델을 복사한 뒤 설정한다. 예외, 예외 메시지·스택, 요청 URI·매개변수는 공개 모델이나 `Location`에 복사하지 않는다.
- 상태는 응답이 커밋되지 않았고 목표 상태와 현재 상태가 다를 때만 `setStatus`로 설정한다. `sendError`, 응답 초기화, 리다이렉트 추가는 하지 않는다.
- 필터 및 데코레이터는 **테스트만** 추가한다. 현행 세션 획득 방식과 실제 세션 ID를 유지하고, `ScopedValue`와 MDC 정리의 관찰 가능한 계약을 확인한다.

## 2. 단계와 증거

| 단계 | 변경·증거 | 종료 기준 |
|---|---|---|
| 1. 오류 응답 | `DefaultErrorHttpService.java`, 모듈 `build.gradle`의 테스트 전용 `spring-test` 설정, `AbstractCmErrorControllerTest.java` 및 Stage 1 보고서. 다른 빈은 모의 `HttpModelService`를 사용하고, 테스트 전용 컨트롤러가 실제 기본 서비스에 위임한다. | Standalone MockMvc로 기본 매핑, GET·POST, 속성 우선순위와 대체 상태, 전용/일반 뷰, 신규 `Location` 없음 및 공개 모델의 내부 예외 비노출을 확인한다. 이미 커밋된 응답은 서비스 직접 테스트로 상태 유지와 `sendError` 미호출을 확인한다. |
| 2. 컨텍스트 정리 | `CmRequestContextFilterTest.java`, `CmRequestContextTaskDecoratorTest.java` 및 Stage 2 보고서. Servlet 대역과 현재 스레드에서 제어한 제출·실행 컨텍스트를 사용하며 쓰레드 타이밍에 의존하지 않는다. | 필터 체인 안에서 요청 ID와 실제 세션 ID가 컨텍스트·MDC에 보이고, 정상/예외 이후 바인딩과 MDC가 남지 않으며 다음 요청에 이전 값이 섞이지 않는다. 데코레이터는 제출 시점 값 전파·정상/예외 종료 시 실행측 MDC 복원을 검증한다. |
| 3. 누적 검증 | 소스 추가 변경 없이 Stage 3 보고서를 작성한다. 기존 5개 테스트 클래스와 신규 테스트를 동일 모듈 태스크에서 함께 검증한다. | 실행 0건 또는 `NO-SOURCE`가 아니며 실패·오류·건너뜀 0을 JUnit XML과 종료 코드로 확인한다. 동일 검증 트리의 모듈 빌드·Spotless·Graphify·diff와 허용 목록을 대조한다. |

Stage 1에 착수하기 전, 구현 승인 후 아직 소스를 바꾸지 않은 상태에서 기존 모듈 테스트와 Spotless 기준선을 기록한다. 현재 기록된 34건은 선행 작업의 근거이며 새 기준선 실행을 대신하지 않는다. Stage 1 커밋부터 수행·구현계획과 todo를 함께 보존하며, 승인된 스테이지마다 검증 종료 후 해당 소스와 보고서만 커밋한다. Stage 3 후 작성할 최종 결과 보고서의 승인과 통합은 별도다.

## 3. 실행 명령과 통제

다음 명령은 작업 Worktree 루트에서 실행한다. 첫 실행 및 태스크 그래프가 바뀐 경우 같은 명령에 `--dry-run`을 붙여 GenTest·서버 기동·게시·소스 생성이 포함되지 않는지 확인한다.

```powershell
# 소스 변경 전 기준선
.\gradlew.bat :now-cm:now-cm-webmvc:test :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain

# Stage 1
.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.cm.controller.abst.AbstractCmErrorControllerTest' :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain

# Stage 2
.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilterTest' --tests 'com.nowone.web.mvc.cm.ctx.CmRequestContextTaskDecoratorTest' :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain

# Stage 3: 누적 모듈 검증
.\gradlew.bat :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain

# 소스 변경 후 작업 Worktree 로컬 그래프 갱신(HTML 금지)
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'
graphify update .
```

- 포맷 적용이 필요하면 이번 Stage의 Java 경로만 `spotlessJavaApply -PspotlessIdeHook=<대상 절대 경로 목록>`에 넘긴다. `git ls-files --eol`과 `git diff --check`를 확인하고 Git 설정은 변경하지 않는다.
- 검증 소유자는 오케스트레이터다. 로그는 승인된 OpenCode 임시 디렉터리, JUnit XML은 대상 모듈 `build/test-results/test/`에서 확인한다. 정확한 명령·종료 코드·테스트 수·로그/보고서 경로를 단계 보고에 남긴다. 읽기 전용 빌드·테스트 계획의 검토와 성공 실행은 구분한다.
- 범위 상한은 수행계획 §5의 파일 목록 및 Stage 1~3(120분·30파일·6커밋)이다. 범위 밖 의존성 추가, 테스트 실패, 미결 결정 발견 등 강제 중단 시 `hold: BLOCKED`를 기록하고 미완료 Stage는 커밋하지 않는다. 마지막 승인 성공 Stage 커밋 이후의 대안을 자동 적용하지 않는다.
- 운영 DB, 외부 서비스, 실제 브라우저/Thymeleaf 렌더링, 서블릿 컨테이너의 운영 오류 재디스패치, 관리자 서버 전체 조립·보안 정책은 검증하지 않는다. 롤백은 별도 승인 후 Stage 커밋 역순 revert이며 데이터·스키마 복구는 필요 없다.

## 4. 현재 요청하는 승인

이 구현계획서 v1과 Stage 1~3의 소스·테스트 수정 및 단계별 로컬 커밋 승인. 이미 받은 Batch 사전 일괄 승인은 이 범위 안에서만 적용한다. 최종 결과 승인과 merge·push·Issue 종료는 포함하지 않는다.
