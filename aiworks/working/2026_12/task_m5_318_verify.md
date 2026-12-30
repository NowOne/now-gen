# #318 독립 검증 보고서

## 검증 1회차 · FINAL

검증자 `verify_318`은 구현에 참여하지 않았다. [공식 이슈](https://github.com/NowOne/now-msa/issues/318) 본문과 작성자 코멘트 3개를 직접 확인했다. 대화에서 승인한 구현·로컬 검증 범위, Full · HIGH · INTERACTIVE 계획, 작업 트리 `local/task318`과 기준 커밋 `5c15d47e22efedb2e1d1ffbacbc8d03bdae017e3`을 대조했다.

| 수락 조건 | 독립 확인 근거 | 판정 |
| --- | --- | --- |
| 1. 독립 실행 | 고정 커밋을 새 폴더에 풀어 동결 설치했다. Chrome 159에서 연구소 6명과 joboid05 1명을 확인했다. CSS HMR은 약 747ms였고 콘솔 오류가 없었다. | PASS |
| 2. 코드 검사 | 타입·ESLint·Prettier·Vitest·Vite 빌드를 직접 실행했다. 격리 복제에서 숫자 groupOid는 TS2345, 잘못된 5명 기대값은 실제 6명으로 실패했다. 원래 값 복구 뒤 각각 통과했다. | PASS |
| 3. 실행 JAR | 격리 H2에서 패키지를 직접 기동했다. 두 번의 방문에서 표본 조각과 해시 JS·CSS를 확인했고 동일 서버의 JS·CSS 응답 4건이 HTTP 200이었다. 브라우저 콘솔 오류가 없었다. | PASS |
| 4. 기본·선택 빌드 | Node와 pnpm 없는 기본 JAR 빌드, 도구 누락 오류 안내의 원본 실행 로그를 대조했다. 두 JAR를 독립적으로 열어 기본 JAR의 Vite 자산 부재와 선택 JAR의 추가 자산·Thymeleaf 조각을 확인했다. | PASS |
| 5. 기존 화면과 회귀 | `python -B project-test e2e hr --offline`을 독립 재실행해 성공 1건, 실패·생략 0건을 확인했다. JAR 브라우저 시험에서 기존 두 경로와 표본을 확인했다. 신규 표본의 부서 조회 2건과 사용자 조회 4건은 두 방문의 기대값에 일치했다. | PASS |
| 6. 산출물과 수치 | Git 상태가 깨끗하며 Closure 번들 4개 해시가 두 JAR에서 동일했다. 선택 JAR의 신규 JS 5,652바이트·CSS 969바이트·Thymeleaf 조각 399바이트를 독립 확인했다. 빌드 시간과 CSS 비교의 원시 기록을 대조했다. | PASS |

Gradle 실행 JAR 테스트는 종료 코드 0으로 통과했고 1분 16초가 걸렸다. 근거는 `build/task318-independent/jar.json`과 `build/test-evidence/20261217-163930-4314d05b/summary.json`이다. 검증자는 같은 커밋의 단계 및 두 최종 전체 실행이 통과한 근거도 대조했다. 기본 빌드의 환경 누락 사례는 최초 실행 로그를 확인했으며 동일 과정을 별도로 반복하지 않았다.

- 검증 HEAD 7dd98b74a7942cbfb3f0d768addef15d14dab1d8 · 트리 0650fafd0167717b2af3532aae0bb17aa769329d
- 판정 PASS
