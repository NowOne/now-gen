# 로컬 LIKE 검색의 정방향 패턴 탐색 정리

2026-12-12 · Light · LOW · 기준 `aec42f049`

`SearchUtil`에서 접두 패턴의 첫 조각을 확인한 뒤 그 길이부터 `matchesPartsInOrder`로 나머지 조각을 찾는다. 포함 패턴은 같은 메서드를 위치 0부터 사용한다. 각 조각은 앞 조각이 끝난 위치부터 탐색한다.

| 값 | 패턴 | 기존 및 변경 후 결과 |
| --- | --- | --- |
| `xabcd` | `ab%cd%` | 불일치 |
| `xabcdz` | `ab%cd` | 일치 |
| `abc` | `ab%bc%` | 불일치 |
| 빈 문자열 | `%%%` | 일치 |

변경 전 `SearchUtilTest`에서 추가한 회귀 테스트 2건이 통과했다. 변경 후 아래 명령으로 데이터 모듈 테스트 99건의 통과와 포맷 검사 성공을 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```
