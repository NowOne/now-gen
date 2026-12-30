# #200 Stage 1 완료 — 연결 반환 예외와 단위 회귀

- Issue `github:NowOne/now-msa#200`, `m100`, 브랜치 `local/task200`. 최초 검증 실패로 중단한 뒤 작업지시자가 테스트 런타임 SLF4J API 및 신규 테스트 두 파일 한정 포맷·재검증을 승인했다.
- provider 반환 실패는 호출자에게 전달한다. 복원과 닫기가 모두 실패하면 복원 오류가 주 예외이며, 별개 닫기 오류만 suppressed에 남긴다. JDBC 대역으로 닫기 순서·횟수, 기본 probe·획득·반납 및 resolver 컨텍스트를 검증했다.
- `build.gradle`은 승인된 테스트 런타임 SLF4J API 선언 한 줄만 추가했다. BOM·운영 의존성·버전은 그대로다.

| 명령(모듈 접두사 `:now-cm:now-cm-multi-tenant:`) | 종료 | 근거 |
| --- | ---: | --- |
| `build --dry-run --offline --console=plain` | 0 | `stage1-dry-run.log`, 생성 테스트 없음 |
| `test spotlessCheck --offline --console=plain` | 0 | `stage1-baseline.log`, 테스트 `NO-SOURCE`, 포맷 통과 |
| `test spotlessCheck --offline --console=plain --continue` (최초) | 1 | `stage1-verify.log`, SLF4J 초기화·신규 테스트 포맷 실패 |
| `spotlessJavaApply -PspotlessIdeHook=<신규 테스트 두 절대경로를 쉼표로 연결> --offline --console=plain` | 0 | `stage1-format-retry.log`, 지정 두 파일 수정 |
| `test spotlessCheck --offline --console=plain --continue` (보완 후) | 0 | `stage1-verify-retry.log`, 테스트 실제 실행 및 포맷 통과 |

로그는 `.scratch/workflow/task200-evidence/`에 있다. 두 클래스의 JUnit XML에서 resolver **5/5**, provider **13/13**, 합계 **18/18**(실패·오류·건너뜀 0)을 확인했다. 통합 검증은 Stage 2, Graphify 갱신은 정착 상태인 Stage 3에 수행한다.
