# GitHub #83 · 채팅 공개 계약과 모듈 경계

[NowOne/now-gen #83](https://github.com/NowOne/now-gen/issues/83) · [채팅 1차 PRD](../../../docs/requirements/chat.md) · CHAT-06·07·08 기반 계약 · 2027-01-02

**판정** · #83의 다섯 수락 조건을 확인했다. 검증 대상은 `9ff2180`에서 분기한 `local/task83`의 미커밋 작업 트리다. Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2를 사용했다.

## 수락 조건과 결과

| 조건 | 검증한 결과 |
|---|---|
| 변경 전 상태 | `checkArchitectureLayout`에서 기존 content의 approval 역할이 허용 목록에 없어 실패했다. 후속 `checkComponents`는 실행되지 않았다. `--continue`로 별도 실행된 기존 클래스 의존성 검사는 통과했다. CMS·HR의 승인 연결 및 결재의 저장 계약을 각각 해당 업무의 실제 의존 경로에만 허용했다. |
| 모듈과 의존 방향 | [네 모듈](../../../docs/ref/now-chat.md)을 등록했다. api에는 다른 프로젝트 의존이 없고 업무와 JPA는 각각 api에 의존한다. 스타터에서 기본 업무와 JPA를 조립한다. 채팅 코어의 JPA·웹·솔루션 타입과 앱·시험 모듈 역참조 검사를 통과했다. |
| 공개 계약 | 구현 전에는 계약 타입이 없어 시험 컴파일이 실패했다. [서비스 시험](../../../components/chat/application/src/test/java/com/nowone/chat/service/impl/DefaultChatServiceTest.java) 7건이 통과했다. 개설 자격, 미인증·비참여자, 빈 입력·미지원 버전·자기 응답, 최초 답 보존, 동일 요청 재사용과 내용 충돌을 확인했다. 메시지 100번에서 80번 카드의 변경 105를 조회하고 상한을 고정해 구간을 전달했다. |
| 저장 경계와 교체 | [DBML](../../../database/dbml/chat.dbml)과 [매핑](../../../docs/ref/db-chat.md)을 대조했다. [H2 시험](../../../components/chat/persistence-jpa/src/test/java/com/nowone/chat/persistence/jpa/ChatSchemaTest.java) 1건에서 중복 키와 다른 방·참여자를 참조한 쓰기가 거절됐다. [스타터 시험](../../../components/chat/starter/src/test/java/com/nowone/chat/starter/ChatAutoConfigurationTest.java) 3건에서 인증·저장소 대역과 실제 JDBC 트랜잭션을 사용했다. 커밋한 질문과 답의 신호만 105, 106 순으로 전달됐다. 롤백은 신호가 없었고 기본 서비스·알림·카드 교체 시 중복 빈이 없었다. |
| 최종 검사 | 배치와 의존성 검사에서 업무 10개, Java 모듈 103개, BOM 97개, 참조 303개를 확인했다. 클래스 경계 14건과 빈 의존성 1건이 통과했다. 채팅 시험 11건과 의존성 시험 15건 모두 실패·오류·건너뜀 0건이다. |

## 재현 방법

작업 트리 루트에서 아래 명령을 각각 실행한다. 문서 검사에는 저장소의 Python 문서 의존성과 UI 잠금 파일 기준 의존성이 필요하다.

```powershell
.\gradlew.bat --offline checkArchitectureLayout checkComponents :now-quality:qualityArchitecture "-Pdomain=all"
.\gradlew.bat --offline :now-chat-api:build :now-chat-application:build :now-chat-persistence-jpa:build :now-chat-starter:build --rerun-tasks
.\gradlew.bat --offline qualityFull "-Pdomain=chat"
python -X utf8 -B tools/verification/test_docs_contracts.py
python -X utf8 -B tools/verification/check-docs.py
python -X utf8 -B docs/tools/java.py --check
```

네 모듈 빌드와 포맷 검사를 통과했다. 별도 품질 검사에서 같은 채팅 시험 11건을 다시 실행했다. 관리자 기본 조립에는 채팅을 추가하지 않았다. 독립 스타터가 직접 참조하는 자기 업무 저장소도 DBML과 대조하도록 검사 범위를 넓혔다. 문서 계약 시험 17건 통과, 전체 문서 오류 0건, Java 색인 일치를 확인했다.

## 검증 범위

실제 회사별 저장소 구현과 두 호스트의 로그인·첫 대화는 [#84](https://github.com/NowOne/now-gen/issues/84), DB 동시 쓰기와 전송 재시도는 [#85](https://github.com/NowOne/now-gen/issues/85)에서 검증한다. 이번 시험은 실제 채팅 저장소나 브라우저를 동작시킨 결과가 아니다. [#82](https://github.com/NowOne/now-gen/issues/82)의 S01~S15, 전체 앱 빌드, Native Image와 운영 DB 검증은 이번 통과 건수에 포함하지 않았다.
