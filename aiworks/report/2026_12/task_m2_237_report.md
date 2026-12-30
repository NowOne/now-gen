# #237 결과보고 — 구현·통합 검증 결과

## 중단 이력·확정 정책

Stage 1~5 구현·검증을 완료했다. 실제 가입 경로의 분류 불일치는 사용자 `일반` 정책 및 v3/v2 승인에 따라 EXTERNAL로 수리했다. 최종 정착 테스트 210건·변경 Java 포맷 검사·Graphify 갱신을 통과했으며, 본 보고서와 Stage 5 소스·테스트를 같은 로컬 단계 커밋에 포함한다. **최종 결과 승인 대기**이며 운영 수락·통합 완료를 뜻하지 않는다.

- 중단 당시 `DefaultSnsInterService.newSnsUser`는 신규 사용자를 `division("STAFF")`로 생성했다. 현재는 승인된 EXTERNAL/ACTIVE 수리와 집중 19건 검증을 마쳤다.
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrUserValidator.java:17-22`는 `UserDivisionType.valueOf`로 검증한다.
- 중단 당시 공통 enum에는 EMPLOYEE/CONTRACTOR/SYSTEM만 있었다. 현재는 기존 값·순서를 유지하고 끝에 EXTERNAL을 추가했다.
- 기존 STAFF 입력은 실제 검증기에서 거부되며, 수리 후 EXTERNAL/ACTIVE 가입 성공을 실제 검증기·JPA 통합으로 확인했다. EXTERNAL/INIT은 기존 INIT 허용 정책을 보존하기 위해 거부한다.
- 기존 단계의 대역 경계 테스트 199건 통과는 이 실제 HR 검증기 계약을 입증하지 않는다. 테스트에서 STAFF를 우회·치환하거나 검증기를 대역으로 바꾸어 통합 성공을 만들지 않았다.

**사용자 정책 확인:** 일반 외부회원은 EXTERNAL이다. DBML의 기존 표기·용어집·ADR·권한 참조를 확인했고 스키마 변경 없이 구현했다. 임직원/계약직/SYSTEM으로 치환하거나 ADMIN 권한을 추가하지 않았다. HR 관리자 UI의 기존 별도 분류 목록은 범위 밖 후속 사항이다.

## 작업 식별·승인

- Issue: https://github.com/NowOne/now-msa/issues/237 / V1.0.0(m2).
- 브랜치: `local/task237`, Worktree: `D:\now_works\wt\task237\now-msa`.
- HIGH / Full / BATCH / FINAL_REPORT_DRAFTED, 최종 결과 승인 대기.
- 근거: 기존 Stage 1~5 사전 승인, 일반회원 정책 확인 후 수행계획 v3·구현계획 v2 및 남은 Stage 5 Batch 재개에 대한 사용자 `승인`.
- 선택 Skill: 기존 단계별 보안/Java/검증 계획에 더해 domain-modeling으로 EXTERNAL과 CONTRACTOR의 의미를 구분하고 용어집·ADR을 보완했다. Oracle은 읽기 리뷰, Fixer는 제한된 구현·검증을 담당했고 부모가 원문·XML·로그를 확인했다.

## 완료된 로컬 커밋

| 단계 | 커밋 | 핵심 결과 |
|---|---|---|
| 1 | `4628287e316ab99806ce60a7ffefa08833154021` | OIDC 거부 조건·지연 초기화·기존 검증 훅 보존 |
| 2 | `16f50c57d1cd92f31c711408a4e5dbe2b1f6451c` | 공급자 JSON 식별자·선택 필드·MS 단일 tenant 및 기존 OAuth 훅 보존 |
| 3 | `578d416d9777a52e31b0248ab1ae5affb2ee916b` | HTTP 제한 시간·키 캐시/회전·불변 결과·민감 로그 정제 |
| 4 | `e77dd92d843f98e72c4f8e3f0d90bac2c1dc4d77` | 단회 흐름 소비·owner 불변 create-only·명시 연결·Apple POST/좁은 CSRF 예외 |
| 5 | 본 보고서 포함 로컬 커밋 | EXTERNAL 분류·실제 JPA 통합·최종 정착 210건·운영 문서 |

Stage 1~4 완료는 사전 일괄 승인과 각 실제 검증·리뷰·커밋을 근거로 자동 진행했다. 최종 결과·통합·push·Issue 종료는 승인·실행하지 않았다.

## 실제 검증 및 한계

- 최종 정착 상태 **210건 / 16클래스 / 8 Test 태스크 실제 재실행**, failures/errors/skipped **0**, Gradle 종료 코드 **0**. 부모가 보존 XML 16개를 직접 합산하고 실제 태스크 실행·BUILD SUCCESSFUL 로그를 확인했다.
  - SNS 138, 로컬 세션 10, HTTP 액션 16, 가입/연결 도메인 13, Login inter 5, Login service 7, HR 검증기 6, 보안/JPA 15.
  - 이전 단계/집중 검증 횟수는 중복 합산하지 않았다. Test만 강제 실행하고 의존 태스크의 유효 up-to-date는 재사용했다.
- 수정 Java **47파일/12모듈** 전체 filtered 포맷 검사 통과, 종료 코드 0. 8모듈 검사는 실제 실행, 4모듈 검사는 입력 해시가 같은 유효 up-to-date 결과를 재사용했다. admin 전체 포맷의 범위 밖 CryptoConfig.java 기존 위반은 보존했다.
- 최종 증거: 외부 `sns-task237/final/commands.log`(전체 명령·exit), `matrix.log`, XML 16개, `summary.json`, `java-coverage.txt/json`, `sideeffect-evidence.log`. 소스 해시·검증 전후 Git 상태 변화 0 및 `git diff --check` 종료 코드 0.
- admin 검증의 UI minify/GenTest 부수효과는 dry-run과 `-x`로 제외했다. UI dist·DBML·기존 식별키 변경 없음.
- 최종 Graphify: `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 코드 **0**, **45,360노드/109,894간선**, HTML 미생성·존재하지 않음. `graph.json`·`GRAPH_REPORT.md`는 ignored 로컬 산출물이며 커밋하지 않는다. SQL parser 미설치 11파일·부분 파싱 134파일·무심볼 230파일·커뮤니티 라벨·문서 의미 미갱신 경고는 남아 있으며 완전한 그래프 검증으로 해석하지 않는다. 증거 `final/graphify-final.log`.
- 실제 JPA 통합 **5건 통과**: EXTERNAL/ACTIVE/USER 가입·실제 이메일 암복호화, 사전 소유자 충돌, HR/Login flush 후 late 충돌 전체 롤백, 실제 DB unique 경합, 동일 소유자 순차 멱등.
- DB 독립 연결 관측: 정상 HR/Login/ALK=1/1/1, 사전 거부=2/2/2, late 충돌=1/1/2 및 신규 HR/Login 각각 0, unique 경쟁=2/2/3(실제 null 조회 2·승자 1·SQLState 23505 패자 1), 순차 멱등=1/1/1.
- 실제 공급자·HTTPS Apple 쿠키·운영 DB 방언·분산 상태/원격 트랜잭션은 미검증이다. Google만 기본 서버에 등록되어 있으며 다른 구현의 존재가 자동 활성화나 공급자 운영 수락을 뜻하지 않는다.

명령·로그·XML은 단계 보고서와 저장소 밖 `C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stage{N}\` 참조. 부모가 XML 건수·실제 성공 로그·변경 범위를 직접 확인했고 Oracle이 보안/호환/경쟁 설계를 읽기 검토했다.

## 파일·문서 상태와 승인 경계

- Stage 1~4의 소스·테스트·보고서는 위 네 커밋에 있다.
- 운영 가이드 `docs/manual/security/sns-login.md`에 공급자별 지원·설정·세션/Apple 제한·create-only·로컬 트랜잭션·외부 수락 사항을 기록했다.
- 개발 진단의 엔티티 직접 import 오류와 EntityManager 후보 중복은 테스트 한 파일에서만 수리했다. 새 의존성·컴포넌트 스캔·전체 애플리케이션·운영 설정 복호화 없이 실제 제품 엔티티·검증기·암호화·JPA를 조립했다.
- Worktree와 브랜치를 유지한다. 원본 저장소·운영 데이터·원격 브랜치는 변경하지 않았다.
- 요청할 최종 승인: 구현·검증·운영 한계를 포함한 결과 승인. 통합·push·Issue 종료는 별도 명시적 승인 전 실행하지 않는다.
