# #129 최종 결과보고서 — UI25D Stage 3

[GitHub #129](https://github.com/NowOne/now-msa/issues/129) · `V1.0.0`(`m100`) · `local/task129` · 2026-11-30. `/page/ui25d-test?runtime=stage3`에서 사물과 Hotspot의 순차 Action으로 기존 nowJS 회사 정보 화면을 열 수 있다. 작업 1~4단계를 완료했으며 최종 보고 승인을 대기한다.

## 수락 기준

| 기준 | 결과 |
| --- | --- |
| 입력과 업무 화면 | 사물과 Hotspot이 등록 조회 후 회사 정보 모달을 연다. 마우스 드래그 및 모달 배경의 클릭을 실제 Chrome에서 차단했고 닫을 때 Canvas 영역으로 포커스가 복귀했다. 멀티터치 취소는 Node에서 검증했다. |
| 실행과 전환 | 중복 입력 무시, 필수 대상 제거 시 취소, 채널 교체, `wait:false` 작업 수명, 비동기 이벤트 예산을 Node에서 확인했다. Commit 전 실패·취소·중복과 Commit 후 해제 오류를 구분했고, 실제 Chrome에서 Scene 전환을 검증했다. |
| 등록 조회·CSP | 서버는 기존 관리자 인가와 등록된 읽기 전용 조회·파라미터만 허용한다. 오류 및 변경 메서드는 거부했다. 엄격한 CSP에서 기존 회사 정보 값이 렌더링되고 편집 버튼은 표시되지 않았다. 일반 관리자 진입에서의 해석 번들 비적용도 확인했다. |

## 작업 단계 및 검증

| 단계 | 결과 | 커밋 |
| --- | --- | --- |
| [1. 입력·Hotspot·Scene 공급](../../working/2026_11/task_m100_129_stage1.md) | Stage 3 진입, 포인터 제스처 구분, Hotspot 및 샘플 Scene | `df3949ff5` |
| [2. Action·Scope·Scene 전환](../../working/2026_11/task_m100_129_stage2.md) | 순차 실행·취소, 대상 채널·이벤트 예산, Commit 전후 전환 결과 | `e4e090015` |
| [3. ContentWindow·등록 조회](../../working/2026_11/task_m100_129_stage3.md) | 회사 정보 모달, 포커스 복귀, 역할과 조회 파라미터 거부 사례 | `daa4aec31` |
| [4. CSP 호환·브라우저 통합](../../working/2026_11/task_m100_129_stage4.md) | 화면별 기존 해석 번들 적용, 인증 Chrome UI25D Stage 0~3 통과 | `6c094ca37` |

Node 26건, 대상 JUnit 10건, JDK 25 오프라인 관리자 `bootJar`, Graphify 갱신 및 승인 파일 범위 검사가 통과했다. 인증 Chrome Headless 158의 Stage 0~3 스모크는 같은 로컬 H2 패키지 및 `script-src 'self'; object-src 'none'`으로 각각 종료 코드 0을 확인했다. Stage 3의 미처리 예외·보안 오류는 0건이었다. 로그는 `.scratch/ui25d/129/`에 있다.

작업 4단계에서는 Edge 환경 부재 및 로컬 CSP 누락으로 두 차례 중단됐고, 재검증에서 기존 회사 정보 화면의 Handlebars 오류를 확인했다. [Edge 제외 v2](../../plans/2026_11/task_m100_129_impl_v2.md)와 [CSP 호환 v3](../../plans/2026_11/task_m100_129_impl_v3.md)의 범위 승인에 따라 해결했다. Edge는 승인된 제외다. Safari, 실제 모바일 및 운영 환경은 미검증이다.

## 승인

작업 1~4단계는 [수행계획서 v1](../../plans/2026_11/task_m100_129.md)의 사전 일괄 승인으로 자동 승인했다. 작업 4단계의 두 변경 승인과 로컬 CSP 재검증 승인은 별도이며 단계 직접 승인은 없었다. **최종 결과보고서 승인, 통합 및 Issue 종료는 각각 별도다.**
