# #331 M8 3단계 AM 메뉴·자원 및 역할

## 구현과 검증

- 기존 관리자 메뉴·리소스·역할·권한·대상·권한 해시의 10개 페이지를 개별 선택 앱으로 연결했다. 메뉴 고정 조건과 일반 자원 조건, 목록·상세 및 관계 OID를 서버에서 제한하고 현재 계정의 메뉴 증명과 GraphQL 작업 권한을 확인한다. 기존 템플릿 경로의 기본 화면 및 A2UI는 유지된다.
- 역할 대상의 부여·회수와 역할·메뉴·자원 권한 연결·해제, 권한 대상 조건 추가·해제를 기존 서버 작업으로 연결했다. 쓰기 요청 전 현재 대상과 관계를 다시 읽고 실제 결과를 한 번 더 읽어 응답 유실 시 중복 쓰기를 차단한다. 선택 앱의 세션 및 숨긴 탭 재확인 기능으로 읽기 권한을 다시 확인한다.
- 초기 RED 테스트 2개에서 신규 AM 계약이 없음을 확인하고 GREEN으로 전환했다. 사용자 대상 부여 응답 단절 재조회 테스트, 전체 Vitest 121/121 PASS. typecheck·lint·format PASS. 문서 234페이지 7664링크 오류 0.
- 최초 JAR 시험에서 기본 권한 화면을 관계 화면으로 잘못 규정한 시험과 읽기 전용 subjectId를 mutation 입력에 포함한 실제 계약 오류를 고쳤다. 이후 build/331/am-jar-final/jar.json에서 모든 10개 선택 화면, 격리 계정 역할 부여·회수·원복, 두 탭의 데이터 제거 및 GraphQL 읽기·쓰기 거부, 재부여 뒤 두 탭 재진입 PASS. build/331/am-jar-perms/jar.json의 역할·메뉴·자원 권한 연결 및 해제·복원 3/3 PASS. build/331/am-jar-cond/jar.json의 조건 추가·해제 및 부모 조건 수 원복 PASS.

## 기존 권한 정책 및 후속 이슈

`DefaultAmAccessChecker`는 자원 존재/활성 상태 및 권한 해시의 교집합으로 메뉴·직접 URL을 검사하고, `GqlAmAccessChecker`는 SYS_ADMIN 역할 `roleoid0001`로 GraphQL 작업을 검사한다. `AmAuthorizationWiringTest`는 두 판정이 서로 다를 수 있다는 계약을 의도적으로 검증한다. 실제 격리 계정에서 SYS_ADMIN 회수 후 열린 두 탭은 제거되고 GraphQL 읽기·쓰기 거부가 확인되었지만 페이지 세션 증명은 HTTP 200이었다. 자원 권한 링크는 `AmEntityHashService`에 저장되며 실제 `DefaultAmAccessChecker`가 사용하는 자원 권한 해시와 연결 정책은 별도로 대조해야 한다.

M8-02a의 기존 메뉴·직접 URL·API·A2UI 전체 판정 일치 수락 조건을 기존 정책으로는 충족할 수 없다. 작업지시자에게 기존 정책 유지와 별도 이슈 추적 또는 서버 정책 통합 범위 확대를 질문했다. 사용자가 기존 정책 유지와 후속 이슈 등록을 승인했다. [#335](https://github.com/NowOne/now-msa/issues/335)에서 권한 판정 차이와 정책 검토를 추적한다.

## 최신 품질 및 실제 대조

- 전체 누적 stage 검사 Quick·gate·boundaries·architecture PASS, 후보 트리 7eae705a891f7d6a2a94914eb9eaa58c2342ad0a 및 근거 `aiworks/quiality/2026-12-19/hyper-waterfall/13-14-31_all/2026-12-19_14-34-48_stage/evidence.json`.
- `build/331/am-jar-compare/jar.json`: 권한 회수 후 기존 메뉴 1개, 기본 URL 200, A2UI URL 200, 세션 증명 200, GraphQL 읽기와 쓰기 모두 ACCESS_DENIED. 신규 앱 두 탭의 데이터 제거 및 재부여 복구 2/2, H2 테스트 역할 소속·권한 링크·조건 원복.
- 코드 Graphify 업데이트 54,696 노드, 139,886 엣지. 품질 검사 성공과 단계 업무 수락 여부는 구분된다. 사용자 승인으로 기존 정책 기준의 업무 수락 조건을 충족하여 단계 PASS. 후속 정책 통합은 #335에서 검토한다.

- 승인 원문: “기존 서버 권한 정책은 유지하고, 불일치는 별도 후속 이슈로 등록해줘. #331 BATCH 계속 진행해줘.” #335 등록 완료.
