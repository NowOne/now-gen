# Stage 3 완료보고서 — 최종 리뷰·포맷·재검증·Graphify (#186)

- Issue / 마일스톤 / 브랜치: [NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186) / `V1.0.0`(문서 `m100`) / `local/task186`.
- 선행 성공: Stage 1 `f885c96a1`, Stage 2 `8bc5749f6`.
- 승인: 수행계획 v1 D1~D4·Batch Stage 1~4, 구현계획 v1/v2/v3. v3의 세 Java 파일 한정 포맷·재개 승인에 따라 같은 Stage 3에서 계속했다.
- 담당: 동일 fixer 세션이 승인된 포맷·집중 재검증을 수행하고, orchestrator가 실제 diff·XML·로그·그래프를 대조하고 리뷰·문서·커밋을 소유했다.

## 1. 변경·리뷰

- 수정한 세 Java 파일에만 Palantir 산출물의 포맷·CRLF를 적용했다.
- HEAD 대비 세 파일의 공백 제거 본문이 모두 동일함을 별도로 assert했다. 메시지·UUID·확장 필드·로그 로직은 변경하지 않았다.
- 소스 전체 자동 포맷, Gradle·의존성·전역 Git 설정 변경은 하지 않았다. Git 정규화 후 Resolver 본문 변경은 없고 두 테스트의 인자·체인 배치만 diff에 남는다.
- 리뷰 결과:
  1. 일반 예외·번역 누락에 예외 원문 fallback이 없다.
  2. CmException의 번역·인자·필드명·공개 errorId와 HTML 1회 인코딩은 승인 계약과 일치한다.
  3. 기존 extensions 맵을 복사하지 않아 msgArgs/dataMap/임의 객체가 응답에 추가되지 않는다.
  4. 상관 ID는 지역 UUID이며 기존 서버 로그와 응답에 연결된다. 공유 상태·클라이언트 ID 신뢰·새 의존성은 없다.
  5. 실제 관리자 실행·최종 응답 맵·Log4j2 원인 연결 테스트가 단위 mock 경계의 공백을 보완한다.
- 수정이 필요한 추가 기능·보안 지적은 발견하지 않았다. 공개 번역 인자는 공개 가능한 업무 값이라는 승인된 전제가 유지된다.

## 2. 실제 검증 — 모두 종료 0

| 실제 명령 (`./gradlew.bat` 뒤 인자) | 증거 로그 (`.scratch/verification/`) |
| --- | --- |
| `:now-mvc-server:now-admin-mvc-server:spotlessJava` | `task186-stage3-admin-format-output-v3.log` — 비교용 build 산출물 생성, 전체 원본 적용 아님 |
| `:now-cm:now-cm-graphql:test --tests "com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest"` | `task186-stage3-common-test-v3.log` |
| `:now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" -x :now-cm:now-cm-webui:minifyJS` | `task186-stage3-admin-test-v3.log` |
| `:now-cm:now-cm-graphql:compileJava :now-mvc-server:now-admin-mvc-server:compileJava` | `task186-stage3-compile-v3.log` |
| `:now-cm:now-cm-graphql:spotlessJavaCheck :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck` | `task186-stage3-format-check-v3.log` |

아래는 재실행으로 생성된 실제 JUnit 결과다.

- 공통 XML: `now-cm/now-cm-graphql/build/test-results/test/TEST-com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest.xml` — **11/0/0/0**(tests/failures/errors/skipped), `2026-12-05T05:18:29.987Z`.
- 관리자 XML: `now-mvc-server/now-admin-mvc-server/build/test-results/test/TEST-com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest.xml` — **1/0/0/0**, `2026-12-05T05:19:14.298Z`.
- 코드·입력을 수정한 뒤 재실행한 실제 결과이며, 포맷 적용 전 XML을 재사용하지 않았다.

## 3. Graphify

```powershell
$env:GRAPHIFY_VIZ_NODE_LIMIT = "0"
graphify update .
```

- 종료 코드 **0**, `.scratch/verification/task186-stage3-graphify.log`.
- 같은 실행이 백그라운드로 전환된 뒤 완료 알림을 사용했다. 재실행·주기적 polling은 하지 않았다.
- 실제 graph.json: **41,419 노드 / 98,365 링크**. 세 변경 Java 파일에서 각각 8/20/15개 노드를 확인했다.
- graph.json·GRAPH_REPORT.md가 존재하고 graph.html이 없음을 확인했다. 저장소 ignore 정책대로 그래프·캐시 출력은 강제 추가하거나 커밋하지 않는다.
- 제한: SQL parser 의존성 부재로 17개 SQL 파일이 기여하지 못했고, 180개 파일은 구문 오류로 부분 추출 가능성이 있다. 주로 Gradle 등 도구의 추출 제약이며 이번 세 Java 파일의 노드는 확인했다. 별도 의존성을 설치하거나 해당 파일을 수정하지 않았다.
- 이번 update는 코드 AST 갱신이다. 문서·이미지 등의 의미 추출이나 전체 그래프 완전성을 보장하지 않는다.

## 4. 중단·재개 이력과 다음 단계

최초 common spotlessJavaCheck 종료 1에서 즉시 중단한 근거는 [중단 보고 v2](../../report/2026_12/task_m100_186_report_v2.md)에 보존했다. 사용자 승인으로 범위를 세 파일에 한정한 뒤 위 재검증이 전부 통과했다.

본 보고서·허용 변경·검증·커밋을 확인한 뒤 사전 일괄 승인(수행계획서 v1 §6 승인)으로 Stage 4 최종 보고 정리에 진입한다. 기능 소스 변경은 끝났으며 전체 테스트·GenTest·운영 DB·UI 압축·push/merge/Issue 조작은 하지 않았다.
