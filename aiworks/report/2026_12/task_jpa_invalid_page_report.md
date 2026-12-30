# JPA 목록 조회의 잘못된 페이지 입력 처리

2026-12-12 · Light · MEDIUM · 기준 `8515a4b54`

JPA 페이징 요청의 offset/limit 쌍이 불완전하면 page와 size에서 시작 위치를 계산한다. 이 경로에서 음수 page는 0으로, 0 이하 size는 JPA 기본 크기 10으로 보정한다. 유효한 offset/limit 쌍은 계속 우선 적용한다.

## 검증

H2에서 needPage=true, offset=0, limit 생략 조건으로 재현했다. 수정 전에는 아래 세 입력 모두 list()가 null인 Pageable의 getPageSize()를 호출해 실패했다. 수정 후에는 list()와 listWithPage()의 정렬된 결과, 페이지 번호, 크기와 전체 건수를 검증했다.

| 입력 page / size | 적용 page / size | 일치하는 행이 5개인 경우 |
|---|---|---|
| 0 / 0 | 0 / 10 | 5건 |
| -1 / 2 | 0 / 2 | 처음 2건 |
| 1 / -1 | 1 / 10 | 빈 목록, 전체 건수 5 |

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data-jpa:spotlessCheck :now-cm:now-cm-data-jpa:test --rerun
```

JPA 모듈 테스트 127건과 포맷 검사가 통과했다.
