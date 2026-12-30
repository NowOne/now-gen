# #213 수행계획서 v2 — Stage 1 다국어 대체 문구 보완안

- GitHub #213 · `m2`(V1.0.0) · `local/task213` · `HIGH` · Interactive.
- v1의 목표·제외 범위·Stage 1~3 순서는 유지한다. 이 문서는 작업지시자 피드백에 따른 범위 변경안이며 **승인 대기**다. Stage 1 결과를 승인받았거나 Stage 2에 진입한 것으로 기록하지 않는다.

## 변경 목표와 수락 조건

- Stage 1의 고정 한국어 대체 문구를 `CmErrorCode.PUBLIC_ERROR_FALLBACK`과 `error.public.fallback` 메시지로 옮긴다. 정상 오류 번역은 우선 유지하고, 없거나 조회에 실패하면 같은 로케일의 대체 문구를 조회한다.
- 한국어·영어에서 각각 대체 문구가 표시된다. 지원하지 않는 로케일은 기존 기본 번들 정책을 따르며, 메시지 시스템 자체가 실패하면 내부 정보나 키를 공개하지 않는 안전한 최종 문구를 반환한다.
- HTTP 상태·실패 봉투·공개 오류 ID는 그대로다. 대체 문구 선택용 코드가 공개 `errorId`로 바뀌지 않는다.

## §5 추가 허용 파일

| 용도 | 수행계획 v1에 추가할 파일 |
|---|---|
| 공통 코드 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/exception/CmErrorCode.java` |
| 기준 번들 | `now-cm/now-cm-webmvc-boot/src/main/resources/messages/message-error.properties`, `now-cm/now-cm-webmvc-boot/src/main/resources/messages/message-error_ko.properties`, `now-cm/now-cm-webmvc-boot/src/main/resources/messages/message-error_en.properties` |
| 호환 사본 | `now-cm/now-cm-web/src/main/resources/messages/message-error_ko.properties`, `now-cm/now-cm-web/src/main/resources/messages/message-error_en.properties` |
| 번들 계약 | `now-cm/now-cm-webmvc-boot/src/test/java/com/nowone/web/mvc/spring/config/WebMessageBundleContractTest.java` |
| 변경안과 단계 보고 | `aiworks/plans/2026_12/task_m2_213_v2.md`, `aiworks/plans/2026_12/task_m2_213_impl_v2.md`, `aiworks/working/2026_12/task_m2_213_stage1_v2.md` |

`AbstractExceptionHandler.java`와 `WebMvcErrorContractTest.java`는 v1의 기존 허용 파일이다. 새 번들 basename이나 의존성, 운영 설정은 추가하지 않는다. 승인 후 Stage 1 보완 내용을 별도 로컬 커밋으로 남겨 기존 `31f294215`를 보존한다. 결과 승인 전 Stage 2로 넘어가지 않는다.
