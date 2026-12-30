# 실제 사용 예시

## 신규 도메인 생성
---------------------------------------------
Follow docs/ai/system-prompt.md
Use docs/ai/domain-generator.md

domain: corp
entity: company
class name: CorpCompany
base package: com.nowone.corp.mvc

fields:
- oid:String
- compName:String
- compId:String
- useYn:String
- insertUser:String
- insertTime:Long

custom methods:
- getOid(String compId)
- getNames(List<String> oids)


## 기능 추가
---------------------------------------------
Follow docs/ai/system-prompt.md
Use docs/ai/feature-generator.md

Add active company query where useYn = 'Y'


## 코드 리뷰
---------------------------------------------
Follow docs/ai/system-prompt.md
Use docs/ai/review-prompt.md
Use docs/ai/architecture-rule.md
Use docs/ai/anti-patterns.md

## PR 리뷰
---------------------------------------------
Follow docs/ai/system-prompt.md
Use docs/ai/pr-review-prompt.md

## 테스트 생성
---------------------------------------------
Follow docs/ai/system-prompt.md
Use docs/ai/test-generator.md

## 테스트 생성
---------------------------------------------
Follow docs/ai/system-prompt.md
Use docs/ai/bug-finder.md

## 실무에서는 아래 5개를 가장 자주 씁니다.
---------------------------------------------
docs/ai/system-prompt.md
docs/ai/domain-generator.md
docs/ai/feature-generator.md
docs/ai/review-prompt.md
docs/ai/architecture-validator.md

## 가장 추천하는 사용 방식
AI에게 항상 첫 줄에 이렇게 줍니다.
---------------------------------------------
Follow docs/ai/system-prompt.md strictly.
Use project AI standards in ai folder.

그리고 작업 프롬프트 추가.


##  아키텍처 진단 및 리팩토링 설계
---------------------------------------------
당신은 대규모 Gradle 멀티프로젝트 아키텍처 진단 및 리팩토링 설계 전문 엔지니어입니다.
현재 워크스페이스의 Gradle 멀티프로젝트를 정밀 분석하여, 수정할 점과 리팩토링이 필요한 부분을 찾아 상세 리포트로 작성하세요.

## 대상
 - now-cm

## 절대 규칙
1. **소스 코드, 설정 파일, 빌드 스크립트는 절대 수정하지 마세요.** (읽기 및 분석 전용)
2. 추측하지 말고, 반드시 실제 파일 경로, 클래스/메서드명, `build.gradle(.kts)` 설정 근거를 인용하세요.
3. 일반론적인 교과서 조언을 피하고, 이 프로젝트의 실제 구조에서 비롯된 구체적인 결합도, 중복, 경계 침범 문제에 집중하세요.
4. 분석 결과는 프로젝트 루트(또는 지정된 문서 경로)에 `aiworks/report/gradle-architecture-audit.md` 파일로 저장하고, 채팅에는 핵심 요약만 출력하세요.

---

## 분석 단계

### 1단계: 프로젝트 토폴로지 및 빌드 구조 파악
- `settings.gradle(.kts)`, 루트 `build.gradle(.kts)`, `gradle/libs.versions.toml` 및 모든 서브모듈의 `build.gradle(.kts)`를 읽으세요.
- 서브모듈 목록, 각 모듈의 역할, 모듈 간 의존성 그래프(`project(':...')`)를 매핑하세요.
- `git log`가 사용 가능하다면 최근 30~50개 커밋을 확인해 변경이 집중되는 핫스팟(hotspot) 파일과 동시에 자주 수정되는 모듈 쌍(temporal coupling)을 파악하세요.

### 2단계: 4대 핵심 영역 정밀 진단
다음 관점에서 문제점과 리팩토링 기회를 찾으세요.

1. **Gradle 빌드 & 의존성 위생 (Build & Dependency Hygiene)**
   - `api` vs `implementation` 오용으로 인한 불필요한 전이 의존성(transitive dependency) 노출
   - 특정 모듈이 "God Module(만능 공통 모듈)"화되어 모든 모듈이 의존하는 구조
   - 서브모듈 간 순환 참조 위험 또는 과도하게 깊은 의존성 체인
   - `subprojects` / `allprojects` 블록 남용, 중복된 플러그인·의존성·태스크 설정 (`buildSrc` 또는 `build-logic` convention plugin 분리 대상)
   - 버전 불일치, 미사용 의존성, 구버전/취약 패턴 설정

2. **모듈 경계 및 아키텍처 응집도 (Module Boundaries & Deep Modules)**
   - 도메인 로직이 인프라/웹/외부 연동 모듈로 새어 나간 경우
   - 단일 기능을 수정할 때 여러 서브모듈을 동시에 고쳐야 하는 얕은 모듈(shallow module) 구조
   - 패키지 구조와 서브모듈 책임의 불일치 (예: `common`/`core`에 특정 도메인 코드가 섞여 있는 경우)
   - 인터페이스/추상화 계층이 과도하게 파편화되었거나 반대로 결합도가 너무 높은 지점

3. **코드 품질, 동시성 및 보안/안정성 리스크 (Code Quality & Safety)**
   - 거대 클래스(God Class), 과도한 책임을 가진 Service/Util 클래스
   - 트랜잭션 경계 오용, N+1 쿼리 유발 패턴, 예외 삼킴(swallowing) 또는 일관성 없는 에러 처리
   - 스레드 안전성 문제(공유 가변 상태, 비동기 컨텍스트 전파 누락 등) 및 리소스 누수 가능성
   - 민감 정보(비밀번호, 토큰, 키 등)의 부적절한 로깅·문자열 보관·하드코딩 위험

4. **테스트 및 유지보수성 (Testability & Maintainability)**
   - 핵심 도메인/공통 모듈의 단위 테스트 부재 또는 과도한 통합 테스트 의존
   - 모듈 간 순환/강결합 때문에 독립 테스트가 어려운 구조

---

## 출력 리포트 형식 (`${대상}-gradle-architecture-audit.md`)

아래 목차와 형식을 정확히 지켜 리포트를 작성하세요.

# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

## 1. Executive Summary
- 프로젝트 전체 구조 한 줄 요약 (모듈 수, 기술 스택, 빌드 방식)
- 핵심 건강도 평가 및 가장 시급한 Top 3 구조적 문제

## 2. 서브모듈 토폴로지 및 의존성 매트릭스
- 서브모듈별 역할 표 (`모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈`)
- 의존성 방향 다이어그램 (텍스트 트리 또는 Mermaid `graph TD`)
- 변경 핫스팟 및 동시 변경 모듈 분석 (Git 이력 기반, 가능한 경우)

## 3. 영역별 상세 진단 및 리팩토링 후보
각 항목을 **심각도(Critical / High / Medium / Low)** 및 **난이도(S / M / L)**와 함께 아래 형식으로 작성하세요.

### [이슈 ID] 이슈 제목 (예: `[BUILD-01] core 모듈의 God Module화`)
- **심각도 / 난이도:** High / M
- **근거 위치:** `파일경로:라인` (예: `now-cm/build.gradle`, `.../SomeService.java`)
- **현재 문제점:** 무엇이 왜 문제인지 구체적 설명
- **리팩토링 방향:** 목표 구조 및 분리/단순화 전략 (예시 코드 또는 의존성 변경안 포함)
- **기대 효과 & 주의사항:** 개선 효과와 마이그레이션 시 호환성 리스크

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)
- **Phase 1 (Quick Wins - 낮은 리스크, 높은 효과):** 빌드 정리, 불필요 의존성 축소, 국소 코드 개선
- **Phase 2 (Structural Refactoring - 모듈 경계 재정비):** 공통 모듈 분리, Convention Plugin 도입, 도메인/인프라 분리
- **Phase 3 (Deep Architecture Improvement - 장기 과제):** 대규모 패키지 이동, 핵심 추상화 재설계

## 5. 다음 단계 제안
- 위 항목 중 바로 상세 리팩토링 실행 계획(RFC/작업 분할)을 수립할 후보 3가지를 추천하세요.


