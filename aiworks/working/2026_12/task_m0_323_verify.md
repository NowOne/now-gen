# [#323](https://github.com/NowOne/now-msa/issues/323) 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

구현에 참여하지 않은 `/root/verify_323`이 2026-12-18 08:05~08:10 KST에 Standard MEDIUM BATCH 두 단계 전체를 검증했다. [상위 #320](https://github.com/NowOne/now-msa/issues/320)과 #323의 07:47:45 KST 원문 및 댓글 각 0건, #322 통합, 최초 승인 “#323을 BATCH 모드로 진행해줘”와 [통합계획 v1](../../plans/2026_12/task_m0_323.md)을 확인했다. 기준 커밋의 AGENTS.md, Hyper-Waterfall 검증 절차, Java 규칙과 M0-03·M10-02의 읽기 범위를 적용했다.

- 기준 커밋은 `833c7e2805e8b76c3fc76e5e5938b2f682d25927`이다. `C:/Users/nowon/.codex/worktrees/task323/now-msa`의 `local/task323`에서 실행했다.
- Windows, Temurin 25.0.1, Gradle 9.1.0, Python 3.11.6, Node 26.15.0, Chrome, 임시 H2와 D:/nowworks/now-msa/build의 로컬 의존성을 사용했다.
- 전후 HEAD·트리와 누적 변경 10개가 일치했다. `git diff <기준> <트리> | git hash-object --stdin`은 모두 8b3cad3583c399c3f0e134b50b409fa1cef6326e였다. 인덱스와 작업 트리 차이·미추적 파일·공백 오류가 없었다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항 | 대상 | 결과 | 판정 |
|---|---|---|---|---|
| REQ-01 | 빌드 식별 | [준비 도구](task_m0_323/prepare.py) | #318 통합 직전 5c15d47e22efedb2e1d1ffbacbc8d03bdae017e3의 재빌드 SHA256 5acd0a90b56d0be4c2e2603dbf7597b8a435f5daf538260dc2e4059fc57db32d와 현재 380b398033c0b918ec06296e7b5499d07260fa95ba942a85d1865522716cde33가 실물·문서·실행 기록에서 일치했다. | PASS |
| REQ-02 | 격리 전환 | [시험](task_m0_323/RollbackTest.java)과 fixture.gradle | run-3884481073031655333에서 같은 H2·회사·관리 및 제한 계정·한국어, 127.0.0.1:55147을 유지하며 현재 → 이전 → 현재를 각 실행 위치에서 기동했다. | PASS |
| REQ-03 | 조회와 거부 | [조회](task_m0_322/read.cjs) | /adm/hr-dept-user와 ?ui=a2ui GET 200, 메뉴 POST 200이었다. 연구소 6명 → joboid05 1명 → 미일치 0명 → 초기화 6명으로 각 1회 요청했다. 재진입 ID도 같았다. 제한 계정은 500과 거부 문구, 그리드와 소속 요청 0건이었다. | PASS |
| REQ-04 | 탭과 캐시 | [브라우저 검사](task_m0_323/restore.cjs)의 assets, probe, load | 네 번들 직접 GET이 모두 200이다. 두 탭의 infos·locales는 _fv=202502200001, 시작과 이전 기동은 전송량 0, 브라우저 200이었다. 복귀 시 각 300바이트, 새 탭 200과 기존 탭 304에서 본문과 같은 URL의 캐시 해시가 모두 JAR과 일치했다. | PASS |
| REQ-05 | 문서와 복귀 | saved, serve | 게시본 2 제목과 원문, 이력 [2, 1]과 상태 필드 없는 1번 원문을 세 번 확인했다. 두 파일의 해시가 유지됐다. 마지막 기본 조회와 거부·문서·자산 확인 후 포트 리스너가 없었다. | PASS |
| REQ-06 | 범위와 재현 | [복원 기준](../../../docs/reference/now-js-rollback.md) | M0-03·M10-02 연결과 중단·재기동 절차를 확인했다. 제품 변경과 기존 단언 완화가 없다. | PASS |

### 3. 검사와 회귀 비교

`$check='aiworks/working/2026_12/task_m0_323'`을 기준으로 표시한다.

| 구분 | 명령·방법 | 종료 | 결과 | 근거 |
|---|---|---|---|---|
| 필수 | `python -B "$check/prepare.py" --check` | 0 | 2개 일치 | 재빌드 없이 builds.json과 두 패키지 비교 |
| 필수 | `node --check "$check/restore.cjs"` | 0 | 1건 통과 | 스크립트 문법 |
| 필수 | `.\gradlew.bat --offline --max-workers=4 -I "$check/fixture.gradle" :now-mvc-server:now-admin-mvc-server:test --tests 'com.nowone.web.mvc.spring.config.RollbackTest' --rerun` | 0 | 1/1, 실패·오류·누락·건너뜀 0 | dry-run 후 restoreDepartmentUsers(Path) 142.622초. 관리자 서버 build/test-results/test/TEST-com.nowone.web.mvc.spring.config.RollbackTest.xml |
| 필수 | `python -B scripts/check-docs.py`와 markdown_it 렌더링 | 0 | 232쪽, 링크 7,604개 오류 0 | 표 2개, 명령 블록 1개 및 앵커 |
| 필수 | Palantir 2.100.0 `--palantir --dry-run --set-exit-if-changed` | 0 | 변경 없음 | 메서드 Javadoc 확인 |
| 필수 | `python -B scripts/quality/waterfall.py`의 stage·final에 `--offline --base 833c7e2805e8b76c3fc76e5e5938b2f682d25927` 적용 | 각 0 | NOT_APPLICABLE | 등록 도메인 밖으로 별도 검사 수행 |
| 회귀 | #322 통합 run-15993462377656940035와 #323 자체 run-969330374895838268 비교 | 0 | 15개 일치 | 단계별 default.json 및 마스킹 PNG 4개씩 두 기준과 바이트 일치 |

`build/323/run-3884481073031655333/`의 steps.log, restore.json, start·rollback·return을 대조했다. 소속 해시 02bd04507fe8, 04a6f035ea77, 0caad0d63cb0, 42b85c2886dc, 6f6b6999ed53, b18df99c8a86에서 필터 후 마지막 하나만 남았다. 네 종류의 캡처에서 이름과 값이 가려진 6행과 1행을 확인했다.

### 4. 결함과 재검증

차단 결함과 새 회귀는 없다. 제한 계정의 500과 선택 해제 후 6행 잔존이 #322와 같았다. 전체 A2UI의 기본 40/61 매핑 문제와 격리 61개 및 재기동 통과 근거를 확인했다. 이 작업은 매핑을 바꾸지 않았다.

### 5. 추가 확인과 미검증 항목

두 JAR의 서버는 com.nowone.NowAdminMvcServerApplication, Boot 4.1.2, 1.0.0-SNAPSHOT이다. Git 원본을 CRLF로 대조한 템플릿과 application.yml 해시가 일치했다. 두 JAR에서 WebUI만 달랐고 내부 663개 중 HR 템플릿과 소스맵 4개가 달랐다. #322 통합 기본 빌드와 현재 빌드의 WebUI 차이는 소스맵 4개다. 그래프가 없어 소스를 직접 확인했고 제품 변경이 없어 갱신하지 않았다.

과거 운영 배포본, 쓰기·재전송, 직접 API 인가, 500 원인, 동일 키로 바뀐 파일의 캐시 무효화, CDN·다른 브라우저·다른 회사 및 초안·게시 취소는 범위 밖이다.

### 6. 회차 판정

- 검증 HEAD 9ec28210c117b15a7069ae54af22395fdd530822 · 트리 e7d3660a952951cdd748ae2625d17892195e7278
- 판정 PASS

모든 수락 조건과 필수 검사를 충족했다. 주관자가 결과 기록만 추가하고 실제 차이를 대조한 뒤 승인을 요청한다. 제품·시험·대상 문서·판정 기준이 변경되면 다시 검증한다.
