# 모듈 경계와 검사 범위

[저장소 작업 규칙](../../AGENTS.md)을 따른다.

1. [도메인 지도](../../GLOSSARY-MAP.md)에서 책임을 찾고 [Gradle 설정](../../settings.gradle)에서 실제 프로젝트 경로를 확인한다.
2. [아키텍처 가이드](../../docs/now-gen/architecture.md)에 따라 모듈 간 호출에는 공개 계약을 사용한다. 내부 구현 노출과 순환 의존을 금지한다. 공통 모듈에 업무별 서비스 로직을 넣지 않는다.
3. [영향 범위와 필수 검사](../../aiworks/agents/hyper-waterfall/quality.md)를 확인한 뒤 [Gradle 매뉴얼](../../docs/now-gen/run.md)에서 대상과 호출자에 맞는 명령을 고른다. 빌드·테스트 전에 생성 테스트 포함 여부와 소스 변경 가능성을 확인한다.
