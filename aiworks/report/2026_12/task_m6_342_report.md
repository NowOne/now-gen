# #342 S1 독립 SPA 진입과 선택 배포

[GitHub #342](https://github.com/NowOne/now-msa/issues/342)에서 기존 관리자에 영향을 주지 않고 부서 사용자 SPA를 켤 수 있게 했다. Vite와 실제 실행 JAR의 로그인·조회·새로고침을 확인했고, 옵션 해제 후 최초 기본 JAR과 같은 해시로 돌아왔다. [독립 검증](../../working/2026_12/task_m6_342_verify.md) 결과를 바탕으로 최종 승인을 받아 local/devel에 통합했다.

## 실행 경로

```text
개발  pnpm dev:spa → spa.html → #app → src/main.ts → 부서 사용자 지연 모듈
배포  -PnowJsSpa=true → WebJar → 등록 GET → 원본 업무 권한 검사 → 공통 HTML
복원  옵션 해제 → 기본 JAR 재빌드 → 기존 MVC POST 및 번들 해시 확인
```

[실행 매뉴얼](../../../docs/manual/webui/now-js-playground.md#spa-진입과-선택-배포)과 [컨트롤러](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/AdminSpaController.java)에서 활성 조건을 확인할 수 있다.

```java
@ConditionalOnResource(resources = "classpath:/templates/nowjs-spa/index.html")
```

템플릿이 포함된 경우에만 /adm/spa/hr-dept-user GET을 등록한다. 기존 메뉴는 MVC로 동작한다. 로그인과 GraphQL POST는 브라우저의 Host를 유지해 같은 원점에서 처리한다. DBML·GraphQL 스키마와 인증 정책 변경은 없다.

## 수락 조건과 근거

| 단계 | 관찰 결과 | 근거 |
|---|---|---|
| S1-01 | Node 24.24.0·pnpm 10.34.10 잠금 설치, 네 빌드 교대 충돌 0, 샘플 HMR 유지 | ca5f93f31 [HTML·Vite](../../working/2026_12/task_m6_342_stage1.md) |
| S1-02 | 기본·SPA·병행·복원 검증, 기본에 잔여 자산 0, 기존 번들 4개 동일. 관리자 세션·권한 테스트 7건 | c599ca109 [JAR별 해시](../../working/2026_12/task_m6_342_stage2.md) |
| 통합 | Vite 종료 후 두 활성 JAR × 루트·비루트 × 최초·새로고침 × JS·CSS 4개 모두 200. Playwright로 로그인·쿠키·CSRF·실제 연구소 6명·직무 1명 확인 | 306c1eeb5 [응답표와 리뷰](../../working/2026_12/task_m6_342_stage3.md) |

[계획](../../plans/2026_12/task_m6_342.md) 기준 Full HIGH Batch. Hyper-Waterfall·Skill Router로 분류하고 Java 규칙과 tdd를 적용했다. code-review에서 타입·공백 및 반복 분기를 정리했다. 기존 Playground 조회 검증을 추가하며 발견한 GraphQL 403을 해결했다. verify는 구현 미참여 검증자가 수행했다.

- pnpm typecheck·lint·format:check·test 133/133·build·test:consumer와 기존 앱·표본 JAR 회귀, 관리자 spotlessJavaCheck 통과. 문서 234페이지·7,746링크 오류 0. Graphify 갱신 완료. Gradle 구문 추출 경고는 코드와 조립 결과로 보완했다.
- [전체 도메인 대시보드](../../quiality/2026-12-19/hyper-waterfall/22-59-17_all/index.html)와 [최종 근거](../../quiality/2026-12-19/hyper-waterfall/22-59-17_all/2026-12-20_00-02-27_final/evidence.json)는 local/task342 작업 트리에 보관한 로컬 파일이다. 기준 1,131건과 전체 회귀 두 번 각각 1,131건 통과. 계약 14·경계 11·도메인 추가 71건 통과. 실행기의 도메인 집계 1,150건 실패·건너뜀 0. 품질 도구 자체 테스트 85건 통과. 세 단계별 검사와 report 통과.

- 독립 재실행에서 개발 서버 9건과 실행 JAR 6건의 SPA 조회 모두 쿠키와 CSRF 토큰이 일치했다. MVC 복귀 후 별도 GraphQL 2건은 HTTP 200이며 마지막 SPA 토큰과 달라 SPA 집계에서 제외했다.

## 한계와 승인

- 현재 서버의 미등록 관리자 API와 SPA 비활성 경로 응답은 500이다. /adm/api/menus 역시 구현 전이며 프록시는 서버의 응답을 그대로 전달한다. 없는 JS는 404다. 성공 HTML로 오류를 덮지 않는다. 메뉴 전환과 게시 문서 경로, 운영 배포는 이번 범위에서 다루지 않았다.
- Windows에서 Git이 생성 계약 파일을 CRLF로 바꾼 경우 기존 codegen:check가 실패할 수 있다. 이 작업 트리는 Git 원본 LF로 대조했으며 생성기 실행·생성 파일 커밋은 없다. 소비자 검증은 pnpm 저장소와 같은 드라이브의 임시 폴더를 썼다.
- 마일스톤 6 · local/task342 · 최초 5d09c2096. 최종 보고 포함 추적 파일 28/35개, 로컬 커밋 4/6개. 적극 실행 약 74/120분. 통합 후 종료 기록 커밋은 이 집계에서 제외했다.

## 통합 검증과 종료

2026-12-20 작업지시자가 채팅에서 최종 승인하고 local/devel 통합과 검증 후 종료를 지시했다. 5d09c2096에서 15cc61857로 fast-forward했다. 통합 트리 324dadceea34f43e7b2eb22f5541c69451885467이 승인본과 일치하고 독립 검증 이후 보고서 두 건만 추가됐다.

- 통합 후 git diff --check, 문서 검사, Vitest 20개 파일 133건, SPA·앱·표본·라이브러리·SPA 순서의 출력 보존 검사 통과.
- 관리자 권한 4건, 세션 3건, 실행 JAR 브라우저 1건 모두 통과했다. 2단계 SHA-256과 일치하는 보관 SPA JAR을 사용해 개발 서버와 루트 경로를 재검증했다. build/342-integration/root/spa.json에 오류 0건과 MVC 복귀 200을 기록했다. 전체 회귀와 나머지 배포 조합은 승인 전 검증 결과를 사용했다.
- GitHub에서 2026-12-20 00:16:07 KST에 종료하고 CLOSED / COMPLETED를 재확인했다. 원격 push와 작업 트리 정리는 수행하지 않았다.
