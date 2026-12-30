# #214 Stage 4 — 격리 MVC 조합 및 최종 회귀

- GitHub `NowOne/now-msa` [#214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · `local/task214`.
- 승인 근거: [수행계획 v1](../../plans/2026_12/task_m2_214.md) Stage 1~4 사전 일괄 승인 및 [구현계획 v1](../../plans/2026_12/task_m2_214_impl.md) §5, 소스·단계 커밋 승인.
- `FileHttpContractTest`만 수정했다. 테스트 전용 서비스와 `@TempDir`를 사용하여 별도 MVC 요청의 등록 → 비동기 다운로드의 바이트·길이·첨부 헤더 일치 → CSRF가 적용된 삭제 → 파일·메타데이터 부재와 재조회 404를 확인했다.
- 썸네일이 없는 파일은 관리자 앱에 번들된 JPEG를 인라인 및 `nosniff`로 반환하고, 응답 바이트가 실제 리소스와 같으며 디코딩할 수 있음을 확인했다.

## 검증

- [Stage 1 결합 Gradle 명령](../../report/2026_12/task_m2_214_report.md#검증-근거) 그대로 실행, **종료 0**, 로그 `task214-stage4-test.log`. 관리자 선택 테스트 26건 실제 실행·성공, 관리자 Spotless 실제 실행·통과. 업로드 모듈은 Stage 3 이후 소스 변경이 없어 `UP-TO-DATE`인 테스트 19건과 Spotless 근거를 재사용했다. 최종 XML 기준 **45/45건**, 실패·오류·건너뜀 0.
- 누적 및 현재 `git diff --check` 종료 0. `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 43,048 노드(`task214-stage4-graphify.log`), HTML 미생성. 일부 SQL·구문 추출 경고는 남았으며 그래프 산출물은 커밋하지 않는다.
- 실제 파일 영속 서비스, 생산 DB·파일스토리지·운영 배포 및 검증된 원본 미디어 스트리밍은 구현·실행하지 않았다. 이번 검증은 실제 임시 파일을 사용하는 격리 MVC 조합 계약이다.
