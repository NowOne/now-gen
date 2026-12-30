# 최종 결과보고서 — 관계 배치 비용·상한 검증 (#198)

> **검증 완료 / 최종 승인 대기.** 소스 구현·테스트48/48·관련 build·독립 검토·Graphify를 완료했다. 운영 검증·통합·Issue 종료를 완료했다고 주장하지 않는다.

## 1. 식별·승인

- [github:NowOne/now-msa#198](https://github.com/NowOne/now-msa/issues/198), 상위 #194, `V1.0.0`·문서 `m100`, `local/task198`.
- 기준 `555052a056cce4b3851274fa39460051eb02180e`, Worktree `D:/now_works/wt/task198/now-msa`.
- 사용자 “수행계획 v1을 batch 모드로 승인” 및 **“구현계획 v1을 batch 모드로 승인”** 확인.
- 자동 승인 대상 Stage1·2·3은 각 검증·범위·보고·로컬 커밋 확인을 조건으로 사전 일괄 승인 처리한다. 개별 구현 Stage 직접 승인은0개다.
- 실제 실행 시작21:35:54+09:00, 예산120분·30파일·6커밋 유지.
- Skill: Hyper-Waterfall·Skill Router(상태/범위), Verification Planning(반환·비용 증거), Java Coding Standards(작성·검토).

## 2. 구현 결과

### GC-03

- helper 호출의 부모 Set은5,000개까지이며 초과는 조회 없이 실패한다.
- 자식은 구독당 합계50,000행까지, 기존 청크500개 유지·최대 동시조회2·prefetch1이다.
- 각 list에 isAllfalse/needPagetrue/offset0/limit50,001을 전달해 초과를 감지한다. 상한 이내는 전량 반환, 초과는 DATA_VALIDATE_ERROR로 실패하고 부분 맵을 반환하지 않는다.
- Mono.defer에서 예산을 새로 만들므로 재구독이 이전 합계에 영향받지 않는다.
- 호출 시 부모·상태·CmRequestContext 캡처와 worker ScopedValue 재바인딩·GraphQLContext 읽기 전용은 유지한다.

### GC-04

- mergeResults의 사용하지 않는 private context/status 인자를 제거했다.
- 실제로 저장하지 않는 소비 마커 설명을 없애고 현재 상태 스냅샷·읽기 전용·helper 단위 한도로 주석을 맞췄다.

공개 helper API·3개 HR 호출부·SDL·DTO/JPA·의존성·운영 설정은 변경하지 않았다. 소스 변경은 승인3Java뿐이다.

## 3. 실제 비용 증거

| 사례 | 부모 | 반환 자식 | 조회 수 | 최대 동시성 |
| --- | ---: | ---: | ---: | ---: |
| 경계 | 499 | 4,990 | 1 | 동시성 수치 주장 없음 |
| 경계 | 500 | 5,000 | 1 | 동시성 수치 주장 없음 |
| 경계 | 501 | 5,010 | 2 | 동시성 수치 주장 없음 |
| 지원 최대 사례 | 5,000 | 50,000 | 10 | 2 |

- 최대 사례는 별도 가상 자식 객체50,000개를 생성·반환했다. latch로 첫2개 서비스 호출이 동시에 진행 중임을 확인했다.
- heap-used 관찰: **25,200,736 → 31,492,192 bytes**. 두 시점 관찰일 뿐 peak/byte 상한이나 순수 추가 비용을 뜻하지 않는다.
- 부모5,001 조회0·자식50,000 허용·단일/합계50,001 초과 거부·재구독 독립은 Stage1 테스트로 검증했다.
- 상세 근거 [Stage2 보고](../../working/2026_12/task_m100_198_stage2.md), `.scratch/workflow/task198-stage2-cost-stdout.log` 및 실제 XML.

## 4. 객관적 검증·이력

| 단계 | 결과 | 커밋·보고 |
| --- | --- | --- |
| 기준선 | 공통35+HR4=39/39 | task198-baseline-* |
| Stage1 | 공통40/40·포맷0, helper16/16 | `ed6b161b2`, [보고](../../working/2026_12/task_m100_198_stage1.md) |
| Stage2 | 공통44+HR4=48/48·포맷0·비용 계측 | `dd53503b7`, [보고](../../working/2026_12/task_m100_198_stage2.md) |
| Stage3 | 관련2모듈build0·실제XML48/48·독립 차단지적0·Graphify0 | [완료보고](../../working/2026_12/task_m100_198_stage3.md), 본 보고와 동일 커밋 |

- 최종 build는37 tasks 중6 executed·31 UP-TO-DATE. 입력이 변경되지 않은 검증 근거는 재사용했다.
- 실패·오류·건너뜀0. 모든 실제 명령·dry-run·XML 경로는 단계 보고서에 기록했다.
- 전체 루트 test/build·GenTest·운영 DB/HTTP·DDL·Issue 조작·merge/push는 실행하지 않았다.

## 5. 적용 범위·미검증

- **한도는 helper1회/구독1회 기준**이며 GraphQL 요청의 모든 별칭·상태 그룹·관계·동시 요청을 합한 전역 예산은 아니다.
- 현재 페이지 계약을 지키는 서비스의 반환 건수 제한이다. 한도를 무시하는 임의 서비스·SQL 물리 읽기량·Slice 추가1행·행별 LOB/문자열·payload 바이트를 보장하지 않는다.
- blocking query는 취소 신호에도 이미 실행 중인 작업이 끝날 수 있다. DB 쿼리 취소를 새로 구현하지 않았다.
- fake의 단순 객체50,000개는 실제 운영 DTO·DB 비용·heap peak와 같지 않다. 메모리 관찰을 CI 통과 기준으로 삼지 않았다.
- 5,000/50,000/2는 승인된 초기 안전 정책값이며 운영 용량 측정에서 도출한 값이 아니다.

## 6. 최종 게이트

- Graphify 종료0: **41850노드·99545관계·2194커뮤니티**. 실제 graph.json/GRAPH_REPORT.md·HTML 없음·미추적/ignored 산출물을 확인했다.
- SQL 파서 미설치17파일·구문 오류180파일·심볼 없음236파일 경고는 남는다. 그래프 완전성/운영 성능 검증으로 확대 해석하지 않는다.
- 근거 `.scratch/workflow/task198-stage3-graphify.log`, `task198-stage3-final-check.log`. 최종21:49:20+09:00 확인 시3Java는 Stage2 이후 변경 없으며 검증 근거가 유효하다.
- 실행 시작21:35:54 기준 예산 이내, 계획 §5의10개 추적파일·3개 Stage 커밋으로 정리한다.
- **최종 결과 승인**을 요청한다. 통합·push·Issue 종료·Worktree/브랜치 삭제는 별도 승인 대상이다.
