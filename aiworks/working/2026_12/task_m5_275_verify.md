# #275 회사 격리 독립 검증

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- [github:NowOne/now-msa#275](https://github.com/NowOne/now-msa/issues/275) · Full HIGH · INTERACTIVE · 3단계 전체 · [계획 v1](../../plans/2026_12/task_m5_275.md)
- 검증자 `/root/independent`는 구현에 참여하지 않았다. 2026-12-17 10:59:26~11:03:09 KST, JDK 25, Gradle 9.1.0 오프라인, H2, Chrome에서 확인했다.
- 브랜치 `local/task275` · `/Users/nowone/.codex/worktrees/task275/now-msa` · 기준 및 규칙 `36cfa4b58adc4e0a8887f1cb02bffd761f39d75c`
- 최초 승인한 격리 H2에서 단일 회사와 두 회사를 검증했다. 검증 전후 HEAD와 트리가 같고 `git status -sb --untracked-files=all`, 인덱스와 작업 파일 대조에서 차이가 없었다. 기준 대비 34개 파일의 변경을 확인했다.

### 2. 수락 조건과 설계 검토

| 조건 | 구현·시험 | 관찰 결과 | 판정 |
|---|---|---|---|
| REQ-007 | JpaConfig, CompanyPoolTest, CompanyIsolationTest, SingleSchemaHibernateIntegrationTest | 기본 스키마 유지. 한 연결에서 A→B→A와 없는 스키마 오류 뒤 PUBLIC 복원. 캐시 적중과 무효화 확인 | PASS |
| REQ-014 | ResourceMenuNodeInterService, DefaultAmModelInterService, CompanyBrowserTest | 앱 1 A·B와 앱 2 A에서 해당 회사·앱의 메뉴만 표시 | PASS |
| REQ-015 | LoginUserInfoEntity 두 변형, DefaultAuthInterService, DefaultSchemaInterService, CompanyLoginTest | 전역 ID 중복 저장 거부, 공백 회사·누락 매핑·예약값·NULL 거부, 첫 매핑 등록 후 기본값 차단 | PASS |
| AC-03 · ADR 0003 | scripts/test/company.cjs, CompanyBrowserTest | 같은 공지의 GraphQL 응답과 화면이 A→B→회사 없는 계정 거부→기존 A→앱 2 A 순서로 일치. 타사 전용 OID 네 번 모두 null | PASS |

기존 단언 완화와 승인 범위 이탈을 발견하지 않았다. 단계별 실패·수정 기록, 서버·임시 DB 종료와 분리된 커밋의 역순 복원 계획을 확인했다.

### 3. 검사와 회귀 비교

| 직접 실행·증거 대조 | 종료 코드 | 통과 | 실패·건너뜀·누락 |
|---|---:|---:|---:|
| [3단계 보완 기록](task_m5_275_stage3.md)의 전체 Gradle --rerun 명령과 스키마 변형 compileJava | 0 | 관리자 16, 테넌트 20, 로그인 9, AM 54, 회사 6 합계 105 | 0 |
| 변경 Java 10개 모듈 `spotlessCheck --offline --console=plain --no-build-cache --continue --rerun-tasks` | 0 | 10개 모듈, 실행 작업 20개 | 0 |
| `./now-test e2e tenant` 및 `cms` 각각 --plan, --offline | 0 | 브라우저 2 | 0 |
| `python -B -m unittest discover -s scripts/test -p test_runner.py` | 0 | 12 | 0 |
| `python -B scripts/check-docs.py` | 0 | 222쪽·5,143개 링크 | 0 |
| git diff --check 기준과 후보 트리, Graphify 조회 | 0 | 변경 대조 및 관련 코드 확인 | 0 |
| 기존 10-25-30_all 기준선·단계·10-58-41_final/evidence.json 대조 | 0 | 기준선 1,115와 최종 두 회 각각 1,115의 사례 ID·결과 차이 0. 단계별 320·567·10·3, 최종 계약 14·경계 10·측정 68 | 0 |

Gradle XML의 실행 시각과 사례별 결과를 확인했다. 브라우저 근거는 `build/test-evidence/20261217-110135-73a2c664/tenant/trace.json` 및 `20261217-110205-9ee97d6f/summary.json`이다. 이전 10-48-46_final의 Python 종료 1은 TMPDIR=/private/tmp 적용 후 최신 후보에서 종료 0으로 해소됐다. 단계별 검사 트리와 커밋의 차이는 각 단계 보고서뿐이다. 검증자는 기존 품질 증거를 보존했다.

### 4. 결함과 재검증

차단 결함과 새 회귀를 발견하지 않았다. 첫 회차다.

### 5. 추가 테스트와 미검증 항목

변경한 Java 모듈 전체에 Spotless를 별도 실행했다. 운영 DB의 기존 중복 정리·제약 배포, 동적으로 변경된 유효 매핑의 즉시 캐시 폐기, 도메인별 Client 결정은 이번 격리 시험 범위 밖이다. 소스 생성, 승인 처리, 통합 및 원격 변경을 수행하지 않았다.

### 6. 회차 판정

- 검증 HEAD 85ce368eb929c5f3d394fa915c2b48879d064611 · 트리 1e0cbe7617020908a7f36fe3d6dd2793c93ec881
- 판정 PASS

최종 보고와 사용자 승인 요청으로 진행할 수 있다. 결과 기록 외에 검증 대상이 변경되면 새 회차에서 검증해야 한다.
