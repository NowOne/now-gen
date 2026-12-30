[아이디어/기획안]
      │
      ▼
 1. /grill-me            ──▶ (질문-답변 반복을 통해 요구사항 모호함 해소)
      │
      ▼
 2. /grill-with-docs     ──▶ (기존 시스템 도메인 용어 및 아키텍처와 요구사항 동기화)
      │
      ▼
 3. /to-spec             ──▶ (구체적인 요구사항 정의서 및 Spec 확정)
      │
      ▼
 4. /to-tickets          ──▶ (작은 단위의 구현 티켓으로 분할 및 TDD/개발 진행)
 
-----

Matt Pocock 스타일의 Agentic Workflow(Matt Skills)를 활용해 기존 `/now-share` 프로젝트 소스로부터 **요구사항을 역도출(Reverse Engineering)하고 명세서로 문서화**하는 최적의 4단계 파이프라인 및 실행 가이드입니다.

---

### 1. 파이프라인 흐름 개요

```text
[1단계: 도메인 분석]         [2단계: 요구사항 역심문]       [3단계: 명세서 도출]        [4단계: 문서화 저장]
 /ubiquitous-language   ──▶      /grill-me        ──▶      /to-spec        ──▶     docs/SRS.md
(코드에서 도메인 모델 추출)   (모호성 및 미결정사안 인터뷰)   (표준 요구사항 정의서 생성)   (코드베이스 내 문서 확정)

```

---

### 2. 단계별 실행 방법 및 프롬프트 명령

#### **1단계: 도메인 용어집 및 아키텍처 맥락 잡기 (`ubiquitous-language`)**

`/now-share` 프로젝트의 엔티티, 서비스 클래스, API 컨트롤러, DB 스키마(DBML 등)를 스캔하여 시스템의 핵심 용어집과 경계를 먼저 파악합니다.

* **실행 프롬프트 / 명령:**
```text
/ubiquitous-language

`/now-share` 소스 코드를 스캔해서 이 시스템에서 사용하는 핵심 도메인 용어, 데이터 모델, 엔티티 간 관계를 정리해줘.
결과물은 `docs/specs/now-share/GLOSSARY.md` 형식으로 정리해서 알려줘.

```



---

#### **2단계: 역요구사항 도출 및 인터뷰 (`grill-me`)**

코드를 바탕으로 구현된 기능들을 추출하되, 코드만으로는 알 수 없는 **비즈니스 정책, 예외 처리 규칙, 미결정 사안, 경계 조건**을 AI가 개발자에게 집요하게 질문(Grill)하도록 만듭니다.

* **실행 프롬프트 / 명령:**
```text
/grill-me

`/now-share` 프로젝트 소스 코드 및 `GLOSSARY.md`를 바탕으로 요구사항 정의서(SRS)를 역도출하려고 해.

[지침]
1. 기존 소스 코드에 구현된 기능적 요구사항(FR)과 비기능적 요구사항(NFR)을 분석해줘.
2. 코드상에서 예외 처리 방식, 권한 검증, 데이터 생명주기, 외부 연동 조건 등 정책적으로 모호하거나 짚고 넘어가야 할 지점(Branch/Edge Case)에 대해 나에게 역질문(Grill)을 던져줘.
3. 질문할 때는 AI의 권장 판단(Default Option)과 그에 따른 기획적 의미를 함께 제시해줘.

```



---

#### **3단계: 최종 요구사항 명세서 정제 (`to-spec`)**

`grill-me` 인터뷰 과정을 통해 확인된 답변과 코드 분석 결과를 조합하여 표준화된 요구사항 정의서(Software Requirements Specification)로 조합합니다.

* **실행 프롬프트 / 명령:**
```text
/to-spec

지금까지 소스코드 분석 내용과 우리의 `grill-me` 인터뷰 결과를 바탕으로, `/now-share` 프로젝트의 최종 '요구사항 정의서(SRS)'를 마크다운으로 작성해줘.

[포함할 항목]
1. 시스템 개요 및 목적 (System Overview)
2. 기능적 요구사항 (Functional Requirements: FR-001, FR-002...)
   - 기능명, 설명, 입력/출력, 예외 흐름(Failure Modes)
3. 비기능적 요구사항 (Non-Functional Requirements: NFR-001...)
   - 보안, 성능, 트랜잭션 범위, 파일 저장 및 암호화/키 관리 등 제약사항
4. 핵심 사용자 시나리오 및 주요 흐름 (User Stories & Workflow)
5. 도메인 데이터 모델 및 인티그리티 제약조건

```



---

#### **4단계: Docs-as-Code 기반 저장 (`save-docs`)**

생성된 요구사항 정의서와 용어집을 `/now-share` 프로젝트의 Git 저장소 내 문서 폴더로 저장하여 코드와 함께 버전 관리를 시작합니다.

* **저장 위치 권장:**
* `docs/GLOSSARY.md` (도메인 용어집)
* `docs/SRS.md` 또는 `docs/requirements.md` (요구사항 정의서)
* `docs/adr/` (핵심 아키텍처 결정 기록)



---

### 💡 실무 적용 팁

1. **모듈 단위 진행:** `/now-share`가 multi-module 형태(예: 공유, 파일, 권한 모듈 등)라면 전체 코드를 한 번에 넣기보다 **모듈 단위로 나누어 `grill-me` -> `to-spec`을 반복**하는 것이 훨씬 정교한 요구사항이 도출됩니다.
2. **Docs-as-Code 유지:** 도출된 `SRS.md`를 프로젝트 내에 저장해 두면, 향후 커뮤니트나 신규 기능 개발 시 에이전트가 `SRS.md`를 읽고 기존 스펙과 충돌하지 않게 코드를 작성할 수 있습니다.

 
 이전 프로젝트 문서화
 ---------------------- 
 /ubiquitous-language

`/now-inter` 소스 코드를 스캔해서 이 시스템에서 사용하는 핵심 도메인 용어, 데이터 모델, 엔티티 간 관계를 정리해줘.
결과물은 `docs/specs/now-inter/GLOSSARY.md` 형식으로 정리해줘.


now-inter 프로젝트 docs/specs/templates/01-Overview.md 템플릿에 맞추어 작성해줘.
문서 저장위치: dosc/specs/now-inter/01-Overview.md


now-inter 프로젝트 docs/specs/templates/02-PRD.md 템플릿에 맞추어 작성해줘.
문서 저장위치: dosc/specs/now-inter/02-PRD.md

now-inter 프로젝트 docs/specs/templates/03-Architecture.md 템플릿에 맞추어 작성해줘.
문서 저장위치: dosc/specs/now-inter/03-Architecture.md


docs/db/dbml/share.dbml 현행화및 comment 추가
index와 ref를 수정해야 할 부분은?

 