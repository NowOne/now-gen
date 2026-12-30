# #199 Stage 3 — 최종 모듈 및 소비 계약 검증

- GitHub `NowOne/now-msa#199` / `m100` / `local/task199`. 검증 입력은 Stage 1 `0640014e5`, Stage 2 `1bbc9b898`의 소스다. 이 단계에서 소스는 수정하지 않았다.
- Gradle 작업 그래프는 동일 조합의 기준선 dry-run에서 생성·게시·배포 태스크가 없음을 확인했다. 최종 명령은 Windows/Temurin 25.0.3, Gradle 9.1.0에서 실행했다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-http-service:build :now-cm:now-cm-http-service:javadoc :now-cm:now-cm-http-service:spotlessJavaCheck :now-cm:now-cm-webmvc:compileJava :now-inter:security-impl:compileJava :now-inter:web-common-impl:compileJava
$env:GRAPHIFY_VIZ_NODE_LIMIT = '0'
graphify update .
git diff d0b985a65dc1c89646264eceb9da874078c4d934 --check
```

| 검증 | 종료·증거 |
| --- | --- |
| 대상 build·Javadoc·포맷 + 소비자 3개 컴파일 | 종료 0. `.scratch/workflow/task199-stage3-gradle.log`. 대상 테스트 실행, Javadoc·포맷은 `UP-TO-DATE`; 두 포트 HTML 및 Stage 2 독립 Javadoc 성공 로그 확인 |
| JUnit XML | `AbstractHttpParamTest` 13건·`AbstractHttpActionRegistryTest` 2건·`AbstractHttpLoginSuccessServiceTest` 7건 = **22건**. 실패·오류·건너뜀 0 |
| Graphify | 종료 0, 노드 41,945·관계 99,813·커뮤니티 2,168. `graph.json`과 `GRAPH_REPORT.md` 갱신, `graph.html` 미생성. `.scratch/workflow/task199-stage3-graphify.log` |
| 변경 범위 | 기준 커밋 대비 `git diff --check` 종료 0. 모듈 및 이슈 문서만 변경. 그래프와 로그는 로컬 증거이며 미커밋 |

독립 코드 표준 검토에서 차단 지적은 없었다. 독립 수락 조건 검토가 제기한 원본 맵 키 제거 테스트는 추가 사례로 분류했다. 계획이 요구한 원본 변경에 대한 사본 분리는 기존 키의 값 변경으로 이미 검증하고, 미등록 기본 조회도 별도 검증한다. 허용 목록 이름 규칙을 Javadoc에 더 상세히 나열하자는 의견은 문서 보완 권고다. 현재 Javadoc은 정확한 최상위 쓰기 가능 속성, 목록 외 미반영, 잘못된 목록 오류를 명시하며 세부 문법은 구현계획과 테스트에서 확인했다. 두 건 모두 승인 범위를 미충족하는 차단 항목으로 보지 않았다.

정적 소비 계약 검토에서도 `DefaultHttpParam` 상속, `DefaultHttpLoginSuccessService`의 사용자 반환, `SecurityAuthenticationProvider`의 null 응답 전달 및 후속 사용자 정보 사용을 확인했다. 실제 로그인, 운영 인가·감사 저장, 외부 게시 소비, 부하, 전체 저장소 테스트 및 GenTest는 실행하지 않았다. Javadoc 경고 43건과 Graphify의 선택 SQL 파서 누락·일부 구문/심벌 누락 경고는 남아 있다.
