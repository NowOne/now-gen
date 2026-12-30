# #214 Stage 1 완료 — 파일 API 활성화와 인가

- GitHub `NowOne/now-msa` [#214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · `local/task214`.
- 승인 근거: [수행계획 v1](../../plans/2026_12/task_m2_214.md) Stage 1~4 사전 일괄 승인, [구현계획 v1](../../plans/2026_12/task_m2_214_impl.md) 및 소스·로컬 커밋 승인. 첫 중단 후 두 파일 줄바꿈만 별도로 승인받았다.
- `DefaultFileUploadController`, `DefaultFileDownController`, 신설 `FileHttpActivationGuard`에서 파일 API 기본 비활성과 `file-http` 프로필의 명시적 `fileHttpService`·`fileHttpAccessPolicy` 연결을 적용했다. 컨트롤러 직접 생성자와 기본 경로는 유지하고 사용자 지정 매핑은 활성 조합에서 거부한다.
- 관리자 `SecurityConfig`에 파일 경로의 `ADMIN` 규칙을 추가하고 실제 MVC 파일 핸들러 앞에서 객체 정책을 검사한다. 공개 `/hi/**`와 CSRF 정책은 유지했다. `SecurityConfigAuthorizationTest`, `FileHttpContractTest`에서 기본 조립·역할·객체 정책·CSRF·임시 업로드 계약을 확인했다. 기본 스텁은 수정하지 않고 활성 서비스로 사용할 수 없게 했다.

## 검증 상태

- [첫 실행의 명령과 중단 내역](../../report/2026_12/task_m2_214_report.md#검증-근거): 종료 1, JUnit XML 27/27 통과, 신규 Java 2개 포맷 실패. 두 신설 파일에 CRLF를 적용한 뒤 LF로 환원한 SHA-256이 복구 전과 동일함을 직접 확인했다.
- 동일 Gradle 명령 재실행: **종료 0**, 대상 업로드·관리자 `spotlessJavaCheck` 실제 실행·통과. 두 테스트 태스크는 `UP-TO-DATE`였으므로 줄바꿈 외 코드가 동일함과 직전 실행 XML을 근거로 JUnit 27/27 결과를 재사용했다. 로그 `task214-stage1-test-retry.log`, 모듈별 `build/test-results/test/` 참고.
- `git diff --check`: 종료 0. `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`: 종료 0, 42,980 노드, HTML 미생성. SQL 파서 및 일부 구문 추출 경고가 있었고 산출물은 Git에 추가하지 않는다.
- 운영 서버, 공유 DB, 실제 파일 서비스는 미검증이다. Stage 1은 기본 조합을 안전하게 비활성화하지만 운영용 파일 영속화 구현을 제공하지 않는다.
