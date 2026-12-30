# #131 작업 2단계 완료 — Plugin 등록과 지원 Schema

[GitHub #131](https://github.com/NowOne/now-msa/issues/131) · `m100` · `local/task131` · [구현계획서 v1](../../plans/2026_11/task_m100_131_impl.md). 신뢰된 배포 코드만 등록할 수 있는 Plugin Registry와 선언형 지원 Schema를 추가하고, 최종 검증이 통과한 경우에만 factory를 호출하도록 했다.

| 변경 파일 | 내용 |
| --- | --- |
| `base/ui25d/core/cm.plugin.registry.js` | `CmPluginRegistry` 신규. 등록 마감, 중복·미등록 거부, 지원 종류 제한(renderer/canvas/WORLD/single), 선언형 Schema 검증, factory 비노출 메타데이터, 검증 통과 후에만 factory 호출 |
| `base/ui25d/core/cm.registry.js` | 공통 `CmRegistry`에 `has` 조회 추가 |
| `src/test/js/ui25d-stage5.test.cjs` | Plugin 등록·거부·Schema 테스트 5건 추가(총 13건) |

## 검증

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~5 | 43건 통과, 실패 0. 기준선 30건 대비 13건 추가, 회귀 실패 0. `stage2-node.log`, `stage2-node-regression.log` |
| Chrome Stage 0·1 (변경한 공통 Registry 재확인) | 종료 0. `chrome-stage2.log` |
| 관리자 `bootJar` | 변경 없음. 1단계 산출물을 그대로 사용 |

## 결정과 제외

- Schema는 타입·필수·열거·범위·nullable만 선언한다. 중첩 스키마와 Plugin 추가 종류는 이번 범위에서 제외했다.
- 메타데이터 조회는 factory를 반환하지 않는다. 실제 생성은 `create`로만 하며 Schema 검증이 먼저 수행된다.
- 실제 렌더링 연결과 Stage 5 샘플 화면은 작업 3단계에서 다룬다.
