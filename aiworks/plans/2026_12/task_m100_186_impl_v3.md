# 구현계획서 v3 — 변경 Java 세 파일의 포맷 정리·재검증 (#186)

- 작성일: 2026-12-05.
- Issue / 마일스톤 / 브랜치: [NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186) / `V1.0.0`(문서 `m100`) / `local/task186`.
- 상위 계약: [수행계획 v1](task_m100_186.md), [구현계획 v1](task_m100_186_impl.md), [구현계획 v2](task_m100_186_impl_v2.md).
- 승인 근거: [중단 결과보고 v2](../../report/2026_12/task_m100_186_report_v2.md) 이후 “이번에 변경한 Java 3개 파일만 포맷을 정리하고 검증 후 Batch 재개” 질문에 사용자 “승인”.

## 1. 승인된 변경

다음 세 파일의 Palantir 포맷과 줄바꿈만 정리한다. 메시지·상관 ID·필터 정책 등 로직은 바꾸지 않는다.

1. 공통 `AbstractDataFetcherExceptionResolver.java`.
2. 공통 `AbstractDataFetcherExceptionResolverTest.java`.
3. 관리자 `GraphQlDataFetcherExceptionResolverContractTest.java`.

정확한 전체 경로는 수행계획 v1 §5와 같다. 이번 v3 변경 문서와 중단 보고 v2도 허용 작업 문서로 기록한다.

## 2. 제한된 적용 방법

- 이미 생성된 `build/spotless-clean/spotlessJava/`의 포맷 결과를 원본과 대조한 뒤, 승인된 파일에만 적용한다.
- 관리자 포맷 산출물이 없으면 관리자 `spotlessJava`의 비교용 build 출력만 생성한다. 원본 전체에 적용하는 spotlessApply는 실행하지 않는다.
- 전역 Git 설정·Gradle·의존성·다른 소스 파일은 수정하지 않는다.
- 포맷 전후의 내용 차이는 줄바꿈·공백·인자/체인 배치뿐인지 확인한다. 승인된 로직의 변경이 필요하면 중단한다.

## 3. 재검증·진행 조건

1. 세 파일 적용 후 공통·관리자 정확 필터 테스트를 재실행한다. 관리자 minifyJS 제외는 유지한다.
2. 공통·관리자 compileJava 및 원래 계획의 두 모듈 spotlessJavaCheck를 재실행한다.
3. 실제 결과·종료 코드·JUnit XML·로그를 대조한다. 실패 시 추가 수리·재시도 없이 즉시 BLOCKED로 중단한다.
4. 통과하면 기존 Stage 3의 Graphify 갱신·범위 확인·보고·커밋, Stage 4 최종 정리를 진행한다.

소스 파일 목록·공개 계약·Stage 1~4 범위·120분/30파일/6커밋 예산은 유지한다. 예산 시작은 13:48:28(+09:00)이며 재개 시 초기화하지 않는다. Stage 1·2 커밋은 유지하고 미완료 Stage 3은 검증 통과 전 커밋하지 않는다.

최종 승인·merge·push·Issue 종료는 이 재개 승인에 포함되지 않는다.
