---
type: Reference
title: "전체 목차"
description: "now-msa의 요구, 설계, 구현과 운영 문서를 질문별 읽기 순서와 함께 연결한다."
tags: [문서, 목차, 탐색]
---
# 전체 목차

[AI 시작점](README.md) · [개발자용 대화형 매뉴얼](../manual/now-gen.html) · [도구와 검증 선택](tools.md)

기준은 `now_gen`의 `0b74b8604`와 현재 작업 트리다. 설명은 실제 코드와 테스트에서 다시 작성했다. 업무 의도와 코드 동작이 다르면 요구와 재현 데이터를 먼저 확인한다. 기존 설명 문서를 읽어야 하는 단계는 없다.

| 순서 | 문서 | 답을 얻을 질문 |
|---|---|---|
| 00 | [요구와 수락 조건](../requirements/README.md) · [출시 기준](../requirements/release.md) | 구현할 범위와 통과할 조건은 무엇인가 |
| 01 | [구성 선택](../manual/now-gen.html#components) · [독립 예제](../../solutions/README.md) · [실행과 패키징](run.md) · [macOS와 Windows 로컬 배포](local-deploy.md) | 무엇을 설치하고 어떤 설정으로 실행할까 |
| 02 | [시스템 구조](../design/architecture.md) | 요청이 어디로 가며 모듈이 왜 나뉘는가 |
| 03 | [도메인별 업무 규칙](../design/business.md) · [공통 전자결재 설계](../design/approval.md) · [이름 지도](../design/map.md) | 담당 도메인과 지켜야 할 결과는 무엇인가 |
| 04 | [데이터와 트랜잭션](../design/persistence.md) | 저장·조회·회사 분리·잠금·이벤트를 어떻게 검증할까 |
| 05 | [API와 화면](../design/web.md) | HTTP·GraphQL·관리자 화면을 어떻게 연결할까 |
| 06 | [작업별 구현법](../design/patterns.md) | 어디를 재사용하고 무엇을 생성할까 |
| 06a | [파일별 검토](../review/review.md) · [중복 판단](../review/duplicates.md) | 실제 동작과 테스트가 닿지 않은 파일은 무엇인가 |
| 07 | [검증](../review/checks.md) · [실행 기준표](../review/baseline.md) | 무엇이 통과했으며 어떤 기능이 빠졌는가 |
| 08 | [운영과 장애 대응](operations.md) | 어떤 증거로 원인을 좁히고 복구할까 |
| 09 | [AI 실행 방식](workflow.md) · [비용·시간 실험](../review/analysis.md) | 정확도를 유지하며 어떤 단계를 단축할까 |
| 10 | [빌드 입력과 문서 정리](../design/transition.md) · [색인 유지](maintenance.md) | 무엇을 남겨야 하며 다음 변경은 어떻게 반영할까 |

## 상세 참조

[전체 코드 색인](../ref/index.md)에서 업무 8개, 공통·연동·도구·서버의 모듈, 의존 선언, Java 소스와 검사, 데이터 매핑, GraphQL 필드, HTTP 매핑, 프런트엔드 파일과 등록 화면을 찾는다.

- 처음 실행할 때는 01 → 02 → 07을 본다.
- 기존 기능을 고칠 때는 해당 기능 한 절 → 관련 업무 규칙 → 변경 대상 테스트 순서로 본다.
- 새 도메인은 02 → 03 → 04 → 05 → 06을 따라 공개할 기능과 저장 계약을 결정한다.
- 기존 문서를 정리하기 전에는 10부터 본다. 새 자료는 `docs/**`와 `docs/manual/now-gen.html` 두 경로에 있다.
