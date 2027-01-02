# [#58 · 메타데이터로 XLSX·CSV 양식과 검증 결과 제공하기](https://github.com/NowOne/now-gen/issues/58)

2027-01-02 · [REQ-077](../../../docs/requirements/coverage.md#req-077) · local/task58 작업 트리

공통 코드 양식과 XLSX·CSV·TSV 왕복에서 긴 정수와 앞자리 0을 보존한다. 필드 허용 목록과 배치 권한을 검사하고 오류 위치를 보고한다. 사전 검증과 오류 입력은 저장하지 않는다.

## 검증

OpenJDK 25에서 now-share-application 전체 시험을 실행했다. H2에서 9007199254740993과 줄바꿈이 포함된 값을 재조회하고, 허용하지 않은 회사 열과 무권한 내보내기를 거절했다. 복수 시트의 열 매핑, 오류 보고서와 실행 시 권한 회수를 확인했다.

검사 대상은 ShareCodeConcurrentOrderTest이다.

## 적용 범위

서버 서비스 기준으로 파일당 100행, 2 MiB, XLSX 10시트까지 허용한다. 비동기 실행기는 현재 인증과 회사 컨텍스트를 복원해야 한다. 외부 스프레드시트 앱과 Native Image는 시험하지 않았다.
