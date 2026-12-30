# #209 구현계획서 v1 — MVC 쿠키 쓰기 기본값과 이름별 조회

- [승인된 수행계획서 v1](task_m2_209.md) §4–5, `m2`(V1.0.0), `local/task209`, 기준 커밋 `9df99704d`.
- Stage 1~3은 사전 일괄 승인됐다. **이 문서의 구현계획·소스 수정·단계별 로컬 커밋 승인이 확인되기 전에는 실행하지 않는다.**

## 1. 변경 계약

`CmCookieService.addCookies`의 기존 위임 경로 4곳만 바꾼다. `maxAge`만 받거나 `maxAge`와 `domain`을 받는 경로는 설정된 `HttpOnly`와 `Secure`를 모두 상속한다. `isHttpOnly`를 추가로 받는 두 경로는 해당 값을 보존하고 `Secure`만 상속한다. 두 보안 속성을 모두 받는 경로는 변경하지 않는다. 기본 만료를 쓰는 기존 단축 호출은 이 위임 규칙을 그대로 따른다.

쿠키 생성·삭제 로직과 `SameSite`, `Path`, `Domain`, 만료 및 이름·값 처리는 바꾸지 않는다. 요청 스킴에서 `Secure`를 유추하지 않는다. #206의 `CmWebMvcRequest`와 테스트, 모듈 의존성, UI, 운영 설정도 변경하지 않는다.

## 2. 단계별 실행 및 검증

| Stage | 변경과 실행 | 완료 조건 |
|---|---|---|
| 1. 조회 회귀와 기준선 | 소스 수정 전에 대상 모듈 빌드 dry-run과 기준선 빌드를 각각 실행한다. 기존 `CmWebMvcRequestTest` 결과를 확인하고 새 `CmCookieServiceTest`에 같은 이름 순서, 다른 이름 제외, 일치하지 않음, 쿠키 없음 검증을 추가한다. | 기준선 XML과 신규 조회 테스트 통과, 모듈 Spotless 및 범위 검사 통과. Stage 1 보고·로컬 커밋. |
| 2. 쿠키 쓰기 계약 | `CmCookieService`의 네 위임 경로 및 `CmCookieServiceTest`만 수정한다. 설정값 반영, 명시 `false` 유지, 명시 `true` 유지, 도메인 유무, 기본 만료 경로와 설정/명시 만료·경로·`SameSite` 보존을 검사한다. | 집중 테스트·Spotless 및 범위 검사 통과, Stage 2 보고·로컬 커밋. |
| 3. 누적 검증 | 대상 모듈 dry-run·오프라인 빌드, XML 대조, Spotless, Graphify를 실행한다. #206 변경이 유지되고 운영 diff가 위임 경로로 한정됐는지 확인한다. `addCookies` 호출부와 `remember.me.js` 소비자 관계를 재확인한다. | 신규·기준선 초과 실패 0건, Stage 3 보고·로컬 커밋. 자동 승인 조건 충족 후 최종 보고를 작성하고 최종 승인 대기. |

모의 응답은 Mockito로 `addCookie`에 전달된 `Cookie`를 캡처해 실제 Servlet 경계에서 넘어가는 속성을 먼저 검증한다. 추가로 기존 Spring Web의 `ResponseCookie` 직렬화를 사용하는 테스트용 응답 어댑터에서 `Set-Cookie` 속성 유무를 확인한다. 이 검증은 컨테이너의 실제 직렬화나 브라우저 저장 동작을 뜻하지 않는다. 실제 소비자나 서버 조합 검증에 범위 밖 변경·외부 시스템이 필요해지면 중단한다.

## 3. 검증 명령과 증거

작업 Worktree 루트에서 Gradle에 `--offline --console=plain`을 사용한다.

- 기준선·최종: `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain --dry-run` 후, 생성·서버 기동·배포·범위 외 재포맷 작업이 없을 때만 같은 명령에서 `--dry-run`을 빼고 실행한다.
- 집중: `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.service.impl.CmCookieServiceTest' --offline --console=plain`.
- 포맷·검사: 절대 경로로 수정된 Java만 `-PspotlessIdeHook`을 지정해 모듈 `spotlessApply` 후 `git ls-files --eol`로 혼용 유무를 확인한다. 미추적 Java 파일은 승인된 Stage에서 스테이징한 뒤 인덱스·작업 트리 줄바꿈을 확인한다. 모듈 `spotlessCheck`와 스테이징 전후 `git diff --check`를 적용한다.
- 그래프: 소스 변경 Stage에서 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`를 실행한다. Stage 3에서 소스 상태 및 기존 성공 로그가 동일하면 이를 재사용한다. HTML·그래프 산출물은 커밋하지 않는다.
- 종료 코드, Gradle 로그, `now-cm/now-cm-webmvc/build/test-results/test/TEST-*.xml`, 변경 경로를 보고에 기록한다. 기준선 XML 결과는 후속 집중 실행으로 덮이기 전에 별도로 보존한다. 운영 서버·DB·실제 브라우저 검증은 미실행으로 기록한다.

## 4. 실행 통제 및 롤백

- 허용 파일과 예산은 수행계획 v1 §5와 front matter를 따른다. 검증 실패, 범위 이탈, 미결 설계, 예산 초과, 파괴적 조작 필요, 외부 연동 필요, 사용자 작업 충돌 중 하나라도 생기면 `hold: BLOCKED`. 실패 Stage는 커밋하지 않으며, 기존 성공 커밋은 보존한다.
- 코드와 테스트는 Java 코딩 표준 및 Palantir 포맷을 적용한다. 자동 승인 전에 종료 코드·테스트·허용 경로·Stage 보고·로컬 커밋을 대조한다.
- Stage 커밋 되돌리기, 최종 결과 승인, 통합·push·Issue 종료는 별도 승인 없이 하지 않는다.
