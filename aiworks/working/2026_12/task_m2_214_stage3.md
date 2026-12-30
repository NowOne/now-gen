# #214 Stage 3 — 저장 실패 보상과 삭제 계약

- GitHub `NowOne/now-msa` [#214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · `local/task214`.
- 승인 근거: [수행계획 v1](../../plans/2026_12/task_m2_214.md) Stage 1~4 사전 일괄 승인 및 [구현계획 v1](../../plans/2026_12/task_m2_214_impl.md) §4, 소스·단계 커밋 승인.
- `FileUploadInfo`에서 웹 멀티파트의 빈 MIME 기본값을 저장 전에 선택한다. 원본 확정 이후 웹 후처리·등록·스트림 닫기 오류가 발생하면 요청 소유 산출물만 정리하고 최초 오류를 보존한다. 먼저 존재한 썸네일을 덮어쓰지 않는다. 독립 `InputStream` 호출에서 분석 실패 시 이미 저장된 원본을 보존하는 동작을 회귀 테스트로 잠갔다.
- `FileUploadService.removeFile`은 승인된 삭제 대상 확인·물리 삭제·메타데이터 확정을 책임진다. `AbstractFileUploadController`는 물리 삭제를 반복하지 않고 동일 식별자의 유효한 완료 결과만 기존 200 응답으로 보낸다. HTTP 조합의 주입 실패 테스트는 물리 삭제 오류가 성공으로 바뀌지 않고 메타데이터가 남아 같은 ID로 재시도할 수 있음을 테스트 전용 서비스로 확인했다.

## 검증

- [Stage 1 결합 Gradle 명령](../../report/2026_12/task_m2_214_report.md#검증-근거)을 그대로 실행했다. **종료 0**, 두 테스트 태스크와 두 Spotless 검사 실제 실행 및 성공. JUnit XML: 모듈 19/19, 관리자 격리 24/24, 총 **43/43건 성공**, 실패·오류·건너뜀 0. `task214-stage3-test.log`와 두 모듈 `build/test-results/test/` 참조.
- `git diff --check` 종료 0. `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 43,031 노드(`task214-stage3-graphify.log`), HTML 미생성. SQL 파서·일부 구문 추출 경고는 남았으며 산출물은 커밋하지 않는다.
- 지금 검증한 상태 보존·재시도는 임시 저장소와 대역 서비스의 계약이다. 운영 서비스의 멱등성·DB 확정 실패 복구·실제 배포를 검증하지 않았다.
