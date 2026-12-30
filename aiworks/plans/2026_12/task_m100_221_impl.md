# 구현계획서 v1 — #221 메시지 MAC·생성 시각 검증 정책 명시 (CRY-04)

- [GitHub NowOne/now-msa #221](https://github.com/NowOne/now-msa/issues/221) · `V1.0.0 (m100)` · Full / HIGH · BUG_FIX, SECURITY, TEST.
- 2026-12-08 KST · `local/task221` · 기준 `a763bf7fca4176d8ffc5e9ccf480fcaa8b8211df`.
- [수행계획 v1](task_m100_221.md)의 SHA-256은 `35eab2bc0b10b1c2ef6a2600e76ccdaa0073568e7ee76b9ef223b2242ad56dc4`다. 사용자 원문 `batch 모드 승인`은 D1~D8 정책과 Stage 1~3에 해당한다.
- 현재 IMPL_PLAN_DRAFTED. **이 버전·소스 변경·검증 실행·Stage 커밋은 별도 승인 대기**이며 기준선도 실행하지 않는다.

## §1. 운영 코드 설계

### Stage 1: MAC 발급·호환 검증

1. `DefaultMsgCryptoService.msgEncrypt`의 기존 `isMac`을 새 `MsgEncrypt.Builder.isMac(boolean)`에 전달한다. 빌더 기본 false, 인스턴스에 복사한다. 서비스 서명과 기존 msgDecrypt의 호환 기본값은 유지한다.
2. `MsgEncrypt`는 공통 내부 본문 암호화 경로를 두고 `encrypt()`에서 직접 호출한다. 완성된 `enc_d_a`에 MAC을 계산하여 `enc_d_a_m`에 넣은 뒤 기존 RSA 키 봉투 처리를 한다. true이면 발급, false이면 생략한다. `encryptString()`은 MAC 요청 시 본문 암호화 전 CRYPTO_ERROR, 무MAC이면 기존 형식을 유지한다. MAC 발급 인코딩은 BASE64URL·BASE64·HEX다. NONE·BASE62는 현 유틸에서 텍스트 처리로 떨어지므로 요청 시 CRYPTO_ERROR로 거부하고 암묵 대체하지 않는다. 기존 무MAC·호환 읽기에는 이 새 검사를 적용하지 않는다.
3. `AbstractMsgCrypt`에서 발급·검증이 전체 ciphertext:iv 문자열 UTF-8, 설정 macAlgo, 기존 CryptoParam 유효 키 처리를 공유한다. 데이터 키는 사본만 전달한다. 파라미터 생성 실패까지 키 사본·파라미터·결과·디코드 버퍼를 정리하며 미사용 키 유래 IV를 만들지 않는다. MessageDigest.isEqual을 유지하고 기존 checkVerifyMac 보호 메서드 서명·isThrow=false 반환 계약을 보존한다.
4. 호환 모드는 기존 StringCheck.isEmpty의 null·빈 값·trim 후 빈 값을 생략으로 본다. 비어 있지 않은 MAC은 한 번 디코딩한다. BASE64 계열 디코드 IllegalArgumentException, 잘못된 HEX의 null, MAC 불일치는 VERIFY_MAC_INVALID(isThrow=false이면 false)로 처리한다. 디코드만 좁게 정규화하며 HMAC 설정·키·제공자 오류를 모두 잘못된 MAC으로 바꾸지 않는다.
5. 입력을 새 진단에 반향하지 않는다. 변경 경로의 기존 송신 암호문·암호화 키와 수신 키 봉투 출력은 제거한다. 부분 봉투·키를 실패 진단에 남기지 않는다. 관련 원본은 DefaultMsgCryptoService.java:104–131, MsgEncrypt.java:198–259, AbstractMsgCrypt.java:154–193, MsgDecrypt.java:171–199, CryptoParam.java:105–139,292–295다.

### Stage 2: 수신자 보호·신선도

1. MsgDecrypt.Builder에 requireMac·requireFreshness 기본 false와 maxFutureSkewSeconds(int) 기본 30을 추가한다. 기존 dataValidTime(int)은 기본 120초다. 정책을 인스턴스에 복사하며 신뢰된 수신 코드가 결정한다. DefaultMsgCryptoService.msgDecrypt에는 보호 옵션을 연결하지 않는다.
2. 둘 중 하나가 true이면 보호 경로다. 보호 빌더는 호출자가 명시한 비어 있지 않은 blockAlgo를 요구한다. 기존 호환 빌더의 생략·공백 기본값은 유지한다. 보호 모드는 AES_GCM_NOPAD·ARIA_GCM_NOPAD·AES_CBC_PKCS5·ARIA_CBC_PKCS5만 허용하고 CBC는 requireMac=true가 필수다. requireFreshness에서는 유효 기간 양수·미래 허용 0 이상을 요구한다. 설정 위반은 build()에서 키 해제 전에 입력을 반향하지 않는 CRYPTO_ERROR다. 실제 제공자 지원 여부는 기존 제공자가 판정하며 JDK ARIA는 기존처럼 실패한다. 코어에서 BC 구현 참조·제공자 전환·재시도는 하지 않는다.
3. decrypt()와 decryptString()은 같은 MAC 검사 경로를 사용한다. 필수 MAC 누락·공백은 VERIFY_MAC_INVALID, 제공된 값은 Stage 1 검사를 거친다. 통과 후에만 본문을 복호화한다. 기존 선행 RSA 키 해제와 본문 복호화를 구별한다. 유효 MAC이 있어도 GCM 인증은 제공자가 반드시 수행한다.
4. 맵 신선도는 본문 인증 뒤 반환 전에 확인한다. 기존 JSON 정수·10진 정수 문자열의 long epoch 밀리초를 사용한다. 보호 경로에서 시각 누락·공백·형식 오류·만료·과도한 미래는 HTTP_CALL_TIME_OUT이다. 시각 NumberFormatException만 입력 반향 없는 시간 오류로 변환한다. Gson 맵 변환이 JSON 오류로 실패하면 보호 맵에서만 보조 JsonUtil.toObjectMap 검사로 tgentme의 객체·배열을 식별해 시간 오류로 바꾼다. 다른 JSON 오류는 보존하며 정상 맵은 두 번 파싱하지 않는다.
5. DateUtil.currentTime()을 한 번 읽어 Instant로 바꾸고 minusSeconds·plusSeconds로 오버플로 없이 비교한다. 양쪽 경계값은 허용하고 1ms 밖은 거부한다. 호환 맵은 빈 시각 생략·dataValidTime<=0 비활성화·미래 상한 없음·기존 비어 있지 않은 시각의 구문 검사 순서를 유지한다. 보호 decryptString()에서 requireFreshness=true이면 본문 복호 전 잘못된 API 조합인 CRYPTO_ERROR다. 문자열에 임의 시각을 넣거나 필수 검사를 생략하지 않는다.
6. 정책 진입점은 decrypt()/decryptString()이며 상속된 저수준 도우미·getKeyBundle은 보호 판정이 아니다. 송신자가 기존 tgentme를 넣는다. 신선도 창은 단회성을 보장하지 않고 업무 경계의 인증 후 원자적 요청 식별자·멱등 소비가 필요하다. 기존 봉투·알고리즘·키 파생·일반 파서는 개편하지 않는다.

### Stage 3: MVC 호환·가이드

기존 AbstractHttpDataCryptoServiceTest에 실제 DefaultMsgCryptoService.msgEncrypt(..., true, true).encrypt()의 합성 송신→REST 수신을 추가한다. 기본 ARIA-GCM·SHA256·BASE64URL, 임시 RSA·대칭키와 모의 Servlet을 사용한다. SDK 형태 enc_d_a·encsymka·enc_d_a_m을 전달하고 tgentme는 추가하지 않는다. 정상 복원과 잘못된 MAC의 VERIFY_MAC_INVALID, 요청 키 번들 정리를 확인한다. 기존 #207 REST/GraphQL 회귀를 보존하며 운영 웹·SDK·브라우저·서버 설정은 변경하지 않는다.

crypto-runtime-verification.md에 #221 절만 추가해 발급 필드 변화, 보호 빌더·모드, 시간·문자열·오류, MAC 범위·한계, 단회성 및 외부 소비자 전환 책임을 기록한다. 이번 변경으로 배포의 엄격 검증이 켜졌다고 보고하지 않는다.

## §2. 집중 계약 테스트

신규 `com.nowone.cm.crypto.MsgProtectionPolicyTest`는 합성 자료와 실제 제공자로 공개 메시지 경계를 검증한다. DateUtil.currentTime()만 같은 스레드 try-with-resources 정적 Mockito 대역으로 고정한다. 운영 Clock·추가 인터페이스·전역 제공자 등록은 추가하지 않는다.

| Stage | 검증 |
|---|---|
| 1 | isMac true/false 발급 차이, 공개 서비스→RSA 키 해제→읽기 왕복, 무MAC 문자열 호환, MAC 요청 문자열 조기 거부. 독립 JCA Mac으로 SHA256/BASE64URL·SHA512/BASE64 태그를 대조하고 독립 호환 MAC 수신을 확인한다. 잘못된 BASE64·HEX·불일치·암호문/IV 변조·누락/공백을 구분한다. |
| 1 | 별도 MAC 없음 및 합성 키로 재계산한 유효 MAC이 있는 경우의 GCM 태그 변조를 모두 거부한다. 잘못된 MAC은 실제 제공자 위임 스파이에서 본문 CryptoService.decrypt(CryptoParam) 호출 0회로 단언하며 RSA 키 해제 호출과 구분한다. |
| 2 | JDK AES-GCM, BC AES-GCM, BC ARIA-GCM, JDK AES-CBC/PKCS5, BC AES-CBC/PKCS5, BC ARIA-CBC/PKCS5 왕복. 보호 CBC 필수 MAC, GCM MAC 필수/선택과 태그 보존, 지원 밖·잘못된 설정·JDK ARIA 실패를 확인한다. |
| 2 | 양 경계·밖 1ms, 유효 기간 변경·미래 허용 0, 누락·공백·비정수·객체/배열·Long 극단값·범위 밖, 큰 유효 기간의 정수 오버플로 방지를 검증한다. 호환 시각 생략·비활성화·미래 허용과 보호 문자열 조기 거부, MAC만 요구한 문자열 수락·거부도 구분한다. |
| 3 | 기존 MVC 클래스 회귀 및 신규 MAC 송신→기존 REST 검증을 실행한다. |

값 비교는 불리언, 오류는 코드·필요 원인 타입·호출 횟수로 단언한다. 키·태그·봉투·평문을 실패 진단에 출력하지 않는다. 테스트 소유 버퍼·인스턴스·키 번들을 finally로 정리한다. 정적 대역·오프라인 런타임이 실패하면 의존성·전역 코드 우회 없이 중단한다.

## §3. 변경 파일·커밋

전체 경로는 수행계획 §5의 14개에 한정한다. 운영 파일의 접두어는 `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/`다.

| Stage | 변경 |
|---|---|
| 1 | service/impl/DefaultMsgCryptoService.java, msg/MsgEncrypt.java, msg/AbstractMsgCrypt.java, msg/MsgDecrypt.java(봉투 진단 제거만), BC MsgProtectionPolicyTest.java, aiworks/working/2026_12/task_m100_221_stage1.md |
| 2 | msg/MsgDecrypt.java, BC MsgProtectionPolicyTest.java, aiworks/working/2026_12/task_m100_221_stage2.md |
| 3 | MVC AbstractHttpDataCryptoServiceTest.java, docs/manual/security/crypto-verification.md, aiworks/working/2026_12/task_m100_221_stage3.md |

부모가 diff·새 XML·종료 코드·로그·보고서·경로를 대조한 뒤 해당 Stage 파일만 스테이징해 성공 커밋 1개씩 만든다. 계획·todo·최종 보고·WSM·Graphify는 Stage 커밋에서 제외한다. Stage 합계 3커밋, 최종 문서가 별도 승인되면 추가 1커밋을 예상한다(총 4, 상한 6). 최종 결과·문서 커밋·통합·push·Issue 종료는 별도다.

## §4. 실행 순서와 증거

실행 승인 후 Worktree·HEAD·문서 해시·기존 초안 외 변경을 확인하고 Batch를 착수한다. 각 Gradle 실행마다 동일 명령에 먼저 --dry-run을 붙여 종료 0과 대상 밖 테스트·GenTest·게시가 없는 작업 그래프를 확인한 후 본 실행한다.

```bash
# A: JDK 기준·누적 회귀
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
# B: 변경 전 BC 기준
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest
# C: MVC 기준·누적 회귀
./gradlew --offline --console=plain :now-cm:now-cm-webmvc:test --rerun --tests com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest
# D: 변경 후 BC 기존·신규 정책
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.BouncyCastleGcmContractTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest
```

Stage 1은 변경 전 A→B→C 기준선을 보존한다(정적 테스트 후보 9·6·8, 실제 건수는 XML로 확정). 최소 수정·새 테스트를 함께 적용한 뒤 파일 한정 포맷→A→D→C→Graphify→검토를 한다. Stage 2·3도 변경→파일 한정 포맷→A→D→C→Graphify→검토 순이다. 고의 실패만 있는 Batch 단계를 만들지 않는다. 기존 건수 감소·필수 사례 미실행·신규 클래스 누락·실패·오류·건너뜀을 통과로 처리하지 않는다.

포맷은 기존 Palantir 설정으로 모듈별 `./gradlew --offline --console=plain :now-cm:<모듈>:spotlessJavaApply "-PspotlessIdeHook=<이번 Stage 모듈 Java 파일의 쉼표 구분 절대 경로>"`에 한정한다. 동일 dry-run·경로 대조를 선행하며 파일 한정 실패 시 광역 포맷·설정 변경을 하지 않는다. java-coding-standards·var 금지·명시 타입·생성자 클래스명 기반 이름·계약 설명·상세 테스트 주석을 적용한다.

승인된 OpenCode 임시 경로에 실행별 명령·시작/종료·직접 종료 코드·로그·시각 마커를 보관한다. 다음 실행 전에 새 TEST-<정규 클래스명>.xml을 복사하고 클래스 집합·마커보다 새 시각·건수·실패/오류/건너뜀·SHA-256을 확인한다. 수집기 이름은 validate_suites.py 등 표준 모듈을 가리지 않는 이름으로 하고 `python3 -I`로 격리한다. 캐시·기존 XML·다른 클래스 결과를 재사용하지 않는다.

각 Stage의 git status·diff --check 및 미추적 파일 공백·경로, 스테이징 후 cached --check·name-only를 검증한다. 실서버 localhost:8031을 호출하는 MsgCryptoServiceTest 전체, 루트 test/build·GenTest·게시·서버·의존성 다운로드·외부 네트워크·운영 자료는 실행하지 않는다. 오프라인 의존성 실패도 즉시 중단한다.

## §5. Graphify·자동 전이·중단

각 Stage의 Java 변경 뒤(3의 MVC 테스트 포함) `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 1회 실행한다. 수행계획 §5의 graphify-out 내부 Git 무시 결과·잠금·캐시·인덱스·메타데이터·보조 파일만 허용한다. 실제 경로·경고·종료 코드·Git 무시·HTML 부재를 대조한다. 초기 그래프 사전 생성·다른 Worktree 복사·HTML·밖 출력·수동 청소·강제 재생성은 하지 않는다. 출력은 파일 예산·커밋에서 제외한다.

사전 승인 Stage 범위·완료 커밋·검증 종료 코드 0 및 신규/기준선 초과 실패 0·허용 파일·중단 조건 없음이 모두 성립해야 자동 전이한다. 출처는 `사전 일괄 승인(계획서 v1 §4 승인)`이다. 예산 120분·30파일·6커밋은 필요한 승인을 모아 실제 Batch 실행을 착수할 때부터 계산한다.

다음 7개 조건에서 즉시 hold BLOCKED로 중단한다: 명령·도구·필수 증거/테스트 검증 실패, 범위 밖 변경 필요, 미결 설계·호환 정책, 예산 초과, 파괴적 조작 필요, 외부 시스템 연동 필요, 사용자 변경 충돌. 승인 없이 수정·재시도·검증 생략을 하지 않는다. 마지막 성공 커밋·보고서를 보존하고 미완료 Stage는 커밋하지 않는다. 중단 사유·재개 조건은 WSM과 결과보고서 최상단에 적는다. 롤백은 별도 승인 후 의존 Stage부터 커밋 단위 역순이며 보안 실패의 호환 폴백·운영 보호 완화 승인이 아니다.

## §6. 확인과 현재 승인 요청

Hyper-Waterfall·WSM·Skill Router와 승인 수행계획의 아키텍처·소스 생성 규칙을 적용했다. Oracle은 메시지·암호 파라미터·디코더·MVC 테스트·Gradle 설정을 읽기 검토했다. 소스 범위 밖 미결 결정은 발견하지 못했으며 구현 선택은 이 버전의 승인 대상이다. now-cm·now-inter 용어집과 초기 그래프 부재는 수행계획과 같다.

착수 시 승인 외 dry-run 1회는 수행계획 §7에 보존했다. 컴파일·테스트 SKIPPED 결과는 기준선이 아니다. 이 설계 단계에서는 추가 Gradle·포맷·테스트·Graphify·커밋·원격 작업이 없다. 실행 가능성과 통과는 승인 후 새 증거로 확인한다.

**승인 요청:** 구현계획서 v1, §1~3 소스·테스트·가이드·보고서 변경, §4~5 기준선·단계 검증·Graphify, Stage 로컬 커밋 3건을 승인해 주세요. 승인 뒤 사전 일괄 승인된 Batch Stage 1~3만 실행한다. 최종 결과·문서 커밋·통합·push·Issue 종료는 별도다.
