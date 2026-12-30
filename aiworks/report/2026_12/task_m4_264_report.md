# [#264](https://github.com/NowOne/now-msa/issues/264) AI Benchmark 표준 과제 10개와 독립 채점 기준 설계

[표준 과제](../../../scripts/quality/benchmark.json) 10건에 허용 경로, 회귀 입력과 실패 조건을 고정했다. [채점표](../../../docs/manual/quality/benchmark.md)에서 100점과 중대 위반을 분리했다. 정의 파일이 없을 때 실패한 검사가 등록 후 통과했다.

## 검증과 승인

[계획](../../plans/2026_12/task_m4_264.md) → [독립 검증 FINAL 1차 PASS](../../working/2026_12/task_m4_264_verify.md) → 결과 기록

- local/task264 · 마일스톤 4 · 구현 6268e83b648af6298359f4495b3809fb4330f0f0
- python -B -m unittest discover -s scripts/quality -p test_benchmark_spec.py. Python 1건 통과, 9개 기준 소스의 실재와 평가·정답 이력 참조 부재, 합성 재개 입력 및 배점 합계를 확인했다. 실제 실행은 #265에서 다룬다.
- 업무 코드 구조 변경이 없어 Graphify 갱신은 생략했다.
- 작업지시자가 2026-12-15 대화에서 #258~267 전체 진행과 최종 결과를 승인했다. 검증과 승인은 별도로 기록한다.
