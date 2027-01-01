---
type: Guide
title: "요구사항 조회"
description: "제품 요구와 도메인별 수락 조건을 조회하고 검증 근거 및 PRD 갱신 경로를 찾는 방법을 안내한다."
tags: [요구사항, 조회, PRD]
---
# 요구사항 조회

[개발자용 PRD · 진행 현황과 업무 흐름](../manual/prd.html) · [제품 요구 검증표](coverage.md) · [한 건 조회](../tools/req.py) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

**요구 한 건만 읽기** · 저장소 루트에서 `python -B docs/tools/req.py REQ-094` 또는 `python -B docs/tools/req.py REQ-042-1.2`. 키워드 검색은 `python -B docs/tools/req.py 캐시`. 연결된 테스트 이름은 실행기 등록표에서 조회한다.

[출시 시나리오 12개와 품질 기준](release.md) · [공통 완료 기준](done.md) · [설계 결정](decisions.md) · [목차](../guide/contents.md)

<!-- PRD:BEGIN -->
제품 요구 181개 · 수락 조건 233개. 개별 조건이 없으면 본문과 출시 기준으로 기대 결과를 정한다.

## 제품 요구

| 번호 | 주제 | 요구 | 수락 조건 |
|---|---|---:|---:|
| 001~024 | [제품·계정·접근 제어](product-01.md) | 24 | 38 |
| 025~040 | [감사·데이터 보호·개발 모델](product-02.md) | 16 | 22 |
| 041~060 | [A2UI·파일](product-03.md) | 21 | 34 |
| 061~085 | [이벤트·자동화·대량 처리](product-04.md) | 25 | 18 |
| 086~109 | [검색·Client·설정·캐시](product-05.md) | 24 | 48 |
| 110~140 | [트리·그리드·편집·임시 저장](product-06.md) | 31 | 46 |
| 141~154 | [승인](product-07.md) | 14 | 0 |
| 155~167 | [대시보드·화면 이동·세션](product-08.md) | 13 | 14 |
| 168~180 | [개인 설정·운영](product-09.md) | 13 | 13 |
<!-- PRD:END -->

## 도메인별 세부 요구

기능 번호는 각 도메인 안에서만 고유하다. 예를 들어 `rg -n -w FR-002 docs/requirements/hr.md`로 해당 행과 인수 조건만 조회한다. 도메인별 요구는 작성 당시의 범위다. 현재 제품 1.0의 채택·제외 범위는 [출시 기준](release.md)에서 먼저 확인한다. 충돌은 [현재 업무 규칙](../design/business.md)과 테스트에 대조하고 확정되지 않은 제안은 승인 근거로 쓰지 않는다.

- [권한](am.md) · [모듈과 의존성](../ref/now-am.md)
- [채팅 컴포넌트 1차 개발 PRD](chat.md) · 웹 1:1 대화, A2UI 카드, 두 호스트 조립과 장애 복구 검증
- [콘텐츠](cms.md) · [CMS V1.1.0 PRD](cms-v110.md) · [모듈과 의존성](../ref/now-cms.md)
- [회사](corp.md) · [모듈과 의존성](../ref/now-corp.md)
- [인사](hr.md) · [모듈과 의존성](../ref/now-hr.md)
- [연동](inter.md) · [모듈과 의존성](../ref/now-inter.md)
- [로그인](login.md) · [모듈과 의존성](../ref/now-login.md)
- [공통 업무](share.md) · [모듈과 의존성](../ref/now-share.md)

[개발 플랫폼의 개선 목표](platform.md) · [후속 제품의 경계](future.md)

CT와 FLM은 별도 도메인 PRD가 없어 각각 [Client](product-05.md)와 [파일](product-03.md)의 제품 요구를 우선한다. [실행 코드 색인](../ref/index.md)에서 모델과 해당 테스트를 검토한다.

## PRD 자동 갱신

현재 Mac은 사용자 로그인 시 `com.nowone.now-msa.prd`가 변경 감지를 시작한다. 원문과 판정을 저장하면 [개발자 가이드](../manual/now-gen.html)와 [PRD](../manual/prd.html), 검증표, 색인, 시험 연결 목록이 함께 갱신된다. 두 HTML은 같은 폴더의 변경 번호를 매초 확인하고 달라진 경우에만 내용을 읽는다. 백그라운드 탭은 다시 표시할 때 확인한다. 검색어, 선택한 출시 범위와 구현 상태와 열어 둔 수락 조건은 유지된다.

등록 상태는 `launchctl print gui/$(id -u)/com.nowone.now-msa.prd`로 확인한다. 입력 오류는 `~/Library/Logs/now-msa-prd.log`에서 확인한다. 다른 환경에서 별도 감시가 필요하면 저장소 루트에서 `python -B tools/verification/acceptance.py --watch`를 실행한다.

- `product-*.md`에 기존 형식으로 요구와 수락 조건을 작성한다. 조건이 있으면 조건 ID마다, 없으면 요구 ID로 `tools/verification/contracts/coverage-*.jsonl`에 출시 범위(`scope`), 구현 상태(`status`)와 근거를 등록한다. 새 장과 새 번호는 자동으로 집계한다.
- 출시 범위는 출시(생략 시 기본값)·후속·제외 중 하나로 지정한다. 같은 요구의 조건은 모두 같은 범위를 쓴다. 출시와 후속의 구현 상태는 충족·부분·미구현·미검증으로 기록하고 제외는 ‘해당 없음’으로 표시한다. 조건별 상태가 다르면 부분으로 집계한다.
- 출시 완료율은 출시 범위에서 충족한 요구의 비율이다. 전체 요구 대비 완료율은 후속과 제외까지 포함한 전체 건수를 분모로 쓴다. 업무별 설명과 처리 단계는 [흐름 정의](../../tools/verification/prd-flows.json)에서 관리한다.
- 중복, 누락, 근거 경로 오류가 있으면 마지막 정상 문서를 유지하고 오류를 출력한다. 수정 후 다시 저장하면 감시가 재시도한다. 일회성 갱신은 `--write`, 변경 없이 일치 여부만 확인하려면 옵션을 생략한다.

## 조건별 근거 찾기

1. `python -B docs/tools/req.py REQ-086 REQ-162.2`로 본문, 현재 판정, 소스와 시험 이름을 한 번에 읽는다. 제품 문서의 ‘이관 당시’는 과거 조사 기록이다.
2. [검증표](coverage.md)에서 해당 모듈 링크를 따라가면 의존성과 직접 소비자를 볼 수 있다. 한 조건의 구현이 존재해도 다른 조건에 공백이 있으면 요구 전체는 완료로 세지 않는다.
3. `python -B project-test req REQ-094 --plan`으로 실행 대상을 먼저 보고, `--plan`을 빼면 관련 회귀 시험을 실행한다. `python -B project-test coverage`는 전체 연결 계획만 출력한다. 생성기 시험은 임시 폴더 생성까지 명시한 작업에서만 `--generator-tests`를 사용한다.
4. 업무 변경 시 `tools/verification/contracts/coverage-*.jsonl`에서 ID별 판정과 사유를 갱신한다. 여러 조건에서 공통으로 호출할 추가 검사는 [추가 실행 목록](../../tools/verification/test/suites.json)에 둔다. `python -B tools/verification/acceptance.py --write` 후 `python -B tools/verification/acceptance.py`로 중복·누락·근거 경로와 생성물 일치를 확인한다.

`python -B tools/verification/acceptance.py --results`는 현재 각 모듈의 JUnit XML에 연결한 클래스 또는 메서드의 성공 사례가 있는지 검사한다. 브라우저 회귀처럼 별도 실행한 같은 후보의 XML은 `--reports 경로`로 추가한다. 필터 실행은 직전 XML을 덮어쓸 수 있다. 이 명령은 실패 건수·실행 시각·빌드 성공 여부나 비 Java 시험을 보증하지 않는다. 실행 감사를 할 때는 같은 후보의 전체 빌드와 개별 실행 결과를 함께 대조한다.
