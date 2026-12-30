# #239 3단계 — 부서 사용자 GraphQL 연동과 브라우저 검증

`/adm/a2ui-test`에서 부서 소속을 실제로 등록·수정·비활성화할 수 있다. 기존 체크리스트와 관리자 기본 경로를 보존했다. 격리된 H2와 Chrome으로 변경 결과를 재조회하고 DB의 대상 계정과 원래 소속 전부를 비교했다. 작업 브랜치에서 최종 검토할 수 있다.

[관리자 매핑](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/config/cfg.template.mappings.xml)에 관리자용 두 항목을 추가했다.

```xml
<entry key="ttpl.admin.a2ui-test">a2ui/admin</entry>
<entry key="ttpl.admin.a2ui-test.js">/webjars/nowjs/${main.js.version}/base/a2ui/pagejs/dept-user.js</entry>
```

`[부서 선택] → groupOid EQUAL → [직속 사용자] → 기존 GraphQL → [소속 재조회]`

[검증 명령](../../../docs/manual/a2ui/testing.md)으로 A2UI MVC 및 실제 서버 E2E를 실행했다. 연구소 6건, 제품개발팀 1건, 서비스개발팀 2건을 확인했다. 등록 후 비고를 수정해 소속 및 사용자 상세를 조회했다. 삭제 취소 시 호출은 0건이었다. 확인 후 활성 결과는 다시 6건이고 비활성 결과에 신규 소속 1건이 남았다. 테스트 종료 시 메모리 DB를 폐기했다.

기존 CMS 회귀 테스트가 게시판 글 수정 이전의 조합을 기대했다. 현재 게시판과 분류 스크립트가 각각 사용하는 선택 전용 트리, 본문 그리드와 모달 ID를 확인하도록 단언을 수정했다. CMS 템플릿과 업무 코드는 변경하지 않았다. 범위와 검증 내역은 [최종 결과보고서](../../report/2026_12/task_m100_239_report.md)에 기록했다.
