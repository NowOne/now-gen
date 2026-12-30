# #213 Stage 1 보완 — 공개 오류 대체 문구 다국어화

- `m2`(V1.0.0) · `local/task213` · Interactive · [수행계획서 v2](../../plans/2026_12/task_m2_213_v2.md) · [구현계획서 v2](../../plans/2026_12/task_m2_213_impl_v2.md).
- 기존 Stage 1 커밋 `31f294215`는 보존한다. 승인 범위는 대체 문구 변경뿐이며 Stage 2 상태 정책을 변경하지 않는다.

## 변경

- `CmErrorCode.PUBLIC_ERROR_FALLBACK`을 `error.public.fallback`에 매핑했다. 기본·영어 번들에는 `Unable to process the request.`, 한국어 번들에는 `요청을 처리할 수 없습니다.`를 등록했다. `now-cm-web`의 동명 한·영 사본에도 같은 값을 넣었다.
- 공개 주 문구를 찾지 못하면 같은 로케일로 공통 대체 키를 조회한다. 로케일 해석 실패 시 기본 로케일을 사용하고, 번들 조회 자체가 불가능할 때만 고정된 최종 안전 문구를 반환한다.
- 새 코드는 메시지 선택에만 사용한다. 공개 `errorId`, 응답 구조·HTTP 상태, 진단 로그 정책은 변경하지 않았다.

## 검증

| 검증 | 결과 |
|---|---|
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-cmm:spotlessJava :now-cm:now-cm-webmvc-boot:spotlessJava "-PspotlessIdeHook=<변경 Java 4개 절대 경로>"` | 종료 0, 지정한 파일만 포맷. `task213-stage1-v2-format.log`. |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:test --tests 'com.nowone.web.mvc.spring.config.WebMessageBundleContractTest' --tests 'com.nowone.web.mvc.spring.exception.WebMvcErrorContractTest' :now-cm:now-cm-cmm:spotlessJavaCheck :now-cm:now-cm-webmvc-boot:spotlessJavaCheck` | 종료 0. 번들 계약 4건·오류 계약 16건, 실패·오류·건너뜀 0. 테스트 XML 및 `task213-stage1-v2-test.log`. |
| `git diff --check`, 한영 사본 대조 | 종료 0. 두 모듈에서 로케일별 키·값 일치. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0`의 `graphify update .` | HTML 없이 갱신 실행. 종료 결과는 로컬 Workflow State와 `task213-stage1-v2-graphify.log`에 기록하며 산출물은 커밋하지 않는다. |

- 두 클래스패스 루트 순서를 바꿔도 한국어·영어·기본 대체 문구가 동일하게 조회되고, 조회 자체가 실패해도 메시지 키가 공개되지 않음을 확인했다.
- 관리자 서버·DB·외부 서비스 검증은 하지 않았다. Stage 1의 관리자 인가 기준선 실패 2건은 이번 변경에서 수정하지 않았다.

## 다음 게이트

- Stage 1 보완 결과 승인과 Stage 2 소스 변경·검증·로컬 커밋 승인을 별도로 받는다.
