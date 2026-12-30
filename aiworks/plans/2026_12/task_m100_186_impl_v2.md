# 구현계획서 v2 — 관리자 검증의 UI 생성 작업 제외 (#186)

- 작성일: 2026-12-05.
- Issue / 마일스톤 / 브랜치: [NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186) / `V1.0.0`(문서 `m100`) / `local/task186`.
- 원본 계획: [수행계획 v1](task_m100_186.md), [구현계획 v1](task_m100_186_impl.md).
- 변경 근거: [중단 결과보고 v1](../../report/2026_12/task_m100_186_report.md)의 minifyJS 제외·dry-run 재확인 제안에 사용자 “승인”.
- 승인 상태: 본 문서의 변경은 위 승인한 단일 검증 명령 변경을 기록한 것이다. 새 공개 정책·소스 파일·의존성 변경은 제안하지 않는다.

## 1. 유지되는 계약

구현계획 v1 §1~4의 메시지·상관 ID·확장 필드·단위/관리자 계약 테스트 설계, §5의 Stage 1~4·쓰기 소유권·예산, §6의 실패 중단·최종 승인 원칙은 그대로 유지한다. 기존 세 Java 파일 외 소스 수정은 허용하지 않는다.

v2 변경 기록인 이 문서를 허용 문서 목록에 추가한다. 중단 당시 소스·실제 테스트·커밋은 없었고 같은 Stage 1에서 재개한다. 기존 120분 실행 예산은 13:48:28(+09:00)부터 연속 계산하며 임의 초기화하지 않는다.

## 2. 승인된 명령 변경

관리자 정확 필터 테스트 및 사전 dry-run에만 다음 제외 인자를 추가한다.

```powershell
./gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" -x :now-cm:now-cm-webui:minifyJS --dry-run
./gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" -x :now-cm:now-cm-webui:minifyJS
```

1. 수정된 dry-run을 먼저 실행해 minifyJS와 하위 minifyJsBase/minifyJsInfos/minifyJsLocales/minifyJsUI가 실행 그래프에서 모두 제외되는지 확인한다.
2. 다른 소스 생성·UI 실행·운영 연동이 남아 있으면 실제 테스트·수정 전에 다시 BLOCKED로 중단한다.
3. 안전한 그래프를 확인한 경우에만 기존 Stage 1 구현·단위 검증을 재개한다. Stage 2도 같은 제외 인자로 실행한다.
4. Gradle 파일·UI 파일은 수정하지 않는다. UI 압축·배포 패키징 검증은 계속 범위 밖이다.
5. 공통 정확 필터 테스트·compileJava·spotlessJavaCheck·Graphify 명령은 변경하지 않는다. 이 외 검증 우회나 실패 무시는 승인되지 않았다.

## 3. 승인·상태 추적

- 수행계획 v1 D1~D4 및 Batch Stage 1~4: 기존 승인 유지.
- 구현계획 v1의 소스·테스트·단계별 커밋: 기존 승인 유지.
- 관리자 minifyJS 제외와 사전 dry-run 재확인: 최신 사용자 “승인”으로 승인.
- 현재 BLOCKED 사유는 위 명령 변경 승인으로 해제한다. 새 dry-run에서 안전 조건을 충족하지 못하면 즉시 다시 BLOCKED로 기록한다.
- 최종 보고서 승인·merge·push·Issue 종료: 여전히 별도 승인 대상.
