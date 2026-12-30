# #214 Stage 2 — 파일 응답·썸네일 보호

- GitHub `NowOne/now-msa` [#214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · `local/task214`.
- 승인 근거: [수행계획 v1](../../plans/2026_12/task_m2_214.md) Stage 1~4 사전 일괄 승인, [구현계획 v1](../../plans/2026_12/task_m2_214_impl.md) §3 및 소스·로컬 커밋 승인.
- `AbstractFileDownController`: 메타데이터만으로 원본을 인라인·리다이렉트하지 않는다. 기존 응답 본문 바이트와 성공 상태는 보존하고 `application/octet-stream`, `attachment`, `nosniff`를 적용한다. 썸네일은 로컬 원본의 생성 경로 규칙과 실제 경로·정규 파일, JPEG 헤더를 검증하며 정상 부재만 대체 이미지 조건으로 취급한다.
- `AbstractFileStreamController`: 검증된 원본을 증명할 계약이 없으므로 서비스 조회 없이 직접 스트림을 415로 처리한다. Range 헬퍼와 기존 시그니처는 유지했다. 신규 `AbstractFileDownControllerTest`는 원본 바이트와 헤더, 스트림 거부, 정상 JPEG, 부재·비정규 파일·지원하지 않는 형식을 확인한다.

## 검증

- `.\gradlew.bat --offline --console=plain --continue :now-cm:now-cm-webmvc-upload:test :now-cm:now-cm-webmvc-upload:spotlessCheck`: **종료 0**, `task214-stage2-test.log`. JUnit XML 기준 다운로드 테스트 6건·기존 업로드 4건, **10/10 성공**, 실패·오류·건너뜀 0. Spotless 검사도 실제 실행하여 통과했다.
- `git diff --check` 종료 0. `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 43,014 노드(`task214-stage2-graphify.log`), HTML 미생성. SQL 파서·일부 구문 추출 경고는 남았으며 산출물은 커밋에 포함하지 않는다.
- 실제 대체 이미지의 MVC 응답은 Stage 4에서 검증한다. 운영 파일과 브라우저, 검증된 원본 스트리밍 서비스는 검증하지 않았다.
