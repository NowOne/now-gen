---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_204_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# 수행계획서 v2 — GitHub #204: 요청 바인딩 범위 보완

## 1. 작업 기준

- [GitHub #204](https://github.com/NowOne/now-msa/issues/204) · `m2` (V1.0.0) · `local/task204` · `HIGH` · 기준 `d12e603678d10470818a8e49a21a48ace1f2a1a3`.
- [수행계획서 v1](task_m2_204.md)을 기준으로 **Stage 1의 요청 바인딩 파일과 계획 문서만 추가**한다. 별도로 명시한 변경 외 수락 조건, Stage 2~4, 검증·예산·금지 동작은 모두 유지한다. 위 Stage 범위는 재승인 요청이며 승인 원본을 대체하지 않는다.

## 2. 변경 근거

Stage 1 v2의 응답 국소 매핑 이후 기존 응답 생성 예외는 재현되지 않았다. 그러나 정상 왕복에서 저장소가 받은 `DataParam`의 `type`은 일치하고 데이터 맵은 비었다. 두 누락 입력 테스트는 통과했다. 기존 JSON 속성명 `dataMap`과 생성자 인자 `map` 간의 이름 불일치가 가장 유력하며, 수정 후 검증해야 한다. 근거는 [중단 보고서](../../report/2026_12/task_m2_204_report.md)에 있다.

## 3. 변경 범위와 수락 조건

- 요청의 값 바인딩을 `DataParam` 자체에서 명시해 기존 `CmmDTO.Request<DataParam>` 서버 계약과 저장소 SPI를 유지한다. 응답에는 구현계획서 v2의 REST 클라이언트 국소 매핑을 유지한다.
- 실제 송신 JSON, Jackson이 바인딩한 값, 저장소 수신 값, 클라이언트 최종 응답 값을 각각 확인한다. 누락 입력의 무위임 조건을 유지한다.
- `GeneralDTO`, 운영 Jackson 설정, 공개 JSON 구조, 배포·인가 설정 및 의존성 버전을 바꾸지 않는다. 세부 변경은 [구현계획서 v3](task_m2_204_impl_v3.md)을 따른다.

## 4. Stage 적용과 승인

Stage 1은 현재 `BLOCKED`이며 v2 수행계획 및 v3 구현계획에 대한 명시 승인 전에는 재개하지 않는다. 통과하면 Stage 1을 로컬 커밋하고 기존 Stage 2~4를 순서대로 실행한다. 기준점 갱신은 다시 하지 않는다. 자동 진행 전제와 강제 중단 조건은 v1과 같다. 최종 결과 승인, 통합·push·이슈 종료는 별도 승인 대상이다.

## §5 허용 파일 목록

[수행계획서 v1 §5](task_m2_204.md)의 허용 파일 전부에 다음 경로만 더한다. 기존 범위 예산인 30개 파일과 6개 로컬 커밋의 상한은 유지한다.

| 추가 허용 파일 | 목적 |
|---|---|
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/DataParam.java` | Stage 1의 기존 요청 생성자 바인딩 명시만 |
| `aiworks/plans/2026_12/task_m2_204_v2.md` | 이 수행계획 변경 근거 |
| `aiworks/plans/2026_12/task_m2_204_impl_v2.md` | 이전에 승인한 재개 계획 보존 |
| `aiworks/plans/2026_12/task_m2_204_impl_v3.md` | Stage 1 양방향 계약 재개 근거 |
