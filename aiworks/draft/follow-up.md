# 후속 제품 요구 56개 개발 계획안

2027-01-01 기준 · [제품 요구 검증표](../../docs/requirements/coverage.md) · [출시 기준](../../docs/requirements/release.md) · [업무 모듈 의존 방향](../../docs/design/architecture.md#업무-모듈의-의존-방향)

## 실행 순서

첫 목표는 **HR 프로필 한 필드의 변경 요청을 권한 있는 다른 사용자가 승인하고, 같은 요청을 다시 처리해도 한 번만 반영하는 것**이다. 이와 병행해 CMS 예약 발행과 웹훅을 공통 실행 방식에 연결한다. 이 두 경로로 공통 기능의 실제 소비자를 먼저 확보한다.

| 순서 | 우선순위와 결과 | 부분 | 미구현 | 합계 |
|---|---|---:|---:|---:|
| 1 | 최우선 · 보호 규칙과 실행 계약 | 3 | 5 | 8 |
| 2 | 우선 · 실행 안정성과 버전 관리 | 12 | 5 | 17 |
| 3 | 우선 · 업무 적용과 일괄 처리 | 5 | 7 | 12 |
| 4 | 확장 · 데이터 수명과 편집 도구 | 6 | 6 | 12 |
| 5 | 확장 · 대시보드 | 4 | 2 | 6 |
| 6 | 장기 · 독립 동적 모델 | 0 | 1 | 1 |

순서는 착수 권장 순서다. 앞 단계 전체가 끝나기를 기다리지 않고 아래 선행 조건을 충족한 작업부터 진행한다. 번호는 제품 요구 번호다. 화살표 왼쪽의 기능을 먼저 확보하며, ‘연동’은 해당 기능을 붙일 때만 필요한 조건이다. 각 행은 개발 묶음으로, 한 번에 구현할 이슈 크기는 첫 소비자와 검증 가능한 동작을 기준으로 더 나눈다. 이번 계획은 1.0 출시 대상과 제품 명세의 단계·중요도를 바꾸지 않는다.

## 재사용할 코드와 경계

- **승인**은 [CMS 심사](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java)의 자기 승인 차단·반려·리비전 보호를 먼저 시험으로 고정한다. [HR 승인 연결 지점](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java)을 첫 외부 소비자로 삼는다. 공통 모듈은 요청·결정·증빙을 관리하고, 실제 프로필 변경과 [발행 정책](../../components/content/application/src/main/java/com/nowone/cms/service/impl/CmsPublicationPolicy.java)은 각 업무가 소유한다. CMS 관리자 즉시 발행 예외를 공통 정책에 옮기지 않는다.
- **예약과 배치**는 [예약 발행](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentPubEventService.java)의 선점·만료 처리와 [웹훅](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsWebhookEventService.java)의 재시도·지연 시험을 재사용한다. 배치는 직접 실행 가능하게 만들고 스케줄러에서 같은 실행 인터페이스를 호출한다. 기존 워커와 신규 워커가 한 작업을 동시에 소유하지 않게 작업별로 전환한다.
- **파일과 알림**은 [파일 버전·해시 비교](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java)와 [알림 발송함](../../adapters/messaging/spring/src/main/java/com/nowone/cm/event/impl/JdbcNoticeCenter.java)을 유지한다. 원본 접근 권한과 변환물 권한, 전달 성공과 사용자 확인을 각각 시험한다.
- **화면**은 [A2UI 스키마](../../ui/runtime/src/schema.ts), [패널 조회](../../ui/runtime/src/Panel.tsx), [편집 폼](../../ui/runtime/src/domain/Editor.tsx), [기존 선택기](../../ui/runtime/src/domain/Picker.tsx)를 확장한다. 화면별 명령·권한 처리 복제를 피하고 서버가 실행 직전 권한을 다시 검사한다.
- **조립**은 다른 업무의 공개 API만 참조하고 구현 선택은 실행 앱에 둔다. 새 선택 기능이 없는 단일 서버에서도 기존 로그인·HR·CMS가 동작해야 한다. 필수 인증이나 승인을 설정했는데 제공자가 없으면 해당 동작을 거절한다. 분산 스케줄러, 배치 엔진, 동적 모델 저장 기술은 지금 확정하지 않는다.

## 개발 묶음별 선행 조건과 시험

각 요구 번호에서 현재 구현 근거와 남은 범위를 확인할 수 있다. 아래 시험은 첫 통합 시 확인할 핵심 사례다. 요구 원문의 나머지 조건도 검증한 뒤에만 충족으로 바꾼다.

### 1. 최우선 · 보호 규칙과 실행 계약

| 요구 번호 | 개발 순서 | 선행 조건과 연동 시점 | 첫 통합 시험 |
|---|---|---|---|
| [024](../../docs/requirements/coverage.md#req-024) | MFA 연동 통로 | [REQ-024](../../docs/requirements/product-01.md#req-024--mfa-기본-연동-인터페이스) · [GitHub #26](https://github.com/NowOne/now-gen/issues/26) · 기존 TwoFactorInterService 호출부와 호환성을 확인한다. | 자체 로그인과 업무 서비스에서 독립 호출을 확인한다. 별도 Spring Security 소비자 시험에서 같은 인터페이스를 생성자로 주입한다. |
| [081](../../docs/requirements/coverage.md#req-081) · [131](../../docs/requirements/coverage.md#req-131) | 입력 보호와 정밀도 | HR 변경 비교와 지역별 표시 함수에서 각각 시작 | 원본 불명 입력은 덮어쓰지 않는다. 계산·저장·표시 반올림을 경계값으로 구별한다. |
| [027](../../docs/requirements/coverage.md#req-027) | 보존 정책 | 기존 감사·이력, 임시 첨부 정리 경로 조사 | 보존 명령이 있는 자료는 만료돼도 파기 대상에서 빠진다. 모의 실행으로 대상만 확인한다. |
| [070](../../docs/requirements/coverage.md#req-070) · [071](../../docs/requirements/coverage.md#req-071) | 내장 실행과 작업 등록 | 기존 CMS 워커 → 등록 작업과 허용 인수 정의 | 허용한 작업만 예약한다. 임의 스크립트·미등록 인수는 거절한다. |
| [141](../../docs/requirements/coverage.md#req-141) · [153](../../docs/requirements/coverage.md#req-153) | 승인 요청과 적용 정책 | HR 프로필 승인 설정과 CMS 심사 규칙 비교 | 회사별 정책 허용 범위를 검사하고 필수 승인이 빠진 직접 변경을 거절한다. |

### 2. 우선 · 실행 안정성과 버전 관리

| 요구 번호 | 개발 순서 | 선행 조건과 연동 시점 | 첫 통합 시험 |
|---|---|---|---|
| [073](../../docs/requirements/coverage.md#req-073) · [074](../../docs/requirements/coverage.md#req-074) · [072](../../docs/requirements/coverage.md#req-072) | 선점·복구·누락 일정 | 070·071 → 073 → 074, 072는 별도 진행 | 중복 선점·장애 재시작·항목 실패·일정 누락을 재현하고 정책별 실행 횟수와 대기 한도를 확인한다. |
| [076](../../docs/requirements/coverage.md#req-076) · [075](../../docs/requirements/coverage.md#req-075) · [078](../../docs/requirements/coverage.md#req-078) | 배치 처리와 대상 식별 | 081 → 078, 076 → 075. 예약 연동은 071·073·074 | 묶음 실패와 재개 시 중복 저장이 없고, 복합 키와 쓰기 모드별 결과가 맞으며 사전 검증은 데이터를 바꾸지 않는다. |
| [142](../../docs/requirements/coverage.md#req-142) · [151](../../docs/requirements/coverage.md#req-151) · [152](../../docs/requirements/coverage.md#req-152) | 버전 고정과 중복 방지 | 141·153, 변경 비교는 081 | 대기 중 운영 원본이 유지된다. 같은 대상의 중복 요청을 막고 독립 변경만 병행한다. |
| [143](../../docs/requirements/coverage.md#req-143) · [154](../../docs/requirements/coverage.md#req-154) · [150](../../docs/requirements/coverage.md#req-150) | 승인 권한·정책·증빙 | 141·153과 기존 권한·감사 API, 버전 연결은 142 | 자기 승인과 권한 회수 후 실행을 차단한다. 요청 당시 정책과 실제 결정자를 추적한다. |
| [053](../../docs/requirements/coverage.md#req-053) · [066](../../docs/requirements/coverage.md#req-066) | 파일 버전과 알림 양식 | 각각 기존 파일·알림에서 독립 착수 | 새 버전 등록 후에도 고정본과 시점 참조가 유지된다. 회사별 양식과 시험 발송·복원을 검증한다. |
| [120](../../docs/requirements/coverage.md#req-120) · [130](../../docs/requirements/coverage.md#req-130) · [134](../../docs/requirements/coverage.md#req-134) | 선택·표시·조건부 입력 | 선택기와 편집 폼은 즉시 착수, 숫자 표시는 131 연동 | 페이지 간 선택·제외, 통화 표시, 조건 변경에 따른 숨김·필수·계산 규칙을 검증한다. |

### 3. 우선 · 업무 적용과 일괄 처리

| 요구 번호 | 개발 순서 | 선행 조건과 연동 시점 | 첫 통합 시험 |
|---|---|---|---|
| [144](../../docs/requirements/coverage.md#req-144) · [145](../../docs/requirements/coverage.md#req-145) · [147](../../docs/requirements/coverage.md#req-147) · [148](../../docs/requirements/coverage.md#req-148) | 결정·반영·취소 | 142·143·150~154 → 144·145 → 147 → 148. 예약 반영은 070~074 연동 | 정족수·반려·재요청을 확인한다. 승인 후 반영 실패를 구분하고 재실행·철회·보상이 중복되지 않는다. |
| [068](../../docs/requirements/coverage.md#req-068) · [146](../../docs/requirements/coverage.md#req-146) · [149](../../docs/requirements/coverage.md#req-149) | 알림 확인·기한·승인함 | 068은 066, 149는 141·143·150, 146은 068·072·074와 승인 상태 연동 | 읽음과 승인을 분리한다. 기한 초과 시 자동 승인 없이 보고·재배정하고 다른 회사 요청을 노출하지 않는다. |
| [077](../../docs/requirements/coverage.md#req-077) | 파일 입출력 | 075·076·078과 081·131, 비동기는 070~074 연동 | XLSX·CSV 왕복 시 권한과 정밀도를 보존한다. 오류 행을 식별하고 사전 검증 중 저장하지 않는다. |
| [122](../../docs/requirements/coverage.md#req-122) · [121](../../docs/requirements/coverage.md#req-121) | 일괄 실행 | 120 → 122 → 121, 실행은 075·076, 승인 대상은 153·147 연동 | 조회 이후 권한이 바뀐 행을 다시 판정한다. 제외한 행을 처리하지 않고 유효 대상과 결과를 대조한다. |
| [105](../../docs/requirements/coverage.md#req-105) · [108](../../docs/requirements/coverage.md#req-108) | 캐시 운영과 코드 배포 | 기존 캐시 무효화·코드 서비스에서 독립 착수, 108은 081 연동 | 초기화 대상에서 인증 토큰을 빼고 감사를 남긴다. 코드 재배포 후 허용된 운영 변경을 보존한다. |

### 4. 확장 · 데이터 수명과 편집 도구

| 요구 번호 | 개발 순서 | 선행 조건과 연동 시점 | 첫 통합 시험 |
|---|---|---|---|
| [113](../../docs/requirements/coverage.md#req-113) · [029](../../docs/requirements/coverage.md#req-029) | 트리 복원과 영구 삭제 | 113은 삭제 묶음 식별부터 시작. 029는 027·073·074·144·147·150과 복원 시험 후 연결 | 같은 삭제 묶음만 원위치나 대체 위치에 복원한다. 이중 승인 미달·보존 명령·보류 상태에서는 파기하지 않는다. |
| [055](../../docs/requirements/coverage.md#req-055) · [058](../../docs/requirements/coverage.md#req-058) · [060](../../docs/requirements/coverage.md#req-060) | 중복 저장 방지·공유·변환 | 053과 기존 접근 검사, 변환 재시도는 074 연동 | 같은 해시라도 회사 간 권한이 섞이지 않는다. 외부 공유 차단과 원본 권한 회수 후 변환물 접근 거부를 확인한다. |
| [034](../../docs/requirements/coverage.md#req-034) · [035](../../docs/requirements/coverage.md#req-035) | 사용자 필드와 변경 관리 | HR 속성 → 034 → 035. 변경 승인은 142·147·154, 폼은 134 연동 | 허용 필드만 추가한다. 저장값·검색·이력 영향 검토와 승인 전에는 유형 변경을 적용하지 않는다. |
| [168](../../docs/requirements/coverage.md#req-168) · [140](../../docs/requirements/coverage.md#req-140) | 편집 복구와 단계형 폼 | 168은 기존 편집기, 140은 134와 초안 복원 경로 | 붙여넣기 한 번을 한 작업으로 되돌리고 비밀값을 남기지 않는다. 분기·중단 후 유효한 단계만 복원한다. |
| [169](../../docs/requirements/coverage.md#req-169) · [170](../../docs/requirements/coverage.md#req-170) · [171](../../docs/requirements/coverage.md#req-171) | 단축키·명령·즐겨찾기 | 169 → 170, 171은 메뉴 권한과 개인 설정에서 독립 착수. 승인 명령은 153 연동 | 한글 입력과 모달을 보호한다. 동일 명령은 같은 권한·확인 절차를 거치고 권한 회수 후 즐겨찾기로 실행할 수 없다. |

### 5. 확장 · 대시보드

| 요구 번호 | 개발 순서 | 선행 조건과 연동 시점 | 첫 통합 시험 |
|---|---|---|---|
| [156](../../docs/requirements/coverage.md#req-156) · [158](../../docs/requirements/coverage.md#req-158) · [159](../../docs/requirements/coverage.md#req-159) · [160](../../docs/requirements/coverage.md#req-160) | 위젯 정의·갱신·실패·조건 연결 | 기존 위젯과 130 → 156 → 158 → 159. 160은 156 이후 병행 | 일부 조회 실패가 다른 위젯을 막지 않는다. 권한 회수 시 결과를 지우고 순환·중복 조회를 차단한다. |
| [157](../../docs/requirements/coverage.md#req-157) · [155](../../docs/requirements/coverage.md#req-155) | 배치와 대시보드 조립 | 156 → 157, 157~160 → 155. 승인·알림 위젯은 149·068 설치 시 연동 | 필수 배치와 개인 변경을 병합하고 충돌·초기화·권한 회수를 확인한다. 선택 모듈 없이 기본 위젯이 동작한다. |

### 6. 장기 · 독립 동적 모델

| 요구 번호 | 개발 순서 | 선행 조건과 연동 시점 | 첫 통합 시험 |
|---|---|---|---|
| [036](../../docs/requirements/coverage.md#req-036) | 선택형 동적 모델 | 034·035의 변경 이력과 실제 사용 사례 평가 후 저장 방식 결정 | 별도 설치·제거해도 정적 모델의 빌드·조회·저장과 기존 솔루션이 유지된다. |

## 첫 개발 주기에 만들 결과

1. **보호 규칙** — 024는 순수 Java 인터페이스와 요청·결과 타입까지만 개발한다. 의존 방향은 소비자 → MFA 계약으로 고정한다. 계약 모듈의 컴파일·실행·테스트 클래스패스에 Spring Security가 직접·전이 의존성으로 들어오지 않는지 검사한다. 기존 SecurityAuthenticationProvider는 선택 소비자로만 다루고 별도 소비자 시험에서 테스트용 구현체를 주입한다. 미사용 시 기존 로그인 유지, 요청 시 성공·실패·만료 결과 전달, 제공자 미연결 시 사용 불가와 필수 동작 차단을 확인한다. 실제 인증 제공자 선정·연동, 인증값 검증과 역할별 강제 정책은 제외한다. 081은 HR의 잠금 후 재조회 방식을 공통 코드 수정에도 적용해 두 사용자의 충돌을 재현한다.
2. **승인** — HR 한 필드로 141·153 → 142·151·152 → 143·154·150 → 144·145·147의 최소 동작을 잇는다. 한 명 승인과 반려부터 검증한다. 정족수·비율·예약·보상은 후속 확장으로 남겨 둔다. CMS 심사·예약·즉시 발행 시험이 모두 유지돼야 한다.
3. **예약** — 070·071에서 CMS 웹훅 한 종류를 등록하고 073·074의 선점·재시도를 연결한다. 두 실행자가 동시에 접근하거나 처리 중 종료돼도 중복 반영하지 않는지 확인한다. 문제가 생기면 신규 워커를 중지하고 처리 중인 작업을 대조한 후 기존 워커로 복귀한다.
4. **다음 주기 진입** — 131의 소수 경계값과 027의 보존 명령을 테스트 데이터로 확정한다. 보존 기간, 승인자 지정 등 업무별 정책값이 필요한 항목은 적용 전에 결정한다. 그동안 외부 발송이나 실제 파기 없이 검증한다.

## 완료와 전환

- 부분 구현 30개는 기존 동작을 회귀 시험으로 먼저 보존하고 남은 조건을 실패 시험으로 추가한다. 미구현 26개는 첫 소비자의 성공·거절·재시도 사례부터 작성한다. 회사 간 접근 차단, 권한 회수와 실패 시 원본 보존을 포함한다.
- 스케줄러는 내장 실행부터 분산·외부 연동까지, 배치는 분할 처리부터 재개·병렬까지, 대시보드는 기본 위젯부터 고급 위젯까지 제품 원문의 단계별 범위를 추적한다. 첫 통합 성공만으로 요구 전체를 완료 처리하지 않는다.
- 각 묶음에서 최소 설치와 선택 모듈 설치를 비교한다. 의존성·빈 변경 시 OpenJDK와 GraalVM Native Image 영향을 확인하고 실행한 구성만 기록한다. 기존 CMS·HR 데이터는 전환 전후의 공개본·권한·처리 건수를 비교한다.
- [수락 조건 등록 방법](../../docs/requirements/README.md#prd-자동-갱신)에 따라 조건별 소스와 시험을 연결한다. 구현 상태 변경과 출시 범위 변경을 분리한다. 제외 5개와 1.0 최종 판정은 이 계획에 포함하지 않는다.
