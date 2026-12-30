# #213 Stage 2 — 공통 MVC 오류 상태 정합성

- `m2`(V1.0.0) · `local/task213` · Interactive · [구현계획서 v1](../../plans/2026_12/task_m2_213_impl.md) Stage 2.
- Stage 1 보완 결과와 Stage 2의 소스 수정·검증·로컬 커밋에 대해 작업지시자 승인을 받았다. Stage 3 및 통합은 승인되지 않았다.

## 변경

- REST 오류는 프레임워크 `ErrorResponse` 또는 `CmException`이 명시한 4xx·5xx를 보존한다. 그 밖의 오류는 500으로 분류하며 HTTP 상태와 `CmmDTO.Response.statusCode`를 같은 값으로 설정한다. 기존 실패 봉투, 공개 오류 ID와 안전한 메시지 선택은 유지한다.
- HTML 오류는 응답이 아직 커밋되지 않았을 때만 같은 상태 규칙을 적용한다. 기존 뷰 이름과 모델 키는 변경하지 않는다.
- Boot 기본 `ErrorAttributes`의 숫자 상태와 포함 옵션을 유지한다. 기존 접근자와 시그니처는 호환성을 위해 남기되, 기본값이 더 이상 요청별 오류 속성을 덮어쓰지 않는다.

## 검증 범위

| 검증 | 결과 |
|---|---|
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:spotlessJava "-PspotlessIdeHook=<변경 Java 4개 절대 경로>"` | 종료 0, 지정 파일만 포맷. `task213-stage2-format.log`. |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:test --tests 'com.nowone.web.mvc.spring.config.WebMessageBundleContractTest' --tests 'com.nowone.web.mvc.spring.exception.WebMvcErrorContractTest' :now-cm:now-cm-webmvc-boot:spotlessJavaCheck` | 종료 0. 번들 4건·오류 26건, 실패·오류·건너뜀 0. `task213-stage2-test.log`와 모듈 테스트 XML. |
| `git diff --check` | 종료 0. 관리자 서버 및 메시지 번들은 미변경. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0` 환경의 `graphify update .` | HTML 없이 갱신 실행. 종료 결과는 로컬 Workflow State와 `task213-stage2-graphify.log`에 기록하며 산출물은 커밋하지 않는다. |

- 분류된 오류 상태, 본문 일치, 이미 커밋된 HTML 응답 보존, Boot 기본 오류 옵션을 격리 테스트로 확인했다. Boot 운영 프로필에서 메시지 포함 옵션을 실제로 활성화하는지는 검증 범위가 아니다.
- 관리자 어드바이스 선택 범위·관리자 서버 고유 `/error` 처리·인가 정책·DB·공유 서비스는 미변경이다. 관리자 인가 테스트의 기존 실패 2건은 Stage 3 전 별도로 판단하며 Stage 2에서 수정하지 않는다.

## 다음 게이트

Stage 2 결과와 Stage 3 관리자 서버 대표 REST 조립 변경·검증·로컬 커밋의 별도 승인을 요청한다.
