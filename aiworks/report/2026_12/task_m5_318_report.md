# #318 Vite Playground와 관리자 JAR 통합 결과

Vanilla JS ES Modules와 JSDoc으로 부서 사용자 조회 표본을 작성했다. 독립 Playground는 고정 샘플 데이터를 사용한다. `-PnowJsVite=true`로 만든 실행 JAR에서는 생성된 Thymeleaf 조각이 Vite 매니페스트에서 찾은 해시 자산을 로드하고 기존 관리자 세션과 GraphQL로 조회한다. [GitHub #318과 코멘트](https://github.com/NowOne/now-msa/issues/318) · [개발 매뉴얼](../../../docs/manual/webui/now-js-playground.md)

구현 커밋은 `7dd98b74a7942cbfb3f0d768addef15d14dab1d8`, 검증 대상 트리는 `0650fafd0167717b2af3532aae0bb17aa769329d`이다. Windows, JDK 25.0.1, Gradle 9.1.0, Node.js 24.24.0, pnpm 10.34.10, Vite 8.4.4, TypeScript 5.9.3, Chrome 159.0.8154.107을 사용했다.

| 수락 조건 | 실행 결과 |
| --- | --- |
| 독립 실행과 HMR | 새 복제에서 `pnpm install --frozen-lockfile`과 빌드가 성공했다. 독립 브라우저에서 연구소 6명, joboid05 검색 뒤 1명을 확인했다. 화면의 선택·검색 결과를 유지하면서 CSS가 반영됐다. |
| 타입·린트·포맷·단위 시험·번들 | `typecheck`, `lint`, `format:check`, `test`, `build`가 통과했다. 숫자 groupOid는 TS2345, 기대값 5명은 실제 6명으로 실패했다. 원래 입력과 기대값을 복구한 뒤 각각 통과했다. |
| 실행 JAR에서 신규 자산 로드 | 격리 H2에서 Vite 개발 서버 없이 실행했다. 해시 JS·CSS는 HTTP 200, 브라우저 콘솔 오류 0건이었다. 두 차례 진입할 때마다 부서 목록 1회, 사용자 조회 2회가 발생했다. |
| 기본 빌드와 도구 누락 | Node·pnpm이 없는 PATH의 기본 JAR 빌드가 성공했다. 이전 Vite 산출물이 있을 때도 기본 JAR에 신규 자산·조각이 들어가지 않았다. 선택 도구 검사에서는 설치 경로를 안내하고 종료 코드 1을 반환했다. |
| 기존 화면과 회귀 | 두 기존 URL을 브라우저에서 확인했고 `python -B project-test e2e hr --offline`은 1건 통과했다. 신규 표본도 연구소 6명과 joboid05 1명을 기존 GraphQL에서 확인했다. |
| Git과 성능 기록 | Git 변경에서 의존성과 생성 산출물을 제외했다. 같은 캐시 조건의 기본 JAR 빌드 20.140초, 선택 빌드 23.945초를 기록했다. 기존 Closure 네 JS의 해시가 일치했고 추가 JS는 5,652바이트, CSS는 969바이트였다. |

CSS 비교는 같은 로컬 서버와 Chrome에서 5회씩 실행했다. 기존 CSS 정적 페이지의 수동 새로고침 중앙값은 49ms, Vite HMR은 28ms였다. 이 값은 저장·반영을 비교한 통제 표본이다. Spring Boot 재기동 시간은 CSS 수치에 포함하지 않았다. 별도의 독립 Playground 전체 흐름에서는 CSS 반영 771ms와 새로고침 없음이 관찰됐다.

변경 전 `e2e hr`은 테스트 계정 생성 시 잠금 조회의 트랜잭션이 없어 실패했다. 기존 테스트의 계정 초기화와 비밀번호 변경에 테스트 전용 트랜잭션을 적용한 뒤 회귀 검사를 복구했다. 개발 프록시의 쿠키·CSRF·GraphQL 경로 연동은 로컬 HTTP 대역에서도 확인했다.

작업 트리의 `build/task318-browser/`에 `dev.json`, `jar.json`, 화면 캡처, `build-times.json`, `packaging.json`, `css-comparison.json`, `proxy.json`이 있다. 기존 회귀 결과는 `build/test-evidence/20261217-162358-82187ba3/summary.json`이다. Graphify를 갱신했으며 신규 Groovy 스크립트에 추출기 경고가 있었다. 해당 스크립트는 실제 Gradle 빌드로 검증했다.

이 작업은 REQ-041의 개발 기반을 다룬다. AC-07 전체는 별도의 업무 편집 수락 조건으로 관리한다.

## 품질 검사 및 승인

전 도메인 단계 검사와 최종 품질 검사에서 PASS를 확인했다. 전체 시험은 두 차례 각각 1,115건 통과, 실패·생략 0건이었다. 계약 시험 14건, 도메인 경계 검사 10건, 품질 측정 표본 68건이 추가로 통과했다. [독립 FINAL 1회차 보고서](../../working/2026_12/task_m5_318_verify.md)에서 실행 JAR와 기존 HR 회귀를 별도로 재실행해 PASS를 확인했다.

작업지시자가 최종 결과와 local/devel 병합, 통합 검증 통과 후 이슈 종료를 승인했다.

## local/devel 통합 검증과 이슈 종료

최초 병합은 `df5b908808a15901160e056e4f6d66730563bcb2`이다. Windows CRLF 체크아웃의 포맷 실패를 재현해 신규 UI의 Prettier 줄바꿈을 체크아웃에 맞추는 설정을 추가했다. 보완 커밋 `3061483d35c4bc407748351201999668bb4797f3`의 유일한 변경은 `now-ui/now-js/.prettierrc.json`이며, 별도 검증자가 LF와 CRLF 복제본의 동결 설치 및 포맷 검사 통과를 확인했다.

보완 통합을 마친 커밋은 `7cb1a155a066416d08bcb6bbaf8133f22b044d76`, 트리는 `de06fcbe55ced922ebca42bae46b1e16d3b59de8`이다.

- 병합된 Windows 체크아웃에서 동결 설치, 타입·린트·포맷 검사, Vitest와 Vite 빌드가 통과했다.
- Node.js와 pnpm 없는 기본 JAR 및 Vite 선택 JAR 빌드가 통과했다. 기존 Closure 자산 4개의 해시는 동일했다. 선택 JAR 브라우저에서 연구소 6명과 직무 검색 1명을 확인했다. 해시 JS·CSS 응답 4건은 HTTP 200이었고 콘솔 오류와 중복 조회는 없었다. 근거는 `build/task318-integration/browser/jar.json`과 `build/task318-integration/packaging.json`이다.
- 기존 HR E2E 1건과 전 도메인 품질 검사 1,115건이 통과했다. 실패·생략은 0건이었다. 문서 링크 검사와 통합 소스 Graphify 갱신을 완료했다. 회귀 근거는 `build/test-evidence/20261217-164633-12a4aa0e/summary.json`과 `aiworks/quiality/2026-12-17/gate/16-47-06_all_qualityFull/summary.json`이다.

GitHub에서 2026-12-17T07:49:00+09:00 에 완료 사유로 닫혔음을 확인했다. [공식 이슈](https://github.com/NowOne/now-msa/issues/318)
