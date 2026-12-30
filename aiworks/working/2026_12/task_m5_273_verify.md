# #273 독립 검증

## 검증 1회차 · FINAL

- 대상은 [#273](https://github.com/NowOne/now-msa/issues/273)의 HR 포함 최소 서버, 기본 계정 로그인 및 보호된 조회다. `local/task273`, 기준 `88f897a842d13a21f00d0d944473403e2f014890`.
- 구현에 참여하지 않은 `verify273`이 두 JAR를 실행했다. 기본 계정 로그인, 권한이 있는 HR GraphQL 조회, 여섯 가지 거부 조건을 확인했다.
- 배포 가이드의 빌드 명령이 WebUI 번들 생성을 생략했다. 두 JAR를 직접 열어 화면이 요구하는 네 번들의 누락을 확인했다. 추가 HTTP 검사가 최소 JAR에서 `nowjs.base.min.js` 요청의 404를 재현했다.
- 검증 HEAD 3a878c17449d3d725e3eb3389cf2e4657e552914 · 트리 8bb4b3d5e294c38830b389d3f4b6ebbcdbbe2bc9
- 판정 FAIL

## 검증 2회차 · FINAL

### 대상과 독립성

- [#273](https://github.com/NowOne/now-msa/issues/273)과 [수행계획](../../plans/2026_12/task_m5_273.md)을 기준으로 검증했다. Standard · MEDIUM · 대화형.
- 2026-12-16 KST, Windows 11 amd64 · Temurin JDK 25.0.1+8 · Gradle 9.1.0, 작업 브랜치 `local/task273`, 기준 `88f897a842d13a21f00d0d944473403e2f014890`. 구현에 참여하지 않은 `verify273`이 범위와 실행 결과를 검증했다.
- 시작과 종료에 HEAD·트리, 인덱스, 작업 파일의 일치를 확인했다. 1회차 이후 README와 회귀 스크립트가 바뀌었다.

### 실행 결과

| 조건 | 방법과 결과 |
| --- | --- |
| 최소 런타임 | 두 JAR의 의존성·설정을 열어 확인했다. 최소는 HR 라이브러리 11개와 CMS 0개, 전체 관리자는 HR 11개와 CMS 9개다. 최소 JAR에서 선택 설정·초기 데이터와 알려진 AI·Redis·외부 브로커 클라이언트가 빠졌다. |
| 로그인·조회 | 두 JAR에서 [HTTP 검증](../../../scripts/check-hr-minimal-server.py)이 각각 종료 0이다. 기존 기본 관리자에 임시 비밀번호를 설정했고 인증 후 보호된 HR GraphQL 조회가 데이터를 반환했다. |
| 접근 거부 | 비로그인, 권한 없음, 잘못된 비밀번호, 잠금, 비활성, HR 사용자 조회 실패에서 데이터가 반환되지 않았다. |
| 화면 자산 | 배포 명령에 번들 생성이 포함된다. 두 JAR에서 로그인 스크립트 2개와 관리자 번들 4개가 HTTP 200으로 제공됐다. |
| 기존 관리자 회귀 | 기준선과 후보의 201건 시험 식별자·상태가 일치한다. 각 200건 통과, 실패 0건, 동일한 `A2uiBrowserTest` 1건 건너뜀. 독립 모듈 테스트는 23:50:17부터 23:51:31까지 실행했다. `compileJava`, `spotlessJava`, `spotlessJavaCheck`도 다시 실행하여 모두 종료 0을 확인했다. |
| 품질 및 문서 | 단계 검사 117·229·2건, 최종 qualityFull 두 번 각 277건, ArchUnit 2건, 품질 측정 20건, Python 품질 테스트 85건이 통과했다. `git diff --check`와 문서 계약 검사 모두 오류 0건. |

- 배포 검증 대상 SHA-256은 최소 JAR `79038016a5e1f39e551ab6e8ad533712e19a688cf2bd7896e141ccab2e8f6ada`, 전체 JAR `a53ee7264a3b6afb2200dd316a1895c61ee91912c5b2f1473b24683fc5fd06da`다.
- 검증 대상은 기존 HR 연결 기본 계정의 로그인이다. 사람 없는 시스템 계정과 사설 저장소 소비 프로젝트 실증은 별도 항목이다. 브라우저 자산은 HTTP로 검사했다.

- 검증 HEAD 6b548c353aae824f42353712bbef90087483b70e · 트리 e670485afc366047a3bc59f61ebaee93e988ad17
- 판정 PASS
