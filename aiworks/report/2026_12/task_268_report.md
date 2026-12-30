# [#268](https://github.com/NowOne/now-msa/issues/268) DBML 직접 생성 전환 결과

2026-12-16 · local/devel · Standard · MEDIUM

[계획](../../plans/2026_12/task_268_dbml_generator.md)에 따라 생성용 JUnit 경로를 제거하고 테이블 선택, DBML 파싱, 프로젝트와 소스 렌더링, 출력 계획과 쓰기를 분리했다. [사용 매뉴얼](../../../docs/manual/source-generation-workflow.md)과 저장소의 OpenCode 스킬 두 사본을 갱신했다. 기본 출력은 생성기 내부의 `generated/`다. 사용 중인 프로젝트와 DBML 원본은 변경하지 않았다.

[독립 검증](../../working/2026_12/task_m0_268_verify.md)에서 지적된 이진 PK와 SQL 타입 문제를 수정했다. 9개 도메인 62개 테이블에서 파일 1,313개를 생성했고 Java 744개를 격리 컴파일했다. 실제 운영 DB와 화면 실행은 시험하지 않았다. 생성기 테스트 18건과 CMS 표본·ArchUnit 217건, 문서 검사가 통과했다. Graphify 코드를 갱신했다.

로컬 결과는 `aiworks/quiality/2026-12-16/issue-268/summary.md`에 있다. 삭제된 CI 파일 대신 로컬 검사 명령과 날짜별 결과 보존 동작을 검증한다. 활성 관찰 설정이 있을 때는 기존 권한 검사도 적용한다. GitHub Actions 파일을 추가하지 않았다.

기존 파일을 자동으로 지우거나 덮어쓰지 않는다. 실행 도중 운영체제 쓰기 오류가 나면 해당 출력 폴더를 별도로 보관하고 새 폴더에서 검증한다. 신규 업무 적용은 변경 파일을 검토한 뒤 별도 수행한다.

## Hyper-Waterfall · PASS

10개 도메인에서 `python -B scripts/quality/waterfall.py <단계> --base 0d54448827e8b8279306981d9aeec6ffb3e83021 --domain all --offline`을 실행했다. report 단계에는 `--verify aiworks/working/2026_12/task_m0_268_verify.md`를 추가했다. 기준선은 변경 전 로컬 복제본, 단계와 최종 검사는 같은 부모 커밋의 후보 `a0388bcead944063f160d39c923a9eb3f60650e2`에서 실행했다.

| 검사 | 결과 |
|---|---|
| 품질 도구 | Python 85건 통과. 누락된 CI 파일을 참조하던 두 건 포함 |
| baseline | 37개 모듈 1,086건 통과 |
| stage | Quick 305건, Gate 552건, 아키텍처 13건 통과 |
| final | Full 2회 각각 1,086건 통과. 기준선과 테스트 ID·모듈·상태 일치. 실패·생략·누락 0건 |
| 추가 검사 | AM 계약 등 14건, 도메인 경계 10건, 나머지 도메인의 대표 표본 52건 통과 |
| report | 독립 FINAL 3회차 PASS 및 검증 대상 일치 확인 |

독립 검증 시 일부 격리 클래스 파일이 없어서 주관자가 별도 Gradle 캐시와 all.gradle로 9개 생성 프로젝트를 다시 컴파일했다. compile-complete.log의 82개 태스크가 성공했고 Java 744개에 대응하는 클래스 파일의 경로와 바이트코드 헤더를 모두 확인했다.

JaCoCo와 PIT는 도메인별 대표 클래스 하나씩 측정했다. 표본 라인은 327개 중 258개, 분기는 186개 중 148개를 실행했다. PIT 변이 총 189개 중 제거 136개, 생존 15개, 미실행 35개, 시간 초과 3개다. 생존은 HR 1개, Share 3개, CMS 11개이며 시간 초과는 CMS에서 발생했다. 등록 표본의 통과와 별도로 남은 테스트 보강 대상이다.

로컬 대시보드는 `aiworks/quiality/2026-12-16/hyper-waterfall/01-14-47_all/index.html`에 있다. 커밋 대상은 `local/devel`이다. 원격 푸시와 GitHub Actions 생성은 제외했다.
