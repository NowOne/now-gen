---
provider: github
project: NowOne/now-msa
issue: 261
milestone: m4
branch: local/task261
base_commit: 9803a6017e38c03d92d8172e90cc2e1d4390c7fe
version: 1
mode: INTERACTIVE
tier: Full
risk: HIGH
---

# [#261](https://github.com/NowOne/now-msa/issues/261) [품질 06/12] DBML·JPA·GraphQL 계약과 저장 후 재조회 검증 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

직접 부여 기간처럼 입력에 존재하는 값이 저장 과정에서 빠지는 차이를 검출한다.

## 수락 조건

- AM 직접 부여의 DBML·Entity·DTO·서버 SDL·Resolver를 연결하고 파생값과 의도적 비공개 필드를 구분한다.
- 격리 DB에서 등록과 수정 후 영속성 문맥을 비우고 시작·종료 시각 및 계산 결과를 대조한다. 기존 #45의 기간 정책과 일치시킨다.
- 필드 누락·타입 불일치·정상 예외 표본을 검증한다. 운영 DB와 업무 정책은 변경하지 않는다.

## 구현 및 검증

1. DBML·DTO·서버 계약과 격리 DB의 저장 누락을 재현한다.
2. 기간 매핑을 복구하고 H2에서 SQL 산정과 #45의 경계 처리를 검증한다.

변경 범위는 AM JPA 어댑터와 모듈 테스트·빌드, scripts/quality의 계약 검사 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Full HIGH으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 :now-am:now-am-persistence-jpa:test --tests com.nowone.am.persistence.jpa.DirectGrantContractTest :now-am:now-am-persistence-jpa:spotlessCheck 및 python -B -m unittest discover -s scripts/quality -p test_grant_contract.py 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_261_verify.md)에 남긴다.
