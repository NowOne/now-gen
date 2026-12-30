# #200 Stage 2 완료 — 실제 단일 스키마 통합

- `github:NowOne/now-msa#200`, `m100`, `local/task200`. HikariCP·H2는 기존 BOM과 테스트 스코프만 사용했다.
- 실제 Hibernate `SessionFactory`에 provider/resolver를 등록했다. 격리 H2 기본 `PUBLIC` 스키마에서 6회 반복하며 커밋·롤백 트랜잭션에 각각 두 JDBC 문을 실행했다. 새 세션에서 커밋 행만 조회되고, 쓰기·읽기 세션 종료 직후 Hikari 활성 연결이 매회 기준선 0개로 복귀했다.
- 파일 한정 `:now-cm:now-cm-multi-tenant:spotlessJavaApply -PspotlessIdeHook=<통합 테스트 절대경로> --offline --console=plain` 종료 0(`stage2-format.log`).
- `:now-cm:now-cm-multi-tenant:build :now-cm:now-cm-multi-tenant:spotlessCheck --offline --console=plain --continue` 종료 0(`stage2-verify.log`). XML **19/19**(resolver 5, provider 13, 통합 1; 실패·오류·건너뜀 0). XML 사본과 로그: `.scratch/workflow/task200-evidence/`.
- 운영 DB·관리자 서버 기동·스키마 전환은 포함하지 않았다. aggressive release 정책 및 최종 Graphify 갱신은 Stage 3에 수행한다.
