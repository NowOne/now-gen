# Stage 07 · 전체 저장소 부분 종합

**전체 저장소의 운영 준비도와 AI 기준 코드 적합성은 판단 보류다.** `now-cm`에서는 재사용할 구현과 회귀 근거를 확보했지만, 서버의 비밀번호 저장 기본값과 두 회사 간 데이터 격리는 운영 판정에 직접 영향을 준다. 업무 도메인과 서버의 개별 평가가 남아 있어 선택 테스트 성공을 전체 저장소로 확대할 수 없다.

| 기준 | 범위 |
|---|---|
| 회차 · 단계 · 상태 | 2026-12-12 · 07 all · PARTIAL |
| 기준 | `D:/nowworks/now-msa`, `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb`. 시작 시 회차의 01·02·README만 미추적 |
| 전체 | 133개 Gradle 경로. 명시적 모듈 122개, 상위 10개와 루트 1개 |
| 상세 평가 | now-cm 32개 모듈의 03~06. 나머지 명시적 모듈 90개는 인벤토리 또는 구조 표본 수준. 회차별 shared 04~06은 대기 |
| 근거 | [01 구조](01-project-discovery.md), [02 아키텍처](02-architecture-foundation.md), [03 품질](projects/now-cm/03-project-quality.md), [04 보안·무결성](projects/now-cm/04-security-integrity.md), [05 테스트·운영](projects/now-cm/05-test-operation.md), [06 AI 기준](projects/now-cm/06-ai-reference.md) |

## 종합 판단

| 평가 항목     | 판정         | 결정 근거                                                                     |
| --------- | ---------- | ------------------------------------------------------------------------- |
| 전체 품질     | 판단 보류      | 모듈 경계와 계약은 강점이나 90개 모듈의 개별 품질·회귀 검토가 남는다.                                 |
| 운영 준비도    | 판단 보류      | F-04-001의 신규 저장 기본값, 다회사 격리 및 배포·복구 검증이 남는다.                              |
| 전체 AI 적합성 | 판단 보류      | now-cm은 모듈별로 조건부 참고 가능. 생성 템플릿의 반복 결함 F-06-001은 별도 통제가 필요하다.              |
| 공통 기반 신뢰성 | 조건부        | 액션 등록·서비스 위임·요청 문맥·연결 반납의 회귀 근거가 있다. 원격 저장과 로컬 저장은 지원 연산이 다르다.            |
| 보안·테넌트    | 보완 필요      | 비밀번호 인코더의 기본 배선 확인. 단일 스키마 커밋·롤백과 반환은 통과, 두 회사의 전환·권한은 미확인.               |
| 데이터 무결성   | 범위별 보완     | 맵 교체에서 마지막 값만 남는 동작을 확인했다. 주요 도메인의 DB 제약·동시성은 미평가.                        |
| 테스트 신뢰성   | 선택 범위에서 확인 | 27개 Java 모듈 214건, WebUI 102건 통과. HTTP 클라이언트 테스트는 컴파일 실패. 직접 테스트 없는 3개 모듈. |
| 개발 환경 재현성 | 조건부        | 기존 캐시의 Windows·JDK 25에서 실행했다. 새 캐시 및 다른 OS는 미검증이다.                        |
| 자동 검증 체계  | 보완 필요      | 테스트·Spotless·생성 태그는 존재한다. 외부 CI 및 merge 차단은 미확인이다.                        |

## A~O 영역과 판정 경계

| 영역          | 전체 점수 | 현재 근거 및 보류 이유                               |
| ----------- | ----- | ------------------------------------------- |
| A 아키텍처      | 3     | 전체 프로젝트 선언 그래프가 비순환이며 두 도메인의 조회 계약을 추적했다.   |
| B 코드 품질     | HOLD  | now-cm 표본 2–3. F-03-002 외 도메인 품질 미평가.       |
| C 보안        | HOLD  | F-04-001은 정적 확인. 서버 전체 인증·인가 및 다회사 접근은 보류.  |
| D 테스트       | HOLD  | 선택 테스트와 F-05-014 컴파일 실패. 전체 회귀 결과 없음.       |
| E 성능        | HOLD  | 부하·p95·풀 대기·실제 SQL량 미측정.                    |
| F 문서 일치     | HOLD  | F-01-002와 F-02-003 확인. 전체 도메인 대조 미완.        |
| G 유지보수      | HOLD  | 공통 표본에서 역할 분리 확인. 생성 템플릿의 F-06-001 잔존.      |
| H 데이터 무결성   | HOLD  | 기본 스키마의 롤백 확인. 업무 제약·원격 쓰기는 미확인.            |
| I 빌드·운영     | HOLD  | 선택 빌드에서 F-05-014 발생. 배포·복구 경로 미평가.          |
| J AI 적합성    | HOLD  | 조건부 참고 패턴은 06에 명시. 전체 대표성 부족.               |
| K 변경 안전성    | HOLD  | 중복 키 및 로컬·원격 계약 차이를 확인. 업무 도메인의 변경 호환은 미평가. |
| L 공통 프레임워크  | 3     | 02의 공통 계층·소비 관계 평가를 재사용했다.                  |
| M AI 개발 환경  | HOLD  | 캐시가 있는 Windows에서 모듈별 명령 확인. 외부 CI 등은 보류.    |
| N 기술 지속 가능성 | 3     | 02의 toolchain·BOM·버전 예외 평가를 재사용했다.          |
| O AI 작업 통제  | HOLD  | 선택 테스트·태그와 수동 승인 규칙 확인. 강제 CI 범위 미확인.       |

## 논리적 도메인 통합

| 그룹 | 모듈 수 | 계약·구현 호환 및 통합 판정 |
|---|---|---|
| now-am | 11 | 구성은 01에서 확인. 도메인 계약 일관성·구현 호환·업무 통합·AI 적합성은 보류. |
| now-cm | 32 | 기본 조회·위임은 조건부 적합. 저장소별 트리 잠금·일괄 교체 계약과 사용자 인증 기본값에 제한이 있다. |
| now-cms | 11 | 구성은 01에서 확인. 도메인 계약 일관성·구현 호환·업무 통합·AI 적합성은 보류. |
| now-corp | 13 | 구성은 01에서 확인. 도메인 계약 일관성·구현 호환·업무 통합·AI 적합성은 보류. |
| now-ct | 13 | 구성은 01에서 확인. 도메인 계약 일관성·구현 호환·업무 통합·AI 적합성은 보류. |
| now-hr | 11 | 구성은 01에서 확인. 도메인 계약 일관성·구현 호환·업무 통합·AI 적합성은 보류. |
| now-inter | 6 | 공개 계약의 전이 영향은 02에서 확인. 런타임 계약 호환과 AI 적합성은 보류. |
| now-login | 13 | 구성은 01에서 확인. 도메인 계약 일관성·구현 호환·업무 통합·AI 적합성은 보류. |
| now-mvc-server | 1 | 58개 직접 의존 조립. 운영 프로필·전체 경계·AI 적합성 보류. |
| now-share | 11 | 구성은 01에서 확인. 도메인 계약 일관성·구현 호환·업무 통합·AI 적합성은 보류. |

## 프로젝트별 최종 판정

직접 확인한 모듈은 모듈별 책임과 미확인 경계를 아래에 기록했다. 자체·의존 발견의 적용 범위는 하단 목록과 각 단계의 동일 프로젝트 행을 따른다. 실사용 근거·검증 경로는 [06 AI 기준](projects/now-cm/06-ai-reference.md)에서 연결한다. 미평가 모듈은 실제 기능을 표본으로 검토하고 03~06 결과가 생기면 재평가한다. 라이브러리의 독립 운영 준비도는 해당 없음이며 소비 서버의 운영 판정은 별도다.

| Gradle 프로젝트 | 유형·책임 | 자체 품질 | 독립 운영 | AI 적합성 | 참고 범위·재평가 조건 |
|---|---|---|---|---|---|
| `:` | 빌드 루트 / 공통 플러그인·버전 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-am` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-cm` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-cms` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-corp` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-ct` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-hr` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-inter` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-login` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-mvc-server` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-share` | 구조적 상위 / 하위 프로젝트 그룹 | 판단 보류 | 해당 없음 | 판단 보류 | 구조 기준만 확인 |
| `:now-am:now-am-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-graphql-service` | 도메인 계약 / GraphQL 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-inter` | 도메인 계약 / 타 도메인 공개 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-persistence` | 도메인 계약 / 저장소 인터페이스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-service` | 도메인 계약 / 업무 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-am:now-am-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cm:now-cm-action` | 공통 기반 / 공통 액션 계약 | 양호 (표본) | 해당 없음 | 조건부 적합 | 레지스트리 입력 검증 · 중복 등록·미등록 조회 |
| `:now-cm:now-cm-cache` | 공통 기반 / 캐시 추상화 | 양호 (표본) | 해당 없음 | 조건부 적합 | 로컬 캐시로 범위 한정 · 동시 로딩·무효화와 빈 결과 |
| `:now-cm:now-cm-client` | 공통 기반 / 클라이언트 API 관리 | 양호 (표본) | 해당 없음 | 조건부 적합 | 독립적인 설정 수명 확인 후 사용 · 설정 교체·외부 서비스 없이 재현 |
| `:now-cm:now-cm-cmm` | 공통 유틸리티 / 공통 타입·유틸리티 | 양호 (표본) | 해당 없음 | 조건부 적합 | 요청 문맥과 식별자 계약 · 동일 스레드의 연속 요청·스코프 종료 |
| `:now-cm:now-cm-crypto` | 공통 기반 / 암호화 계약 | 양호 (표본) | 해당 없음 | 조건부 적합 | 키 소유권을 명시한 구현에 한정 · IV 직렬화·실패 시 버퍼 해제 |
| `:now-cm:now-cm-crypto-bc` | 공통 기반 / Bouncy Castle 암호화 구현 | 양호 (표본) | 해당 없음 | 조건부 적합 | 공급자 상호운용 테스트 패턴 · 다른 공급자와 결과 교차 검증 |
| `:now-cm:now-cm-crypto-jasypt` | 공통 기반 / Jasypt 문자열 암호화 | 양호 (표본) | 해당 없음 | 조건부 적합 | 기존 형식 이관용 · 기존 암호문 읽기·동시 호출 지연 |
| `:now-cm:now-cm-data` | 공통 기반 / 공통 데이터 모델·메타데이터 | 보완 필요 | 해당 없음 | 개선 후 재평가 | 중복 정책을 명시한 뒤 사용 · 일괄 교체 시 중복 정책과 기존 상태 |
| `:now-cm:now-cm-data-jpa` | 공통 기반 / JPA 변환 및 어댑터 기반 | 양호 (표본) | 해당 없음 | 조건부 적합 | DB별 계약 테스트와 함께 사용 · 청크 경계의 flush·중간 실패 롤백 |
| `:now-cm:now-cm-event` | 공통 기반 / 이벤트 발행·이력 계약 | 양호 (표본) | 해당 없음 | 조건부 적합 | 기본 라우팅의 무시 정책 확인 · null·미지원 종류·실제 리스너 실패 |
| `:now-cm:now-cm-event-spring` | 공통 기반 / Spring 이벤트 발행 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 전달 보장이 별도로 있는 경우 · 리스너 실패와 트랜잭션 시점 |
| `:now-cm:now-cm-gen` | 소스 생성기 / DBML 기반 초기 소스 생성 | 보완 필요 | 해당 없음 | 개선 후 재평가 | 기존 코드 재생성 예시로 사용 제한 · 일반 테스트 태그 제외·경로 해석 |
| `:now-cm:now-cm-graphql` | 공통 기반 / GraphQL 공통 타입·스키마 | 양호 (표본) | 해당 없음 | 조건부 적합 | 예외 응답 계약 테스트 · 지역화·상관 식별자·원인 없는 예외 |
| `:now-cm:now-cm-graphql-controller` | 공통 기반 / GraphQL 공통 컨트롤러 | 양호 (표본) | 해당 없음 | 조건부 적합 | 서버 매핑 범위 확인 후 사용 · 허용·거부·등록되지 않은 경계 |
| `:now-cm:now-cm-graphql-service` | 공통 기반 / GraphQL 공통 서비스 계약 | 양호 (표본) | 해당 없음 | 조건부 적합 | 단순 위임 계약 · 원래 인자·오류·결과 보존 |
| `:now-cm:now-cm-http-service` | 공통 기반 / HTTP 서비스 계약 | 양호 (표본) | 해당 없음 | 조건부 적합 | HTTP 경계에서 검증 책임 명시 · 로그인 훅 순서·실패 시 이후 훅 생략 |
| `:now-cm:now-cm-multi-tenant` | 공통 기반 / 테넌트 식별 및 스키마 연결 | 양호 (표본) | 해당 없음 | 조건부 적합 | 두 회사 통합 검증 후 격리 기준 채택 · 복귀·close 실패 및 풀 재대여 |
| `:now-cm:now-cm-passwd` | 인증 및 인가 / 비밀번호 인코더 계약 | 보완 필요 | 해당 없음 | 개선 후 재평가 | 기본 조립을 신규 저장의 기준에서 제외 · 기존 해시 검증과 신규 형식 저장 |
| `:now-cm:now-cm-repository` | 공통 기반 / 저장소 공통 계약 | 양호 (표본) | 해당 없음 | 조건부 적합 | 구현별 능력 표기 · 구현별 이동·잠금 계약 |
| `:now-cm:now-cm-restclient-service` | REST 및 외부 연동 / RestClient 호출 기반 | 양호 (표본) | 해당 없음 | 조건부 적합 | 원격에서 지원하는 연산만 참고 · 요청 변환·누락 응답·미지원 연산 |
| `:now-cm:now-cm-security-cert-bc` | 인증 및 인가 / 인증서 생성·처리 | 판단 보류 | 해당 없음 | 판단 보류 | 인증서 용도별 검증 후 사용 · 유효 기간·CA 및 용도 확장 |
| `:now-cm:now-cm-service` | 공통 기반 / 서비스·접근 검사 기반 | 양호 (표본) | 해당 없음 | 조건부 적합 | 로컬 트랜잭션 전제 명시 · 로컬·원격 이동 경계와 롤백 |
| `:now-cm:now-cm-sns` | REST 및 외부 연동 / 외부 소셜 인증 | 양호 (표본) | 해당 없음 | 조건부 적합 | 합성 공급자 테스트와 함께 적용 · 키 회전·검증기 갱신·의존 서비스 실패 |
| `:now-cm:now-cm-token` | 공통 기반 / 토큰 모델·서비스 계약 | 판단 보류 | 해당 없음 | 판단 보류 | 응답 유형 계약에 한정 · 알 수 없는 값·대소문자·호환 |
| `:now-cm:now-cm-token-jwt` | 인증 및 인가 / JWT·서명 키 처리 | 양호 (표본) | 해당 없음 | 조건부 적합 | 키와 클레임 정책을 명시한 경우 · 독립 공급자 간 서명·검증 호환 |
| `:now-cm:now-cm-validator` | 공통 유틸리티 / 공통 검증기 | 양호 (표본) | 해당 없음 | 조건부 적합 | 복합 검증기의 실패 전파 · 순서·첫 실패·선택 입력 |
| `:now-cm:now-cm-web` | 공통 기반 / 웹 요청·응답 추상화 | 양호 (표본) | 해당 없음 | 조건부 적합 | 웹 암호 계약 범위에 한정 · 번들 호환·오류 분류·버퍼 정리 |
| `:now-cm:now-cm-web-http-client` | 공통 기반 / HTTP 클라이언트 요청·응답 | 보완 필요 | 해당 없음 | 개선 후 재평가 | 운영용 클라이언트 계약 확인 · 요청 맵 복사·타임아웃·연결 재사용 |
| `:now-cm:now-cm-webmvc` | 공통 기반 / MVC 공통 컨트롤러 | 양호 (표본) | 해당 없음 | 조건부 적합 | 필터 등록과 제외 범위 확인 · 같은 스레드 연속 요청·비동기 인계 |
| `:now-cm:now-cm-webmvc-boot` | 공통 기반 / Spring MVC 부트 설정 | 양호 (표본) | 해당 없음 | 조건부 적합 | 실제 등록된 키만 예시로 사용 · 잘못된 Bean 이름·공개 오류 형식 |
| `:now-cm:now-cm-webmvc-upload` | 공통 기반 / 파일 업로드·다운로드 | 양호 (표본) | 해당 없음 | 조건부 적합 | 소유권 확인이 연결된 경우 · 첨부·썸네일 응답·서비스 실패 |
| `:now-cm:now-cm-webui` | WebUI / 공통 Thymeleaf·JavaScript 리소스 | 양호 (표본) | 해당 없음 | 조건부 적합 | UI 수명주기 패턴에 한정 · 리소스 해제·장면 교체와 브라우저 통합 |
| `:now-cms:now-cms-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-graphql-service` | 도메인 계약 / GraphQL 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-inter` | 도메인 계약 / 타 도메인 공개 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-persistence` | 도메인 계약 / 저장소 인터페이스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-service` | 도메인 계약 / 업무 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-cms:now-cms-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-graphql-service` | 도메인 계약 / GraphQL 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-inter` | 도메인 계약 / 타 도메인 공개 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-persistence` | 도메인 계약 / 저장소 인터페이스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-persistence-jpa-entity` | Persistence 구현 / 기본 엔티티 매핑 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-persistence-jpa-entity-schema` | Persistence 구현 / 스키마별 엔티티 매핑 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-service` | 도메인 계약 / 업무 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-corp:now-corp-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-graphql-service` | 도메인 계약 / GraphQL 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-inter` | 도메인 계약 / 타 도메인 공개 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-persistence` | 도메인 계약 / 저장소 인터페이스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-persistence-jpa-entity` | Persistence 구현 / 기본 엔티티 매핑 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-persistence-jpa-entity-schema` | Persistence 구현 / 스키마별 엔티티 매핑 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-service` | 도메인 계약 / 업무 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-ct:now-ct-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-graphql-service` | 도메인 계약 / GraphQL 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-inter` | 도메인 계약 / 타 도메인 공개 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-persistence` | 도메인 계약 / 저장소 인터페이스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-service` | 도메인 계약 / 업무 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-hr:now-hr-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-inter:common` | 공통 계약 / 로그인·사용자·공유 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 02 구조 표본 · 03~06 미평가 |
| `:now-inter:common-impl` | 공통 구현 / 계약 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 02 구조 표본 · 03~06 미평가 |
| `:now-inter:security-impl` | 인증·인가 / Spring Security 구성 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-inter:web-admin-impl` | 관리 화면 / 공통 HTTP 액션 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 02 구조 표본 · 03~06 미평가 |
| `:now-inter:web-common` | 웹 계약 / 공통 계약 및 데이터 모듈 노출 | 판단 보류 | 해당 없음 | 판단 보류 | 02 구조 표본 · 03~06 미평가 |
| `:now-inter:web-common-impl` | 웹 구현 / 공통 MVC 컨트롤러·필터 | 판단 보류 | 해당 없음 | 판단 보류 | 02 구조 표본 · 03~06 미평가 |
| `:now-login:now-login-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-graphql-service` | 도메인 계약 / GraphQL 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-inter` | 도메인 계약 / 타 도메인 공개 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-persistence` | 도메인 계약 / 저장소 인터페이스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-persistence-jpa-entity` | Persistence 구현 / 기본 엔티티 매핑 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-persistence-jpa-entity-schema` | Persistence 구현 / 스키마별 엔티티 매핑 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-service` | 도메인 계약 / 업무 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-login:now-login-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-mvc-server:now-admin-mvc-server` | 실행 서버 / 관리 도메인 조립 및 기동 | 판단 보류 | 판단 보류 | 판단 보류 | 02 구조 표본 · 03~06 미평가 |
| `:now-share:now-share-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-graphql-service` | 도메인 계약 / GraphQL 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-inter` | 도메인 계약 / 타 도메인 공개 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-persistence` | 도메인 계약 / 저장소 인터페이스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-service` | 도메인 계약 / 업무 서비스 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |
| `:now-share:now-share-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | 판단 보류 | 해당 없음 | 판단 보류 | 01 구조만 확인 · 03~06 미평가 |

## 프로젝트별 영역 행렬

HOLD는 근거 부족, N/A는 평가 표본의 직접 책임 밖이다. 02에서 개별 점수를 부여하지 않은 모듈에는 전체 A·L·N 점수를 복사하지 않았다.

| 프로젝트 | A | B | C | D | E | F | G | H | I | J | K | L | M | N | O |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `:` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-mvc-server` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-cmm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-graphql-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-graphql-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-graphql-service-default-controller` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-inter-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-persistence` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-persistence-jpa` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-am:now-am-webmvc` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cm:now-cm-action` | HOLD | 3 | N/A | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-cache` | HOLD | 3 | N/A | 3 | HOLD | HOLD | 3 | HOLD | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-client` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-cmm` | HOLD | 3 | N/A | 3 | HOLD | 3 | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-crypto` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-crypto-bc` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-crypto-jasypt` | HOLD | 3 | HOLD | 3 | HOLD | 3 | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-data` | HOLD | 2 | N/A | 3 | HOLD | HOLD | 3 | 2 | 3 | 2 | 2 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-data-jpa` | 3 | 3 | N/A | 3 | HOLD | 3 | 3 | HOLD | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-event` | HOLD | 3 | N/A | 3 | HOLD | HOLD | 3 | HOLD | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-event-spring` | HOLD | 3 | N/A | 2 | HOLD | HOLD | 3 | HOLD | HOLD | HOLD | 2 | HOLD | 3 | HOLD | 2 |
| `:now-cm:now-cm-gen` | 3 | 3 | N/A | 3 | HOLD | 3 | 2 | N/A | 3 | 2 | 3 | 3 | 3 | 3 | 2 |
| `:now-cm:now-cm-graphql` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-graphql-controller` | 3 | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-graphql-service` | 3 | 3 | N/A | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-http-service` | HOLD | 3 | N/A | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-multi-tenant` | 3 | 3 | HOLD | 3 | HOLD | 3 | 3 | HOLD | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-passwd` | HOLD | 3 | 1 | 3 | HOLD | HOLD | 3 | N/A | 3 | 2 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-repository` | 3 | 3 | N/A | 3 | HOLD | 3 | 3 | N/A | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-restclient-service` | 3 | 3 | N/A | 3 | HOLD | 3 | 3 | 2 | 3 | 3 | 3 | 2 | 3 | 3 | 3 |
| `:now-cm:now-cm-security-cert-bc` | HOLD | 3 | HOLD | 2 | HOLD | HOLD | 3 | N/A | HOLD | HOLD | 2 | HOLD | 3 | HOLD | 2 |
| `:now-cm:now-cm-service` | 3 | 3 | N/A | 3 | HOLD | 3 | 3 | HOLD | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-sns` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-token` | HOLD | 3 | N/A | 2 | HOLD | HOLD | 3 | N/A | HOLD | HOLD | 2 | HOLD | 3 | HOLD | 2 |
| `:now-cm:now-cm-token-jwt` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-validator` | HOLD | 3 | N/A | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-web` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-web-http-client` | HOLD | 3 | HOLD | 1 | HOLD | HOLD | 3 | N/A | 1 | 2 | 3 | HOLD | 2 | HOLD | 2 |
| `:now-cm:now-cm-webmvc` | 3 | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-webmvc-boot` | 3 | 3 | HOLD | 3 | HOLD | HOLD | 3 | N/A | 3 | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cm:now-cm-webmvc-upload` | HOLD | 3 | HOLD | 3 | HOLD | HOLD | 3 | HOLD | 3 | 3 | 3 | HOLD | 3 | HOLD | 3 |
| `:now-cm:now-cm-webui` | 3 | 3 | HOLD | 3 | HOLD | 3 | 3 | N/A | HOLD | 3 | 3 | 3 | 3 | 3 | 3 |
| `:now-cms:now-cms-cmm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-graphql-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-graphql-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-graphql-service-default-controller` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-inter-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-persistence` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-persistence-jpa` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-cms:now-cms-webmvc` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-cmm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-graphql-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-graphql-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-graphql-service-default-controller` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-inter-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-persistence` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-persistence-jpa` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-persistence-jpa-entity` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-persistence-jpa-entity-schema` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-corp:now-corp-webmvc` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-cmm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-graphql-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-graphql-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-graphql-service-default-controller` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-inter-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-persistence` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-persistence-jpa` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-persistence-jpa-entity` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-persistence-jpa-entity-schema` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-ct:now-ct-webmvc` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-cmm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-graphql-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-graphql-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-graphql-service-default-controller` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-inter-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-persistence` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-persistence-jpa` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-hr:now-hr-webmvc` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-inter:common` | 3 | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | 3 | HOLD | 3 | HOLD |
| `:now-inter:common-impl` | 3 | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | 3 | HOLD | 3 | HOLD |
| `:now-inter:security-impl` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-inter:web-admin-impl` | 3 | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | 3 | HOLD | 3 | HOLD |
| `:now-inter:web-common` | 3 | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | 3 | HOLD | 3 | HOLD |
| `:now-inter:web-common-impl` | 3 | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | 3 | HOLD | 3 | HOLD |
| `:now-login:now-login-cmm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-graphql-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-graphql-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-graphql-service-default-controller` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-inter-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-persistence` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-persistence-jpa` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-persistence-jpa-entity` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-persistence-jpa-entity-schema` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-login:now-login-webmvc` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-mvc-server:now-admin-mvc-server` | 3 | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | 3 | HOLD | 3 | HOLD |
| `:now-share:now-share-cmm` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-graphql-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-graphql-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-graphql-service-default-controller` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-inter` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-inter-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-persistence` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-persistence-jpa` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-service` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-service-default` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |
| `:now-share:now-share-webmvc` | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD | HOLD |

## 주요 발견 통합 목록

같은 원인에는 동일 ID를 사용했다. DATA-01은 이번 회차에서 F-03-002로 연결된다. 과거 회차의 보안 지적은 이번에 확인한 대상만 반영한다.

| ID       | 원인                              | 발견                                    | 심각도            | 복제 위험 | 우선순위 | 상태      | 근거                                                    |
| -------- | ------------------------------- | ------------------------------------- | -------------- | ----- | ---- | ------- | ----------------------------------------------------- |
| F-01-001 | 루트 빌드                           | 게시 자격증명 속성의 저장 위치                     | Medium (잠재)    | R0    | P1   | PARTIAL | [구조 조사 보고서](01-project-discovery.md)                  |
| F-01-002 | 모듈 구조 문서                        | 필수 모듈 설명과 실제 조립 방식의 차이                | Medium         | R3    | P1   | PARTIAL | [구조 조사 보고서](01-project-discovery.md)                  |
| F-01-003 | 저장소 운영                          | 빌드 절차는 문서화됐고 CI·배포 증거는 부족             | Medium (검증 공백) | R0    | P2   | PARTIAL | [구조 조사 보고서](01-project-discovery.md)                  |
| F-01-004 | FLM·Sync 설계                     | DBML·GraphQL 스키마와 구현 범위               | Low (검증 공백)    | R2    | P3   | RECHECK | [구조 조사 보고서](01-project-discovery.md)                  |
| F-02-001 | now-inter/common·common-impl    | 공개 계약의 전이 의존 범위                       | Medium         | R3    | P2   | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-002 | 도메인 webmvc·web-common·REST 기반   | 구현이 없는 조립 모듈과 소비 근거                   | Low            | R2    | P2   | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-003 | Corp·CT·Login·Share GraphQL 서비스 | 실행 SDL과 모듈 사본의 내용 차이                  | Medium         | R3    | P2   | OPEN    | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-004 | 관리 서버·HR 서비스 계약                 | Bean 이름 설정으로 교체할 수 있는 범위              | Medium         | R3    | P2   | OPEN    | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-005 | 관리 서버 JpaConfig·프로필             | 테넌트 선택 경로와 Hibernate 설정의 불일치          | Medium (잠재)    | R2    | P2   | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-006 | CMS 및 비예외 도메인 모델                | compOid의 전달과 DB 조건을 구분할 필요            | Medium (잠재)    | R3    | P2   | RECHECK | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-007 | 루트 및 소비 모듈의 Gradle 설정           | 플랫폼 BOM과 개별 버전 지정의 병행                 | Medium         | R2    | P2   | OPEN    | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-008 | 서버 GraphQL 및 스키마 엔티티 모듈         | 공개 계약의 하위 호환성 검증 범위                   | Medium         | R2    | P2   | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-02-009 | now-cm-gen                      | 생성 테스트의 Gradle 격리 및 경로 검증             | Medium (잔여 검증) | R3    | P2   | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md)       |
| F-03-002 | now-cm-data                     | 일괄 교체와 단건 추가의 중복 키 정책 차이 (기존 DATA-01) | Medium         | R2    | P2   | OPEN    | [03 품질](projects/now-cm/03-project-quality.md)        |
| F-04-001 | now-cm-passwd·관리 서버             | 비밀번호 신규 저장에 레거시 인코더가 기본 선택됨           | High           | R3    | P1   | OPEN    | [04 보안·무결성](projects/now-cm/04-security-integrity.md) |
| F-05-002 | now-cm·소비 서버                    | 단일 스키마 검증 보강, 두 회사 격리 등 핵심 통합 공백      | High (검증 공백)   | R3    | P1   | PARTIAL | [05 테스트·운영](projects/now-cm/05-test-operation.md)     |
| F-05-014 | now-cm-web-http-client          | 테스트 컴파일 클래스패스에 SLF4J API 누락           | Medium         | R2    | P1   | OPEN    | [05 테스트·운영](projects/now-cm/05-test-operation.md)     |
| F-06-001 | now-cm-gen                      | 생성 템플릿의 주입 이름이 Java 규칙과 다름            | Medium         | R4    | P1   | OPEN    | [06 AI 기준](projects/now-cm/06-ai-reference.md)        |
| F-06-005 | 공통 검증 체계                        | 모듈 테스트는 있으나 merge 시 필수 검증 근거 부족       | High (검증 공백)   | R3    | P1   | PARTIAL | [06 AI 기준](projects/now-cm/06-ai-reference.md)        |

## 개선 순서 및 재평가

| 순서 | 원인 → 영향 | 필요한 조치와 완료 기준 | 단계 |
|---|---|---|---|
| 기준 코드 사용 전 · P1 | F-04-001 passwd 기본값 → 신규 계정 | 신규 저장 방식과 기존 형식 검증을 분리하고 합성 계정의 생성·로그인·이관을 확인한다. | 04 shared 및 login |
| 기준 코드 사용 전 · P1 | F-05-014 테스트 의존성 → HTTP 클라이언트 변경 | 테스트 컴파일에 SLF4J API를 제공하고 동일 필터 및 모듈 일반 테스트를 재실행한다. | 05 now-cm |
| 기준 코드 사용 전 · P1 | F-06-001 생성 템플릿 → 다음 생성물 | 템플릿과 주입 명명 규칙을 맞추고 무쓰기 렌더링 대조에서 대표 엔티티를 확인한다. | 06 now-cm |
| 운영 전 검증 · P1 | F-05-002·F-02-005 → 관리 서버 및 모든 테넌트 소비자 | 두 테스트 회사의 스키마와 권한, 요청 간 전환, 실패 후 연결 재대여를 검증한다. | 04 shared → 05 shared |
| 신뢰성 강화 · P2 | F-03-002 입력 중복 → 로컬 적재 소비자 | 중복 정책을 명문화하고 단건·일괄·실패 후 상태 계약을 테스트한다. | 03·05 now-cm |
| 장기 개선 | F-02-003·007·008 → GraphQL·빌드 소비자 | 실제 SDL·이전 질의 호환, 대표 런타임 의존성, CI 산출물과 정상 롤백 근거를 연결한다. | 05·06 shared |

**AI 참고 범위.** 액션 등록과 검증기의 실패 전파, UI25d 리소스 정리는 관련 테스트와 함께 참고할 수 있다. 원격 트리 저장소는 잠금·루트 이동을 요구하는 기능에 적용할 수 없고, 기존 비밀번호 기본값과 생성 템플릿은 위 완료 조건을 충족한 뒤 재평가한다. 심각도와 복제 위험은 독립적으로 판정했다. [06 AI 기준](projects/now-cm/06-ai-reference.md)

실행 명령·환경·실패 원인은 [05 테스트·운영](projects/now-cm/05-test-operation.md)에 기록했다. 실제 배포·외부 서비스·성능 측정과 업무 도메인별 03~06은 미수행이다. 다음 순서는 `$evaluate 2026-12-12 04 shared`다.
