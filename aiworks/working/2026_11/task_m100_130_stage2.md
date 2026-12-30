# #130 작업 2단계 완료 — 콘텐츠 표현과 Scene 생명주기

[GitHub #130](https://github.com/NowOne/now-msa/issues/130) · `m100` · `local/task130`. Scene Commit 뒤에만 Board·Shelf·Bubble 표시와 Source 구독을 시작한다. WORLD는 기존 바닥 접점 순서를, Bubble은 최종 카메라 행렬과 Canvas/DOM 배치 좌표를 사용한다.

- 관리자 전용 고정 콘텐츠 조회에 `no-store`를 적용했다. 같은 Scene의 진행 중 요청만 합치고, 다른 Scene에는 응답이나 요청을 공유하지 않는다. 마지막 해제·Scene 종료가 요청과 구독을 취소한다.
- 승인 범위 밖 `dist` 5개 변경을 발견한 뒤, 작업지시자의 승인으로 원래 작업 트리에 보존하고 별도 작업 트리에서 작업 2단계만 재검증했다.

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~4 | 30건, 실패 0, 종료 0. 취소·늦은 완료·권한 거부·좌표 변환 포함. |
| 오프라인 관리자 `bootJar` + `Ui25dApiControllerTest` | 13건, 실패 0, 종료 0. 관리자·일반 역할, 잘못된 ref·입력·메서드 검증. |
| `git diff --check`, 허용 파일 대조, Graphify 갱신 | 종료 0. Graphify 기존 추출 경고, HTML 미생성. |
| Stage 4 실브라우저 통합 | 미실행. 작업 3단계에서 실행. |

적용 Skill: `tdd`, `codebase-design`, `java-coding-standards`, `graphify`. 로그: `.scratch/ui25d/130/stage2-isolated-*.log`. 롤백 단위는 이 단계의 커밋이다.
