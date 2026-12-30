# #129 작업 3단계 완료 — nowJS ContentWindow와 등록 조회

[GitHub #129](https://github.com/NowOne/now-msa/issues/129) · `m100` · `local/task129` · 2026-11-30. [수행계획 v1](../../plans/2026_11/task_m100_129.md) §4·§5의 Batch 범위.

- 사물과 Hotspot이 순차 Action으로 등록된 REST 조회를 수행하고 기존 `/adm/corp-company-view`를 동일 출처 모달로 연다. UI25D와 분리된 nowJS 모듈이 모달의 수명과 포커스를 관리한다.
- 서버는 기존 `/adm/**` 인가와 호출 시 `ADMIN` 역할을 적용하고, 읽기 전용 ref 하나 및 등록된 샘플 ID만 허용한다. 미등록 ref, 잘못된 파라미터, 권한 없는 요청과 변경 메서드를 각각 검증했다.
- 격리된 로컬 H2 관리자 계정과 루프백 Chrome CDP로 기존 회사 정보 화면 로딩, 사물·Hotspot의 응답, 드래그·모달 중 배경 입력 차단, Escape·닫기 클릭, 포커스 복귀, Scene 전환을 확인했다. 해당 실행에서 미처리 예외와 보안 오류는 0건이었다.

| 검증 | 결과 |
| --- | --- |
| `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage{1,2,3}.test.cjs` | 종료 0, 26건, 실패 0. 기준선은 19건. |
| JDK 25 오프라인 관리자 `bootJar` 및 `Ui25dApiControllerTest` | 종료 0, 10건, 실패 0. 기준선은 7건. |
| `node now-cm/now-cm-webui/src/test/js/ui25d-stage3-smoke.cjs` | 로컬 Chrome 종료 0. |
| 파일 제한 Palantir 포맷·`git diff --check`·계획서 §5 대조 | 통과. |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 종료 0; 기존 추출 경고, HTML 미생성. |
| Chrome Stage 0~2 및 Edge | 이 단계에서는 미실행. 작업 4단계의 검증 항목. |

Skill: `tdd`, `java-coding-standards`, `browser`(로컬 루프백 브라우저 검증 범위 확인; 실제 실행은 CDP 스모크). 로그는 `.scratch/ui25d/129/`에 보관한다. 이 단계의 커밋이 롤백 단위다.
