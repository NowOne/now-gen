# #328 M5-01 단계보고

## 사용자 선택과 상세 연결

- 관리자 SDL의 `hrUser.listWithPage`/`get` 조회 문서를 검증하고 선택 계정의 oid와 사용자 ID, 이름, 활성 상태를 반환한다. 서버 목록과 상세 ID, 페이지·중복·활성 상태를 대조한다. 선택 확정 전에는 외부 값을 변경하지 않으며 Dialog 종료·권한·소유자 경계에 따라 요청을 폐기한다.
- 고정 Node 24.24.0/pnpm 10.34.10 기준 기존 49/49. 신규 Vitest 4건 RED(`users`, `user` 미구현), 동일 4/4 GREEN. 전체 Vitest 53/53, lint, typecheck/codegen, format:check 및 Vite 앱/공개 라이브러리 빌드 PASS.
- 최초 전체 품질 1128/1128 PASS였으나 계획 파일이 실행 도중 변경되어 후보 대조 BLOCKED. 인덱스에 계획을 고정한 재검증 `21-42-02_all/2026-12-18_21-43-53_baseline/evidence.json` PASS.
- 전용 임시 H2 및 실제 선택 앱 JAR에서 M4 회귀와 M5-01을 실행했다. `build/327/run-13265603975859344592/{root,app}.json` 양쪽 사용자 확정·취소·재열기·원래 초점·선택 userOid 상세·제한 계정 목록 거부·390px·ko/en·연구소 기존 6→1→0→6 PASS. 실제 쓰기는 실행하지 않았다.
- 단계 품질 자동 검사와 후보 대조 결과는 Workflow State에 기록한다.
