# #330 독립 FINAL 검증 보고서

## 검증 1회차 · FINAL

- 작업지시자 #330 BATCH 및 최신 의존성 갱신·재개 지시. [공식 #330](https://github.com/NowOne/now-msa/issues/330), Full HIGH.
- 구현 미참여 검증자 /root/verify330, D:/nowworks/wt/task330/now-msa, local/task330. 최초 후보와 트리 확인, 27개 파일. 독립 frontend 97/97 및 typecheck/lint/format/build/sample/consumer/catalog/docs PASS.
- 브리지 자체 HTTP 403에서 정적 복귀 링크가 남는 결함, 포커스 복귀 시 HR HTML 권한만 확인하고 이전 GraphQL 데이터 표시 가능성, 다른 컨텍스트의 전체 저장소 초기화 시 정상 탭 폐기 가능성을 발견했다. 수정 및 재검증 대상으로 반환했다.

- 검증 HEAD 0707b299b37ef08a1079ba8f7cf6217ef1f3162b · 트리 3f58662e38819269a234024419eb2088bfd53a78
- 판정 FAIL

## 검증 2회차 · FINAL

- 기준 667f237f3, 최신 의존성 기준 48948d13b. 고정 후보의 시작·종료 HEAD 및 트리 일치, 인덱스·실제 작업 파일 차이 0, 미추적 0. 독립 검증 직접 실행 2026-12-19 KST, 실제 JAR 종료 08:46:37. 후속 sidebar 및 Client-only 실측 자료·시험 코드 독립 대조 완료.
- 독립 frontend 97/97, typecheck/lint/format/app/lib/sample/consumer, 카탈로그 PASS, 문서 233페이지·7,628링크·오류0. build/330/verify-fixed/*.log.
- 실제 선택 JAR M7-01/02/03 각각 2/2 JUnit(브라우저 및 Client 정책), 기존 M6 1/1, 합계 7/7 실패·생략0. build/330/verify-fixed/{m7-1,m7-2,m7-3,m6} 및 해당 로그.
- 선택 JAR 8801be5f54b566da5bc8029453edc262801728c45785bc9a842570aee26c9aed, 기존 base535/JS4/maps4 해시 동일. build/330/verify-fixed/assets.json. 기본·표본은 직전 단계의 재생성 JAR와 동일 자산 대조 및 실행 PASS, 보완 후 새 선택 JAR·표본 번들 검사 PASS.

| 세부 수락 조건 | 확인 결과 | 판정 |
| --- | --- | --- |
| M7-01a | 관리자/일반 로그인·재인증·32개 서버 정책·GraphQL 403 주입 후 기존 행0 PASS. SSO 템플릿의 Forge WebJar 200 및 전용 /base 경로 404 실측. 외부 SSO 실제 로그인·재인증 미검증 | BLOCKED |
| M7-01b | 실제 window.open 복제, 로그아웃 전파, back 및 지연 응답 폐기, 재인증 직접 PASS | PASS |
| M7-02a | 격리 A 6→B 거부0→B 허용1, 이전 데이터0, 기존 계정 및 Client allowlist 서버 계약 PASS | PASS |
| M7-02b | 동일 회사·사용자 재로그인 및 회사 분리 PASS. 동일 origin/port·DB·persistent profile에서 Client만 client0001→clientExtra 변경, 별도 메뉴 marker와 en/dark/10 동일. 보완 시험 build/330/client-fixture 및 client-evidence를 검증자가 독립 대조 | PASS |
| M7-03a | 직접/신규 탭/AJAX/back, Draft·입력 복원 및 조회1회, 무권한 Draft 차단. 보완 sidebar 1280/390 직접/AJAX wrapper1, 초기화 호출0, 별도 adminlte.init.js 요청0, AdminLTE WebJar200. build/330/sidebar-fixture, sidebar-evidence 독립 대조 | PASS |
| M7-03b | 실행 전 자산 실패에서 명시 복귀, JS/bridge403 및 동시 실패 시 차단, 기존 M6 쓰기 유실·재실행0 및 R1/R2 로컬 회귀 | PASS |

- 최초 발견된 bridge 403 및 focus의 권한 검증·복제 tab/back 보완은 수정 후보에서 직접 PASS. 다른 컨텍스트의 비대상 저장소 초기화는 바로 폐기하지 않고 재검증하도록 수정했다. Focus 재마운트 시 HR 편집 중 입력 및 uncertain 저장 결과 상태가 초기화될 가능성은 잔여 위험이며 M6 실제 회귀 PASS, 해당 복합 결함 재현은 미확인.
- 별도 SSO 배포 환경 없이 실제 인증/재인증 수락 근거를 만들 수 없다. 동일 출처 Client 변경은 직접 검증했으며 다른 출처 간 서버 동기화는 현재 인터페이스의 범위 밖이다. 독립 검증자 최종 판정 및 후속 보완 확인 결과 전체 BLOCKED.

- 검증 HEAD d72b3b5db31200d64c3e5542d2c44cf7eaf34030 · 트리 d266370fa801d90f6e869ba62ca72ac395be1a01
- 판정 BLOCKED
