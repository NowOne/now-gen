# [#261](https://github.com/NowOne/now-msa/issues/261) DBML·JPA·GraphQL 계약과 저장 후 재조회 검증

[직접 부여 어댑터](../../../now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmPermSubjectJPAdapterRepository.java)가 등록 시 두 시각과 부분 수정 시 입력한 경계를 저장한다. 누락한 등록 값은 #45의 0과 4102441199000, 수정 시 생략한 값은 기존 경계다. 역전은 변경 전에 거절한다. 과거 null 행과 정책·스키마를 유지했다. [검증 상세](../../working/2026_12/task_m4_261_stage3.md)에서 공개 범위와 Graphify 갱신을 확인할 수 있다.

## 검증과 승인

[계획](../../plans/2026_12/task_m4_261.md) → [독립 검증 FINAL 1차 PASS](../../working/2026_12/task_m4_261_verify.md) → 결과 기록

- local/task261 · 마일스톤 4 · 구현 f588f58b7d89c520c42c6154498cfe046228ec96
- :now-am:now-am-persistence-jpa:test --tests com.nowone.am.persistence.jpa.DirectGrantContractTest :now-am:now-am-persistence-jpa:spotlessCheck 및 python -B -m unittest discover -s scripts/quality -p test_grant_contract.py. 최초 시작값 null 실패 후 H2 재조회와 실제 산정 CTE 경계가 통과했다. Python 2건과 컴파일, Spotless 통과. Graphify 52,578노드 갱신, SQL 파서 부재로 SQL은 원문과 H2에서 검증했다.
- 영속성 매핑 변경과 그래프 갱신 결과는 위 기록을 따른다.
- 작업지시자가 2026-12-15 대화에서 #258~267 전체 진행과 최종 결과를 승인했다. 검증과 승인은 별도로 기록한다.
