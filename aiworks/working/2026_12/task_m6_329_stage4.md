# #329 Stage 4 — AI 선택 설치와 수락 경계 보완

Studio의 명시적인 설치 이벤트로 AI 도구의 별도 빌드 청크를 로드한다. 로그인 권한으로 제한된 카탈로그에서 모델 대역이 생성한 독립 문서를 검사하고, 구조 오류를 한 번 교정한다. 서버 검증을 통과한 문서만 편집기에 적용하고 읽기 전용 미리보기를 실행한다.

- 모델 대역 Vitest RED 3/3 (API 미구현) 이후 GREEN 3/3. 추가 문서·Surface 경계 및 초안 서버 검증 중 취소·지원하지 않는 미리보기 옵션 RED/GREEN을 보완했다. 공식 61개 문서 계약 및 고정 예제·v1 Binding 변환 회귀 포함, 전체 Vitest 83/83. typecheck/codegen, lint, format, app/lib/sample 빌드, 독립 JS·TS 소비자 PASS.
- 실제 최종 선택 JAR build/329/final-root/m6.json: 설치 전 AI 청크 요청 0, 설치 후 선택 청크, 권한 확대·임의 코드·자동 게시 요청 거부, 모델 대역 호출 2회(교정 1회), 읽기 전용 미리보기 연구소 6명, 중복 UI·재설치와 편집기 종료 뒤 적용·업무 mutation·자동 게시 모두 0. Studio 두 편집기 충돌·복원·권한 거부, HR 실제 쓰기·복구 회귀도 동일 후보에서 PASS. 실제 모델 평가 별도.
- 추가 호환성 제한: 독립 부서 원본의 그룹명 한 열과 소속 연결·페이지 크기만 현재 읽기 미리보기에서 재현하며 검색 필터·강조·별도 흐름·부서 목록 페이징은 신규 전환을 차단한다. 단순 v1 부서→소속 Binding은 사본 v2 변환 후 실제 AI 미리보기에서 검증했다. 사용법과 선택 설치 예제는 now-ui/now-js/README.md.
- 공식 카탈로그 일치 검사 PASS, 공식 project-test e2e hr 1/1 및 e2e a2ui 1/1 (실제 61개 화면) PASS. build/test-evidence/20261219-002222-8e7a6dfc/summary.json 및 20261219-002258-77b5305c/summary.json.
- Graphify 갱신 53,600 노드·136,343 간선, HTML 미생성. 문서 검사 233페이지·7,627링크·오류 0.
- 실제 Studio·AI 패널 자체의 키보드 Tab 초점, 390px 폭, ko/en 문구 전환 및 명시적 AI 해제도 추가 검사 PASS. build/329/final-accessibility/m6.json.
- 최종 선택 JAR 루트/비루트와 기본·표본 복원 JAR 직접 검사 4/4 PASS. build/329/{selection-root,selection-app,restore-base,restore-sample}/jar.json. 이전 #328 및 최종 세 JAR의 base 535/535·구 JS 4/4 동일, 소스맵 4/4(이전 작업 경로만 정규화; 최종 세 JAR 원본 소스맵 일치). 선택 자산 5개(AI 별도 청크 포함), 기본 0개, 표본 3개. build/329/assets-final.json.
- 최종 문서 상태 반영 후 문서 검사 다시 PASS(233페이지·7,628링크·오류 0). Graphify 그래프 추출기의 기존 Groovy 파일 등 구문 경고는 제품 타입·빌드·테스트에서 실패하지 않았다.
- 전 도메인 stage quick/gate/boundaries/architecture PASS. 증거 aiworks/quiality/2026-12-18/hyper-waterfall/23-23-48_all/2026-12-19_00-38-26_stage/evidence.json.

## 독립 1회차 결함 보완

- DEF-01 등록되지 않은 subTitle과 DEF-02 자기 참조 순환은 이전 후보에서 직접 FAIL 재현. 템플릿의 등록 원본 위젯 집합·배치 역할·고정 component/kind/entity와 Binding 전체·동작 맵을 카탈로그 페이지 단위로 검사하며 순환 참조도 위치와 코드로 거부한다. 부분 동작 맵 거부를 추가했다.
- 신규 회귀 RED 후 4개 관련 테스트 파일 19/19 GREEN, 공식 61개 기존 정상 템플릿 및 전체 Vitest 84/84 PASS. typecheck/codegen, lint, format, app/lib/sample, 독립 소비자, 카탈로그 검사 PASS.
- 수정 JAR build/329/final-selection-v2.jar의 실제 전체 HR·Studio·AI 및 접근성 회귀 build/329/final-v2-root/m6.json PASS. 기존 base 535·JS 4·소스맵 4 및 기본·표본 복원 자산 비교 build/329/assets-v2.json PASS. 변경 후 Graphify 53,608 노드·136,366 간선, HTML 미생성.
- 전체 최초 수락 범위에서 동일 검사를 재수행하고 새 누적 FINAL과 별도 독립 2회차를 진행한다.
- 독립 1회차 수정 후 전 도메인 stage quick/gate/boundaries/architecture PASS. 증거 aiworks/quiality/2026-12-18/hyper-waterfall/23-23-48_all/2026-12-19_00-54-16_stage/evidence.json.
