# #128 작업 3단계 완료 — WORLD Depth·피킹·제거

- [Issue #128](https://github.com/NowOne/now-msa/issues/128), `m100`, `local/task128`, 2026-11-30.
- 바닥 접점과 최초 등록 순번을 Phaser Layer의 표시 순위로 반영한다. 높이만 바뀌면 위치를 다시 그리되 depth 순위는 바꾸지 않는다. 물체 선택은 실제 Phaser 입력의 표시 순서를 사용한다.
- Scene에서 제거된 객체는 활성 목록·표시·입력에서 빠지고, 이전 이동 토큰이나 늦은 Transform·Animation 호출을 받아도 상태를 변경하지 않는다.

| 검증 | 결과 |
| --- | --- |
| JDK 25 오프라인 `bootJar`, JS 구문, Node Stage 1·2 | 종료 코드 0, Node 19건(실패 0) |
| Chrome 실제 Canvas와 포인터 | 최초 동률 `walker`, 앞 `walker`, 뒤 `stage-marker`, 동률 복귀 `walker`, 높이만 변경 `walker`. 각 조건에서 실제 픽셀·등록 순위 확인 |
| 제거·Scene 종료 | 제거한 뒤 동일 위치에서 남은 `stage-marker` 선택. 제거·Scene 종료 후 뒤늦은 이동·애니메이션 호출에도 기존 상태 유지, Canvas 해제 |

증거: `.scratch/ui25d/128/gradle-stage3.txt`, `node-stage3.txt`, `chrome-stage3-final.txt`.
