# #328 M5-02b 단계보고

## 소속 해제와 계정 보존

- 선택 관계의 OID와 사용자·부서를 서버 조회로 대조하고 확인 Dialog를 연다. 해제 Mutation에는 관계 `oid` 하나만 보낸다. 비활성 관계를 재확인하면 쓰기를 반복하지 않는다. 응답 유실 시 같은 관계의 비활성 상태를 조회한다.
- 새 해제 계약 4건 RED(`missing`), 동일 4/4 GREEN. 이전 소속의 nullable 필드 및 비활성 기존 사용자 상세 호환 2건 RED/GREEN 보완. 최종 전체 Vitest 65/65, lint, 타입/codegen, 포맷, 앱·표본·공개 라이브러리 및 독립 소비자 PASS. Windows의 다른 드라이브 임시 디렉터리에서 발생한 오프라인 캐시 누락은 동일 D 드라이브 전용 TMP로 복구해 소비자 검사를 통과했다.
- 실제 M5 JAR `build/327/run-4979458196175376420/{root,app}.json`: 두 컨텍스트에서 취소 시 쓰기 0, 관계 OID 확인 및 이중 클릭 시 해제 요청 1, 해제 뒤 응답을 단절시켜 비활성 재조회 성공, 제한 계정의 실제 해제 요청 거부 및 기존 데이터 불변, 등록·수정·해제 감사 처리자, 대표 변경 이력 증가 0과 동일 계정의 다른 소속 및 계정 보존, 시험 데이터 복구 PASS.
- 공식 `python -B project-test e2e hr --offline` PASS 1/1 (`build/test-evidence/20261218-222625-664a5830/summary.json`), `python -B project-test e2e a2ui --offline` PASS 1/1 (`build/test-evidence/20261218-222702-93577321/summary.json`), A2UI 카탈로그 확인 PASS.
- Graphify 갱신 PASS(53,386 노드, 135,862 간선). 기본·표본·선택 앱 실제 JAR 복원 각각 PASS (`build/328/restore-{base,sample,app-final}/jar.json`), 535개 기존 base/경로·JS 번들 4·소스맵 4·HR 템플릿 해시 일치, 기본/표본/앱의 선택 자산 0/3/4개 (`build/328/assets-final.json`). 문서 검사 233페이지·7,626링크·오류 0, 공식 A2UI 61 화면. 단계 품질 자동 검사와 후보 대조 결과는 Workflow State에 기록한다.
