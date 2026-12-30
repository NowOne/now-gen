# 문자열 템플릿 치환 로직 통합

2026-12-12 · Light · LOW · 기준 `02b5b2c7e`

StringVarUtil.replace의 공개 오버로드 네 개를 유지하고 기본 구분자 `${…}`와 사용자 지정 구분자의 치환을 다섯 인자 오버로드에 모았다. 이 메서드가 null 템플릿 처리, 빈 맵 대체, 엄격 모드 설정과 실제 치환을 담당한다.

기존 StringVarUtilTest 34건이 변경 전후 모두 통과했다. 기본값, 이스케이프, 미정의 변수, 등록된 값의 재귀 치환과 순환 참조 예외를 기본 구분자와 사용자 지정 구분자로 검증했다. 최종 실행에서 이 34건을 포함한 데이터 모듈 테스트 97건, 포맷 검사, now-cm-gen 소비 코드 컴파일이 통과했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:spotlessCheck :now-cm:now-cm-data:test --rerun :now-cm:now-cm-gen:compileJava
```
