# 구현계획서 v1 — #227 JWT/JWKS 기능·검증 경계 및 회귀 테스트 보완

- 작성일: 2026-12-08 KST.
- 공식 작업: [GitHub NowOne/now-msa #227](https://github.com/NowOne/now-msa/issues/227), 담당 NowOne, V1.0.0 / m100.
- 작업공간: `D:/now_works/wt/task227/now-msa`, `local/task227`.
- 기준 HEAD: `b76c7adffe63f185342d8f72666e294dab2408ee`.
- 상위 계약: [수행계획서 v1](task_m100_227.md) §2 D1~D10, §3 수락 조건, §5의 15개 허용 경로.
- 승인 근거: 사용자 **“수행계획서 v1을 batch 모드로 승인”**. 정책 및 Stage 1~3 사전 일괄 승인을 확인했다.
- 현재 상태: **IMPL_PLAN_DRAFTED**. 수행계획·Batch는 APPROVED, **구현계획·소스 수정·검증 실행·Stage 커밋은 승인 대기**다.
- 분류: Full / HIGH, BUG_FIX·SECURITY·TEST·DOCUMENTATION. 범위·예산·금지는 상위 수행계획을 변경하지 않는다.

## 1. 구현 원칙과 변경 경계

소스는 JWT 모듈에서만 수정한다. public 메서드·생성자·DTO 필드·의존성은 유지하며, public 정책 API나 범용 JWT 프레임워크를 추가하지 않는다. 승인된 출력 의미 정정(JWKS 배열→keys 객체)과 strict Base64URL·시간/오류 계약은 수행계획 D2~D9를 따른다.

공통 `Base64Util`, `JsonUtil`, `CryptoService`와 provider 구현은 읽기·호출만 한다. 실제 provider 오류를 TOKEN_INVALID로 바꾸지 않고, 운영 키·외부 서비스·DB를 사용하지 않는다.

기존 테스트 `JwtTokenGeneratorTest`의 여섯 회귀는 삭제·약화하지 않는다. 특히 `getHeader`의 spy를 이용하는 기존 알고리즘 경계 테스트와 `propagatesProviderFailure`가 계속 원래 의미를 검사하도록 한다. 조회 API 설명은 인터페이스에, 키 계약은 JwtKey Javadoc에 기록하고 별도 가이드 파일은 추가하지 않는다.

## 2. Stage 1 — Base64URL·compact 형식·파싱 오류 경계

### 2.1 수정 파일·책임

- `.../jwt/impl/DefaultJwtTokenGenerator.java`: 파싱 전용 private helper, 조회 메서드 및 validate의 좁은 파싱 오류 처리.
- `.../jwt/JwtTokenGenerator.java`: 조회가 미검증 데이터임과 compact/오류 규칙 설명.
- 기존 `.../jwt/JwtTokenGeneratorTest.java`: 파싱·조회 회귀 추가. exp/nbf·provider 클레임 의미 테스트는 Stage 3에서 추가한다.
- 단계 보고서 `aiworks/working/2026_12/task_m100_227_stage1.md`.

위 `.../jwt`는 상위 수행계획 §5의 정확한 패키지 경로다.

### 2.2 구현 순서

1. 실행 승인 후 변경 전 기본 회귀 6개를 새로 실행하여 XML·종료 코드·로그 기준선을 기록한다. dry-run에 GenTest나 외부 태스크가 있으면 실행하지 않는다.
2. 모든 조회 API가 공유하는 compact 분리 helper에서 `split("\\.", -1)`에 상당하는 정확한 3세그먼트·비어 있지 않음·URL-safe 문자 집합을 확인한다. 디코더가 패딩을 받아들일 수 있으므로 세 세그먼트 모두에서 `=`·공백·`+`·`/`를 디코딩 전에 명시적으로 거부하고 디코딩 불가능한 길이도 거부한다. 원문 토큰은 변경하지 않는다.
3. 헤더/payload 변환은 `Base64Util.decodeUrl`과 UTF-8을 사용한다. 반환 JSON은 Map 객체여야 하며 null/배열/원시값은 TOKEN_INVALID다. 기존 JsonUtil의 JSON 오류를 이 파싱 경계에서만 TOKEN_INVALID로 변환한다.
4. getHeader/getPayload는 공유 compact 형식 검사 뒤 요청한 JSON 객체를 반환한다. getData는 두 객체의 조회 병합값(payload 우선)을 반환한다. 조회는 서명·시간 유효성을 보장하지 않는다.
5. validate의 기대 타입 허용 목록·원본 getHeader alg 비교는 유지한다. 파싱 실패만 false/throwError=true의 TOKEN_INVALID로 처리한다. verifySign·digestMsg의 실제 호출은 이 catch 범위 밖에 둔다.
6. null Check는 호출 설정 오류로 `IllegalArgumentException`을 던진다. 기대 sign/type 부재는 기존 검증 실패 계약을 유지한다. 잘못된 키/키 쌍·provider 설정 오류는 토큰 형식 실패로 감추지 않는다.
7. 키 쌍/공개키 부재·비RSA 키는 파싱 catch 밖에서 `IllegalArgumentException`으로 설정 오류를 드러낸다. 형식은 정상이나 RSA 서명 바이트 길이가 키의 modulus 바이트 길이와 다른 토큰은 crypto 호출 전 TOKEN_INVALID로 거부한다. 길이가 맞는 잘못된 서명은 provider의 정상 false를 이용한다. SignatureException을 폭넓게 가로채지 않는다.
8. 승인 범위 안의 파일만 Palantir 스타일로 정리하고 지정 회귀·포맷 검사를 실행한다. 실패 시 Batch 중단 규칙을 적용하며 승인 없이 수리·재시도하지 않는다.

Stage 1은 J05 중 파싱/compact 오류를 다루며, signed 토큰의 exp 누락·타입 오류 및 provider hash 의미는 Stage 3 책임이다. Stage 1 완료를 J05 전체 해결로 보고하지 않는다.

### 2.3 테스트 입력·성공 조건

- 합성 PS256 토큰의 헤더에는 URL-safe 전용 문자를 유발하는 kid, payload에는 U+FFFF 등의 값을 넣는다. 실제 세그먼트에 `-`/`_`가 있음을 선행 assertion으로 확인한 뒤 조회/검증 성공을 확인한다.
- null/빈 문자열/구분자 0·1·3개 이상/빈 세그먼트/패딩/공백/일반 Base64 문자/디코딩 불가 입력을 조회 API와 양 throwError 모드에서 검사한다.
- 올바른 Base64URL이지만 잘못된 JSON·null·배열·원시값인 헤더/payload를 검사한다. 서명 형식 검사까지 도달하는 fixtures는 실제 길이의 합성 서명을 사용한다.
- 잘못된 서명 길이와 같은 길이의 서명 변조를 구별한다. provider RuntimeException/CmException 원 객체 전파는 유지한다.
- 기존 정상 PS256·오류 키·만료 테스트는 유지한다. 이 Stage에서는 시간 정책 변경을 섞지 않는다.

## 3. Stage 2 — RSA JWKS 복원·표준 출력·불변성

### 3.1 수정 파일·책임

- `.../jwt/dto/JwtKey.java`: 복원 순서·봉투·RSA 정수 표현·입력 오류·키 문서.
- 신규 `.../jwt/JwtKeyTest.java`: 네트워크 없는 RSA JWK 계약.
- 단계 보고서 `aiworks/working/2026_12/task_m100_227_stage2.md`.

### 3.2 구현 순서

1. Builder의 목록/맵을 새 가변 작업 컬렉션에 복사한다. Builder 자체를 parse 결과로 오염시키지 않는다.
2. null token이면 Builder-only, token 지정 시에는 빈 문자열·null JSON·객체 아님·keys 누락/배열 아님·null 요소·키 아닌 요소를 키 입력 오류로 거부한다. 빈 keys 배열은 허용한다. Map/List/문자열 타입을 `instanceof`로 확인한 뒤 사용하고 unchecked generic cast/순회에서 ClassCastException이 밖으로 새지 않도록 입력 오류를 CmException으로 감싼다.
3. Builder 키 다음 입력 키 순서로 합성한다. 동일 공개키의 중복 목록과 뒤 non-null 메타데이터 우선 규칙을 유지한다. kid/use/alg는 문자열 또는 부재/null만 허용하고 잘못된 타입을 문자열로 임의 변환하지 않는다.
4. RSA만 허용하고 KeyFactory 알고리즘은 RSA로 고정한다. kty/n/e 누락·타입·URL-safe 정수 표현과 양수 여부를 확인한다. 입력 실패는 기존 `new CmException(cause)` 방식으로 원인을 보존하며 신규 오류코드를 만들지 않는다.
5. 기존 protected parse/toPublicKey/toJwkMap 등의 시그니처를 불필요하게 바꾸지 않는다. parse가 사용하는 임시 가변 결과를 마지막에 `List.copyOf/Map.copyOf`로 동결한다.
6. n/e 출력 시 양수 BigInteger의 부호용 선행 0만 제거한다. fixed RSA 공개 벡터의 n/e를 byte 단위로 비교해 자체 왕복만으로 인코딩 정상이라고 결론내리지 않는다.
7. toJwkString/getToken은 항상 현재 최종 키 목록을 담은 `{"keys":[...]}`로 일치시킨다. 입력 원문 token을 그대로 캐시하여 Builder+입력 합성값과 출력이 어긋나지 않도록 파싱 후 `this.token`을 null로 초기화하고, getToken의 첫 호출에서 최종 불변 결과를 직렬화해 캐시한다. getJwkList 목록 API는 유지한다.
8. 반환 키 목록은 수정 불가능해야 한다. 출력 JWK 목록/맵이 수정되더라도 내부 키 목록·메타데이터가 바뀌지 않는 독립 사본 계약을 확인한다.

### 3.3 테스트 입력·성공 조건

- 단일/다중 RSA2048 합성 키, 빈 keys, Builder-only, Builder+입력 합성, Builder 재사용 독립성.
- kid/use/alg 유지와 중복 공개키의 메타데이터 우선순위.
- 표준 봉투→복원→출력→재복원, getToken/toJwkString의 일치. 배열 입력은 거부한다.
- 공개 RSA n/e 고정 벡터와 합성 RSA2048 modulus의 첫 바이트에 불필요한 0 없음.
- 비RSA 공개키·비RSA kty·n/e 누락·0/잘못된 인코딩·keys/요소/메타데이터 타입 오류를 CmException과 원인 보존으로 확인한다.
- Stage 1 회귀도 함께 통과해야 한다.

## 4. Stage 3 — payload 클레임·시각·provider·RS/PS 계약 마감

### 4.1 수정 파일·책임

- `.../jwt/impl/DefaultJwtTokenGenerator.java`: payload 전용 검사, 시간 수치 비교, provider null/타입 처리.
- `.../jwt/JwtTokenGenerator.java`: 최종 공개 계약.
- `.../jwt/constant/JwtConst.java`: exp/nbf/iat 초 단위 NumericDate 설명과 잘못된 밀리초 예시 정정. iat의 새 검증을 추가하지 않는다.
- 신규 `.../jwt/JwtValidationContractTest.java`, `.../jwt/JwtSignatureContractTest.java`; 기존 테스트는 필요한 fixture 확장만 수행한다.
- 단계 보고서 `aiworks/working/2026_12/task_m100_227_stage3.md`.

### 4.2 구현 순서·수치 기준

1. validate는 보호 헤더를 알고리즘 결정에만 사용하고 서명 성공 후 payload exp/nbf/provider hash를 검사한다. getData는 더 이상 검증 자료가 아니다.
2. exp는 필수, nbf는 미존재 시만 생략한다. 명시 null·문자열·불리언·비유한/범위 밖 수는 TOKEN_INVALID다.
3. JsonUtil이 복원한 Long/Double 수치의 유한성을 확인하고 BigDecimal 표현으로 비교한다. 초 값이 signed Long의 범위 안인지 먼저 확인한다. 소수는 절삭하지 않는다.
4. `BigDecimal.valueOf(DateUtil.currentTime())`로 현재 밀리초를 validate당 한 번 읽고, 캡처한 값을 private 수치 helper에 전달한다. NumericDate 초를 BigDecimal로 1000배 하여 비교한다. long 곱셈·현재 초 절삭·미래/과거 값의 오버플로를 피한다. exp에 `now >= expiry`면 TOKEN_EXPIRED, nbf에 `now < notBefore`면 TOKEN_INVALID다. 범위 안의 음수 exp와 0은 잘못된 타입이 아니라 현재 시각에 만료된 수치로 처리한다.
5. validate의 모든 exp는 정수/소수/크기와 무관하게 동일한 BigDecimal 판정 경로만 사용한다. 기존 protected `checkExpireTime(Check,long)`은 외부 직접 호출을 위한 밀리초 호환 wrapper로 남기고 `>=` 경계를 적용하되 validate가 호출하지 않는다. 따라서 validate 안에서 시각을 이중으로 읽거나 소수 밀리초를 long으로 절삭하지 않는다. 외부 subclass의 protected override까지 동일 호출 경로를 보장하는 API 확장을 하지 않는다.
6. generate에는 exp 필수/nbf 검증을 새로 넣지 않는다. 원래 서명 원문을 보존하고 신뢰 정책은 validate에서 적용한다.
7. payload에 provider hash가 없을 때만 생략한다. hash가 비문자열/null이면 TOKEN_INVALID다. hash가 문자열이지만 호출자의 providerValue가 null이면 `toHash`/digest 호출 전에 TOKEN_PROVIDER_NOT_EQUAL로 단락한다. 정상 hash는 기존 digest 규칙(repeatCount=3, SHA-256)을 유지하고 digest 장애는 전파한다.
8. iss/aud/iat 의미, replay 방지·키 회전·clock skew 보정은 상위 책임이다. 이번 허용 오차는 0이며 새 공개 옵션이나 자동 키 선택을 추가하지 않는다.

### 4.3 고정 시각·실제 crypto 테스트

- `Mockito.mockStatic(DateUtil.class)`를 각 테스트의 try-with-resources 범위에서만 사용해 현재 밀리초를 고정한다. 전역 영구 설정·sleep은 사용하지 않는다.
- exp/nbf의 현재·직전·직후, 소수(예: now=1700000000123ms에 exp=1700000000.122, 1700000000.123, 1700000000.124초를 문자열이 아닌 Double 값으로 설정), 음수·0·Long 범위 내 극값·범위 밖·문자열·null·불리언을 확인한다. 음수 exp의 기존 TOKEN_EXPIRED를 유지한다. `1e400` 등 비유한/과대 수 fixture는 파서의 표현 방식과 무관하게 TOKEN_INVALID가 최종 결과인지 확인하며 비표준 NaN/Infinity 리터럴을 정상 JSON으로 취급하지 않는다.
- 헤더 exp만 있는 정상 서명, 헤더 provider hash만 있는 토큰, payload 값의 우선 및 검증 분리, generate의 exp 없는 서명 가능을 확인한다.
- provider hash 누락·일치·불일치·null·잘못된 타입·providerValue 부재, digest/verify provider 원 예외 전파를 확인한다.
- RS256/384/512·PS256/384/512 각각 JDK→JDK, BC→BC, JDK→BC, BC→JDK의 실제 생성·검증을 수행한다. 잘못된 키·변조·반복 키 사용도 포함한다.
- BC는 현재 `testRuntimeOnly`이므로 테스트 소스에 BC 클래스 import나 컴파일 의존성을 추가하지 않는다. `Class.forName("com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService").getDeclaredConstructor().newInstance()` 결과를 CryptoService로 받아 실제 사용한다.
- 로드된 객체의 실제 클래스명을 문자열로 확인한다. BC 클래스 로딩·초기화·생성 실패를 skip/assumption으로 숨기지 않고 테스트 실패로 처리한다.
- BC 기본 생성자와 내부 JCE helper 경로(`BouncyCastleCryptoService.java:91,199–205`)를 사용하고 boolean 생성자의 전역 provider 등록은 사용하지 않는다. 서비스 이름만 바꾸고 실제 연산을 모킹한 것을 provider 통합 증거로 삼지 않는다.
- 호출자 키 clear/destroy 계약은 수정하지 않는다. 반복 키 사용 실패나 다른 provider 정책 변경 필요가 발견되면 원인·범위를 기록하고 중단한다.

## 5. 검증 명령·실행 소유자·증거

아래 명령은 구현계획 실행 승인 후에만 Worktree 루트에서 수행한다. PowerShell 명령마다 `$LASTEXITCODE`를 즉시 저장하고 0이 아니면 중단한다. 로그는 Git 무시 `build/reports/task227/`에 구분 보관한다.

### 5.1 승인 후 변경 전 기준선

```powershell
./gradlew.bat :now-cm:now-cm-token-jwt:build --dry-run --offline --console=plain
./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --dry-run --offline --console=plain
./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --rerun-tasks --offline --console=plain
```

build dry-run은 이후 build의 작업 그래프 안전성 확인이며, 기준선에서는 실제 build를 실행하지 않는다. 기존 테스트 6/6·실패/오류/skip 0을 이번 Worktree에서 확인한다. offline 의존성 누락·기준선 실패는 임의 설정 수정이나 온라인 재실행으로 우회하지 않는다.

### 5.2 Stage 1

```powershell
./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --rerun-tasks --offline --console=plain
./gradlew.bat :now-cm:now-cm-token-jwt:spotlessCheck --offline --console=plain
```

### 5.3 Stage 2

```powershell
./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --dry-run --offline --console=plain
./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --rerun-tasks --offline --console=plain
./gradlew.bat :now-cm:now-cm-token-jwt:spotlessCheck --offline --console=plain
```

### 5.4 Stage 3 및 최종 정착 상태

```powershell
./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtValidationContractTest --tests com.nowone.cm.token.jwt.JwtSignatureContractTest --dry-run --offline --console=plain
./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtValidationContractTest --tests com.nowone.cm.token.jwt.JwtSignatureContractTest --rerun-tasks --offline --console=plain
./gradlew.bat :now-cm:now-cm-token-jwt:build --rerun-tasks --offline --console=plain
```

최종 build는 신규 세 테스트 클래스와 기존 테스트를 모두 포함하는 정착 상태의 모듈 검증이며 컴파일·테스트·포맷·JAR/source JAR를 포함한다. 저장소 전체 suite는 실행하지 않는다. JAR에 JWT 클래스/인터페이스가 있고 테스트 fixture가 섞이지 않았는지 산출물 목록을 읽어 확인한다. 검증 이후 소스를 다시 고치면 해당 증거는 무효이며 Batch 중단·재승인 정책을 따른다.

Stage 3의 필터 실행은 신규 시간/provider·서명 계약의 집중 검사일 뿐 누적 회귀 완료 게이트가 아니다. 이후 최종 build의 네 테스트 클래스 전체 성공·포맷/패키징 완료까지 확인한 뒤에만 Stage 3 보고·커밋·자동 완료 전이가 가능하다.

### 5.5 Graphify·Git·검증 증거

```powershell
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'
graphify update .
git diff --check
git diff --name-only
git status --porcelain
```

Graphify 도구/초기 그래프 부재와 명령 결과를 구분해 기록한다. HTML을 생성하거나 다른 Worktree 그래프를 복사하지 않는다. 그래프 갱신 실패를 성공으로 바꾸지 않고 상위 계획/Batch 중단 조건에 따라 처리한다.

| 주장 | 증거 | 검증 소유자 |
|---|---|---|
| 정상 URL-safe 입력/오류 계약 | Stage 1의 기존+신규 파싱 assertion, 새 XML | Stage 구현 담당 → 오케스트레이터 대조 |
| JWKS 표준/표현/불변 | JwtKeyTest의 고정 벡터·왕복·수정 거부 | Stage 구현 담당 → 오케스트레이터 대조 |
| 시간/provider/서명 호환 | 고정 시각·양 모드·실제 provider 교차 검사 | Stage 구현 담당 → 오케스트레이터 대조 |
| 범위·포맷·패키징·회귀 | 정착 상태 build 로그/XML/JAR 목록/diff | 오케스트레이터, 필요 시 읽기 전용 실행 전문 세션 |
| 정책 위반·누락 없음 | 독립 코드 리뷰와 원문 대조, 미검증 한계 명시 | 읽기 전용 검토자 → 오케스트레이터 |

각 XML은 `now-cm/now-cm-token-jwt/build/test-results/test/TEST-*.xml`의 클래스·시각·tests/failures/errors/skipped와 파일 해시를 확인하고 다음 실행 전에 Git 무시 로그 폴더에 사본으로 보관한다. UP-TO-DATE 결과를 신규 실행 근거로 삼지 않는다. 민감한 키·원문 토큰·개인정보를 로그/보고서에 남기지 않는다.

## 6. 단계별 커밋·보고·중단 규칙

1. 실행 승인 후 Stage마다 구현 담당은 해당 파일만 편집한다. 같은 소스의 Stage 1/3 변경은 순차로 진행해 충돌을 피한다. bounded 편집은 specialist에 위임하되 문서·승인·최종 검증 소유자는 오케스트레이터다.
2. 검증 성공·독립 검토 대조·허용 경로 확인 후 허용 소스/테스트와 해당 Stage 보고서를 같은 Stage 커밋에 넣는다. Stage 1에 승인된 수행/구현계획과 TODO #227 행도 함께 포함한다. 무관한 파일을 `git add .`로 포함하지 않는다.
3. Stage 1~3의 커밋은 각각 한 개로 유지한다. 최종 결과보고서·TODO 최종 상태와 문서 커밋은 별도 최종 승인을 요청한다. 총 예산 6커밋·30파일·120분을 넘기지 않는다.
4. 자동 전이는 수행계획 v1 §4의 사용자 Batch 승인에 근거하지만 **실제 검증 종료 0·새 테스트 실패 0·기준선 초과 회귀 0·허용 파일 준수·Stage 커밋 생성·중단 사유 없음**을 매번 확인한다.
5. 테스트/포맷 실패를 예상된 red 단계로 합리화하지 않는다. 이번 Batch에서는 테스트와 구현을 함께 준비한 뒤 green gate를 실행한다. 실패 시 즉시 BLOCKED이며 승인 없는 자동 수정·재실행·커밋은 하지 않는다.
6. 허용 경로 밖 변경·새 설계 결정·예산 초과·파괴적 조작·외부 시스템 연동·사용자 변경 충돌도 즉시 중단한다. 미완료 Stage는 커밋하지 않고 마지막 성공 Stage/보고서를 보존한다.
7. 롤백은 별도 승인 후 역순 Stage 커밋 단위로 검토한다. JWKS 출력 형태 변경의 소비자 영향 확인 없이 배포·데이터 이관·원격 push/merge/Issue 조작을 수행하지 않는다.

## 7. 승인 상태·Skill Router·현재 요청

- Router phase=IMPL_PLAN, risk=HIGH, taskTypes=BUG_FIX/SECURITY/TEST/DOCUMENTATION. 수행계획 D1~D10·3개 Stage와 기존 허용 경로를 입력으로 사용했다.
- 현재 적용: Hyper-Waterfall/WSM(승인 기록), Skill Router(단계·위험도), verification-planning(시각·provider·표현의 증거 경로). Java 표준은 후속 구현에 적용한다.
- 현재는 소스 수정·테스트 실행 단계가 아니므로 tdd·code-review를 실행했다고 주장하지 않는다. 독립 정적 검토로 구현 경계를 점검하고 결과를 대조한다.
- 독립 정적 검토의 시각 1회 캡처·소수 경로, providerValue null 선단락, 설정 오류의 catch 외부 분리, JWKS 타입/캐시, Stage 3 누적 gate, BC 로딩 실패의 skip 금지 지적을 본문에 반영했다. 승인된 수행계획의 정책·허용 파일·예산을 바꾸는 변경은 없다. 검토자는 소스 수정·테스트 실행을 하지 않았다.
- 수행계획 승인/Batch 승인: APPROVED. 구현계획·소스 수정·기준선/검증 실행·Stage 커밋: PENDING. 최종 결과·통합·Issue 종료도 PENDING.
- 이번 변경은 구현계획 신규 작성, TODO #227 상태 및 WSM 승인/상태 기록뿐이다. 소스·설정·Gradle 실행·커밋·원격 Issue 변경은 하지 않았다.

**현재 요청: 구현계획서 v1과 위 범위의 소스 수정·기준선/Stage 검증·Stage 1~3 로컬 커밋을 승인해 주세요.** 승인 뒤 수행계획의 기존 Batch 계약에 따라 Stage 1~3을 연속 실행하고 최종 결과 승인을 별도로 요청한다. 승인 전 자동 실행은 시작하지 않는다.
