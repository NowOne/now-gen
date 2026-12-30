# 품질 검사 결과 찾기

먼저 한국 시간 기준 날짜 폴더를 열고 검사 종류를 선택한다. 실행 폴더는 시작 시각과 검사 범위로 구분한다. 예를 들어 `2026-12-15/improve-quality/23-37-38_now-hr/review.md`는 12월 15일 밤 11시 37분 38초에 시작한 HR 분석의 검토 목록이다.

| 날짜 아래 폴더 | 먼저 열 파일 | 확인할 내용 |
|---|---|---|
| `improve-quality/HH-MM-SS_범위/` | `review.md` | 전체 소스 검토 목록과 간접 검증 후보. `inventory.json`에 메서드 및 전후 차이가 있다. |
| `gate/HH-MM-SS_범위_검사/` | `summary.json` | Quick·Gate·Full 판정, 명령과 모듈. 실패한 태스크는 `gradle.log`에서 확인한다. |
| `observation/HH-MM-SS_범위/` | `summary.md` | 반복 실행과 계측 요약. 원본은 `evidence.json`이다. |
| `hyper-waterfall/HH-MM-SS_범위/` | `index.html` | 기준선부터 최종 판정까지의 검사 이력과 원본 링크 |
| `dashboard/` | `index.html` 또는 `history.html` | 검증 JSON으로 직접 만든 이력 |

- 전체 도메인은 `all`, 단일 도메인은 `now-hr`처럼 표시한다. 같은 초에 같은 범위로 다시 시작하면 `_002`부터 순번을 붙인다.
- Hyper-Waterfall은 자정이 지나도 기준선 시작 날짜 아래에 모은다. `session.json`에서 기준 커밋과 도메인을 확인한다. 각 단계의 하위 폴더에는 실제 실행 날짜와 단계명이 표시된다.
- `$improve-quality`에서 전후 비교를 요청하면 최초 분석 폴더의 경로를 알려 준다. 이전 형식의 실행 ID도 이전 결과를 옮긴 환경에서 사용할 수 있다.

이 폴더의 날짜별 결과는 로컬에 보관하며 Git에서 제외한다. Gradle의 `clean`을 실행해도 남는다. 다른 환경으로 옮길 때는 HTML과 원본의 상대 위치를 유지한다. [실행 매뉴얼](../../docs/now-gen/tools.md#quality)에서 명령과 재검증 절차를 확인한다.
