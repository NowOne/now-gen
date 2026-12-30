# #330 Stage 3 Route·Draft 복원 및 선택 실행(M7-03a·03b)

- 기존 관리자 shell의 history.state를 유지하고 검증된 사용자·회사·로그인 시점과 이력 항목별 Route 입력 및 미게시 Draft를 sessionStorage에 분리한다. 등록된 HR 계층을 새 서버 조회로 확인한 후 기존 적용 필터를 한 번만 조회하며 입력 중 값도 복원한다. 신규 직접 URL은 새 상태로 시작한다.
- Studio Draft는 현재 서버 관리 권한 및 Revision을 확인한 다음 표시한다. 무권한 응답은 초안 표시 0. 저장·게시를 자동 재실행하지 않는다.
- 선택 빌드에서 기존 Gradle 생성 브리지를 보강했다. 서버 정책으로 선택된 화면 하나만 진입한다. 실행 전 자산 전송 실패에서 명시적 기존 화면 복귀 링크를 열며 동시 장애 중 권한 거부가 있으면 복귀를 차단한다. 실행 이후 오류는 기존 페이지 전환 없이 실패 표시한다. 기존 base/dist/js와 서버·DB·Schema는 유지했다.
- RED 새 Route 계약 모듈 부재, GREEN 3/3, 전체 Vitest 97/97, typecheck/lint/format/build·표본·소비자 PASS.
- 실제 root/nonroot JAR의 뒤로 가기 입력·Draft 복원 및 조회 1회, 새 탭 초기화, 관리 권한 거부 초안 미표시, 자산 실패 명시 복귀, 거부 및 동시 장애 차단, AJAX 선택 실행 1개 PASS. build/330/stage3-final-route/m7-route.json 및 stage3-final-nonroot/m7-route.json. root 결과의 restoredReads 누적값 2는 이후 권한 거부 재로딩을 포함하며 첫 복원 단언 1회 통과, 비루트 근거는 해당 단언의 1회만 기록한다. 브라우저 시험의 검색 버튼 선택자가 중복되어 수정한 두 초기 회차는 제품 오류가 아니다.
- 최종 M6, M7-01, M7-02 회귀 PASS, 실제 선택 root/nonroot·기본·표본 4/4 PASS. 기존 base 535, JS 4, 소스맵 4 동일 및 선택 자산 5/기본 0/표본 3. build/330/final-assets.json, 선택 JAR SHA-256 7844bfe7b7feb8d0c6b15e83c9f173f77cd0ff02364d4c18804b1b33a702c8d8.
- 공식 HR·A2UI·tenant E2E 각각 PASS(build/test-evidence/20261219-081030-30d6a7ed, 20261219-081118-7e688208, 20261219-081320-d7188ded). 문서 233페이지·7,628링크·오류0, 카탈로그 PASS. Graphify 53,716노드·136,619간선; 일부 기존 Gradle AST 파서 경고 포함.
- 별도 SSO 서버의 실제 외부 로그인·재인증 및 출처 간 서버 개인화 동기화는 현재 로컬 관리자 JAR의 검증 범위 밖이며 기존 Stage 1·2 기록에 남겼다.

## 독립 검토 회차 보완

- 독립 검토에서 브리지 자체 HTTP 403 시 초기에 복귀 링크가 보이는 결함, 같은 로그인에서 HR HTML 권한 유지·GraphQL 권한 철회 시 포커스 복귀 기존 결과 재노출 위험, 동일 출처의 다른 컨텍스트 저장소 전체 초기화에 따른 정상 탭 폐기 위험을 확인했다. 링크를 초기 hidden으로 두고, 복귀 시 기존 마운트를 폐기 후 실제 서버 조회로 재검증하며, 전체 저장소 초기화는 현재 컨텍스트 재확인으로 변경했다.
- 실제 M7 root 1/2/3, nonroot 3 및 M6 모두 PASS. 실제 window.open 복제·로그아웃 뒤 back·GraphQL 403 주입 후 이전 행 0·브리지 자체 403에서 복귀 링크 숨김을 추가했다. build/330/final-fix-m7-{1,2,3}, final-fix-nonroot, final-fix-m6. 유형·린트·포맷·Vitest 97/97·빌드 PASS. M6 쓰기/응답 유실/Studio·AI 기존 계약 PASS. 포커스 이동 중 HR 미저장 편집 폼 및 저장 요청의 별도 복원은 추가 검증 범위로 남긴다.
- 보완 JAR SHA-256 8801be5f54b566da5bc8029453edc262801728c45785bc9a842570aee26c9aed, 기존 자산 동일성 PASS(build/330/final-fix-assets.json). SSO 별도 실서버 환경 및 동일 회사/사용자 Client만 변경한 실제 UI 비교는 독립 검증의 미검증 범위다.
