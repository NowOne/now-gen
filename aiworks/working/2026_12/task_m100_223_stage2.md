# Stage 2 검증 완료보고서 — #223 메시지·라이선스 기존 실패 복구

- Issue: github:NowOne/now-msa#223 · 마일스톤 `m100` · 브랜치 `local/task223`.
- 현재 Stage 2 구현·리뷰·지정 검증 완료, Stage 커밋 준비다. 수행·구현계획 v4의 Stage 1~3 사전 일괄 승인 및 실행 승인을 근거로 진입했다.
- 선행 Stage 1: 86/86 통과·허용 범위·리뷰·커밋 `969c6a6038e971c6756e0dafb042bda868755c58`를 대조해 자동 승인했다.
- 선택 Skill: Hyper-Waterfall·Skill Router(승인/상태/HIGH 위험도), java-coding-standards(명시 타입·상세 설명·제한 Palantir), verification-planning·diagnosing-bugs(기존 실패 원인과 정상/거부 경계).

## 1. 승인된 변경

테스트 접두사는 `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/`다.

- `MsgCryptoServiceTest.java`, `MsgEncryptoTest.java`: 고정 자료의 SHA512 생성 프로필만 기존 4인자 생성자로 명시한다. 자료 바이트·bare private key 봉투·등록 IV·PKCS8 변환은 보존한다. 원래 입력과 복호 결과의 업무값을 비노출 단언으로 확인한다.
- `LicenseTest.java`: 빈 외부 공개키 대신 생성한 키 쌍의 신뢰된 공개키를 전달한다. 다른 공개키·잘못된 토큰·빈 공개키의 기존 거부를 검증하며 내부 토큰 키로 대체하지 않는다. 기존 고정 라이선스 벡터는 유지한다.

생산 코드·공개 API·포맷·검증 정책은 변경하지 않는다. 기존 SHA256 기본 동작과 GCM12 정책은 Stage 1의 독립 JCA 회귀 및 기존58계약으로 유지한다.

## 2. 검증·책임

작성자는 세 파일만 보완하며 Gradle·테스트·포맷·커밋을 실행하지 않는다. 부모가 변경·자료 불변·키 신뢰 경계를 대조한 뒤 세 파일 한정 Palantir 포맷 및 정확한 선택자 검증을 실행한다.

실제 선택은 계약9클래스58개, LegacyMessageFixtureContractTest 7개, LicenseTest 2개, MsgCryptoServiceTest 3개, MsgEncryptoTest 1개로 **71/71 통과**, 실패·errors·skips 0이다. 부모가 XML13개·원래3실패의 정확한 사례 ID·시각·해시를 대조했다.

`compileJava compileTestJava spotlessCheck test --rerun` 결합 명령과 사전 dry-run은 각각 종료0이다. 변경된 test compile·Spotless 검사·선택 테스트는 실제 실행했고 main compile은 코드 변경이 없어 UP-TO-DATE였다. 형식 적용은 세 파일 절대경로로 제한했다.

증거: `.scratch/verification/223/stage2/`의 `check-dry-run.log`, `format.log`, `format-execution.txt`, `check.log`, `check-execution.txt`, 새 `xml/TEST-*.xml`, `xml-sha256.txt`, `case-ids.txt`. 정확한 13개 FQCN 선택자·명령·시작/종료 시각은 실행 기록에 보존했다.

원래 정상 경로 `LicenseTest.test_genLicense`, `MsgCryptoServiceTest.test_encDec`, `MsgEncryptoTest.test_crypto`가 모두 통과했다. 라이선스는 다른 외부 키·2분할·본문 변조를 거부하며 빈 키의 기존 CRYPTO_ERROR도 유지했다. 메시지는 전체 업무 맵 일치 및 다른 기대값 거부를 확인했다. 생성·고정 키/라이선스 값은 출력하지 않았다.

Stage 1의 SHA512 프로필 복원 근거를 재사용했고 bare 개인키·등록 IV·PKCS8·기존 고정 라이선스 벡터는 보존했다. 생산 코드·기본 SHA256·포맷·인증/서명 정책 변경은 없다.

이 보고서·허용 소스·TODO를 Stage 2 로컬 커밋으로 묶고 조건을 확인한 뒤에만 자동 승인해 Stage 3으로 진입한다. 아직 모듈 일반 테스트 전체·GCM 버퍼 보정·JAR·Graphify 완료는 아니다. 외부 SSO·루트 test/build·GenTest·운영 접근·원격 Git/Issue 작업은 수행하지 않았다.
