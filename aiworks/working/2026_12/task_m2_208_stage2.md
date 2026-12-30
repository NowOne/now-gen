# #208 Stage 2 — 원시 본문의 바이트 상한 적용

- GitHub #208 · `m2` · `local/task208` · Batch. 범위 변경 v2에 따라 세션 변경을 원복하고, 본문 크기 제한만 적용한다.
- 선언 길이에 대한 기존 검사와 `400`은 유지한다. 동기 원시 본문을 읽는 스트림에 바이트 상한을 적용하고 초과한 바이트는 전달하지 않는다. 폼·multipart·기존 암호화 래퍼는 다시 감싸지 않는다.
- 세션 운영 코드·테스트는 고정 기준 `4c32cfac4`와 동일하다. `git diff --exit-code 4c32cfac4 -- <세션 필터> <세션 전용 테스트>` 종료 `0`.

## Windows 줄바꿈 재발 방지

Stage 1 테스트 및 Stage 2 세션 파일 원복 중 에이전트 편집이 기존 CRLF 파일에 LF를 섞어 Spotless를 실패시켰다. 원본 소스에 혼용이 있던 것이 아니다. 이 환경은 Git에 LF를 저장하고 `core.autocrlf=true`로 Worktree에 CRLF를 사용하며, 대상 Java 파일에 별도 `eol` 규칙이 없었다.

1. 부분 수정·원복 전후에 `git ls-files --eol -- <파일>`로 기존 형식을 확인한다. 새 파일을 만들거나 부분 패치를 적용할 때는 같은 파일 안의 기존 줄바꿈을 유지한다.
2. Windows에서 Java 편집을 끝낸 뒤 검증을 시작하기 전에 **바뀐 파일만** 프로젝트 Palantir 포맷으로 정규화한다. Gradle `spotlessJavaApply`의 `-PspotlessIdeHook=<수정 파일 절대 경로>`를 사용한다. 전체 저장소에 `spotlessApply`를 실행하지 않는다.
3. 원복 작업이면 고정 기준 대비 내용 diff가 없는지 확인하고, `w/mixed`가 남아 있지 않음을 확인한다. 이후에 포맷 검사를 실행한다. 반복되는 승인 중단을 피하기 위해 포맷을 첫 테스트 전에 수행한다. `.gitattributes`나 사용자 Git 설정은 별도 합의 없이 변경하지 않는다.

## 검증 결과

| 검증 | 종료·근거 |
|---|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmPayloadSizeLimitFilterTest' --offline --console=plain` | `0`, 실제 21건·실패/오류/건너뜀 각 `0`. 줄바꿈 정규화 뒤 다시 호출한 경우도 `0`(`UP-TO-DATE`, 동일 XML 확인). |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | 원복 파일의 줄바꿈 혼용에서 `1`, 승인받아 해당 파일만 정규화한 뒤 `0`. |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | `0`, 그래프 갱신·HTML 미생성. 일부 SQL·Groovy 추출 경고는 남음. 로그 `task208-stage2-graphify.log`. |

로컬 근거: `task208-stage2-session-normalize.log`, `task208-stage2-retest.log`, `task208-stage2-spotless-recheck.log`, 대상 모듈 `build/test-results/test/TEST-com.nowone.web.mvc.cm.filter.impl.CmPayloadSizeLimitFilterTest.xml`.
