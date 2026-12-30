# #276 독립 검증

## 검증 1회차 · FINAL

- 원본 [#276](https://github.com/NowOne/now-msa/issues/276) 및 [ADR 0004](../../../docs/adr/now-msa/0004-now-msa-account-lifecycle.md)
- 대상 `local/task276`, 기준 `b530b9cabd4beb24648fc041824374a95c53ae43`, Full HIGH 대화형
- 독립 검증자 `/root/verify276`, 구현 미참여
- 검증 HEAD 377f7fcb78448363a97469f2f42d367f0a2c383b · 트리 109d962e4ce758fc44b86a0c461d0031d423fc64
- 판정 FAIL

### DEF-01 독립 시스템 계정의 로그인 회귀

공통 인증 서비스가 모든 기본·시스템 계정에 HR 원본 조회를 요구해 연결되지 않은 시스템 계정까지 USER_NOT_FOUND로 거부했다. 기존 HTTP 테스트의 기본 계정에는 HR 행이 있어 이 회귀를 발견하지 못했다. 대상 트리 일치와 diff 검사는 통과했다. 차단 결함을 확인한 뒤 나머지 독립 실행은 수정 후보에서 다시 확인하기로 했다.

## 검증 2회차 · FINAL

- 원본 [#276](https://github.com/NowOne/now-msa/issues/276), Full HIGH 대화형
- 기준 `b530b9cabd4beb24648fc041824374a95c53ae43`, 독립 검증자 `/root/verify276`, 구현 미참여
- 검증 HEAD ea6ec12fb00cb7cb651d3e02b8ab889c23a5fb11 · 트리 bc4528833d67acbf2cbb33a884d55ead70065b24
- 판정 PASS

| 조건 | 독립 검증에서 확인한 결과 |
| --- | --- |
| REQ-017 | 일반 등록과 타 회사의 예외 요청을 거부했다. 승인된 호출에서는 새 OID와 감사 이력을 기록하고 이전 OID의 권한·인증 연결·이력을 보존했다. 감사 저장 실패로 계정 변경 전체가 되돌아갔다. |
| REQ-018 | HR 전환과 원본 상태에 따른 거부를 확인했다. 명시적으로 HR과 연결되지 않은 기본·시스템 계정은 인증됐고 HR 연결 기본값인 계정에서 원본이 누락되면 거부됐다. |
| REQ-023 | 복직 시 별도 잠금이 그대로 남고 각 제한이 해제돼야 로그인할 수 있음을 확인했다. |

| 검사 | 결과 |
| --- | --- |
| 직접 테스트 | JDK 25, Gradle 9.1, 오프라인에서 `HrLoginAccessTest` 4건과 `SnsSignupTransactionTest` 10건을 `--rerun`으로 실행했다. 실패·생략 0건. 로그 `/private/tmp/now-msa-276-independent-gradle.hT5Vrs` |
| 최소·관리자 JAR | 독립 위치로 복사해 `scripts/check-hr-minimal-server.py`를 두 배포 구성에 각각 실행했다. 종료 0, 독립 인증과 총 접근 거부 10종 및 보호된 HR 조회 확인 |
| 반복 품질 검사 | 기준선과 두 회차의 491개 테스트 ID 및 결과가 모두 일치했다. ArchUnit 4건, 품질 표본 30건, Python 품질 도구 85건 통과 |
| 문서와 범위 | 문서 검사 오류 0건. 검증 전후 HEAD·트리·인덱스·작업 파일 일치. `git diff --check` 통과 |

DEF-01 해결을 확인했다. 소스의 HR 비연결 지정은 명시적인 계정 설정을 요구하며 웹 인증에서도 검증 OID와 회사로 일반 사용자를 구성한다. 독립 계정의 권한 없는 조회가 차단됐다. 기존 세션의 종료 검증은 #277에서 진행하며 운영 DB에는 열을 추가하지 않았다.
