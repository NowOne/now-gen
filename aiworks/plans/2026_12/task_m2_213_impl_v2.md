# #213 구현계획서 v2 — Stage 1 다국어 대체 문구 보완안

- [수행계획서 v2](task_m2_213_v2.md) §5를 추가 작업 한계로 삼는다. `local/task213`의 `31f294215` 이후 Stage 1 보완만 제안하며, 이 문서는 **승인 대기**다.

## 구현 순서

1. 공통 `CmErrorCode`에 `PUBLIC_ERROR_FALLBACK("error.public.fallback")`을 추가한다. 기준 모듈의 기본·한·영 `message-error` 번들과 호환 모듈의 한·영 사본을 동기화한다.
2. `AbstractExceptionHandler`에서 승인된 주 문구 → 같은 로케일의 대체 문구 → 조회 계층을 사용할 수 없을 때만 고정 최종 안전 문구 순으로 처리한다. 빈 값이나 키 자체는 번역으로 사용하지 않는다. 기존 공개 오류 ID와 HTTP 상태는 그대로 유지한다.
3. 공통 오류 테스트에서 한국어·영어 대체 문구와 이중 조회 실패의 안전한 응답을 검증한다. 번들 계약 테스트는 두 루트 순서에서 새 키가 같은 값을 내는지 확인한다. 승인 후 결과보고서 v2와 함께 Stage 1 보완 로컬 커밋을 만든다.

## 검증

- 기존 XML 기준: Stage 1 대상 14건, 실패 0. 동일 Worktree에서 공통 모듈의 `WebMessageBundleContractTest`와 `WebMvcErrorContractTest`를 정확히 지정해 오프라인 실행하고, Java가 바뀐 두 모듈(`now-cm-cmm`, `now-cm-webmvc-boot`)의 Spotless를 확인한다.
- `git diff --check`와 허용 파일 목록을 점검하고 Graphify는 HTML 없이 갱신한다. DB·외부 서비스·관리자 서버 전체 테스트는 실행하지 않는다.
- 응답 본문에 코드 필드 추가, 상태 매핑 변경, 번들 소유권 이동은 범위 밖이다. 기존 Stage 1 커밋은 재작성하지 않는다.
